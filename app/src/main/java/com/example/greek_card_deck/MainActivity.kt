package com.example.greek_card_deck

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.greek_card_deck.audio.GameAudioManager
import com.example.greek_card_deck.audio.LocalGameAudio
import com.example.greek_card_deck.audio.MusicTrack
import com.example.greek_card_deck.audio.SfxType
import com.example.greek_card_deck.model.Deck
import com.example.greek_card_deck.model.GameMode
import com.example.greek_card_deck.model.GameState
import com.example.greek_card_deck.model.Player
import com.example.greek_card_deck.ui.GameViewModel
import com.example.greek_card_deck.ui.components.ArenaTopHud
import com.example.greek_card_deck.ui.components.CardInspectionOverlay
import com.example.greek_card_deck.ui.components.HandCardSelectionOverlay
import com.example.greek_card_deck.ui.components.LocalVibrationEnabled
import com.example.greek_card_deck.ui.components.PlayerArea
import com.example.greek_card_deck.ui.screens.DifficultySelectionScreen
import com.example.greek_card_deck.ui.screens.ExitMatchConfirmDialog
import com.example.greek_card_deck.ui.screens.FeedbackDialog
import com.example.greek_card_deck.ui.screens.GameOverScreen
import com.example.greek_card_deck.ui.screens.GraveyardReviveDialog
import com.example.greek_card_deck.ui.screens.HelpDialog
import com.example.greek_card_deck.ui.screens.MainMenuScreen
import com.example.greek_card_deck.ui.screens.MuseumScreen
import com.example.greek_card_deck.ui.screens.SettingsDialog
import com.example.greek_card_deck.ui.theme.GreekCardDeckTheme
import com.example.greek_card_deck.util.recordVictoryAndMaybePromptReview
import kotlinx.coroutines.delay

private const val PREFS_NAME = "olympus_odyssey_prefs"
private const val KEY_VIBRATION_ENABLED = "vibration_enabled"
private const val KEY_SOUND_ENABLED = "sound_enabled"
private const val KEY_MUSIC_ENABLED = "music_enabled"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GreekCardDeckTheme {
                CardGameScreen()
            }
        }
    }
}

@Composable
fun CardGameScreen(
    modifier: Modifier = Modifier,
    gameViewModel: GameViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember(context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    val audioManager = remember(context) { GameAudioManager(context) }

    DisposableEffect(lifecycleOwner, audioManager) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> audioManager.setForeground(true)
                Lifecycle.Event.ON_PAUSE -> audioManager.setForeground(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioManager.release()
        }
    }

    LaunchedEffect(prefs, audioManager) {
        val savedVibration = prefs.getBoolean(KEY_VIBRATION_ENABLED, true)
        val savedSound = prefs.getBoolean(KEY_SOUND_ENABLED, true)
        val savedMusic = prefs.getBoolean(KEY_MUSIC_ENABLED, true)
        gameViewModel.setVibrationEnabled(savedVibration)
        gameViewModel.setSoundEnabled(savedSound)
        gameViewModel.setMusicEnabled(savedMusic)
        audioManager.setSoundEnabled(savedSound)
        audioManager.setMusicEnabled(savedMusic)
    }

    val state by gameViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.gameState) {
        val track = if (state.isMatchInProgress) MusicTrack.BATTLE else MusicTrack.TEMPLE
        audioManager.setMusicTrack(track)
    }

    LaunchedEffect(state.audioEventCounter) {
        if (state.audioEventCounter > 0L) {
            state.lastAudioEvent?.let { sfx -> audioManager.playSfx(sfx) }
        }
    }

    LaunchedEffect(state.gameState, state.winnerName) {
        val isHumanVictory = state.gameState == GameState.GAME_OVER &&
            state.winnerName.isNotEmpty() &&
            state.winnerName != "AI" &&
            state.winnerName != "No one"
        if (isHumanVictory) {
            delay(1200L)
            recordVictoryAndMaybePromptReview(context, prefs)
        }
    }

    BackHandler(
        enabled = state.pendingSelectionCard != null ||
            state.inspectedCard != null ||
            state.gameState != GameState.PRE_GAME
    ) {
        when {
            state.pendingSelectionCard != null -> gameViewModel.cancelPendingCardSelection()
            state.inspectedCard != null -> gameViewModel.dismissInspectedCard()
            state.gameState == GameState.MUSEUM && state.museumCardIndex != null -> {
                gameViewModel.selectMuseumCard(null)
            }
            state.isMatchInProgress -> gameViewModel.setShowExitConfirmDialog(true)
            else -> gameViewModel.resetToMainMenu()
        }
    }

    CompositionLocalProvider(
        LocalVibrationEnabled provides state.isVibrationEnabled,
        LocalGameAudio provides audioManager
    ) {
        if (state.showHelpDialog) {
            HelpDialog(onDismiss = { gameViewModel.setShowHelpDialog(false) })
        }

        if (state.showSettingsDialog) {
            SettingsDialog(
                isMusicEnabled = state.isMusicEnabled,
                onMusicChanged = { enabled ->
                    prefs.edit { putBoolean(KEY_MUSIC_ENABLED, enabled) }
                    gameViewModel.setMusicEnabled(enabled)
                    audioManager.setMusicEnabled(enabled)
                },
                isSoundEnabled = state.isSoundEnabled,
                onSoundChanged = { enabled ->
                    prefs.edit { putBoolean(KEY_SOUND_ENABLED, enabled) }
                    gameViewModel.setSoundEnabled(enabled)
                    audioManager.setSoundEnabled(enabled)
                    if (enabled) audioManager.playSfx(SfxType.TAP)
                },
                isVibrationEnabled = state.isVibrationEnabled,
                onVibrationChanged = { enabled ->
                    prefs.edit { putBoolean(KEY_VIBRATION_ENABLED, enabled) }
                    gameViewModel.setVibrationEnabled(enabled)
                },
                onOpenFeedback = {
                    audioManager.playSfx(SfxType.TAP)
                    gameViewModel.setShowSettingsDialog(false)
                    gameViewModel.setShowFeedbackDialog(true)
                },
                onDismiss = { gameViewModel.setShowSettingsDialog(false) }
            )
        }

        if (state.showFeedbackDialog) {
            FeedbackDialog(
                onDismiss = { gameViewModel.setShowFeedbackDialog(false) }
            )
        }

        if (state.showReviveDialog) {
            val activeGraveyard = if (state.currentTurn == Player.PLAYER1) {
                state.player1Graveyard
            } else {
                state.player2Graveyard
            }
            GraveyardReviveDialog(
                graveyard = activeGraveyard,
                onSelectCard = { index -> gameViewModel.reviveCardFromGraveyard(index) },
                onDismiss = { gameViewModel.setShowReviveDialog(false) }
            )
        }

        if (state.showExitConfirmDialog) {
            ExitMatchConfirmDialog(
                onConfirmExit = { gameViewModel.resetToMainMenu() },
                onDismiss = { gameViewModel.setShowExitConfirmDialog(false) }
            )
        }

        val isTitleScreen = state.gameState == GameState.PRE_GAME ||
            state.gameState == GameState.DIFFICULTY_SELECTION

        Box(modifier = modifier.fillMaxSize()) {
            Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                if (isTitleScreen) {
                    when (state.gameState) {
                        GameState.PRE_GAME -> {
                            MainMenuScreen(
                                onPlayVsHuman = { gameViewModel.startPvpGame() },
                                onPlayVsAi = { gameViewModel.openDifficultySelection() },
                                onOpenMuseum = { gameViewModel.openMuseum() },
                                onShowHelp = { gameViewModel.setShowHelpDialog(true) },
                                onShowSettings = { gameViewModel.setShowSettingsDialog(true) },
                                onShowFeedback = { gameViewModel.setShowFeedbackDialog(true) },
                                contentPadding = innerPadding
                            )
                        }
                        GameState.DIFFICULTY_SELECTION -> {
                            DifficultySelectionScreen(
                                onDifficultySelected = { difficulty ->
                                    audioManager.playSfx(SfxType.TAP)
                                    gameViewModel.startAiGame(difficulty)
                                },
                                onBack = {
                                    audioManager.playSfx(SfxType.TAP)
                                    gameViewModel.resetToMainMenu()
                                },
                                contentPadding = innerPadding
                            )
                        }
                        else -> Unit
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.game_background),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )

                        // Warm obsidian-tinted scrim for high contrast against the bright sky art
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Color(
                                        if (state.gameState == GameState.MUSEUM) 0x7A0E0B08 else 0x42120D07
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .padding(innerPadding)
                                .fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val navLabel = when {
                                state.isMatchInProgress -> "← Retreat"
                                state.gameState == GameState.MUSEUM && state.museumCardIndex != null -> "← All Cards"
                                else -> "← Menu"
                            }
                            val navAction: () -> Unit = {
                                audioManager.playSfx(SfxType.TAP)
                                when {
                                    state.isMatchInProgress -> gameViewModel.setShowExitConfirmDialog(true)
                                    state.gameState == GameState.MUSEUM && state.museumCardIndex != null -> {
                                        gameViewModel.selectMuseumCard(null)
                                    }
                                    else -> gameViewModel.resetToMainMenu()
                                }
                            }

                            ArenaTopHud(
                                gameState = state.gameState,
                                gameMode = state.gameMode,
                                gameMessage = state.gameMessage,
                                navButtonLabel = navLabel,
                                onNavButtonClick = navAction,
                                onOpenSettings = {
                                    audioManager.playSfx(SfxType.TAP)
                                    gameViewModel.setShowSettingsDialog(true)
                                }
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                when (state.gameState) {
                                    GameState.MUSEUM -> {
                                        MuseumScreen(
                                            cards = Deck.UNIQUE_CARD_TEMPLATES,
                                            selectedCardIndex = state.museumCardIndex,
                                            onSelectCard = { index -> gameViewModel.selectMuseumCard(index) }
                                        )
                                    }
                                    GameState.GAME_OVER -> {
                                        GameOverScreen(
                                            winnerName = state.winnerName,
                                            onPlayAgain = {
                                                audioManager.playSfx(SfxType.TAP)
                                                gameViewModel.resetToMainMenu()
                                            }
                                        )
                                    }
                                    else -> {
                                        val isLandscape =
                                            LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

                                        @Composable
                                        fun renderPlayer1(areaModifier: Modifier) {
                                            PlayerArea(
                                                player = Player.PLAYER1,
                                                currentCard = state.player1CurrentCard,
                                                hand = state.player1Hand,
                                                graveyardCount = state.player1Graveyard.size,
                                                isCardFrozen = state.frozenPlayer == Player.PLAYER1,
                                                isCurrentTurn = state.currentTurn == Player.PLAYER1,
                                                gameState = state.gameState,
                                                gameMode = state.gameMode,
                                                isHandRevealedInPvp = state.isHandRevealedInPvp,
                                                onRevealHand = { gameViewModel.revealPvpHand() },
                                                onCardSelectedFromHand = { index ->
                                                    gameViewModel.previewCardFromHand(Player.PLAYER1, index)
                                                },
                                                onInspectCard = { gameViewModel.toggleInspectCard(Player.PLAYER1) },
                                                onAttackSelected = { attack -> gameViewModel.performAttack(attack) },
                                                onActivateFreeze = { gameViewModel.activateFreezePower() },
                                                onOpenReviveDialog = { gameViewModel.setShowReviveDialog(true) },
                                                isRollingMultiHit = state.currentTurn == Player.PLAYER1 && state.isRollingMultiHit,
                                                isBrakingMultiHit = state.currentTurn == Player.PLAYER1 && state.isBrakingMultiHit,
                                                spinTargetHits = if (state.currentTurn == Player.PLAYER1) state.spinTargetHits else null,
                                                rolledMultiHitCount = if (state.currentTurn == Player.PLAYER1) state.rolledMultiHitCount else null,
                                                onRollMultiHit = { attack -> gameViewModel.rollMultiHit(attack) },
                                                onStopMultiHit = { attack, liveHits ->
                                                    gameViewModel.stopMultiHitSpin(attack, liveHits)
                                                },
                                                showDamageText = state.showDamageDisplay,
                                                damageAmount = if (state.damageDisplayPlayer == Player.PLAYER1) {
                                                    state.damageDisplayValue
                                                } else {
                                                    state.reflectedDamageValue
                                                },
                                                isTakingDamage = (state.damageDisplayPlayer == Player.PLAYER1 && state.damageDisplayValue != null) ||
                                                    (state.damageDisplayPlayer == Player.PLAYER2 && state.reflectedDamageValue != null),
                                                isAiControlled = false,
                                                modifier = areaModifier
                                            )
                                        }

                                        @Composable
                                        fun renderPlayer2(areaModifier: Modifier) {
                                            PlayerArea(
                                                player = Player.PLAYER2,
                                                currentCard = state.player2CurrentCard,
                                                hand = state.player2Hand,
                                                graveyardCount = state.player2Graveyard.size,
                                                isCardFrozen = state.frozenPlayer == Player.PLAYER2,
                                                isCurrentTurn = state.currentTurn == Player.PLAYER2,
                                                gameState = state.gameState,
                                                gameMode = state.gameMode,
                                                isHandRevealedInPvp = state.isHandRevealedInPvp,
                                                onRevealHand = { gameViewModel.revealPvpHand() },
                                                onCardSelectedFromHand = { index ->
                                                    gameViewModel.previewCardFromHand(Player.PLAYER2, index)
                                                },
                                                onInspectCard = { gameViewModel.toggleInspectCard(Player.PLAYER2) },
                                                onAttackSelected = { attack -> gameViewModel.performAttack(attack) },
                                                onActivateFreeze = { gameViewModel.activateFreezePower() },
                                                onOpenReviveDialog = { gameViewModel.setShowReviveDialog(true) },
                                                isRollingMultiHit = state.currentTurn == Player.PLAYER2 && state.isRollingMultiHit,
                                                isBrakingMultiHit = state.currentTurn == Player.PLAYER2 && state.isBrakingMultiHit,
                                                spinTargetHits = if (state.currentTurn == Player.PLAYER2) state.spinTargetHits else null,
                                                rolledMultiHitCount = if (state.currentTurn == Player.PLAYER2) state.rolledMultiHitCount else null,
                                                onRollMultiHit = { attack -> gameViewModel.rollMultiHit(attack) },
                                                onStopMultiHit = { attack, liveHits ->
                                                    gameViewModel.stopMultiHitSpin(attack, liveHits)
                                                },
                                                showDamageText = state.showDamageDisplay,
                                                damageAmount = if (state.damageDisplayPlayer == Player.PLAYER2) {
                                                    state.damageDisplayValue
                                                } else {
                                                    state.reflectedDamageValue
                                                },
                                                isTakingDamage = (state.damageDisplayPlayer == Player.PLAYER2 && state.damageDisplayValue != null) ||
                                                    (state.damageDisplayPlayer == Player.PLAYER1 && state.reflectedDamageValue != null),
                                                isAiControlled = state.gameMode == GameMode.PLAYER_VS_AI,
                                                modifier = areaModifier
                                            )
                                        }

                                        if (isLandscape) {
                                            Row(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                renderPlayer1(Modifier.weight(1f).fillMaxHeight())
                                                renderPlayer2(Modifier.weight(1f).fillMaxHeight())
                                            }
                                        } else {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.SpaceAround
                                            ) {
                                                renderPlayer1(Modifier.weight(1f))
                                                renderPlayer2(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            CardInspectionOverlay(
                card = state.inspectedCard,
                isFrozen = state.inspectedPlayer != null && state.frozenPlayer == state.inspectedPlayer,
                onDismiss = { gameViewModel.dismissInspectedCard() }
            )

            val pendingPlayerLabel = when (state.pendingHandSelection?.player) {
                Player.PLAYER2 -> "Player 2"
                else -> "Player 1"
            }
            HandCardSelectionOverlay(
                card = state.pendingSelectionCard,
                playerLabel = pendingPlayerLabel,
                onConfirm = { gameViewModel.confirmPendingCardSelection() },
                onBack = { gameViewModel.cancelPendingCardSelection() }
            )
        }
    }
}
