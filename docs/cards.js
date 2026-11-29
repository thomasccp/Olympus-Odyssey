// Olympus Odyssey — 17 Mythic Card Templates, Deck Dealer & Combat / AI Engine

const CARD_TEMPLATES = [
  {
    name: 'Alexiores',
    title: 'Immortal Warden of Citadels',
    lore: "Known in Greek myth as Alexiares ('He Who Wards Off War'), Alexiores is the immortal son of Hercules and Hebe, goddess of youth. Born atop Mount Olympus after his father's apotheosis, he stands guard beside his twin brother Anicetus at the gates of Olympus, absorbing fierce blows behind unyielding divine armor.",
    maxHp: 100,
    image: './assets/card_alexiores.webp',
    passive: { type: 'damageReduction', amount: 20, badge: 'Armor: -20 DMG' },
    special: null,
    attacks: [
      { name: 'Punch', damage: 70 },
      { name: 'Kick', damage: 80 }
    ]
  },
  {
    name: 'Anicetus',
    title: 'The Unconquerable Sentinel',
    lore: "Twin brother of Alexiores and divine son of Hercules and Hebe, Anicetus ('The Unconquered') helps defend the celestial bastions of Olympus. Though fragile in appearance, his sacred ward turns an enemy's own destructive force directly back upon the attacker.",
    maxHp: 10,
    image: './assets/card_anicetus.webp',
    passive: { type: 'reflect', badge: 'Reflects DMG' },
    special: null,
    attacks: [
      { name: 'Punch', damage: 5 }
    ]
  },
  {
    name: 'Aphrodite',
    title: 'Olympian Goddess of Love & Beauty',
    lore: 'Born from the sunlit sea foam off the shores of Cyprus, Aphrodite commands an enchanting grace that sways mortals and Olympians alike. On the battlefield, her dazzling presence disorients even the most hardened warriors before they can raise their shields.',
    maxHp: 80,
    image: './assets/card_aphrodite.webp',
    passive: null,
    special: null,
    attacks: [
      { name: 'Love Distract', damage: 50 },
      { name: 'Attack', damage: 30 }
    ]
  },
  {
    name: 'Apollo',
    title: 'God of Light, Music & Prophecy',
    lore: 'Son of Zeus and Leto and twin brother of Artemis, Apollo speaks truth through the Oracle of Delphi and fills Olympus with the music of his golden lyre. When angered, the radiant archer strikes swiftly from afar with unerring silver arrows.',
    maxHp: 80,
    image: './assets/card_apollo.webp',
    passive: null,
    special: null,
    attacks: [
      { name: 'Charm', damage: 50 },
      { name: 'Bow', damage: 40 }
    ]
  },
  {
    name: 'Ares',
    title: 'Olympian God of War & Battle Fury',
    lore: 'Son of Zeus and Hera, Ares embodies the roaring chaos, bronze spears, and untamed fury of frontline combat. Charging into battle alongside Phobos and Deimos, he overwhelms rivals through sheer relentless aggression.',
    maxHp: 80,
    image: './assets/card_ares.webp',
    passive: null,
    special: null,
    attacks: [
      { name: 'Punch', damage: 50 },
      { name: 'Full Out Attack', damage: 60 }
    ]
  },
  {
    name: 'Artemis',
    title: 'Goddess of the Hunt & Wilderness',
    lore: 'Fiercely independent twin sister of Apollo, Artemis rules the moonlit forests, untamed mountains, and wild beasts of Greece. Armed with her hunting bow and keen blade, she tracks and strikes down any quarry that crosses her sacred groves.',
    maxHp: 80,
    image: './assets/card_artemis.webp',
    passive: null,
    special: null,
    attacks: [
      { name: 'Sword', damage: 60 },
      { name: 'Bow', damage: 50 }
    ]
  },
  {
    name: 'Athena',
    title: 'Goddess of Wisdom & Strategic Warfare',
    lore: 'Sprung fully armed in gleaming bronze from the forehead of Zeus, Athena is the patron protector of Athens and mentor to heroes such as Odysseus and Perseus. Where Ares relies on rage, Athena triumphs through keen foresight, clever feints, and disciplined mastery.',
    maxHp: 90,
    image: './assets/card_athena.webp',
    passive: null,
    special: null,
    attacks: [
      { name: 'Wise Attack', damage: 60 },
      { name: 'Distracting Faint', damage: 40 }
    ]
  },
  {
    name: 'Brontomelos',
    title: 'Colossus of Rolling Thunder',
    lore: "Forged from storm-shattered mountain stone and ancient sky-fire, Brontomelos ('Thunder-Limb') towers over the arena with unmatched endurance. Every earth-shaking stomp sends shockwaves rolling across the foothills of Mount Olympus.",
    maxHp: 400,
    image: './assets/card_brontomelos.webp',
    passive: null,
    special: null,
    attacks: [
      { name: 'Thunder Stomp', damage: 60 },
      { name: 'Rumble', damage: 40 }
    ]
  },
  {
    name: 'Eros',
    title: 'Winged God of Desire',
    lore: 'Bearing golden arrows that ignite sudden devotion, winged Eros spares neither mortal monarchs nor mighty Olympians. A single shot from his bow can bind the fiercest adversary in helpless enchantment.',
    maxHp: 70,
    image: './assets/card_eros.webp',
    passive: null,
    special: null,
    attacks: [
      { name: 'Love Bind', damage: 60 },
      { name: 'Punch', damage: 40 }
    ]
  },
  {
    name: 'Hades',
    title: 'Sovereign of the Underworld',
    lore: 'Eldest brother of Zeus and Poseidon, Hades drew lots for dominion over the subterranean realm of the dead. Seated upon an ebony throne beside Persephone, he commands legions of shades and holds the power to summon a fallen champion back from the Underworld.',
    maxHp: 90,
    image: './assets/card_hades.webp',
    passive: null,
    special: { type: 'revive', badge: 'Power: Revive 1 Card', usedBadge: 'Power: Revive (Used)' },
    attacks: [
      { name: 'Dead Army', damage: 20 },
      { name: 'Curse', damage: 10 }
    ]
  },
  {
    name: 'Hephaestus',
    title: 'God of Fire & Master Smith of Olympus',
    lore: "Deep within volcanic forges, Hephaestus crafts Zeus's thunderbolts, divine armor, and intricate golden automatons. His legendary mechanical snares can lock even an Olympian god in place, freezing an opponent's card for an entire round.",
    maxHp: 75,
    image: './assets/card_hephaestus.webp',
    passive: null,
    special: { type: 'freeze', badge: 'Power: Freeze 1 Round', usedBadge: 'Power: Freeze (Used)' },
    attacks: [
      { name: 'Trap', damage: 60 },
      { name: 'Flamethrower', damage: 40 }
    ]
  },
  {
    name: 'Hercules',
    title: 'Champion of the Twelve Labors',
    lore: 'Born of Zeus and the mortal queen Alcmena, Hercules conquered the Nemean Lion, the nine-headed Hydra, and three-headed Cerberus through peerless strength. Elevated to godhood on Olympus, he unleashes some of the heaviest blows in the pantheon.',
    maxHp: 200,
    image: './assets/card_hercules.webp',
    passive: null,
    special: null,
    attacks: [
      { name: 'Punch', damage: 100 },
      { name: 'Kick', damage: 160 },
      { name: 'Rock', damage: 190 },
      { name: 'Headbutt', damage: 180 }
    ]
  },
  {
    name: 'Hermes',
    title: 'Winged Messenger of the Gods',
    lore: 'Swift-footed son of Zeus and Maia, Hermes streaks between Olympus, the mortal world, and the Underworld on his winged sandals, Talaria. Clever and elusive, he circles foes at dizzying speed before landing rapid strikes.',
    maxHp: 90,
    image: './assets/card_hermes.webp',
    passive: null,
    special: null,
    attacks: [
      { name: 'Dizzying Speed', damage: 50 },
      { name: 'Punch', damage: 40 }
    ]
  },
  {
    name: 'Koalemos',
    title: 'Spirit of Folly & Reckless Fortune',
    lore: 'Named by the ancient Greek playwright Aristophanes and biographer Plutarch as the daimon of foolishness and wild impulse, Koalemos scorns careful strategy. Spinning the Wheel of Fate, he gambles everything on a chaotic flurry of one to ten punches!',
    maxHp: 150,
    image: './assets/card_koalemos.webp',
    passive: null,
    special: null,
    attacks: [
      { name: 'Punch', damage: 10, multiHit: { min: 1, max: 10 } }
    ]
  },
  {
    name: 'Poseidon',
    title: 'Earth-Shaker & Lord of the Seas',
    lore: 'Brother of Zeus and Hades, Poseidon rules the wine-dark seas from his gleaming palace beneath the waves. Raising his three-pronged bronze trident, he unleashes crashing floods, tempests, and earthquakes upon all who defy him.',
    maxHp: 95,
    image: './assets/card_poseidon.webp',
    passive: null,
    special: null,
    attacks: [
      { name: 'Flood', damage: 50 },
      { name: 'Trident', damage: 60 },
      { name: 'Waterball', damage: 10 }
    ]
  },
  {
    name: 'Python',
    title: 'Primeval Dragon of Delphi',
    lore: 'Born from the primordial earth of Gaia, the giant serpent Python guarded the sacred oracle chasm on the slopes of Mount Parnassus. Coiled in cavern shadows, its crushing tail and lethal fangs terrified mortals and nymphs until its legendary duel with Apollo.',
    maxHp: 180,
    image: './assets/card_python.webp',
    passive: null,
    special: null,
    attacks: [
      { name: 'Bite', damage: 150 },
      { name: 'Whack', damage: 100 }
    ]
  },
  {
    name: 'Zeus',
    title: 'King of Mount Olympus & God of Thunder',
    lore: 'Youngest son of Cronus and Rhea, Zeus overthrew the Titans in the great Titanomachy to claim rulership of the heavens. Enthroned high above the clouds with his royal eagle, he upholds cosmic law and hurls blinding thunderbolts across the sky.',
    maxHp: 100,
    image: './assets/card_zeus.webp',
    passive: null,
    special: null,
    attacks: [
      { name: 'Big Bolt', damage: 70 },
      { name: 'Thunderbolt', damage: 50 }
    ]
  }
];

function createShuffledHands() {
  const deck = [];
  let nextId = 1;
  for (let copy = 0; copy < 2; copy++) {
    for (const tpl of CARD_TEMPLATES) {
      deck.push({
        ...tpl,
        instanceId: nextId++,
        hp: tpl.maxHp,
        isSpecialPowerUsed: false,
        attacks: tpl.attacks.map((a) => ({ ...a }))
      });
    }
  }
  for (let i = deck.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [deck[i], deck[j]] = [deck[j], deck[i]];
  }
  return {
    p1Hand: deck.slice(0, 17),
    p2Hand: deck.slice(17, 34)
  };
}

function formatAttackLabel(attack, rolledHits = null) {
  if (attack.multiHit) {
    if (rolledHits != null) {
      return `${attack.name} (${attack.damage * rolledHits})`;
    }
    return `${attack.name} (${attack.damage * attack.multiHit.min}–${attack.damage * attack.multiHit.max})`;
  }
  return `${attack.name} (${attack.damage})`;
}

function expectedAttackDamage(attack) {
  if (attack.multiHit) {
    return attack.damage * Math.floor((attack.multiHit.min + attack.multiHit.max) / 2);
  }
  return attack.damage;
}

const CombatEngine = {
  resolveAttack(attackerCard, defenderCard, attack, preRolledHits = null) {
    let actualDamage = attack.damage;
    let prefix = '';

    if (attack.multiHit) {
      const min = attack.multiHit.min;
      const max = attack.multiHit.max;
      const rawHits = preRolledHits != null
        ? preRolledHits
        : Math.floor(Math.random() * (max - min + 1)) + min;
      const hits = Math.max(min, Math.min(max, rawHits));
      actualDamage = hits * attack.damage;
      prefix += `${attackerCard.name} unleashes ${hits} random punches! `;
    }

    if (defenderCard.passive?.type === 'damageReduction') {
      const reduction = defenderCard.passive.amount;
      actualDamage = Math.max(0, actualDamage - reduction);
      prefix += `${defenderCard.name} reduces damage by ${reduction}! `;
    }

    const updatedDefender = {
      ...defenderCard,
      hp: Math.max(0, defenderCard.hp - actualDamage)
    };
    let updatedAttacker = { ...attackerCard };
    let reflectedDamage = null;

    if (defenderCard.passive?.type === 'reflect') {
      updatedAttacker = {
        ...attackerCard,
        hp: Math.max(0, attackerCard.hp - actualDamage)
      };
      reflectedDamage = actualDamage;
      prefix += `${defenderCard.name} reflects the damage! `;
    }

    let message = `${prefix}${attackerCard.name} used ${attack.name}! ${defenderCard.name} HP: ${updatedDefender.hp}`;
    if (reflectedDamage != null) {
      message += `, ${attackerCard.name} HP: ${updatedAttacker.hp}`;
    }

    return {
      updatedAttacker,
      updatedDefender,
      actualDamage,
      reflectedDamage,
      combatMessage: message
    };
  },

  resolveStoppedWheelHits(multiHit, currentSliceHits) {
    const sliceCount = Math.max(1, multiHit.max - multiHit.min + 1);
    if (currentSliceHits == null) {
      return Math.floor(Math.random() * sliceCount) + multiHit.min;
    }
    const currentIdx = Math.max(0, Math.min(sliceCount - 1, currentSliceHits - multiHit.min));
    const coastSlices = Math.random() < 0.5 ? 2 : 3;
    const landedIdx = ((currentIdx - coastSlices) % sliceCount + sliceCount) % sliceCount;
    return multiHit.min + landedIdx;
  },

  selectAiCardIndex(hand, opponentCard, difficulty) {
    if (!hand.length) return -1;
    if (difficulty === 'EASY') {
      return Math.floor(Math.random() * hand.length);
    }
    if (difficulty === 'NORMAL') {
      const ranked = hand
        .map((card, idx) => ({
          idx,
          score: card.hp + Math.max(...card.attacks.map((a) => a.damage))
        }))
        .sort((a, b) => b.score - a.score);
      const pool = Math.max(1, Math.floor(ranked.length / 2));
      return ranked[Math.floor(Math.random() * pool)].idx;
    }
    // HARD (Olympian)
    if (opponentCard?.passive?.type === 'reflect') {
      const safe = hand
        .map((card, idx) => ({ card, idx }))
        .filter(({ card }) => card.passive?.type !== 'reflect' && card.hp > opponentCard.hp)
        .sort((a, b) =>
          Math.min(...a.card.attacks.map((x) => x.damage)) -
          Math.min(...b.card.attacks.map((x) => x.damage))
        );
      if (safe.length) return safe[0].idx;
      return hand.reduce((best, c, idx) => (c.hp > hand[best].hp ? idx : best), 0);
    }
    return hand.reduce((bestIdx, card, idx) => {
      const score = card.hp + Math.max(...card.attacks.map((a) => a.damage));
      const bestCard = hand[bestIdx];
      const bestScore = bestCard.hp + Math.max(...bestCard.attacks.map((a) => a.damage));
      return score > bestScore ? idx : bestIdx;
    }, 0);
  },

  selectAiAttack(aiCard, playerCard, difficulty) {
    if (difficulty === 'EASY') {
      return aiCard.attacks[Math.floor(Math.random() * aiCard.attacks.length)];
    }
    if (difficulty === 'HARD' && playerCard.passive?.type === 'reflect') {
      const lethalMin = aiCard.attacks
        .filter((a) => a.damage >= playerCard.hp)
        .sort((a, b) => a.damage - b.damage)[0];
      if (lethalMin) return lethalMin;
      return [...aiCard.attacks].sort((a, b) => a.damage - b.damage)[0];
    }
    return [...aiCard.attacks].sort((a, b) => expectedAttackDamage(b) - expectedAttackDamage(a))[0];
  },

  selectAiReviveIndex(graveyard, difficulty) {
    if (!graveyard.length) return -1;
    if (difficulty === 'EASY') {
      return Math.floor(Math.random() * graveyard.length);
    }
    return graveyard.reduce((bestIdx, card, idx) => {
      const score = card.maxHp + Math.max(...card.attacks.map(expectedAttackDamage));
      const best = graveyard[bestIdx];
      const bestScore = best.maxHp + Math.max(...best.attacks.map(expectedAttackDamage));
      return score > bestScore ? idx : bestIdx;
    }, 0);
  },

  shouldAiActivateFreeze(aiCard, playerCard, chosenAttack, difficulty) {
    if (aiCard.special?.type !== 'freeze' || aiCard.isSpecialPowerUsed) return false;
    if (difficulty === 'EASY') return Math.random() < 0.5;
    if (difficulty === 'NORMAL') return true;
    const reduction = playerCard.passive?.type === 'damageReduction' ? playerCard.passive.amount : 0;
    const projected = Math.max(0, expectedAttackDamage(chosenAttack) - reduction);
    return projected < playerCard.hp;
  }
};

window.CARD_TEMPLATES = CARD_TEMPLATES;
window.createShuffledHands = createShuffledHands;
window.formatAttackLabel = formatAttackLabel;
window.CombatEngine = CombatEngine;
