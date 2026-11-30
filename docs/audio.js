// Procedural Ancient Greek Lyre & Combat SFX Synthesizer (Web Audio API)
// Hardened for iPhone Safari & iOS Home Screen PWA, including full recovery after
// long app switches, lock-screen sleep, and AVAudioSession interruptions.

// Build a canonical 16-byte PCM silent WAV (40ms @ 8kHz mono) to promote iOS AVAudioSession to Playback
function createSilentWavDataUri() {
  const sampleRate = 8000;
  const numSamples = 320;
  const dataBytes = numSamples * 2;
  const buf = new ArrayBuffer(44 + dataBytes);
  const view = new DataView(buf);
  const writeAscii = (offset, str) => {
    for (let i = 0; i < str.length; i++) view.setUint8(offset + i, str.charCodeAt(i));
  };
  writeAscii(0, 'RIFF');
  view.setUint32(4, 36 + dataBytes, true);
  writeAscii(8, 'WAVEfmt ');
  view.setUint32(16, 16, true); // 16-byte standard PCM fmt chunk
  view.setUint16(20, 1, true);  // PCM = 1
  view.setUint16(22, 1, true);  // Mono
  view.setUint32(24, sampleRate, true);
  view.setUint32(28, sampleRate * 2, true);
  view.setUint16(32, 2, true);
  view.setUint16(34, 16, true);
  writeAscii(36, 'data');
  view.setUint32(40, dataBytes, true);

  let binary = '';
  const bytes = new Uint8Array(buf);
  for (let i = 0; i < bytes.length; i++) binary += String.fromCharCode(bytes[i]);
  return 'data:audio/wav;base64,' + btoa(binary);
}

const SILENT_WAV_DATA_URI = createSilentWavDataUri();

class GameAudioEngine {
  constructor() {
    this.ctx = null;
    this.masterGain = null;
    this.compressor = null;
    this.silentAudioEl = null;

    this.musicEnabled = true;
    this.soundEnabled = true;
    this.vibrationEnabled = true;
    this.currentTrack = 'temple'; // 'temple' | 'battle'
    this.isForeground = document.visibilityState !== 'hidden';

    this.loopTimer = null;
    this.loopTrack = null;
    this.stepIndex = 0;

    this.mediaChannelUnlocked = false;
    this.needsSessionReset = false;
    this.needsContextRebuild = false;
    this.lastRebuildMs = 0;
    this.lastStepWallMs = 0;
    this.lastStepCtxTime = null;

    this.supportsNativeVibrate =
      typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function';
    this.isIosTouch =
      !this.supportsNativeVibrate &&
      typeof navigator !== 'undefined' &&
      (/iPhone|iPod|iPad/i.test(navigator.userAgent || '') ||
        (/Macintosh/i.test(navigator.userAgent || '') && navigator.maxTouchPoints > 1));
    this.lastIosSwitchHapticMs = 0;

    this.ensureIosHapticSwitchDom();
    if (document.readyState === 'loading') {
      document.addEventListener('DOMContentLoaded', () => this.ensureIosHapticSwitchDom(), {
        once: true
      });
    }

    const onUserGesture = (e) => {
      if (e && e.isTrusted === false) return;
      this.unlockFromGesture();
    };
    // Strictly bind to media-activating user gestures (touchend, pointerup, click, keydown)
    window.addEventListener('touchend', onUserGesture, { passive: true, capture: true });
    window.addEventListener('pointerup', onUserGesture, { passive: true, capture: true });
    window.addEventListener('click', onUserGesture, { passive: true, capture: true });
    window.addEventListener('keydown', onUserGesture, { passive: true, capture: true });

    document.addEventListener('visibilitychange', () => {
      if (document.visibilityState === 'hidden') {
        this.handleEnterBackground();
      } else {
        this.handleReturnForeground();
      }
    });

    window.addEventListener('pagehide', () => this.handleEnterBackground());
    window.addEventListener('pageshow', () => this.handleReturnForeground());

    window.addEventListener('blur', () => {
      // App switcher, Siri, notification shade, or split-screen interruption
      this.needsSessionReset = true;
      this.needsContextRebuild = true;
    });

    window.addEventListener('focus', () => {
      if (document.visibilityState !== 'hidden') {
        this.handleReturnForeground();
      }
    });
  }

  handleEnterBackground() {
    this.isForeground = false;
    this.mediaChannelUnlocked = false;
    this.needsSessionReset = true;
    this.needsContextRebuild = true;
    this.stopMusicTimer();

    if (this.ctx && this.ctx.state === 'running') {
      try {
        const p = this.ctx.suspend();
        if (p && typeof p.catch === 'function') p.catch(() => {});
      } catch (_) {}
    }
  }

  handleReturnForeground() {
    this.isForeground = true;
    this.needsSessionReset = true;
    this.reapplyIosAudioSession(false);

    // Attempt a non-destructive soft resume first (works immediately on desktop, Android,
    // and brief iOS switches where AVAudioSession was not revoked).
    // Keep needsContextRebuild = true so the first user touch still guarantees a fresh
    // iOS CoreAudio hardware route if another app took audio focus while away.
    const ctx = this.ctx;
    if (!ctx || ctx.state === 'closed' || ctx.state === 'interrupted') {
      this.needsContextRebuild = true;
      return;
    }

    const timeBefore = ctx.currentTime;
    if (ctx.state === 'suspended') {
      try {
        const p = ctx.resume();
        if (p && typeof p.catch === 'function') p.catch(() => {});
      } catch (_) {}
    }

    setTimeout(() => {
      if (!this.isForeground || this.ctx !== ctx) return;
      if (ctx.state === 'running' && ctx.currentTime > timeBefore + 0.02) {
        this.syncMusicLoop(true);
      } else {
        this.needsContextRebuild = true;
      }
    }, 160);
  }

  reapplyIosAudioSession(fromUserGesture) {
    // iOS 17+ Safari/PWA: toggle 'auto' -> 'playback' to re-activate AVAudioSession after app switch
    try {
      if (navigator.audioSession) {
        if (this.needsSessionReset && navigator.audioSession.type === 'playback') {
          navigator.audioSession.type = 'auto';
        }
        navigator.audioSession.type = 'playback';
      }
    } catch (_) {}

    // iOS 15/16 & Standalone PWA: play reusable silent PCM WAV clip inside user gesture
    if (fromUserGesture && (!this.mediaChannelUnlocked || this.needsSessionReset)) {
      try {
        if (!this.silentAudioEl) {
          this.silentAudioEl = new Audio(SILENT_WAV_DATA_URI);
          this.silentAudioEl.setAttribute('playsinline', 'true');
          this.silentAudioEl.preload = 'auto';
          this.silentAudioEl.volume = 0.01;
        }
        this.silentAudioEl.currentTime = 0;
        const p = this.silentAudioEl.play();
        if (p && typeof p.then === 'function') {
          p.then(() => {
            this.mediaChannelUnlocked = true;
            this.needsSessionReset = false;
          }).catch(() => {
            this.mediaChannelUnlocked = false;
          });
        } else {
          this.mediaChannelUnlocked = true;
          this.needsSessionReset = false;
        }
      } catch (_) {
        this.mediaChannelUnlocked = false;
      }
    }
  }

  destroyContext() {
    this.stopMusicTimer();
    const old = this.ctx;
    this.ctx = null;
    this.compressor = null;
    this.masterGain = null;
    this.lastStepCtxTime = null;
    if (old) {
      old.onstatechange = null;
      try {
        if (old.state !== 'closed') {
          const p = old.close();
          if (p && typeof p.catch === 'function') p.catch(() => {});
        }
      } catch (_) {}
    }
  }

  ensureContext() {
    if (this.ctx && this.ctx.state === 'closed') {
      this.destroyContext();
    }
    if (!this.ctx) {
      const AudioCtx = window.AudioContext || window.webkitAudioContext;
      if (!AudioCtx) return null;
      try {
        const ctx = new AudioCtx();
        const compressor = ctx.createDynamicsCompressor();
        compressor.threshold.value = -14;
        compressor.knee.value = 18;
        compressor.ratio.value = 4;
        compressor.attack.value = 0.005;
        compressor.release.value = 0.18;

        const masterGain = ctx.createGain();
        masterGain.gain.value = 0.92;

        compressor.connect(masterGain);
        masterGain.connect(ctx.destination);

        ctx.onstatechange = () => {
          if (this.ctx !== ctx) return;
          if (ctx.state === 'interrupted' || ctx.state === 'closed') {
            this.mediaChannelUnlocked = false;
            this.needsSessionReset = true;
            this.needsContextRebuild = true;
            this.stopMusicTimer();
          } else if (ctx.state === 'running' && this.isForeground) {
            this.syncMusicLoop();
          }
        };

        this.ctx = ctx;
        this.compressor = compressor;
        this.masterGain = masterGain;
        this.lastStepCtxTime = null;
      } catch (_) {
        this.ctx = null;
        return null;
      }
    }
    return this.ctx;
  }

  ensureRunningContext(onReady) {
    const ctx = this.ensureContext();
    if (!ctx) return null;

    if (ctx.state === 'running') {
      if (onReady) onReady(ctx);
      return ctx;
    }

    if (ctx.state === 'suspended' || ctx.state === 'interrupted') {
      try {
        const p = ctx.resume();
        if (p && typeof p.then === 'function') {
          p.then(() => {
            if (this.ctx === ctx && ctx.state === 'running') {
              this.syncMusicLoop();
              if (onReady) onReady(ctx);
            }
          }).catch(() => {
            this.needsContextRebuild = true;
          });
        }
      } catch (_) {
        this.needsContextRebuild = true;
      }
    }
    return ctx;
  }

  unlockFromGesture() {
    this.isForeground = document.visibilityState !== 'hidden';
    this.reapplyIosAudioSession(true);

    const now = Date.now();
    const ctxIsBroken =
      this.ctx && (this.ctx.state === 'interrupted' || this.ctx.state === 'closed');

    // After returning from background or an iOS audio interruption, replace the stale
    // AudioContext with a brand-new instance inside the user gesture (debounced to 400ms
    // so pointerup + touchend + click from a single tap share the same new AudioContext).
    if ((this.needsContextRebuild || ctxIsBroken) && now - this.lastRebuildMs > 400) {
      this.lastRebuildMs = now;
      this.needsContextRebuild = false;
      this.destroyContext();
    }

    const ctx = this.ensureContext();
    if (!ctx) return;

    // Play a 1-frame silent buffer inside the gesture stack to unlock WebKit output
    try {
      const buffer = ctx.createBuffer(1, 1, 22050);
      const source = ctx.createBufferSource();
      source.buffer = buffer;
      source.connect(ctx.destination);
      source.start(0);
    } catch (_) {}

    this.ensureRunningContext(() => {
      this.syncMusicLoop();
    });
  }

  getOutputNode(ctx) {
    return this.compressor || ctx.destination;
  }

  setMusicEnabled(enabled) {
    this.musicEnabled = enabled;
    this.syncMusicLoop();
  }

  setSoundEnabled(enabled) {
    this.soundEnabled = enabled;
  }

  setVibrationEnabled(enabled) {
    this.vibrationEnabled = enabled;
  }

  setTrack(track) {
    if (this.currentTrack !== track) {
      this.currentTrack = track;
      this.stepIndex = 0;
      this.syncMusicLoop(true);
    }
  }

  ensureIosHapticSwitchDom() {
    if (!document.body || document.getElementById('ios-haptic-switch')) return;
    const sw = document.createElement('input');
    sw.id = 'ios-haptic-switch';
    sw.type = 'checkbox';
    sw.setAttribute('switch', '');
    sw.setAttribute('aria-hidden', 'true');
    sw.tabIndex = -1;
    sw.className = 'ios-haptic-hidden';
    sw.addEventListener('click', (e) => e.stopPropagation());
    sw.addEventListener('change', () => {
      this.lastIosSwitchHapticMs = Date.now();
    });

    const lbl = document.createElement('label');
    lbl.id = 'ios-haptic-label';
    lbl.htmlFor = 'ios-haptic-switch';
    lbl.setAttribute('aria-hidden', 'true');
    lbl.className = 'ios-haptic-hidden';

    document.body.appendChild(sw);
    document.body.appendChild(lbl);
  }

  shouldUseIosSwitchOverlay() {
    if (!this.vibrationEnabled || !this.isIosTouch) return false;
    this.ensureIosHapticSwitchDom();
    return true;
  }

  vibrate(pattern) {
    if (!this.vibrationEnabled) return;
    try {
      if (this.supportsNativeVibrate) {
        navigator.vibrate(pattern);
      } else if (this.isIosTouch && Date.now() - this.lastIosSwitchHapticMs > 80) {
        const lbl = document.getElementById('ios-haptic-label');
        if (lbl) lbl.click();
      }
    } catch (_) {}
  }

  stopMusicTimer() {
    if (this.loopTimer) {
      clearInterval(this.loopTimer);
      this.loopTimer = null;
    }
    this.loopTrack = null;
    this.lastStepWallMs = 0;
    this.lastStepCtxTime = null;
  }

  syncMusicLoop(forceRestart = false) {
    if (!this.musicEnabled || !this.isForeground) {
      this.stopMusicTimer();
      return;
    }

    const ctx = this.ensureContext();
    if (!ctx || ctx.state !== 'running') return;

    if (!forceRestart && this.loopTimer && this.loopTrack === this.currentTrack) {
      return;
    }

    this.stopMusicTimer();
    this.loopTrack = this.currentTrack;

    // Temple: warm D-Dorian ancient Greek kithara / lyre arpeggios
    const templeNotes = [
      293.66, 349.23, 440.00, 523.25, 493.88, 440.00, 392.00, 329.63,
      293.66, 392.00, 440.00, 587.33, 523.25, 440.00, 349.23, 329.63
    ];
    // Battle: driving E-Phrygian war lyre & bass pulse
    const battleNotes = [
      329.63, 349.23, 440.00, 493.88, 523.25, 493.88, 440.00, 392.00,
      329.63, 493.88, 587.33, 659.25, 587.33, 523.25, 493.88, 440.00
    ];

    const stepMs = this.currentTrack === 'battle' ? 245 : 410;

    const playStep = () => {
      if (!this.musicEnabled || !this.isForeground) return;
      const c = this.ctx;
      if (!c || c.state !== 'running') {
        this.needsContextRebuild = true;
        return;
      }

      const wallNow = Date.now();
      // Detect OS process freeze / lock-screen sleep gap even if visibilitychange didn't fire
      if (this.lastStepWallMs > 0 && wallNow - this.lastStepWallMs > 2500) {
        this.mediaChannelUnlocked = false;
        this.needsSessionReset = true;
        this.needsContextRebuild = true;
      }
      this.lastStepWallMs = wallNow;

      const now = c.currentTime;
      // Detect wedged WebKit AudioContext where state === 'running' yet currentTime is frozen
      if (this.lastStepCtxTime !== null && Math.abs(now - this.lastStepCtxTime) < 0.001) {
        this.mediaChannelUnlocked = false;
        this.needsSessionReset = true;
        this.needsContextRebuild = true;
        this.stopMusicTimer();
        return;
      }
      this.lastStepCtxTime = now;

      const seq = this.currentTrack === 'battle' ? battleNotes : templeNotes;
      const freq = seq[this.stepIndex % seq.length];

      this.pluckLyre(c, freq, now, this.currentTrack === 'battle' ? 0.22 : 0.18, 0.58);

      if (this.stepIndex % 4 === 0) {
        const droneFreq = this.currentTrack === 'battle' ? 164.81 : 146.83;
        this.pluckLyre(c, droneFreq, now, 0.16, 0.95);
      }
      this.stepIndex++;
    };

    playStep();
    this.loopTimer = setInterval(playStep, stepMs);
  }

  pluckLyre(ctx, freq, startTime, gainLevel, duration) {
    const out = this.getOutputNode(ctx);
    const osc = ctx.createOscillator();
    const osc2 = ctx.createOscillator();
    const filter = ctx.createBiquadFilter();
    const gain = ctx.createGain();

    osc.type = 'triangle';
    osc.frequency.setValueAtTime(freq, startTime);

    osc2.type = 'sawtooth';
    osc2.frequency.setValueAtTime(freq * 2, startTime);

    filter.type = 'lowpass';
    filter.frequency.setValueAtTime(Math.min(7500, freq * 5.0), startTime);
    filter.frequency.exponentialRampToValueAtTime(Math.max(180, freq * 1.5), startTime + duration);

    gain.gain.setValueAtTime(0.0001, startTime);
    gain.gain.linearRampToValueAtTime(gainLevel, startTime + 0.01);
    gain.gain.exponentialRampToValueAtTime(0.0001, startTime + duration);

    const overtoneGain = ctx.createGain();
    overtoneGain.gain.value = 0.22;

    osc.connect(filter);
    osc2.connect(overtoneGain);
    overtoneGain.connect(filter);
    filter.connect(gain);
    gain.connect(out);

    osc.start(startTime);
    osc2.start(startTime);
    osc.stop(startTime + duration + 0.02);
    osc2.stop(startTime + duration + 0.02);
  }

  playSfx(type, pitchRatio = 1.0) {
    if (!this.soundEnabled) return;
    this.reapplyIosAudioSession(false);
    this.ensureRunningContext((ctx) => {
      const now = ctx.currentTime;
      switch (type) {
        case 'tap':
          this.tone(ctx, 680 * pitchRatio, 920 * pitchRatio, 0.065, 0.24, 'triangle', now);
          break;
        case 'deploy':
          this.pluckLyre(ctx, 392, now, 0.30, 0.30);
          this.pluckLyre(ctx, 587.33, now + 0.07, 0.34, 0.38);
          this.vibrate(18);
          break;
        case 'wheelTick':
          this.tone(ctx, 560 * pitchRatio, 760 * pitchRatio, 0.04, 0.22, 'triangle', now);
          this.vibrate(8);
          break;
        case 'hitLight':
          this.tone(ctx, 260, 85, 0.16, 0.36, 'sawtooth', now);
          this.vibrate(28);
          break;
        case 'hitHeavy':
          this.tone(ctx, 210, 52, 0.26, 0.44, 'sawtooth', now);
          this.tone(ctx, 130, 42, 0.30, 0.36, 'square', now + 0.02);
          this.vibrate([35, 30, 55]);
          break;
        case 'freeze':
          this.pluckLyre(ctx, 880, now, 0.28, 0.26);
          this.pluckLyre(ctx, 1174.66, now + 0.06, 0.28, 0.32);
          this.pluckLyre(ctx, 1567.98, now + 0.12, 0.26, 0.36);
          this.vibrate([20, 25, 20]);
          break;
        case 'revive':
          [293.66, 369.99, 440.0, 587.33].forEach((f, idx) => {
            this.pluckLyre(ctx, f, now + idx * 0.075, 0.30, 0.44);
          });
          this.vibrate([25, 30, 40]);
          break;
        case 'victory':
          [392.0, 493.88, 587.33, 783.99].forEach((f, idx) => {
            this.pluckLyre(ctx, f, now + idx * 0.11, 0.36, 0.58);
          });
          this.vibrate([40, 40, 80]);
          break;
        case 'defeat':
          [392.0, 349.23, 311.13, 261.63].forEach((f, idx) => {
            this.pluckLyre(ctx, f, now + idx * 0.14, 0.32, 0.58);
          });
          this.vibrate(70);
          break;
      }
    });
  }

  tone(ctx, startFreq, endFreq, duration, volume, wave, startTime) {
    const out = this.getOutputNode(ctx);
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = wave;
    osc.frequency.setValueAtTime(startFreq, startTime);
    osc.frequency.exponentialRampToValueAtTime(Math.max(25, endFreq), startTime + duration);

    gain.gain.setValueAtTime(volume, startTime);
    gain.gain.exponentialRampToValueAtTime(0.0001, startTime + duration);

    osc.connect(gain);
    gain.connect(out);
    osc.start(startTime);
    osc.stop(startTime + duration + 0.01);
  }
}

window.GameAudio = new GameAudioEngine();
