package com.example.greek_card_deck.ui.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.greek_card_deck.model.GameMode
import com.example.greek_card_deck.model.GameState
import kotlin.math.cos
import kotlin.math.sin

val MythicGoldHighlight = Color(0xFFFFECA8)
val MythicGoldPrimary = Color(0xFFD4AF37)
val MythicGoldDeep = Color(0xFF8C6218)
val MythicCreamText = Color(0xFFFFF8E7)
val MythicMutedGold = Color(0xFFD9C38C)
val MythicObsidian = Color(0xEB16120E)
val MythicObsidianDeep = Color(0xF20E0B08)

val MythicGoldBorderBrush = Brush.linearGradient(
    colors = listOf(MythicGoldHighlight, MythicGoldPrimary, MythicGoldDeep, MythicGoldPrimary)
)

data class HudPhaseInfo(
    val badge: String,
    val accentColor: Color
)

fun resolveHudPhaseInfo(gameState: GameState, gameMode: GameMode?): HudPhaseInfo = when (gameState) {
    GameState.PLAYER1_SELECT_CARD -> HudPhaseInfo(
        badge = "PLAYER 1 • CHOOSE CHAMPION",
        accentColor = MythicGoldHighlight
    )
    GameState.PLAYER2_SELECT_CARD -> HudPhaseInfo(
        badge = if (gameMode == GameMode.PLAYER_VS_AI) {
            "OLYMPUS AI • SUMMONING"
        } else {
            "PLAYER 2 • CHOOSE CHAMPION"
        },
        accentColor = Color(0xFF81D4FA)
    )
    GameState.PLAYER1_TURN -> HudPhaseInfo(
        badge = "⚔  PLAYER 1 TURN  ⚔",
        accentColor = MythicGoldHighlight
    )
    GameState.PLAYER2_TURN -> HudPhaseInfo(
        badge = if (gameMode == GameMode.PLAYER_VS_AI) {
            "⚡  AI OPPONENT TURN  ⚡"
        } else {
            "⚔  PLAYER 2 TURN  ⚔"
        },
        accentColor = Color(0xFF81D4FA)
    )
    GameState.MUSEUM -> HudPhaseInfo(
        badge = "❖  PANTHEON ARCHIVE  ❖",
        accentColor = MythicGoldHighlight
    )
    GameState.GAME_OVER -> HudPhaseInfo(
        badge = "❖  MATCH COMPLETE  ❖",
        accentColor = MythicGoldHighlight
    )
    else -> HudPhaseInfo(
        badge = "❖  OLYMPUS ODYSSEY  ❖",
        accentColor = MythicGoldHighlight
    )
}

@Composable
fun ArenaTopHud(
    gameState: GameState,
    gameMode: GameMode?,
    gameMessage: String,
    navButtonLabel: String?,
    onNavButtonClick: (() -> Unit)?,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val phase = resolveHudPhaseInfo(gameState, gameMode)

    if (isLandscape) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            if (navButtonLabel != null && onNavButtonClick != null) {
                MythicPillButton(
                    text = navButtonLabel,
                    onClick = onNavButtonClick
                )
            }

            CombatActionBanner(
                phase = phase,
                message = gameMessage,
                compact = true,
                modifier = Modifier.weight(1f)
            )

            MythicSettingsIconButton(onClick = onOpenSettings)
        }
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            ) {
                if (navButtonLabel != null && onNavButtonClick != null) {
                    MythicPillButton(
                        text = navButtonLabel,
                        onClick = onNavButtonClick,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                }

                Text(
                    text = "❖  OLYMPUS ODYSSEY  ❖",
                    color = MythicGoldHighlight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.6.sp,
                    modifier = Modifier.align(Alignment.Center)
                )

                MythicSettingsIconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }

            CombatActionBanner(
                phase = phase,
                message = gameMessage,
                compact = false,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun CombatActionBanner(
    phase: HudPhaseInfo,
    message: String,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xEE1D160F),
                        Color(0xF5120E0A),
                        Color(0xEE1D160F)
                    )
                )
            )
            .border(BorderStroke(1.3.dp, MythicGoldBorderBrush), shape)
            .padding(
                horizontal = 14.dp,
                vertical = if (compact) 6.dp else 9.dp
            )
    ) {
        Text(
            text = phase.badge,
            color = phase.accentColor,
            fontSize = if (compact) 9.sp else 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.3.sp,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(if (compact) 1.dp else 3.dp))

        AnimatedContent(
            targetState = message,
            transitionSpec = {
                (fadeIn() + slideInVertically { it / 3 })
                    .togetherWith(fadeOut() + slideOutVertically { -it / 3 })
            },
            label = "combatMessageAnim"
        ) { targetMessage ->
            Text(
                text = targetMessage,
                color = MythicCreamText,
                fontSize = if (compact) 12.sp else 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                lineHeight = if (compact) 15.sp else 18.sp,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun MythicPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentBorder: Color = MythicGoldPrimary.copy(alpha = 0.65f)
) {
    val shape = RoundedCornerShape(50)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape)
            .background(Color(0xD916120E))
            .border(BorderStroke(1.dp, accentBorder), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            color = MythicCreamText,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.3.sp
        )
    }
}

@Composable
fun MythicSettingsIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(0xD916120E))
            .border(BorderStroke(1.dp, MythicGoldPrimary.copy(alpha = 0.65f)), CircleShape)
            .clickable(onClick = onClick)
    ) {
        SettingsGearEmblem(modifier = Modifier.size(18.dp))
    }
}

@Composable
fun SettingsGearEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerR = size.minDimension * 0.44f
        val innerToothR = size.minDimension * 0.31f
        val bodyR = size.minDimension * 0.29f
        val holeR = size.minDimension * 0.13f

        // 8 gear teeth
        for (i in 0 until 8) {
            val rad = Math.toRadians((i * 45.0))
            val start = Offset(
                x = center.x + innerToothR * cos(rad).toFloat(),
                y = center.y + innerToothR * sin(rad).toFloat()
            )
            val end = Offset(
                x = center.x + outerR * cos(rad).toFloat(),
                y = center.y + outerR * sin(rad).toFloat()
            )
            drawLine(
                color = MythicGoldHighlight,
                start = start,
                end = end,
                strokeWidth = size.minDimension * 0.13f,
                cap = StrokeCap.Round
            )
        }

        // Gear ring
        drawCircle(
            color = MythicGoldPrimary,
            radius = bodyR,
            center = center,
            style = Stroke(width = size.minDimension * 0.11f)
        )
        drawCircle(
            color = Color(0xFF16120E),
            radius = holeR,
            center = center
        )
    }
}

@Composable
fun MythicActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backgroundBrush: Brush = Brush.verticalGradient(
        listOf(Color(0xF0382110), Color(0xF51B0F07))
    ),
    borderBrush: Brush = MythicGoldBorderBrush,
    textColor: Color = MythicCreamText,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 9.dp)
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .background(backgroundBrush)
            .border(BorderStroke(1.3.dp, borderBrush), shape)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding)
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
            textAlign = TextAlign.Center
        )
    }
}
