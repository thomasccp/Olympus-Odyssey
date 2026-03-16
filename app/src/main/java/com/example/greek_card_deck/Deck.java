package com.example.greek_card_deck;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class Deck {
    private List<Card> cards;
    private int currentCardIndex;

    public Deck() {
        cards = new ArrayList<>();
        currentCardIndex = 0;

        // Define 17 unique cards
        List<Card> uniqueCards = Arrays.asList(
            new Card("Alexiores", 100, Arrays.asList(
                new Card.Attack("Punch", 70),
                new Card.Attack("Kick", 80)
            )),
            new Card("Anicetus", 10, Arrays.asList(
                new Card.Attack("Punch", 5)
            )),
            new Card("Aphrodite", 80, Arrays.asList(
                new Card.Attack("Love Distract", 50),
                new Card.Attack("Attack", 30)
            )),
            new Card("Apollo", 80, Arrays.asList(
                new Card.Attack("Charm", 50),
                new Card.Attack("Bow", 40)
            )),
            new Card("Ares", 80, Arrays.asList(
                new Card.Attack("Punch", 50),
                new Card.Attack("Full Out Attack", 60)
            )),
            new Card("Artemis", 80, Arrays.asList(
                new Card.Attack("Sword", 60),
                new Card.Attack("Bow", 50)
            )),
            new Card("Athena", 90, Arrays.asList(
                new Card.Attack("Wise Attack", 60),
                new Card.Attack("Distracting Faint", 40)
            )),
            new Card("Brontomelos", 400, Arrays.asList(
                new Card.Attack("Thunder Stomp", 60),
                new Card.Attack("Rumble", 40)
            )),
            new Card("Eros", 70, Arrays.asList(
                new Card.Attack("Love Bind", 60),
                new Card.Attack("Punch", 40)
            )),
            new Card("Hades", 90, Arrays.asList(
                new Card.Attack("Dead Army", 20),
                new Card.Attack("Curse", 10)
            )),
            new Card("Hephaestus", 75, Arrays.asList(
                new Card.Attack("Trap", 60),
                new Card.Attack("Flamethrower", 40)
            )),
            new Card("Hercules", 200, Arrays.asList(
                new Card.Attack("Punch", 100),
                new Card.Attack("Kick", 160),
                new Card.Attack("Rock", 190),
                new Card.Attack("Headbutt", 180)
            )),
            new Card("Hermes", 90, Arrays.asList(
                new Card.Attack("Dizzying Speed", 50),
                new Card.Attack("Punch", 40)
            )),
            new Card("Koalemos", 150, Arrays.asList(
                new Card.Attack("Punch", 10)
            )),
            new Card("Poseidon", 95, Arrays.asList(
                new Card.Attack("Flood", 50),
                new Card.Attack("Trident", 60),
                new Card.Attack("Waterball", 10)
            )),
            new Card("Python", 180, Arrays.asList(
                new Card.Attack("Bite", 150),
                new Card.Attack("Whack", 100)
            )),
            new Card("Zeus", 100, Arrays.asList(
                new Card.Attack("Big Bolt", 70),
                new Card.Attack("Thunderbolt", 50)
            ))
        );

        // Add two of each unique card to the main deck
        cards.addAll(uniqueCards);
        cards.addAll(uniqueCards);

        shuffle(); // Shuffle upon creation
    }

    public void shuffle() {
        Collections.shuffle(cards);
        currentCardIndex = 0; // Reset index after shuffle
    }

    public Card dealCard() {
        if (currentCardIndex < cards.size()) {
            return cards.get(currentCardIndex++);
        }
        return null; // No more cards to deal
    }

    // Not strictly needed for the 2-player split but can be useful
    public List<Card> dealCards(int numberOfCards) {
        List<Card> dealt = new ArrayList<>();
        for (int i = 0; i < numberOfCards; i++) {
            Card card = dealCard();
            if (card != null) {
                dealt.add(card);
            } else {
                break; // Stop if no more cards
            }
        }
        return dealt;
    }

    public int getSize() {
        return cards.size() - currentCardIndex;
    }
}
