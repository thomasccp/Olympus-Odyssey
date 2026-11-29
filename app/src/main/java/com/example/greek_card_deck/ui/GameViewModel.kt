package com.example.greek_card_deck.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.greek_card_deck.audio.SfxType
import com.example.greek_card_deck.model.AiDifficulty
import com.example.greek_card_deck.model.AttackEffect
import com.example.greek_card_deck.model.Card
import com.example.greek_card_deck.model.Deck
import com.example.greek_card_deck.model.GameMode
import com.example.greek_card_deck.model.GameState
import com.example.greek_card_deck.model.PassiveAbility
import com.example.greek_card_deck.model.Player
import com.example.greek_card_deck.model.SpecialPower
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

@Immutable
data class PendingHandSelection(
    val player: Player,
    val cardIndex: Int
)

@Immutable
data class GameUiState(
    val player1Hand: List<Card> = emptyList(),
    val player2Hand: List<Card> = emptyList(),
    val player1Graveyard: List<Card> = emptyList(),
    val player2Graveyard: List<Card> = emptyList(),
    val player1CurrentCard: Card? = null,
    val player2CurrentCard: Card? = null,
    val currentTurn: Player = Player.PLAYER1,
    val frozenPlayer: Player? = null,
    val inspectedPlayer: Player? = null,
    val pendingHandSelection: PendingHandSelection? = null,
    val museumCardIndex: Int? = null,
    val gameState: GameState = GameState.PRE_GAME,
    val gameMessage: String = "Select Game Mode",
    val gameMode: GameMode? = null,
    val aiDifficulty: AiDifficulty = AiDifficulty.NORMAL,
    val damageDisplayValue: Int? = null,
    val damageDisplayPlayer: Player? = null,
    val reflectedDamageValue: Int? = null,
    val showDamageDisplay: Boolean = false,
    val showHelpDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showFeedbackDialog: Boolean = false,
    val showReviveDialog: Boolean = false,
    val showExitConfirmDialog: Boolean = false,
    val isVibrationEnabled: Boolean = true,
    val isSoundEnabled: Boolean = true,
    val isMusicEnabled: Boolean = true,
    val audioEventCounter: Long = 0L,
    val lastAudioEvent: SfxType? = null,
    val isHandRevealedInPvp: Boolean = false,
    val isRollingMultiHit: Boolean = false,
    val isBrakingMultiHit: Boolean = false,
    val spinTargetHits: Int? = null,
    val rolledMultiHitCount: Int? = null,
    val winnerName: String = ""
) {
    val isMatchInProgress: Boolean
        get() = gameState != GameState.PRE_GAME &&
            gameState != GameState.DIFFICULTY_SELECTION &&
            gameState != GameState.MUSEUM &&
            gameState != GameState.GAME_OVER

    val inspectedCard: Card?
        get() = when (inspectedPlayer) {
            Player.PLAYER1 -> player1CurrentCard
            Player.PLAYER2 -> player2CurrentCard
            null -> null
        }

    val pendingSelectionCard: Card?
        get() = pendingHandSelection?.let { sel ->
            when (sel.player) {
                Player.PLAYER1 -> player1Hand.getOrNull(sel.cardIndex)
                Player.PLAYER2 -> player2Hand.getOrNull(sel.cardIndex)
            }
        }
}

data class AttackOutcome(
    val updatedAttacker: Card,
    val updatedDefender: Card,
    val actualDamage: Int,
    val reflectedDamage: Int?,
    val combatMessage: String
)

object CombatEngine {

    fun resolveAttack(
        attackerCard: Card,
        defenderCard: Card,
        attack: Card.Attack,
        random: Random = Random.Default,
        preRolledHits: Int? = null
    ): AttackOutcome {
        var actualDamage = when (val effect = attack.effect) {
            AttackEffect.Normal -> attack.damage
            is AttackEffect.RandomMultiHit -> {
                val hits = (preRolledHits ?: random.nextInt(effect.minHits, effect.maxHits + 1))
                    .coerceIn(effect.minHits, effect.maxHits)
                hits * attack.damage
            }
        }

        val prefixBuilder = StringBuilder()
        if (attack.effect is AttackEffect.RandomMultiHit) {
            val hits = actualDamage / attack.damage
            prefixBuilder.append("${attackerCard.name} unleashes $hits random punches! ")
        }

        when (val passive = defenderCard.passiveAbility) {
            is PassiveAbility.DamageReduction -> {
                actualDamage = (actualDamage - passive.amount).coerceAtLeast(0)
                prefixBuilder.append("${defenderCard.name} reduces damage by ${passive.amount}! ")
            }
            else -> Unit
        }

        val updatedDefender = defenderCard.withDamage(actualDamage)
        var updatedAttacker = attackerCard
        var reflectedDamage: Int? = null

        if (defenderCard.passiveAbility == PassiveAbility.ReflectDamage) {
            updatedAttacker = attackerCard.withDamage(actualDamage)
            reflectedDamage = actualDamage
            prefixBuilder.append("${defenderCard.name} reflects the damage! ")
        }

        val message = buildString {
            append(prefixBuilder)
            append("${attackerCard.name} used ${attack.name}! ${defenderCard.name} HP: ${updatedDefender.hp}")
            if (reflectedDamage != null) {
                append(", ${attackerCard.name} HP: ${updatedAttacker.hp}")
            }
        }

        return AttackOutcome(
            updatedAttacker = updatedAttacker,
            updatedDefender = updatedDefender,
            actualDamage = actualDamage,
            reflectedDamage = reflectedDamage,
            combatMessage = message
        )
    }

    fun selectAiCardIndex(
        hand: List<Card>,
        opponentCard: Card?,
        difficulty: AiDifficulty,
        random: Random = Random.Default
    ): Int {
        if (hand.isEmpty()) return -1
        return when (difficulty) {
            AiDifficulty.EASY -> random.nextInt(hand.size)
            AiDifficulty.NORMAL -> {
                val ranked = hand.indices.sortedByDescending { idx ->
                    val card = hand[idx]
                    card.hp + card.attacks.maxOf { it.damage }
                }
                val topPoolSize = (ranked.size / 2).coerceAtLeast(1)
                ranked[random.nextInt(topPoolSize)]
            }
            AiDifficulty.HARD -> {
                if (opponentCard?.passiveAbility == PassiveAbility.ReflectDamage) {
                    val safeCounterIndex = hand.indices
                        .filter { idx ->
                            val c = hand[idx]
                            c.passiveAbility != PassiveAbility.ReflectDamage && c.hp > opponentCard.hp
                        }
                        .minByOrNull { idx -> hand[idx].attacks.minOf { it.damage } }
                    safeCounterIndex ?: hand.indices.maxBy { hand[it].hp }
                } else {
                    hand.indices.maxBy { idx ->
                        val card = hand[idx]
                        card.hp + card.attacks.maxOf { it.damage }
                    }
                }
            }
        }
    }

    fun selectAiAttack(
        aiCard: Card,
        playerCard: Card,
        difficulty: AiDifficulty,
        random: Random = Random.Default
    ): Card.Attack = when (difficulty) {
        AiDifficulty.EASY -> aiCard.attacks.random(random)
        AiDifficulty.NORMAL -> aiCard.attacks.maxBy { expectedDamage(it) }
        AiDifficulty.HARD -> {
            if (playerCard.passiveAbility == PassiveAbility.ReflectDamage) {
                val lethalMinimal = aiCard.attacks
                    .filter { it.damage >= playerCard.hp }
                    .minByOrNull { it.damage }
                lethalMinimal ?: aiCard.attacks.minBy { it.damage }
            } else {
                aiCard.attacks.maxBy { expectedDamage(it) }
            }
        }
    }

    private fun expectedDamage(attack: Card.Attack): Int = when (val effect = attack.effect) {
        AttackEffect.Normal -> attack.damage
        is AttackEffect.RandomMultiHit -> attack.damage * ((effect.minHits + effect.maxHits) / 2)
    }

    fun selectAiReviveIndex(
        graveyard: List<Card>,
        difficulty: AiDifficulty,
        random: Random = Random.Default
    ): Int {
        if (graveyard.isEmpty()) return -1
        return when (difficulty) {
            AiDifficulty.EASY -> random.nextInt(graveyard.size)
            AiDifficulty.NORMAL, AiDifficulty.HARD -> {
                graveyard.indices.maxBy { idx ->
                    val card = graveyard[idx]
                    card.maxHp + card.attacks.maxOf { expectedDamage(it) }
                }
            }
        }
    }

    fun shouldAiActivateFreeze(
        aiCard: Card,
        playerCard: Card,
        chosenAttack: Card.Attack,
        difficulty: AiDifficulty,
        random: Random = Random.Default
    ): Boolean {
        if (aiCard.specialPower != SpecialPower.FreezeOpponent || aiCard.isSpecialPowerUsed) {
            return false
        }
        return when (difficulty) {
            AiDifficulty.EASY -> random.nextBoolean()
            AiDifficulty.NORMAL -> true
            AiDifficulty.HARD -> {
                val reduction = (playerCard.passiveAbility as? PassiveAbility.DamageReduction)?.amount ?: 0
                val projectedDamage = (expectedDamage(chosenAttack) - reduction).coerceAtLeast(0)
                // Save freeze if this attack already defeats the opponent's active card
                projectedDamage < playerCard.hp
            }
        }
    }

    fun resolveStoppedWheelHits(
        effect: AttackEffect.RandomMultiHit,
        currentSliceHits: Int?,
        random: Random = Random.Default
    ): Int {
        val sliceCount = (effect.maxHits - effect.minHits + 1).coerceAtLeast(1)
        if (currentSliceHits == null) {
            return random.nextInt(effect.minHits, effect.maxHits + 1)
        }
        val currentIdx = (currentSliceHits - effect.minHits).coerceIn(0, sliceCount - 1)
        val coastSlices = random.nextInt(2, 4) // 2..3 slices of physical wheel momentum
        val landedIdx = ((currentIdx - coastSlices) % sliceCount + sliceCount) % sliceCount
        return effect.minHits + landedIdx
    }
}

class GameViewModel : ViewModel() {
    private val deck = Deck()
    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var activeTurnJob: Job? = null
    private var damageHideJob: Job? = null

    fun setShowHelpDialog(show: Boolean) {
        _uiState.update { it.copy(showHelpDialog = show) }
    }

    fun setShowSettingsDialog(show: Boolean) {
        _uiState.update { it.copy(showSettingsDialog = show) }
    }

    fun setShowFeedbackDialog(show: Boolean) {
        _uiState.update { it.copy(showFeedbackDialog = show) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        _uiState.update { it.copy(isVibrationEnabled = enabled) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        _uiState.update { it.copy(isSoundEnabled = enabled) }
    }

    fun setMusicEnabled(enabled: Boolean) {
        _uiState.update { it.copy(isMusicEnabled = enabled) }
    }

    fun setShowReviveDialog(show: Boolean) {
        _uiState.update { it.copy(showReviveDialog = show) }
    }

    fun openMuseum() {
        activeTurnJob?.cancel()
        damageHideJob?.cancel()
        _uiState.update {
            it.copy(
                gameState = GameState.MUSEUM,
                museumCardIndex = null,
                gameMessage = "Pantheon Museum — Tap a Card to Read Its Legend"
            )
        }
    }

    fun selectMuseumCard(index: Int?) {
        val card = index?.let { Deck.UNIQUE_CARD_TEMPLATES.getOrNull(it) }
        _uiState.update {
            it.copy(
                museumCardIndex = if (card != null) index else null,
                gameMessage = if (card != null) {
                    "${card.name} — ${card.title}"
                } else {
                    "Pantheon Museum — Tap a Card to Read Its Legend"
                }
            )
        }
    }

    fun previewCardFromHand(player: Player, cardIndexInHand: Int) {
        val state = _uiState.value
        val validSelectionState =
            (player == Player.PLAYER1 && state.gameState == GameState.PLAYER1_SELECT_CARD) ||
                (player == Player.PLAYER2 && state.gameState == GameState.PLAYER2_SELECT_CARD)
        if (!validSelectionState) return

        val hand = if (player == Player.PLAYER1) state.player1Hand else state.player2Hand
        if (cardIndexInHand !in hand.indices) return

        _uiState.update {
            it.copy(pendingHandSelection = PendingHandSelection(player, cardIndexInHand))
        }
    }

    fun cancelPendingCardSelection() {
        _uiState.update { it.copy(pendingHandSelection = null) }
    }

    fun confirmPendingCardSelection() {
        val pending = _uiState.value.pendingHandSelection ?: return
        _uiState.update { it.copy(pendingHandSelection = null) }
        selectCardFromHand(pending.player, pending.cardIndex)
    }

    fun toggleInspectCard(player: Player) {
        _uiState.update { state ->
            val targetCard = if (player == Player.PLAYER1) state.player1CurrentCard else state.player2CurrentCard
            val nextInspected = if (state.inspectedPlayer == player || targetCard == null) null else player
            state.copy(inspectedPlayer = nextInspected)
        }
    }

    fun dismissInspectedCard() {
        _uiState.update { it.copy(inspectedPlayer = null) }
    }

    fun setShowExitConfirmDialog(show: Boolean) {
        _uiState.update { it.copy(showExitConfirmDialog = show) }
    }

    fun revealPvpHand() {
        _uiState.update { it.copy(isHandRevealedInPvp = true) }
    }

    fun openDifficultySelection() {
        _uiState.update {
            it.copy(
                gameState = GameState.DIFFICULTY_SELECTION,
                gameMessage = "Select AI Difficulty"
            )
        }
    }

    fun startPvpGame() {
        startNewMatch(mode = GameMode.PLAYER_VS_PLAYER, difficulty = _uiState.value.aiDifficulty)
    }

    fun startAiGame(difficulty: AiDifficulty) {
        startNewMatch(mode = GameMode.PLAYER_VS_AI, difficulty = difficulty)
    }

    fun resetToMainMenu() {
        activeTurnJob?.cancel()
        damageHideJob?.cancel()
        val current = _uiState.value
        _uiState.value = GameUiState(
            isVibrationEnabled = current.isVibrationEnabled,
            isSoundEnabled = current.isSoundEnabled,
            isMusicEnabled = current.isMusicEnabled,
            audioEventCounter = current.audioEventCounter
        )
    }

    private fun startNewMatch(mode: GameMode, difficulty: AiDifficulty) {
        activeTurnJob?.cancel()
        damageHideJob?.cancel()
        val current = _uiState.value

        deck.resetAndShuffle()
        val p1Hand = mutableListOf<Card>()
        val p2Hand = mutableListOf<Card>()
        repeat(Deck.HAND_SIZE) {
            deck.dealCard()?.let { p1Hand.add(it.resetHp()) }
            deck.dealCard()?.let { p2Hand.add(it.resetHp()) }
        }

        if (p1Hand.isEmpty() || p2Hand.isEmpty()) {
            _uiState.value = GameUiState(
                gameMode = mode,
                aiDifficulty = difficulty,
                gameState = GameState.GAME_OVER,
                isVibrationEnabled = current.isVibrationEnabled,
                isSoundEnabled = current.isSoundEnabled,
                isMusicEnabled = current.isMusicEnabled,
                audioEventCounter = current.audioEventCounter,
                gameMessage = "Error: Not enough cards to start."
            )
            return
        }

        _uiState.value = GameUiState(
            player1Hand = p1Hand,
            player2Hand = p2Hand,
            currentTurn = Player.PLAYER1,
            gameState = GameState.PLAYER1_SELECT_CARD,
            gameMessage = "Player 1, select your card.",
            gameMode = mode,
            aiDifficulty = difficulty,
            isVibrationEnabled = current.isVibrationEnabled,
            isSoundEnabled = current.isSoundEnabled,
            isMusicEnabled = current.isMusicEnabled,
            audioEventCounter = current.audioEventCounter,
            isHandRevealedInPvp = false
        )
    }

    fun selectCardFromHand(player: Player, cardIndexInHand: Int) {
        val state = _uiState.value
        val validSelectionState =
            (player == Player.PLAYER1 && state.gameState == GameState.PLAYER1_SELECT_CARD) ||
                (player == Player.PLAYER2 && state.gameState == GameState.PLAYER2_SELECT_CARD)
        if (!validSelectionState) return

        if (player == Player.PLAYER1) {
            if (cardIndexInHand !in state.player1Hand.indices) return
            val updatedHand = state.player1Hand.toMutableList()
            val chosenCard = updatedHand.removeAt(cardIndexInHand).resetHp()

            val nextState: GameState
            val nextMessage: String
            if (state.player2CurrentCard == null && state.player2Hand.isNotEmpty()) {
                nextState = GameState.PLAYER2_SELECT_CARD
                nextMessage = if (state.gameMode == GameMode.PLAYER_VS_AI) {
                    "Player 2 (AI) is choosing..."
                } else {
                    "Player 2, select card."
                }
            } else {
                nextState = if (state.currentTurn == Player.PLAYER1) GameState.PLAYER1_TURN else GameState.PLAYER2_TURN
                val attacker = attackerLabel(state.currentTurn, state.gameMode)
                nextMessage = "$attacker's Turn: ${chosenCard.name} vs ${state.player2CurrentCard?.name}"
            }

            _uiState.update {
                it.copy(
                    player1Hand = updatedHand,
                    player1CurrentCard = chosenCard,
                    pendingHandSelection = null,
                    gameState = nextState,
                    gameMessage = nextMessage,
                    showDamageDisplay = false,
                    damageDisplayValue = null,
                    damageDisplayPlayer = null,
                    reflectedDamageValue = null,
                    isRollingMultiHit = false,
                    isBrakingMultiHit = false,
                    spinTargetHits = null,
                    rolledMultiHitCount = null,
                    isHandRevealedInPvp = false,
                    audioEventCounter = it.audioEventCounter + 1,
                    lastAudioEvent = SfxType.CARD_DEPLOY
                )
            }
        } else {
            if (cardIndexInHand !in state.player2Hand.indices) return
            val updatedHand = state.player2Hand.toMutableList()
            val chosenCard = updatedHand.removeAt(cardIndexInHand).resetHp()

            val nextState: GameState
            val nextMessage: String
            if (state.player1CurrentCard != null) {
                nextState = if (state.currentTurn == Player.PLAYER1) GameState.PLAYER1_TURN else GameState.PLAYER2_TURN
                val attacker = attackerLabel(state.currentTurn, state.gameMode)
                nextMessage = "$attacker's Turn: ${state.player1CurrentCard.name} vs ${chosenCard.name}"
            } else {
                nextState = GameState.PLAYER1_SELECT_CARD
                nextMessage = "Player 1, select your card."
            }

            _uiState.update {
                it.copy(
                    player2Hand = updatedHand,
                    player2CurrentCard = chosenCard,
                    pendingHandSelection = null,
                    gameState = nextState,
                    gameMessage = nextMessage,
                    showDamageDisplay = false,
                    damageDisplayValue = null,
                    damageDisplayPlayer = null,
                    reflectedDamageValue = null,
                    isRollingMultiHit = false,
                    isBrakingMultiHit = false,
                    spinTargetHits = null,
                    rolledMultiHitCount = null,
                    isHandRevealedInPvp = false,
                    audioEventCounter = it.audioEventCounter + 1,
                    lastAudioEvent = SfxType.CARD_DEPLOY
                )
            }
        }

        scheduleStateDrivenActions()
    }

    fun activateFreezePower() {
        val state = _uiState.value
        if (state.isRollingMultiHit || state.frozenPlayer != null) return

        val isP1Turn = state.currentTurn == Player.PLAYER1 && state.gameState == GameState.PLAYER1_TURN
        val isP2HumanTurn = state.currentTurn == Player.PLAYER2 &&
            state.gameState == GameState.PLAYER2_TURN &&
            state.gameMode != GameMode.PLAYER_VS_AI
        if (!isP1Turn && !isP2HumanTurn) return

        val attackerCard = (if (isP1Turn) state.player1CurrentCard else state.player2CurrentCard) ?: return
        val defenderCard = (if (isP1Turn) state.player2CurrentCard else state.player1CurrentCard) ?: return
        if (attackerCard.specialPower != SpecialPower.FreezeOpponent || attackerCard.isSpecialPowerUsed) return

        val targetFrozenPlayer = if (isP1Turn) Player.PLAYER2 else Player.PLAYER1
        val updatedAttacker = attackerCard.withSpecialPowerUsed()

        _uiState.update {
            it.copy(
                player1CurrentCard = if (isP1Turn) updatedAttacker else it.player1CurrentCard,
                player2CurrentCard = if (isP1Turn) it.player2CurrentCard else updatedAttacker,
                frozenPlayer = targetFrozenPlayer,
                audioEventCounter = it.audioEventCounter + 1,
                lastAudioEvent = SfxType.FREEZE,
                gameMessage = "❄️ ${attackerCard.name} froze ${defenderCard.name} for 1 round! Choose an attack!"
            )
        }
    }

    fun reviveCardFromGraveyard(indexInGraveyard: Int) {
        val state = _uiState.value
        if (state.isRollingMultiHit) return

        val isP1Turn = state.currentTurn == Player.PLAYER1 && state.gameState == GameState.PLAYER1_TURN
        val isP2HumanTurn = state.currentTurn == Player.PLAYER2 &&
            state.gameState == GameState.PLAYER2_TURN &&
            state.gameMode != GameMode.PLAYER_VS_AI
        if (!isP1Turn && !isP2HumanTurn) return

        val attackerCard = (if (isP1Turn) state.player1CurrentCard else state.player2CurrentCard) ?: return
        if (attackerCard.specialPower != SpecialPower.ReviveDefeatedCard || attackerCard.isSpecialPowerUsed) return

        val graveyard = if (isP1Turn) state.player1Graveyard else state.player2Graveyard
        if (indexInGraveyard !in graveyard.indices) return

        val updatedGraveyard = graveyard.toMutableList()
        val revivedCard = updatedGraveyard.removeAt(indexInGraveyard).resetHp()
        val updatedAttacker = attackerCard.withSpecialPowerUsed()
        val attackerName = attackerLabel(state.currentTurn, state.gameMode)

        _uiState.update {
            if (isP1Turn) {
                it.copy(
                    player1CurrentCard = updatedAttacker,
                    player1Graveyard = updatedGraveyard,
                    player1Hand = it.player1Hand + revivedCard,
                    showReviveDialog = false,
                    audioEventCounter = it.audioEventCounter + 1,
                    lastAudioEvent = SfxType.REVIVE,
                    gameMessage = "💀 ${attackerCard.name} brought back ${revivedCard.name} to $attackerName's hand! Choose an attack!"
                )
            } else {
                it.copy(
                    player2CurrentCard = updatedAttacker,
                    player2Graveyard = updatedGraveyard,
                    player2Hand = it.player2Hand + revivedCard,
                    showReviveDialog = false,
                    audioEventCounter = it.audioEventCounter + 1,
                    lastAudioEvent = SfxType.REVIVE,
                    gameMessage = "💀 ${attackerCard.name} brought back ${revivedCard.name} to $attackerName's hand! Choose an attack!"
                )
            }
        }
    }

    fun rollMultiHit(attack: Card.Attack) {
        if (attack.effect !is AttackEffect.RandomMultiHit) return
        val state = _uiState.value
        if (state.isRollingMultiHit || state.rolledMultiHitCount != null) return

        val isP1Turn = state.currentTurn == Player.PLAYER1 && state.gameState == GameState.PLAYER1_TURN
        val isP2HumanTurn = state.currentTurn == Player.PLAYER2 &&
            state.gameState == GameState.PLAYER2_TURN &&
            state.gameMode != GameMode.PLAYER_VS_AI
        if (!isP1Turn && !isP2HumanTurn) return

        val attackerCard = (if (isP1Turn) state.player1CurrentCard else state.player2CurrentCard) ?: return

        activeTurnJob?.cancel()
        _uiState.update {
            it.copy(
                isRollingMultiHit = true,
                isBrakingMultiHit = false,
                spinTargetHits = null,
                rolledMultiHitCount = null,
                gameMessage = "${attackerCard.name} is spinning the Wheel of Fate! Tap STOP to lock your punches!"
            )
        }
    }

    fun stopMultiHitSpin(attack: Card.Attack, currentSliceHits: Int? = null) {
        val effect = attack.effect as? AttackEffect.RandomMultiHit ?: return
        val state = _uiState.value
        if (!state.isRollingMultiHit || state.isBrakingMultiHit || state.rolledMultiHitCount != null) return

        val isP1Turn = state.currentTurn == Player.PLAYER1 && state.gameState == GameState.PLAYER1_TURN
        val isP2HumanTurn = state.currentTurn == Player.PLAYER2 &&
            state.gameState == GameState.PLAYER2_TURN &&
            state.gameMode != GameMode.PLAYER_VS_AI
        if (!isP1Turn && !isP2HumanTurn) return

        val attackerCard = (if (isP1Turn) state.player1CurrentCard else state.player2CurrentCard) ?: return
        val finalHits = CombatEngine.resolveStoppedWheelHits(effect, currentSliceHits)

        _uiState.update {
            it.copy(
                isBrakingMultiHit = true,
                spinTargetHits = finalHits,
                gameMessage = "Wheel slowing down..."
            )
        }

        activeTurnJob?.cancel()
        activeTurnJob = viewModelScope.launch {
            delay(WHEEL_BRAKE_DURATION_MS)
            val totalRawDamage = finalHits * attack.damage
            _uiState.update {
                it.copy(
                    isRollingMultiHit = false,
                    isBrakingMultiHit = false,
                    spinTargetHits = finalHits,
                    rolledMultiHitCount = finalHits,
                    gameMessage = "${attackerCard.name} locked ${finalHits}× punches ($totalRawDamage DMG)! Tap ${attack.name} to strike!"
                )
            }
        }
    }

    private suspend fun runAiMultiHitRollSequence(
        attackerName: String,
        attack: Card.Attack,
        effect: AttackEffect.RandomMultiHit
    ): Int {
        val finalHits = Random.nextInt(effect.minHits, effect.maxHits + 1)
        _uiState.update {
            it.copy(
                isRollingMultiHit = true,
                isBrakingMultiHit = false,
                spinTargetHits = null,
                rolledMultiHitCount = null,
                gameMessage = "$attackerName is spinning the Wheel of Fate..."
            )
        }

        delay(WHEEL_AI_FREE_SPIN_MS)

        _uiState.update {
            it.copy(
                isBrakingMultiHit = true,
                spinTargetHits = finalHits,
                gameMessage = "$attackerName stops the wheel..."
            )
        }

        delay(WHEEL_BRAKE_DURATION_MS)

        val totalRawDamage = finalHits * attack.damage
        _uiState.update {
            it.copy(
                isRollingMultiHit = false,
                isBrakingMultiHit = false,
                spinTargetHits = finalHits,
                rolledMultiHitCount = finalHits,
                gameMessage = "$attackerName spun ${finalHits}× punches ($totalRawDamage DMG)!"
            )
        }
        return finalHits
    }

    fun performAttack(attack: Card.Attack) {
        val state = _uiState.value
        if (state.gameState == GameState.ROUND_PROCESSING || state.isRollingMultiHit) return

        val isP1Turn = state.currentTurn == Player.PLAYER1 && state.gameState == GameState.PLAYER1_TURN
        val isP2Turn = state.currentTurn == Player.PLAYER2 && state.gameState == GameState.PLAYER2_TURN
        if (!isP1Turn && !isP2Turn) return

        val isHumanTurn = isP1Turn || state.gameMode != GameMode.PLAYER_VS_AI
        if (attack.effect is AttackEffect.RandomMultiHit && state.rolledMultiHitCount == null && isHumanTurn) {
            rollMultiHit(attack)
            return
        }

        val p1Card = state.player1CurrentCard ?: return
        val p2Card = state.player2CurrentCard ?: return

        val attackerCard = if (isP1Turn) p1Card else p2Card
        val defenderCard = if (isP1Turn) p2Card else p1Card
        val defenderPlayer = if (isP1Turn) Player.PLAYER2 else Player.PLAYER1

        val outcome = CombatEngine.resolveAttack(
            attackerCard = attackerCard,
            defenderCard = defenderCard,
            attack = attack,
            preRolledHits = if (attack.effect is AttackEffect.RandomMultiHit) state.rolledMultiHitCount else null
        )

        val hitSfx = if (outcome.actualDamage >= 70) SfxType.HIT_HEAVY else SfxType.HIT_LIGHT

        _uiState.update {
            it.copy(
                player1CurrentCard = if (isP1Turn) outcome.updatedAttacker else outcome.updatedDefender,
                player2CurrentCard = if (isP1Turn) outcome.updatedDefender else outcome.updatedAttacker,
                gameState = GameState.ROUND_PROCESSING,
                damageDisplayValue = outcome.actualDamage,
                damageDisplayPlayer = defenderPlayer,
                reflectedDamageValue = outcome.reflectedDamage,
                showDamageDisplay = true,
                showReviveDialog = false,
                isRollingMultiHit = false,
                isBrakingMultiHit = false,
                spinTargetHits = null,
                rolledMultiHitCount = null,
                audioEventCounter = it.audioEventCounter + 1,
                lastAudioEvent = hitSfx,
                gameMessage = outcome.combatMessage
            )
        }

        damageHideJob?.cancel()
        damageHideJob = viewModelScope.launch {
            delay(1200L)
            _uiState.update { it.copy(showDamageDisplay = false) }
        }

        scheduleStateDrivenActions()
    }

    private fun scheduleStateDrivenActions() {
        activeTurnJob?.cancel()
        val snapshot = _uiState.value

        when {
            snapshot.gameState == GameState.ROUND_PROCESSING -> {
                activeTurnJob = viewModelScope.launch {
                    delay(1500L)
                    processRoundEnd()
                }
            }
            snapshot.gameMode == GameMode.PLAYER_VS_AI && snapshot.gameState == GameState.PLAYER2_SELECT_CARD -> {
                activeTurnJob = viewModelScope.launch {
                    delay(1500L)
                    val current = _uiState.value
                    val index = CombatEngine.selectAiCardIndex(
                        hand = current.player2Hand,
                        opponentCard = current.player1CurrentCard,
                        difficulty = current.aiDifficulty
                    )
                    if (index >= 0) {
                        selectCardFromHand(Player.PLAYER2, index)
                    }
                }
            }
            snapshot.gameMode == GameMode.PLAYER_VS_AI && snapshot.gameState == GameState.PLAYER2_TURN -> {
                activeTurnJob = viewModelScope.launch {
                    delay(1200L)
                    var current = _uiState.value
                    var aiCard = current.player2CurrentCard ?: return@launch
                    val playerCard = current.player1CurrentCard ?: return@launch

                    if (aiCard.specialPower == SpecialPower.ReviveDefeatedCard &&
                        !aiCard.isSpecialPowerUsed &&
                        current.player2Graveyard.isNotEmpty()
                    ) {
                        val reviveIdx = CombatEngine.selectAiReviveIndex(
                            graveyard = current.player2Graveyard,
                            difficulty = current.aiDifficulty
                        )
                        if (reviveIdx in current.player2Graveyard.indices) {
                            val updatedGraveyard = current.player2Graveyard.toMutableList()
                            val revived = updatedGraveyard.removeAt(reviveIdx).resetHp()
                            aiCard = aiCard.withSpecialPowerUsed()
                            _uiState.update {
                                it.copy(
                                    player2CurrentCard = aiCard,
                                    player2Graveyard = updatedGraveyard,
                                    player2Hand = it.player2Hand + revived,
                                    audioEventCounter = it.audioEventCounter + 1,
                                    lastAudioEvent = SfxType.REVIVE,
                                    gameMessage = "💀 AI's ${aiCard.name} brought back ${revived.name} from the Underworld!"
                                )
                            }
                            delay(1000L)
                            current = _uiState.value
                        }
                    }

                    val chosenAttack = CombatEngine.selectAiAttack(
                        aiCard = aiCard,
                        playerCard = playerCard,
                        difficulty = current.aiDifficulty
                    )

                    if (current.frozenPlayer == null &&
                        CombatEngine.shouldAiActivateFreeze(
                            aiCard = aiCard,
                            playerCard = playerCard,
                            chosenAttack = chosenAttack,
                            difficulty = current.aiDifficulty
                        )
                    ) {
                        aiCard = aiCard.withSpecialPowerUsed()
                        _uiState.update {
                            it.copy(
                                player2CurrentCard = aiCard,
                                frozenPlayer = Player.PLAYER1,
                                audioEventCounter = it.audioEventCounter + 1,
                                lastAudioEvent = SfxType.FREEZE,
                                gameMessage = "❄️ AI's ${aiCard.name} froze ${playerCard.name} for 1 round!"
                            )
                        }
                        delay(1000L)
                    }

                    if (chosenAttack.effect is AttackEffect.RandomMultiHit) {
                        runAiMultiHitRollSequence(
                            attackerName = aiCard.name,
                            attack = chosenAttack,
                            effect = chosenAttack.effect
                        )
                        delay(650L)
                    }
                    performAttack(chosenAttack)
                }
            }
        }
    }

    private fun processRoundEnd() {
        val state = _uiState.value
        val p1Card = state.player1CurrentCard
        val p2Card = state.player2CurrentCard
        val message = state.gameMessage
        val p2Label = if (state.gameMode == GameMode.PLAYER_VS_AI) "AI" else "Player 2"

        val p1Defeated = p1Card?.isDefeated == true
        val p2Defeated = p2Card?.isDefeated == true

        val nextP1Graveyard = if (p1Card != null && p1Card.isDefeated) {
            state.player1Graveyard + p1Card.resetHp()
        } else {
            state.player1Graveyard
        }
        val nextP2Graveyard = if (p2Card != null && p2Card.isDefeated) {
            state.player2Graveyard + p2Card.resetHp()
        } else {
            state.player2Graveyard
        }

        if (p1Defeated && p2Defeated) {
            val baseState = state.copy(
                player1Graveyard = nextP1Graveyard,
                player2Graveyard = nextP2Graveyard,
                frozenPlayer = null,
                inspectedPlayer = null
            )
            val next = when {
                state.player1Hand.isEmpty() && state.player2Hand.isEmpty() -> baseState.copy(
                    player1CurrentCard = null,
                    player2CurrentCard = null,
                    winnerName = "No one",
                    gameMessage = "$message\nDouble KO! It's a draw.",
                    gameState = GameState.GAME_OVER
                )
                state.player1Hand.isEmpty() -> baseState.copy(
                    player1CurrentCard = null,
                    player2CurrentCard = null,
                    winnerName = p2Label,
                    gameMessage = "$message\n$p2Label Wins! Player 1 has no cards left.",
                    gameState = GameState.GAME_OVER
                )
                state.player2Hand.isEmpty() -> baseState.copy(
                    player1CurrentCard = null,
                    player2CurrentCard = null,
                    winnerName = "Player 1",
                    gameMessage = "$message\nPlayer 1 Wins! $p2Label has no cards left.",
                    gameState = GameState.GAME_OVER
                )
                else -> baseState.copy(
                    player1CurrentCard = null,
                    player2CurrentCard = null,
                    currentTurn = Player.PLAYER1,
                    gameState = GameState.PLAYER1_SELECT_CARD,
                    gameMessage = "$message\nDouble KO! Player 1, select a new card.",
                    isHandRevealedInPvp = false
                )
            }
            _uiState.value = clearDamageIndicators(next)
            scheduleStateDrivenActions()
            return
        }

        if (p1Defeated) {
            val clearedFreeze = if (state.frozenPlayer == Player.PLAYER1) null else state.frozenPlayer
            val clearedInspect = if (state.inspectedPlayer == Player.PLAYER1) null else state.inspectedPlayer
            val baseState = state.copy(
                player1Graveyard = nextP1Graveyard,
                frozenPlayer = clearedFreeze,
                inspectedPlayer = clearedInspect
            )
            val next = if (state.player1Hand.isEmpty()) {
                baseState.copy(
                    player1CurrentCard = null,
                    winnerName = p2Label,
                    gameMessage = "$message\n$p2Label Wins! Player 1 is defeated.",
                    gameState = GameState.GAME_OVER
                )
            } else {
                baseState.copy(
                    player1CurrentCard = null,
                    currentTurn = Player.PLAYER1,
                    gameState = GameState.PLAYER1_SELECT_CARD,
                    gameMessage = "$message\nPlayer 1's card defeated! Select a new one.",
                    isHandRevealedInPvp = false
                )
            }
            _uiState.value = clearDamageIndicators(next)
            scheduleStateDrivenActions()
            return
        }

        if (p2Defeated) {
            val clearedFreeze = if (state.frozenPlayer == Player.PLAYER2) null else state.frozenPlayer
            val clearedInspect = if (state.inspectedPlayer == Player.PLAYER2) null else state.inspectedPlayer
            val baseState = state.copy(
                player2Graveyard = nextP2Graveyard,
                frozenPlayer = clearedFreeze,
                inspectedPlayer = clearedInspect
            )
            val next = if (state.player2Hand.isEmpty()) {
                baseState.copy(
                    player2CurrentCard = null,
                    winnerName = "Player 1",
                    gameMessage = "$message\nPlayer 1 Wins! $p2Label is defeated.",
                    gameState = GameState.GAME_OVER
                )
            } else {
                baseState.copy(
                    player2CurrentCard = null,
                    currentTurn = Player.PLAYER2,
                    gameState = GameState.PLAYER2_SELECT_CARD,
                    gameMessage = "$message\n$p2Label's card defeated! Choosing next...",
                    isHandRevealedInPvp = false
                )
            }
            _uiState.value = clearDamageIndicators(next)
            scheduleStateDrivenActions()
            return
        }

        val naturalNextTurn = if (state.currentTurn == Player.PLAYER1) Player.PLAYER2 else Player.PLAYER1
        if (state.frozenPlayer == naturalNextTurn) {
            val frozenCardName = if (naturalNextTurn == Player.PLAYER1) {
                p1Card?.name ?: "Player 1's card"
            } else {
                p2Card?.name ?: "$p2Label's card"
            }
            val continuingTurn = state.currentTurn
            val continuingGameState = if (continuingTurn == Player.PLAYER1) {
                GameState.PLAYER1_TURN
            } else {
                GameState.PLAYER2_TURN
            }
            val attacker = attackerLabel(continuingTurn, state.gameMode)

            _uiState.value = clearDamageIndicators(
                state.copy(
                    currentTurn = continuingTurn,
                    gameState = continuingGameState,
                    frozenPlayer = null,
                    gameMessage = "$message\n❄️ $frozenCardName is frozen for 1 round! $attacker's Turn again!"
                )
            )
            scheduleStateDrivenActions()
            return
        }

        val nextGameState = if (naturalNextTurn == Player.PLAYER1) GameState.PLAYER1_TURN else GameState.PLAYER2_TURN
        val attacker = attackerLabel(naturalNextTurn, state.gameMode)

        _uiState.value = clearDamageIndicators(
            state.copy(
                currentTurn = naturalNextTurn,
                gameState = nextGameState,
                gameMessage = "$attacker's Turn."
            )
        )
        scheduleStateDrivenActions()
    }

    private fun clearDamageIndicators(state: GameUiState): GameUiState {
        val gameOverSfx = if (state.gameState == GameState.GAME_OVER) {
            if (state.winnerName == "AI") SfxType.DEFEAT else SfxType.VICTORY
        } else {
            null
        }
        return state.copy(
            showDamageDisplay = false,
            damageDisplayValue = null,
            damageDisplayPlayer = null,
            reflectedDamageValue = null,
            pendingHandSelection = null,
            isRollingMultiHit = false,
            isBrakingMultiHit = false,
            spinTargetHits = null,
            rolledMultiHitCount = null,
            audioEventCounter = if (gameOverSfx != null) state.audioEventCounter + 1 else state.audioEventCounter,
            lastAudioEvent = gameOverSfx ?: state.lastAudioEvent
        )
    }

    private fun attackerLabel(turn: Player, mode: GameMode?): String = when {
        turn == Player.PLAYER1 -> "Player 1"
        mode == GameMode.PLAYER_VS_AI -> "AI"
        else -> "Player 2"
    }

    companion object {
        const val WHEEL_AI_FREE_SPIN_MS = 750L
        const val WHEEL_BRAKE_DURATION_MS = 820L
    }
}
