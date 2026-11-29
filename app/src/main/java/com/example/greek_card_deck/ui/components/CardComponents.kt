package com.example.greek_card_deck.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.greek_card_deck.model.Card
import com.example.greek_card_deck.model.GameMode
import com.example.greek_card_deck.model.GameState
import com.example.greek_card_deck.model.Player
import kotlinx.coroutines.launch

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
        enter = fadeIn(tween(100)) + scaleIn(initialScale = 0.2f, animationSpec = tween(250, easing = EaseOutBack)),
        exit = fadeOut(tween(500)) + slideOutVertically(targetOffsetY = { -200 }, animationSpec = tween(500)),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            val infiniteTransition = rememberInfiniteTransition(label = "shockwave")
            val ringScale by infiniteTransition.animateFloat(
                initialValue = 1f,
                targetValue = 2.5f,
                animationSpec = infiniteRepeatable(
                    animation = tween(400),
                    repeatMode = RepeatMode.Restart
                ),
                label = "scale"
            )
            val ringAlpha by infiniteTransition.animateFloat(
                initialValue = 0.7f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(400),
                    repeatMode = RepeatMode.Restart
                ),
                label = "alpha"
            )

            Box(
                modifier = Modifier
                    .size(60.dp)
                    .graphicsLayer(scaleX = ringScale, scaleY = ringScale, alpha = ringAlpha)
                    .border(2.dp, if (stableDamageAmount > 40) Color.Red else Color.Yellow, CircleShape)
            )

            Text(
                text = "-$stableDamageAmount",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.8f),
                        offset = Offset(4f, 4f),
                        blurRadius = 15f
                    )
                ),
                color = if (stableDamageAmount > 40) Color(0xFFFF1744) else Color(0xFFFFD600),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun PlayerArea(
    player: Player,
    currentCard: Card?,
    hand: List<Card>,
    isCurrentTurn: Boolean,
    gameState: GameState,
    gameMode: GameMode?,
    isHandRevealedInPvp: Boolean,
    onRevealHand: () -> Unit,
    onCardSelectedFromHand: (Int) -> Unit,
    onAttackSelected: (Card.Attack) -> Unit,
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
    val attackAnimationOffsetY = remember { Animatable(0f) }
    val damageShakeOffsetX = remember { Animatable(0f) }

    LaunchedEffect(isTakingDamage) {
        if (isTakingDamage && (damageAmount ?: 0) > 0) {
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
                                    .size(85.dp, 125.dp)
                                    .border(BorderStroke(1.dp, glassBorder), RoundedCornerShape(8.dp))
                                    .clickable { onCardSelectedFromHand(index) }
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
                    Box(contentAlignment = Alignment.TopCenter) {
                        CardImage(
                            card = currentCard,
                            modifier = Modifier
                                .size(100.dp, 150.dp)
                                .offset(x = damageShakeOffsetX.value.dp, y = attackAnimationOffsetY.value.dp)
                        )

                        DamageBurst(
                            visible = showDamageText && isTakingDamage && damageAmount != null && damageAmount > 0,
                            stableDamageAmount = stableDamageAmount,
                            modifier = Modifier.offset(y = (-60).dp)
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

                        val hpProgress = (currentCard.hp.toFloat() / currentCard.maxHp.toFloat()).coerceIn(0f, 1f)
                        Spacer(modifier = Modifier.height(8.dp))

                        val barColor = when {
                            hpProgress > 0.5f -> Color(0xFF43A047)
                            hpProgress > 0.2f -> Color(0xFFFFB300)
                            else -> Color(0xFFE53935)
                        }
                        Box(
                            modifier = Modifier
                                .width(120.dp)
                                .height(10.dp)
                                .background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(5.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(hpProgress)
                                    .background(barColor, RoundedCornerShape(5.dp))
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

                val canShowButtons = isCurrentTurn && !isAiControlled &&
                    (gameState == GameState.PLAYER1_TURN || gameState == GameState.PLAYER2_TURN)

                if (canShowButtons) {
                    Column(modifier = Modifier.padding(start = 20.dp)) {
                        currentCard.attacks.forEach { attack ->
                            Button(
                                onClick = {
                                    coroutineScope.launch {
                                        attackAnimationOffsetY.animateTo(
                                            targetValue = if (player == Player.PLAYER1) 25f else -25f,
                                            animationSpec = tween(100)
                                        )
                                        attackAnimationOffsetY.animateTo(0f, tween(100))
                                    }
                                    onAttackSelected(attack)
                                },
                                modifier = Modifier.padding(bottom = 6.dp),
                                shape = RoundedCornerShape(12.dp),
                                elevation = ButtonDefaults.elevatedButtonElevation(defaultElevation = 2.dp)
                            ) {
                                Text(attack.buttonLabel, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }
}
