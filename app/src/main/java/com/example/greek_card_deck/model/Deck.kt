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
                title = "Immortal Warden of Citadels",
                lore = "Known in Greek myth as Alexiares ('He Who Wards Off War'), Alexiores is the immortal son of Hercules and Hebe, goddess of youth. Born atop Mount Olympus after his father's apotheosis, he stands guard beside his twin brother Anicetus at the gates of Olympus, absorbing fierce blows behind unyielding divine armor.",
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
                title = "The Unconquerable Sentinel",
                lore = "Twin brother of Alexiores and divine son of Hercules and Hebe, Anicetus ('The Unconquered') helps defend the celestial bastions of Olympus. Though fragile in appearance, his sacred ward turns an enemy's own destructive force directly back upon the attacker.",
                maxHp = 10,
                drawableResId = R.drawable.card_anicetus,
                passiveAbility = PassiveAbility.ReflectDamage,
                attacks = listOf(
                    Card.Attack("Punch", 5)
                )
            ),
            Card(
                name = "Aphrodite",
                title = "Olympian Goddess of Love & Beauty",
                lore = "Born from the sunlit sea foam off the shores of Cyprus, Aphrodite commands an enchanting grace that sways mortals and Olympians alike. On the battlefield, her dazzling presence disorients even the most hardened warriors before they can raise their shields.",
                maxHp = 80,
                drawableResId = R.drawable.card_aphrodite,
                attacks = listOf(
                    Card.Attack("Love Distract", 50),
                    Card.Attack("Attack", 30)
                )
            ),
            Card(
                name = "Apollo",
                title = "God of Light, Music & Prophecy",
                lore = "Son of Zeus and Leto and twin brother of Artemis, Apollo speaks truth through the Oracle of Delphi and fills Olympus with the music of his golden lyre. When angered, the radiant archer strikes swiftly from afar with unerring silver arrows.",
                maxHp = 80,
                drawableResId = R.drawable.card_apollo,
                attacks = listOf(
                    Card.Attack("Charm", 50),
                    Card.Attack("Bow", 40)
                )
            ),
            Card(
                name = "Ares",
                title = "Olympian God of War & Battle Fury",
                lore = "Son of Zeus and Hera, Ares embodies the roaring chaos, bronze spears, and untamed fury of frontline combat. Charging into battle alongside Phobos and Deimos, he overwhelms rivals through sheer relentless aggression.",
                maxHp = 80,
                drawableResId = R.drawable.card_ares,
                attacks = listOf(
                    Card.Attack("Punch", 50),
                    Card.Attack("Full Out Attack", 60)
                )
            ),
            Card(
                name = "Artemis",
                title = "Goddess of the Hunt & Wilderness",
                lore = "Fiercely independent twin sister of Apollo, Artemis rules the moonlit forests, untamed mountains, and wild beasts of Greece. Armed with her hunting bow and keen blade, she tracks and strikes down any quarry that crosses her sacred groves.",
                maxHp = 80,
                drawableResId = R.drawable.card_artemis,
                attacks = listOf(
                    Card.Attack("Sword", 60),
                    Card.Attack("Bow", 50)
                )
            ),
            Card(
                name = "Athena",
                title = "Goddess of Wisdom & Strategic Warfare",
                lore = "Sprung fully armed in gleaming bronze from the forehead of Zeus, Athena is the patron protector of Athens and mentor to heroes such as Odysseus and Perseus. Where Ares relies on rage, Athena triumphs through keen foresight, clever feints, and disciplined mastery.",
                maxHp = 90,
                drawableResId = R.drawable.card_athena,
                attacks = listOf(
                    Card.Attack("Wise Attack", 60),
                    Card.Attack("Distracting Faint", 40)
                )
            ),
            Card(
                name = "Brontomelos",
                title = "Colossus of Rolling Thunder",
                lore = "Forged from storm-shattered mountain stone and ancient sky-fire, Brontomelos ('Thunder-Limb') towers over the arena with unmatched endurance. Every earth-shaking stomp sends shockwaves rolling across the foothills of Mount Olympus.",
                maxHp = 400,
                drawableResId = R.drawable.card_brontomelos,
                attacks = listOf(
                    Card.Attack("Thunder Stomp", 60),
                    Card.Attack("Rumble", 40)
                )
            ),
            Card(
                name = "Eros",
                title = "Winged God of Desire",
                lore = "Bearing golden arrows that ignite sudden devotion, winged Eros spares neither mortal monarchs nor mighty Olympians. A single shot from his bow can bind the fiercest adversary in helpless enchantment.",
                maxHp = 70,
                drawableResId = R.drawable.card_eros,
                attacks = listOf(
                    Card.Attack("Love Bind", 60),
                    Card.Attack("Punch", 40)
                )
            ),
            Card(
                name = "Hades",
                title = "Sovereign of the Underworld",
                lore = "Eldest brother of Zeus and Poseidon, Hades drew lots for dominion over the subterranean realm of the dead. Seated upon an ebony throne beside Persephone, he commands legions of shades and holds the power to summon a fallen champion back from the Underworld.",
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
                title = "God of Fire & Master Smith of Olympus",
                lore = "Deep within volcanic forges, Hephaestus crafts Zeus's thunderbolts, divine armor, and intricate golden automatons. His legendary mechanical snares can lock even an Olympian god in place, freezing an opponent's card for an entire round.",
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
                title = "Champion of the Twelve Labors",
                lore = "Born of Zeus and the mortal queen Alcmena, Hercules conquered the Nemean Lion, the nine-headed Hydra, and three-headed Cerberus through peerless strength. Elevated to godhood on Olympus, he unleashes some of the heaviest blows in the pantheon.",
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
                title = "Winged Messenger of the Gods",
                lore = "Swift-footed son of Zeus and Maia, Hermes streaks between Olympus, the mortal world, and the Underworld on his winged sandals, Talaria. Clever and elusive, he circles foes at dizzying speed before landing rapid strikes.",
                maxHp = 90,
                drawableResId = R.drawable.card_hermes,
                attacks = listOf(
                    Card.Attack("Dizzying Speed", 50),
                    Card.Attack("Punch", 40)
                )
            ),
            Card(
                name = "Koalemos",
                title = "Spirit of Folly & Reckless Fortune",
                lore = "Named by the ancient Greek playwright Aristophanes and biographer Plutarch as the daimon of foolishness and wild impulse, Koalemos scorns careful strategy. Spinning the Wheel of Fate, he gambles everything on a chaotic flurry of one to ten punches!",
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
                title = "Earth-Shaker & Lord of the Seas",
                lore = "Brother of Zeus and Hades, Poseidon rules the wine-dark seas from his gleaming palace beneath the waves. Raising his three-pronged bronze trident, he unleashes crashing floods, tempests, and earthquakes upon all who defy him.",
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
                title = "Primeval Dragon of Delphi",
                lore = "Born from the primordial earth of Gaia, the giant serpent Python guarded the sacred oracle chasm on the slopes of Mount Parnassus. Coiled in cavern shadows, its crushing tail and lethal fangs terrified mortals and nymphs until its legendary duel with Apollo.",
                maxHp = 180,
                drawableResId = R.drawable.card_python,
                attacks = listOf(
                    Card.Attack("Bite", 150),
                    Card.Attack("Whack", 100)
                )
            ),
            Card(
                name = "Zeus",
                title = "King of Mount Olympus & God of Thunder",
                lore = "Youngest son of Cronus and Rhea, Zeus overthrew the Titans in the great Titanomachy to claim rulership of the heavens. Enthroned high above the clouds with his royal eagle, he upholds cosmic law and hurls blinding thunderbolts across the sky.",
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
