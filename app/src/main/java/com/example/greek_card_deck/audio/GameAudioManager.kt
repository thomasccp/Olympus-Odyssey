package com.example.greek_card_deck.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import androidx.compose.runtime.compositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SfxType {
    TAP,
    CARD_DEPLOY,
    WHEEL_TICK,
    WHEEL_LOCK,
    HIT_LIGHT,
    HIT_HEAVY,
    FREEZE,
    REVIVE,
    VICTORY,
    DEFEAT
}

enum class MusicTrack {
    TEMPLE,
    BATTLE
}

val LocalGameAudio = compositionLocalOf<GameAudioManager?> { null }

/**
 * Synthesizes 100% original, royalty-free Greek lyre background music and combat SFX
 * into lightweight cached WAV files played via Android's hardware-mixed SoundPool and MediaPlayer.
 */
class GameAudioManager(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var isSoundEnabled: Boolean = true

    @Volatile
    private var isMusicEnabled: Boolean = true

    @Volatile
    private var isForeground: Boolean = true

    private var desiredTrack: MusicTrack = MusicTrack.TEMPLE
    private var currentTrack: MusicTrack? = null

    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val soundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(audioAttributes)
        .build()

    private val soundIds = mutableMapOf<SfxType, Int>()
    private val loadedSoundIds = mutableSetOf<Int>()

    private var musicFilesReady = false
    private var assetsPreparing = false
    private var templeWavFile: File? = null
    private var battleWavFile: File? = null
    private var mediaPlayer: MediaPlayer? = null
    private var resumeTrack: MusicTrack? = null
    private var resumePositionMs: Int = 0

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                synchronized(loadedSoundIds) {
                    loadedSoundIds.add(sampleId)
                }
            }
        }

        ensureAudioAssetsPrepared()
    }

    fun setSoundEnabled(enabled: Boolean) {
        isSoundEnabled = enabled
    }

    fun setMusicEnabled(enabled: Boolean) {
        isMusicEnabled = enabled
        updateMusicPlayback()
    }

    fun setForeground(foreground: Boolean) {
        isForeground = foreground
        if (foreground) {
            soundPool.autoResume()
        } else {
            soundPool.autoPause()
        }
        updateMusicPlayback()
    }

    fun setMusicTrack(track: MusicTrack) {
        if (desiredTrack != track) {
            desiredTrack = track
            resumeTrack = null
            resumePositionMs = 0
            updateMusicPlayback()
        }
    }

    fun playSfx(type: SfxType, pitchRate: Float = 1f) {
        if (!isSoundEnabled || !isForeground) return
        val soundId = soundIds[type] ?: return
        val isLoaded = synchronized(loadedSoundIds) { soundId in loadedSoundIds }
        if (isLoaded) {
            val volume = when (type) {
                SfxType.WHEEL_TICK -> 0.55f
                SfxType.TAP -> 0.6f
                else -> 0.85f
            }
            val streamId = soundPool.play(soundId, volume, volume, 1, 0, pitchRate.coerceIn(0.6f, 1.6f))
            if ((streamId == 0) && !areCachedAudioFilesPresent()) {
                ensureAudioAssetsPrepared()
            }
        }
    }

    fun release() {
        scope.cancel()
        stopAndReleaseMediaPlayer()
        soundPool.release()
    }

    private fun areCachedAudioFilesPresent(): Boolean {
        val temple = templeWavFile
        val battle = battleWavFile
        return temple != null && temple.exists() && temple.length() >= 1024L &&
            battle != null && battle.exists() && battle.length() >= 1024L
    }

    private fun ensureAudioAssetsPrepared() {
        if (assetsPreparing) return
        assetsPreparing = true
        musicFilesReady = false
        synchronized(loadedSoundIds) {
            loadedSoundIds.clear()
        }
        scope.launch {
            prepareGeneratedAudioAssets()
        }
    }

    private suspend fun prepareGeneratedAudioAssets() {
        val audioDir = File(appContext.cacheDir, "synth_audio_v1").apply { mkdirs() }

        SfxType.entries.forEach { type ->
            val wavFile = File(audioDir, "sfx_${type.name.lowercase()}.wav")
            if (!wavFile.exists() || wavFile.length() < 64L) {
                writeWavFile(wavFile, SAMPLE_RATE, generateSfxSamples(type))
            }
            val id = soundPool.load(wavFile.absolutePath, 1)
            soundIds[type] = id
        }

        val templeFile = File(audioDir, "music_temple_lyre.wav")
        if (!templeFile.exists() || templeFile.length() < 1024L) {
            writeWavFile(templeFile, SAMPLE_RATE, generateSeamlessTempleMusic())
        }

        val battleFile = File(audioDir, "music_battle_olympus.wav")
        if (!battleFile.exists() || battleFile.length() < 1024L) {
            writeWavFile(battleFile, SAMPLE_RATE, generateSeamlessBattleMusic())
        }

        withContext(Dispatchers.Main) {
            templeWavFile = templeFile
            battleWavFile = battleFile
            assetsPreparing = false
            musicFilesReady = true
            updateMusicPlayback()
        }
    }

    private fun updateMusicPlayback() {
        if (!isMusicEnabled || !isForeground) {
            mediaPlayer?.let { player ->
                resumeTrack = currentTrack
                resumePositionMs = runCatching { player.currentPosition }.getOrDefault(0)
            }
            stopAndReleaseMediaPlayer()
            return
        }

        if (!musicFilesReady) return
        if (!areCachedAudioFilesPresent()) {
            stopAndReleaseMediaPlayer()
            ensureAudioAssetsPrepared()
            return
        }

        if (currentTrack != desiredTrack || mediaPlayer == null) {
            stopAndReleaseMediaPlayer()
            val targetFile = when (desiredTrack) {
                MusicTrack.TEMPLE -> templeWavFile
                MusicTrack.BATTLE -> battleWavFile
            } ?: return

            val seekMs = if (resumeTrack == desiredTrack) resumePositionMs else 0
            currentTrack = desiredTrack
            mediaPlayer = runCatching {
                MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setOnErrorListener { _, _, _ ->
                        stopAndReleaseMediaPlayer()
                        if (isForeground && isMusicEnabled) {
                            updateMusicPlayback()
                        }
                        true
                    }
                    setDataSource(targetFile.absolutePath)
                    isLooping = true
                    val vol = if (desiredTrack == MusicTrack.TEMPLE) 0.28f else 0.32f
                    setVolume(vol, vol)
                    prepare()
                    if (seekMs in 1 until duration) {
                        seekTo(seekMs)
                    }
                    start()
                }
            }.getOrNull()
        } else {
            val player = mediaPlayer
            if (player != null && !player.isPlaying) {
                val restarted = runCatching {
                    player.start()
                    player.isPlaying
                }.getOrDefault(defaultValue = false)
                if (!restarted) {
                    stopAndReleaseMediaPlayer()
                    updateMusicPlayback()
                }
            }
        }
    }

    private fun stopAndReleaseMediaPlayer() {
        mediaPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching {
                player.release()
            }
        }
        mediaPlayer = null
        currentTrack = null
    }

    companion object {
        private const val SAMPLE_RATE = 22050

        private fun generateSfxSamples(type: SfxType): ShortArray = when (type) {
            SfxType.TAP -> synthesizeBuffer(durationSec = 0.075f) { t ->
                val env = exp(-t * 48.0)
                (sin(2.0 * PI * 740.0 * t) * 0.65 + sin(2.0 * PI * 1110.0 * t) * 0.35) * env * 0.45
            }
            SfxType.CARD_DEPLOY -> {
                val rng = Random(101)
                synthesizeBuffer(durationSec = 0.24f) { t ->
                    val whooshEnv = sin((t / 0.24).coerceIn(0.0, 1.0) * PI) * exp(-t * 6.0)
                    val noise = (rng.nextDouble() * 2.0 - 1.0) * 0.16 * whooshEnv
                    val chordEnv = exp(-t * 11.0)
                    val chord = (
                        sin(2.0 * PI * 293.66 * t) * 0.45 +
                            sin(2.0 * PI * 440.0 * t) * 0.35 +
                            sin(2.0 * PI * 587.33 * t) * 0.25
                        ) * chordEnv * 0.45
                    noise + chord
                }
            }
            SfxType.WHEEL_TICK -> synthesizeBuffer(durationSec = 0.042f) { t ->
                val env = exp(-t * 85.0)
                (sin(2.0 * PI * 1320.0 * t) * 0.7 + sin(2.0 * PI * 2480.0 * t) * 0.3) * env * 0.5
            }
            SfxType.WHEEL_LOCK -> synthesizeBuffer(durationSec = 0.42f) { t ->
                val n1 = if (t >= 0f) exp(-t * 8.0) * sin(2.0 * PI * 587.33 * t) else 0.0
                val n2 = if (t >= 0.07f) exp(-(t - 0.07) * 7.5) * sin(2.0 * PI * 880.0 * (t - 0.07)) else 0.0
                val n3 = if (t >= 0.14f) exp(-(t - 0.14) * 6.0) * sin(2.0 * PI * 1174.66 * (t - 0.14)) else 0.0
                (n1 + n2 + n3) * 0.32
            }
            SfxType.HIT_LIGHT -> {
                val rng = Random(202)
                synthesizeBuffer(durationSec = 0.22f) { t ->
                    val freq = 170.0 * exp(-t * 14.0) + 52.0
                    val punch = sin(2.0 * PI * freq * t) * exp(-t * 14.0) * 0.7
                    val snap = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 36.0) * 0.3
                    (punch + snap) * 0.75
                }
            }
            SfxType.HIT_HEAVY -> {
                val rng = Random(303)
                synthesizeBuffer(durationSec = 0.38f) { t ->
                    val freq = 140.0 * exp(-t * 10.0) + 38.0
                    val boom = sin(2.0 * PI * freq * t) * exp(-t * 8.5) * 0.75
                    val crack = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 22.0) * 0.38
                    (boom + crack) * 0.85
                }
            }
            SfxType.FREEZE -> synthesizeBuffer(durationSec = 0.52f) { t ->
                val freqs = doubleArrayOf(1046.5, 1318.5, 1568.0, 2093.0)
                var sum = 0.0
                freqs.forEachIndexed { idx, f ->
                    val dt = t - idx * 0.055f
                    if (dt >= 0f) {
                        sum += sin(2.0 * PI * f * dt) * exp(-dt * 6.5) * 0.26
                    }
                }
                sum
            }
            SfxType.REVIVE -> synthesizeBuffer(durationSec = 0.7f) { t ->
                val swell = (t / 0.18).coerceAtMost(1.0) * exp(-t * 3.2)
                val low = sin(2.0 * PI * 146.83 * t) * 0.45
                val fifth = sin(2.0 * PI * 220.0 * t) * 0.35
                val high = sin(2.0 * PI * (293.66 + t * 140.0) * t) * 0.25
                (low + fifth + high) * swell * 0.75
            }
            SfxType.VICTORY -> synthesizeBuffer(durationSec = 1.15f) { t ->
                val notes = listOf(
                    0.00 to 523.25, // C5
                    0.13 to 659.25, // E5
                    0.26 to 783.99, // G5
                    0.40 to 1046.50 // C6
                )
                var sum = 0.0
                for ((start, f) in notes) {
                    val dt = t - start
                    if (dt >= 0.0) {
                        val env = exp(-dt * 3.4)
                        sum += (sin(2.0 * PI * f * dt) * 0.7 + sin(4.0 * PI * f * dt) * 0.25) * env * 0.28
                    }
                }
                sum
            }
            SfxType.DEFEAT -> synthesizeBuffer(durationSec = 1.0f) { t ->
                val notes = listOf(
                    0.00 to 392.00, // G4
                    0.18 to 349.23, // F4
                    0.36 to 311.13, // Eb4
                    0.54 to 261.63  // C4
                )
                var sum = 0.0
                for ((start, f) in notes) {
                    val dt = t - start
                    if (dt >= 0.0) {
                        val env = exp(-dt * 3.6)
                        sum += (sin(2.0 * PI * f * dt) * 0.75 + sin(4.0 * PI * f * dt) * 0.2) * env * 0.3
                    }
                }
                sum
            }
        }

        private fun generateSeamlessTempleMusic(): ShortArray {
            // D Dorian tranquil Greek kithara / lyre loop (16 beats @ 0.48s = 7.68s * 2 = 15.36s)
            val stepSec = 0.48
            val melodyHz = doubleArrayOf(
                293.66, 440.00, 523.25, 587.33, 659.25, 587.33, 523.25, 440.00,
                349.23, 440.00, 587.33, 698.46, 659.25, 523.25, 440.00, 392.00,
                293.66, 440.00, 587.33, 659.25, 783.99, 659.25, 587.33, 493.88,
                523.25, 440.00, 392.00, 349.23, 329.63, 392.00, 440.00, 0.0
            )
            val bassHz = doubleArrayOf(
                146.83, 0.0, 0.0, 0.0, 220.00, 0.0, 0.0, 0.0,
                174.61, 0.0, 0.0, 0.0, 196.00, 0.0, 0.0, 0.0,
                146.83, 0.0, 0.0, 0.0, 196.00, 0.0, 0.0, 0.0,
                174.61, 0.0, 0.0, 0.0, 220.00, 0.0, 0.0, 0.0
            )
            return renderSeamlessLyreLoop(
                stepSec = stepSec,
                melodyHz = melodyHz,
                bassHz = bassHz,
                melodyDecay = 3.2,
                bassDecay = 1.4
            )
        }

        private fun generateSeamlessBattleMusic(): ShortArray {
            // Heroic E Phrygian / Dorian battle motif (32 steps @ 0.26s = 8.32s)
            val stepSec = 0.26
            val melodyHz = doubleArrayOf(
                329.63, 0.0, 493.88, 523.25, 493.88, 392.00, 440.00, 493.88,
                329.63, 0.0, 587.33, 523.25, 493.88, 440.00, 392.00, 0.0,
                293.66, 0.0, 440.00, 523.25, 587.33, 523.25, 440.00, 392.00,
                349.23, 392.00, 440.00, 493.88, 329.63, 0.0, 493.88, 0.0
            )
            val bassHz = doubleArrayOf(
                164.81, 0.0, 164.81, 0.0, 164.81, 0.0, 196.00, 0.0,
                164.81, 0.0, 164.81, 0.0, 146.83, 0.0, 196.00, 0.0,
                146.83, 0.0, 146.83, 0.0, 146.83, 0.0, 174.61, 0.0,
                174.61, 0.0, 146.83, 0.0, 164.81, 0.0, 123.47, 0.0
            )
            return renderSeamlessLyreLoop(
                stepSec = stepSec,
                melodyHz = melodyHz,
                bassHz = bassHz,
                melodyDecay = 5.0,
                bassDecay = 3.2
            )
        }

        private fun renderSeamlessLyreLoop(
            stepSec: Double,
            melodyHz: DoubleArray,
            bassHz: DoubleArray,
            melodyDecay: Double,
            bassDecay: Double
        ): ShortArray {
            val steps = melodyHz.size
            val loopSamples = (steps * stepSec * SAMPLE_RATE).toInt()
            val floatBuf = FloatArray(loopSamples)

            fun mixPluckedNote(startStep: Int, freq: Double, gain: Double, decay: Double) {
                if (freq <= 0.0) return
                val startSample = (startStep * stepSec * SAMPLE_RATE).toInt()
                val noteSamples = (2.2 * SAMPLE_RATE).toInt()
                for (i in 0 until noteSamples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val attack = (t / 0.008).coerceAtMost(1.0)
                    val env = attack * exp(-t * decay)
                    // Plucked kithara timbre: fundamental + warm 2nd/3rd harmonics that mellow quickly
                    val sample = (
                        sin(2.0 * PI * freq * t) * 0.68 +
                            sin(4.0 * PI * freq * t) * 0.22 * exp(-t * decay * 1.6) +
                            sin(6.0 * PI * freq * t) * 0.10 * exp(-t * decay * 2.4)
                        ) * env * gain
                    // Wrap seamlessly into [0, loopSamples)
                    val idx = (startSample + i) % loopSamples
                    floatBuf[idx] += sample.toFloat()
                }
            }

            for (step in 0 until steps) {
                mixPluckedNote(step, melodyHz[step], gain = 0.28, decay = melodyDecay)
                mixPluckedNote(step, bassHz[step], gain = 0.24, decay = bassDecay)
            }

            // Add gentle temple echo wrapped seamlessly across loop boundary
            val delaySamples = (0.24 * SAMPLE_RATE).toInt()
            val echoed = FloatArray(loopSamples)
            for (i in 0 until loopSamples) {
                val delayedIdx = (i - delaySamples + loopSamples) % loopSamples
                val delayed2Idx = (i - delaySamples * 2 + loopSamples * 2) % loopSamples
                echoed[i] = floatBuf[i] + floatBuf[delayedIdx] * 0.28f + floatBuf[delayed2Idx] * 0.11f
            }

            val out = ShortArray(loopSamples)
            for (i in 0 until loopSamples) {
                val clamped = echoed[i].coerceIn(-0.92f, 0.92f)
                out[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
            }
            return out
        }

        private inline fun synthesizeBuffer(
            durationSec: Float,
            sampleFn: (Double) -> Double
        ): ShortArray {
            val count = (durationSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
            val samples = ShortArray(count)
            val fadeOutStart = (count * 0.85).toInt()
            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                val tailFade = if (i > fadeOutStart) {
                    (count - i).toDouble() / (count - fadeOutStart).coerceAtLeast(1)
                } else {
                    1.0
                }
                val v = (sampleFn(t) * tailFade).coerceIn(-0.95, 0.95)
                samples[i] = (v * Short.MAX_VALUE).toInt().toShort()
            }
            return samples
        }

        private fun writeWavFile(file: File, sampleRate: Int, pcmSamples: ShortArray) {
            val byteRate = sampleRate * 2
            val dataSize = pcmSamples.size * 2
            val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)

            buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
            buffer.putInt(36 + dataSize)
            buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
            buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
            buffer.putInt(16) // PCM chunk size
            buffer.putShort(1) // AudioFormat = 1 (PCM)
            buffer.putShort(1) // NumChannels = 1 (Mono)
            buffer.putInt(sampleRate)
            buffer.putInt(byteRate)
            buffer.putShort(2) // BlockAlign
            buffer.putShort(16) // BitsPerSample
            buffer.put("data".toByteArray(Charsets.US_ASCII))
            buffer.putInt(dataSize)
            for (sample in pcmSamples) {
                buffer.putShort(sample)
            }

            FileOutputStream(file).use { out ->
                out.write(buffer.array())
            }
        }
    }
}
