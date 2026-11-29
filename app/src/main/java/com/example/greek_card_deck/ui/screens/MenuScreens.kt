package com.example.greek_card_deck.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.greek_card_deck.R
import com.example.greek_card_deck.model.AiDifficulty
import com.example.greek_card_deck.model.Card
import com.example.greek_card_deck.ui.components.CardImage

@Composable
fun MainMenuScreen(
    onPlayVsHuman: () -> Unit,
    onPlayVsAi: () -> Unit,
    onShowHelp: () -> Unit,
    onShowSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Image(
            painter = painterResource(id = R.drawable.title_image),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 36.dp)
        ) {
            Button(
                onClick = onPlayVsHuman,
                modifier = Modifier.fillMaxWidth(0.7f)
            ) {
                Text("Play vs Human")
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onPlayVsAi,
                modifier = Modifier.fillMaxWidth(0.7f)
            ) {
                Text("Play vs AI")
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onShowHelp,
                modifier = Modifier.fillMaxWidth(0.7f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF90EE90),
                    contentColor = Color.Black
                )
            ) {
                Text("How to Play")
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onShowSettings,
                modifier = Modifier.fillMaxWidth(0.7f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE0E0E0),
                    contentColor = Color(0xFF212121)
                )
            ) {
                Text("Settings")
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                        data = "mailto:olympus.odyssey.dev@gmail.com".toUri()
                        putExtra(Intent.EXTRA_SUBJECT, "Olympus Odyssey Feedback")
                    }
                    try {
                        context.startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(
                            context,
                            "No email app installed (olympus.odyssey.dev@gmail.com)",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            ) {
                Text("Send Feedback", color = Color.White)
            }
        }
    }
}

@Composable
fun DifficultySelectionScreen(
    onDifficultySelected: (AiDifficulty) -> Unit,
    onBack: () -> Unit,
    glassColor: Color,
    glassBorder: Color,
    graphiteColor: Color,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(id = R.drawable.title_image),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .background(glassColor, RoundedCornerShape(24.dp))
                .border(BorderStroke(1.dp, glassBorder), RoundedCornerShape(24.dp))
                .padding(32.dp)
        ) {
            Text(
                text = "Choose Difficulty",
                style = MaterialTheme.typography.headlineMedium,
                color = graphiteColor,
                modifier = Modifier.padding(bottom = 24.dp),
                fontWeight = FontWeight.SemiBold
            )

            Button(
                onClick = { onDifficultySelected(AiDifficulty.EASY) },
                modifier = Modifier.fillMaxWidth(0.7f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFC8E6C9),
                    contentColor = Color(0xFF2E7D32)
                )
            ) {
                Text("Easy", fontWeight = FontWeight.Medium)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = { onDifficultySelected(AiDifficulty.NORMAL) },
                modifier = Modifier.fillMaxWidth(0.7f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFF9C4),
                    contentColor = Color(0xFFF57F17)
                )
            ) {
                Text("Normal", fontWeight = FontWeight.Medium)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = { onDifficultySelected(AiDifficulty.HARD) },
                modifier = Modifier.fillMaxWidth(0.7f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFCDD2),
                    contentColor = Color(0xFFC62828)
                )
            ) {
                Text("Hard", fontWeight = FontWeight.Medium)
            }

            Spacer(modifier = Modifier.height(24.dp))

            TextButton(onClick = onBack) {
                Text("Back", color = graphiteColor.copy(alpha = 0.7f))
            }
        }
    }
}

@Composable
fun GameOverScreen(
    winnerName: String,
    onPlayAgain: () -> Unit,
    glassColor: Color,
    glassBorder: Color,
    graphiteColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(id = R.drawable.game_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(16.dp)
                .background(glassColor, RoundedCornerShape(24.dp))
                .border(BorderStroke(1.dp, glassBorder), RoundedCornerShape(24.dp))
                .padding(32.dp)
        ) {
            Text(
                text = "GAME OVER",
                style = MaterialTheme.typography.headlineLarge,
                color = graphiteColor,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = when (winnerName) {
                    "AI" -> "You Lost!"
                    "No one" -> "It's a Draw!"
                    else -> "$winnerName Wins!"
                },
                style = MaterialTheme.typography.headlineMedium,
                color = Color(0xFF3E2723),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onPlayAgain,
                modifier = Modifier.fillMaxWidth(0.8f)
            ) {
                Text("Play Again")
            }

            if (winnerName == "Player 1" || winnerName == "Player 2") {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "I just won Olympus Odyssey as $winnerName! I am the champion of the gods! #OlympusOdyssey"
                            )
                            type = "text/plain"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, "Share Your Victory")
                        context.startActivity(shareIntent)
                    },
                    modifier = Modifier.fillMaxWidth(0.8f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4CAF50),
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        painter = painterResource(id = android.R.drawable.ic_menu_share),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Share Victory")
                }
            }
        }
    }
}

@Composable
fun HelpDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("How to Play Olympus Odyssey") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "1. Select a Card: Each player chooses a mythological figure from their 17-card hand.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "2. Battle & Inspect: Players take turns attacking to reduce the opponent's HP to 0. Tap any active card on the table to enlarge and inspect it.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "3. Special Powers:\n" +
                        "• Alexiores: Armor reduces all incoming attack damage by 20.\n" +
                        "• Anicetus: Reflects damage taken back to the attacker.\n" +
                        "• Hades: Once per card, bring one fallen card from your graveyard back into your hand.\n" +
                        "• Hephaestus: Once per card, freeze the opponent's card so it skips 1 round.\n" +
                        "• Koalemos: Spin the 1–10× Wheel of Fate before striking (10–100 damage).",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "4. Victory: When a card is defeated, its owner selects a new one. The last player with cards remaining wins!",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Got it!")
            }
        }
    )
}

@Composable
fun SettingsDialog(
    isVibrationEnabled: Boolean,
    onVibrationChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings") },
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Vibrations",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Haptic feedback on attacks, damage, and wheel spins",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isVibrationEnabled,
                    onCheckedChange = onVibrationChanged
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

@Composable
fun GraveyardReviveDialog(
    graveyard: List<Card>,
    onSelectCard: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("💀 Underworld Revival") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Tap a fallen hero to bring back into your hand at full HP:",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(
                        items = graveyard,
                        key = { _, card -> card.instanceId }
                    ) { index, card ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { onSelectCard(index) }
                                .padding(2.dp)
                        ) {
                            CardImage(
                                card = card,
                                modifier = Modifier
                                    .size(96.dp, 144.dp)
                                    .border(
                                        BorderStroke(1.5.dp, Color(0xFFAB47BC)),
                                        RoundedCornerShape(8.dp)
                                    )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = card.name,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ExitMatchConfirmDialog(
    onConfirmExit: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Return to Main Menu?") },
        text = { Text("Your current match progress will be lost.") },
        confirmButton = {
            Button(
                onClick = onConfirmExit,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Leave Match")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
