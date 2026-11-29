package com.example.greek_card_deck.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.greek_card_deck.R
import com.example.greek_card_deck.audio.LocalGameAudio
import com.example.greek_card_deck.audio.SfxType
import com.example.greek_card_deck.model.AiDifficulty
import com.example.greek_card_deck.model.Card
import com.example.greek_card_deck.model.Deck
import com.example.greek_card_deck.model.GameMode
import com.example.greek_card_deck.model.GameState
import com.example.greek_card_deck.model.Player
import com.example.greek_card_deck.ui.components.ArenaTopHud
import com.example.greek_card_deck.ui.components.CardImage
import com.example.greek_card_deck.ui.components.PlayerArea

private val GoldHighlight = Color(0xFFFFECA8)
private val GoldPrimary = Color(0xFFD4AF37)
private val GoldDeep = Color(0xFF8C6218)
private val CreamText = Color(0xFFFFF8E7)
private val MutedGoldText = Color(0xFFD9C38C)

private val GoldBorderBrush = Brush.linearGradient(
    colors = listOf(GoldHighlight, GoldPrimary, GoldDeep, GoldPrimary)
)

@Composable
fun MainMenuScreen(
    onPlayVsHuman: () -> Unit,
    onPlayVsAi: () -> Unit,
    onOpenMuseum: () -> Unit,
    onShowHelp: () -> Unit,
    onShowSettings: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val context = LocalContext.current
    val audio = LocalGameAudio.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val sendFeedback = {
        audio?.playSfx(SfxType.TAP)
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

    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.title_image),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Subtle bottom-only vignette: completely transparent over the upper 58%
        // so Mount Olympus and the golden "OLYMPUS ODYSSEY" logo shine unobstructed.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.58f to Color.Transparent,
                        0.74f to Color(0x880B0907),
                        1.00f to Color(0xEB080604)
                    )
                )
        )

        if (isLandscape) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                UtilityCapsuleBar(
                    onShowHelp = {
                        audio?.playSfx(SfxType.TAP)
                        onShowHelp()
                    },
                    onShowSettings = {
                        audio?.playSfx(SfxType.TAP)
                        onShowSettings()
                    },
                    onSendFeedback = sendFeedback,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .widthIn(max = 320.dp)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 700.dp)
                        .fillMaxWidth()
                ) {
                    MythicModeCard(
                        title = "PLAY VS AI",
                        subtitle = "Solo Odyssey",
                        backgroundBrush = Brush.verticalGradient(
                            listOf(Color(0xEB33220E), Color(0xF5171007))
                        ),
                        icon = { CrossedSwordsEmblem(Modifier.size(22.dp)) },
                        onClick = {
                            audio?.playSfx(SfxType.TAP)
                            onPlayVsAi()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    MythicModeCard(
                        title = "PLAY VS HUMAN",
                        subtitle = "2-Player Duel",
                        backgroundBrush = Brush.verticalGradient(
                            listOf(Color(0xEB132333), Color(0xF50A121B))
                        ),
                        icon = { TwinShieldsEmblem(Modifier.size(22.dp)) },
                        onClick = {
                            audio?.playSfx(SfxType.TAP)
                            onPlayVsHuman()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    MythicModeCard(
                        title = "MUSEUM",
                        subtitle = "17 Legends",
                        backgroundBrush = Brush.verticalGradient(
                            listOf(Color(0xEB241D17), Color(0xF5120E0B))
                        ),
                        icon = { ParthenonTempleEmblem(Modifier.size(22.dp)) },
                        onClick = {
                            audio?.playSfx(SfxType.TAP)
                            onOpenMuseum()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(contentPadding)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 14.dp)
            ) {
                GreekSectionDivider(label = "ENTER THE ARENA")

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MythicModeCard(
                        title = "PLAY VS AI",
                        subtitle = "Solo Odyssey",
                        backgroundBrush = Brush.verticalGradient(
                            listOf(Color(0xEB35230F), Color(0xF5170F07))
                        ),
                        icon = { CrossedSwordsEmblem(Modifier.size(24.dp)) },
                        onClick = {
                            audio?.playSfx(SfxType.TAP)
                            onPlayVsAi()
                        },
                        modifier = Modifier.weight(1f)
                    )

                    MythicModeCard(
                        title = "PLAY VS HUMAN",
                        subtitle = "2-Player Duel",
                        backgroundBrush = Brush.verticalGradient(
                            listOf(Color(0xEB132536), Color(0xF50A121B))
                        ),
                        icon = { TwinShieldsEmblem(Modifier.size(24.dp)) },
                        onClick = {
                            audio?.playSfx(SfxType.TAP)
                            onPlayVsHuman()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                PantheonMuseumBanner(
                    onClick = {
                        audio?.playSfx(SfxType.TAP)
                        onOpenMuseum()
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                UtilityCapsuleBar(
                    onShowHelp = {
                        audio?.playSfx(SfxType.TAP)
                        onShowHelp()
                    },
                    onShowSettings = {
                        audio?.playSfx(SfxType.TAP)
                        onShowSettings()
                    },
                    onSendFeedback = sendFeedback,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun GreekSectionDivider(label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(0.92f)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, GoldPrimary.copy(alpha = 0.75f))
                    )
                )
        )
        Text(
            text = "  ❖  $label  ❖  ",
            color = GoldHighlight,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(GoldPrimary.copy(alpha = 0.75f), Color.Transparent)
                    )
                )
        )
    }
}

@Composable
private fun MythicModeCard(
    title: String,
    subtitle: String,
    backgroundBrush: Brush,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(74.dp)
            .clip(shape)
            .background(backgroundBrush)
            .border(BorderStroke(1.4.dp, GoldBorderBrush), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            icon()
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = title,
                color = CreamText,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.7.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = subtitle,
            color = MutedGoldText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun PantheonMuseumBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xED221B14), Color(0xF515110D), Color(0xED221B14))
                )
            )
            .border(BorderStroke(1.2.dp, GoldBorderBrush), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp)
    ) {
        ParthenonTempleEmblem(modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "PANTHEON MUSEUM",
                color = GoldHighlight,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
            Text(
                text = "Explore All 17 Mythic Cards & Legends",
                color = CreamText.copy(alpha = 0.78f),
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "›",
            color = GoldHighlight,
            fontSize = 22.sp,
            fontWeight = FontWeight.Light
        )
    }
}

@Composable
private fun UtilityCapsuleBar(
    onShowHelp: () -> Unit,
    onShowSettings: () -> Unit,
    onSendFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(IntrinsicSize.Min)
            .clip(shape)
            .background(Color(0xBD13100D))
            .border(BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.42f)), shape)
    ) {
        UtilityCapsuleItem(
            label = "How to Play",
            onClick = onShowHelp,
            modifier = Modifier.weight(1f)
        )
        UtilityDivider()
        UtilityCapsuleItem(
            label = "Settings",
            onClick = onShowSettings,
            modifier = Modifier.weight(1f)
        )
        UtilityDivider()
        UtilityCapsuleItem(
            label = "Feedback",
            onClick = onSendFeedback,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun UtilityCapsuleItem(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 6.dp)
    ) {
        Text(
            text = label,
            color = CreamText.copy(alpha = 0.9f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.3.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun UtilityDivider() {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .padding(vertical = 8.dp)
            .width(1.dp)
            .background(GoldPrimary.copy(alpha = 0.32f))
    )
}

@Composable
private fun CrossedSwordsEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.095f

        // Blade 1 (bottom-left to top-right)
        drawLine(
            color = GoldHighlight,
            start = Offset(w * 0.18f, h * 0.82f),
            end = Offset(w * 0.84f, h * 0.16f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        // Crossguard 1
        drawLine(
            color = GoldPrimary,
            start = Offset(w * 0.18f, h * 0.62f),
            end = Offset(w * 0.38f, h * 0.82f),
            strokeWidth = stroke * 0.9f,
            cap = StrokeCap.Round
        )

        // Blade 2 (bottom-right to top-left)
        drawLine(
            color = GoldHighlight,
            start = Offset(w * 0.82f, h * 0.82f),
            end = Offset(w * 0.16f, h * 0.16f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        // Crossguard 2
        drawLine(
            color = GoldPrimary,
            start = Offset(w * 0.62f, h * 0.82f),
            end = Offset(w * 0.82f, h * 0.62f),
            strokeWidth = stroke * 0.9f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun TwinShieldsEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.085f, join = StrokeJoin.Round)

        // Back right hoplite shield
        drawCircle(
            color = GoldPrimary.copy(alpha = 0.85f),
            radius = w * 0.31f,
            center = Offset(w * 0.62f, h * 0.48f),
            style = stroke
        )
        // Front left hoplite shield
        val leftCenter = Offset(w * 0.39f, h * 0.52f)
        drawCircle(
            color = Color(0xFF102030),
            radius = w * 0.33f,
            center = leftCenter
        )
        drawCircle(
            color = GoldHighlight,
            radius = w * 0.33f,
            center = leftCenter,
            style = stroke
        )
        // Spartan lambda chevron inside front shield
        val chevron = Path().apply {
            moveTo(leftCenter.x - w * 0.12f, leftCenter.y + h * 0.11f)
            lineTo(leftCenter.x, leftCenter.y - h * 0.12f)
            lineTo(leftCenter.x + w * 0.12f, leftCenter.y + h * 0.11f)
        }
        drawPath(
            path = chevron,
            color = GoldHighlight,
            style = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun ParthenonTempleEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = w * 0.075f

        // Triangular pediment roof
        val roof = Path().apply {
            moveTo(w * 0.10f, h * 0.36f)
            lineTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.90f, h * 0.36f)
            close()
        }
        drawPath(
            path = roof,
            color = GoldHighlight,
            style = Stroke(width = strokeWidth, join = StrokeJoin.Round)
        )

        // Four Doric columns
        val colPositions = listOf(0.22f, 0.41f, 0.59f, 0.78f)
        colPositions.forEach { xFrac ->
            drawLine(
                color = GoldPrimary,
                start = Offset(w * xFrac, h * 0.40f),
                end = Offset(w * xFrac, h * 0.78f),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Square
            )
        }

        // Stylobate steps
        drawRect(
            color = GoldHighlight,
            topLeft = Offset(w * 0.10f, h * 0.80f),
            size = Size(w * 0.80f, h * 0.09f)
        )
    }
}

@Composable
fun DifficultySelectionScreen(
    onDifficultySelected: (AiDifficulty) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.title_image),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.58f to Color.Transparent,
                        0.74f to Color(0x8E0B0907),
                        1.00f to Color(0xEE080604)
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(contentPadding)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
        ) {
            GreekSectionDivider(label = "SELECT AI DIFFICULTY")

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                DifficultyPlaque(
                    title = "EASY",
                    rankLabel = "Mortal",
                    accentColor = Color(0xFF81C784),
                    backgroundBrush = Brush.verticalGradient(
                        listOf(Color(0xEB14291A), Color(0xF50B160E))
                    ),
                    onClick = { onDifficultySelected(AiDifficulty.EASY) },
                    modifier = Modifier.weight(1f)
                )
                DifficultyPlaque(
                    title = "NORMAL",
                    rankLabel = "Hero",
                    accentColor = GoldHighlight,
                    backgroundBrush = Brush.verticalGradient(
                        listOf(Color(0xEB33230E), Color(0xF5171007))
                    ),
                    onClick = { onDifficultySelected(AiDifficulty.NORMAL) },
                    modifier = Modifier.weight(1f)
                )
                DifficultyPlaque(
                    title = "HARD",
                    rankLabel = "Olympian",
                    accentColor = Color(0xFFEF9A9A),
                    backgroundBrush = Brush.verticalGradient(
                        listOf(Color(0xEB361313), Color(0xF51A0909))
                    ),
                    onClick = { onDifficultySelected(AiDifficulty.HARD) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val backShape = RoundedCornerShape(50)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(backShape)
                    .background(Color(0xBD13100D))
                    .border(BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)), backShape)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 28.dp, vertical = 9.dp)
            ) {
                Text(
                    text = "← Back to Main Menu",
                    color = CreamText.copy(alpha = 0.9f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun DifficultyPlaque(
    title: String,
    rankLabel: String,
    accentColor: Color,
    backgroundBrush: Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(76.dp)
            .clip(shape)
            .background(backgroundBrush)
            .border(
                BorderStroke(
                    1.3.dp,
                    Brush.verticalGradient(listOf(accentColor, GoldPrimary.copy(alpha = 0.65f)))
                ),
                shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Text(
            text = title,
            color = accentColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = rankLabel,
            color = CreamText.copy(alpha = 0.85f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun GameOverScreen(
    winnerName: String,
    onPlayAgain: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDefeat = winnerName == "AI"
    val plaqueShape = RoundedCornerShape(22.dp)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(20.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .clip(plaqueShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xF2241A10), Color(0xF8120D08))
                    )
                )
                .border(BorderStroke(1.6.dp, GoldBorderBrush), plaqueShape)
                .padding(horizontal = 28.dp, vertical = 30.dp)
        ) {
            GreekSectionDivider(label = if (isDefeat) "FALLEN IN BATTLE" else "VICTORY OF OLYMPUS")

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = when (winnerName) {
                    "AI" -> "DEFEAT"
                    "No one" -> "DRAW"
                    else -> "${winnerName.uppercase()} WINS!"
                },
                fontSize = 26.sp,
                color = if (isDefeat) Color(0xFFEF9A9A) else GoldHighlight,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.4.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = when (winnerName) {
                    "AI" -> "The gods of Olympus prevailed this day."
                    "No one" -> "Both champions fell at the exact same moment!"
                    else -> "Crowned champion of Mount Olympus!"
                },
                color = CreamText.copy(alpha = 0.82f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(26.dp))

            val playAgainShape = RoundedCornerShape(14.dp)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .clip(playAgainShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFFFD54F), Color(0xFFD49A1A))
                        )
                    )
                    .border(BorderStroke(1.2.dp, GoldHighlight), playAgainShape)
                    .clickable(onClick = onPlayAgain)
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = "PLAY AGAIN",
                    color = Color(0xFF231400),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
            }

            if (winnerName == "Player 1" || winnerName == "Player 2") {
                Spacer(modifier = Modifier.height(12.dp))
                val shareShape = RoundedCornerShape(14.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .clip(shareShape)
                        .background(Color(0xEB1E2A1E))
                        .border(BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.7f)), shareShape)
                        .clickable {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "I just won Olympus Odyssey as $winnerName! I am the champion of the gods! #OlympusOdyssey"
                                )
                                type = "text/plain"
                            }
                            val shareIntent = Intent.createChooser(sendIntent, "Share Your Victory")
                            context.startActivity(shareIntent)
                        }
                        .padding(vertical = 10.dp)
                ) {
                    Icon(
                        painter = painterResource(id = android.R.drawable.ic_menu_share),
                        contentDescription = null,
                        tint = GoldHighlight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "SHARE VICTORY",
                        color = CreamText,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
            }
        }
    }
}

private val DialogSurfaceColor = Color(0xF71B150E)

@Composable
fun HelpDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurfaceColor,
        titleContentColor = GoldHighlight,
        textContentColor = CreamText,
        title = {
            Text(
                text = "❖  How to Play  ❖",
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "1. Select a Card: Browse your 17-card hand, tap any card to view it enlarged, and tap Confirm Card to deploy it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CreamText
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "2. Battle & Inspect: Players take turns attacking to reduce the opponent's HP to 0. Tap any active card in the arena to enlarge and inspect it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CreamText
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "3. Special Powers:\n" +
                        "• Alexiores: Armor reduces all incoming attack damage by 20.\n" +
                        "• Anicetus: Reflects damage taken back to the attacker.\n" +
                        "• Hades: Once per card, bring one fallen card from your graveyard back into your hand.\n" +
                        "• Hephaestus: Once per card, freeze the opponent's card so it skips 1 round.\n" +
                        "• Koalemos: Spin the 1–10× Wheel of Fate and tap STOP to lock your punches (10–100 damage).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CreamText
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "4. Pantheon Museum: Explore all 17 cards and read each deity or monster's Greek mythology legend from the Main Menu!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CreamText
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "5. Victory: When a card is defeated, its owner selects a new one. The last player with cards remaining wins!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CreamText
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldPrimary,
                    contentColor = Color(0xFF231400)
                )
            ) {
                Text("Got it!", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun SettingsDialog(
    isMusicEnabled: Boolean,
    onMusicChanged: (Boolean) -> Unit,
    isSoundEnabled: Boolean,
    onSoundChanged: (Boolean) -> Unit,
    isVibrationEnabled: Boolean,
    onVibrationChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurfaceColor,
        titleContentColor = GoldHighlight,
        textContentColor = CreamText,
        title = {
            Text(
                text = "❖  Settings  ❖",
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SettingToggleRow(
                    title = "Music",
                    subtitle = "Ancient Greek lyre & battle soundtrack",
                    checked = isMusicEnabled,
                    onCheckedChange = onMusicChanged
                )
                SettingToggleRow(
                    title = "Sound Effects",
                    subtitle = "Card taps, wheel spins, attacks, and powers",
                    checked = isSoundEnabled,
                    onCheckedChange = onSoundChanged
                )
                SettingToggleRow(
                    title = "Vibrations",
                    subtitle = "Haptic feedback on attacks, damage, and wheel spins",
                    checked = isVibrationEnabled,
                    onCheckedChange = onVibrationChanged
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldPrimary,
                    contentColor = Color(0xFF231400)
                )
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = CreamText,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MutedGoldText
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF231400),
                checkedTrackColor = GoldPrimary,
                uncheckedThumbColor = MutedGoldText,
                uncheckedTrackColor = Color(0xFF2D251C)
            )
        )
    }
}

@Composable
fun GraveyardReviveDialog(
    graveyard: List<Card>,
    onSelectCard: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DialogSurfaceColor,
        titleContentColor = GoldHighlight,
        textContentColor = CreamText,
        title = {
            Text(
                text = "💀 Underworld Revival",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Tap a fallen hero to bring back into your hand at full HP:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CreamText,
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
                                        BorderStroke(1.5.dp, Color(0xFFCE93D8)),
                                        RoundedCornerShape(8.dp)
                                    )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = card.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldHighlight,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedGoldText)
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
        containerColor = DialogSurfaceColor,
        titleContentColor = GoldHighlight,
        textContentColor = CreamText,
        title = {
            Text(
                text = "Retreat from Arena?",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Text(
                text = "Your current match progress will be lost.",
                color = CreamText
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmExit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFB71C1C),
                    contentColor = CreamText
                )
            ) {
                Text("Leave Match", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Stay", color = GoldHighlight)
            }
        }
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun MainMenuPortraitPreview() {
    MainMenuScreen(
        onPlayVsHuman = {},
        onPlayVsAi = {},
        onOpenMuseum = {},
        onShowHelp = {},
        onShowSettings = {},
        contentPadding = PaddingValues(top = 28.dp, bottom = 20.dp)
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun DifficultySelectionPreview() {
    DifficultySelectionScreen(
        onDifficultySelected = {},
        onBack = {},
        contentPadding = PaddingValues(top = 28.dp, bottom = 20.dp)
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun ArenaGameplayPreview() {
    val zeus = Deck.UNIQUE_CARD_TEMPLATES.first { it.name == "Zeus" }
    val hades = Deck.UNIQUE_CARD_TEMPLATES.first { it.name == "Hades" }.withDamage(40)
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.game_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x42120D07))
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 28.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ArenaTopHud(
                gameState = GameState.PLAYER1_TURN,
                gameMode = GameMode.PLAYER_VS_AI,
                gameMessage = "Player 1's Turn: Zeus vs Hades",
                navButtonLabel = "← Retreat",
                onNavButtonClick = {},
                onOpenSettings = {}
            )
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceAround
            ) {
                PlayerArea(
                    player = Player.PLAYER1,
                    currentCard = zeus,
                    hand = Deck.UNIQUE_CARD_TEMPLATES.take(14),
                    graveyardCount = 2,
                    isCurrentTurn = true,
                    gameState = GameState.PLAYER1_TURN,
                    gameMode = GameMode.PLAYER_VS_AI,
                    isHandRevealedInPvp = true,
                    onRevealHand = {},
                    onCardSelectedFromHand = {},
                    onAttackSelected = {},
                    showDamageText = false,
                    damageAmount = null,
                    isTakingDamage = false,
                    isAiControlled = false,
                    modifier = Modifier.weight(1f)
                )
                PlayerArea(
                    player = Player.PLAYER2,
                    currentCard = hades,
                    hand = Deck.UNIQUE_CARD_TEMPLATES.take(12),
                    graveyardCount = 4,
                    isCurrentTurn = false,
                    gameState = GameState.PLAYER1_TURN,
                    gameMode = GameMode.PLAYER_VS_AI,
                    isHandRevealedInPvp = true,
                    onRevealHand = {},
                    onCardSelectedFromHand = {},
                    onAttackSelected = {},
                    showDamageText = false,
                    damageAmount = null,
                    isTakingDamage = false,
                    isAiControlled = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}


