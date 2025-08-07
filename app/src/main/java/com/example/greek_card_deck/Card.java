package com.example.greek_card_deck;

import java.util.List;
import java.util.stream.Collectors;

public class Card {

    public static class Attack {
        private final String name;
        private final int damage;

        public Attack(String name, int damage) {
            this.name = name;
            this.damage = damage;
        }

        public String getName() {
            return name;
        }

        public int getDamage() {
            return damage;
        }

        @Override
        public String toString() {
            return name + " (" + damage + " damage)";
        }
    }

    private final String name;
    private int hp; // Made hp mutable
    private final List<Attack> attacks;

    public Card(String name, int hp, List<Attack> attacks) {
        if (attacks == null || attacks.isEmpty() || attacks.size() > 4) { // Allows 1 to 4 attacks
            throw new IllegalArgumentException("A card must have between 1 and 4 attacks.");
        }
        this.name = name;
        this.hp = hp;
        this.attacks = attacks; // Assumes a defensive copy is made by the caller if necessary
    }

    public String getName() {
        return name;
    }

    public int getHp() {
        return hp;
    }

    public List<Attack> getAttacks() {
        // Return a copy to prevent external modification of the internal list if it's mutable
        // However, if attacks list is final and populated at construction, this might not be needed
        // For simplicity now, returning direct reference. Consider defensive copies if issues arise.
        return attacks;
    }

    public void takeDamage(int damageAmount) {
        this.hp -= damageAmount;
        if (this.hp < 0) {
            this.hp = 0; // HP cannot be negative
        }
    }

    public boolean isDefeated() {
        return this.hp <= 0;
    }

    @Override
    public String toString() {
        String attacksString = attacks.stream()
                                      .map(Attack::toString)
                                      .collect(Collectors.joining(", "));
        return name + " (HP: " + hp + ", Attacks: [" + attacksString + "])";
    }
}
