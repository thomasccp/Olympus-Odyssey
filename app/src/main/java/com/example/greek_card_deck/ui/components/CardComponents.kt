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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import com.example.greek_card_deck.audio.LocalGameAudio
import com.example.greek_card_deck.audio.SfxType
import com.example.greek_card_deck.model.AttackEffect
import com.example.greek_card_deck.model.Card
import com.example.greek_card_deck.model.GameMode
import com.example.greek_card_deck.model.GameState
import com.example.greek_card_deck.model.Player
import com.example.greek_card_deck.model.SpecialPower
import com.example.greek_card_deck.ui.GameViewModel
import kotlinx.coroutines.isActive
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
    val audio = LocalGameAudio.current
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
                    audio?.playSfx(SfxType.TAP)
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
                                audio?.playSfx(SfxType.TAP)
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

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .background(MythicObsidian, RoundedCornerShape(14.dp))
                        .border(BorderStroke(1.2.dp, MythicGoldBorderBrush), RoundedCornerShape(14.dp))
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "${displayCard.name}  •  HP ${displayCard.hp} / ${displayCard.maxHp}",
                        color = MythicGoldHighlight,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Tap card to return to arena",
                        color = MythicCreamText.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
fun HandCardSelectionOverlay(
    card: Card?,
    playerLabel: String,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val audio = LocalGameAudio.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val haptic = LocalHapticFeedback.current
    var lastCard by remember { androidx.compose.runtime.mutableStateOf<Card?>(null) }
    if (card != null) {
        lastCard = card
    }

    AnimatedVisibility(
        visible = card != null,
        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.7f, animationSpec = tween(240, easing = EaseOutBack)),
        exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.75f, animationSpec = tween(160)),
        modifier = modifier
            .fillMaxSize()
            .zIndex(11f)
    ) {
        val displayCard = card ?: lastCard ?: return@AnimatedVisibility
        val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.8f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    audio?.playSfx(SfxType.TAP)
                    haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.TextHandleMove)
                    onBack()
                }
                .padding(16.dp)
        ) {
            if (isLandscape) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
                ) {
                    CardImage(
                        card = displayCard,
                        modifier = Modifier
                            .size(180.dp, 270.dp)
                            .border(BorderStroke(2.5.dp, Color(0xFFFFD54F)), RoundedCornerShape(12.dp))
                    )
                    HandSelectionInfoColumn(
                        displayCard = displayCard,
                        playerLabel = playerLabel,
                        onConfirm = {
                            haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.LongPress)
                            onConfirm()
                        },
                        onBack = {
                            audio?.playSfx(SfxType.TAP)
                            haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.TextHandleMove)
                            onBack()
                        }
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
                ) {
                    CardImage(
                        card = displayCard,
                        modifier = Modifier
                            .size(240.dp, 360.dp)
                            .border(BorderStroke(2.5.dp, Color(0xFFFFD54F)), RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    HandSelectionInfoColumn(
                        displayCard = displayCard,
                        playerLabel = playerLabel,
                        onConfirm = {
                            haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.LongPress)
                            onConfirm()
                        },
                        onBack = {
                            audio?.playSfx(SfxType.TAP)
                            haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.TextHandleMove)
                            onBack()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HandSelectionInfoColumn(
    displayCard: Card,
    playerLabel: String,
    onConfirm: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .background(MythicObsidian, RoundedCornerShape(16.dp))
            .border(BorderStroke(1.3.dp, MythicGoldBorderBrush), RoundedCornerShape(16.dp))
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text(
            text = "$playerLabel — Deploy ${displayCard.name}?",
            color = MythicGoldHighlight,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
        if (displayCard.title.isNotBlank()) {
            Text(
                text = displayCard.title,
                color = MythicMutedGold,
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = buildString {
                append("HP: ${displayCard.maxHp}  •  ")
                append(displayCard.attacks.joinToString(", ") { it.buttonLabel })
            },
            color = MythicCreamText.copy(alpha = 0.92f),
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center
        )
        displayCard.passiveAbility?.let { passive ->
            Text(
                text = passive.badgeText,
                color = Color(0xFF81D4FA),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        displayCard.specialPower?.let { power ->
            Text(
                text = power.badgeText,
                color = Color(0xFFE1BEE7),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MythicActionButton(
                text = "← Back",
                onClick = onBack,
                backgroundBrush = Brush.verticalGradient(
                    listOf(Color(0xEB262320), Color(0xF5141210))
                ),
                borderBrush = Brush.linearGradient(
                    listOf(MythicGoldPrimary.copy(alpha = 0.6f), MythicGoldDeep)
                )
            )

            MythicActionButton(
                text = "✓ Confirm Card",
                onClick = onConfirm,
                backgroundBrush = Brush.verticalGradient(
                    listOf(Color(0xFFFFD54F), Color(0xFFD49A1A))
                ),
                textColor = Color(0xFF231400)
            )
        }
    }
}

private val WheelBrakeEasing = CubicBezierEasing(0.30f, 0.42f, 0.15f, 1f)
private const val FREE_SPIN_DEG_PER_SEC = 780f

@Composable
fun MultiHitSpinWheel(
    minHits: Int,
    maxHits: Int,
    baseDamage: Int,
    isSpinning: Boolean,
    isBraking: Boolean = false,
    spinTargetHits: Int?,
    rolledHits: Int?,
    enableHaptics: Boolean,
    onSpinClick: (() -> Unit)?,
    onStopClick: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val audio = LocalGameAudio.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val values = remember(minHits, maxHits) { (minHits..maxHits).toList() }
    val sliceCount = values.size.coerceAtLeast(1)
    val sweepDeg = 360f / sliceCount

    val wheelAngle = remember { Animatable(0f) }

    LaunchedEffect(isSpinning, isBraking, spinTargetHits, rolledHits) {
        when {
            isSpinning && !isBraking -> {
                var lastFrameNanos = withFrameNanos { it }
                while (isActive) {
                    val now = withFrameNanos { it }
                    val dtSec = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    lastFrameNanos = now
                    wheelAngle.snapTo(wheelAngle.value + FREE_SPIN_DEG_PER_SEC * dtSec)
                }
            }
            isSpinning && spinTargetHits != null -> {
                val targetIndex = (spinTargetHits - minHits).coerceIn(0, sliceCount - 1)
                val landingMod = ((360f - (targetIndex * sweepDeg) % 360f) % 360f)
                val startAngle = wheelAngle.value
                val currentMod = ((startAngle % 360f) + 360f) % 360f
                val forwardToLanding = ((landingMod - currentMod) + 360f) % 360f
                val targetAngle = startAngle + 360f + forwardToLanding
                wheelAngle.animateTo(
                    targetValue = targetAngle,
                    animationSpec = tween(
                        durationMillis = GameViewModel.WHEEL_BRAKE_DURATION_MS.toInt(),
                        easing = WheelBrakeEasing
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
        if (isSpinning) {
            audio?.playSfx(
                SfxType.WHEEL_TICK,
                pitchRate = 0.92f + (activeSliceIndex * 0.02f)
            )
            if (enableHaptics) {
                haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.TextHandleMove)
            }
        }
    }

    LaunchedEffect(rolledHits) {
        if (rolledHits != null) {
            audio?.playSfx(
                SfxType.WHEEL_LOCK,
                pitchRate = if (rolledHits >= maxHits - 2) 1.15f else 1.0f
            )
            if (enableHaptics) {
                haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.LongPress)
            }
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
    val canTapToStop = isSpinning && !isBraking && onStopClick != null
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
                    when {
                        canTapToSpin -> Modifier.clickable {
                            haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.TextHandleMove)
                            onSpinClick()
                        }
                        canTapToStop -> Modifier.clickable {
                            haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.LongPress)
                            onStopClick(liveHitsAtPointer)
                        }
                        else -> Modifier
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
                MythicActionButton(
                    text = "🎡 Spin (${minHits}–${maxHits}×)",
                    onClick = {
                        haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.TextHandleMove)
                        onSpinClick()
                    },
                    backgroundBrush = Brush.verticalGradient(
                        listOf(Color(0xFFFFD54F), Color(0xFFD49A1A))
                    ),
                    textColor = Color(0xFF231400),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                )
            }
            canTapToStop -> {
                MythicActionButton(
                    text = "🛑 STOP! (${liveHitsAtPointer}×)",
                    onClick = {
                        haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.LongPress)
                        onStopClick(liveHitsAtPointer)
                    },
                    backgroundBrush = Brush.verticalGradient(
                        listOf(Color(0xFFD32F2F), Color(0xFF7F0000))
                    ),
                    borderBrush = Brush.linearGradient(
                        listOf(MythicGoldHighlight, Color(0xFFFF5252))
                    ),
                    textColor = MythicCreamText,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                )
            }
            isSpinning -> {
                Box(
                    modifier = Modifier
                        .background(Color(0xFF261C08).copy(alpha = 0.92f), RoundedCornerShape(12.dp))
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
    isBrakingMultiHit: Boolean = false,
    spinTargetHits: Int? = null,
    rolledMultiHitCount: Int? = null,
    onRollMultiHit: (Card.Attack) -> Unit = {},
    onStopMultiHit: (Card.Attack, Int) -> Unit = { _, _ -> },
    showDamageText: Boolean,
    damageAmount: Int?,
    isTakingDamage: Boolean,
    isAiControlled: Boolean,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val audio = LocalGameAudio.current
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
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        val playerName = when {
            player == Player.PLAYER1 -> "PLAYER 1"
            isAiControlled -> "OLYMPUS AI"
            else -> "PLAYER 2"
        }
        val totalCardsLeft = hand.size + if (currentCard != null) 1 else 0
        val ribbonShape = RoundedCornerShape(50)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .padding(bottom = 6.dp)
                .clip(ribbonShape)
                .background(
                    if (isCurrentTurn) Color(0xEB2B1D0D) else Color(0xD414110E)
                )
                .border(
                    if (isCurrentTurn) {
                        BorderStroke(1.3.dp, MythicGoldBorderBrush)
                    } else {
                        BorderStroke(1.dp, MythicGoldPrimary.copy(alpha = 0.35f))
                    },
                    ribbonShape
                )
                .padding(horizontal = 14.dp, vertical = 5.dp)
        ) {
            Text(
                text = if (isCurrentTurn) "❖ $playerName" else playerName,
                color = if (isCurrentTurn) MythicGoldHighlight else MythicCreamText.copy(alpha = 0.8f),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.9.sp
            )
            Text(
                text = "•  $totalCardsLeft Cards",
                color = MythicMutedGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            if (graveyardCount > 0) {
                Text(
                    text = "•  💀 $graveyardCount",
                    color = Color(0xFFCE93D8),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        val isSelectingCard =
            (gameState == GameState.PLAYER1_SELECT_CARD && player == Player.PLAYER1) ||
                (gameState == GameState.PLAYER2_SELECT_CARD && player == Player.PLAYER2 && !isAiControlled)

        if (isSelectingCard) {
            val requiresPassAndPlayReveal = gameMode == GameMode.PLAYER_VS_PLAYER && !isHandRevealedInPvp
            val trayShape = RoundedCornerShape(14.dp)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth(0.98f)
                    .clip(trayShape)
                    .background(MythicObsidianDeep)
                    .border(BorderStroke(1.2.dp, MythicGoldPrimary.copy(alpha = 0.55f)), trayShape)
                    .padding(vertical = 10.dp, horizontal = 6.dp)
            ) {
                if (requiresPassAndPlayReveal) {
                    Text(
                        text = "Pass device to ${if (player == Player.PLAYER1) "Player 1" else "Player 2"}",
                        color = MythicCreamText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    MythicActionButton(
                        text = "Reveal Hand",
                        onClick = {
                            audio?.playSfx(SfxType.TAP)
                            onRevealHand()
                        }
                    )
                } else {
                    Text(
                        text = "❖  SWIPE & TAP A CARD TO INSPECT  ❖",
                        color = MythicGoldHighlight,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                    .border(
                                        BorderStroke(1.3.dp, MythicGoldPrimary.copy(alpha = 0.72f)),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        audio?.playSfx(SfxType.TAP)
                                        haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.TextHandleMove)
                                        onCardSelectedFromHand(index)
                                    }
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
                        val cardBorder = when {
                            isCardFrozen -> BorderStroke(2.5.dp, Color(0xFF40C4FF))
                            isCurrentTurn -> BorderStroke(2.dp, MythicGoldBorderBrush)
                            else -> BorderStroke(1.3.dp, MythicGoldPrimary.copy(alpha = 0.55f))
                        }

                        Box(
                            modifier = Modifier
                                .size(102.dp, 153.dp)
                                .offset(x = damageShakeOffsetX.value.dp, y = attackAnimationOffsetY.value.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(cardBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    audio?.playSfx(SfxType.TAP)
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

                    val statPlaqueShape = RoundedCornerShape(14.dp)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clip(statPlaqueShape)
                            .background(MythicObsidian)
                            .border(BorderStroke(1.2.dp, MythicGoldBorderBrush), statPlaqueShape)
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = currentCard.name,
                            fontWeight = FontWeight.ExtraBold,
                            color = MythicGoldHighlight,
                            fontSize = 15.sp,
                            letterSpacing = 0.4.sp
                        )

                        currentCard.passiveAbility?.let { passive ->
                            Text(
                                text = passive.badgeText,
                                color = Color(0xFF81D4FA),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        currentCard.specialPower?.let { power ->
                            Text(
                                text = if (currentCard.isSpecialPowerUsed) power.usedBadgeText else power.badgeText,
                                color = if (currentCard.isSpecialPowerUsed) {
                                    MythicMutedGold.copy(alpha = 0.55f)
                                } else {
                                    Color(0xFFE1BEE7)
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
                        Spacer(modifier = Modifier.height(7.dp))

                        val targetBarColor = when {
                            targetHpProgress > 0.5f -> Color(0xFF4CAF50)
                            targetHpProgress > 0.2f -> Color(0xFFFFB300)
                            else -> Color(0xFFEF5350)
                        }
                        val animatedBarColor by animateColorAsState(
                            targetValue = targetBarColor,
                            animationSpec = tween(durationMillis = 400),
                            label = "hpBarColor"
                        )
                        val barShape = RoundedCornerShape(5.dp)
                        Box(
                            modifier = Modifier
                                .width(122.dp)
                                .height(9.dp)
                                .clip(barShape)
                                .background(Color(0xFF090705))
                                .border(BorderStroke(0.8.dp, MythicGoldPrimary.copy(alpha = 0.5f)), barShape)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(animatedHpProgress)
                                    .background(animatedBarColor, barShape)
                            )
                        }

                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "HP ${currentCard.hp} / ${currentCard.maxHp}",
                            color = MythicCreamText.copy(alpha = 0.9f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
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
                        modifier = Modifier.padding(start = 12.dp)
                    ) {
                        when (currentCard.specialPower) {
                            SpecialPower.FreezeOpponent -> {
                                if (!currentCard.isSpecialPowerUsed) {
                                    MythicActionButton(
                                        text = "❄️ Freeze (1 Round)",
                                        onClick = {
                                            haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.LongPress)
                                            onActivateFreeze()
                                        },
                                        enabled = !isRollingMultiHit,
                                        backgroundBrush = Brush.verticalGradient(
                                            listOf(Color(0xF00D3B56), Color(0xF5071E2E))
                                        ),
                                        borderBrush = Brush.linearGradient(
                                            listOf(Color(0xFF80D8FF), MythicGoldPrimary)
                                        ),
                                        textColor = Color(0xFFE1F5FE),
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                }
                            }
                            SpecialPower.ReviveDefeatedCard -> {
                                if (!currentCard.isSpecialPowerUsed) {
                                    val canRevive = graveyardCount > 0 && !isRollingMultiHit
                                    MythicActionButton(
                                        text = if (graveyardCount > 0) {
                                            "💀 Revive Fallen ($graveyardCount)"
                                        } else {
                                            "💀 Revive (0 Fallen)"
                                        },
                                        onClick = {
                                            haptic.performGameHaptic(vibrationEnabled, HapticFeedbackType.TextHandleMove)
                                            onOpenReviveDialog()
                                        },
                                        enabled = canRevive,
                                        backgroundBrush = Brush.verticalGradient(
                                            listOf(Color(0xF03B174D), Color(0xF51C0A26))
                                        ),
                                        borderBrush = Brush.linearGradient(
                                            listOf(Color(0xFFE1BEE7), MythicGoldPrimary)
                                        ),
                                        textColor = Color(0xFFF3E5F5),
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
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
                                    isBraking = isBrakingMultiHit,
                                    spinTargetHits = spinTargetHits,
                                    rolledHits = rolledMultiHitCount,
                                    enableHaptics = true,
                                    onSpinClick = { onRollMultiHit(attack) },
                                    onStopClick = { liveHits -> onStopMultiHit(attack, liveHits) },
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )

                                val canStrike = !isRollingMultiHit && rolledMultiHitCount != null
                                MythicActionButton(
                                    text = "⚔  ${attack.buttonLabel(rolledMultiHitCount)}",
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
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            } else {
                                MythicActionButton(
                                    text = "⚔  ${attack.buttonLabel}",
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
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                        }
                    }
                } else if (showAiRollIndicator && multiHitAttack != null) {
                    val effect = multiHitAttack.effect as AttackEffect.RandomMultiHit
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(start = 12.dp)
                    ) {
                        MultiHitSpinWheel(
                            minHits = effect.minHits,
                            maxHits = effect.maxHits,
                            baseDamage = multiHitAttack.damage,
                            isSpinning = isRollingMultiHit,
                            isBraking = isBrakingMultiHit,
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
