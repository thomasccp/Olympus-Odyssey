package com.example.greek_card_deck;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Deck.java
public class Deck {

    private List<Card> cards;

    public Deck() {
        cards = new ArrayList<>();
        // Populate the deck with 52 standard playing cards
        for (Card.Suit suit : Card.Suit.values()) {
            for (Card.Rank rank : Card.Rank.values()) {
                cards.add(new Card(suit, rank));
            }
        }
    }

    public List<Card> getCards() {
        return cards;
    }

    public int getSize() {
        return cards.size();
    }

    // You might want to add a method to check if the deck is empty
    public boolean isEmpty() {
        return cards.isEmpty();
    }

    public void shuffle() {
        Collections.shuffle(cards);
    }

    public Card dealCard() {
        if (isEmpty()) {
            return null; // Or throw an exception, depending on your game's needs
        }
        return cards.remove(0); // Removes the top card
    }

    // You might also want a method to deal multiple cards
    public List<Card> dealCards(int numberOfCards) {
        List<Card> dealtCards = new ArrayList<>();
        for (int i = 0; i < numberOfCards; i++) {
            Card card = dealCard();
            if (card != null) {
                dealtCards.add(card);
            } else {
                // Deck is empty, stop dealing
                break;
            }
        }
        return dealtCards;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("Deck contains:\n");
        for (Card card : cards) {
            sb.append(card.toString()).append("\n");
        }
        return sb.toString();
    }
}