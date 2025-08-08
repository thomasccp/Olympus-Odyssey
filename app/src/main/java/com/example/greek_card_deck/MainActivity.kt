package com.example.greek_card_deck

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.greek_card_deck.ui.theme.GreekCardDeckTheme
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random // For AI logic
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.SizeTransform
import androidx.compose.ui.text.font.FontStyle


// Card and Deck classes are assumed to be in their respective files

enum class Player { PLAYER1, PLAYER2 }
enum class GameState {
    PRE_GAME,
    PLAYER1_SELECT_CARD,
    PLAYER2_SELECT_CARD,
    PLAYER1_TURN,
    PLAYER2_TURN,
    ROUND_PROCESSING,
    GAME_OVER
}

enum class GameMode {
    PLAYER_VS_PLAYER,
    PLAYER_VS_AI
}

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
fun CardGameScreen(modifier: Modifier = Modifier) {
    val mainDeck = remember { Deck() }
    var player1Hand by remember { mutableStateOf<MutableList<Card>>(mutableListOf()) }
    var player2Hand by remember { mutableStateOf<MutableList<Card>>(mutableListOf()) }
    var player1CurrentCard by remember { mutableStateOf<Card?>(null) }
    var player2CurrentCard by remember { mutableStateOf<Card?>(null) }

    var currentTurn by remember { mutableStateOf(Player.PLAYER1) }
    var gameState by remember { mutableStateOf(GameState.PRE_GAME) }
    var gameMessage by remember { mutableStateOf("Select Game Mode") }

    var gameMode by remember { mutableStateOf<GameMode?>(null) }

    var damageDisplayValue by remember { mutableStateOf<Int?>(null) }
    var damageDisplayPlayer by remember { mutableStateOf<Player?>(null) }
    var showDamageDisplay by remember { mutableStateOf(false) }

    LaunchedEffect(showDamageDisplay) {
        if (showDamageDisplay) {
            delay(2000L)
            showDamageDisplay = false
        }
    }

    fun startGameLogic() {
        mainDeck.shuffle() // Consider Deck.resetAndShuffle() if cards aren't fresh
        val tempP1Hand = mutableListOf<Card>()
        val tempP2Hand = mutableListOf<Card>()
        for (i in 0 until 17) { // Assuming Card.copy() is used by dealCard or here
            mainDeck.dealCard()?.let { tempP1Hand.add(it.copy()) } // Ensure fresh copies
            mainDeck.dealCard()?.let { tempP2Hand.add(it.copy()) } // Ensure fresh copies
        }
        player1Hand = tempP1Hand
        player2Hand = tempP2Hand
        player1CurrentCard = null
        player2CurrentCard = null
        showDamageDisplay = false

        if (player1Hand.isEmpty() || player2Hand.isEmpty()) {
            gameMessage = "Error: Not enough cards to start."
            gameState = GameState.GAME_OVER
            return
        }

        currentTurn = Player.PLAYER1 // P1 designated to attack first after selections
        gameState = GameState.PLAYER1_SELECT_CARD
        gameMessage = "Player 1, select your card."
        Log.d("GameSetup", "P1 Hand: ${player1Hand.size}, P2 Hand: ${player2Hand.size}. Mode: $gameMode. Initial Turn: $currentTurn")
    }

    fun playerSelectsCard(player: Player, cardIndexInHand: Int) {
        val hand = if (player == Player.PLAYER1) player1Hand else player2Hand
        if (cardIndexInHand < 0 || cardIndexInHand >= hand.size) {
            Log.e("GameLogic", "Invalid card index: $cardIndexInHand for hand size: ${hand.size}")
            return
        }
        val selectedCardOriginal = hand.removeAt(cardIndexInHand)
        val activeCard = selectedCardOriginal.copy()

        if (player == Player.PLAYER1) {
            player1CurrentCard = activeCard
            if (player2CurrentCard == null && player2Hand.isNotEmpty()) {
                gameState = GameState.PLAYER2_SELECT_CARD
                gameMessage = if (gameMode == GameMode.PLAYER_VS_AI) "Player 2 (AI) is choosing..." else "Player 2, select card."
            } else if (player2CurrentCard != null) {
                gameState = GameState.PLAYER1_TURN
                gameMessage = "Player 1's Turn: ${player1CurrentCard?.name} vs ${player2CurrentCard?.name}"
            } else {
                gameMessage = "Player 1 wins! Player 2 has no cards left."
                gameState = GameState.GAME_OVER
            }
        } else {
            player2CurrentCard = activeCard
            if (player1CurrentCard != null) {
                if (currentTurn == Player.PLAYER1) {
                    gameState = GameState.PLAYER1_TURN
                } else {
                    gameState = GameState.PLAYER2_TURN
                }
                val attackerName = if (currentTurn == Player.PLAYER1) "Player 1" else if (gameMode == GameMode.PLAYER_VS_AI && currentTurn == Player.PLAYER2) "Player 2 (AI)" else "Player 2"
                gameMessage = "$attackerName's Turn: ${player1CurrentCard?.name} vs ${player2CurrentCard?.name}"

            } else if (player1Hand.isEmpty()) {
                gameMessage = "${if(gameMode == GameMode.PLAYER_VS_AI) "AI" else "Player 2"} wins! Player 1 has no cards to select."
                gameState = GameState.GAME_OVER
            } else {
                gameState = GameState.PLAYER1_SELECT_CARD
                gameMessage = "Player 1, select your card."
            }
        }
    }

    fun handleAttack(attackerCard: Card, defenderCard: Card, attack: Card.Attack) {
        val attackerPlayer = currentTurn

        if (!((gameState == GameState.PLAYER1_TURN && attackerPlayer == Player.PLAYER1) ||
                    (gameState == GameState.PLAYER2_TURN && attackerPlayer == Player.PLAYER2))) {
            Log.w("GameLogic", "Attack attempt outside of turn or wrong state. Attacker: $attackerPlayer, GameState: $gameState")
            return
        }

        var actualDamage = attack.damage
        var messagePrefix = ""

        if (attackerCard.name == "Koalemos" && attack.name == "Punch") {
            val numPunches = Random.nextInt(1, 11)
            actualDamage = numPunches * 10
            messagePrefix += "${attackerCard.name} (Koalemos) unleashes $numPunches random punches! "
            Log.d("SpecialAbility", "Koalemos attacked with $numPunches punches, total damage: $actualDamage")
        }

        if (defenderCard.name == "Alexiores") {
            val reduction = 20
            actualDamage = (actualDamage - reduction).coerceAtLeast(0)
            messagePrefix = "${defenderCard.name} (Alexiores) reduces damage by $reduction! "
            Log.d("SpecialAbility", "Alexiores defended. Original damage: ${attack.damage}, Reduced to: $actualDamage")
        }

        Log.d("GameLogic", "${attackerCard.name} (Player ${attackerPlayer}) attacks ${defenderCard.name} with ${attack.name} for $actualDamage damage (original: ${attack.damage}).")
        defenderCard.takeDamage(actualDamage)

        damageDisplayValue = actualDamage
        damageDisplayPlayer = if (attackerPlayer == Player.PLAYER1) Player.PLAYER2 else Player.PLAYER1
        showDamageDisplay = true

        Log.d("GameLogic", "${defenderCard.name} HP after attack: ${defenderCard.hp}")
        gameMessage = messagePrefix + "${attackerCard.name} used ${attack.name} on ${defenderCard.name}, dealing $actualDamage damage! ${defenderCard.name} HP: ${defenderCard.hp}"
        gameState = GameState.ROUND_PROCESSING
    }

    fun performAiCardSelection() {
        if (gameMode == GameMode.PLAYER_VS_AI && gameState == GameState.PLAYER2_SELECT_CARD) {
            if (player2Hand.isNotEmpty()) {
                val randomIndex = Random.nextInt(player2Hand.size)
                Log.d("AI_Logic", "AI selected card at index $randomIndex: ${player2Hand[randomIndex].name}")
                playerSelectsCard(Player.PLAYER2, randomIndex)
            } else {
                Log.e("AI_Logic", "AI has no cards to select from hand.")
            }
        }
    }

    fun performAiAttack() {
        if (gameMode == GameMode.PLAYER_VS_AI && currentTurn == Player.PLAYER2 && gameState == GameState.PLAYER2_TURN) {
            val aiCard = player2CurrentCard
            val opponentCard = player1CurrentCard
            if (aiCard != null && opponentCard != null && aiCard.attacks.isNotEmpty()) {
                val randomAttackIndex = Random.nextInt(aiCard.attacks.size)
                val selectedAttack = aiCard.attacks[randomAttackIndex]
                Log.d("AI_Logic", "AI performing attack with ${aiCard.name} using ${selectedAttack.name}")
                handleAttack(aiCard, opponentCard, selectedAttack)
            } else {
                Log.e("AI_Logic", "AI cannot attack. AI Card: ${aiCard?.name}, Opponent Card: ${opponentCard?.name}, Attacks: ${aiCard?.attacks?.size}")
            }
        }
    }

    fun processRoundEnd() {
        val p1Card = player1CurrentCard
        val p2Card = player2CurrentCard
        var message = gameMessage
        var nextGameState = gameState
        var roundOverForDefender = false

        val attackerWhoseTurnJustEnded = currentTurn
        val defenderPlayer = if (attackerWhoseTurnJustEnded == Player.PLAYER1) Player.PLAYER2 else Player.PLAYER1
        val defendingCard = if (defenderPlayer == Player.PLAYER1) p1Card else p2Card
        val defenderHand = if (defenderPlayer == Player.PLAYER1) player1Hand else player2Hand
        val defenderName = if (defenderPlayer == Player.PLAYER1) "Player 1" else if (gameMode == GameMode.PLAYER_VS_AI) "Player 2 (AI)" else "Player 2"

        if (defendingCard?.isDefeated() == true) {
            roundOverForDefender = true
            message += "\n${defendingCard.name} is defeated!"
            if (defenderPlayer == Player.PLAYER1) player1CurrentCard = null else player2CurrentCard = null

            if (defenderHand.isNotEmpty()) {
                message += "\n$defenderName, select your next card."
                nextGameState = if (defenderPlayer == Player.PLAYER1) GameState.PLAYER1_SELECT_CARD else GameState.PLAYER2_SELECT_CARD
                currentTurn = defenderPlayer
            } else {
                message += "\n$defenderName has no more cards!"
                val winner = attackerWhoseTurnJustEnded
                val winnerName = if (winner == Player.PLAYER1) "Player 1" else if (gameMode == GameMode.PLAYER_VS_AI) "Player 2 (AI)" else "Player 2"
                message += "\n${winnerName} wins!"
                nextGameState = GameState.GAME_OVER
            }
        }

        if (nextGameState != GameState.GAME_OVER && !roundOverForDefender) {
            currentTurn = if (attackerWhoseTurnJustEnded == Player.PLAYER1) Player.PLAYER2 else Player.PLAYER1
            nextGameState = if (currentTurn == Player.PLAYER1) GameState.PLAYER1_TURN else GameState.PLAYER2_TURN
            val nextAttackerName = if (currentTurn == Player.PLAYER1) "Player 1" else if (gameMode == GameMode.PLAYER_VS_AI) "Player 2 (AI)" else "Player 2"
            message = "$nextAttackerName's Turn."
            if (player1CurrentCard != null && player2CurrentCard != null) {
                message += " ${player1CurrentCard?.name} vs ${player2CurrentCard?.name}"
            }
        }
        gameMessage = message.trim()
        gameState = nextGameState
    }

    LaunchedEffect(gameState, gameMode, player2Hand.size) {
        if (gameState == GameState.PLAYER2_SELECT_CARD && gameMode == GameMode.PLAYER_VS_AI) {
            if (player2Hand.isNotEmpty()){
                gameMessage = "Player 2 (AI) is choosing a card..."
                delay(1500L)
                performAiCardSelection()
            } else {
                Log.w("AI_Trigger", "AI's turn to select card, but hand is empty.")
            }
        }
    }

    LaunchedEffect(gameState, currentTurn, gameMode, player1CurrentCard, player2CurrentCard) {
        if (gameState == GameState.PLAYER2_TURN && currentTurn == Player.PLAYER2 && gameMode == GameMode.PLAYER_VS_AI) {
            if (player1CurrentCard != null && player2CurrentCard != null && player2CurrentCard!!.attacks.isNotEmpty()) {
                gameMessage = "Player 2 (AI) is choosing an attack..."
                delay(1500L)
                performAiAttack()
            } else {
                Log.w("AI_Trigger", "AI's turn to attack, but conditions not met. P1Card: ${player1CurrentCard?.name}, P2Card: ${player2CurrentCard?.name}, P2Attacks: ${player2CurrentCard?.attacks?.size}")
            }
        }
    }

    LaunchedEffect(gameState) {
        if (gameState == GameState.ROUND_PROCESSING) {
            delay(if (showDamageDisplay) 500L else 100L)
            processRoundEnd()
        }
    }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "Olympus Odyssey", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = gameMessage,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .padding(vertical = 8.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (gameState) {
                    GameState.PRE_GAME -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.title_image),
                                contentDescription = "App Title Background",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .padding(start = 16.dp, end = 16.dp, bottom = 48.dp)
                            ) {
                                Button(
                                    onClick = {
                                        gameMode = GameMode.PLAYER_VS_PLAYER
                                        startGameLogic()
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 4.dp),
                                    modifier = Modifier.fillMaxWidth(0.7f)
                                ) {
                                    Text("Play vs Human")
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = {
                                        gameMode = GameMode.PLAYER_VS_AI
                                        startGameLogic()
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 4.dp),
                                    modifier = Modifier.fillMaxWidth(0.7f)
                                ) {
                                    Text("Play vs AI")
                                }
                            }
                        }
                    }
                    GameState.GAME_OVER -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(id = R.drawable.game_background),
                                contentDescription = "Game board background",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Button(
                                onClick = {
                                    gameMode = null
                                    gameState = GameState.PRE_GAME
                                    gameMessage = "Select Game Mode"
                                    player1Hand = mutableListOf()
                                    player2Hand = mutableListOf()
                                    player1CurrentCard = null
                                    player2CurrentCard = null
                                },
                                modifier = Modifier.padding(16.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 4.dp)
                            ) {
                                Text("Play Again? (Select Mode)")
                            }
                        }
                    }
                    else -> {
                        if (gameMode != null) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Image(
                                        painter = painterResource(id = R.drawable.game_background),
                                contentDescription = "Game board background",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                                )
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceAround,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    PlayerArea(
                                        player = Player.PLAYER1,
                                        currentCard = player1CurrentCard,
                                        hand = player1Hand,
                                        isCurrentTurn = currentTurn == Player.PLAYER1,
                                        gameState = gameState,
                                        onCardSelectedFromHand = { index -> playerSelectsCard(Player.PLAYER1, index) },
                                        onAttackSelected = { attack ->
                                            if (player1CurrentCard != null && player2CurrentCard != null) {
                                                handleAttack(player1CurrentCard!!, player2CurrentCard!!, attack)
                                            }
                                        },
                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                        showDamageText = showDamageDisplay,
                                        damageAmount = damageDisplayValue,
                                        isTakingDamage = damageDisplayPlayer == Player.PLAYER1,
                                        isAiControlled = false
                                    )
                                    HorizontalDivider(
                                        modifier = Modifier.fillMaxWidth(0.9f).padding(vertical = 4.dp),
                                        thickness = 1.dp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                    PlayerArea(
                                        player = Player.PLAYER2,
                                        currentCard = player2CurrentCard,
                                        hand = player2Hand,
                                        isCurrentTurn = currentTurn == Player.PLAYER2,
                                        gameState = gameState,
                                        onCardSelectedFromHand = { index -> playerSelectsCard(Player.PLAYER2, index) },
                                        onAttackSelected = { attack ->
                                            if (player2CurrentCard != null && player1CurrentCard != null) {
                                                handleAttack(player2CurrentCard!!, player1CurrentCard!!, attack)
                                            }
                                        },
                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                        showDamageText = showDamageDisplay,
                                        damageAmount = damageDisplayValue,
                                        isTakingDamage = damageDisplayPlayer == Player.PLAYER2,
                                        isAiControlled = gameMode == GameMode.PLAYER_VS_AI
                                    )
                                }
                            }
                        } else {
                            Text("Error: Game mode not selected for active game.", modifier = Modifier.align(Alignment.Center))
                        }
                    }
                }
            }

            if (gameState != GameState.PRE_GAME && gameState != GameState.GAME_OVER && gameMode != null) {
                Button(
                    onClick = {
                        gameState = GameState.PRE_GAME
                        gameMode = null
                        gameMessage = "Select Game Mode"
                        player1Hand = mutableListOf()
                        player2Hand = mutableListOf()
                        player1CurrentCard = null
                        player2CurrentCard = null
                        showDamageDisplay = false
                        damageDisplayValue = null
                        damageDisplayPlayer = null
                    },
                    modifier = Modifier.padding(bottom = 16.dp, top = 8.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp, pressedElevation = 2.dp)
                ) {
                    Text("Return to Main Menu")
                }
            } else {
                Spacer(modifier = Modifier.height(56.dp))
            }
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
    onCardSelectedFromHand: (Int) -> Unit,
    onAttackSelected: (Card.Attack) -> Unit,
    modifier: Modifier = Modifier,
    showDamageText: Boolean,
    damageAmount: Int?,
    isTakingDamage: Boolean,
    isAiControlled: Boolean
) {
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val attackAnimationOffsetY = remember { Animatable(0f) }

    val isActive = (player == Player.PLAYER1 && (gameState == GameState.PLAYER1_TURN || gameState == GameState.PLAYER1_SELECT_CARD)) ||
                   (player == Player.PLAYER2 && (gameState == GameState.PLAYER2_TURN || gameState == GameState.PLAYER2_SELECT_CARD))

    val animatedBackgroundAlpha by animateFloatAsState(
        targetValue = if (isActive) 0.25f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "PlayerAreaBackgroundAlpha"
    )
    val animatedBorderColor by animateColorAsState(
        targetValue = if (isActive) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(durationMillis = 300),
        label = "PlayerAreaBorderColor"
    )
    val activeTurnStylingModifier = Modifier
        .background(
            color = MaterialTheme.colorScheme.primary.copy(alpha = animatedBackgroundAlpha),
            shape = RoundedCornerShape(8.dp)
        )
        .border(width = 2.dp, color = animatedBorderColor, shape = RoundedCornerShape(8.dp))

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
        modifier = modifier
            .then(activeTurnStylingModifier)
            .padding(8.dp)
            .fillMaxHeight()
            .verticalScroll(scrollState)
    ) {

        // Card Selection UI (remains at the top)
        if (gameState == GameState.PLAYER1_SELECT_CARD && player == Player.PLAYER1) {
            Text("Select a Card:", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                modifier = Modifier.fillMaxWidth().height(130.dp).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f), RoundedCornerShape(8.dp)).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(hand) { index, cardInHand ->
                    Box(modifier = Modifier.clickable { onCardSelectedFromHand(index) }.padding(vertical = 4.dp)) {
                        CardImage(card = cardInHand, modifier = Modifier.size(width = 70.dp, height = 105.dp))
                    }
                }
            }
        } else if (gameState == GameState.PLAYER2_SELECT_CARD && player == Player.PLAYER2 && !isAiControlled) {
            Text("Select a Card:", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                modifier = Modifier.fillMaxWidth().height(130.dp).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f), RoundedCornerShape(8.dp)).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(hand) { index, cardInHand ->
                    Box(modifier = Modifier.clickable { onCardSelectedFromHand(index) }.padding(vertical = 4.dp)) {
                        CardImage(card = cardInHand, modifier = Modifier.size(width = 70.dp, height = 105.dp))
                    }
                }
            }
        } else if (gameState == GameState.PLAYER2_SELECT_CARD && player == Player.PLAYER2 && isAiControlled) {
            Text("AI is choosing...", style = MaterialTheme.typography.bodySmall, modifier = Modifier.height(130.dp).wrapContentHeight())
        }

        if ((gameState == GameState.PLAYER1_SELECT_CARD && player == Player.PLAYER1) ||
            (gameState == GameState.PLAYER2_SELECT_CARD && player == Player.PLAYER2)) {
            Spacer(modifier = Modifier.height(16.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // --- LEFT COLUMN (Player Name & Hand Size) ---
            Column(
                modifier = Modifier.weight(0.25f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp) // Spacing between items in this column
            ) {
                Surface( // Player Name Box
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    tonalElevation = 1.dp,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = if (isAiControlled && player == Player.PLAYER2) {
                            "Player 2 (AI)"
                        } else {
                            val rawName = player.name.toString().lowercase()
                            if (rawName.startsWith("player")) {
                                "Player " + rawName.substring("player".length)
                            } else {
                                rawName.replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.getDefault()) else it.toString() }
                            }
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        textAlign = TextAlign.Center
                    )
                }
                Surface( // Hand Size Box
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    tonalElevation = 1.dp,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "Hand: ${hand.size}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // --- CENTER COLUMN (Card Image, Name, HP) ---
            Column(
                modifier = Modifier.weight(0.45f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedContent(
                    targetState = currentCard,
                    transitionSpec = {                        (slideInVertically { height -> height / 2 } + fadeIn(animationSpec = tween(300)) + scaleIn(initialScale = 0.8f, animationSpec = tween(300)))
                            .togetherWith(slideOutVertically { height -> -height / 2 } + fadeOut(animationSpec = tween(200)) + scaleOut(targetScale = 0.8f, animationSpec = tween(200)))
                            .using(SizeTransform(clip = false)) },
                    label = "CenterCardDisplayAnimation"
                ) { targetCard ->
                    if (targetCard != null) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(contentAlignment = Alignment.TopCenter) { // Card Image and Damage
                                CardImage(card = targetCard, modifier = Modifier.size(100.dp, 150.dp).offset(y = attackAnimationOffsetY.value.dp))
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = showDamageText && isTakingDamage && damageAmount != null,
                                    enter = fadeIn(animationSpec = tween(250)) + scaleIn(animationSpec = tween(250), initialScale = 0.8f),
                                    exit = fadeOut(animationSpec = tween(300))
                                ) { 
                                    Text(
                                        text = "-${damageAmount!!}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.Red,
                                        modifier = Modifier
                                            .offset(y = (-20).dp)
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.75f), CircleShape)
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp)) // Spacing before Card Name Box
                            Surface( // Card Name Box
                                modifier = Modifier.fillMaxWidth(0.85f), // Don't let it be too wide
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f),
                                tonalElevation = 1.5.dp,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = targetCard.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                            // HP Box (already styled)
                            Surface(
                                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp), // Existing HP Box
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                                tonalElevation = 2.dp,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "Remaining HP: ${targetCard.hp}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    } else { 
                        if (!((gameState == GameState.PLAYER1_SELECT_CARD && player == Player.PLAYER1) ||
                              (gameState == GameState.PLAYER2_SELECT_CARD && player == Player.PLAYER2 && !isAiControlled))) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "No active card.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(top = 16.dp)
                            )
                        } else {
                             Spacer(modifier = Modifier.height(150.dp).fillMaxWidth()) 
                        }
                    }
                }
            }

            // --- RIGHT COLUMN (Attacks) ---
            Column(
                modifier = Modifier.weight(0.30f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top
            ) {
                AnimatedContent(
                    targetState = currentCard, 
                    transitionSpec = {                        (slideInHorizontally { width -> if (initialState == null) width else -width } + fadeIn(animationSpec = tween(250, delayMillis = 50)))
                            .togetherWith(slideOutHorizontally { width -> if (targetState == null) -width else width } + fadeOut(animationSpec = tween(200)))
                            .using(SizeTransform(clip = false)) },
                    label = "CardAttacksAnimation"
                ) { targetCardForAttacks ->
                    if (targetCardForAttacks != null) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) { 
                            if (!isAiControlled || player == Player.PLAYER1) {
                                if (((gameState == GameState.PLAYER1_TURN && player == Player.PLAYER1 && isCurrentTurn) ||
                                            (gameState == GameState.PLAYER2_TURN && player == Player.PLAYER2 && isCurrentTurn && !isAiControlled))) {
                                    if (targetCardForAttacks.attacks.isNotEmpty()) {
                                        Text("Attacks:", style = MaterialTheme.typography.labelSmall)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        targetCardForAttacks.attacks.forEach { attack ->
                                            Button(
                                                onClick = {
                                                    val lungeAmount = if (player == Player.PLAYER1) 16f else -16f
                                                    coroutineScope.launch {
                                                        attackAnimationOffsetY.animateTo(lungeAmount, tween(100, easing = LinearEasing))
                                                        attackAnimationOffsetY.animateTo(0f, tween(150, 50, LinearEasing))
                                                    }
                                                    onAttackSelected(attack)
                                                },
                                                modifier = Modifier.padding(top = 4.dp).fillMaxWidth(),
                                                shape = RoundedCornerShape(8.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
                                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp, pressedElevation = 4.dp)
                                            ) {
                                                Text("${attack.name} (${attack.damage})", textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    } else {
                                         Text("No Attacks", style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic)
                                    }
                                } else if (targetCardForAttacks.attacks.isNotEmpty() && gameState != GameState.PLAYER1_SELECT_CARD && gameState != GameState.PLAYER2_SELECT_CARD) {
                                    Text("Attacks:", style = MaterialTheme.typography.labelSmall)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    targetCardForAttacks.attacks.forEach { attack ->
                                        Text("- ${attack.name} (${attack.damage})", style = MaterialTheme.typography.bodySmall)
                                    }
                                }  else if (targetCardForAttacks.attacks.isEmpty() && gameState != GameState.PLAYER1_SELECT_CARD && gameState != GameState.PLAYER2_SELECT_CARD) {
                                    Text("No Attacks", style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic)
                                }
                            } else if (isAiControlled && player == Player.PLAYER2 && targetCardForAttacks.attacks.isNotEmpty() &&
                                gameState != GameState.PLAYER1_SELECT_CARD && gameState != GameState.PLAYER2_SELECT_CARD) {
                                Text("Attacks:", style = MaterialTheme.typography.labelSmall)
                                Spacer(modifier = Modifier.height(4.dp))
                                targetCardForAttacks.attacks.forEach { attack ->
                                    Text("- ${attack.name} (${attack.damage})", style = MaterialTheme.typography.bodySmall)
                                }
                                if (gameState == GameState.PLAYER2_TURN && isCurrentTurn) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("AI is choosing attack...", style = MaterialTheme.typography.bodySmall)
                                }
                            } else if (isAiControlled && player == Player.PLAYER2 && targetCardForAttacks.attacks.isEmpty() &&
                                gameState != GameState.PLAYER1_SELECT_CARD && gameState != GameState.PLAYER2_SELECT_CARD) {
                                Text("No Attacks", style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic)
                                if (gameState == GameState.PLAYER2_TURN && isCurrentTurn) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("AI is choosing...", style = MaterialTheme.typography.bodySmall) 
                                }
                            }
                        }
                    } else { 
                         if (!((gameState == GameState.PLAYER1_SELECT_CARD && player == Player.PLAYER1) ||
                              (gameState == GameState.PLAYER2_SELECT_CARD && player == Player.PLAYER2 && !isAiControlled))) {
                            Spacer(modifier = Modifier.height(100.dp).fillMaxWidth())
                         }
                    }
                }
            }
        }
    }
}

@Composable
fun CardImage(card: Card, modifier: Modifier = Modifier) {
    val resourceName = "card_" + card.name.lowercase().replace(" ", "_")
    val context = androidx.compose.ui.platform.LocalContext.current
    val resourceId = context.resources.getIdentifier(resourceName, "drawable", context.packageName)

    if (resourceId != 0) {
        Image(
            painter = painterResource(id = resourceId),
            contentDescription = "${card.name} (HP: ${card.hp})",
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.card_back),
            contentDescription = "Card Back - Missing Image for ${card.name}",
            modifier = modifier
        )
        Log.e("CardImage", "Missing drawable for: $resourceName. Using card_back.")
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 700)
@Composable
fun CardGamePreview() {
    GreekCardDeckTheme {
        CardGameScreen()
    }
}

