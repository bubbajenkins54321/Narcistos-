package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

data class Axiom(
    val quote: String,
    val authorOrTradition: String,
    val conceptTag: String
)

object Axioms {
    val all: List<Axiom> = listOf(
        Axiom(
            quote = "The unexamined premise is a self-inflicted wound.",
            authorOrTradition = "Socrates",
            conceptTag = "Critical Thinking"
        ),
        Axiom(
            quote = "Amor Fati: Do not merely endure the storm, love it.",
            authorOrTradition = "Friedrich Nietzsche",
            conceptTag = "Stoic Vigor"
        ),
        Axiom(
            quote = "You have power over your mind, not outside events. Grasp this, and you find invulnerability.",
            authorOrTradition = "Marcus Aurelius",
            conceptTag = "Citadel"
        ),
        Axiom(
            quote = "An emotional insult is merely a confession that reason has fled.",
            authorOrTradition = "Stoic Detachment",
            conceptTag = "Word Judo"
        ),
        Axiom(
            quote = "He who has a why to live can bear almost any how.",
            authorOrTradition = "Friedrich Nietzsche",
            conceptTag = "Purpose"
        ),
        Axiom(
            quote = "Throwing an ad hominem is waving the white flag on your own argument.",
            authorOrTradition = "Cynical Sage",
            conceptTag = "Fallacy Hunter"
        ),
        Axiom(
            quote = "A conviction is a more dangerous enemy of truth than a lie.",
            authorOrTradition = "Friedrich Nietzsche",
            conceptTag = "Epistemology"
        ),
        Axiom(
            quote = "Steelman your opponent before you shatter their conclusion.",
            authorOrTradition = "Analytical Rigor",
            conceptTag = "Word Judo"
        ),
        Axiom(
            quote = "We suffer more often in imagination than in reality.",
            authorOrTradition = "Seneca",
            conceptTag = "Clarity"
        ),
        Axiom(
            quote = "The obstacle is the way—unless you are merely rationalizing hesitation.",
            authorOrTradition = "Marcus Aurelius",
            conceptTag = "Action"
        ),
        Axiom(
            quote = "You cannot dismantle a prison by decorating the bars.",
            authorOrTradition = "Diogenes of Sinope",
            conceptTag = "Cynic Razor"
        ),
        Axiom(
            quote = "It is the mark of an educated mind to entertain a thought without accepting it.",
            authorOrTradition = "Aristotle",
            conceptTag = "Skepticism"
        )
    )
}

@Composable
fun AxiomBanner(
    modifier: Modifier = Modifier
) {
    var currentIndex by rememberSaveable { mutableIntStateOf(0) }
    val currentAxiom = Axioms.all[currentIndex % Axioms.all.size]

    val cycleToNext = {
        currentIndex = (currentIndex + 1) % Axioms.all.size
    }

    Surface(
        color = ObsidianElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                drawRect(
                    color = CrimsonAccent,
                    topLeft = Offset.Zero,
                    size = Size(3.dp.toPx(), size.height)
                )
            }
            .clickable(onClick = cycleToNext)
            .testTag("axiom_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.FormatQuote,
                    contentDescription = null,
                    tint = CrimsonAccent,
                    modifier = Modifier
                        .size(20.dp)
                        .padding(top = 2.dp)
                )

                AnimatedContent(
                    targetState = currentAxiom,
                    transitionSpec = {
                        (slideInVertically { height -> height / 2 } + fadeIn())
                            .togetherWith(slideOutVertically { height -> -height / 2 } + fadeOut())
                    },
                    label = "axiom_transition"
                ) { axiom ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = CrimsonAccent.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(0.5.dp, CrimsonAccent.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "AXIOM • ${axiom.conceptTag.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonAccent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "— ${axiom.authorOrTradition}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("axiom_author")
                            )
                        }

                        Text(
                            text = "\"${axiom.quote}\"",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontStyle = FontStyle.Italic
                            ),
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("axiom_quote")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            IconButton(
                onClick = cycleToNext,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("axiom_cycle_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.axiom_cycle_cd),
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
