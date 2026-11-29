package com.example.greek_card_deck.model

import com.example.greek_card_deck.R
import kotlin.random.Random

class Deck(private val random: Random = Random.Default) {
    private val cards = mutableListOf<Card>()
    private var currentCardIndex = 0

    init {
        resetAndShuffle()
    }

    fun resetAndShuffle() {
        cards.clear()
        var nextId = 1
        repeat(2) {
            for (template in UNIQUE_CARD_TEMPLATES) {
                cards.add(template.copy(instanceId = nextId++, hp = template.maxHp))
            }
        }
        cards.shuffle(random)
        currentCardIndex = 0
    }

    fun dealCard(): Card? =
        if (currentCardIndex < cards.size) cards[currentCardIndex++] else null

    fun dealCards(count: Int): List<Card> = buildList {
        repeat(count) {
            val card = dealCard() ?: return@buildList
            add(card)
        }
    }

    val remainingCount: Int
        get() = cards.size - currentCardIndex

    companion object {
        const val HAND_SIZE = 17

        val UNIQUE_CARD_TEMPLATES: List<Card> = listOf(
            Card(
                name = "Alexiores",
                maxHp = 100,
                drawableResId = R.drawable.card_alexiores,
                passiveAbility = PassiveAbility.DamageReduction(20),
                attacks = listOf(
                    Card.Attack("Punch", 70),
                    Card.Attack("Kick", 80)
                )
            ),
            Card(
                name = "Anicetus",
                maxHp = 10,
                drawableResId = R.drawable.card_anicetus,
                passiveAbility = PassiveAbility.ReflectDamage,
                attacks = listOf(
                    Card.Attack("Punch", 5)
                )
            ),
            Card(
                name = "Aphrodite",
                maxHp = 80,
                drawableResId = R.drawable.card_aphrodite,
                attacks = listOf(
                    Card.Attack("Love Distract", 50),
                    Card.Attack("Attack", 30)
                )
            ),
            Card(
                name = "Apollo",
                maxHp = 80,
                drawableResId = R.drawable.card_apollo,
                attacks = listOf(
                    Card.Attack("Charm", 50),
                    Card.Attack("Bow", 40)
                )
            ),
            Card(
                name = "Ares",
                maxHp = 80,
                drawableResId = R.drawable.card_ares,
                attacks = listOf(
                    Card.Attack("Punch", 50),
                    Card.Attack("Full Out Attack", 60)
                )
            ),
            Card(
                name = "Artemis",
                maxHp = 80,
                drawableResId = R.drawable.card_artemis,
                attacks = listOf(
                    Card.Attack("Sword", 60),
                    Card.Attack("Bow", 50)
                )
            ),
            Card(
                name = "Athena",
                maxHp = 90,
                drawableResId = R.drawable.card_athena,
                attacks = listOf(
                    Card.Attack("Wise Attack", 60),
                    Card.Attack("Distracting Faint", 40)
                )
            ),
            Card(
                name = "Brontomelos",
                maxHp = 400,
                drawableResId = R.drawable.card_brontomelos,
                attacks = listOf(
                    Card.Attack("Thunder Stomp", 60),
                    Card.Attack("Rumble", 40)
                )
            ),
            Card(
                name = "Eros",
                maxHp = 70,
                drawableResId = R.drawable.card_eros,
                attacks = listOf(
                    Card.Attack("Love Bind", 60),
                    Card.Attack("Punch", 40)
                )
            ),
            Card(
                name = "Hades",
                maxHp = 90,
                drawableResId = R.drawable.card_hades,
                specialPower = SpecialPower.ReviveDefeatedCard,
                attacks = listOf(
                    Card.Attack("Dead Army", 20),
                    Card.Attack("Curse", 10)
                )
            ),
            Card(
                name = "Hephaestus",
                maxHp = 75,
                drawableResId = R.drawable.card_hephaestus,
                specialPower = SpecialPower.FreezeOpponent,
                attacks = listOf(
                    Card.Attack("Trap", 60),
                    Card.Attack("Flamethrower", 40)
                )
            ),
            Card(
                name = "Hercules",
                maxHp = 200,
                drawableResId = R.drawable.card_hercules,
                attacks = listOf(
                    Card.Attack("Punch", 100),
                    Card.Attack("Kick", 160),
                    Card.Attack("Rock", 190),
                    Card.Attack("Headbutt", 180)
                )
            ),
            Card(
                name = "Hermes",
                maxHp = 90,
                drawableResId = R.drawable.card_hermes,
                attacks = listOf(
                    Card.Attack("Dizzying Speed", 50),
                    Card.Attack("Punch", 40)
                )
            ),
            Card(
                name = "Koalemos",
                maxHp = 150,
                drawableResId = R.drawable.card_koalemos,
                attacks = listOf(
                    Card.Attack(
                        name = "Punch",
                        damage = 10,
                        effect = AttackEffect.RandomMultiHit(minHits = 1, maxHits = 10)
                    )
                )
            ),
            Card(
                name = "Poseidon",
                maxHp = 95,
                drawableResId = R.drawable.card_poseidon,
                attacks = listOf(
                    Card.Attack("Flood", 50),
                    Card.Attack("Trident", 60),
                    Card.Attack("Waterball", 10)
                )
            ),
            Card(
                name = "Python",
                maxHp = 180,
                drawableResId = R.drawable.card_python,
                attacks = listOf(
                    Card.Attack("Bite", 150),
                    Card.Attack("Whack", 100)
                )
            ),
            Card(
                name = "Zeus",
                maxHp = 100,
                drawableResId = R.drawable.card_zeus,
                attacks = listOf(
                    Card.Attack("Big Bolt", 70),
                    Card.Attack("Thunderbolt", 50)
                )
            )
        )
    }
}
