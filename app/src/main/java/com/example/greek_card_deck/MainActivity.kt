package com.example.greek_card_deck

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.greek_card_deck.model.GameMode
import com.example.greek_card_deck.model.GameState
import com.example.greek_card_deck.model.Player
import com.example.greek_card_deck.ui.GameViewModel
import com.example.greek_card_deck.ui.components.PlayerArea
import com.example.greek_card_deck.ui.screens.DifficultySelectionScreen
import com.example.greek_card_deck.ui.screens.ExitMatchConfirmDialog
import com.example.greek_card_deck.ui.screens.GameOverScreen
import com.example.greek_card_deck.ui.screens.HelpDialog
import com.example.greek_card_deck.ui.screens.MainMenuScreen
import com.example.greek_card_deck.ui.theme.GreekCardDeckTheme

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
    val state by gameViewModel.uiState.collectAsStateWithLifecycle()

    val graphiteColor = Color(0xFF2D2D2D)
    val glassColor = Color.White.copy(alpha = 0.55f)
    val glassBorder = Color.White.copy(alpha = 0.35f)

    BackHandler(enabled = state.gameState != GameState.PRE_GAME) {
        when {
            state.isMatchInProgress -> gameViewModel.setShowExitConfirmDialog(true)
            else -> gameViewModel.resetToMainMenu()
        }
    }

    if (state.showHelpDialog) {
        HelpDialog(onDismiss = { gameViewModel.setShowHelpDialog(false) })
    }

    if (state.showExitConfirmDialog) {
        ExitMatchConfirmDialog(
            onConfirmExit = { gameViewModel.resetToMainMenu() },
            onDismiss = { gameViewModel.setShowExitConfirmDialog(false) }
        )
    }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Olympus Odyssey",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 8.dp),
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = state.gameMessage,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                color = graphiteColor,
                fontWeight = FontWeight.Normal,
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .padding(vertical = 8.dp)
                    .background(glassColor, RoundedCornerShape(20.dp))
                    .border(BorderStroke(1.dp, glassBorder), RoundedCornerShape(20.dp))
                    .padding(16.dp)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (state.gameState) {
                    GameState.PRE_GAME -> {
                        MainMenuScreen(
                            onPlayVsHuman = { gameViewModel.startPvpGame() },
                            onPlayVsAi = { gameViewModel.openDifficultySelection() },
                            onShowHelp = { gameViewModel.setShowHelpDialog(true) }
                        )
                    }
                    GameState.DIFFICULTY_SELECTION -> {
                        DifficultySelectionScreen(
                            onDifficultySelected = { difficulty -> gameViewModel.startAiGame(difficulty) },
                            onBack = { gameViewModel.resetToMainMenu() },
                            glassColor = glassColor,
                            glassBorder = glassBorder,
                            graphiteColor = graphiteColor
                        )
                    }
                    GameState.GAME_OVER -> {
                        GameOverScreen(
                            winnerName = state.winnerName,
                            onPlayAgain = { gameViewModel.resetToMainMenu() },
                            glassColor = glassColor,
                            glassBorder = glassBorder,
                            graphiteColor = graphiteColor
                        )
                    }
                    else -> {
                        val isLandscape =
                            LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                painter = painterResource(id = R.drawable.game_background),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )

                            @Composable
                            fun renderPlayer1(areaModifier: Modifier) {
                                PlayerArea(
                                    player = Player.PLAYER1,
                                    currentCard = state.player1CurrentCard,
                                    hand = state.player1Hand,
                                    isCurrentTurn = state.currentTurn == Player.PLAYER1,
                                    gameState = state.gameState,
                                    gameMode = state.gameMode,
                                    isHandRevealedInPvp = state.isHandRevealedInPvp,
                                    onRevealHand = { gameViewModel.revealPvpHand() },
                                    onCardSelectedFromHand = { index ->
                                        gameViewModel.selectCardFromHand(Player.PLAYER1, index)
                                    },
                                    onAttackSelected = { attack -> gameViewModel.performAttack(attack) },
                                    isRollingMultiHit = state.currentTurn == Player.PLAYER1 && state.isRollingMultiHit,
                                    spinTargetHits = if (state.currentTurn == Player.PLAYER1) state.spinTargetHits else null,
                                    rolledMultiHitCount = if (state.currentTurn == Player.PLAYER1) state.rolledMultiHitCount else null,
                                    onRollMultiHit = { attack -> gameViewModel.rollMultiHit(attack) },
                                    showDamageText = state.showDamageDisplay,
                                    damageAmount = if (state.damageDisplayPlayer == Player.PLAYER1) {
                                        state.damageDisplayValue
                                    } else {
                                        state.reflectedDamageValue
                                    },
                                    isTakingDamage = (state.damageDisplayPlayer == Player.PLAYER1 && state.damageDisplayValue != null) ||
                                        (state.damageDisplayPlayer == Player.PLAYER2 && state.reflectedDamageValue != null),
                                    isAiControlled = false,
                                    modifier = areaModifier,
                                    glassColor = glassColor,
                                    glassBorder = glassBorder,
                                    graphiteColor = graphiteColor
                                )
                            }

                            @Composable
                            fun renderPlayer2(areaModifier: Modifier) {
                                PlayerArea(
                                    player = Player.PLAYER2,
                                    currentCard = state.player2CurrentCard,
                                    hand = state.player2Hand,
                                    isCurrentTurn = state.currentTurn == Player.PLAYER2,
                                    gameState = state.gameState,
                                    gameMode = state.gameMode,
                                    isHandRevealedInPvp = state.isHandRevealedInPvp,
                                    onRevealHand = { gameViewModel.revealPvpHand() },
                                    onCardSelectedFromHand = { index ->
                                        gameViewModel.selectCardFromHand(Player.PLAYER2, index)
                                    },
                                    onAttackSelected = { attack -> gameViewModel.performAttack(attack) },
                                    isRollingMultiHit = state.currentTurn == Player.PLAYER2 && state.isRollingMultiHit,
                                    spinTargetHits = if (state.currentTurn == Player.PLAYER2) state.spinTargetHits else null,
                                    rolledMultiHitCount = if (state.currentTurn == Player.PLAYER2) state.rolledMultiHitCount else null,
                                    onRollMultiHit = { attack -> gameViewModel.rollMultiHit(attack) },
                                    showDamageText = state.showDamageDisplay,
                                    damageAmount = if (state.damageDisplayPlayer == Player.PLAYER2) {
                                        state.damageDisplayValue
                                    } else {
                                        state.reflectedDamageValue
                                    },
                                    isTakingDamage = (state.damageDisplayPlayer == Player.PLAYER2 && state.damageDisplayValue != null) ||
                                        (state.damageDisplayPlayer == Player.PLAYER1 && state.reflectedDamageValue != null),
                                    isAiControlled = state.gameMode == GameMode.PLAYER_VS_AI,
                                    modifier = areaModifier,
                                    glassColor = glassColor,
                                    glassBorder = glassBorder,
                                    graphiteColor = graphiteColor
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

            if (state.isMatchInProgress) {
                Button(
                    onClick = { gameViewModel.setShowExitConfirmDialog(true) },
                    modifier = Modifier.padding(bottom = 16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.65f))
                ) {
                    Text("Return to Main Menu", color = Color.White)
                }
            }
        }
    }
}
