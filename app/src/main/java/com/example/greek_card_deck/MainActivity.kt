package com.example.greek_card_deck

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.greek_card_deck.ui.theme.GreekCardDeckTheme
import android.util.Log // For logging errors if image not found

// Import your Java classes
import com.example.greek_card_deck.Card
import com.example.greek_card_deck.Deck

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GreekCardDeckTheme {
                // The main content of your app.
                // We'll replace Greeting with our card game UI.
                CardGameScreen()
            }
        }
    }
}

@Composable
fun CardGameScreen(modifier: Modifier = Modifier) {
    // 1. Create and manage your Deck state
    // `remember` keeps the Deck instance across recompositions.
    // `mutableStateOf` allows us to observe changes to the deck/cards and trigger UI updates.
    val deck = remember { Deck() }
    var dealtCard by remember { mutableStateOf<Card?>(null) } // To hold the currently dealt card
    var cardsInHand by remember { mutableStateOf(listOf<Card>()) } // To hold multiple cards in a hand

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = "Greek Card Deck Game", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(32.dp))

            // 2. Display the dealt card (if any)
            if (dealtCard != null) {
                // Display a single dealt card
                CardImage(card = dealtCard!!)
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = "Dealt: ${dealtCard!!.rank} of ${dealtCard!!.suit}")
            } else {
                Text(text = "Press 'Deal Card' to start!")
            }

            Spacer(modifier = Modifier.height(32.dp))

            // 3. Action Buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(onClick = {
                    deck.shuffle()
                    dealtCard = null // Reset displayed card on shuffle
                    cardsInHand = emptyList() // Clear hand on shuffle
                    Log.d("CardGame", "Deck Shuffled!")
                }) {
                    Text("Shuffle Deck")
                }

                Button(onClick = {
                    val card = deck.dealCard()
                    if (card != null) {
                        dealtCard = card
                        Log.d("CardGame", "Dealt card: $card")
                    } else {
                        Log.w("CardGame", "Deck is empty, cannot deal more cards.")
                    }
                }) {
                    Text("Deal Single Card")
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Example: Displaying a "hand" of cards
            Text(text = "Your Hand (${cardsInHand.size} cards):")
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                cardsInHand.forEach { card ->
                    CardImage(card = card, modifier = Modifier.size(70.dp, 100.dp)) // Smaller cards for hand
                }
            }

            Button(onClick = {
                val newCards = deck.dealCards(3) // Deal 3 cards
                if (newCards.isNotEmpty()) {
                    cardsInHand = cardsInHand + newCards // Add to existing hand
                    dealtCard = null // Clear single dealt card if dealing hand
                    Log.d("CardGame", "Dealt hand: ${newCards.joinToString()}")
                } else {
                    Log.w("CardGame", "Deck is empty or not enough cards for hand.")
                }
            }) {
                Text("Deal 3 Cards to Hand")
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "Cards left in deck: ${deck.getSize()}")
        }
    }
}

@Composable
fun CardImage(card: Card, modifier: Modifier = Modifier) {
    // This is the crucial part: mapping your Card object to an image resource.
    // Your card image assets must be named consistently in res/drawable.
    // e.g., "card_clubs_ace.png", "card_hearts_king.png"
    // Use lowercase for suit and rank names for consistency with resource naming.
    val resourceName = "card_" +
            card.getSuit().name.toLowerCase() + "_" +
            card.getRank().name.toLowerCase()

    // Get the resource ID dynamically
    val context = androidx.compose.ui.platform.LocalContext.current
    val resourceId = context.resources.getIdentifier(resourceName, "drawable", context.packageName)

    if (resourceId != 0) {
        Image(
            painter = painterResource(id = resourceId),
            contentDescription = "${card.getRank()} of ${card.getSuit()}",
            modifier = modifier.size(100.dp, 150.dp) // Adjust size as needed
        )
    } else {
        // Fallback for missing images (important during development!)
        Image(
            painter = painterResource(id = R.drawable.card_back), // Assuming you have a default card_back.png
            contentDescription = "Card Back - Missing Image for ${card.getRank()} of ${card.getSuit()}",
            modifier = modifier.size(100.dp, 150.dp)
        )
        Log.e("CardGame", "Missing drawable for: $resourceName")
        Text("Image missing for: ${card.getRank()} of ${card.getSuit()}")
    }
}


@Preview(showBackground = true, widthDp = 320, heightDp = 600)
@Composable
fun CardGamePreview() {
    GreekCardDeckTheme {
        CardGameScreen()
    }
}