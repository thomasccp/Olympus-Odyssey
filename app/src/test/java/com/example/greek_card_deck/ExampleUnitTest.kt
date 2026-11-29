package com.example.greek_card_deck

import com.example.greek_card_deck.model.AiDifficulty
import com.example.greek_card_deck.model.Deck
import com.example.greek_card_deck.model.PassiveAbility
import com.example.greek_card_deck.ui.CombatEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ExampleUnitTest {

    private fun findTemplate(name: String) =
        Deck.UNIQUE_CARD_TEMPLATES.first { it.name == name }

    @Test
    fun deck_deals34UniqueInstanceIdsAcrossTwoFullHands() {
        val deck = Deck(Random(42))
        assertEquals(34, deck.remainingCount)

        val dealt = deck.dealCards(34)
        assertEquals(34, dealt.size)
        assertEquals(0, deck.remainingCount)
        assertNull(deck.dealCard())

        // Every dealt card must have a unique instanceId for LazyRow keys
        assertEquals(34, dealt.map { it.instanceId }.toSet().size)
    }

    @Test
    fun combatEngine_alexioresReducesIncomingDamageBy20() {
        val zeus = findTemplate("Zeus") // Big Bolt: 70
        val alexiores = findTemplate("Alexiores") // 100 HP, -20 DMG passive

        val outcome = CombatEngine.resolveAttack(
            attackerCard = zeus,
            defenderCard = alexiores,
            attack = zeus.attacks.first { it.name == "Big Bolt" }
        )

        assertEquals(50, outcome.actualDamage)
        assertEquals(50, outcome.updatedDefender.hp)
        assertNull(outcome.reflectedDamage)
        assertTrue(outcome.combatMessage.contains("reduces damage by 20"))
    }

    @Test
    fun combatEngine_anicetusReflectsDamageToAttacker() {
        val ares = findTemplate("Ares") // 80 HP, Punch: 50
        val anicetus = findTemplate("Anicetus") // 10 HP, ReflectDamage

        val outcome = CombatEngine.resolveAttack(
            attackerCard = ares,
            defenderCard = anicetus,
            attack = ares.attacks.first { it.name == "Punch" }
        )

        assertEquals(50, outcome.actualDamage)
        assertEquals(50, outcome.reflectedDamage)
        assertTrue(outcome.updatedDefender.isDefeated)
        assertEquals(30, outcome.updatedAttacker.hp)
        assertFalse(outcome.updatedAttacker.isDefeated)
    }

    @Test
    fun combatEngine_koalemosMultiHitAgainstAlexioresPreservesBothAbilityMessages() {
        val koalemos = findTemplate("Koalemos")
        val alexiores = findTemplate("Alexiores")

        val outcome = CombatEngine.resolveAttack(
            attackerCard = koalemos,
            defenderCard = alexiores,
            attack = koalemos.attacks.single(),
            random = Random(7)
        )

        assertTrue(outcome.combatMessage.contains("Koalemos unleashes"))
        assertTrue(outcome.combatMessage.contains("Alexiores reduces damage by 20"))
    }

    @Test
    fun hardAi_minimizesSelfReflectedDamageAgainstAnicetus() {
        val poseidon = findTemplate("Poseidon") // Flood(50), Trident(60), Waterball(10)
        val anicetus = findTemplate("Anicetus") // 10 HP, ReflectDamage

        val chosenAttack = CombatEngine.selectAiAttack(
            aiCard = poseidon,
            playerCard = anicetus,
            difficulty = AiDifficulty.HARD
        )

        // Waterball deals 10 damage (lethal to 10-HP Anicetus) while reflecting only 10 damage!
        assertEquals("Waterball", chosenAttack.name)

        // Hard AI card selection should avoid throwing its own 10-HP Anicetus into Anicetus
        val hand = listOf(anicetus, poseidon, findTemplate("Hercules"))
        val chosenIndex = CombatEngine.selectAiCardIndex(
            hand = hand,
            opponentCard = anicetus,
            difficulty = AiDifficulty.HARD
        )
        val chosenCard = hand[chosenIndex]
        assertNotNull(chosenCard)
        assertFalse(chosenCard.passiveAbility == PassiveAbility.ReflectDamage)
        assertEquals("Poseidon", chosenCard.name)
    }

    @Test
    fun koalemos_attackLabelAndPreRolledMultiHitDamageMatchRoll() {
        val koalemos = findTemplate("Koalemos")
        val brontomelos = findTemplate("Brontomelos") // 400 HP
        val punch = koalemos.attacks.single()

        assertEquals("Punch (10–100)", punch.buttonLabel)
        assertEquals("Punch (70)", punch.buttonLabel(rolledHits = 7))

        val outcome = CombatEngine.resolveAttack(
            attackerCard = koalemos,
            defenderCard = brontomelos,
            attack = punch,
            preRolledHits = 7
        )

        assertEquals(70, outcome.actualDamage)
        assertEquals(330, outcome.updatedDefender.hp)
        assertTrue(outcome.combatMessage.contains("Koalemos unleashes 7 random punches!"))
    }
}
