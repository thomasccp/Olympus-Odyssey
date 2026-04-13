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
import androidx.compose.ui.unit.sp
import com.example.greek_card_deck.ui.theme.GreekCardDeckTheme
import android.util.Log
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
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
    var player1Hand by remember { mutableStateOf<List<Card>>(listOf()) }
    var player2Hand by remember { mutableStateOf<List<Card>>(listOf()) }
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

    // THEME: Graphite & Glass
    val graphiteColor = Color(0xFF2D2D2D)
    val glassColor = Color.White.copy(alpha = 0.45f) 
    val glassBorder = Color.White.copy(alpha = 0.3f)

    LaunchedEffect(showDamageDisplay) {
        if (showDamageDisplay) {
            delay(1200L) // UI Duration
            showDamageDisplay = false
        }
    }

    fun resetToMainMenu() {
        gameState = GameState.PRE_GAME
        gameMessage = "Select Game Mode"
        gameMode = null
        player1CurrentCard = null
        player2CurrentCard = null
        showDamageDisplay = false
        damageDisplayValue = null
        damageDisplayPlayer = null
        reflectedDamageValue = null
        winnerName = ""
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
        damageDisplayValue = null
        damageDisplayPlayer = null
        reflectedDamageValue = null
        winnerName = ""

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
        showDamageDisplay = false
        damageDisplayValue = null
        damageDisplayPlayer = null
        reflectedDamageValue = null

        if (player == Player.PLAYER1) {
            val hand = player1Hand.toMutableList()
            if (cardIndexInHand < 0 || cardIndexInHand >= hand.size) return
            val selectedCardOriginal = hand.removeAt(cardIndexInHand)
            player1Hand = hand
            player1CurrentCard = selectedCardOriginal.copy()

            if (player2CurrentCard == null && player2Hand.isNotEmpty()) {
                gameState = GameState.PLAYER2_SELECT_CARD
                gameMessage = if (gameMode == GameMode.PLAYER_VS_AI) "Player 2 (AI) is choosing..." else "Player 2, select card."
            } else if (player2CurrentCard != null) {
                gameState = if (currentTurn == Player.PLAYER1) GameState.PLAYER1_TURN else GameState.PLAYER2_TURN
                val attacker = if (currentTurn == Player.PLAYER1) "Player 1" else if (gameMode == GameMode.PLAYER_VS_AI) "AI" else "Player 2"
                gameMessage = "$attacker's Turn: ${player1CurrentCard?.name} vs ${player2CurrentCard?.name}"
            }
        } else {
            val hand = player2Hand.toMutableList()
            if (cardIndexInHand < 0 || cardIndexInHand >= hand.size) return
            val selectedCardOriginal = hand.removeAt(cardIndexInHand)
            player2Hand = hand
            player2CurrentCard = selectedCardOriginal.copy()

            if (player1CurrentCard != null) {
                gameState = if (currentTurn == Player.PLAYER1) GameState.PLAYER1_TURN else GameState.PLAYER2_TURN
                val attacker = if (currentTurn == Player.PLAYER1) "Player 1" else if (gameMode == GameMode.PLAYER_VS_AI) "AI" else "Player 2"
                gameMessage = "$attacker's Turn: ${player1CurrentCard?.name} vs ${player2CurrentCard?.name}"
            } else {
                gameState = GameState.PLAYER1_SELECT_CARD
                gameMessage = "Player 1, select your card."
            }
        }
    }

    fun handleAttack(attackerCard: Card, defenderCard: Card, attack: Card.Attack) {
        if (gameState == GameState.ROUND_PROCESSING) return 
        gameState = GameState.ROUND_PROCESSING 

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

        if (defenderCard.name == "Anicetus") {
            attackerCard.takeDamage(actualDamage)
            reflectedDamageValue = actualDamage 
            messagePrefix += "Anicetus reflects the damage! "
        }

        player1CurrentCard = player1CurrentCard?.cloneWithCurrentState()
        player2CurrentCard = player2CurrentCard?.cloneWithCurrentState()

        showDamageDisplay = true

        gameMessage = messagePrefix + "${attackerCard.name} used ${attack.name}! ${defenderCard.name} HP: ${defenderCard.hp}"
        if (defenderCard.name == "Anicetus") {
            gameMessage += ", ${attackerCard.name} HP: ${attackerCard.hp}"
        }
    }

    fun processRoundEnd() {
        val p1Card = player1CurrentCard
        val p2Card = player2CurrentCard
        val message = gameMessage
        
        showDamageDisplay = false 
        damageDisplayValue = null
        damageDisplayPlayer = null
        reflectedDamageValue = null

        val p1Defeated = p1Card?.isDefeated() == true
        val p2Defeated = p2Card?.isDefeated() == true

        if (p1Defeated && p2Defeated) {
            player1CurrentCard = null
            player2CurrentCard = null
            if (player1Hand.isEmpty() && player2Hand.isEmpty()) {
                winnerName = "No one"
                gameMessage = message + "\nDouble KO! It's a draw."
                gameState = GameState.GAME_OVER
            } else if (player1Hand.isEmpty()) {
                winnerName = if (gameMode == GameMode.PLAYER_VS_AI) "AI" else "Player 2"
                gameMessage = message + "\n$winnerName Wins! Player 1 has no cards left."
                gameState = GameState.GAME_OVER
            } else if (player2Hand.isEmpty()) {
                winnerName = "Player 1"
                gameMessage = message + "\nPlayer 1 Wins! ${if (gameMode == GameMode.PLAYER_VS_AI) "AI" else "Player 2"} has no cards left."
                gameState = GameState.GAME_OVER
            } else {
                currentTurn = Player.PLAYER1
                gameState = GameState.PLAYER1_SELECT_CARD
                gameMessage = message + "\nDouble KO! Player 1, select a new card."
            }
            return
        }

        if (p1Defeated) {
            player1CurrentCard = null
            if (player1Hand.isEmpty()) {
                winnerName = if (gameMode == GameMode.PLAYER_VS_AI) "AI" else "Player 2"
                gameMessage = message + "\n$winnerName Wins! Player 1 is defeated."
                gameState = GameState.GAME_OVER
            } else {
                currentTurn = Player.PLAYER1
                gameState = GameState.PLAYER1_SELECT_CARD
                gameMessage = message + "\nPlayer 1's card defeated! Select a new one."
            }
            return
        }

        if (p2Defeated) {
            player2CurrentCard = null
            val p2Label = if (gameMode == GameMode.PLAYER_VS_AI) "AI" else "Player 2"
            if (player2Hand.isEmpty()) {
                winnerName = "Player 1"
                gameMessage = message + "\nPlayer 1 Wins! $p2Label is defeated."
                gameState = GameState.GAME_OVER
            } else {
                currentTurn = Player.PLAYER2
                gameState = GameState.PLAYER2_SELECT_CARD
                gameMessage = message + "\n$p2Label's card defeated! Choosing next..."
            }
            return
        }

        currentTurn = if (currentTurn == Player.PLAYER1) Player.PLAYER2 else Player.PLAYER1
        gameState = if (currentTurn == Player.PLAYER1) GameState.PLAYER1_TURN else GameState.PLAYER2_TURN
        val attacker = if (currentTurn == Player.PLAYER1) "Player 1" else if (gameMode == GameMode.PLAYER_VS_AI) "AI" else "Player 2"
        gameMessage = "$attacker's Turn."
    }

    LaunchedEffect(gameState, gameMode, aiDifficulty) {
        if (gameState == GameState.ROUND_PROCESSING) {
            delay(1500L) 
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
                                    player2Hand.indexOf(player2Hand.minBy { it.hp }) 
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
            title = { Text("How to Play Olympus Odyssey", color = graphiteColor) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("1. Select a Card: Each player chooses a mythological figure from their hand.", style = MaterialTheme.typography.bodyMedium, color = graphiteColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("2. Battle: Players take turns selecting attacks to reduce the opponent's HP to 0.", style = MaterialTheme.typography.bodyMedium, color = graphiteColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("3. Defeat: When a card is defeated, the player must choose a new one.", style = MaterialTheme.typography.bodyMedium, color = graphiteColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("4. Win: The last player with cards remaining in their hand wins the odyssey!", style = MaterialTheme.typography.bodyMedium, color = graphiteColor)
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
            Text(text = "Olympus Odyssey", style = MaterialTheme.typography.headlineSmall, color = graphiteColor, modifier = Modifier.padding(top = 8.dp), fontWeight = FontWeight.SemiBold)
            Text(
                text = gameMessage,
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
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally, 
                                modifier = Modifier
                                    .background(glassColor, RoundedCornerShape(24.dp))
                                    .border(BorderStroke(1.dp, glassBorder), RoundedCornerShape(24.dp))
                                    .padding(32.dp)
                            ) {
                                Text("Choose Difficulty", style = MaterialTheme.typography.headlineMedium, color = graphiteColor, modifier = Modifier.padding(bottom = 24.dp), fontWeight = FontWeight.SemiBold)
                                
                                Button(
                                    onClick = { aiDifficulty = AiDifficulty.EASY; gameMode = GameMode.PLAYER_VS_AI; startGameLogic() }, 
                                    modifier = Modifier.fillMaxWidth(0.7f), 
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFC8E6C9), 
                                        contentColor = Color(0xFF2E7D32)
                                    )
                                ) { Text("Easy", fontWeight = FontWeight.Medium) }
                                
                                Spacer(modifier = Modifier.height(12.dp))
                                
                                Button(
                                    onClick = { aiDifficulty = AiDifficulty.NORMAL; gameMode = GameMode.PLAYER_VS_AI; startGameLogic() }, 
                                    modifier = Modifier.fillMaxWidth(0.7f), 
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFFF9C4), 
                                        contentColor = Color(0xFFF57F17)
                                    )
                                ) { Text("Normal", fontWeight = FontWeight.Medium) }
                                
                                Spacer(modifier = Modifier.height(12.dp))
                                
                                Button(
                                    onClick = { aiDifficulty = AiDifficulty.HARD; gameMode = GameMode.PLAYER_VS_AI; startGameLogic() }, 
                                    modifier = Modifier.fillMaxWidth(0.7f), 
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFFCDD2), 
                                        contentColor = Color(0xFFC62828)
                                    )
                                ) { Text("Hard", fontWeight = FontWeight.Medium) }
                                
                                Spacer(modifier = Modifier.height(24.dp))
                                
                                TextButton(onClick = { gameState = GameState.PRE_GAME }) { Text("Back", color = graphiteColor.copy(alpha = 0.6f)) }
                            }
                        }
                    }
                    GameState.GAME_OVER -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Image(painter = painterResource(id = R.drawable.game_background), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .padding(16.dp)
                                    .background(glassColor, RoundedCornerShape(24.dp))
                                    .border(BorderStroke(1.dp, glassBorder), RoundedCornerShape(24.dp))
                                    .padding(32.dp)
                            ) {
                                Text("GAME OVER", style = MaterialTheme.typography.headlineLarge, color = graphiteColor, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (winnerName == "AI") "You Lost!" else "$winnerName Wins!",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color(0xFF3E2723), 
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(32.dp))
                                Button(onClick = { resetToMainMenu() }, modifier = Modifier.fillMaxWidth(0.8f)) { Text("Play Again") }
                                
                                if (winnerName == "Player 1" || winnerName == "Player 2") {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(
                                        onClick = {
                                            val sendIntent: Intent = Intent().apply {
                                                action = Intent.ACTION_SEND
                                                putExtra(Intent.EXTRA_TEXT, "I just won Olympus Odyssey as $winnerName! I am the champion of the gods! #OlympusOdyssey")
                                                type = "text/plain"
                                            }
                                            val shareIntent = Intent.createChooser(sendIntent, "Share Your Victory")
                                            context.startActivity(shareIntent)
                                        },
                                        modifier = Modifier.fillMaxWidth(0.8f),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50), contentColor = Color.White)
                                    ) {
                                        Icon(painter = painterResource(id = android.R.drawable.ic_menu_share), contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Share Victory")
                                    }
                                }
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
                                    onAttackSelected = { player1CurrentCard?.let { p1 -> player2CurrentCard?.let { p2 -> handleAttack(p1, p2, it) } } },
                                    showDamageText = showDamageDisplay,
                                    damageAmount = if (damageDisplayPlayer == Player.PLAYER1) damageDisplayValue else reflectedDamageValue,
                                    isTakingDamage = (damageDisplayPlayer == Player.PLAYER1 && damageDisplayValue != null) || (damageDisplayPlayer == Player.PLAYER2 && reflectedDamageValue != null),
                                    isAiControlled = false,
                                    modifier = Modifier.weight(1f),
                                    glassColor = glassColor,
                                    glassBorder = glassBorder,
                                    graphiteColor = graphiteColor
                                )
                                PlayerArea(
                                    player = Player.PLAYER2,
                                    currentCard = player2CurrentCard,
                                    hand = player2Hand,
                                    isCurrentTurn = currentTurn == Player.PLAYER2,
                                    gameState = gameState,
                                    onCardSelectedFromHand = { playerSelectsCard(Player.PLAYER2, it) },
                                    onAttackSelected = { player2CurrentCard?.let { p2 -> player1CurrentCard?.let { p1 -> handleAttack(p2, p1, it) } } },
                                    showDamageText = showDamageDisplay,
                                    damageAmount = if (damageDisplayPlayer == Player.PLAYER2) damageDisplayValue else reflectedDamageValue,
                                    isTakingDamage = (damageDisplayPlayer == Player.PLAYER2 && damageDisplayValue != null) || (damageDisplayPlayer == Player.PLAYER1 && reflectedDamageValue != null),
                                    isAiControlled = gameMode == GameMode.PLAYER_VS_AI,
                                    modifier = Modifier.weight(1f),
                                    glassColor = glassColor,
                                    glassBorder = glassBorder,
                                    graphiteColor = graphiteColor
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
fun DamageBurst(
    visible: Boolean,
    stableDamageAmount: Int,
    modifier: Modifier = Modifier
) {
    // Calling AnimatedVisibility at top-level resolves ColumnScope receiver ambiguity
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

    var stableDamageAmount by remember { mutableStateOf(0) }
    LaunchedEffect(damageAmount) {
        if (damageAmount != null && damageAmount > 0) {
            stableDamageAmount = damageAmount
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(8.dp).fillMaxWidth()
    ) {
        val playerName = if (player == Player.PLAYER1) "Player 1" else if (isAiControlled) "AI" else "Player 2"
        val totalCardsLeft = hand.size + (if (currentCard != null) 1 else 0)
        
        Box(
            modifier = Modifier
                .padding(bottom = 6.dp)
                .background(glassColor, RoundedCornerShape(12.dp))
                .border(BorderStroke(1.dp, glassBorder), RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                "$playerName - Cards Left: $totalCardsLeft", 
                color = graphiteColor, 
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium
            )
        }

        if ((gameState == GameState.PLAYER1_SELECT_CARD && player == Player.PLAYER1) ||
            (gameState == GameState.PLAYER2_SELECT_CARD && player == Player.PLAYER2 && !isAiControlled)) {
            
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth(0.98f)
                    .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    .padding(vertical = 12.dp, horizontal = 4.dp)
            ) {
                Text(
                    "Swipe to Browse Hand ◀ ▶",
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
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
                                .border(BorderStroke(1.dp, glassBorder), RoundedCornerShape(8.dp))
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
                        CardImage(
                            currentCard, 
                            Modifier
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
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Text(currentCard.name, fontWeight = FontWeight.SemiBold, color = graphiteColor, fontSize = 16.sp)
                        
                        val hpProgress = (currentCard.hp.toFloat() / currentCard.maxHp.toFloat()).coerceIn(0f, 1f)
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        val barColor = if (hpProgress > 0.5f) Color(0xFF43A047) else if (hpProgress > 0.2f) Color(0xFFFFB300) else Color(0xFFE53935)
                        Box(
                            modifier = Modifier
                                .width(120.dp)
                                .height(10.dp)
                                .background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(5.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(hpProgress)
                                    .background(barColor, RoundedCornerShape(5.dp))
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("HP: ${currentCard.hp} / ${currentCard.maxHp}", color = graphiteColor.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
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
                                        attackAnimationOffsetY.animateTo(if (player == Player.PLAYER1) 25f else -25f, tween(100))
                                        attackAnimationOffsetY.animateTo(0f, tween(100))
                                    }
                                    onAttackSelected(attack)
                                }, 
                                modifier = Modifier.padding(bottom = 6.dp),
                                shape = RoundedCornerShape(12.dp),
                                elevation = ButtonDefaults.elevatedButtonElevation(defaultElevation = 2.dp)
                            ) {
                                Text("${attack.name} (${attack.damage})", fontWeight = FontWeight.Medium)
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

    Box(modifier = modifier.clip(RoundedCornerShape(8.dp))) {
        Image(
            painter = painterResource(id = if (resourceId != 0) resourceId else R.drawable.card_back),
            contentDescription = card.name,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )
    }
}
