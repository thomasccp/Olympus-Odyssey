package com.example.greek_card_deck

import com.example.greek_card_deck.audio.SfxType
import com.example.greek_card_deck.model.AiDifficulty
import com.example.greek_card_deck.model.Deck
import com.example.greek_card_deck.model.GameState
import com.example.greek_card_deck.model.PassiveAbility
import com.example.greek_card_deck.model.Player
import com.example.greek_card_deck.model.SpecialPower
import com.example.greek_card_deck.ui.CombatEngine
import com.example.greek_card_deck.ui.GameViewModel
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

    @Test
    fun hadesAndHephaestus_haveConfiguredSpecialPowersAndSmartAiHelpers() {
        val hades = findTemplate("Hades")
        val hephaestus = findTemplate("Hephaestus")
        val hercules = findTemplate("Hercules")
        val anicetus = findTemplate("Anicetus")

        assertEquals(SpecialPower.ReviveDefeatedCard, hades.specialPower)
        assertEquals(SpecialPower.FreezeOpponent, hephaestus.specialPower)

        // Hard AI revives the strongest fallen card (Hercules over Anicetus)
        val graveyard = listOf(anicetus, hercules)
        val reviveIdx = CombatEngine.selectAiReviveIndex(graveyard, AiDifficulty.HARD)
        assertEquals(1, reviveIdx)
        assertEquals("Hercules", graveyard[reviveIdx].name)

        // Hard AI activates freeze against tanky Hercules (200 HP > 60 Trap DMG),
        // but saves freeze when Trap (60 DMG) already one-shots 10-HP Anicetus
        val trap = hephaestus.attacks.first { it.name == "Trap" }
        assertTrue(
            CombatEngine.shouldAiActivateFreeze(
                aiCard = hephaestus,
                playerCard = hercules,
                chosenAttack = trap,
                difficulty = AiDifficulty.HARD
            )
        )
        assertFalse(
            CombatEngine.shouldAiActivateFreeze(
                aiCard = hephaestus,
                playerCard = anicetus,
                chosenAttack = trap,
                difficulty = AiDifficulty.HARD
            )
        )
    }

    @Test
    fun museumMode_all17CardsHaveMythologyTitlesAndLoreAndViewModelNavigates() {
        assertEquals(17, Deck.UNIQUE_CARD_TEMPLATES.size)
        Deck.UNIQUE_CARD_TEMPLATES.forEach { card ->
            assertTrue("${card.name} should have a title", card.title.isNotBlank())
            assertTrue("${card.name} should have mythology lore", card.lore.length >= 80)
        }

        val vm = GameViewModel()
        assertTrue(vm.uiState.value.isMusicEnabled)
        assertTrue(vm.uiState.value.isSoundEnabled)
        assertTrue(vm.uiState.value.isVibrationEnabled)

        vm.openMuseum()
        assertEquals(GameState.MUSEUM, vm.uiState.value.gameState)
        assertFalse(vm.uiState.value.isMatchInProgress)
        assertNull(vm.uiState.value.museumCardIndex)

        vm.selectMuseumCard(16) // Zeus
        assertEquals(16, vm.uiState.value.museumCardIndex)
        assertTrue(vm.uiState.value.gameMessage.contains("Zeus"))

        vm.selectMuseumCard(null)
        assertNull(vm.uiState.value.museumCardIndex)
    }

    @Test
    fun handSelection_previewAllowsBackOrConfirmDeploymentWithAudioEvent() {
        val vm = GameViewModel()
        vm.startPvpGame()

        val initialHandSize = vm.uiState.value.player1Hand.size
        val targetCard = vm.uiState.value.player1Hand[2]
        assertNull(vm.uiState.value.pendingSelectionCard)
        assertNull(vm.uiState.value.player1CurrentCard)

        // Tap card -> opens enlarged preview without deploying yet
        vm.previewCardFromHand(Player.PLAYER1, 2)
        assertEquals(targetCard.instanceId, vm.uiState.value.pendingSelectionCard?.instanceId)
        assertNull(vm.uiState.value.player1CurrentCard)
        assertEquals(initialHandSize, vm.uiState.value.player1Hand.size)

        // Back -> cancels preview and keeps card in hand
        vm.cancelPendingCardSelection()
        assertNull(vm.uiState.value.pendingSelectionCard)
        assertNull(vm.uiState.value.player1CurrentCard)
        assertEquals(initialHandSize, vm.uiState.value.player1Hand.size)

        // Tap again & Confirm -> deploys card to arena and emits CARD_DEPLOY SFX
        vm.previewCardFromHand(Player.PLAYER1, 2)
        vm.confirmPendingCardSelection()
        assertNull(vm.uiState.value.pendingSelectionCard)
        assertEquals(targetCard.instanceId, vm.uiState.value.player1CurrentCard?.instanceId)
        assertEquals(initialHandSize - 1, vm.uiState.value.player1Hand.size)
        assertEquals(GameState.PLAYER2_SELECT_CARD, vm.uiState.value.gameState)
        assertEquals(SfxType.CARD_DEPLOY, vm.uiState.value.lastAudioEvent)
    }

    @Test
    fun koalemosWheel_spinsContinuouslyUntilPlayerStopsAndCoastsWithinRange() {
        val koalemos = findTemplate("Koalemos")
        val punch = koalemos.attacks.single()
        val effect = punch.effect as com.example.greek_card_deck.model.AttackEffect.RandomMultiHit

        // Player-timed stop coasts 2..3 slices forward along the wheel (wrapping 1..10)
        repeat(20) { seed ->
            val landed = CombatEngine.resolveStoppedWheelHits(
                effect = effect,
                currentSliceHits = 2, // 2 slices backward on 1..10 wraps to 10 or 9!
                random = Random(seed)
            )
            assertTrue("Expected 9 or 10 from slice 2 coast, got $landed", landed == 9 || landed == 10)
        }

        // Verify GameViewModel keeps wheel spinning until player stops it
        val vm = GameViewModel()
        var p1Index = -1
        repeat(20) {
            if (p1Index < 0) {
                vm.startPvpGame()
                p1Index = vm.uiState.value.player1Hand.indexOfFirst { it.name == "Koalemos" }
            }
        }
        assertTrue("Expected Koalemos in Player 1 hand", p1Index >= 0)

        vm.selectCardFromHand(Player.PLAYER1, p1Index)
        vm.selectCardFromHand(Player.PLAYER2, 0)
        assertEquals(GameState.PLAYER1_TURN, vm.uiState.value.gameState)

        vm.rollMultiHit(punch)
        assertTrue(vm.uiState.value.isRollingMultiHit)
        assertFalse(vm.uiState.value.isBrakingMultiHit)
        assertNull(vm.uiState.value.spinTargetHits)
        assertNull(vm.uiState.value.rolledMultiHitCount)
    }
}
