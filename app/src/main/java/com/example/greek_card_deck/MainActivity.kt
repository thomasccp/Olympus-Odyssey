package com.example.greek_card_deck

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.greek_card_deck.ui.theme.GreekCardDeckTheme
import android.util.Log
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.platform.LocalContext


enum class Player { PLAYER1, PLAYER2 }
enum class GameState {
    PRE_GAME,
    DIFFICULTY_SELECTION,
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

enum class AiDifficulty {
    EASY,
    NORMAL,
    HARD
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
    val context = LocalContext.current
    val mainDeck = remember { Deck() }
    var player1Hand by remember { mutableStateOf<MutableList<Card>>(mutableListOf()) }
    var player2Hand by remember { mutableStateOf<MutableList<Card>>(mutableListOf()) }
    var player1CurrentCard by remember { mutableStateOf<Card?>(null) }
    var player2CurrentCard by remember { mutableStateOf<Card?>(null) }

    var currentTurn by remember { mutableStateOf(Player.PLAYER1) }
    var gameState by remember { mutableStateOf(GameState.PRE_GAME) }
    var gameMessage by remember { mutableStateOf("Select Game Mode") }

    var gameMode by remember { mutableStateOf<GameMode?>(null) }
    var aiDifficulty by remember { mutableStateOf(AiDifficulty.NORMAL) }

    var damageDisplayValue by remember { mutableStateOf<Int?>(null) }
    var damageDisplayPlayer by remember { mutableStateOf<Player?>(null) }
    var reflectedDamageValue by remember { mutableStateOf<Int?>(null) }
    var showDamageDisplay by remember { mutableStateOf(false) }

    var showHelpDialog by remember { mutableStateOf(false) }
    var winnerName by remember { mutableStateOf("") }

    LaunchedEffect(showDamageDisplay) {
        if (showDamageDisplay) {
            delay(2000L)
            showDamageDisplay = false
            reflectedDamageValue = null
        }
    }

    fun resetToMainMenu() {
        gameState = GameState.PRE_GAME
        gameMessage = "Select Game Mode"
        gameMode = null
        player1CurrentCard = null
        player2CurrentCard = null
        showDamageDisplay = false
    }

    fun startGameLogic() {
        mainDeck.shuffle()
        val tempP1Hand = mutableListOf<Card>()
        val tempP2Hand = mutableListOf<Card>()
        for (i in 0 until 17) {
            mainDeck.dealCard()?.let { tempP1Hand.add(it.copy()) }
            mainDeck.dealCard()?.let { tempP2Hand.add(it.copy()) }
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
    }

    fun playerSelectsCard(player: Player, cardIndexInHand: Int) {
        val hand = if (player == Player.PLAYER1) player1Hand else player2Hand
        if (cardIndexInHand < 0 || cardIndexInHand >= hand.size) return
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
            }
        } else {
            player2CurrentCard = activeCard
            if (player1CurrentCard != null) {
                gameState = if (currentTurn == Player.PLAYER1) GameState.PLAYER1_TURN else GameState.PLAYER2_TURN
                val attacker = if (currentTurn == Player.PLAYER1) "Player 1" else if (gameMode == GameMode.PLAYER_VS_AI) "Player 2 (AI)" else "Player 2"
                gameMessage = "$attacker's Turn: ${player1CurrentCard?.name} vs ${player2CurrentCard?.name}"
            } else {
                gameState = GameState.PLAYER1_SELECT_CARD
                gameMessage = "Player 1, select your card."
            }
        }
    }

    fun handleAttack(attackerCard: Card, defenderCard: Card, attack: Card.Attack) {
        var actualDamage = attack.damage
        var messagePrefix = ""

        if (attackerCard.name == "Koalemos" && attack.name == "Punch") {
            val numPunches = Random.nextInt(1, 11)
            actualDamage = numPunches * 10
            messagePrefix += "Koalemos unleashes $numPunches random punches! "
        }

        if (defenderCard.name == "Alexiores") {
            actualDamage = (actualDamage - 20).coerceAtLeast(0)
            messagePrefix = "${defenderCard.name} reduces damage by 20! "
        }

        defenderCard.takeDamage(actualDamage)
        damageDisplayValue = actualDamage
        damageDisplayPlayer = if (currentTurn == Player.PLAYER1) Player.PLAYER2 else Player.PLAYER1

        // ANICETUS REFLECT LOGIC
        if (defenderCard.name == "Anicetus") {
            attackerCard.takeDamage(actualDamage)
            reflectedDamageValue = actualDamage // Show damage on attacker too
            messagePrefix += "Anicetus reflects the damage! "
        } else if (attackerCard.name == "Anicetus" && attack.name == "Reflect") {
            messagePrefix = "Anicetus prepares to reflect incoming damage! "
        }

        // FORCE UI UPDATE FOR BOTH CARDS
        player1CurrentCard = player1CurrentCard?.cloneWithCurrentState()
        player2CurrentCard = player2CurrentCard?.cloneWithCurrentState()

        showDamageDisplay = true

        gameMessage = messagePrefix + "${attackerCard.name} used ${attack.name}! ${defenderCard.name} HP: ${defenderCard.hp}"
        if (defenderCard.name == "Anicetus") {
            gameMessage += ", ${attackerCard.name} HP: ${attackerCard.hp}"
        }
        gameState = GameState.ROUND_PROCESSING
    }

    fun processRoundEnd() {
        val p1Card = player1CurrentCard
        val p2Card = player2CurrentCard
        var message = gameMessage
        var nextGameState = gameState

        val attackerWhoseTurnJustEnded = currentTurn
        val defenderPlayer = if (attackerWhoseTurnJustEnded == Player.PLAYER1) Player.PLAYER2 else Player.PLAYER1
        
        val defendingCard = if (defenderPlayer == Player.PLAYER1) p1Card else p2Card
        val defenderHand = if (defenderPlayer == Player.PLAYER1) player1Hand else player2Hand
        val defenderName = if (defenderPlayer == Player.PLAYER1) "Player 1" else "AI"

        val attackingCard = if (attackerWhoseTurnJustEnded == Player.PLAYER1) p1Card else p2Card
        val attackerHand = if (attackerWhoseTurnJustEnded == Player.PLAYER1) player1Hand else player2Hand
        val attackerName = if (attackerWhoseTurnJustEnded == Player.PLAYER1) "Player 1" else "AI"

        var someoneDied = false

        if (defendingCard?.isDefeated() == true) {
            message += "\n${defendingCard.name} is defeated!"
            if (defenderPlayer == Player.PLAYER1) player1CurrentCard = null else player2CurrentCard = null
            someoneDied = true
            
            if (defenderHand.isEmpty()) {
                winnerName = attackerName
                message = "$winnerName Wins the Odyssey!"
                nextGameState = GameState.GAME_OVER
            } else {
                nextGameState = if (defenderPlayer == Player.PLAYER1) GameState.PLAYER1_SELECT_CARD else GameState.PLAYER2_SELECT_CARD
                currentTurn = defenderPlayer
                message += "\n$defenderName, select your next card."
            }
        }

        if (nextGameState != GameState.GAME_OVER && attackingCard?.isDefeated() == true) {
            message += "\n${attackingCard.name} is defeated by reflection!"
            if (attackerWhoseTurnJustEnded == Player.PLAYER1) player1CurrentCard = null else player2CurrentCard = null
            someoneDied = true

            if (attackerHand.isEmpty()) {
                winnerName = defenderName
                message = "$winnerName Wins the Odyssey!"
                nextGameState = GameState.GAME_OVER
            } else {
                // If both died, we prioritize defender replacement first, but attacker must also replace.
                // We'll set the turn to the attacker after defender picks if needed.
                nextGameState = if (attackerWhoseTurnJustEnded == Player.PLAYER1) GameState.PLAYER1_SELECT_CARD else GameState.PLAYER2_SELECT_CARD
                currentTurn = attackerWhoseTurnJustEnded
                message += "\n$attackerName, select your next card."
            }
        }

        if (nextGameState != GameState.GAME_OVER && !someoneDied) {
            currentTurn = if (attackerWhoseTurnJustEnded == Player.PLAYER1) Player.PLAYER2 else Player.PLAYER1
            nextGameState = if (currentTurn == Player.PLAYER1) GameState.PLAYER1_TURN else GameState.PLAYER2_TURN
            val nextAttacker = if (currentTurn == Player.PLAYER1) "Player 1" else "AI"
            message = "$nextAttacker's Turn."
        }

        gameMessage = message.trim()
        gameState = nextGameState
    }

    LaunchedEffect(gameState, gameMode, aiDifficulty) {
        if (gameState == GameState.ROUND_PROCESSING) {
            delay(1500L) // Wait for user to see damage
            processRoundEnd()
        } else if (gameMode == GameMode.PLAYER_VS_AI) {
            when (gameState) {
                GameState.PLAYER2_SELECT_CARD -> {
                    delay(1500L) 
                    if (player2Hand.isNotEmpty()) {
                        val indexToSelect = when (aiDifficulty) {
                            AiDifficulty.EASY, AiDifficulty.NORMAL -> Random.nextInt(player2Hand.size)
                            AiDifficulty.HARD -> {
                                val p1Card = player1CurrentCard
                                if (p1Card != null && p1Card.name == "Anicetus") {
                                    player2Hand.indexOf(player2Hand.minBy { it.hp }) // Sacrifice
                                } else {
                                    player2Hand.indexOf(player2Hand.maxBy { it.hp })
                                }
                            }
                        }
                        playerSelectsCard(Player.PLAYER2, indexToSelect)
                    }
                }
                GameState.PLAYER2_TURN -> {
                    delay(1500L) 
                    val aiCard = player2CurrentCard
                    val playerCard = player1CurrentCard
                    if (aiCard != null && playerCard != null) {
                        val attackToUse = when (aiDifficulty) {
                            AiDifficulty.EASY -> aiCard.attacks.random()
                            AiDifficulty.NORMAL -> aiCard.attacks.maxBy { it.damage }
                            AiDifficulty.HARD -> {
                                if (playerCard.name == "Anicetus") aiCard.attacks.minBy { it.damage }
                                else aiCard.attacks.maxBy { it.damage }
                            }
                        }
                        handleAttack(aiCard, playerCard, attackToUse)
                    }
                }
                else -> {}
            }
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("How to Play Olympus Odyssey") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("1. Select a Card: Each player chooses a mythological figure from their hand.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("2. Battle: Players take turns selecting attacks to reduce the opponent's HP to 0.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("3. Defeat: When a card is defeated, the player must choose a new one.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("4. Win: The last player with cards remaining in their hand wins the odyssey!", style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = { Button(onClick = { showHelpDialog = false }) { Text("Got it!") } }
        )
    }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "Olympus Odyssey", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 8.dp))
            Text(
                text = gameMessage,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(0.9f).padding(vertical = 8.dp).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f), RoundedCornerShape(12.dp)).padding(16.dp)
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (gameState) {
                    GameState.PRE_GAME -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                            Image(painter = painterResource(id = R.drawable.title_image), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 48.dp)) {
                                Button(onClick = { gameMode = GameMode.PLAYER_VS_PLAYER; startGameLogic() }, modifier = Modifier.fillMaxWidth(0.7f)) { Text("Play vs Human") }
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(onClick = { gameState = GameState.DIFFICULTY_SELECTION }, modifier = Modifier.fillMaxWidth(0.7f)) { Text("Play vs AI") }
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = { showHelpDialog = true },
                                    modifier = Modifier.fillMaxWidth(0.7f),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF90EE90), contentColor = Color.Black)
                                ) { Text("How to Play") }
                                Spacer(modifier = Modifier.height(12.dp))
                                TextButton(onClick = {
                                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:olympus.odyssey.dev@gmail.com")
                                        putExtra(Intent.EXTRA_SUBJECT, "Olympus Odyssey Feedback")
                                    }
                                    context.startActivity(intent)
                                }) { Text("Send Feedback", color = Color.White) }
                            }
                        }
                    }
                    GameState.DIFFICULTY_SELECTION -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Image(painter = painterResource(id = R.drawable.title_image), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(16.dp)).padding(24.dp)) {
                                Text("Choose Difficulty", style = MaterialTheme.typography.headlineMedium, color = Color.White, modifier = Modifier.padding(bottom = 16.dp))
                                Button(onClick = { aiDifficulty = AiDifficulty.EASY; gameMode = GameMode.PLAYER_VS_AI; startGameLogic() }, modifier = Modifier.fillMaxWidth(0.7f), colors = ButtonDefaults.buttonColors(containerColor = Color.Green, contentColor = Color.Black)) { Text("Easy") }
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(onClick = { aiDifficulty = AiDifficulty.NORMAL; gameMode = GameMode.PLAYER_VS_AI; startGameLogic() }, modifier = Modifier.fillMaxWidth(0.7f), colors = ButtonDefaults.buttonColors(containerColor = Color.Yellow, contentColor = Color.Black)) { Text("Normal") }
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(onClick = { aiDifficulty = AiDifficulty.HARD; gameMode = GameMode.PLAYER_VS_AI; startGameLogic() }, modifier = Modifier.fillMaxWidth(0.7f), colors = ButtonDefaults.buttonColors(containerColor = Color.Red, contentColor = Color.White)) { Text("Hard") }
                                Spacer(modifier = Modifier.height(24.dp))
                                TextButton(onClick = { gameState = GameState.PRE_GAME }) { Text("Back", color = Color.White) }
                            }
                        }
                    }
                    GameState.GAME_OVER -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Image(painter = painterResource(id = R.drawable.game_background), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("GAME OVER", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                                Text("$winnerName Wins!", style = MaterialTheme.typography.headlineMedium, color = Color.Yellow)
                                Spacer(modifier = Modifier.height(24.dp))
                                Button(onClick = { resetToMainMenu() }) { Text("Play Again") }
                            }
                        }
                    }
                    else -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(painter = painterResource(id = R.drawable.game_background), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceAround) {
                                PlayerArea(
                                    player = Player.PLAYER1,
                                    currentCard = player1CurrentCard,
                                    hand = player1Hand,
                                    isCurrentTurn = currentTurn == Player.PLAYER1,
                                    gameState = gameState,
                                    onCardSelectedFromHand = { playerSelectsCard(Player.PLAYER1, it) },
                                    onAttackSelected = { handleAttack(player1CurrentCard!!, player2CurrentCard!!, it) },
                                    showDamageText = showDamageDisplay,
                                    damageAmount = if (damageDisplayPlayer == Player.PLAYER1) damageDisplayValue else reflectedDamageValue,
                                    isTakingDamage = (damageDisplayPlayer == Player.PLAYER1 && damageDisplayValue != null) || (damageDisplayPlayer == Player.PLAYER2 && reflectedDamageValue != null),
                                    isAiControlled = false,
                                    modifier = Modifier.weight(1f)
                                )
                                PlayerArea(
                                    player = Player.PLAYER2,
                                    currentCard = player2CurrentCard,
                                    hand = player2Hand,
                                    isCurrentTurn = currentTurn == Player.PLAYER2,
                                    gameState = gameState,
                                    onCardSelectedFromHand = { playerSelectsCard(Player.PLAYER2, it) },
                                    onAttackSelected = { handleAttack(player2CurrentCard!!, player1CurrentCard!!, it) },
                                    showDamageText = showDamageDisplay,
                                    damageAmount = if (damageDisplayPlayer == Player.PLAYER2) damageDisplayValue else reflectedDamageValue,
                                    isTakingDamage = (damageDisplayPlayer == Player.PLAYER2 && damageDisplayValue != null) || (damageDisplayPlayer == Player.PLAYER1 && reflectedDamageValue != null),
                                    isAiControlled = gameMode == GameMode.PLAYER_VS_AI,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            if (gameState != GameState.PRE_GAME && gameState != GameState.GAME_OVER && gameState != GameState.DIFFICULTY_SELECTION) {
                Button(
                    onClick = { resetToMainMenu() },
                    modifier = Modifier.padding(bottom = 16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.6f))
                ) {
                    Text("Return to Main Menu", color = Color.White)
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
    showDamageText: Boolean,
    damageAmount: Int?,
    isTakingDamage: Boolean,
    isAiControlled: Boolean,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val attackAnimationOffsetY = remember { Animatable(0f) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(8.dp).fillMaxWidth()
    ) {
        val playerName = if (player == Player.PLAYER1) "Player 1" else if (isAiControlled) "AI" else "Player 2"
        Text("$playerName - Cards Left: ${hand.size}", color = Color.DarkGray, style = MaterialTheme.typography.labelMedium)

        if ((gameState == GameState.PLAYER1_SELECT_CARD && player == Player.PLAYER1) ||
            (gameState == GameState.PLAYER2_SELECT_CARD && player == Player.PLAYER2 && !isAiControlled)) {
            
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth(0.98f)
                    .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(vertical = 12.dp, horizontal = 4.dp)
            ) {
                Text(
                    "Swipe to Browse Hand ◀ ▶",
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth().height(130.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(hand) { index, card ->
                        CardImage(
                            card,
                            Modifier
                                .size(85.dp, 125.dp)
                                .border(2.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                .clickable { onCardSelectedFromHand(index) }
                                .padding(2.dp)
                        )
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (currentCard != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.TopCenter) {
                        CardImage(currentCard, Modifier.size(100.dp, 150.dp).offset(y = attackAnimationOffsetY.value.dp))
                        if (showDamageText && isTakingDamage && damageAmount != null && damageAmount > 0) {
                            Text("-${damageAmount}", style = MaterialTheme.typography.headlineLarge, color = Color.Red, modifier = Modifier.offset(y = (-20).dp))
                        }
                    }
                    Text(currentCard.name, fontWeight = FontWeight.Bold, color = Color.White)
                    
                    val hpProgress = currentCard.hp.toFloat() / currentCard.maxHp.toFloat()
                    LinearProgressIndicator(
                        progress = { hpProgress },
                        modifier = Modifier.width(100.dp).height(12.dp).padding(vertical = 2.dp),
                        color = if (hpProgress > 0.5f) Color.Green else if (hpProgress > 0.2f) Color.Yellow else Color.Red,
                        trackColor = Color.Gray.copy(alpha = 0.3f),
                        strokeCap = StrokeCap.Round
                    )
                    Text("HP: ${currentCard.hp} / ${currentCard.maxHp}", color = Color.DarkGray, style = MaterialTheme.typography.labelSmall)
                }

                if (isCurrentTurn && !isAiControlled && gameState != GameState.PLAYER1_SELECT_CARD && gameState != GameState.PLAYER2_SELECT_CARD) {
                    Column(modifier = Modifier.padding(start = 16.dp)) {
                        currentCard.attacks.forEach { attack ->
                            Button(onClick = {
                                coroutineScope.launch {
                                    attackAnimationOffsetY.animateTo(if (player == Player.PLAYER1) 20f else -20f, tween(100))
                                    attackAnimationOffsetY.animateTo(0f, tween(100))
                                }
                                onAttackSelected(attack)
                            }, modifier = Modifier.padding(bottom = 4.dp)) {
                                Text("${attack.name} (${attack.damage})")
                            }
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
    val context = LocalContext.current
    val resourceId = context.resources.getIdentifier(resourceName, "drawable", context.packageName)

    Image(
        painter = painterResource(id = if (resourceId != 0) resourceId else R.drawable.card_back),
        contentDescription = card.name,
        modifier = modifier.clip(RoundedCornerShape(8.dp)),
        contentScale = ContentScale.FillBounds
    )
}
