package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MessageEntity
import com.example.data.local.MessageRole
import com.example.ui.theme.AmberFallacy
import com.example.ui.theme.AmberSurface
import com.example.ui.theme.CobaltJudo
import com.example.ui.theme.CobaltSurface
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonDim
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SageCalm
import com.example.ui.theme.SageSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MessageRow(message: MessageEntity) {
    val isUser = message.parsedRole == MessageRole.USER

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(if (isUser) "user_message_card" else "narcistos_message_card"),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        if (isUser) {
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.widthIn(max = 620.dp)
            ) {
                Text(
                    text = stringResource(R.string.speaker_gladiator),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.padding(end = 6.dp, bottom = 4.dp)
                )
                Surface(
                    color = ObsidianElevated,
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = 16.dp,
                        bottomEnd = 4.dp
                    ),
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.Start,
                modifier = Modifier.widthIn(max = 680.dp)
            ) {
                Text(
                    text = stringResource(R.string.speaker_narcistos),
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonAccent.copy(alpha = 0.9f),
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(
                        topStart = 4.dp,
                        topEnd = 16.dp,
                        bottomStart = 16.dp,
                        bottomEnd = 16.dp
                    ),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                val strokePx = 3.dp.toPx()
                                drawRect(
                                    color = CrimsonAccent,
                                    size = Size(strokePx, size.height)
                                )
                            }
                            .padding(start = 19.dp, top = 16.dp, end = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = message.content,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )

                        if (!message.steelman.isNullOrBlank()) {
                            Surface(
                                color = CobaltSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CobaltJudo.copy(alpha = 0.42f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "STEELMAN RECONSTRUCTION",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CobaltJudo
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = message.steelman,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary.copy(alpha = 0.92f)
                                    )
                                }
                            }
                        }

                        val fallacies = message.parsedFallacies
                        val hasMetaTags = !message.judoTechnique.isNullOrBlank() ||
                            fallacies.isNotEmpty() ||
                            message.isRepetition ||
                            message.isDefiniteRedirect ||
                            message.heldSticky

                        if (hasMetaTags) {
                            HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.75f))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!message.judoTechnique.isNullOrBlank()) {
                                    JudoMetaTag(
                                        label = "Judo: ${message.judoTechnique}",
                                        icon = Icons.Outlined.Bolt,
                                        contentColor = CrimsonAccent,
                                        containerColor = CrimsonDim.copy(alpha = 0.7f),
                                        tagModifier = Modifier.testTag("judo_move_tag")
                                    )
                                }
                                fallacies.forEach { fallacy ->
                                    JudoMetaTag(
                                        label = fallacy,
                                        icon = Icons.Outlined.WarningAmber,
                                        contentColor = AmberFallacy,
                                        containerColor = AmberSurface
                                    )
                                }
                                if (message.isRepetition) {
                                    JudoMetaTag(
                                        label = "Loop / Repetition",
                                        icon = Icons.Outlined.Repeat,
                                        contentColor = AmberFallacy,
                                        containerColor = AmberSurface
                                    )
                                }
                                if (message.isDefiniteRedirect) {
                                    JudoMetaTag(
                                        label = "Legitimate Pivot",
                                        icon = Icons.Outlined.CheckCircle,
                                        contentColor = SageCalm,
                                        containerColor = SageSurface
                                    )
                                }
                                if (message.heldSticky) {
                                    JudoMetaTag(
                                        label = "Level Held (2-Turn Rule)",
                                        icon = Icons.Outlined.Lock,
                                        contentColor = CobaltJudo,
                                        containerColor = CobaltSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JudoMetaTag(
    label: String,
    icon: ImageVector,
    contentColor: Color,
    containerColor: Color,
    tagModifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.42f)),
        modifier = tagModifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor
            )
        }
    }
}
