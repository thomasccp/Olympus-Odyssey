package com.example.greek_card_deck.ui.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import com.example.greek_card_deck.util.openPlayStoreListing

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
    onShowFeedback: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val audio = LocalGameAudio.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val openFeedback = {
        audio?.playSfx(SfxType.TAP)
        onShowFeedback()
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
                    onSendFeedback = openFeedback,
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
                    onSendFeedback = openFeedback,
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

private val DialogSurfaceColor = Color(0xF717120C)
private val DialogCardColor = Color(0xCC241C13)
private const val FEEDBACK_EMAIL = "olympus.odyssey.dev@gmail.com"

private data class CodexSpecialPowerEntry(
    val cardName: String,
    val badge: String,
    val badgeColor: Color,
    val summary: String
)

private val CodexSpecialPowers = listOf(
    CodexSpecialPowerEntry(
        cardName = "Alexiores",
        badge = "🛡 ARMOR",
        badgeColor = Color(0xFF81D4FA),
        summary = "Passive divine armor reduces all incoming attack damage by 20."
    ),
    CodexSpecialPowerEntry(
        cardName = "Anicetus",
        badge = "⚡ REFLECT",
        badgeColor = Color(0xFFFFCC80),
        summary = "Reflects incoming attack damage right back onto the attacker."
    ),
    CodexSpecialPowerEntry(
        cardName = "Hades",
        badge = "💀 REVIVE",
        badgeColor = Color(0xFFCE93D8),
        summary = "Once per card, resurrects 1 fallen champion from your Graveyard to your hand at full HP."
    ),
    CodexSpecialPowerEntry(
        cardName = "Hephaestus",
        badge = "❄ FREEZE",
        badgeColor = Color(0xFF80DEEA),
        summary = "Once per card, chains the opposing card in forge-iron so it skips 1 full round."
    ),
    CodexSpecialPowerEntry(
        cardName = "Koalemos",
        badge = "🎡 SPIN",
        badgeColor = Color(0xFFFFAB91),
        summary = "Spin the Wheel of Fate and tap STOP yourself to land 1–10 punches (10–100 damage)."
    )
)

@Composable
fun HelpDialog(
    onDismiss: () -> Unit
) {
    val audio = LocalGameAudio.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("⚔ Basics", "⚡ Powers", "🏛 Modes")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 450.dp)
                .fillMaxWidth(0.93f)
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFA221A11), Color(0xFC120E09))
                    )
                )
                .border(BorderStroke(1.5.dp, GoldBorderBrush), RoundedCornerShape(20.dp))
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            // Header row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "❖  OLYMPUS BATTLE CODEX  ❖",
                        color = GoldHighlight,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = "Master the rules, divine powers & tactics",
                        color = MutedGoldText,
                        fontSize = 11.5.sp
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2A2117))
                        .border(1.dp, GoldPrimary.copy(alpha = 0.55f), CircleShape)
                        .clickable {
                            audio?.playSfx(SfxType.TAP)
                            onDismiss()
                        }
                ) {
                    Text(
                        text = "✕",
                        color = GoldHighlight,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Segmented 3-Tab Selector
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xCC0D0A07))
                    .border(1.dp, GoldDeep.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .padding(4.dp)
            ) {
                tabs.forEachIndexed { index, label ->
                    val isSelected = selectedTab == index
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (isSelected) {
                                    Brush.verticalGradient(listOf(GoldHighlight, GoldPrimary))
                                } else {
                                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                                }
                            )
                            .clickable {
                                audio?.playSfx(SfxType.TAP)
                                selectedTab = index
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) Color(0xFF231400) else MutedGoldText,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Scrollable Tab Content
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth(),
                label = "CodexTabContent"
            ) { tab ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 4.dp)
                ) {
                    when (tab) {
                        0 -> {
                            CodexStepCard(
                                stepNumber = "1",
                                title = "Inspect & Summon Your Champion",
                                body = "Each player commands all 17 Greek legends. Tap any card in your hand to preview its full portrait and attacks, then tap Confirm Card to enter the arena."
                            )
                            CodexStepCard(
                                stepNumber = "2",
                                title = "Clash in Turn-Based Duels",
                                body = "Active champions take turns striking with one of their signature attacks or special powers. Tap either active card on the battlefield anytime to enlarge and inspect it."
                            )
                            CodexStepCard(
                                stepNumber = "3",
                                title = "Outlast the Enemy Deck",
                                body = "When a card's HP reaches 0, it falls into the Graveyard and its owner summons a replacement. Eliminate every opposing card to claim victory on Mount Olympus!"
                            )
                            CodexCalloutBanner(
                                icon = "🔍",
                                title = "Quick Inspection Tip",
                                body = "Not sure how much damage an opponent's god can deal? Tap their active card on the board to view it full-size before choosing your move."
                            )
                        }
                        1 -> {
                            Text(
                                text = "Five champions wield unique mythic abilities that can swing a duel:",
                                color = MutedGoldText,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                            CodexSpecialPowers.forEach { entry ->
                                val templateCard = remember(entry.cardName) {
                                    Deck.UNIQUE_CARD_TEMPLATES.firstOrNull { it.name == entry.cardName }
                                }
                                CodexPowerCardRow(
                                    card = templateCard,
                                    entry = entry
                                )
                            }
                        }
                        else -> {
                            CodexStepCard(
                                stepNumber = "⚔",
                                title = "Solo Odyssey (Play vs AI)",
                                body = "Battle across 3 AI tiers — Mortal Initiate (Easy), Spartan Tactician (Medium), or Oracle of Delphi (Hard), which calculates knockouts, armor reductions, and revives."
                            )
                            CodexStepCard(
                                stepNumber = "🛡",
                                title = "2-Player Pass & Play",
                                body = "Duel a friend on the same device! Hand cards stay shielded between turns so neither player sees the other's remaining champions until tapped."
                            )
                            CodexStepCard(
                                stepNumber = "🏛",
                                title = "Pantheon Museum",
                                body = "Visit the Museum from the Main Menu to browse all 17 cards in high resolution and read the authentic Greek mythology behind every god, titan, and monster."
                            )
                            CodexCalloutBanner(
                                icon = "⚡",
                                title = "Olympian Tactical Tip",
                                body = "Save Hades until a powerhouse like Zeus or Poseidon falls so you can revive them at full HP — and deploy Alexiores against rapid attackers to shave 20 damage off every hit!"
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Footer Navigation
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (selectedTab > 0) {
                    TextButton(
                        onClick = {
                            audio?.playSfx(SfxType.TAP)
                            selectedTab -= 1
                        }
                    ) {
                        Text(
                            text = "◀ Prev",
                            color = GoldHighlight,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Text(
                        text = "Page ${selectedTab + 1} of ${tabs.size}",
                        color = MutedGoldText.copy(alpha = 0.8f),
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (selectedTab < tabs.lastIndex) {
                        TextButton(
                            onClick = {
                                audio?.playSfx(SfxType.TAP)
                                onDismiss()
                            }
                        ) {
                            Text("Close", color = MutedGoldText)
                        }
                        Button(
                            onClick = {
                                audio?.playSfx(SfxType.TAP)
                                selectedTab += 1
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldPrimary,
                                contentColor = Color(0xFF231400)
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Next ▶", fontWeight = FontWeight.ExtraBold)
                        }
                    } else {
                        Button(
                            onClick = {
                                audio?.playSfx(SfxType.TAP)
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldPrimary,
                                contentColor = Color(0xFF231400)
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Got It! ⚔", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CodexStepCard(
    stepNumber: String,
    title: String,
    body: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DialogCardColor)
            .border(1.dp, GoldPrimary.copy(alpha = 0.32f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(GoldHighlight, GoldPrimary)))
        ) {
            Text(
                text = stepNumber,
                color = Color(0xFF231400),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = GoldHighlight,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = body,
                color = CreamText.copy(alpha = 0.92f),
                fontSize = 12.5.sp,
                lineHeight = 17.5.sp
            )
        }
    }
}

@Composable
private fun CodexPowerCardRow(
    card: Card?,
    entry: CodexSpecialPowerEntry
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DialogCardColor)
            .border(1.dp, entry.badgeColor.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        if (card != null) {
            CardImage(
                card = card,
                modifier = Modifier
                    .size(48.dp, 70.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.dp, GoldPrimary.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = entry.cardName,
                    color = GoldHighlight,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(entry.badgeColor.copy(alpha = 0.18f))
                        .border(0.8.dp, entry.badgeColor.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = entry.badge,
                        color = entry.badgeColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = entry.summary,
                color = CreamText.copy(alpha = 0.92f),
                fontSize = 12.sp,
                lineHeight = 16.5.sp
            )
        }
    }
}

@Composable
private fun CodexCalloutBanner(
    icon: String,
    title: String,
    body: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF2F2310), Color(0xFF1E160B))
                )
            )
            .border(1.dp, GoldHighlight.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Text(
            text = icon,
            fontSize = 18.sp,
            modifier = Modifier.padding(top = 1.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = GoldHighlight,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = body,
                color = MutedGoldText,
                fontSize = 12.sp,
                lineHeight = 16.5.sp
            )
        }
    }
}

@Composable
fun FeedbackDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val audio = LocalGameAudio.current

    var rating by remember { mutableIntStateOf(5) }
    var selectedCategory by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("") }
    var includeDeviceInfo by remember { mutableStateOf(true) }

    val categories = listOf(
        "💡 Feature Idea",
        "🐞 Bug Report",
        "⚖ Card Balance",
        "💬 General"
    )
    val cleanCategoryNames = listOf(
        "Feature Idea",
        "Bug Report",
        "Card Balance",
        "General Feedback"
    )

    val ratingCaption = when (rating) {
        1 -> "1/5 • Needs major improvement"
        2 -> "2/5 • Could be smoother"
        3 -> "3/5 • Worthy duel"
        4 -> "4/5 • Great odyssey!"
        else -> "5/5 • Legendary! Worthy of Olympus ⚡"
    }

    val placeholderText = when (selectedCategory) {
        0 -> "What new gods, game modes, or features would you love to see?"
        1 -> "What happened, and which screen or card were you using?"
        2 -> "Which god or special power feels too strong or too weak?"
        else -> "Share your thoughts on Olympus Odyssey..."
    }

    fun buildFormattedPayload(): Pair<String, String> {
        val stars = "★".repeat(rating) + "☆".repeat(5 - rating)
        val categoryLabel = cleanCategoryNames[selectedCategory]
        val subject = "[Olympus Odyssey] $categoryLabel ($stars)"
        val body = buildString {
            appendLine("Rating: $stars ($rating/5)")
            appendLine("Category: $categoryLabel")
            appendLine()
            appendLine("Feedback:")
            appendLine(message.trim().ifEmpty { "(No written message attached)" })
            if (includeDeviceInfo) {
                val appVersion = runCatching {
                    context.packageManager.getPackageInfo(context.packageName, 0).versionName
                }.getOrNull() ?: "1.2.1"
                appendLine()
                appendLine("--- Diagnostics ---")
                appendLine("App: Olympus Odyssey v$appVersion")
                appendLine(
                    "Device: ${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL} " +
                        "(Android ${Build.VERSION.RELEASE}, SDK ${Build.VERSION.SDK_INT})"
                )
            }
        }
        return subject to body
    }

    fun copyFeedbackToClipboard(toastMessage: String) {
        val (subject, body) = buildFormattedPayload()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val fullClip = "To: $FEEDBACK_EMAIL\nSubject: $subject\n\n$body"
        clipboard.setPrimaryClip(ClipData.newPlainText("Olympus Odyssey Feedback", fullClip))
        Toast.makeText(context, toastMessage, Toast.LENGTH_LONG).show()
    }

    fun launchEmailFeedback() {
        val (subject, body) = buildFormattedPayload()
        // Encode subject & body directly in the mailto URI query so Gmail & Outlook populate both reliably
        val mailtoUri = (
            "mailto:$FEEDBACK_EMAIL" +
                "?subject=${Uri.encode(subject)}" +
                "&body=${Uri.encode(body)}"
            ).toUri()

        val sendToIntent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(FEEDBACK_EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }

        try {
            context.startActivity(sendToIntent)
            onDismiss()
        } catch (_: ActivityNotFoundException) {
            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = "message/rfc822"
                putExtra(Intent.EXTRA_EMAIL, arrayOf(FEEDBACK_EMAIL))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
            }
            try {
                context.startActivity(Intent.createChooser(fallbackIntent, "Send Feedback"))
                onDismiss()
            } catch (_: ActivityNotFoundException) {
                copyFeedbackToClipboard(
                    "No email app found — feedback & $FEEDBACK_EMAIL copied to clipboard!"
                )
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth(0.93f)
                .heightIn(max = 650.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFA221A11), Color(0xFC120E09))
                    )
                )
                .border(BorderStroke(1.5.dp, GoldBorderBrush), RoundedCornerShape(20.dp))
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "❖  MESSENGER OF HERMES  ❖",
                        color = GoldHighlight,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.0.sp
                    )
                    Text(
                        text = "Send feedback, ideas, or bug reports",
                        color = MutedGoldText,
                        fontSize = 11.5.sp
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2A2117))
                        .border(1.dp, GoldPrimary.copy(alpha = 0.55f), CircleShape)
                        .clickable {
                            audio?.playSfx(SfxType.TAP)
                            onDismiss()
                        }
                ) {
                    Text(
                        text = "✕",
                        color = GoldHighlight,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // 5-Star Rating Box
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DialogCardColor)
                        .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(vertical = 10.dp, horizontal = 12.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (star in 1..5) {
                            val selected = star <= rating
                            Text(
                                text = "★",
                                color = if (selected) GoldHighlight else Color(0xFF4A3C2A),
                                fontSize = 28.sp,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        audio?.playSfx(SfxType.TAP)
                                        rating = star
                                    }
                                    .padding(horizontal = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = ratingCaption,
                        color = MutedGoldText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Category 2x2 Grid
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "TOPIC",
                        color = GoldHighlight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    for (row in 0..1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (col in 0..1) {
                                val index = row * 2 + col
                                val isSelected = selectedCategory == index
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isSelected) {
                                                Color(0xFF3A2B14)
                                            } else {
                                                Color(0xAA16110B)
                                            }
                                        )
                                        .border(
                                            width = if (isSelected) 1.4.dp else 1.dp,
                                            color = if (isSelected) {
                                                GoldHighlight
                                            } else {
                                                GoldDeep.copy(alpha = 0.45f)
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            audio?.playSfx(SfxType.TAP)
                                            selectedCategory = index
                                        }
                                        .padding(vertical = 8.dp, horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = categories[index],
                                        color = if (isSelected) GoldHighlight else CreamText.copy(alpha = 0.85f),
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Message Input
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "YOUR MESSAGE",
                        color = GoldHighlight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        placeholder = {
                            Text(
                                text = placeholderText,
                                color = MutedGoldText.copy(alpha = 0.6f),
                                fontSize = 12.5.sp
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = CreamText,
                            unfocusedTextColor = CreamText,
                            cursorColor = GoldHighlight,
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = GoldDeep.copy(alpha = 0.65f),
                            focusedContainerColor = Color(0xCC120D08),
                            unfocusedContainerColor = Color(0xAA120D08)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Device info toggle row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x8816110B))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Attach device & version details",
                            color = CreamText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Helps diagnose device-specific bugs faster",
                            color = MutedGoldText,
                            fontSize = 10.5.sp
                        )
                    }
                    Switch(
                        checked = includeDeviceInfo,
                        onCheckedChange = {
                            audio?.playSfx(SfxType.TAP)
                            includeDeviceInfo = it
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF231400),
                            checkedTrackColor = GoldPrimary,
                            uncheckedThumbColor = MutedGoldText,
                            uncheckedTrackColor = Color(0xFF2D251C)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Primary Send via Email + Rate on Google Play + Copy to Clipboard
            Button(
                onClick = {
                    audio?.playSfx(SfxType.TAP)
                    launchEmailFeedback()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldPrimary,
                    contentColor = Color(0xFF231400)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
            ) {
                Text(
                    text = "✉  SEND REPORT VIA EMAIL",
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    audio?.playSfx(SfxType.TAP)
                    openPlayStoreListing(context)
                    onDismiss()
                },
                border = BorderStroke(1.3.dp, GoldBorderBrush),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xCC1B261C),
                    contentColor = GoldHighlight
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
            ) {
                Text(
                    text = "⭐  RATE & REVIEW ON GOOGLE PLAY",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.5.sp,
                    letterSpacing = 0.5.sp
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = {
                        audio?.playSfx(SfxType.TAP)
                        copyFeedbackToClipboard("Feedback & developer email copied to clipboard!")
                    }
                ) {
                    Text(
                        text = "📋 Copy Message & Email",
                        color = GoldHighlight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                TextButton(
                    onClick = {
                        audio?.playSfx(SfxType.TAP)
                        onDismiss()
                    }
                ) {
                    Text(
                        text = "Cancel",
                        color = MutedGoldText,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    isMusicEnabled: Boolean,
    onMusicChanged: (Boolean) -> Unit,
    isSoundEnabled: Boolean,
    onSoundChanged: (Boolean) -> Unit,
    isVibrationEnabled: Boolean,
    onVibrationChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onOpenFeedback: (() -> Unit)? = null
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
                if (onOpenFeedback != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xCC261D13))
                            .border(1.dp, GoldPrimary.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .clickable { onOpenFeedback() }
                            .padding(vertical = 10.dp, horizontal = 12.dp)
                    ) {
                        Text(
                            text = "✉  Send Feedback or Report Bug",
                            color = GoldHighlight,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp
                        )
                    }
                }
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
        onShowFeedback = {},
        contentPadding = PaddingValues(top = 28.dp, bottom = 20.dp)
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0B08, widthDp = 412, heightDp = 760)
@Composable
private fun HelpDialogPreview() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E0B08))
    ) {
        HelpDialog(onDismiss = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0B08, widthDp = 412, heightDp = 780)
@Composable
private fun FeedbackDialogPreview() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E0B08))
    ) {
        FeedbackDialog(onDismiss = {})
    }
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


