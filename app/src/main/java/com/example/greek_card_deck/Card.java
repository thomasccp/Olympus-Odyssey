package com.example.greek_card_deck;

import java.util.ArrayList; // Import ArrayList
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

        // It's good practice for data classes to have a copy method too, though not strictly necessary here if attacks are immutable
        public Attack copy() {
            return new Attack(this.name, this.damage);
        }
    }

    private final String name;
    private final int maxHp; // Added: Store the original maximum HP
    private int hp;         // Current HP, mutable
    private final List<Attack> attacks;

    public Card(String name, int hp, List<Attack> attacks) {
        if (attacks == null || attacks.isEmpty() || attacks.size() > 4) { // Allows 1 to 4 attacks
            throw new IllegalArgumentException("A card must have between 1 and 4 attacks.");
        }
        this.name = name;
        this.maxHp = hp; // Initialize maxHp with the starting HP
        this.hp = hp;    // Current HP also starts at max
        // Make a defensive copy of the attacks list to prevent external modification
        this.attacks = new ArrayList<>();
        for (Attack attack : attacks) {
            this.attacks.add(attack.copy()); // Assuming Attack has a copy() method or is immutable
        }
    }

    public String getName() {
        return name;
    }

    public int getHp() {
        return hp;
    }

    public int getMaxHp() { // Added getter for maxHp, might be useful
        return maxHp;
    }

    public List<Attack> getAttacks() {
        // Return a new copy of the list to prevent external modification of the internal list.
        // This is good practice if the Card's internal list of attacks should not be modifiable from outside.
        // If Attack objects themselves were mutable, you'd need to copy them too.
        // For your current Attack class (which is immutable), copying the list is sufficient for safety.
        return new ArrayList<>(attacks);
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

    /**
     * Creates a new Card instance that is a copy of this card,
     * with its HP reset to its maximum value.
     * @return A new Card instance with full HP.
     */
    public Card copy() {
        // Create a new list of copied attacks for the new card instance
        List<Attack> copiedAttacks = new ArrayList<>();
        for (Attack attack : this.attacks) {
            copiedAttacks.add(attack.copy()); // Use Attack's copy method
        }
        // Create the new card using maxHp for its initial and current HP
        return new Card(this.name, this.maxHp, copiedAttacks);
    }

    @Override
    public String toString() {
        String attacksString = attacks.stream()
                .map(Attack::toString) // Can be simplified to Attack::toString
                .collect(Collectors.joining(", "));
        return name + " (HP: " + hp + "/" + maxHp + ", Attacks: [" + attacksString + "])"; // Updated toString
    }
}
