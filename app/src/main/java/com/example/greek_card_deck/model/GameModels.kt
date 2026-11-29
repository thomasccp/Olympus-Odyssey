package com.example.greek_card_deck.model

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable

enum class Player { PLAYER1, PLAYER2 }

enum class GameState {
    PRE_GAME,
    DIFFICULTY_SELECTION,
    MUSEUM,
    PLAYER1_SELECT_CARD,
    PLAYER2_SELECT_CARD,
    PLAYER1_TURN,
    PLAYER2_TURN,
    ROUND_PROCESSING,
    GAME_OVER
}

enum class GameMode {
    PLAYER_VS_PLAYER,
    PLAYER_VS_AI
}

enum class AiDifficulty {
    EASY,
    NORMAL,
    HARD
}

@Immutable
sealed interface PassiveAbility {
    val badgeText: String

    data class DamageReduction(val amount: Int) : PassiveAbility {
        override val badgeText: String = "Armor: -$amount DMG"
    }

    data object ReflectDamage : PassiveAbility {
        override val badgeText: String = "Reflects DMG"
    }
}

@Immutable
sealed interface SpecialPower {
    val badgeText: String
    val usedBadgeText: String

    data object ReviveDefeatedCard : SpecialPower {
        override val badgeText: String = "Power: Revive 1 Card"
        override val usedBadgeText: String = "Power: Revive (Used)"
    }

    data object FreezeOpponent : SpecialPower {
        override val badgeText: String = "Power: Freeze 1 Round"
        override val usedBadgeText: String = "Power: Freeze (Used)"
    }
}

@Immutable
sealed interface AttackEffect {
    data object Normal : AttackEffect
    data class RandomMultiHit(val minHits: Int, val maxHits: Int) : AttackEffect
}

@Immutable
data class Card(
    val instanceId: Int = 0,
    val name: String,
    val title: String = "",
    val lore: String = "",
    val maxHp: Int,
    val hp: Int = maxHp,
    @DrawableRes val drawableResId: Int,
    val attacks: List<Attack>,
    val passiveAbility: PassiveAbility? = null,
    val specialPower: SpecialPower? = null,
    val isSpecialPowerUsed: Boolean = false
) {
    @Immutable
    data class Attack(
        val name: String,
        val damage: Int,
        val effect: AttackEffect = AttackEffect.Normal
    ) {
        val buttonLabel: String
            get() = buttonLabel(rolledHits = null)

        fun buttonLabel(rolledHits: Int?): String = when (effect) {
            AttackEffect.Normal -> "$name ($damage)"
            is AttackEffect.RandomMultiHit -> {
                if (rolledHits != null) {
                    "$name (${damage * rolledHits})"
                } else {
                    "$name (${damage * effect.minHits}–${damage * effect.maxHits})"
                }
            }
        }

        override fun toString(): String = "$name ($damage damage)"
    }

    init {
        require(attacks.size in 1..4) { "A card must have between 1 and 4 attacks." }
    }

    val isDefeated: Boolean
        get() = hp <= 0

    fun withDamage(damageAmount: Int): Card =
        copy(hp = (hp - damageAmount.coerceAtLeast(0)).coerceAtLeast(0))

    fun withSpecialPowerUsed(): Card = copy(isSpecialPowerUsed = true)

    fun resetHp(): Card = copy(hp = maxHp)
}
