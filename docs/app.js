// Olympus Odyssey — Interactive iPhone & Mobile Web App Controller

(function () {
  const FEEDBACK_EMAIL = 'olympus.odyssey.dev@gmail.com';
  const STORAGE_KEY = 'olympus_odyssey_web_prefs_v1';

  const savedPrefs = (() => {
    try {
      return JSON.parse(localStorage.getItem(STORAGE_KEY) || '{}');
    } catch (_) {
      return {};
    }
  })();

  const isStandalone =
    (window.matchMedia && window.matchMedia('(display-mode: standalone)').matches) ||
    window.navigator.standalone === true;

  const uaString = navigator.userAgent || '';
  const isIosBrowse =
    /iP(hone|od|ad)/i.test(uaString) ||
    (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);
  const isInAppBrowser =
    /FBAN|FBAV|FB_IAB|MessengerForiOS|LightSpeed|Instagram|Line\/|KAKAOTALK|Twitter|TikTok|BytedanceWebview|musical_ly|aweme|MicroMessenger|WhatsApp|Barcelona|LinkedInApp|Snapchat/i.test(uaString) ||
    (isIosBrowse && !isStandalone && !/Safari\/|CriOS|FxiOS|EdgiOS|OPiOS/i.test(uaString));

  const state = {
    gameState: 'PRE_GAME', // PRE_GAME | DIFFICULTY_SELECTION | MUSEUM | PLAYER1_SELECT_CARD | PLAYER2_SELECT_CARD | PLAYER1_TURN | PLAYER2_TURN | ROUND_PROCESSING | GAME_OVER
    gameMode: null, // 'PVP' | 'AI'
    aiDifficulty: 'NORMAL',
    gameMessage: 'Select Game Mode',
    p1Hand: [],
    p2Hand: [],
    p1Graveyard: [],
    p2Graveyard: [],
    p1Card: null,
    p2Card: null,
    currentTurn: 'P1',
    frozenPlayer: null, // 'P1' | 'P2' | null
    isHandRevealedInPvp: false,
    pendingSelection: null, // { player: 'P1'|'P2', index: number }
    inspectedPlayer: null, // 'P1' | 'P2' | null
    museumIndex: null,
    winnerName: '',
    damageDisplay: null, // { target: 'P1'|'P2', amount: number, reflected: number|null }

    // Wheel of Fate state
    isRollingMultiHit: false,
    isBrakingMultiHit: false,
    spinTargetHits: null,
    rolledMultiHitCount: null,
    liveSliceHits: 1,

    // Modals & UI
    showHelp: false,
    codexTab: 0,
    showSettings: false,
    showFeedback: false,
    showRevive: false,
    showExitConfirm: false,
    showInstallGuide: false,
    feedbackRating: 5,
    feedbackCategory: 0,
    feedbackMessage: '',
    toastText: null,

    // Preferences
    musicEnabled: savedPrefs.musicEnabled !== false,
    soundEnabled: savedPrefs.soundEnabled !== false,
    vibrationEnabled: savedPrefs.vibrationEnabled !== false
  };

  window.GameAudio.setMusicEnabled(state.musicEnabled);
  window.GameAudio.setSoundEnabled(state.soundEnabled);
  window.GameAudio.setVibrationEnabled(state.vibrationEnabled);

  let turnTimer = null;
  let damageTimer = null;
  let toastTimer = null;
  let stripScrollOffsets = {};

  // Wheel animation state
  let wheelAnimId = null;
  let wheelAngleDeg = 0;
  let wheelLastTs = null;
  let wheelBrakeStartTs = null;
  let wheelBrakeStartDeg = 0;
  let wheelBrakeTotalDeg = 0;
  let lastTickSlice = -1;
  const WHEEL_DEG_PER_SEC = 780;
  const WHEEL_BRAKE_MS = 820;

  function savePrefs() {
    try {
      localStorage.setItem(
        STORAGE_KEY,
        JSON.stringify({
          musicEnabled: state.musicEnabled,
          soundEnabled: state.soundEnabled,
          vibrationEnabled: state.vibrationEnabled
        })
      );
    } catch (_) {}
  }

  function showToast(msg) {
    state.toastText = msg;
    if (toastTimer) clearTimeout(toastTimer);
    render();
    toastTimer = setTimeout(() => {
      state.toastText = null;
      render();
    }, 2800);
  }

  function clearTimers() {
    if (turnTimer) {
      clearTimeout(turnTimer);
      turnTimer = null;
    }
    if (damageTimer) {
      clearTimeout(damageTimer);
      damageTimer = null;
    }
    stopWheelLoop();
  }

  function isMatchInProgress() {
    return (
      state.gameState !== 'PRE_GAME' &&
      state.gameState !== 'DIFFICULTY_SELECTION' &&
      state.gameState !== 'MUSEUM' &&
      state.gameState !== 'GAME_OVER'
    );
  }

  function syncAudioTrack() {
    window.GameAudio.setTrack(isMatchInProgress() ? 'battle' : 'temple');
  }

  function resetToMainMenu() {
    clearTimers();
    stripScrollOffsets = {};
    Object.assign(state, {
      gameState: 'PRE_GAME',
      gameMode: null,
      p1Hand: [],
      p2Hand: [],
      p1Graveyard: [],
      p2Graveyard: [],
      p1Card: null,
      p2Card: null,
      frozenPlayer: null,
      pendingSelection: null,
      inspectedPlayer: null,
      museumIndex: null,
      damageDisplay: null,
      isRollingMultiHit: false,
      isBrakingMultiHit: false,
      spinTargetHits: null,
      rolledMultiHitCount: null,
      showRevive: false,
      showExitConfirm: false,
      winnerName: '',
      gameMessage: 'Select Game Mode'
    });
    syncAudioTrack();
    render();
  }

  function startNewMatch(mode, difficulty = 'NORMAL') {
    clearTimers();
    stripScrollOffsets = {};
    const { p1Hand, p2Hand } = window.createShuffledHands();
    Object.assign(state, {
      gameMode: mode,
      aiDifficulty: difficulty,
      p1Hand,
      p2Hand,
      p1Graveyard: [],
      p2Graveyard: [],
      p1Card: null,
      p2Card: null,
      currentTurn: 'P1',
      frozenPlayer: null,
      isHandRevealedInPvp: false,
      pendingSelection: null,
      inspectedPlayer: null,
      damageDisplay: null,
      isRollingMultiHit: false,
      isBrakingMultiHit: false,
      spinTargetHits: null,
      rolledMultiHitCount: null,
      winnerName: '',
      gameState: 'PLAYER1_SELECT_CARD',
      gameMessage:
        mode === 'AI'
          ? 'Player 1, select your champion to face Olympus AI.'
          : 'Player 1, tap Reveal Hand to select your champion.'
    });
    syncAudioTrack();
    render();
  }

  function deployCardFromHand(player, index) {
    const hand = player === 'P1' ? [...state.p1Hand] : [...state.p2Hand];
    if (index < 0 || index >= hand.length) return;
    const [chosen] = hand.splice(index, 1);

    if (player === 'P1') {
      state.p1Hand = hand;
      state.p1Card = chosen;
    } else {
      state.p2Hand = hand;
      state.p2Card = chosen;
    }

    state.isHandRevealedInPvp = false;
    state.rolledMultiHitCount = null;
    state.spinTargetHits = null;
    window.GameAudio.playSfx('deploy');

    if (!state.p1Card) {
      state.currentTurn = 'P1';
      state.gameState = 'PLAYER1_SELECT_CARD';
      state.gameMessage = 'Player 1, select your champion.';
    } else if (!state.p2Card) {
      state.currentTurn = 'P2';
      state.gameState = 'PLAYER2_SELECT_CARD';
      state.gameMessage =
        state.gameMode === 'AI'
          ? 'Olympus AI is summoning a champion...'
          : 'Player 2, tap Reveal Hand to select your champion.';
    } else {
      let nextTurn = player === 'P1' && state.currentTurn === 'P1' ? 'P1' : state.currentTurn;
      if (player === 'P2' && state.p1Graveyard.length === 0 && state.p2Graveyard.length === 0) {
        nextTurn = 'P1';
      }
      advanceToCombatTurn(nextTurn, `${chosen.name} enters the arena!`);
      return;
    }

    render();
    scheduleAiActions();
  }

  function advanceToCombatTurn(desiredTurn, prefixMsg = '') {
    let actualTurn = desiredTurn;
    let freezeNotice = '';
    if (state.frozenPlayer === desiredTurn) {
      const frozenCard = desiredTurn === 'P1' ? state.p1Card : state.p2Card;
      actualTurn = desiredTurn === 'P1' ? 'P2' : 'P1';
      state.frozenPlayer = null;
      freezeNotice = `❄️ ${frozenCard ? frozenCard.name : desiredTurn} is frozen and skips a turn! `;
    }
    state.currentTurn = actualTurn;
    state.gameState = actualTurn === 'P1' ? 'PLAYER1_TURN' : 'PLAYER2_TURN';
    const turnLabel =
      actualTurn === 'P1'
        ? "Player 1's Turn"
        : state.gameMode === 'AI'
          ? "Olympus AI's Turn"
          : "Player 2's Turn";
    state.gameMessage = `${prefixMsg ? prefixMsg + ' ' : ''}${freezeNotice}${turnLabel}!`;
    render();
    scheduleAiActions();
  }

  function performAttack(attack) {
    if (state.gameState === 'ROUND_PROCESSING' || state.isRollingMultiHit) return;
    const isP1 = state.currentTurn === 'P1' && state.gameState === 'PLAYER1_TURN';
    const isP2 = state.currentTurn === 'P2' && state.gameState === 'PLAYER2_TURN';
    if (!isP1 && !isP2) return;

    const isHuman = isP1 || state.gameMode !== 'AI';
    if (attack.multiHit && state.rolledMultiHitCount == null && isHuman) {
      startHumanWheelSpin(attack);
      return;
    }

    const attacker = isP1 ? state.p1Card : state.p2Card;
    const defender = isP1 ? state.p2Card : state.p1Card;
    if (!attacker || !defender) return;

    const outcome = window.CombatEngine.resolveAttack(
      attacker,
      defender,
      attack,
      attack.multiHit ? state.rolledMultiHitCount : null
    );

    if (isP1) {
      state.p1Card = outcome.updatedAttacker;
      state.p2Card = outcome.updatedDefender;
    } else {
      state.p2Card = outcome.updatedAttacker;
      state.p1Card = outcome.updatedDefender;
    }

    state.gameState = 'ROUND_PROCESSING';
    state.damageDisplay = {
      target: isP1 ? 'P2' : 'P1',
      amount: outcome.actualDamage,
      reflected: outcome.reflectedDamage
    };
    state.isRollingMultiHit = false;
    state.isBrakingMultiHit = false;
    state.spinTargetHits = null;
    state.rolledMultiHitCount = null;
    state.gameMessage = outcome.combatMessage;

    window.GameAudio.playSfx(outcome.actualDamage >= 70 ? 'hitHeavy' : 'hitLight');
    render();

    if (damageTimer) clearTimeout(damageTimer);
    damageTimer = setTimeout(() => {
      state.damageDisplay = null;
      render();
    }, 1150);

    if (turnTimer) clearTimeout(turnTimer);
    turnTimer = setTimeout(() => {
      processRoundEnd(isP1 ? 'P1' : 'P2');
    }, 1450);
  }

  function processRoundEnd(lastAttacker) {
    const p1Dead = state.p1Card && state.p1Card.hp <= 0;
    const p2Dead = state.p2Card && state.p2Card.hp <= 0;
    const p2Label = state.gameMode === 'AI' ? 'AI' : 'Player 2';

    if (p1Dead) {
      state.p1Graveyard.push(state.p1Card);
      state.p1Card = null;
      if (state.frozenPlayer === 'P1') state.frozenPlayer = null;
    }
    if (p2Dead) {
      state.p2Graveyard.push(state.p2Card);
      state.p2Card = null;
      if (state.frozenPlayer === 'P2') state.frozenPlayer = null;
    }

    if (p1Dead && p2Dead) {
      if (!state.p1Hand.length && !state.p2Hand.length) {
        finishGame('No one', "Double KO! Neither side has champions remaining — it's a draw!");
        return;
      }
      if (!state.p1Hand.length) {
        finishGame(p2Label, `${p2Label} Wins! Player 1 has no cards left.`);
        return;
      }
      if (!state.p2Hand.length) {
        finishGame('Player 1', `Player 1 Wins! ${p2Label} has no cards left.`);
        return;
      }
      state.currentTurn = 'P1';
      state.gameState = 'PLAYER1_SELECT_CARD';
      state.gameMessage = 'Double KO! Player 1, choose your next champion.';
      render();
      return;
    }

    if (p1Dead) {
      if (!state.p1Hand.length) {
        finishGame(p2Label, `${p2Label} Wins! Player 1 is defeated.`);
        return;
      }
      state.currentTurn = 'P1';
      state.gameState = 'PLAYER1_SELECT_CARD';
      state.gameMessage = 'Player 1 champion fell! Select your next card.';
      render();
      return;
    }

    if (p2Dead) {
      if (!state.p2Hand.length) {
        finishGame('Player 1', `Player 1 Wins! ${p2Label} is defeated.`);
        return;
      }
      state.currentTurn = 'P2';
      state.gameState = 'PLAYER2_SELECT_CARD';
      state.gameMessage =
        state.gameMode === 'AI'
          ? 'AI champion defeated! Olympus AI is summoning another...'
          : 'Player 2 champion fell! Tap Reveal Hand to select your next card.';
      render();
      scheduleAiActions();
      return;
    }

    const nextTurn = lastAttacker === 'P1' ? 'P2' : 'P1';
    advanceToCombatTurn(nextTurn);
  }

  function finishGame(winner, message) {
    state.winnerName = winner;
    state.gameMessage = message;
    state.gameState = 'GAME_OVER';
    syncAudioTrack();
    window.GameAudio.playSfx(winner === 'AI' ? 'defeat' : 'victory');
    render();
  }

  function activateFreeze() {
    if (state.isRollingMultiHit || state.frozenPlayer != null) return;
    const isP1 = state.currentTurn === 'P1' && state.gameState === 'PLAYER1_TURN';
    const isP2 =
      state.currentTurn === 'P2' && state.gameState === 'PLAYER2_TURN' && state.gameMode !== 'AI';
    if (!isP1 && !isP2) return;

    const attacker = isP1 ? state.p1Card : state.p2Card;
    const defender = isP1 ? state.p2Card : state.p1Card;
    if (!attacker || !defender || attacker.special?.type !== 'freeze' || attacker.isSpecialPowerUsed)
      return;

    attacker.isSpecialPowerUsed = true;
    state.frozenPlayer = isP1 ? 'P2' : 'P1';
    state.gameMessage = `❄️ ${attacker.name} froze ${defender.name} for 1 round! Choose an attack!`;
    window.GameAudio.playSfx('freeze');
    render();
  }

  function reviveFromGraveyard(index) {
    const isP1 = state.currentTurn === 'P1' && state.gameState === 'PLAYER1_TURN';
    const isP2 =
      state.currentTurn === 'P2' && state.gameState === 'PLAYER2_TURN' && state.gameMode !== 'AI';
    if (!isP1 && !isP2) return;

    const attacker = isP1 ? state.p1Card : state.p2Card;
    const grave = isP1 ? state.p1Graveyard : state.p2Graveyard;
    if (!attacker || attacker.special?.type !== 'revive' || attacker.isSpecialPowerUsed) return;
    if (index < 0 || index >= grave.length) return;

    const [revived] = grave.splice(index, 1);
    revived.hp = revived.maxHp;
    attacker.isSpecialPowerUsed = true;

    if (isP1) {
      state.p1Hand.push(revived);
    } else {
      state.p2Hand.push(revived);
    }

    state.showRevive = false;
    state.gameMessage = `💀 ${attacker.name} revived ${revived.name} at full HP! Choose an attack!`;
    window.GameAudio.playSfx('revive');
    render();
  }

  // Wheel of Fate Physics & Rendering
  function computeSliceUnderPointer(angleDeg, minHits = 1, maxHits = 10) {
    const count = maxHits - minHits + 1;
    const sweep = 360 / count;
    const norm = ((angleDeg % 360) + 360) % 360;
    const pointerOffset = ((360 - norm) % 360 + 360) % 360;
    const idx = Math.floor(pointerOffset / sweep) % count;
    return minHits + idx;
  }

  function startHumanWheelSpin(attack) {
    const attacker = state.currentTurn === 'P1' ? state.p1Card : state.p2Card;
    if (!attacker) return;
    state.isRollingMultiHit = true;
    state.isBrakingMultiHit = false;
    state.spinTargetHits = null;
    state.rolledMultiHitCount = null;
    state.gameMessage = `${attacker.name} is spinning the Wheel of Fate! Tap STOP!`;
    window.GameAudio.playSfx('tap');
    render();
    startWheelLoop(attack.multiHit);
  }

  function stopHumanWheelSpin(attack) {
    if (!state.isRollingMultiHit || state.isBrakingMultiHit) return;
    const attacker = state.currentTurn === 'P1' ? state.p1Card : state.p2Card;
    const finalHits = window.CombatEngine.resolveStoppedWheelHits(
      attack.multiHit,
      state.liveSliceHits
    );
    triggerWheelBrake(finalHits, attack.multiHit, () => {
      const dmg = finalHits * attack.damage;
      state.isRollingMultiHit = false;
      state.isBrakingMultiHit = false;
      state.spinTargetHits = finalHits;
      state.rolledMultiHitCount = finalHits;
      state.gameMessage = `${attacker ? attacker.name : 'Champion'} locked ${finalHits}× punches (${dmg} DMG)! Tap ${attack.name} to strike!`;
      render();
    });
  }

  function triggerWheelBrake(finalHits, multiHit, onDone) {
    const count = multiHit.max - multiHit.min + 1;
    const sweep = 360 / count;
    const targetIdx = finalHits - multiHit.min;
    const desiredPointerOffset = (targetIdx + 0.5) * sweep;
    const desiredNorm = ((360 - desiredPointerOffset) % 360 + 360) % 360;
    const currentNorm = ((wheelAngleDeg % 360) + 360) % 360;
    const forwardToLanding = ((desiredNorm - currentNorm) % 360 + 360) % 360;

    state.isBrakingMultiHit = true;
    state.spinTargetHits = finalHits;
    state.gameMessage = 'Wheel slowing down...';
    wheelBrakeStartTs = performance.now();
    wheelBrakeStartDeg = wheelAngleDeg;
    wheelBrakeTotalDeg = 360 + forwardToLanding;
    render();

    if (turnTimer) clearTimeout(turnTimer);
    turnTimer = setTimeout(() => {
      stopWheelLoop();
      onDone();
    }, WHEEL_BRAKE_MS + 30);
  }

  function startWheelLoop(multiHit) {
    stopWheelLoop();
    wheelLastTs = null;
    lastTickSlice = -1;

    const step = (ts) => {
      if (!state.isRollingMultiHit) return;
      if (wheelLastTs == null) wheelLastTs = ts;
      const dt = (ts - wheelLastTs) / 1000;
      wheelLastTs = ts;

      if (state.isBrakingMultiHit && wheelBrakeStartTs != null) {
        const t = Math.min(1, (ts - wheelBrakeStartTs) / WHEEL_BRAKE_MS);
        const eased = 1 - Math.pow(1 - t, 3);
        wheelAngleDeg = wheelBrakeStartDeg + wheelBrakeTotalDeg * eased;
      } else {
        wheelAngleDeg += WHEEL_DEG_PER_SEC * dt;
      }

      const slice = computeSliceUnderPointer(wheelAngleDeg, multiHit.min, multiHit.max);
      state.liveSliceHits = slice;
      if (slice !== lastTickSlice) {
        lastTickSlice = slice;
        window.GameAudio.playSfx('wheelTick', 0.85 + slice * 0.03);
        const readout = document.getElementById('wheel-live-readout');
        if (readout) readout.textContent = `${slice}× (${slice * 10} DMG)`;
      }

      drawWheelCanvas(multiHit);
      wheelAnimId = requestAnimationFrame(step);
    };

    wheelAnimId = requestAnimationFrame(step);
  }

  function stopWheelLoop() {
    if (wheelAnimId != null) {
      cancelAnimationFrame(wheelAnimId);
      wheelAnimId = null;
    }
  }

  function drawWheelCanvas(multiHit = { min: 1, max: 10 }) {
    const canvas = document.getElementById('fate-wheel-canvas');
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    const size = canvas.width;
    const r = size / 2 - 4;
    const cx = size / 2;
    const cy = size / 2;
    const count = multiHit.max - multiHit.min + 1;
    const sweepRad = (Math.PI * 2) / count;
    const baseRad = ((wheelAngleDeg - 90) * Math.PI) / 180;

    ctx.clearRect(0, 0, size, size);

    for (let i = 0; i < count; i++) {
      const start = baseRad + i * sweepRad;
      const end = start + sweepRad;
      ctx.beginPath();
      ctx.moveTo(cx, cy);
      ctx.arc(cx, cy, r, start, end);
      ctx.closePath();
      const hits = multiHit.min + i;
      ctx.fillStyle =
        hits === 10
          ? '#b71c1c'
          : i % 2 === 0
            ? '#2c2013'
            : '#4a3519';
      ctx.fill();
      ctx.strokeStyle = '#d4af37';
      ctx.lineWidth = 1.2;
      ctx.stroke();

      const mid = start + sweepRad / 2;
      const tx = cx + Math.cos(mid) * (r * 0.68);
      const ty = cy + Math.sin(mid) * (r * 0.68);
      ctx.fillStyle = '#fff8e7';
      ctx.font = 'bold 13px -apple-system, sans-serif';
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';
      ctx.fillText(String(hits), tx, ty);
    }

    ctx.beginPath();
    ctx.arc(cx, cy, 11, 0, Math.PI * 2);
    ctx.fillStyle = '#d4af37';
    ctx.fill();
  }

  function scheduleAiActions() {
    if (state.gameMode !== 'AI') return;
    if (turnTimer) clearTimeout(turnTimer);

    if (state.gameState === 'PLAYER2_SELECT_CARD') {
      turnTimer = setTimeout(() => {
        const idx = window.CombatEngine.selectAiCardIndex(
          state.p2Hand,
          state.p1Card,
          state.aiDifficulty
        );
        if (idx >= 0) deployCardFromHand('P2', idx);
      }, 1100);
    } else if (state.gameState === 'PLAYER2_TURN') {
      turnTimer = setTimeout(() => {
        const aiCard = state.p2Card;
        const p1Card = state.p1Card;
        if (!aiCard || !p1Card) return;

        // Check AI Revive
        if (
          aiCard.special?.type === 'revive' &&
          !aiCard.isSpecialPowerUsed &&
          state.p2Graveyard.length > 0
        ) {
          const revIdx = window.CombatEngine.selectAiReviveIndex(
            state.p2Graveyard,
            state.aiDifficulty
          );
          if (revIdx >= 0) {
            const [rev] = state.p2Graveyard.splice(revIdx, 1);
            rev.hp = rev.maxHp;
            state.p2Hand.push(rev);
            aiCard.isSpecialPowerUsed = true;
            state.gameMessage = `💀 AI's ${aiCard.name} revived ${rev.name}!`;
            window.GameAudio.playSfx('revive');
            render();
            turnTimer = setTimeout(() => scheduleAiActions(), 950);
            return;
          }
        }

        const chosenAttack = window.CombatEngine.selectAiAttack(
          aiCard,
          p1Card,
          state.aiDifficulty
        );

        // Check AI Freeze
        if (
          state.frozenPlayer == null &&
          window.CombatEngine.shouldAiActivateFreeze(
            aiCard,
            p1Card,
            chosenAttack,
            state.aiDifficulty
          )
        ) {
          aiCard.isSpecialPowerUsed = true;
          state.frozenPlayer = 'P1';
          state.gameMessage = `❄️ AI's ${aiCard.name} froze ${p1Card.name} for 1 round!`;
          window.GameAudio.playSfx('freeze');
          render();
          turnTimer = setTimeout(() => scheduleAiActions(), 950);
          return;
        }

        // Check AI Koalemos Wheel
        if (chosenAttack.multiHit && state.rolledMultiHitCount == null) {
          const finalHits =
            Math.floor(
              Math.random() * (chosenAttack.multiHit.max - chosenAttack.multiHit.min + 1)
            ) + chosenAttack.multiHit.min;
          state.isRollingMultiHit = true;
          state.isBrakingMultiHit = false;
          state.gameMessage = `AI's ${aiCard.name} is spinning the Wheel of Fate...`;
          render();
          startWheelLoop(chosenAttack.multiHit);

          turnTimer = setTimeout(() => {
            triggerWheelBrake(finalHits, chosenAttack.multiHit, () => {
              state.isRollingMultiHit = false;
              state.isBrakingMultiHit = false;
              state.rolledMultiHitCount = finalHits;
              performAttack(chosenAttack);
            });
          }, 950);
          return;
        }

        performAttack(chosenAttack);
      }, 1150);
    }
  }

  function esc(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function hpColor(ratio) {
    if (ratio > 0.55) return '#66bb6a';
    if (ratio > 0.25) return '#ffa726';
    return '#ef5350';
  }

  function renderPlayerZone(player) {
    const isP1 = player === 'P1';
    const isAi = !isP1 && state.gameMode === 'AI';
    const hand = isP1 ? state.p1Hand : state.p2Hand;
    const grave = isP1 ? state.p1Graveyard : state.p2Graveyard;
    const card = isP1 ? state.p1Card : state.p2Card;
    const isSelecting =
      (isP1 && state.gameState === 'PLAYER1_SELECT_CARD') ||
      (!isP1 && state.gameState === 'PLAYER2_SELECT_CARD');
    const isTurn =
      (isP1 && state.gameState === 'PLAYER1_TURN') ||
      (!isP1 && state.gameState === 'PLAYER2_TURN');
    const nameLabel = isP1 ? '❖ PLAYER 1' : isAi ? '⚡ OLYMPUS AI' : '❖ PLAYER 2';

    let bodyHtml = '';

    if (isSelecting) {
      if (isAi) {
        bodyHtml = `
          <div class="shield-box">
            <div style="font-size:13px;color:var(--muted-gold);">Olympus AI is choosing a champion...</div>
          </div>
        `;
      } else if (state.gameMode === 'PVP' && !state.isHandRevealedInPvp) {
        bodyHtml = `
          <div class="shield-box">
            <div style="font-size:12px;color:var(--muted-gold);">Pass device to ${isP1 ? 'Player 1' : 'Player 2'}</div>
            <button type="button" class="btn-gold" style="flex:0 0 auto;padding:9px 18px;" data-action="reveal-hand">
              👁 Reveal Hand (${hand.length} Cards)
            </button>
          </div>
        `;
      } else {
        bodyHtml = `
          <div class="hand-strip-wrap">
            <div class="hand-hint">
              <span class="hint-touch">❖ SWIPE &amp; TAP A CARD TO INSPECT ❖</span>
              <span class="hint-desktop">❖ SCROLL, DRAG OR USE ‹ › • CLICK A CARD TO INSPECT ❖</span>
            </div>
            <div class="hand-strip-row">
              <button type="button" class="hand-scroll-arrow" data-action="scroll-strip" data-dir="-1" aria-label="Scroll cards left">‹</button>
              <div class="hand-strip" data-strip-id="${player}">
                ${hand
                  .map(
                    (c, idx) => `
                  <button type="button" class="hand-card-thumb" data-action="preview-hand" data-player="${player}" data-idx="${idx}">
                    <img src="${esc(c.image)}" alt="${esc(c.name)}" loading="lazy" />
                  </button>
                `
                  )
                  .join('')}
              </div>
              <button type="button" class="hand-scroll-arrow" data-action="scroll-strip" data-dir="1" aria-label="Scroll cards right">›</button>
            </div>
          </div>
        `;
      }
    } else if (card) {
      const ratio = Math.max(0, Math.min(1, card.hp / card.maxHp));
      const isFrozen = state.frozenPlayer === player;
      const dmgAmt =
        state.damageDisplay?.target === player
          ? state.damageDisplay.amount
          : state.damageDisplay && state.damageDisplay.target !== player
            ? state.damageDisplay.reflected
            : null;
      const badges = [];
      if (card.passive) badges.push(card.passive.badge);
      if (card.special) {
        badges.push(card.isSpecialPowerUsed ? card.special.usedBadge : card.special.badge);
      }

      const canControl = isTurn && !isAi && state.gameState !== 'ROUND_PROCESSING';
      const showWheel = isTurn && state.isRollingMultiHit;

      let controlsHtml = '';
      if (showWheel) {
        controlsHtml = `
          <div class="wheel-panel">
            <div class="wheel-canvas-wrap">
              <div class="wheel-pointer">▼</div>
              <canvas id="fate-wheel-canvas" width="164" height="164" style="width:82px;height:82px;"></canvas>
            </div>
            <div style="flex:1;display:flex;flex-direction:column;gap:5px;">
              <div id="wheel-live-readout" style="font-size:12px;font-weight:800;color:var(--gold-highlight);">
                ${state.liveSliceHits}× (${state.liveSliceHits * 10} DMG)
              </div>
              ${
                !isAi && !state.isBrakingMultiHit
                  ? `<button type="button" class="stop-wheel-btn" data-action="stop-wheel">🛑 STOP!</button>`
                  : `<div style="font-size:11px;color:var(--muted-gold);">Locking fate...</div>`
              }
            </div>
          </div>
        `;
      } else if (canControl) {
        const specialBtn =
          card.special?.type === 'revive' && !card.isSpecialPowerUsed && grave.length > 0
            ? `<button type="button" class="power-btn" data-action="open-revive">💀 Revive (${grave.length})</button>`
            : card.special?.type === 'freeze' &&
                !card.isSpecialPowerUsed &&
                state.frozenPlayer == null
              ? `<button type="button" class="power-btn freeze-btn" data-action="use-freeze">❄️ Freeze 1 Turn</button>`
              : '';

        controlsHtml = `
          <div class="attacks-grid">
            ${card.attacks
              .map((atk, idx) => {
                const label =
                  atk.multiHit && state.rolledMultiHitCount == null
                    ? `🎡 Spin ${atk.name} (10–100)`
                    : window.formatAttackLabel(atk, state.rolledMultiHitCount);
                return `<button type="button" class="attack-btn" data-action="attack" data-idx="${idx}">${esc(label)}</button>`;
              })
              .join('')}
            ${specialBtn}
          </div>
        `;
      }

      bodyHtml = `
        <div class="active-battle-row">
          <button type="button" class="active-card-frame ${isFrozen ? 'frozen' : ''} ${dmgAmt != null && dmgAmt > 0 ? 'hit-shake' : ''}" data-action="inspect-active" data-player="${player}">
            <img src="${esc(card.image)}" alt="${esc(card.name)}" />
            ${isFrozen ? `<div class="frozen-badge">❄️ FROZEN</div>` : ''}
            ${
              dmgAmt != null
                ? dmgAmt === 0
                  ? `<div class="damage-burst blocked"><span>🛡 0 BLOCKED</span></div>`
                  : `<div class="damage-burst"><span>-${dmgAmt}</span></div>`
                : ''
            }
          </button>
          <div class="active-stats-col">
            <div class="champ-name-row">
              <span class="champ-name">${esc(card.name)}</span>
              <span class="hp-text">♥ ${card.hp} / ${card.maxHp}</span>
            </div>
            <div class="hp-bar-track">
              <div class="hp-bar-fill" style="width:${(ratio * 100).toFixed(1)}%;background:${hpColor(ratio)};"></div>
            </div>
            ${
              badges.length
                ? `<div class="ability-badges">${badges.map((b) => `<span class="ability-pill">${esc(b)}</span>`).join('')}</div>`
                : `<div style="font-size:11px;color:var(--muted-gold);">${esc(card.title)}</div>`
            }
            ${controlsHtml}
          </div>
        </div>
      `;
    } else {
      bodyHtml = `
        <div class="shield-box">
          <div style="font-size:12px;color:var(--muted-gold);">Waiting to summon champion...</div>
        </div>
      `;
    }

    return `
      <div class="player-zone ${isTurn || isSelecting ? 'active-turn' : ''}">
        <div class="zone-header">
          <span class="zone-player-name">${nameLabel}</span>
          <span class="zone-counts">Hand: ${hand.length} • Fallen: ${grave.length}</span>
        </div>
        ${bodyHtml}
      </div>
    `;
  }

  function renderPhaseBadge() {
    switch (state.gameState) {
      case 'PLAYER1_SELECT_CARD':
        return 'PLAYER 1 • CHOOSE CHAMPION';
      case 'PLAYER2_SELECT_CARD':
        return state.gameMode === 'AI' ? 'OLYMPUS AI • SUMMONING' : 'PLAYER 2 • CHOOSE CHAMPION';
      case 'PLAYER1_TURN':
        return '⚔ PLAYER 1 TURN ⚔';
      case 'PLAYER2_TURN':
        return state.gameMode === 'AI' ? '⚡ AI OPPONENT TURN ⚡' : '⚔ PLAYER 2 TURN ⚔';
      case 'MUSEUM':
        return '❖ PANTHEON ARCHIVE ❖';
      case 'GAME_OVER':
        return '❖ MATCH COMPLETE ❖';
      default:
        return '❖ OLYMPUS ODYSSEY ❖';
    }
  }

  function renderModals() {
    const modals = [];

    // 1. Hand Card Selection Preview
    if (state.pendingSelection) {
      const { player, index } = state.pendingSelection;
      const hand = player === 'P1' ? state.p1Hand : state.p2Hand;
      const card = hand[index];
      if (card) {
        const atkSummary = card.attacks.map((a) => window.formatAttackLabel(a)).join('  •  ');
        const abilityBadge = card.passive
          ? card.passive.badge
          : card.special
            ? card.special.badge
            : null;
        modals.push(`
          <div class="modal-backdrop" onclick="" data-action="cancel-preview">
            <div class="modal-card card-inspect-modal">
              <div class="card-inspect-head">
                <div class="modal-title">${player === 'P1' ? 'Player 1' : 'Player 2'} — Deploy ${esc(card.name)}?</div>
                <div class="modal-sub">${esc(card.title)}</div>
              </div>
              <div class="card-inspect-media">
                <img class="preview-big-card" src="${esc(card.image)}" alt="${esc(card.name)}" />
              </div>
              <div class="card-inspect-info">
                <div class="card-inspect-stats">
                  HP: ${card.maxHp}  •  ${esc(atkSummary)}
                </div>
                ${
                  abilityBadge
                    ? `<div class="ability-pill card-inspect-pill">${esc(abilityBadge)}</div>`
                    : ''
                }
                <div class="btn-row" style="width:100%;">
                  <button type="button" class="btn-outline" data-action="cancel-preview">← Back</button>
                  <button type="button" class="btn-gold" data-action="confirm-preview">✓ Confirm Card</button>
                </div>
              </div>
            </div>
          </div>
        `);
      }
    }

    // 2. Active Card Inspection
    if (state.inspectedPlayer) {
      const card = state.inspectedPlayer === 'P1' ? state.p1Card : state.p2Card;
      if (card) {
        const atkSummary = card.attacks.map((a) => window.formatAttackLabel(a)).join('  •  ');
        const abilityBadge = card.passive
          ? card.passive.badge
          : card.special
            ? card.isSpecialPowerUsed
              ? card.special.usedBadge
              : card.special.badge
            : null;
        modals.push(`
          <div class="modal-backdrop" onclick="" data-action="close-inspect">
            <div class="modal-card card-inspect-modal">
              <div class="card-inspect-head">
                <div class="modal-title">${esc(card.name)} — ♥ ${card.hp}/${card.maxHp}</div>
                <div class="modal-sub">${esc(card.title)}</div>
              </div>
              <div class="card-inspect-media">
                <img class="preview-big-card" src="${esc(card.image)}" alt="${esc(card.name)}" />
              </div>
              <div class="card-inspect-info">
                <div class="card-inspect-stats">${esc(atkSummary)}</div>
                ${
                  abilityBadge
                    ? `<div class="ability-pill card-inspect-pill">${esc(abilityBadge)}</div>`
                    : ''
                }
                <div class="btn-row" style="width:100%;">
                  <button type="button" class="btn-gold" data-action="close-inspect">Back to Battle</button>
                </div>
              </div>
            </div>
          </div>
        `);
      }
    }

    // 3. Hades Graveyard Revival
    if (state.showRevive) {
      const grave = state.currentTurn === 'P1' ? state.p1Graveyard : state.p2Graveyard;
      modals.push(`
        <div class="modal-backdrop" onclick="" data-action="close-revive">
          <div class="modal-card">
            <div class="modal-header">
              <div>
                <div class="modal-title">💀 Underworld Revival</div>
                <div class="modal-sub">Tap a fallen hero to restore to your hand at full HP</div>
              </div>
              <button type="button" class="close-circle" data-action="close-revive">✕</button>
            </div>
            <div class="hand-strip-row">
              <button type="button" class="hand-scroll-arrow" data-action="scroll-strip" data-dir="-1" aria-label="Scroll fallen cards left">‹</button>
              <div class="hand-strip" data-strip-id="revive" style="padding:8px 2px;">
                ${grave
                  .map(
                    (c, idx) => `
                  <button type="button" class="revive-card-btn" data-action="pick-revive" data-idx="${idx}">
                    <div class="hand-card-thumb" style="width:94px;border-color:#ce93d8;">
                      <img src="${esc(c.image)}" alt="${esc(c.name)}" />
                    </div>
                    <div style="font-size:11.5px;color:var(--gold-highlight);font-weight:700;margin-top:4px;">${esc(c.name)}</div>
                  </button>
                `
                  )
                  .join('')}
              </div>
              <button type="button" class="hand-scroll-arrow" data-action="scroll-strip" data-dir="1" aria-label="Scroll fallen cards right">›</button>
            </div>
          </div>
        </div>
      `);
    }

    // 4. Olympus Battle Codex (How to Play)
    if (state.showHelp) {
      const powers = [
        { name: 'Alexiores', badge: '🛡 ARMOR', color: '#81d4fa', image: './assets/card_alexiores.webp', desc: 'Passive divine armor reduces all incoming attack damage by 20.' },
        { name: 'Anicetus', badge: '⚡ REFLECT', color: '#ffcc80', image: './assets/card_anicetus.webp', desc: 'Reflects incoming attack damage right back onto the attacker.' },
        { name: 'Hades', badge: '💀 REVIVE', color: '#ce93d8', image: './assets/card_hades.webp', desc: 'Once per card, resurrects 1 fallen champion from your Graveyard to your hand at full HP.' },
        { name: 'Hephaestus', badge: '❄ FREEZE', color: '#80deea', image: './assets/card_hephaestus.webp', desc: 'Once per card, chains the opposing card in forge-iron so it skips 1 full round.' },
        { name: 'Koalemos', badge: '🎡 SPIN', color: '#ffab91', image: './assets/card_koalemos.webp', desc: 'Spin the Wheel of Fate and tap STOP yourself to land 1–10 punches (10–100 damage).' }
      ];

      let tabBody = '';
      if (state.codexTab === 0) {
        tabBody = `
          <div class="codex-card">
            <div class="codex-step-num">1</div>
            <div>
              <div style="font-size:13.5px;font-weight:800;color:var(--gold-highlight);">Inspect &amp; Summon Your Champion</div>
              <div style="font-size:12px;color:var(--cream);margin-top:3px;line-height:1.4;">Each player commands 17 Greek legends. Tap any card in your hand to preview its portrait and attacks, then tap Confirm Card.</div>
            </div>
          </div>
          <div class="codex-card">
            <div class="codex-step-num">2</div>
            <div>
              <div style="font-size:13.5px;font-weight:800;color:var(--gold-highlight);">Clash in Turn-Based Duels</div>
              <div style="font-size:12px;color:var(--cream);margin-top:3px;line-height:1.4;">Active champions take turns striking with one of their signature attacks or special powers. Tap either active card anytime to inspect it.</div>
            </div>
          </div>
          <div class="codex-card">
            <div class="codex-step-num">3</div>
            <div>
              <div style="font-size:13.5px;font-weight:800;color:var(--gold-highlight);">Outlast the Enemy Deck</div>
              <div style="font-size:12px;color:var(--cream);margin-top:3px;line-height:1.4;">When a card's HP hits 0, it enters the Graveyard and its owner summons a replacement. Defeat all opposing cards to win!</div>
            </div>
          </div>
        `;
      } else if (state.codexTab === 1) {
        tabBody = powers
          .map(
            (p) => `
          <div class="codex-card" style="align-items:center;">
            <img class="codex-power-thumb" src="${p.image}" alt="${p.name}" />
            <div style="flex:1;">
              <div style="display:flex;align-items:center;gap:7px;">
                <span style="font-size:13.5px;font-weight:800;color:var(--gold-highlight);">${p.name}</span>
                <span style="font-size:10px;font-weight:800;padding:2px 6px;border-radius:6px;border:1px solid ${p.color};color:${p.color};">${p.badge}</span>
              </div>
              <div style="font-size:12px;color:var(--cream);margin-top:4px;line-height:1.35;">${p.desc}</div>
            </div>
          </div>
        `
          )
          .join('');
      } else {
        tabBody = `
          <div class="codex-card">
            <div class="codex-step-num">⚔</div>
            <div>
              <div style="font-size:13.5px;font-weight:800;color:var(--gold-highlight);">Solo Odyssey (Play vs AI)</div>
              <div style="font-size:12px;color:var(--cream);margin-top:3px;line-height:1.4;">Battle across Mortal (Easy), Hero (Normal), or Olympian (Hard) AI that calculates knockouts, reflect counters, and revives.</div>
            </div>
          </div>
          <div class="codex-card">
            <div class="codex-step-num">🛡</div>
            <div>
              <div style="font-size:13.5px;font-weight:800;color:var(--gold-highlight);">2-Player Pass &amp; Play</div>
              <div style="font-size:12px;color:var(--cream);margin-top:3px;line-height:1.4;">Duel a friend on one iPhone! Hands stay shielded between turns so neither player sees the other's remaining champions.</div>
            </div>
          </div>
          <div class="codex-card">
            <div class="codex-step-num">🏛</div>
            <div>
              <div style="font-size:13.5px;font-weight:800;color:var(--gold-highlight);">Pantheon Museum</div>
              <div style="font-size:12px;color:var(--cream);margin-top:3px;line-height:1.4;">Browse all 17 cards in high resolution and read the Greek mythology behind every god, hero, and monster.</div>
            </div>
          </div>
        `;
      }

      modals.push(`
        <div class="modal-backdrop" onclick="" data-action="close-help">
          <div class="modal-card">
            <div class="modal-header">
              <div>
                <div class="modal-title">❖ OLYMPUS BATTLE CODEX ❖</div>
                <div class="modal-sub">Master the rules, divine powers &amp; tactics</div>
              </div>
              <button type="button" class="close-circle" data-action="close-help">✕</button>
            </div>
            <div class="seg-tabs">
              <button type="button" class="seg-tab ${state.codexTab === 0 ? 'active' : ''}" data-action="codex-tab" data-tab="0">⚔ Basics</button>
              <button type="button" class="seg-tab ${state.codexTab === 1 ? 'active' : ''}" data-action="codex-tab" data-tab="1">⚡ Powers</button>
              <button type="button" class="seg-tab ${state.codexTab === 2 ? 'active' : ''}" data-action="codex-tab" data-tab="2">🏛 Modes</button>
            </div>
            <div class="modal-scroll">${tabBody}</div>
            <div class="btn-row">
              ${
                state.codexTab > 0
                  ? `<button type="button" class="btn-outline" data-action="codex-tab" data-tab="${state.codexTab - 1}">◀ Prev</button>`
                  : ''
              }
              ${
                state.codexTab < 2
                  ? `<button type="button" class="btn-gold" data-action="codex-tab" data-tab="${state.codexTab + 1}">Next ▶</button>`
                  : `<button type="button" class="btn-gold" data-action="close-help">Got It! ⚔</button>`
              }
            </div>
          </div>
        </div>
      `);
    }

    // 5. Settings Modal
    if (state.showSettings) {
      modals.push(`
        <div class="modal-backdrop" onclick="" data-action="close-settings">
          <div class="modal-card">
            <div class="modal-header">
              <div class="modal-title">❖ SETTINGS ❖</div>
              <button type="button" class="close-circle" data-action="close-settings">✕</button>
            </div>
            <div class="toggle-row">
              <div>
                <div style="font-size:13.5px;font-weight:700;">Music</div>
                <div style="font-size:11px;color:var(--muted-gold);">Ancient Greek lyre &amp; battle soundtrack</div>
              </div>
              <button type="button" class="switch-btn ${state.musicEnabled ? 'on' : ''}" data-action="toggle-music"><span class="switch-knob"></span></button>
            </div>
            <div class="toggle-row">
              <div>
                <div style="font-size:13.5px;font-weight:700;">Sound Effects</div>
                <div style="font-size:11px;color:var(--muted-gold);">Card taps, wheel spins, attacks &amp; powers</div>
              </div>
              <button type="button" class="switch-btn ${state.soundEnabled ? 'on' : ''}" data-action="toggle-sound"><span class="switch-knob"></span></button>
            </div>
            <div class="toggle-row">
              <div>
                <div style="font-size:13.5px;font-weight:700;">Vibrations / Haptics</div>
                <div style="font-size:11px;color:var(--muted-gold);">Taptic tap feedback (iPhone iOS 18+) &amp; combat vibration</div>
              </div>
              <button type="button" class="switch-btn ${state.vibrationEnabled ? 'on' : ''}" data-action="toggle-vibe"><span class="switch-knob"></span></button>
            </div>
            <button type="button" class="btn-outline" style="flex:0 0 auto;" data-action="settings-to-feedback">✉ Send Feedback or Report Bug</button>
            <button type="button" class="btn-gold" style="flex:0 0 auto;" data-action="close-settings">Done</button>
          </div>
        </div>
      `);
    }

    // 6. Messenger of Hermes Feedback Modal
    if (state.showFeedback) {
      const topics = ['💡 Feature Idea', '🐞 Bug Report', '⚖ Card Balance', '💬 General'];
      modals.push(`
        <div class="modal-backdrop" onclick="" data-action="close-feedback">
          <div class="modal-card">
            <div class="modal-header">
              <div>
                <div class="modal-title">❖ MESSENGER OF HERMES ❖</div>
                <div class="modal-sub">Send feedback, ideas, or bug reports</div>
              </div>
              <button type="button" class="close-circle" data-action="close-feedback">✕</button>
            </div>
            <div class="modal-scroll">
              <div class="stars-row">
                ${[1, 2, 3, 4, 5]
                  .map(
                    (s) =>
                      `<button type="button" class="star-btn ${s <= state.feedbackRating ? 'lit' : ''}" data-action="set-star" data-star="${s}">★</button>`
                  )
                  .join('')}
              </div>
              <div class="topic-grid">
                ${topics
                  .map(
                    (t, idx) =>
                      `<button type="button" class="topic-chip ${state.feedbackCategory === idx ? 'selected' : ''}" data-action="set-topic" data-idx="${idx}">${t}</button>`
                  )
                  .join('')}
              </div>
              <textarea
                id="feedback-input"
                class="feedback-textarea"
                rows="3"
                placeholder="Share your thoughts on Olympus Odyssey..."
              >${esc(state.feedbackMessage)}</textarea>
            </div>
            <button type="button" class="btn-gold" style="flex:0 0 auto;" data-action="send-email-feedback">✉ SEND REPORT VIA EMAIL</button>
            <div class="btn-row">
              <button type="button" class="btn-outline" data-action="copy-feedback">📋 Copy Email &amp; Text</button>
              <button type="button" class="btn-outline" data-action="close-feedback">Cancel</button>
            </div>
          </div>
        </div>
      `);
    }

    // 7. Exit Match Confirm
    if (state.showExitConfirm) {
      modals.push(`
        <div class="modal-backdrop" onclick="" data-action="cancel-exit">
          <div class="modal-card">
            <div class="modal-title">Retreat from Arena?</div>
            <div style="font-size:13px;color:var(--cream);">Your current match progress will be lost.</div>
            <div class="btn-row">
              <button type="button" class="btn-outline" data-action="cancel-exit">Stay</button>
              <button type="button" class="btn-gold" style="background:#b71c1c;color:#fff;" data-action="confirm-exit">Leave Match</button>
            </div>
          </div>
        </div>
      `);
    }

    // 8. iPhone Add to Home Screen Guide
    if (state.showInstallGuide) {
      const stepOffset = isInAppBrowser ? 1 : 0;
      modals.push(`
        <div class="modal-backdrop" onclick="" data-action="close-install">
          <div class="modal-card">
            <div class="modal-header">
              <div>
                <div class="modal-title">📲 Install on iPhone</div>
                <div class="modal-sub">Play full-screen &amp; offline like a native iOS app</div>
              </div>
              <button type="button" class="close-circle" data-action="close-install">✕</button>
            </div>
            ${
              isInAppBrowser
                ? `<div class="codex-card">
              <div class="codex-step-num">1</div>
              <div style="font-size:12.5px;line-height:1.45;">
                You are in an in-app browser &mdash; tap <strong>•••</strong> (at the top or bottom) and choose <strong>Open in external browser</strong> (or <strong>Open in browser</strong>).
              </div>
            </div>`
                : ''
            }
            <div class="codex-card">
              <div class="codex-step-num">${1 + stepOffset}</div>
              <div style="font-size:12.5px;line-height:1.45;">
                In your browser (<strong>Safari</strong>, <strong>Chrome</strong>, etc.), tap the <strong>Share</strong> button <span style="color:var(--gold-highlight);font-weight:800;">[⬆]</span> in the top or bottom bar (or inside <strong>•••</strong> / <strong>≡</strong>).
              </div>
            </div>
            <div class="codex-card">
              <div class="codex-step-num">${2 + stepOffset}</div>
              <div style="font-size:12.5px;line-height:1.45;">
                Scroll down and tap <strong>"Add to Home Screen"</strong>, then tap <strong>Add</strong>.
              </div>
            </div>
            <div style="font-size:11.5px;color:var(--muted-gold);text-align:center;">
              Olympus Odyssey will appear on your iPhone Home Screen with its gold icon and run full-screen offline!
            </div>
            <button type="button" class="btn-gold" data-action="close-install">Got It!</button>
          </div>
        </div>
      `);
    }

    return modals.join('');
  }

  function render() {
    const root = document.getElementById('app');
    if (!root) return;

    let screenHtml = '';

    if (state.gameState === 'PRE_GAME') {
      screenHtml = `
        <div class="screen-bg title-bg"></div>
        <div class="title-vignette"></div>
        ${
          !isStandalone
            ? `<button type="button" class="ios-install-pill" data-action="open-install">📲 Add to iPhone</button>`
            : ''
        }
        <div class="screen-layer">
          <div class="menu-container">
            <div class="section-divider">❖ ENTER THE ARENA ❖</div>
            <div class="mode-grid">
              <button type="button" class="mode-card mode-ai" data-action="open-ai">
                <div class="mode-icon">⚔️</div>
                <div class="mode-title">PLAY VS AI</div>
                <div class="mode-sub">Solo Odyssey</div>
              </button>
              <button type="button" class="mode-card mode-pvp" data-action="start-pvp">
                <div class="mode-icon">🛡️</div>
                <div class="mode-title">PLAY VS HUMAN</div>
                <div class="mode-sub">2-Player Duel</div>
              </button>
            </div>
            <button type="button" class="museum-banner" data-action="open-museum">
              <div class="museum-banner-left">
                <span style="font-size:20px;">🏛️</span>
                <div>
                  <div class="museum-banner-title">PANTHEON MUSEUM</div>
                  <div class="museum-banner-sub">Explore All 17 Mythic Cards &amp; Legends</div>
                </div>
              </div>
              <span style="color:var(--gold-highlight);font-size:20px;font-weight:800;">›</span>
            </button>
            <div class="utility-bar">
              <button type="button" class="utility-btn" data-action="open-help">How to Play</button>
              <div class="utility-divider"></div>
              <button type="button" class="utility-btn" data-action="open-settings">Settings</button>
              <div class="utility-divider"></div>
              <button type="button" class="utility-btn" data-action="open-feedback">Feedback</button>
            </div>
          </div>
        </div>
      `;
    } else if (state.gameState === 'DIFFICULTY_SELECTION') {
      screenHtml = `
        <div class="screen-bg title-bg"></div>
        <div class="title-vignette"></div>
        <div class="screen-layer">
          <div class="menu-container">
            <div class="section-divider">❖ SELECT AI DIFFICULTY ❖</div>
            <div class="diff-list">
              <button type="button" class="diff-card" data-action="pick-diff" data-diff="EASY">
                <div>
                  <div class="diff-tier">EASY • Mortal</div>
                  <div class="diff-desc">Relaxed duel — unpredictable strikes</div>
                </div>
                <span style="color:var(--gold-highlight);font-size:18px;">›</span>
              </button>
              <button type="button" class="diff-card" data-action="pick-diff" data-diff="NORMAL">
                <div>
                  <div class="diff-tier">NORMAL • Hero</div>
                  <div class="diff-desc">Balanced tactical challenge</div>
                </div>
                <span style="color:var(--gold-highlight);font-size:18px;">›</span>
              </button>
              <button type="button" class="diff-card" data-action="pick-diff" data-diff="HARD">
                <div>
                  <div class="diff-tier">HARD • Olympian</div>
                  <div class="diff-desc">Calculates counters, armor &amp; revives</div>
                </div>
                <span style="color:var(--gold-highlight);font-size:18px;">›</span>
              </button>
            </div>
            <button type="button" class="btn-outline" style="flex:0 0 auto;" data-action="back-menu">← Back to Main Menu</button>
          </div>
        </div>
      `;
    } else if (state.gameState === 'MUSEUM') {
      const selected =
        state.museumIndex != null ? window.CARD_TEMPLATES[state.museumIndex] : null;
      const navLabel = selected ? '← All Cards' : '← Menu';

      let museumBody = '';
      if (selected) {
        const idx = state.museumIndex;
        const total = window.CARD_TEMPLATES.length;
        const atkText = selected.attacks.map((a) => window.formatAttackLabel(a)).join('  •  ');
        const abilityBadge = selected.passive
          ? selected.passive.badge
          : selected.special
            ? selected.special.badge
            : null;

        museumBody = `
          <div class="museum-detail">
            <img class="museum-detail-card" src="${esc(selected.image)}" alt="${esc(selected.name)}" />
            <div style="text-align:center;">
              <div style="font-size:20px;font-weight:900;color:var(--gold-highlight);">${esc(selected.name)}</div>
              <div style="font-size:12.5px;color:var(--muted-gold);font-style:italic;margin-top:2px;">${esc(selected.title)}</div>
            </div>
            <div style="display:flex;flex-wrap:wrap;justify-content:center;gap:6px;">
              <span class="ability-pill">Max HP: ${selected.maxHp}</span>
              <span class="ability-pill">${esc(atkText)}</span>
              ${abilityBadge ? `<span class="ability-pill">${esc(abilityBadge)}</span>` : ''}
            </div>
            <div style="font-size:13.5px;line-height:1.58;color:var(--cream);background:rgba(12,9,6,0.65);padding:12px;border-radius:12px;border:1px solid rgba(212,175,55,0.22);">
              ${esc(selected.lore)}
            </div>
            <div class="btn-row">
              <button type="button" class="btn-outline" data-action="museum-card" data-idx="${(idx - 1 + total) % total}">◀ Prev</button>
              <button type="button" class="btn-gold" data-action="museum-card" data-idx="${(idx + 1) % total}">Next ▶</button>
            </div>
          </div>
        `;
      } else {
        museumBody = `
          <div class="museum-grid">
            ${window.CARD_TEMPLATES.map(
              (c, idx) => `
              <button type="button" class="museum-item" data-action="museum-card" data-idx="${idx}">
                <img src="${esc(c.image)}" alt="${esc(c.name)}" loading="lazy" />
                <div class="museum-item-name">${esc(c.name)}</div>
              </button>
            `
            ).join('')}
          </div>
        `;
      }

      screenHtml = `
        <div class="screen-bg arena-bg"></div>
        <div class="arena-scrim museum-scrim"></div>
        <div class="screen-layer">
          <div class="arena-hud">
            <div class="hud-top-row">
              <button type="button" class="hud-pill-btn" data-action="museum-back">${navLabel}</button>
              <div class="hud-phase-badge">${renderPhaseBadge()}</div>
              <button type="button" class="hud-pill-btn" data-action="open-settings">⚙</button>
            </div>
            <div class="hud-banner">${esc(state.gameMessage)}</div>
          </div>
          <div class="museum-scroll">${museumBody}</div>
        </div>
      `;
    } else if (state.gameState === 'GAME_OVER') {
      screenHtml = `
        <div class="screen-bg arena-bg"></div>
        <div class="arena-scrim museum-scrim"></div>
        <div class="screen-layer" style="justify-content:center;align-items:center;">
          <div class="modal-card" style="text-align:center;align-items:center;">
            <div style="font-size:38px;">🏆</div>
            <div class="modal-title" style="font-size:20px;">
              ${state.winnerName === 'No one' ? 'OLYMPIC DRAW!' : `${esc(state.winnerName).toUpperCase()} TRIUMPHS!`}
            </div>
            <div style="font-size:13.5px;color:var(--cream);line-height:1.45;">${esc(state.gameMessage)}</div>
            <button type="button" class="btn-gold" style="width:100%;" data-action="back-menu">⚔ PLAY AGAIN</button>
            <button type="button" class="btn-outline" style="width:100%;" data-action="share-victory">📤 SHARE VICTORY</button>
          </div>
        </div>
      `;
    } else {
      // Active Match Screen
      screenHtml = `
        <div class="screen-bg arena-bg"></div>
        <div class="arena-scrim"></div>
        <div class="screen-layer">
          <div class="arena-hud">
            <div class="hud-top-row">
              <button type="button" class="hud-pill-btn" data-action="ask-retreat">← Retreat</button>
              <div class="hud-phase-badge">${renderPhaseBadge()}</div>
              <button type="button" class="hud-pill-btn" data-action="open-settings">⚙</button>
            </div>
            <div class="hud-banner">${esc(state.gameMessage)}</div>
          </div>
          <div class="arena-board">
            ${renderPlayerZone('P1')}
            ${renderPlayerZone('P2')}
          </div>
        </div>
      `;
    }

    const toastHtml = state.toastText
      ? `<div class="toast-banner">${esc(state.toastText)}</div>`
      : '';

    root.querySelectorAll('.hand-strip[data-strip-id]').forEach((strip) => {
      const id = strip.getAttribute('data-strip-id');
      if (id) stripScrollOffsets[id] = strip.scrollLeft;
    });

    root.innerHTML = screenHtml + renderModals() + toastHtml;

    root.querySelectorAll('.hand-strip[data-strip-id]').forEach((strip) => {
      const id = strip.getAttribute('data-strip-id');
      if (id && stripScrollOffsets[id] != null) {
        strip.scrollLeft = stripScrollOffsets[id];
      }
    });

    if (window.GameAudio.shouldUseIosSwitchOverlay && window.GameAudio.shouldUseIosSwitchOverlay()) {
      root.querySelectorAll('button[data-action]').forEach((btn) => {
        const act = btn.getAttribute('data-action');
        if (
          act === 'stop-wheel' ||
          act === 'scroll-strip' ||
          act === 'send-email-feedback' ||
          act === 'copy-feedback' ||
          act === 'share-victory'
        ) {
          return;
        }
        const lbl = document.createElement('label');
        lbl.htmlFor = 'ios-haptic-switch';
        lbl.className = 'ios-haptic-overlay';
        lbl.setAttribute('aria-hidden', 'true');
        btn.appendChild(lbl);
      });
    }

    if (state.isRollingMultiHit) {
      drawWheelCanvas();
    }

    const textarea = document.getElementById('feedback-input');
    if (textarea) {
      textarea.addEventListener('input', (e) => {
        state.feedbackMessage = e.target.value;
      });
    }
  }

  function buildFeedbackPayload() {
    const cleanTopics = ['Feature Idea', 'Bug Report', 'Card Balance', 'General Feedback'];
    const stars = '★'.repeat(state.feedbackRating) + '☆'.repeat(5 - state.feedbackRating);
    const cat = cleanTopics[state.feedbackCategory] || 'General Feedback';
    const subject = `[Olympus Odyssey Web/iOS] ${cat} (${stars})`;
    const rawMsg = (state.feedbackMessage || '').trim() || '(No written message attached)';
    const lines = [
      `Rating: ${stars} (${state.feedbackRating}/5)`,
      `Category: ${cat}`,
      '',
      'Feedback:',
      ...rawMsg.split(/\r?\n/),
      '',
      '--- Diagnostics ---',
      `Platform: Web / PWA (${navigator.platform || 'Mobile'})`
    ];
    const body = lines.join('\n');
    // RFC 6068 requires CRLF (\r\n -> %0D%0A) for mailto: line breaks on iOS Safari / Apple Mail,
    // and a space on blank lines prevents HTML-backed mobile mail composers from collapsing paragraphs.
    const mailtoBody = lines.map((line) => (line === '' ? ' ' : line)).join('\r\n');
    return { subject, body, mailtoBody };
  }

  function resolveActionElement(event) {
    const rawTarget = event.target;
    const targetEl =
      rawTarget instanceof Element ? rawTarget : rawTarget && rawTarget.parentElement;
    if (!targetEl) return null;
    const el = targetEl.closest('[data-action]');
    if (!el) return null;
    // Backdrop close should only trigger when tapping outside .modal-card directly on the backdrop
    if (el.classList.contains('modal-backdrop') && targetEl !== el) {
      return null;
    }
    return el;
  }

  function dispatchAction(el) {
    const action = el.getAttribute('data-action');
    if (!action) return;

    switch (action) {
      case 'open-ai':
        window.GameAudio.playSfx('tap');
        state.gameState = 'DIFFICULTY_SELECTION';
        render();
        break;
      case 'pick-diff':
        window.GameAudio.playSfx('tap');
        startNewMatch('AI', el.getAttribute('data-diff') || 'NORMAL');
        break;
      case 'start-pvp':
        window.GameAudio.playSfx('tap');
        startNewMatch('PVP');
        break;
      case 'back-menu':
        window.GameAudio.playSfx('tap');
        resetToMainMenu();
        break;
      case 'open-museum':
        window.GameAudio.playSfx('tap');
        state.gameState = 'MUSEUM';
        state.museumIndex = null;
        state.gameMessage = 'Pantheon Museum — Tap a Card to Read Its Legend';
        syncAudioTrack();
        render();
        break;
      case 'museum-card': {
        window.GameAudio.playSfx('tap');
        const idx = Number(el.getAttribute('data-idx'));
        const card = window.CARD_TEMPLATES[idx];
        state.museumIndex = idx;
        state.gameMessage = card ? `${card.name} — ${card.title}` : 'Pantheon Museum';
        render();
        break;
      }
      case 'museum-back':
        window.GameAudio.playSfx('tap');
        if (state.museumIndex != null) {
          state.museumIndex = null;
          state.gameMessage = 'Pantheon Museum — Tap a Card to Read Its Legend';
          render();
        } else {
          resetToMainMenu();
        }
        break;
      case 'reveal-hand':
        window.GameAudio.playSfx('tap');
        state.isHandRevealedInPvp = true;
        render();
        break;
      case 'scroll-strip': {
        window.GameAudio.playSfx('tap');
        const dir = Number(el.getAttribute('data-dir')) || 1;
        const row = el.closest('.hand-strip-row');
        const strip = row ? row.querySelector('.hand-strip') : null;
        if (strip) {
          const step = Math.max(180, Math.round(strip.clientWidth * 0.68));
          strip.scrollBy({ left: dir * step, behavior: 'smooth' });
        }
        break;
      }
      case 'preview-hand':
        window.GameAudio.playSfx('tap');
        state.pendingSelection = {
          player: el.getAttribute('data-player'),
          index: Number(el.getAttribute('data-idx'))
        };
        render();
        break;
      case 'cancel-preview':
        window.GameAudio.playSfx('tap');
        state.pendingSelection = null;
        render();
        break;
      case 'confirm-preview':
        if (state.pendingSelection) {
          const { player, index } = state.pendingSelection;
          state.pendingSelection = null;
          deployCardFromHand(player, index);
        }
        break;
      case 'inspect-active':
        window.GameAudio.playSfx('tap');
        state.inspectedPlayer = el.getAttribute('data-player');
        render();
        break;
      case 'close-inspect':
        window.GameAudio.playSfx('tap');
        state.inspectedPlayer = null;
        render();
        break;
      case 'attack': {
        const activeCard = state.currentTurn === 'P1' ? state.p1Card : state.p2Card;
        const atk = activeCard?.attacks[Number(el.getAttribute('data-idx'))];
        if (atk) performAttack(atk);
        break;
      }
      case 'stop-wheel': {
        const activeCard = state.currentTurn === 'P1' ? state.p1Card : state.p2Card;
        const atk = activeCard?.attacks.find((a) => a.multiHit);
        if (atk) stopHumanWheelSpin(atk);
        break;
      }
      case 'use-freeze':
        activateFreeze();
        break;
      case 'open-revive':
        window.GameAudio.playSfx('tap');
        state.showRevive = true;
        render();
        break;
      case 'close-revive':
        window.GameAudio.playSfx('tap');
        state.showRevive = false;
        render();
        break;
      case 'pick-revive':
        reviveFromGraveyard(Number(el.getAttribute('data-idx')));
        break;
      case 'ask-retreat':
        window.GameAudio.playSfx('tap');
        state.showExitConfirm = true;
        render();
        break;
      case 'cancel-exit':
        window.GameAudio.playSfx('tap');
        state.showExitConfirm = false;
        render();
        break;
      case 'confirm-exit':
        window.GameAudio.playSfx('tap');
        resetToMainMenu();
        break;
      case 'open-help':
        window.GameAudio.playSfx('tap');
        state.codexTab = 0;
        state.showHelp = true;
        render();
        break;
      case 'close-help':
        window.GameAudio.playSfx('tap');
        state.showHelp = false;
        render();
        break;
      case 'codex-tab':
        window.GameAudio.playSfx('tap');
        state.codexTab = Number(el.getAttribute('data-tab'));
        render();
        break;
      case 'open-settings':
        window.GameAudio.playSfx('tap');
        state.showSettings = true;
        render();
        break;
      case 'close-settings':
        window.GameAudio.playSfx('tap');
        state.showSettings = false;
        render();
        break;
      case 'toggle-music':
        state.musicEnabled = !state.musicEnabled;
        window.GameAudio.setMusicEnabled(state.musicEnabled);
        window.GameAudio.playSfx('tap');
        savePrefs();
        render();
        break;
      case 'toggle-sound':
        state.soundEnabled = !state.soundEnabled;
        window.GameAudio.setSoundEnabled(state.soundEnabled);
        if (state.soundEnabled) window.GameAudio.playSfx('tap');
        savePrefs();
        render();
        break;
      case 'toggle-vibe':
        state.vibrationEnabled = !state.vibrationEnabled;
        window.GameAudio.setVibrationEnabled(state.vibrationEnabled);
        window.GameAudio.playSfx('tap');
        savePrefs();
        render();
        break;
      case 'settings-to-feedback':
        window.GameAudio.playSfx('tap');
        state.showSettings = false;
        state.showFeedback = true;
        render();
        break;
      case 'open-feedback':
        window.GameAudio.playSfx('tap');
        state.showFeedback = true;
        render();
        break;
      case 'close-feedback':
        window.GameAudio.playSfx('tap');
        state.showFeedback = false;
        render();
        break;
      case 'set-star':
        window.GameAudio.playSfx('tap');
        state.feedbackRating = Number(el.getAttribute('data-star'));
        render();
        break;
      case 'set-topic':
        window.GameAudio.playSfx('tap');
        state.feedbackCategory = Number(el.getAttribute('data-idx'));
        render();
        break;
      case 'send-email-feedback': {
        window.GameAudio.playSfx('tap');
        const { subject, mailtoBody } = buildFeedbackPayload();
        const mailtoUrl =
          `mailto:${FEEDBACK_EMAIL}?subject=${encodeURIComponent(subject)}` +
          `&body=${encodeURIComponent(mailtoBody)}`;
        if (typeof window.__interceptMailto === 'function') {
          window.__interceptMailto(mailtoUrl);
        } else {
          window.location.href = mailtoUrl;
        }
        state.showFeedback = false;
        render();
        break;
      }
      case 'copy-feedback': {
        window.GameAudio.playSfx('tap');
        const { subject, body } = buildFeedbackPayload();
        const clip = `To: ${FEEDBACK_EMAIL}\nSubject: ${subject}\n\n${body}`;
        if (navigator.clipboard?.writeText) {
          navigator.clipboard.writeText(clip).then(() => {
            showToast('Copied feedback & developer email!');
          });
        } else {
          showToast(`Email: ${FEEDBACK_EMAIL}`);
        }
        break;
      }
      case 'open-install':
        window.GameAudio.playSfx('tap');
        state.showInstallGuide = true;
        render();
        break;
      case 'close-install':
        window.GameAudio.playSfx('tap');
        state.showInstallGuide = false;
        render();
        break;
      case 'share-victory': {
        window.GameAudio.playSfx('tap');
        const shareText = `I just won Olympus Odyssey as ${state.winnerName}! Champion of the Gods! ⚡ #OlympusOdyssey`;
        if (navigator.share) {
          navigator
            .share({
              title: 'Olympus Odyssey',
              text: shareText,
              url: window.location.href
            })
            .catch(() => {});
        } else if (navigator.clipboard?.writeText) {
          navigator.clipboard.writeText(`${shareText} ${window.location.href}`);
          showToast('Victory message copied to clipboard!');
        }
        break;
      }
    }
  }

  const appRoot = document.getElementById('app');
  if (appRoot) {
    let stripDrag = null;
    let suppressStripClickUntil = 0;

    // Desktop mouse wheel -> horizontal scroll inside .hand-strip
    appRoot.addEventListener(
      'wheel',
      (e) => {
        const target = e.target instanceof Element ? e.target : e.target?.parentElement;
        const strip = target ? target.closest('.hand-strip') : null;
        if (!strip || strip.scrollWidth <= strip.clientWidth) return;
        if (Math.abs(e.deltaY) > Math.abs(e.deltaX)) {
          e.preventDefault();
          const deltaPx =
            e.deltaMode === 1
              ? e.deltaY * 28
              : e.deltaMode === 2
                ? e.deltaY * strip.clientWidth
                : e.deltaY;
          strip.scrollLeft += deltaPx;
        }
      },
      { passive: false }
    );

    // Prevent native ghost image/button drag when panning .hand-strip with a mouse
    appRoot.addEventListener('dragstart', (e) => {
      const target = e.target instanceof Element ? e.target : e.target?.parentElement;
      if (target && target.closest('.hand-strip')) {
        e.preventDefault();
      }
    });

    // Zero-latency reflex stop for Koalemos Wheel of Fate + desktop mouse drag-to-scroll setup
    appRoot.addEventListener('pointerdown', (e) => {
      const el = resolveActionElement(e);
      if (el && el.getAttribute('data-action') === 'stop-wheel') {
        e.preventDefault();
        dispatchAction(el);
        return;
      }
      if (e.pointerType === 'mouse' && e.button === 0) {
        const target = e.target instanceof Element ? e.target : e.target?.parentElement;
        const strip = target ? target.closest('.hand-strip') : null;
        if (strip && strip.scrollWidth > strip.clientWidth) {
          stripDrag = {
            strip,
            pointerId: e.pointerId,
            startX: e.clientX,
            startScrollLeft: strip.scrollLeft,
            moved: false
          };
        }
      }
    });

    window.addEventListener('pointermove', (e) => {
      if (!stripDrag || e.pointerId !== stripDrag.pointerId) return;
      const dx = e.clientX - stripDrag.startX;
      if (!stripDrag.moved && Math.abs(dx) > 6) {
        stripDrag.moved = true;
        stripDrag.strip.classList.add('dragging');
        try {
          stripDrag.strip.setPointerCapture(e.pointerId);
        } catch (_) {}
      }
      if (stripDrag.moved) {
        e.preventDefault();
        stripDrag.strip.scrollLeft = stripDrag.startScrollLeft - dx;
      }
    });

    const endStripDrag = (e) => {
      if (!stripDrag || e.pointerId !== stripDrag.pointerId) return;
      const wasMoved = stripDrag.moved;
      stripDrag.strip.classList.remove('dragging');
      try {
        if (stripDrag.strip.hasPointerCapture(e.pointerId)) {
          stripDrag.strip.releasePointerCapture(e.pointerId);
        }
      } catch (_) {}
      stripDrag = null;
      if (wasMoved) {
        suppressStripClickUntil = performance.now() + 120;
      }
    };
    window.addEventListener('pointerup', endStripDrag);
    window.addEventListener('pointercancel', endStripDrag);

    // Primary delegated click handler on #app
    appRoot.addEventListener('click', (e) => {
      if (performance.now() < suppressStripClickUntil) {
        e.preventDefault();
        e.stopPropagation();
        return;
      }
      const el = resolveActionElement(e);
      if (!el) return;
      // If tap landed on an iOS haptic <label> overlay, let the click finish dispatching
      // so WebKit activates #ios-haptic-switch (Taptic Engine) before render() updates #app.
      if (
        e.target instanceof Element &&
        e.target.classList.contains('ios-haptic-overlay')
      ) {
        queueMicrotask(() => dispatchAction(el));
      } else {
        dispatchAction(el);
      }
    });
  }

  function syncIosViewportMetrics() {
    const isIosDevice =
      Boolean(window.GameAudio && window.GameAudio.isIosTouch) ||
      /iP(hone|ad|od)/i.test(navigator.userAgent || '') ||
      (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);
    if (!isIosDevice) return;

    const standalone =
      (window.matchMedia && window.matchMedia('(display-mode: standalone)').matches) ||
      window.navigator.standalone === true;
    const isPortrait = window.innerHeight >= window.innerWidth;

    let fallbackPx = 0;
    if (standalone && isPortrait) {
      const probe = document.getElementById('ios-haptic-switch');
      const reportedSafeTop = probe
        ? parseFloat(window.getComputedStyle(probe).paddingTop) || 0
        : 0;
      const screenH = Math.max(window.screen?.height || 0, window.screen?.width || 0);
      // On iOS 26/27 standalone PWAs, the viewport spans behind the status bar even if env(safe-area-inset-top) reports 0px.
      const coversFullScreen = screenH > 0 && Math.abs(screenH - window.innerHeight) <= 20;
      if (reportedSafeTop < 20 && coversFullScreen) {
        fallbackPx = screenH >= 800 ? 59 : 22;
      }
    }
    document.documentElement.style.setProperty('--ios-top-fallback', `${fallbackPx}px`);
  }

  syncIosViewportMetrics();
  window.addEventListener('resize', syncIosViewportMetrics);
  window.addEventListener('orientationchange', () => {
    setTimeout(syncIosViewportMetrics, 80);
  });

  render();
})();
