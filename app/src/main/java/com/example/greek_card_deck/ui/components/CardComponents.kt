package com.example.greek_card_deck.ui.components

import android.content.res.Configuration
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.greek_card_deck.model.AttackEffect
import com.example.greek_card_deck.model.Card
import com.example.greek_card_deck.model.GameMode
import com.example.greek_card_deck.model.GameState
import com.example.greek_card_deck.model.Player
import com.example.greek_card_deck.model.SpecialPower
import com.example.greek_card_deck.ui.GameViewModel
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

val LocalVibrationEnabled = compositionLocalOf { true }

private fun HapticFeedback.performGameHaptic(enabled: Boolean, type: HapticFeedbackType) {
    if (enabled) {
        performHapticFeedback(type)
    }
}

@Composable
fun CardImage(card: Card, modifier: Modifier = Modifier) {
    Box(modifier = modifier.clip(RoundedCornerShape(8.dp))) {
        Image(
            painter = painterResource(id = card.drawableResId),
            contentDescription = card.name,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )
    }
}

@Composable
fun DamageBurst(
    visible: Boolean,
    stableDamageAmount: Int,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(90)) + scaleIn(initialScale = 0.3f, animationSpec = tween(240, easing = EaseOutBack)),
        exit = fadeOut(tween(420)) + slideOutVertically(targetOffsetY = { -40 }, animationSpec = tween(420)),
        modifier = modifier.zIndex(3f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            val infiniteTransition = rememberInfiniteTransition(label = "shockwave")
            val ringScale by infiniteTransition.animateFloat(
                initialValue = 0.85f,
                targetValue = 1.65f,
                animationSpec = infiniteRepeatable(
                    animation = tween(400),
                    repeatMode = RepeatMode.Restart
                ),
                label = "scale"
            )
            val ringAlpha by infiniteTransition.animateFloat(
                initialValue = 0.75f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(400),
                    repeatMode = RepeatMode.Restart
                ),
                label = "alpha"
            )

            Box(
                modifier = Modifier
                    .size(54.dp)
                    .graphicsLayer(scaleX = ringScale, scaleY = ringScale, alpha = ringAlpha)
                    .border(2.5.dp, if (stableDamageAmount > 40) Color(0xFFFF1744) else Color(0xFFFFD600), CircleShape)
            )

            Box(
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.68f), RoundedCornerShape(12.dp))
                    .border(
                        BorderStroke(
                            1.5.dp,
                            if (stableDamageAmount > 40) Color(0xFFFF5252) else Color(0xFFFFD740)
                        ),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "-$stableDamageAmount HP",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        shadow = Shadow(
                            color = Color.Black,
                            offset = Offset(2f, 2f),
                            blurRadius = 8f
                        )
                    ),
                    color = if (stableDamageAmount > 40) Color(0xFFFF5252) else Color(0xFFFFEA00),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun CardInspectionOverlay(
    card: Card?,
    isFrozen: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vibrationEnabled = LocalVibrationEnabled.current
    val haptic = LocalHapticFeedback.current
    var lastCard by remember { androidx.compose.runtime.mutableStateOf<Card?>(null) }
    if (card != null) {
        lastCard = card
    }

    AnimatedVisibility(
        visible = card != null,
        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.65f, animationSpec = tween(240, easing = EaseOutBack)),
        exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.7f, animationSpec = tween(160)),
        modifier = modifier
            .fillMaxSize()
            .zIndex(10f)
    ) {
        val displayCard = card ?: lastCard ?: return@AnimatedVisibility
        val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
        val cardWidth = if (isLandscape) 190.dp else 270.dp
        val cardHeight = if (isLandscape) 285.dp else 405.dp

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.76f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.TextHandleMove)
                    onDismiss()
                }
                .padding(16.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.TopEnd) {
                    CardImage(
                        card = displayCard,
                        modifier = Modifier
                            .size(cardWidth, cardHeight)
                            .border(
                                BorderStroke(
                                    2.5.dp,
                                    if (isFrozen) Color(0xFF80D8FF) else Color(0xFFFFD54F)
                                ),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.TextHandleMove)
                                onDismiss()
                            }
                    )

                    if (isFrozen) {
                        Box(
                            modifier = Modifier
                                .padding(10.dp)
                                .background(Color(0xFF01579B).copy(alpha = 0.92f), RoundedCornerShape(10.dp))
                                .border(BorderStroke(1.dp, Color(0xFF80D8FF)), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "❄️ FROZEN",
                                color = Color(0xFFE1F5FE),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "${displayCard.name} • HP: ${displayCard.hp} / ${displayCard.maxHp}",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tap card to return to table",
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

private val WheelDecelerateEasing = CubicBezierEasing(0.12f, 0.82f, 0.18f, 1f)

@Composable
fun MultiHitSpinWheel(
    minHits: Int,
    maxHits: Int,
    baseDamage: Int,
    isSpinning: Boolean,
    spinTargetHits: Int?,
    rolledHits: Int?,
    enableHaptics: Boolean,
    onSpinClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val values = remember(minHits, maxHits) { (minHits..maxHits).toList() }
    val sliceCount = values.size.coerceAtLeast(1)
    val sweepDeg = 360f / sliceCount

    val wheelAngle = remember { Animatable(0f) }

    LaunchedEffect(isSpinning, spinTargetHits, rolledHits) {
        when {
            isSpinning && spinTargetHits != null -> {
                val targetIndex = (spinTargetHits - minHits).coerceIn(0, sliceCount - 1)
                val landingMod = ((360f - (targetIndex * sweepDeg) % 360f) % 360f)
                wheelAngle.snapTo(0f)
                wheelAngle.animateTo(
                    targetValue = 360f * 5f + landingMod,
                    animationSpec = tween(
                        durationMillis = GameViewModel.WHEEL_SPIN_DURATION_MS.toInt(),
                        easing = WheelDecelerateEasing
                    )
                )
            }
            !isSpinning && rolledHits != null -> {
                val targetIndex = (rolledHits - minHits).coerceIn(0, sliceCount - 1)
                val landingMod = ((360f - (targetIndex * sweepDeg) % 360f) % 360f)
                wheelAngle.snapTo(landingMod)
            }
            !isSpinning && rolledHits == null -> {
                wheelAngle.snapTo(0f)
            }
        }
    }

    val currentAngle = wheelAngle.value
    val pointerRelDeg = ((360f - (currentAngle % 360f)) % 360f)
    val activeSliceIndex = (((pointerRelDeg + sweepDeg / 2f) % 360f) / sweepDeg)
        .toInt()
        .coerceIn(0, sliceCount - 1)
    val liveHitsAtPointer = values[activeSliceIndex]

    LaunchedEffect(activeSliceIndex, isSpinning) {
        if (isSpinning && enableHaptics) {
            haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.TextHandleMove)
        }
    }

    LaunchedEffect(rolledHits) {
        if (rolledHits != null && enableHaptics) {
            haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.LongPress)
        }
    }

    val lockedPopScale = remember { Animatable(1f) }
    LaunchedEffect(rolledHits) {
        if (rolledHits != null) {
            lockedPopScale.snapTo(0.82f)
            lockedPopScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = EaseOutBack)
            )
        }
    }

    val canTapToSpin = !isSpinning && rolledHits == null && onSpinClick != null
    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .size(116.dp)
                .then(
                    if (canTapToSpin) {
                        Modifier.clickable {
                            haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.TextHandleMove)
                            onSpinClick()
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            Canvas(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(108.dp)
            ) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                val arcSize = Size(radius * 2f, radius * 2f)
                val arcTopLeft = Offset(center.x - radius, center.y - radius)

                values.forEachIndexed { index, hitValue ->
                    val startDeg = -90f + index * sweepDeg - sweepDeg / 2f + currentAngle
                    val isLandedWinner = !isSpinning && rolledHits == hitValue
                    val sliceColor = when {
                        hitValue == maxHits -> Color(0xFFF59E0B)
                        hitValue >= maxHits - 2 -> Color(0xFFB71C1C)
                        index % 2 == 0 -> Color(0xFF1E293B)
                        else -> Color(0xFF7C4716)
                    }

                    drawArc(
                        color = sliceColor,
                        startAngle = startDeg,
                        sweepAngle = sweepDeg,
                        useCenter = true,
                        topLeft = arcTopLeft,
                        size = arcSize
                    )

                    if (isLandedWinner) {
                        drawArc(
                            color = Color.White.copy(alpha = 0.28f),
                            startAngle = startDeg,
                            sweepAngle = sweepDeg,
                            useCenter = true,
                            topLeft = arcTopLeft,
                            size = arcSize
                        )
                    }

                    val dividerRad = Math.toRadians(startDeg.toDouble())
                    val rimPoint = Offset(
                        x = center.x + radius * cos(dividerRad).toFloat(),
                        y = center.y + radius * sin(dividerRad).toFloat()
                    )
                    drawLine(
                        color = Color(0xFFFFD54F).copy(alpha = 0.65f),
                        start = center,
                        end = rimPoint,
                        strokeWidth = 1.5.dp.toPx()
                    )
                    drawCircle(
                        color = Color(0xFFFFE082),
                        radius = 2.2.dp.toPx(),
                        center = Offset(
                            x = center.x + (radius - 3.dp.toPx()) * cos(dividerRad).toFloat(),
                            y = center.y + (radius - 3.dp.toPx()) * sin(dividerRad).toFloat()
                        )
                    )

                    val midRad = Math.toRadians((startDeg + sweepDeg / 2f).toDouble())
                    val labelRadius = radius * 0.68f
                    val labelX = center.x + labelRadius * cos(midRad).toFloat()
                    val labelY = center.y + labelRadius * sin(midRad).toFloat()

                    textPaint.textSize = 10.5.sp.toPx()
                    textPaint.color = if (hitValue == maxHits) {
                        Color(0xFF261600).toArgb()
                    } else {
                        Color(0xFFFFF8E1).toArgb()
                    }

                    drawIntoCanvas { canvas ->
                        val textOffset = (textPaint.descent() + textPaint.ascent()) / 2f
                        canvas.nativeCanvas.drawText(
                            hitValue.toString(),
                            labelX,
                            labelY - textOffset,
                            textPaint
                        )
                    }
                }

                // Outer golden Olympus rim
                drawCircle(
                    color = Color(0xFFFFCA28),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 3.dp.toPx())
                )

                // Center medallion hub
                drawCircle(
                    color = Color(0xFF2B1D0E),
                    radius = radius * 0.24f,
                    center = center
                )
                drawCircle(
                    color = Color(0xFFFFD54F),
                    radius = radius * 0.24f,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Fixed 12-o'clock golden pointer needle
            Canvas(modifier = Modifier.size(20.dp, 18.dp)) {
                val pointerPath = Path().apply {
                    moveTo(size.width / 2f, size.height)
                    lineTo(0f, 0f)
                    lineTo(size.width, 0f)
                    close()
                }
                drawPath(path = pointerPath, color = Color(0xFFFFD54F))
                drawPath(
                    path = pointerPath,
                    color = Color(0xFF3E2723),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        when {
            canTapToSpin -> {
                Button(
                    onClick = {
                        haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.TextHandleMove)
                        onSpinClick()
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFB300),
                        contentColor = Color(0xFF261600)
                    ),
                    elevation = ButtonDefaults.elevatedButtonElevation(defaultElevation = 4.dp)
                ) {
                    Text(
                        text = "Spin Wheel (${minHits}–${maxHits}×)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            isSpinning -> {
                Box(
                    modifier = Modifier
                        .background(Color(0xFF261C08).copy(alpha = 0.9f), RoundedCornerShape(12.dp))
                        .border(BorderStroke(1.5.dp, Color(0xFFFFD54F)), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${liveHitsAtPointer}× • ${liveHitsAtPointer * baseDamage} DMG",
                        color = Color(0xFFFFE082),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            rolledHits != null -> {
                val isHighSpin = rolledHits >= maxHits - 2
                val badgeBg = if (isHighSpin) Color(0xFF4A1010).copy(alpha = 0.92f) else Color(0xFF2E2208).copy(alpha = 0.92f)
                val badgeBorder = if (isHighSpin) Color(0xFFFF5252) else Color(0xFFFFB300)
                val badgeText = if (isHighSpin) {
                    "🔥 ${rolledHits}× • ${rolledHits * baseDamage} DMG"
                } else {
                    "⚡ ${rolledHits}× • ${rolledHits * baseDamage} DMG"
                }
                Box(
                    modifier = Modifier
                        .graphicsLayer(
                            scaleX = lockedPopScale.value,
                            scaleY = lockedPopScale.value
                        )
                        .background(badgeBg, RoundedCornerShape(12.dp))
                        .border(BorderStroke(1.5.dp, badgeBorder), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = if (isHighSpin) Color(0xFFFF8A80) else Color(0xFFFFE082),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
fun PlayerArea(
    player: Player,
    currentCard: Card?,
    hand: List<Card>,
    graveyardCount: Int = 0,
    isCardFrozen: Boolean = false,
    isCurrentTurn: Boolean,
    gameState: GameState,
    gameMode: GameMode?,
    isHandRevealedInPvp: Boolean,
    onRevealHand: () -> Unit,
    onCardSelectedFromHand: (Int) -> Unit,
    onInspectCard: () -> Unit = {},
    onAttackSelected: (Card.Attack) -> Unit,
    onActivateFreeze: () -> Unit = {},
    onOpenReviveDialog: () -> Unit = {},
    isRollingMultiHit: Boolean = false,
    spinTargetHits: Int? = null,
    rolledMultiHitCount: Int? = null,
    onRollMultiHit: (Card.Attack) -> Unit = {},
    showDamageText: Boolean,
    damageAmount: Int?,
    isTakingDamage: Boolean,
    isAiControlled: Boolean,
    modifier: Modifier = Modifier,
    glassColor: Color,
    glassBorder: Color,
    graphiteColor: Color
) {
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val attackAnimationOffsetY = remember { Animatable(0f) }
    val damageShakeOffsetX = remember { Animatable(0f) }

    LaunchedEffect(isTakingDamage) {
        if (isTakingDamage && (damageAmount ?: 0) > 0) {
            haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.LongPress)
            repeat(3) {
                damageShakeOffsetX.animateTo(10f, tween(40))
                damageShakeOffsetX.animateTo(-10f, tween(40))
            }
            damageShakeOffsetX.animateTo(0f, tween(40))
        }
    }

    var stableDamageAmount by remember { mutableIntStateOf(0) }
    LaunchedEffect(damageAmount) {
        if (damageAmount != null && damageAmount > 0) {
            stableDamageAmount = damageAmount
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .padding(8.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        val playerName = when {
            player == Player.PLAYER1 -> "Player 1"
            isAiControlled -> "AI"
            else -> "Player 2"
        }
        val totalCardsLeft = hand.size + if (currentCard != null) 1 else 0

        Box(
            modifier = Modifier
                .padding(bottom = 6.dp)
                .background(glassColor, RoundedCornerShape(12.dp))
                .border(BorderStroke(1.dp, glassBorder), RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = "$playerName - Cards Left: $totalCardsLeft",
                color = graphiteColor,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium
            )
        }

        val isSelectingCard =
            (gameState == GameState.PLAYER1_SELECT_CARD && player == Player.PLAYER1) ||
                (gameState == GameState.PLAYER2_SELECT_CARD && player == Player.PLAYER2 && !isAiControlled)

        if (isSelectingCard) {
            val requiresPassAndPlayReveal = gameMode == GameMode.PLAYER_VS_PLAYER && !isHandRevealedInPvp
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth(0.98f)
                    .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(vertical = 12.dp, horizontal = 4.dp)
            ) {
                if (requiresPassAndPlayReveal) {
                    Text(
                        text = "Pass device to $playerName",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Button(onClick = onRevealHand) {
                        Text("Reveal $playerName's Hand")
                    }
                } else {
                    Text(
                        text = "Swipe to Browse Hand ◀ ▶",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(
                            items = hand,
                            key = { _, card -> card.instanceId }
                        ) { index, card ->
                            CardImage(
                                card = card,
                                modifier = Modifier
                                    .animateItem()
                                    .size(85.dp, 125.dp)
                                    .border(BorderStroke(1.dp, glassBorder), RoundedCornerShape(8.dp))
                                    .clickable {
                                        haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.TextHandleMove)
                                        onCardSelectedFromHand(index)
                                    }
                                    .padding(2.dp)
                            )
                        }
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (currentCard != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(100.dp, 150.dp)
                                .offset(x = damageShakeOffsetX.value.dp, y = attackAnimationOffsetY.value.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (isCardFrozen) {
                                        Modifier.border(
                                            BorderStroke(2.5.dp, Color(0xFF40C4FF)),
                                            RoundedCornerShape(8.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.TextHandleMove)
                                    onInspectCard()
                                }
                        ) {
                            CardImage(
                                card = currentCard,
                                modifier = Modifier.fillMaxSize()
                            )

                            if (isCardFrozen) {
                                Box(
                                    contentAlignment = Alignment.TopCenter,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0xFF00B0FF).copy(alpha = 0.28f))
                                        .padding(top = 6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                Color(0xFF01579B).copy(alpha = 0.92f),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "❄️ FROZEN",
                                            color = Color(0xFFE1F5FE),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }

                        DamageBurst(
                            visible = showDamageText && isTakingDamage && damageAmount != null && damageAmount > 0,
                            stableDamageAmount = stableDamageAmount,
                            modifier = Modifier.offset(y = (-8).dp)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .background(glassColor, RoundedCornerShape(20.dp))
                            .border(BorderStroke(1.dp, glassBorder), RoundedCornerShape(20.dp))
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = currentCard.name,
                            fontWeight = FontWeight.SemiBold,
                            color = graphiteColor,
                            fontSize = 16.sp
                        )

                        currentCard.passiveAbility?.let { passive ->
                            Text(
                                text = passive.badgeText,
                                color = Color(0xFF1565C0),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        currentCard.specialPower?.let { power ->
                            Text(
                                text = if (currentCard.isSpecialPowerUsed) power.usedBadgeText else power.badgeText,
                                color = if (currentCard.isSpecialPowerUsed) {
                                    graphiteColor.copy(alpha = 0.5f)
                                } else {
                                    Color(0xFF6A1B9A)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        val targetHpProgress = (currentCard.hp.toFloat() / currentCard.maxHp.toFloat()).coerceIn(0f, 1f)
                        val animatedHpProgress by animateFloatAsState(
                            targetValue = targetHpProgress,
                            animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
                            label = "hpProgress"
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        val targetBarColor = when {
                            targetHpProgress > 0.5f -> Color(0xFF43A047)
                            targetHpProgress > 0.2f -> Color(0xFFFFB300)
                            else -> Color(0xFFE53935)
                        }
                        val animatedBarColor by animateColorAsState(
                            targetValue = targetBarColor,
                            animationSpec = tween(durationMillis = 400),
                            label = "hpBarColor"
                        )
                        Box(
                            modifier = Modifier
                                .width(120.dp)
                                .height(10.dp)
                                .background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(5.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(animatedHpProgress)
                                    .background(animatedBarColor, RoundedCornerShape(5.dp))
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "HP: ${currentCard.hp} / ${currentCard.maxHp}",
                            color = graphiteColor.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                val isTurnActive = isCurrentTurn &&
                    (gameState == GameState.PLAYER1_TURN || gameState == GameState.PLAYER2_TURN)
                val canShowButtons = isTurnActive && !isAiControlled
                val multiHitAttack = currentCard.attacks.firstOrNull {
                    it.effect is AttackEffect.RandomMultiHit
                }
                val showAiRollIndicator = isTurnActive && isAiControlled &&
                    (isRollingMultiHit || rolledMultiHitCount != null)

                if (canShowButtons) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(start = 14.dp)
                    ) {
                        when (currentCard.specialPower) {
                            SpecialPower.FreezeOpponent -> {
                                if (!currentCard.isSpecialPowerUsed) {
                                    Button(
                                        onClick = {
                                            haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.LongPress)
                                            onActivateFreeze()
                                        },
                                        enabled = !isRollingMultiHit,
                                        modifier = Modifier.padding(bottom = 8.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF0288D1),
                                            contentColor = Color.White
                                        ),
                                        elevation = ButtonDefaults.elevatedButtonElevation(defaultElevation = 3.dp)
                                    ) {
                                        Text("❄️ Freeze (1 Round)", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            SpecialPower.ReviveDefeatedCard -> {
                                if (!currentCard.isSpecialPowerUsed) {
                                    val canRevive = graveyardCount > 0 && !isRollingMultiHit
                                    Button(
                                        onClick = {
                                            haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.TextHandleMove)
                                            onOpenReviveDialog()
                                        },
                                        enabled = canRevive,
                                        modifier = Modifier.padding(bottom = 8.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF6A1B9A),
                                            contentColor = Color.White
                                        ),
                                        elevation = ButtonDefaults.elevatedButtonElevation(defaultElevation = 3.dp)
                                    ) {
                                        Text(
                                            text = if (graveyardCount > 0) {
                                                "💀 Revive Card ($graveyardCount)"
                                            } else {
                                                "💀 Revive (0 Fallen)"
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            null -> Unit
                        }

                        currentCard.attacks.forEach { attack ->
                            val multiHitEffect = attack.effect as? AttackEffect.RandomMultiHit
                            if (multiHitEffect != null) {
                                MultiHitSpinWheel(
                                    minHits = multiHitEffect.minHits,
                                    maxHits = multiHitEffect.maxHits,
                                    baseDamage = attack.damage,
                                    isSpinning = isRollingMultiHit,
                                    spinTargetHits = spinTargetHits,
                                    rolledHits = rolledMultiHitCount,
                                    enableHaptics = true,
                                    onSpinClick = { onRollMultiHit(attack) },
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )

                                val canStrike = !isRollingMultiHit && rolledMultiHitCount != null
                                Button(
                                    onClick = {
                                        haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.LongPress)
                                        coroutineScope.launch {
                                            attackAnimationOffsetY.animateTo(
                                                targetValue = if (player == Player.PLAYER1) 25f else -25f,
                                                animationSpec = tween(100)
                                            )
                                            attackAnimationOffsetY.animateTo(0f, tween(100))
                                        }
                                        onAttackSelected(attack)
                                    },
                                    enabled = canStrike,
                                    modifier = Modifier.padding(bottom = 6.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    elevation = ButtonDefaults.elevatedButtonElevation(defaultElevation = 2.dp)
                                ) {
                                    Text(
                                        text = attack.buttonLabel(rolledMultiHitCount),
                                        fontWeight = if (canStrike) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            } else {
                                Button(
                                    onClick = {
                                        haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.LongPress)
                                        coroutineScope.launch {
                                            attackAnimationOffsetY.animateTo(
                                                targetValue = if (player == Player.PLAYER1) 25f else -25f,
                                                animationSpec = tween(100)
                                            )
                                            attackAnimationOffsetY.animateTo(0f, tween(100))
                                        }
                                        onAttackSelected(attack)
                                    },
                                    enabled = !isRollingMultiHit,
                                    modifier = Modifier.padding(bottom = 6.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    elevation = ButtonDefaults.elevatedButtonElevation(defaultElevation = 2.dp)
                                ) {
                                    Text(attack.buttonLabel, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                } else if (showAiRollIndicator && multiHitAttack != null) {
                    val effect = multiHitAttack.effect as AttackEffect.RandomMultiHit
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(start = 14.dp)
                    ) {
                        MultiHitSpinWheel(
                            minHits = effect.minHits,
                            maxHits = effect.maxHits,
                            baseDamage = multiHitAttack.damage,
                            isSpinning = isRollingMultiHit,
                            spinTargetHits = spinTargetHits,
                            rolledHits = rolledMultiHitCount,
                            enableHaptics = false,
                            onSpinClick = null
                        )
                    }
                }
            }
        }
    }
}
