// Procedural Ancient Greek Lyre & Combat SFX Synthesizer (Web Audio API)
// Designed for iOS Safari & mobile browsers (auto-unlocks on first touch).

class GameAudioEngine {
  constructor() {
    this.ctx = null;
    this.musicEnabled = true;
    this.soundEnabled = true;
    this.vibrationEnabled = true;
    this.currentTrack = 'temple'; // 'temple' | 'battle'
    this.isForeground = true;
    this.loopTimer = null;
    this.stepIndex = 0;
    this.unlocked = false;

    const unlock = () => this.unlock();
    window.addEventListener('pointerdown', unlock, { passive: true });
    window.addEventListener('touchstart', unlock, { passive: true });
    window.addEventListener('keydown', unlock, { passive: true });

    document.addEventListener('visibilitychange', () => {
      this.isForeground = document.visibilityState === 'visible';
      this.syncMusicLoop();
    });
  }

  ensureContext() {
    if (!this.ctx) {
      const AudioCtx = window.AudioContext || window.webkitAudioContext;
      if (AudioCtx) {
        this.ctx = new AudioCtx();
      }
    }
    if (this.ctx && this.ctx.state === 'suspended') {
      this.ctx.resume().catch(() => {});
    }
    return this.ctx;
  }

  unlock() {
    const ctx = this.ensureContext();
    if (!ctx) return;
    if (!this.unlocked) {
      // Play silent buffer to unlock iOS Safari Web Audio
      try {
        const buffer = ctx.createBuffer(1, 1, 22050);
        const source = ctx.createBufferSource();
        source.buffer = buffer;
        source.connect(ctx.destination);
        source.start(0);
      } catch (_) {}
      this.unlocked = true;
    }
    this.syncMusicLoop();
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
      this.syncMusicLoop();
    }
  }

  vibrate(pattern) {
    if (!this.vibrationEnabled) return;
    try {
      if (navigator.vibrate) {
        navigator.vibrate(pattern);
      }
    } catch (_) {}
  }

  syncMusicLoop() {
    if (this.loopTimer) {
      clearInterval(this.loopTimer);
      this.loopTimer = null;
    }
    if (!this.musicEnabled || !this.isForeground || !this.unlocked) return;
    const ctx = this.ensureContext();
    if (!ctx) return;

    // Temple: gentle D-Dorian ancient lyre arpeggios
    const templeNotes = [
      293.66, 349.23, 440.00, 523.25, 493.88, 440.00, 392.00, 329.63,
      293.66, 392.00, 440.00, 587.33, 523.25, 440.00, 349.23, 329.63
    ];
    // Battle: driving E-Phrygian / Dorian war lyre & bass pulse
    const battleNotes = [
      329.63, 349.23, 440.00, 493.88, 523.25, 493.88, 440.00, 392.00,
      329.63, 493.88, 587.33, 659.25, 587.33, 523.25, 493.88, 440.00
    ];

    const stepMs = this.currentTrack === 'battle' ? 240 : 410;

    const playStep = () => {
      if (!this.musicEnabled || !this.isForeground) return;
      const c = this.ensureContext();
      if (!c || c.state !== 'running') return;

      const seq = this.currentTrack === 'battle' ? battleNotes : templeNotes;
      const freq = seq[this.stepIndex % seq.length];
      const now = c.currentTime;

      this.pluckLyre(c, freq, now, this.currentTrack === 'battle' ? 0.055 : 0.045, 0.55);

      if (this.stepIndex % 4 === 0) {
        const droneFreq = this.currentTrack === 'battle' ? 164.81 : 146.83;
        this.pluckLyre(c, droneFreq, now, 0.04, 0.95);
      }
      this.stepIndex++;
    };

    playStep();
    this.loopTimer = setInterval(playStep, stepMs);
  }

  pluckLyre(ctx, freq, startTime, gainLevel, duration) {
    const osc = ctx.createOscillator();
    const osc2 = ctx.createOscillator();
    const filter = ctx.createBiquadFilter();
    const gain = ctx.createGain();

    osc.type = 'triangle';
    osc.frequency.setValueAtTime(freq, startTime);

    osc2.type = 'sine';
    osc2.frequency.setValueAtTime(freq * 2, startTime);

    filter.type = 'lowpass';
    filter.frequency.setValueAtTime(freq * 4.2, startTime);
    filter.frequency.exponentialRampToValueAtTime(freq * 1.4, startTime + duration);

    gain.gain.setValueAtTime(0.0001, startTime);
    gain.gain.linearRampToValueAtTime(gainLevel, startTime + 0.012);
    gain.gain.exponentialRampToValueAtTime(0.0001, startTime + duration);

    const subGain = ctx.createGain();
    subGain.gain.value = 0.28;

    osc.connect(filter);
    osc2.connect(subGain);
    subGain.connect(filter);
    filter.connect(gain);
    gain.connect(ctx.destination);

    osc.start(startTime);
    osc2.start(startTime);
    osc.stop(startTime + duration + 0.02);
    osc2.stop(startTime + duration + 0.02);
  }

  playSfx(type, pitchRatio = 1.0) {
    if (!this.soundEnabled) return;
    const ctx = this.ensureContext();
    if (!ctx) return;
    const now = ctx.currentTime;

    switch (type) {
      case 'tap':
        this.tone(ctx, 660 * pitchRatio, 880 * pitchRatio, 0.055, 0.07, 'triangle', now);
        break;
      case 'deploy':
        this.pluckLyre(ctx, 392, now, 0.09, 0.28);
        this.pluckLyre(ctx, 587.33, now + 0.07, 0.10, 0.35);
        this.vibrate(18);
        break;
      case 'wheelTick':
        this.tone(ctx, 540 * pitchRatio, 720 * pitchRatio, 0.035, 0.065, 'triangle', now);
        this.vibrate(8);
        break;
      case 'hitLight':
        this.tone(ctx, 240, 85, 0.14, 0.16, 'sawtooth', now);
        this.vibrate(28);
        break;
      case 'hitHeavy':
        this.tone(ctx, 190, 52, 0.24, 0.22, 'sawtooth', now);
        this.tone(ctx, 120, 42, 0.28, 0.18, 'square', now + 0.02);
        this.vibrate([35, 30, 55]);
        break;
      case 'freeze':
        this.pluckLyre(ctx, 880, now, 0.09, 0.25);
        this.pluckLyre(ctx, 1174.66, now + 0.06, 0.09, 0.30);
        this.pluckLyre(ctx, 1567.98, now + 0.12, 0.08, 0.35);
        this.vibrate([20, 25, 20]);
        break;
      case 'revive':
        [293.66, 369.99, 440.0, 587.33].forEach((f, idx) => {
          this.pluckLyre(ctx, f, now + idx * 0.075, 0.10, 0.42);
        });
        this.vibrate([25, 30, 40]);
        break;
      case 'victory':
        [392.0, 493.88, 587.33, 783.99].forEach((f, idx) => {
          this.pluckLyre(ctx, f, now + idx * 0.11, 0.13, 0.55);
        });
        this.vibrate([40, 40, 80]);
        break;
      case 'defeat':
        [392.0, 349.23, 311.13, 261.63].forEach((f, idx) => {
          this.pluckLyre(ctx, f, now + idx * 0.14, 0.11, 0.55);
        });
        this.vibrate(70);
        break;
    }
  }

  tone(ctx, startFreq, endFreq, duration, volume, wave, startTime) {
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = wave;
    osc.frequency.setValueAtTime(startFreq, startTime);
    osc.frequency.exponentialRampToValueAtTime(Math.max(25, endFreq), startTime + duration);

    gain.gain.setValueAtTime(volume, startTime);
    gain.gain.exponentialRampToValueAtTime(0.0001, startTime + duration);

    osc.connect(gain);
    gain.connect(ctx.destination);
    osc.start(startTime);
    osc.stop(startTime + duration + 0.01);
  }
}

window.GameAudio = new GameAudioEngine();
