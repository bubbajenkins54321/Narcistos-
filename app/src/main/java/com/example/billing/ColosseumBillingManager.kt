package com.example.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

data class BillingUiState(
    val isConnecting: Boolean = false,
    val isBillingAvailable: Boolean = false,
    val hasSyncedWithPlayStore: Boolean = false,
    val hasCrucibleAccess: Boolean = false,
    val isPassSubscribed: Boolean = false,
    val isPurchasePending: Boolean = false,
    val formattedPrice: String? = null,
    val monthlyPassPrice: String? = null,
    val credits100Price: String? = null,
    val credits500Price: String? = null,
    val credits1500Price: String? = null,
    val statusMessage: String? = null
) {
    val displayPrice: String
        get() = formattedPrice ?: ColosseumBillingManager.DEFAULT_CRUCIBLE_PRICE

    val displayPassPrice: String
        get() = monthlyPassPrice ?: ColosseumBillingManager.DEFAULT_PASS_PRICE

    val display100Price: String
        get() = credits100Price ?: ColosseumBillingManager.DEFAULT_100_PRICE

    val display500Price: String
        get() = credits500Price ?: ColosseumBillingManager.DEFAULT_500_PRICE

    val display1500Price: String
        get() = credits1500Price ?: ColosseumBillingManager.DEFAULT_1500_PRICE
}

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
    targetProductId: String = ColosseumBillingManager.PRODUCT_CRUCIBLE_UNLOCK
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
    context: Context,
    private val onCreditsPurchased: ((Int) -> Unit)? = null,
    private val onSubscriptionUpdated: ((Boolean) -> Unit)? = null
) {
    private val appContext = context.applicationContext
    private val ioScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _state = MutableStateFlow(BillingUiState())
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    private val _purchasedCreditsEvents = MutableSharedFlow<Int>(extraBufferCapacity = 16)
    val purchasedCreditsEvents: SharedFlow<Int> = _purchasedCreditsEvents.asSharedFlow()

    private val productDetailsMap = ConcurrentHashMap<String, ProductDetails>()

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

    fun startConnection(showErrors: Boolean = false) {
        val client = billingClient ?: run {
            _state.update {
                it.copy(
                    isConnecting = false,
                    isBillingAvailable = false,
                    statusMessage = if (showErrors) {
                        "Google Play Billing is unavailable on this device."
                    } else {
                        it.statusMessage
                    }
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
                                    statusMessage = if (showErrors) {
                                        "Google Play Billing is unavailable or restricted on this device."
                                    } else {
                                        it.statusMessage
                                    }
                                )
                            }
                        }

                        else -> {
                            _state.update {
                                it.copy(
                                    isConnecting = false,
                                    isBillingAvailable = false,
                                    statusMessage = if (showErrors) {
                                        formatBillingFailureMessage(
                                            billingResult,
                                            fallback = "Unable to connect to Google Play (${billingResult.responseCode})."
                                        )
                                    } else {
                                        it.statusMessage
                                    }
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
                    statusMessage = if (showErrors) {
                        "Google Play Billing could not start."
                    } else {
                        it.statusMessage
                    }
                )
            }
        }
    }

    fun queryProductDetails() {
        val client = billingClient ?: return
        if (!client.isReady || isReleased) return

        // 1. Query INAPP products: Crucible unlock, 100 / 500 / 1500 credits packs
        val inAppProducts = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_CRUCIBLE_UNLOCK)
                .setProductType(BillingClient.ProductType.INAPP)
                .build(),
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_CREDITS_100)
                .setProductType(BillingClient.ProductType.INAPP)
                .build(),
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_CREDITS_500)
                .setProductType(BillingClient.ProductType.INAPP)
                .build(),
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_CREDITS_1500)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        )
        val inAppParams = QueryProductDetailsParams.newBuilder()
            .setProductList(inAppProducts)
            .build()

        client.queryProductDetailsAsync(inAppParams) { billingResult, queryProductDetailsResult ->
            if (isReleased) return@queryProductDetailsAsync
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                queryProductDetailsResult.productDetailsList.forEach { details ->
                    productDetailsMap[details.productId] = details
                }
                val cruciblePrice = productDetailsMap[PRODUCT_CRUCIBLE_UNLOCK]
                    ?.oneTimePurchaseOfferDetails?.formattedPrice
                val c100Price = productDetailsMap[PRODUCT_CREDITS_100]
                    ?.oneTimePurchaseOfferDetails?.formattedPrice
                val c500Price = productDetailsMap[PRODUCT_CREDITS_500]
                    ?.oneTimePurchaseOfferDetails?.formattedPrice
                val c1500Price = productDetailsMap[PRODUCT_CREDITS_1500]
                    ?.oneTimePurchaseOfferDetails?.formattedPrice

                _state.update {
                    it.copy(
                        formattedPrice = cruciblePrice,
                        credits100Price = c100Price,
                        credits500Price = c500Price,
                        credits1500Price = c1500Price
                    )
                }
            } else {
                Log.w(TAG, "queryProductDetailsAsync (INAPP) failed: ${billingResult.responseCode} ${billingResult.debugMessage}")
            }
        }

        // 2. Query SUBS products: Monthly Sparring Pass
        val subsProducts = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_PASS_MONTHLY)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        )
        val subsParams = QueryProductDetailsParams.newBuilder()
            .setProductList(subsProducts)
            .build()

        client.queryProductDetailsAsync(subsParams) { billingResult, queryProductDetailsResult ->
            if (isReleased) return@queryProductDetailsAsync
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                queryProductDetailsResult.productDetailsList.forEach { details ->
                    productDetailsMap[details.productId] = details
                }
                val passDetails = productDetailsMap[PRODUCT_PASS_MONTHLY]
                val subPrice = passDetails?.subscriptionOfferDetails?.firstOrNull()
                    ?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice

                _state.update {
                    it.copy(monthlyPassPrice = subPrice)
                }
            } else {
                Log.w(TAG, "queryProductDetailsAsync (SUBS) failed: ${billingResult.responseCode} ${billingResult.debugMessage}")
            }
        }
    }

    fun refreshPurchases(showUserFeedback: Boolean = false) {
        val client = billingClient
        if (client == null || !client.isReady || isReleased) {
            if (showUserFeedback) {
                startConnection(showErrors = true)
                _state.update {
                    it.copy(statusMessage = "Connecting to Google Play to verify purchases…")
                }
            }
            return
        }

        // Query INAPP purchases
        val inAppParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        client.queryPurchasesAsync(inAppParams) { billingResult, purchases ->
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
                val crucibleEval = evaluatePurchaseEntitlement(records, PRODUCT_CRUCIBLE_UNLOCK)
                crucibleEval.tokensToAcknowledge.forEach { token -> acknowledgePurchaseToken(token) }

                // Check for consumable credit packs to consume
                purchases.forEach { p ->
                    if (p.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        when {
                            PRODUCT_CREDITS_1500 in p.products -> {
                                verifyPurchaseWithBackend(p.purchaseToken, PRODUCT_CREDITS_1500, "inapp")
                                consumePurchaseToken(p.purchaseToken, PRODUCT_CREDITS_1500)
                            }
                            PRODUCT_CREDITS_500 in p.products -> {
                                verifyPurchaseWithBackend(p.purchaseToken, PRODUCT_CREDITS_500, "inapp")
                                consumePurchaseToken(p.purchaseToken, PRODUCT_CREDITS_500)
                            }
                            PRODUCT_CREDITS_100 in p.products -> {
                                verifyPurchaseWithBackend(p.purchaseToken, PRODUCT_CREDITS_100, "inapp")
                                consumePurchaseToken(p.purchaseToken, PRODUCT_CREDITS_100)
                            }
                            PRODUCT_CRUCIBLE_UNLOCK in p.products -> {
                                verifyPurchaseWithBackend(p.purchaseToken, PRODUCT_CRUCIBLE_UNLOCK, "inapp")
                            }
                        }
                    }
                }

                _state.update {
                    it.copy(
                        isBillingAvailable = true,
                        hasSyncedWithPlayStore = true,
                        hasCrucibleAccess = crucibleEval.hasActiveEntitlement,
                        isPurchasePending = crucibleEval.isPending,
                        statusMessage = when {
                            crucibleEval.isPending -> "Your Google Play purchase is pending confirmation."
                            showUserFeedback && crucibleEval.hasActiveEntitlement -> "The Crucible access active via Google Play."
                            else -> it.statusMessage
                        }
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        statusMessage = formatBillingFailureMessage(
                            billingResult,
                            fallback = "Unable to verify Google Play purchases (${billingResult.responseCode})."
                        )
                    )
                }
            }
        }

        // Query SUBS purchases
        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        client.queryPurchasesAsync(subsParams) { billingResult, purchases ->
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
                val passEval = evaluatePurchaseEntitlement(records, PRODUCT_PASS_MONTHLY)
                passEval.tokensToAcknowledge.forEach { token -> acknowledgePurchaseToken(token) }

                onSubscriptionUpdated?.invoke(passEval.hasActiveEntitlement)

                _state.update {
                    it.copy(
                        isPassSubscribed = passEval.hasActiveEntitlement,
                        hasCrucibleAccess = it.hasCrucibleAccess || passEval.hasActiveEntitlement,
                        statusMessage = when {
                            showUserFeedback && passEval.hasActiveEntitlement -> "Monthly Sparring Pass is active via Google Play."
                            else -> it.statusMessage
                        }
                    )
                }
            }
        }
    }

    fun launchCruciblePurchase(activity: Activity) {
        launchProductPurchase(activity, PRODUCT_CRUCIBLE_UNLOCK)
    }

    fun launchMonthlyPassPurchase(activity: Activity) {
        launchProductPurchase(activity, PRODUCT_PASS_MONTHLY)
    }

    fun launchCredits100Purchase(activity: Activity) {
        launchProductPurchase(activity, PRODUCT_CREDITS_100)
    }

    fun launchCredits500Purchase(activity: Activity) {
        launchProductPurchase(activity, PRODUCT_CREDITS_500)
    }

    fun launchCredits1500Purchase(activity: Activity) {
        launchProductPurchase(activity, PRODUCT_CREDITS_1500)
    }

    fun launchProductPurchase(activity: Activity, productId: String) {
        val client = billingClient
        if (client == null || !client.isReady) {
            startConnection(showErrors = true)
            _state.update {
                it.copy(statusMessage = "Google Play Billing is not connected yet. Try again in a moment.")
            }
            return
        }

        val details = productDetailsMap[productId]
        if (details == null) {
            queryProductDetails()
            _state.update {
                it.copy(
                    statusMessage = "Product is awaiting Google Play catalog sync for \"$productId\"."
                )
            }
            return
        }

        val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
        val productDetailsParams = if (offerToken != null) {
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(details)
                .setOfferToken(offerToken)
                .build()
        } else {
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(details)
                .build()
        }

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

                // Handle Crucible unlock
                val crucibleEval = evaluatePurchaseEntitlement(records, PRODUCT_CRUCIBLE_UNLOCK)
                crucibleEval.tokensToAcknowledge.forEach { token -> acknowledgePurchaseToken(token) }

                // Handle Monthly subscription pass
                val passEval = evaluatePurchaseEntitlement(records, PRODUCT_PASS_MONTHLY)
                passEval.tokensToAcknowledge.forEach { token -> acknowledgePurchaseToken(token) }
                if (passEval.hasActiveEntitlement) {
                    onSubscriptionUpdated?.invoke(true)
                    list.firstOrNull {
                        it.purchaseState == Purchase.PurchaseState.PURCHASED && PRODUCT_PASS_MONTHLY in it.products
                    }?.let { subPurchase ->
                        verifyPurchaseWithBackend(subPurchase.purchaseToken, PRODUCT_PASS_MONTHLY, "subs")
                    }
                }

                // Handle consumable credit packs & unlock verification
                list.forEach { p ->
                    if (p.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        when {
                            PRODUCT_CREDITS_1500 in p.products -> {
                                verifyPurchaseWithBackend(p.purchaseToken, PRODUCT_CREDITS_1500, "inapp")
                                consumePurchaseToken(p.purchaseToken, PRODUCT_CREDITS_1500)
                            }
                            PRODUCT_CREDITS_500 in p.products -> {
                                verifyPurchaseWithBackend(p.purchaseToken, PRODUCT_CREDITS_500, "inapp")
                                consumePurchaseToken(p.purchaseToken, PRODUCT_CREDITS_500)
                            }
                            PRODUCT_CREDITS_100 in p.products -> {
                                verifyPurchaseWithBackend(p.purchaseToken, PRODUCT_CREDITS_100, "inapp")
                                consumePurchaseToken(p.purchaseToken, PRODUCT_CREDITS_100)
                            }
                            PRODUCT_CRUCIBLE_UNLOCK in p.products -> {
                                verifyPurchaseWithBackend(p.purchaseToken, PRODUCT_CRUCIBLE_UNLOCK, "inapp")
                            }
                        }
                    }
                }

                _state.update {
                    it.copy(
                        hasSyncedWithPlayStore = true,
                        hasCrucibleAccess = crucibleEval.hasActiveEntitlement || passEval.hasActiveEntitlement,
                        isPassSubscribed = passEval.hasActiveEntitlement,
                        isPurchasePending = crucibleEval.isPending || passEval.isPending,
                        statusMessage = when {
                            passEval.hasActiveEntitlement -> "Monthly Sparring Pass unlocked via Google Play!"
                            crucibleEval.hasActiveEntitlement -> "The Crucible unlocked via Google Play!"
                            crucibleEval.isPending || passEval.isPending -> "Purchase is pending confirmation in Google Play."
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

    private fun consumePurchaseToken(purchaseToken: String, productId: String) {
        val client = billingClient ?: return
        if (!client.isReady || isReleased) return

        val consumeParams = ConsumeParams.newBuilder()
            .setPurchaseToken(purchaseToken)
            .build()

        client.consumeAsync(consumeParams) { billingResult, _ ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val creditsToAdd = creditsForProductId(productId)
                _purchasedCreditsEvents.tryEmit(creditsToAdd)
                onCreditsPurchased?.invoke(creditsToAdd)
                _state.update {
                    it.copy(
                        statusMessage = "Added $creditsToAdd Sparring Credits to your balance!"
                    )
                }
            } else {
                Log.w(TAG, "consumeAsync failed: ${billingResult.responseCode} ${billingResult.debugMessage}")
            }
        }
    }

    private fun verifyPurchaseWithBackend(
        purchaseToken: String,
        productId: String,
        productType: String
    ) {
        if (purchaseToken.isBlank()) return
        ioScope.launch {
            runCatching {
                if (FirebaseApp.getApps(appContext).isEmpty()) return@runCatching
                val projectId = FirebaseApp.getInstance().options.projectId?.trim().orEmpty()
                if (projectId.isBlank()) return@runCatching
                val appCheckToken = suspendCancellableCoroutine<String?> { cont ->
                    runCatching {
                        FirebaseAppCheck.getInstance().getAppCheckToken(false)
                            .addOnSuccessListener { result ->
                                if (cont.isActive) cont.resume(result.token)
                            }
                            .addOnFailureListener {
                                if (cont.isActive) cont.resume(null)
                            }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                } ?: return@runCatching

                val endpoint = "https://us-west2-$projectId.cloudfunctions.net/verifyPlayPurchase"
                val payload = JSONObject().apply {
                    put("packageName", appContext.packageName)
                    put("productId", productId)
                    put("purchaseToken", purchaseToken)
                    put("productType", productType)
                }
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("X-Firebase-AppCheck", appCheckToken)
                }
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(payload.toString())
                }
                val code = conn.responseCode
                conn.disconnect()
                Log.d(TAG, "Play purchase backend verification status for $productId: HTTP $code")
            }.onFailure { err ->
                Log.d(TAG, "Optional backend purchase check skipped: ${err.message}")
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
        ioScope.cancel()
        runCatching {
            billingClient?.endConnection()
        }
    }

    companion object {
        private const val TAG = "ColosseumBillingManager"
        const val PRODUCT_CRUCIBLE_UNLOCK = "crucible_full_unlock"
        const val PRODUCT_PASS_MONTHLY = "narcistos_pass_monthly"
        const val PRODUCT_CREDITS_100 = "credits_100_pack"
        const val PRODUCT_CREDITS_500 = "credits_500_pack"
        const val PRODUCT_CREDITS_1500 = "credits_1500_pack"

        const val DEFAULT_CRUCIBLE_PRICE = "$2.99"
        const val DEFAULT_PASS_PRICE = "$4.99/mo"
        const val DEFAULT_100_PRICE = "$0.99"
        const val DEFAULT_500_PRICE = "$3.99"
        const val DEFAULT_1500_PRICE = "$9.99"

        fun creditsForProductId(productId: String): Int = when (productId) {
            PRODUCT_CREDITS_1500 -> 1500
            PRODUCT_CREDITS_500 -> 500
            else -> 100
        }
    }
}
