package com.example.billing

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class BillingUiState(
    val isConnecting: Boolean = false,
    val isBillingAvailable: Boolean = false,
    val hasSyncedWithPlayStore: Boolean = false,
    val hasActiveSubscription: Boolean = false,
    val isPurchasePending: Boolean = false,
    val formattedPrice: String? = null,
    val statusMessage: String? = null
)

data class PurchaseRecord(
    val products: List<String>,
    val purchaseState: Int,
    val isAcknowledged: Boolean,
    val purchaseToken: String
)

data class BillingEntitlementEvaluation(
    val hasActiveEntitlement: Boolean,
    val isPending: Boolean,
    val tokensToAcknowledge: List<String>
)

fun evaluatePurchaseEntitlement(
    purchases: List<PurchaseRecord>,
    targetProductId: String = ColosseumBillingManager.PRODUCT_MENTAL_GLADIATORS_MONTHLY
): BillingEntitlementEvaluation {
    val matching = purchases.filter { targetProductId in it.products }
    val purchased = matching.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
    val pending = matching.any { it.purchaseState == Purchase.PurchaseState.PENDING }
    val unacknowledgedTokens = purchased
        .filter { !it.isAcknowledged && it.purchaseToken.isNotBlank() }
        .map { it.purchaseToken }

    return BillingEntitlementEvaluation(
        hasActiveEntitlement = purchased.isNotEmpty(),
        isPending = pending,
        tokensToAcknowledge = unacknowledgedTokens
    )
}

class ColosseumBillingManager(
    context: Context
) {
    private val appContext = context.applicationContext

    private val _state = MutableStateFlow(BillingUiState())
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    @Volatile
    private var subscriptionProductDetails: ProductDetails? = null

    @Volatile
    private var isReleased = false

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        handlePurchasesUpdate(billingResult, purchases)
    }

    private val billingClient: BillingClient? by lazy {
        runCatching {
            BillingClient.newBuilder(appContext)
                .setListener(purchasesUpdatedListener)
                .enablePendingPurchases(
                    PendingPurchasesParams.newBuilder()
                        .enableOneTimeProducts()
                        .enablePrepaidPlans()
                        .build()
                )
                .enableAutoServiceReconnection()
                .build()
        }.onFailure { err ->
            Log.w(TAG, "Unable to initialize BillingClient", err)
        }.getOrNull()
    }

    init {
        startConnection()
    }

    fun startConnection() {
        val client = billingClient ?: run {
            _state.update {
                it.copy(
                    isConnecting = false,
                    isBillingAvailable = false,
                    statusMessage = "Google Play Billing is unavailable on this device."
                )
            }
            return
        }

        if (isReleased) return
        if (client.isReady) {
            queryProductDetails()
            refreshPurchases()
            return
        }

        _state.update { it.copy(isConnecting = true) }

        runCatching {
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (isReleased) return
                    when (billingResult.responseCode) {
                        BillingClient.BillingResponseCode.OK -> {
                            _state.update {
                                it.copy(
                                    isConnecting = false,
                                    isBillingAvailable = true,
                                    statusMessage = null
                                )
                            }
                            queryProductDetails()
                            refreshPurchases()
                        }

                        BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> {
                            _state.update {
                                it.copy(
                                    isConnecting = false,
                                    isBillingAvailable = false,
                                    statusMessage = "Google Play Billing is unavailable or restricted on this device."
                                )
                            }
                        }

                        else -> {
                            _state.update {
                                it.copy(
                                    isConnecting = false,
                                    isBillingAvailable = false,
                                    statusMessage = formatBillingFailureMessage(
                                        billingResult,
                                        fallback = "Unable to connect to Google Play (${billingResult.responseCode})."
                                    )
                                )
                            }
                        }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    if (isReleased) return
                    _state.update {
                        it.copy(
                            isConnecting = false,
                            isBillingAvailable = false
                        )
                    }
                }
            })
        }.onFailure { err ->
            Log.w(TAG, "BillingClient.startConnection threw", err)
            _state.update {
                it.copy(
                    isConnecting = false,
                    isBillingAvailable = false,
                    statusMessage = "Google Play Billing could not start."
                )
            }
        }
    }

    fun queryProductDetails() {
        val client = billingClient ?: return
        if (!client.isReady || isReleased) return

        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_MENTAL_GLADIATORS_MONTHLY)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        )
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        client.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            if (isReleased) return@queryProductDetailsAsync
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val details = queryProductDetailsResult.productDetailsList
                    .firstOrNull { it.productId == PRODUCT_MENTAL_GLADIATORS_MONTHLY }
                subscriptionProductDetails = details
                val price = details?.subscriptionOfferDetails
                    ?.firstOrNull()
                    ?.pricingPhases
                    ?.pricingPhaseList
                    ?.lastOrNull()
                    ?.formattedPrice

                _state.update {
                    it.copy(
                        formattedPrice = price,
                        statusMessage = if (details == null) {
                            "Subscription product \"$PRODUCT_MENTAL_GLADIATORS_MONTHLY\" not yet published in Play Console."
                        } else {
                            it.statusMessage
                        }
                    )
                }
            } else {
                Log.w(TAG, "queryProductDetailsAsync failed: ${billingResult.responseCode} ${billingResult.debugMessage}")
            }
        }
    }

    fun refreshPurchases(showUserFeedback: Boolean = false) {
        val client = billingClient
        if (client == null || !client.isReady || isReleased) {
            if (showUserFeedback) {
                startConnection()
                _state.update {
                    it.copy(statusMessage = "Connecting to Google Play to verify purchases…")
                }
            }
            return
        }

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        client.queryPurchasesAsync(params) { billingResult, purchases ->
            if (isReleased) return@queryPurchasesAsync
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val records = purchases.map { p ->
                    PurchaseRecord(
                        products = p.products,
                        purchaseState = p.purchaseState,
                        isAcknowledged = p.isAcknowledged,
                        purchaseToken = p.purchaseToken
                    )
                }
                val eval = evaluatePurchaseEntitlement(records)
                eval.tokensToAcknowledge.forEach { token -> acknowledgePurchaseToken(token) }

                _state.update {
                    it.copy(
                        isBillingAvailable = true,
                        hasSyncedWithPlayStore = true,
                        hasActiveSubscription = eval.hasActiveEntitlement,
                        isPurchasePending = eval.isPending,
                        statusMessage = when {
                            eval.isPending -> "Your Google Play subscription payment is pending confirmation."
                            showUserFeedback && eval.hasActiveEntitlement -> "Mental Gladiators subscription restored via Google Play."
                            showUserFeedback && !eval.hasActiveEntitlement -> "No active Mental Gladiators subscription found on this Google Play account."
                            else -> null
                        }
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        statusMessage = formatBillingFailureMessage(
                            billingResult,
                            fallback = "Unable to verify subscriptions (${billingResult.responseCode})."
                        )
                    )
                }
            }
        }
    }

    fun launchSubscriptionPurchase(activity: Activity) {
        val client = billingClient
        if (client == null || !client.isReady) {
            startConnection()
            _state.update {
                it.copy(statusMessage = "Google Play Billing is not connected yet. Try again in a moment.")
            }
            return
        }

        val details = subscriptionProductDetails
        if (details == null) {
            queryProductDetails()
            _state.update {
                it.copy(
                    statusMessage = "Subscription offer unavailable. Ensure \"$PRODUCT_MENTAL_GLADIATORS_MONTHLY\" is configured in Google Play Console."
                )
            }
            return
        }

        val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
        if (offerToken.isNullOrBlank()) {
            _state.update {
                it.copy(statusMessage = "No active base plan or offer found for Mental Gladiators.")
            }
            return
        }

        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(offerToken)
            .build()

        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()

        val launchResult = client.launchBillingFlow(activity, billingFlowParams)
        if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
            _state.update {
                it.copy(
                    statusMessage = formatBillingFailureMessage(
                        launchResult,
                        fallback = "Unable to start Google Play checkout (${launchResult.responseCode})."
                    )
                )
            }
        }
    }

    fun openManageSubscription(context: Context) {
        val packageName = context.packageName
        val uri = Uri.parse(
            "https://play.google.com/store/account/subscriptions?sku=$PRODUCT_MENTAL_GLADIATORS_MONTHLY&package=$packageName"
        )
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            _state.update {
                it.copy(statusMessage = "Open the Google Play Store app to manage your subscription.")
            }
        }
    }

    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    private fun handlePurchasesUpdate(
        billingResult: BillingResult,
        purchases: List<Purchase>?
    ) {
        if (isReleased) return
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val list = purchases.orEmpty()
                val records = list.map { p ->
                    PurchaseRecord(
                        products = p.products,
                        purchaseState = p.purchaseState,
                        isAcknowledged = p.isAcknowledged,
                        purchaseToken = p.purchaseToken
                    )
                }
                val eval = evaluatePurchaseEntitlement(records)
                eval.tokensToAcknowledge.forEach { token -> acknowledgePurchaseToken(token) }

                _state.update {
                    it.copy(
                        hasSyncedWithPlayStore = true,
                        hasActiveSubscription = eval.hasActiveEntitlement,
                        isPurchasePending = eval.isPending,
                        statusMessage = when {
                            eval.hasActiveEntitlement -> "Mental Gladiators subscription activated via Google Play."
                            eval.isPending -> "Purchase is pending payment confirmation in Google Play."
                            else -> it.statusMessage
                        }
                    )
                }
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.update {
                    it.copy(statusMessage = "Purchase canceled.")
                }
            }

            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                refreshPurchases(showUserFeedback = true)
            }

            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> {
                _state.update {
                    it.copy(
                        isBillingAvailable = false,
                        statusMessage = "Google Play Billing is unavailable on this device."
                    )
                }
            }

            else -> {
                _state.update {
                    it.copy(
                        statusMessage = formatBillingFailureMessage(
                            billingResult,
                            fallback = "Purchase did not complete (${billingResult.responseCode})."
                        )
                    )
                }
            }
        }
    }

    private fun acknowledgePurchaseToken(purchaseToken: String) {
        val client = billingClient ?: return
        if (!client.isReady || isReleased) return

        val ackParams = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchaseToken)
            .build()

        client.acknowledgePurchase(ackParams) { ackResult ->
            if (ackResult.responseCode != BillingClient.BillingResponseCode.OK) {
                Log.w(TAG, "acknowledgePurchase failed: ${ackResult.responseCode} ${ackResult.debugMessage}")
            }
        }
    }

    private fun formatBillingFailureMessage(
        billingResult: BillingResult,
        fallback: String
    ): String {
        return when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingClient.BillingResponseCode.NETWORK_ERROR ->
                "Network or Google Play service unavailable. Check your connection and try again."
            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE ->
                "Google Play Billing is unavailable on this device."
            BillingClient.BillingResponseCode.DEVELOPER_ERROR ->
                "Billing configuration pending in Google Play Console."
            else -> billingResult.debugMessage.takeIf { it.isNotBlank() } ?: fallback
        }
    }

    fun release() {
        isReleased = true
        runCatching {
            billingClient?.endConnection()
        }
    }

    companion object {
        private const val TAG = "ColosseumBillingManager"
        const val PRODUCT_MENTAL_GLADIATORS_MONTHLY = "mental_gladiators_monthly"
    }
}
