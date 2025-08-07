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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.delay
import kotlin.random.Random // For AI logic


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
        mainDeck.shuffle()
        val tempP1Hand = mutableListOf<Card>()
        val tempP2Hand = mutableListOf<Card>()
        for (i in 0 until 17) {
            mainDeck.dealCard()?.let { tempP1Hand.add(it) }
            mainDeck.dealCard()?.let { tempP2Hand.add(it) }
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

        currentTurn = Player.PLAYER1
        gameState = GameState.PLAYER1_SELECT_CARD
        gameMessage = "Player 1, select your card."
        Log.d("GameSetup", "P1 Hand: ${player1Hand.size}, P2 Hand: ${player2Hand.size}. Mode: $gameMode")
    }

// Inside CardGameScreen composable

    fun playerSelectsCard(player: Player, cardIndexInHand: Int) {
        val hand = if (player == Player.PLAYER1) player1Hand else player2Hand
        if (cardIndexInHand < 0 || cardIndexInHand >= hand.size) {
            Log.e("GameLogic", "Invalid card index: $cardIndexInHand for hand size: ${hand.size}")
            return
        }
        val selectedCardOriginal = hand.removeAt(cardIndexInHand)
        val activeCard = selectedCardOriginal.copy() // Ensure .copy() is working

        if (player == Player.PLAYER1) {
            player1CurrentCard = activeCard
            if (player2CurrentCard == null && player2Hand.isNotEmpty()) {
                // P1 selected. P2 has not selected yet (initial setup OR P2 also needs to replace after P1 just replaced).
                // Next state is for P2 to select.
                gameState = GameState.PLAYER2_SELECT_CARD
                // currentTurn remains as it was (e.g., P1 if initial setup, meaning P1 will attack first once P2 selects.
                // Or if P1 was replacing, processRoundEnd would have set currentTurn to P1).
                gameMessage = if (gameMode == GameMode.PLAYER_VS_AI) "Player 2 (AI) is choosing..." else "Player 2, select card."
            } else if (player2CurrentCard != null) {
                // P1 selected, and P2 already has a card. Both players now have active cards.
                // It's P1's turn to attack.
                currentTurn = Player.PLAYER1 // Explicitly P1's turn to attack
                gameState = GameState.PLAYER1_TURN
                gameMessage = "P1 Turn: ${player1CurrentCard?.name} vs ${player2CurrentCard?.name}"
            } else { // P2 has no current card and no hand (e.g. P1 selected, P2 ran out). P1 might win.
                gameMessage = "Player 1 wins! Player 2 has no cards left."
                gameState = GameState.GAME_OVER
            }
        } else { // Player.PLAYER2 (or AI)
            player2CurrentCard = activeCard
            if (player1CurrentCard != null) {
                // P2 selected, and P1 already has a card. Both players now have active cards.
                // 'currentTurn' at this point was set by:
                // 1. P1 selecting first in initial setup (currentTurn would be P1, as P1 initiated and is due to attack).
                // 2. processRoundEnd after P2's card was defeated (currentTurn would be P2, as P2 selected replacement and is due to attack).
                // This 'currentTurn' correctly dictates whose turn it is to attack.
                if (currentTurn == Player.PLAYER1) {
                    gameState = GameState.PLAYER1_TURN
                    gameMessage = "P1 Turn: ${player1CurrentCard?.name} vs ${player2CurrentCard?.name}"
                } else { // currentTurn == Player.PLAYER2
                    gameState = GameState.PLAYER2_TURN
                    gameMessage = "P2 Turn: ${player1CurrentCard?.name} vs ${player2CurrentCard?.name}"
                }
            } else if (player1Hand.isEmpty()) { // P1 has no card and no hand left. P2 might win.
                gameMessage = "${if(gameMode == GameMode.PLAYER_VS_AI) "AI" else "Player 2"} wins! Player 1 has no cards to select."
                gameState = GameState.GAME_OVER
            } else {
                // P2 selected. P1 has no current card but has cards in hand.
                // This means P1 needs to select. (e.g. P2 selected first in initial setup, or P1's card was defeated).
                gameState = GameState.PLAYER1_SELECT_CARD
                currentTurn = Player.PLAYER1 // P1's responsibility to select
                gameMessage = "Player 1, select your card."
            }
        }
    }



    fun handleAttack(attackerCard: Card, defenderCard: Card, attack: Card.Attack) {
        val attackerPlayer = currentTurn // Assuming currentTurn is correctly set to the attacker

        if (!((gameState == GameState.PLAYER1_TURN && attackerPlayer == Player.PLAYER1) ||
                    (gameState == GameState.PLAYER2_TURN && attackerPlayer == Player.PLAYER2))) {
            Log.w("GameLogic", "Attack attempt outside of turn or wrong state. Attacker: $attackerPlayer, GameState: $gameState")
            return
        }

        var actualDamage = attack.damage
        var messagePrefix = "" // To prepend ability messages

        // --- Koalemos Special Ability (Attacker) ---
        if (attackerCard.name == "Koalemos" && attack.name == "Punch") {
            val numPunches = Random.nextInt(1, 11) // Generates a number from 1 to 10
            actualDamage = numPunches * 10
            messagePrefix += "${attackerCard.name} (Koalemos) unleashes $numPunches random punches! "
            Log.d("SpecialAbility", "Koalemos attacked with $numPunches punches, total damage: $actualDamage")
        }
        // --- End Koalemos Special Ability ---

        // --- Alexiores Special Ability ---
        if (defenderCard.name == "Alexiores") {
            val reduction = 20
            actualDamage = (actualDamage - reduction).coerceAtLeast(0)
            messagePrefix = "${defenderCard.name} (Alexiores) reduces damage by $reduction! "
            Log.d("SpecialAbility", "Alexiores defended. Original damage: ${attack.damage}, Reduced to: $actualDamage")
        }
        // --- End Alexiores Special Ability ---

        Log.d("GameLogic", "${attackerCard.name} (Player ${attackerPlayer}) attacks ${defenderCard.name} with ${attack.name} for $actualDamage damage (original: ${attack.damage}).")
        defenderCard.takeDamage(actualDamage)

        damageDisplayValue = actualDamage
        damageDisplayPlayer = if (attackerPlayer == Player.PLAYER1) Player.PLAYER2 else Player.PLAYER1
        showDamageDisplay = true

        Log.d("GameLogic", "${defenderCard.name} HP after attack: ${defenderCard.hp}")
        // Update game message to include the prefix if any ability was triggered
        gameMessage = messagePrefix + "${attackerCard.name} used ${attack.name} on ${defenderCard.name}, dealing $actualDamage damage! ${defenderCard.name} HP: ${defenderCard.hp}"
        gameState = GameState.ROUND_PROCESSING
    }

    // --- AI Logic Functions ---
    fun performAiCardSelection() {
        if (gameMode == GameMode.PLAYER_VS_AI && currentTurn == Player.PLAYER2 && gameState == GameState.PLAYER2_SELECT_CARD) {
            if (player2Hand.isNotEmpty()) {
                val randomIndex = Random.nextInt(player2Hand.size)
                Log.d("AI_Logic", "AI selected card at index $randomIndex: ${player2Hand[randomIndex].name}")
                playerSelectsCard(Player.PLAYER2, randomIndex)
            } else {
                Log.e("AI_Logic", "AI has no cards to select from hand.")
                // This would lead to game over logic in playerSelectsCard or processRoundEnd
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
                // If AI has no attacks or no card, it effectively "passes" or waits.
                // Consider switching turn or ending round if AI cannot act.
                // For now, if AI can't attack, it might get stuck. processRoundEnd will eventually handle it.
            }
        }
    }
    // --- End AI Logic Functions ---

    fun processRoundEnd() {
        val p1Card = player1CurrentCard
        val p2Card = player2CurrentCard
        var message = gameMessage
        var nextGameState = gameState
        var roundOverForDefender = false

        // currentTurn here is the player WHOSE ATTACK JUST FINISHED
        val defenderPlayer = if (currentTurn == Player.PLAYER1) Player.PLAYER2 else Player.PLAYER1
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
                currentTurn = defenderPlayer // Defeated player selects next card
            } else {
                message += "\n$defenderName has no more cards!"
                val winner = if (defenderPlayer == Player.PLAYER1) Player.PLAYER2 else Player.PLAYER1
                val winnerName = if (winner == Player.PLAYER1) "Player 1" else if (gameMode == GameMode.PLAYER_VS_AI) "Player 2 (AI)" else "Player 2"
                message += "\n${winnerName} wins!"
                nextGameState = GameState.GAME_OVER
            }
        }

        if (nextGameState != GameState.GAME_OVER && !roundOverForDefender) {
            // Switch turns for the next attack if no one was defeated
            currentTurn = if (currentTurn == Player.PLAYER1) Player.PLAYER2 else Player.PLAYER1
            nextGameState = if (currentTurn == Player.PLAYER1) GameState.PLAYER1_TURN else GameState.PLAYER2_TURN
            val nextAttackerName = if (currentTurn == Player.PLAYER1) "Player 1" else if (gameMode == GameMode.PLAYER_VS_AI) "Player 2 (AI)" else "Player 2"
            message = "$nextAttackerName's Turn."
            if (player1CurrentCard != null && player2CurrentCard != null) {
                message += " ${player1CurrentCard?.name} vs ${player2CurrentCard?.name}"
            } else if (player1CurrentCard == null && player1Hand.isNotEmpty()){
                nextGameState = GameState.PLAYER1_SELECT_CARD // P1 needs to select a card
                message = "Player 1, select your card."
            } else if (player2CurrentCard == null && player2Hand.isNotEmpty()){
                nextGameState = GameState.PLAYER2_SELECT_CARD // P2 needs to select a card
                message = if (gameMode == GameMode.PLAYER_VS_AI) "Player 2 (AI) is choosing a card..." else "Player 2, select your card."
            }
        }
        gameMessage = message.trim()
        gameState = nextGameState
    }

    // LaunchedEffect for AI Card Selection
    LaunchedEffect(gameState, currentTurn, gameMode) {
        if (gameState == GameState.PLAYER2_SELECT_CARD && currentTurn == Player.PLAYER2 && gameMode == GameMode.PLAYER_VS_AI) {
            if (player2Hand.isNotEmpty()){ // Ensure AI has cards
                gameMessage = "Player 2 (AI) is choosing a card..."
                delay(1500L) // AI "thinking" time
                performAiCardSelection()
            } else {
                // This state should ideally be caught by game over logic earlier
                Log.w("AI_Trigger", "AI's turn to select card, but hand is empty.")
            }
        }
    }

    // LaunchedEffect for AI Attack
    LaunchedEffect(gameState, currentTurn, gameMode, player1CurrentCard, player2CurrentCard) { // Key on cards to re-evaluate
        if (gameState == GameState.PLAYER2_TURN && currentTurn == Player.PLAYER2 && gameMode == GameMode.PLAYER_VS_AI) {
            if (player1CurrentCard != null && player2CurrentCard != null && player2CurrentCard!!.attacks.isNotEmpty()) {
                gameMessage = "Player 2 (AI) is choosing an attack..."
                delay(1500L) // AI "thinking" time for attack
                performAiAttack()
            } else {
                Log.w("AI_Trigger", "AI's turn to attack, but conditions not met. P1Card: ${player1CurrentCard?.name}, P2Card: ${player2CurrentCard?.name}, P2Attacks: ${player2CurrentCard?.attacks?.size}")
                // If AI can't attack (e.g., opponent's card just got defeated and P1 needs to select)
                // The processRoundEnd should handle advancing state. This effect just checks if AI *should* attack.
            }
        }
    }


    LaunchedEffect(gameState) {
        if (gameState == GameState.ROUND_PROCESSING) {
            // Small delay to allow damage text to be seen before state potentially changes message
            delay(if (showDamageDisplay) 500L else 100L)
            processRoundEnd()
        }
    }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceAround
        ) {
            Text(text = "Greek Mythology Card Battle", style = MaterialTheme.typography.headlineSmall)
            Text(text = gameMessage, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 16.dp))

            if (gameState != GameState.PRE_GAME && gameMode != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.Top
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
                        modifier = Modifier.weight(1f),
                        showDamageText = showDamageDisplay,
                        damageAmount = damageDisplayValue,
                        isTakingDamage = damageDisplayPlayer == Player.PLAYER1,
                        isAiControlled = false // Player 1 is never AI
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
                        modifier = Modifier.weight(1f),
                        showDamageText = showDamageDisplay,
                        damageAmount = damageDisplayValue,
                        isTakingDamage = damageDisplayPlayer == Player.PLAYER2,
                        isAiControlled = gameMode == GameMode.PLAYER_VS_AI // Player 2 is AI controlled in this mode
                    )
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            if (gameState == GameState.PRE_GAME || gameState == GameState.GAME_OVER) {
                if (gameState == GameState.GAME_OVER) {
                    Button(onClick = {
                        gameMode = null
                        gameState = GameState.PRE_GAME
                        gameMessage = "Select Game Mode"
                    }, modifier = Modifier.padding(16.dp)) {
                        Text("Play Again? (Select Mode)")
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(), // Box will take the entire screen area
                        contentAlignment = Alignment.BottomCenter // Center the content (Column with buttons)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.title_image), // Make sure R.drawable.title_image is your actual image
                            contentDescription = "App Title Background", // Changed description for a background image
                            modifier = Modifier.fillMaxSize(), // Image fills the entire Box
                            contentScale = ContentScale.Crop // Crop to fill bounds, maintaining aspect ratio
                        )
                        Column( // This Column will be overlaid on top of the image
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 48.dp) // Padding for the buttons area
                        ) {
                            Button(onClick = {
                                gameMode = GameMode.PLAYER_VS_PLAYER
                                startGameLogic()
                            }) {
                                Text("Play vs Human")
                            }
                            Spacer(modifier = Modifier.height(16.dp)) // A bit more space
                            Button(onClick = {
                                gameMode = GameMode.PLAYER_VS_AI
                                startGameLogic()
                            }) {
                                Text("Play vs AI")
                            }
                        }
                    }
                }
            }

            // Button to return to Main Menu (visible during active game)
            if (gameState != GameState.PRE_GAME && gameState != GameState.GAME_OVER && gameMode != null) {
                Button(
                    onClick = {
                        // Reset game state to go back to main menu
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
                        // currentTurn will be reset by startGameLogic or implicitly by game flow
                    },
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text("Return to Main Menu")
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
    isCurrentTurn: Boolean,
    gameState: GameState,
    onCardSelectedFromHand: (Int) -> Unit,
    onAttackSelected: (Card.Attack) -> Unit,
    modifier: Modifier = Modifier,
    showDamageText: Boolean,
    damageAmount: Int?,
    isTakingDamage: Boolean,
    isAiControlled: Boolean // New parameter
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
        modifier = modifier
            .padding(8.dp)
            .fillMaxHeight()
    ) {
        Text(text = if (isAiControlled && player == Player.PLAYER2) "Player 2 (AI)" else player.name.toString(), style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = "Hand: ${hand.size}", style = MaterialTheme.typography.bodySmall)
        Spacer(modifier = Modifier.height(8.dp))

        // --- Card Selection UI ---
        // Player 1's turn to select a card
        if (gameState == GameState.PLAYER1_SELECT_CARD && player == Player.PLAYER1) {
            Text("Select a Card:", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(hand) { index, cardInHand ->
                    Box(
                        modifier = Modifier
                            .clickable { onCardSelectedFromHand(index) }
                            .padding(vertical = 4.dp)
                    ) {
                        CardImage(
                            card = cardInHand,
                            modifier = Modifier.size(width = 70.dp, height = 105.dp)
                        )
                    }
                }
            }
        }
        // Player 2's (human) turn to select a card
        else if (gameState == GameState.PLAYER2_SELECT_CARD && player == Player.PLAYER2 && !isAiControlled) {
            Text("Select a Card:", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(hand) { index, cardInHand ->
                    Box(
                        modifier = Modifier
                            .clickable { onCardSelectedFromHand(index) }
                            .padding(vertical = 4.dp)
                    ) {
                        CardImage(
                            card = cardInHand,
                            modifier = Modifier.size(width = 70.dp, height = 105.dp)
                        )
                    }
                }
            }
        }
        // AI's turn to select a card (just a message, actual selection by LaunchedEffect)
        else if (gameState == GameState.PLAYER2_SELECT_CARD && player == Player.PLAYER2 && isAiControlled) {
            Text("AI is choosing...", style = MaterialTheme.typography.bodySmall, modifier = Modifier
                .height(130.dp)
                .wrapContentHeight())
        }



        currentCard?.let { card ->
            Spacer(modifier = Modifier.height(16.dp))
            Box(contentAlignment = Alignment.TopCenter) {
                CardImage(
                    card = card,
                    modifier = Modifier.size(100.dp, 150.dp)
                )
                if (showDamageText && isTakingDamage && damageAmount != null) {
                    Text(
                        text = "-${damageAmount}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.Red,
                        modifier = Modifier
                            .offset(y = (-20).dp)
                            .background(
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                                CircleShape
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = card.name, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
            Text(text = "HP: ${card.hp}", style = MaterialTheme.typography.labelMedium)

            // Attack buttons only if not AI controlled or it's Player 1
            if (!isAiControlled || player == Player.PLAYER1) {
                if (((gameState == GameState.PLAYER1_TURN && player == Player.PLAYER1 && isCurrentTurn) ||
                            (gameState == GameState.PLAYER2_TURN && player == Player.PLAYER2 && isCurrentTurn))) { // Human P2 attack
                    if (card.attacks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Attacks:", style = MaterialTheme.typography.labelSmall)
                        Column {
                            card.attacks.forEach { attack ->
                                Button(
                                    onClick = { onAttackSelected(attack) },
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .fillMaxWidth()
                                ) {
                                    Text("${attack.name} (${attack.damage})")
                                }
                            }
                        }
                    }
                } else if (card.attacks.isNotEmpty() && gameState != GameState.PLAYER1_SELECT_CARD && gameState != GameState.PLAYER2_SELECT_CARD) {
                    // Show attacks as text if not current turn for human player
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Attacks:", style = MaterialTheme.typography.labelSmall)
                    Column {
                        card.attacks.forEach { attack ->
                            Text("- ${attack.name} (${attack.damage})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            } else if (isAiControlled && player == Player.PLAYER2 && card.attacks.isNotEmpty() &&
                gameState != GameState.PLAYER1_SELECT_CARD && gameState != GameState.PLAYER2_SELECT_CARD) {
                // AI's attacks (show as text)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Attacks:", style = MaterialTheme.typography.labelSmall)
                Column {
                    card.attacks.forEach { attack ->
                        Text("- ${attack.name} (${attack.damage})", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (gameState == GameState.PLAYER2_TURN && isCurrentTurn) {
                    Text("AI is choosing attack...", style = MaterialTheme.typography.bodySmall)
                }
            }


        } ?: run {
            if (!isAiControlled || player == Player.PLAYER1) { // Only show "No active card" for human or if P1
                if (!((gameState == GameState.PLAYER1_SELECT_CARD && player == Player.PLAYER1) ||
                            (gameState == GameState.PLAYER2_SELECT_CARD && player == Player.PLAYER2 && !isAiControlled ))) {
                    Text("No active card.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 16.dp))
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

