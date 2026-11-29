package com.example.greek_card_deck.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.greek_card_deck.audio.LocalGameAudio
import com.example.greek_card_deck.audio.SfxType
import com.example.greek_card_deck.model.Card
import com.example.greek_card_deck.ui.components.CardImage
import com.example.greek_card_deck.ui.components.LocalVibrationEnabled

@Composable
fun MuseumScreen(
    cards: List<Card>,
    selectedCardIndex: Int?,
    onSelectCard: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val audio = LocalGameAudio.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current

    Box(modifier = modifier.fillMaxSize()) {
        val selectedCard = selectedCardIndex?.let { cards.getOrNull(it) }
        if (selectedCard != null) {
            MuseumCardDetailView(
                card = selectedCard,
                cardIndex = selectedCardIndex,
                totalCards = cards.size,
                onPrevious = {
                    audio?.playSfx(SfxType.TAP)
                    if (vibrationEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    val prev = if (selectedCardIndex > 0) selectedCardIndex - 1 else cards.lastIndex
                    onSelectCard(prev)
                },
                onNext = {
                    audio?.playSfx(SfxType.TAP)
                    if (vibrationEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    val next = if (selectedCardIndex < cards.lastIndex) selectedCardIndex + 1 else 0
                    onSelectCard(next)
                }
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 108.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(
                    items = cards,
                    key = { _, card -> card.name }
                ) { index, card ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .background(
                                    Color(0xFF1E1B18).copy(alpha = 0.85f),
                                    RoundedCornerShape(14.dp)
                                )
                                .border(
                                    BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.55f)),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    audio?.playSfx(SfxType.TAP)
                                    if (vibrationEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelectCard(index)
                                }
                                .padding(8.dp)
                        ) {
                            CardImage(
                                card = card,
                                modifier = Modifier
                                    .size(94.dp, 141.dp)
                                    .border(
                                        BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                                        RoundedCornerShape(8.dp)
                                    )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = card.name,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "HP ${card.maxHp}",
                                color = Color(0xFFFFE082),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
            }
        }
    }
}

@Composable
private fun MuseumCardDetailView(
    card: Card,
    cardIndex: Int,
    totalCards: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            OutlinedButton(
                onClick = onPrevious,
                border = BorderStroke(1.dp, Color(0xFFD4AF37)),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text("◀ Prev", color = Color(0xFFFFECA8), fontWeight = FontWeight.SemiBold)
            }

            Text(
                text = "❖  ${cardIndex + 1} / $totalCards  ❖",
                color = Color(0xFFFFECA8),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold
            )

            OutlinedButton(
                onClick = onNext,
                border = BorderStroke(1.dp, Color(0xFFD4AF37)),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text("Next ▶", color = Color(0xFFFFECA8), fontWeight = FontWeight.SemiBold)
            }
        }

        if (isLandscape) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    CardImage(
                        card = card,
                        modifier = Modifier
                            .size(170.dp, 255.dp)
                            .border(BorderStroke(2.dp, Color(0xFFFFD54F)), RoundedCornerShape(12.dp))
                    )
                }
                MuseumLoreCard(
                    card = card,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                CardImage(
                    card = card,
                    modifier = Modifier
                        .size(210.dp, 315.dp)
                        .border(BorderStroke(2.5.dp, Color(0xFFFFD54F)), RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.height(14.dp))
                MuseumLoreCard(
                    card = card,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun MuseumLoreCard(
    card: Card,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Color(0xFF1C1917).copy(alpha = 0.92f), RoundedCornerShape(18.dp))
            .border(BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.6f)), RoundedCornerShape(18.dp))
            .padding(18.dp)
    ) {
        Text(
            text = card.name,
            color = Color(0xFFFFE082),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold
        )
        if (card.title.isNotBlank()) {
            Text(
                text = card.title,
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.titleSmall,
                fontStyle = FontStyle.Italic,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatPill(text = "❤️ ${card.maxHp} HP", borderColor = Color(0xFF66BB6A))
            card.attacks.forEach { attack ->
                StatPill(text = "⚔️ ${attack.buttonLabel}", borderColor = Color(0xFFFFB74D))
            }
            card.passiveAbility?.let { passive ->
                StatPill(text = "🛡️ ${passive.badgeText}", borderColor = Color(0xFF4FC3F7))
            }
            card.specialPower?.let { power ->
                StatPill(text = "✨ ${power.badgeText}", borderColor = Color(0xFFCE93D8))
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Mythology & Legend",
            color = Color(0xFFFFD54F),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = card.lore,
            color = Color.White.copy(alpha = 0.92f),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Start
        )
    }
}

@Composable
private fun StatPill(
    text: String,
    borderColor: Color
) {
    Box(
        modifier = Modifier
            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
            .border(BorderStroke(1.dp, borderColor.copy(alpha = 0.8f)), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
