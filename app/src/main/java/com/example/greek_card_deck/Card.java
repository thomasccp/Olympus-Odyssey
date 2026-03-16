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

        public Attack copy() {
            return new Attack(this.name, this.damage);
        }
    }

    private final String name;
    private final int maxHp; 
    private int hp;         
    private final List<Attack> attacks;

    public Card(String name, int hp, List<Attack> attacks) {
        if (attacks == null || attacks.isEmpty() || attacks.size() > 4) {
            throw new IllegalArgumentException("A card must have between 1 and 4 attacks.");
        }
        this.name = name;
        this.maxHp = hp; 
        this.hp = hp;    
        this.attacks = new ArrayList<>();
        for (Attack attack : attacks) {
            this.attacks.add(attack.copy());
        }
    }

    // New constructor to support cloning with current state
    private Card(String name, int maxHp, int currentHp, List<Attack> attacks) {
        this.name = name;
        this.maxHp = maxHp;
        this.hp = currentHp;
        this.attacks = attacks;
    }

    public String getName() {
        return name;
    }

    public int getHp() {
        return hp;
    }

    public int getMaxHp() { 
        return maxHp;
    }

    public List<Attack> getAttacks() {
        return new ArrayList<>(attacks);
    }

    public void takeDamage(int damageAmount) {
        this.hp -= damageAmount;
        if (this.hp < 0) {
            this.hp = 0;
        }
    }

    public boolean isDefeated() {
        return this.hp <= 0;
    }

    /**
     * Creates a new Card instance with HP reset to max.
     */
    public Card copy() {
        List<Attack> copiedAttacks = new ArrayList<>();
        for (Attack attack : this.attacks) {
            copiedAttacks.add(attack.copy());
        }
        return new Card(this.name, this.maxHp, copiedAttacks);
    }

    /**
     * Creates a clone of the card preserving its current HP.
     * Useful for triggering UI updates in Compose.
     */
    public Card cloneWithCurrentState() {
        List<Attack> copiedAttacks = new ArrayList<>();
        for (Attack attack : this.attacks) {
            copiedAttacks.add(attack.copy());
        }
        return new Card(this.name, this.maxHp, this.hp, copiedAttacks);
    }

    @Override
    public String toString() {
        String attacksString = attacks.stream()
                .map(Attack::toString)
                .collect(Collectors.joining(", "));
        return name + " (HP: " + hp + "/" + maxHp + ", Attacks: [" + attacksString + "])";
    }
}
