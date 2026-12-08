package com.example.ui.colosseum

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.colosseum.ColosseumDuelState
import com.example.data.colosseum.ColosseumProfile
import com.example.data.colosseum.DuelTurn
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonDim
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ColosseumDuelScreen(
    duelState: ColosseumDuelState,
    profile: ColosseumProfile,
    onSendArgument: (String) -> Unit,
    onExitDuel: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onExitDuel()
    }

    var argumentInput by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(duelState.turns.size) {
        if (duelState.turns.isNotEmpty()) {
            listState.animateScrollToItem(duelState.turns.lastIndex)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianBg, Color(0xFF140B10), ObsidianBg)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            DuelHeader(
                duel = duelState,
                onExit = onExitDuel
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item(key = "axiom_header") {
                    Surface(
                        color = CrimsonDim.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SportsKabaddi,
                                    contentDescription = null,
                                    tint = CrimsonAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "1-ON-1 DIALECTIC DUEL • ${duelState.room.title.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CrimsonAccent
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "“${duelState.challengeAxiom}”",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        }
                    }
                }

                if (duelState.turns.isEmpty() && !duelState.isEvaluatingTurn && !duelState.isFinished) {
                    item(key = "user_opens_battle_banner") {
                        Surface(
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 760.dp)
                                .testTag("user_opens_battle_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "YOUR OPENING MOVE",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Black,
                                    color = CrimsonAccent
                                )
                                Text(
                                    text = "You set the axiom. ${duelState.opponentName} will not start the conversation—deliver Round 1 below to open the battle.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                items(
                    items = duelState.turns,
                    key = { "${it.turnNumber}_${it.isUser}_${it.speakerName}" }
                ) { turn ->
                    DuelTurnCard(turn = turn, profile = profile)
                }

                if (duelState.isEvaluatingTurn) {
                    item(key = "opponent_thinking") {
                        DuelEvaluatingCard(opponentName = duelState.opponentName)
                    }
                }

                duelState.errorMessage?.let { err ->
                    item(key = "duel_error_card") {
                        Surface(
                            color = CrimsonDim,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 760.dp)
                                .testTag("duel_error_banner")
                        ) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                if (duelState.isFinished) {
                    item(key = "duel_outcome_card") {
                        DuelOutcomeCard(
                            duel = duelState,
                            profile = profile,
                            onReturnToLobby = onExitDuel
                        )
                    }
                }
            }

            if (!duelState.isFinished) {
                DuelBottomInput(
                    inputText = argumentInput,
                    onInputChanged = { argumentInput = it },
                    isEvaluating = duelState.isEvaluatingTurn,
                    currentRound = duelState.currentRound,
                    onSend = {
                        if (argumentInput.isNotBlank()) {
                            onSendArgument(argumentInput)
                            argumentInput = ""
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun DuelHeader(
    duel: ColosseumDuelState,
    onExit: () -> Unit
) {
    Surface(
        color = ObsidianSurface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onExit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("exit_duel_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Exit duel",
                            tint = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "VS ${duel.opponentName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = duel.opponentRank,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                Surface(
                    color = ObsidianElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "R${duel.currentRound}/${duel.maxRounds}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = CrimsonAccent
                        )
                        HorizontalDivider(
                            modifier = Modifier
                                .height(14.dp)
                                .width(1.dp),
                            color = ObsidianBorder
                        )
                        Text(
                            text = "YOU ${duel.userScore}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "-",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Text(
                            text = "${duel.opponentScore} OPP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DuelTurnCard(
    turn: DuelTurn,
    profile: ColosseumProfile
) {
    val isUser = turn.isUser
    val cardColor = if (isUser) CrimsonDim.copy(alpha = 0.35f) else ObsidianSurface
    val borderColor = if (isUser) profile.badgeEvolutionTier.primaryColor.copy(alpha = 0.55f) else ObsidianBorder

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            Text(
                text = if (isUser) profile.username else turn.speakerName,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isUser) profile.badgeEvolutionTier.primaryColor else TextSecondary
            )
            if (isUser) {
                InlineUserRankBadge(
                    level = profile.level,
                    equippedTitle = profile.equippedTitle
                )
            }
            if (turn.scoreDelta > 0) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = ObsidianElevated
                ) {
                    Text(
                        text = "+${turn.scoreDelta} PTS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = CrimsonAccent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }

        Surface(
            color = cardColor,
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (isUser) 14.dp else 2.dp,
                bottomEnd = if (isUser) 2.dp else 14.dp
            ),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.widthIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = turn.argumentText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )

                if (!turn.judoFeedback.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = ObsidianBg.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, ObsidianBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Psychology,
                                contentDescription = null,
                                tint = CrimsonAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Technique: ${turn.judoFeedback}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DuelEvaluatingCard(opponentName: String) {
    val transition = rememberInfiniteTransition(label = "duel_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "duel_eval_alpha"
    )

    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = alpha * 0.6f)),
        modifier = Modifier.padding(top = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Psychology,
                contentDescription = null,
                tint = CrimsonAccent.copy(alpha = alpha),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "$opponentName is formulating dialectic counter…",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun DuelOutcomeCard(
    duel: ColosseumDuelState,
    profile: ColosseumProfile,
    onReturnToLobby: () -> Unit
) {
    val won = duel.userWon
    val xpGain = if (duel.xpEarned > 0) {
        "+${duel.xpEarned} XP"
    } else if (won) {
        "+160 XP"
    } else {
        "+60 XP"
    }
    val creditsGain = if (duel.creditsEarned > 0) {
        "+${duel.creditsEarned} CREDITS"
    } else if (won) {
        "+100 CREDITS"
    } else {
        "+25 CREDITS"
    }

    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(2.dp, if (won) CrimsonAccent else ObsidianBorder),
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp)
            .padding(vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (won) Icons.Filled.EmojiEvents else Icons.Filled.Security,
                contentDescription = null,
                tint = if (won) CrimsonAccent else TextMuted,
                modifier = Modifier.size(48.dp)
            )

            Text(
                text = when {
                    won && duel.isRandomBattle -> "BATTLE VICTORY"
                    won -> "VICTORY IN THE CRUCIBLE"
                    else -> "DEFEAT IN DIALECTIC"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = if (won) CrimsonAccent else TextPrimary
            )

            Text(
                text = if (won) {
                    "Your premise held the field. Final tally: ${duel.userScore} vs ${duel.opponentScore}"
                } else {
                    "Your logic buckled under cross-examination. Final tally: ${duel.userScore} vs ${duel.opponentScore}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Surface(
                color = CrimsonDim,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "REWARD: $creditsGain • $xpGain",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = CrimsonAccent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onReturnToLobby,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonAccent,
                    contentColor = ObsidianBg
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("duel_return_lobby_button")
            ) {
                Text(
                    text = if (duel.isRandomBattle) "RETURN TO CYNICAL SAGE" else "RETURN TO CRUCIBLE LOBBY",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DuelBottomInput(
    inputText: String,
    onInputChanged: (String) -> Unit,
    isEvaluating: Boolean,
    currentRound: Int,
    onSend: () -> Unit
) {
    Surface(
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = onInputChanged,
                    placeholder = {
                        Text(
                            text = "Deliver Round $currentRound counter-argument...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    },
                    singleLine = false,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSend() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CrimsonAccent,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianBg,
                        unfocusedContainerColor = ObsidianBg,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = CrimsonAccent
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("duel_argument_input")
                )

                Surface(
                    onClick = onSend,
                    enabled = inputText.isNotBlank() && !isEvaluating,
                    shape = CircleShape,
                    color = if (inputText.isNotBlank() && !isEvaluating) {
                        CrimsonAccent
                    } else {
                        ObsidianElevated
                    },
                    border = BorderStroke(
                        1.dp,
                        if (inputText.isNotBlank() && !isEvaluating) CrimsonAccent else ObsidianBorder
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("duel_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send strike",
                            tint = if (inputText.isNotBlank() && !isEvaluating) {
                                ObsidianBg
                            } else {
                                TextMuted
                            }
                        )
                    }
                }
            }
        }
    }
}
