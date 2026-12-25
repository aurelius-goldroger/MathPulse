package com.mathpulse.app.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.mathpulse.app.domain.engine.FeedbackPort
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Ultra-low-latency audio and tactile feedback engine for MathPulse.
 *
 * Procedurally synthesizes 6 short 16-bit PCM 44.1kHz mono WAV sound effects
 * with smooth attack/decay envelopes onto a background thread during initialization,
 * preloads them into [SoundPool] for <10ms non-blocking playback, and pairs every
 * gameplay cue with pre-allocated tactile [VibrationEffect] patterns.
 */
class LowLatencyFeedback(private val context: Context) : FeedbackPort {

    private val appContext: Context = context.applicationContext
    private val loadLock = Any()

    @Volatile
    private var soundEnabled: Boolean = true

    @Volatile
    private var hapticsEnabled: Boolean = true

    @Volatile
    private var isReleased: Boolean = false

    @Volatile
    private var soundPool: SoundPool? = null

    @Volatile
    private var tapSoundId: Int = 0
    @Volatile
    private var correctSoundId: Int = 0
    @Volatile
    private var wrongSoundId: Int = 0
    @Volatile
    private var timeoutSoundId: Int = 0
    @Volatile
    private var levelUpSoundId: Int = 0
    @Volatile
    private var tickSoundId: Int = 0

    @Volatile
    private var tapLoaded: Boolean = false
    @Volatile
    private var correctLoaded: Boolean = false
    @Volatile
    private var wrongLoaded: Boolean = false
    @Volatile
    private var timeoutLoaded: Boolean = false
    @Volatile
    private var levelUpLoaded: Boolean = false
    @Volatile
    private var tickLoaded: Boolean = false

    private val vibrator: Vibrator? = runCatching {
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        vib?.takeIf { it.hasVibrator() }
    }.getOrNull()

    private val supportsAmplitudeControl: Boolean = runCatching {
        vibrator?.hasAmplitudeControl() == true
    }.getOrDefault(false)

    // Pre-allocated VibrationEffects to avoid hot-path allocations during rapid gameplay.
    private val tapHapticEffect: VibrationEffect? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
        } else {
            createOneShotSafe(durationMs = 8L, amplitude = 48)
        }
    }.getOrNull()

    private val correctHapticEffect: VibrationEffect? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
        } else {
            createOneShotSafe(durationMs = 14L, amplitude = 95)
        }
    }.getOrNull()

    private val wrongHapticEffect: VibrationEffect? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
        } else {
            createOneShotSafe(durationMs = 30L, amplitude = 175)
        }
    }.getOrNull()

    private val timeoutHapticEffect: VibrationEffect? = runCatching {
        if (supportsAmplitudeControl) {
            VibrationEffect.createWaveform(
                longArrayOf(0L, 26L, 42L, 26L),
                intArrayOf(0, 145, 0, 110),
                -1
            )
        } else {
            VibrationEffect.createWaveform(longArrayOf(0L, 26L, 42L, 26L), -1)
        }
    }.getOrNull()

    private val levelUpHapticEffect: VibrationEffect? = runCatching {
        if (supportsAmplitudeControl) {
            VibrationEffect.createWaveform(
                longArrayOf(0L, 18L, 34L, 26L),
                intArrayOf(0, 110, 0, 195),
                -1
            )
        } else {
            VibrationEffect.createWaveform(longArrayOf(0L, 18L, 34L, 26L), -1)
        }
    }.getOrNull()

    private val tickHapticEffect: VibrationEffect? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
        } else {
            createOneShotSafe(durationMs = 10L, amplitude = 55)
        }
    }.getOrNull()

    init {
        val initThread = Thread(::initializeAudioEngine, "MathPulse-AudioInit")
        initThread.isDaemon = true
        initThread.start()
    }

    override fun onKeyTap() {
        if (isReleased) return
        if (soundEnabled && tapLoaded) {
            playSound(soundId = tapSoundId, volume = 0.45f, rate = 1.0f)
        }
        if (hapticsEnabled) {
            vibrate(tapHapticEffect)
        }
    }

    override fun onCorrect(streak: Int) {
        if (isReleased) return
        if (soundEnabled && correctLoaded) {
            val pitchScale = (1.0f + ((streak - 1).coerceAtLeast(0) * 0.035f))
                .coerceIn(1.0f, MAX_CORRECT_PITCH)
            playSound(soundId = correctSoundId, volume = 0.80f, rate = pitchScale)
        }
        if (hapticsEnabled) {
            vibrate(correctHapticEffect)
        }
    }

    override fun onWrong() {
        if (isReleased) return
        if (soundEnabled && wrongLoaded) {
            playSound(soundId = wrongSoundId, volume = 0.78f, rate = 1.0f)
        }
        if (hapticsEnabled) {
            vibrate(wrongHapticEffect)
        }
    }

    override fun onTimeout() {
        if (isReleased) return
        if (soundEnabled && timeoutLoaded) {
            playSound(soundId = timeoutSoundId, volume = 0.75f, rate = 1.0f)
        }
        if (hapticsEnabled) {
            vibrate(timeoutHapticEffect)
        }
    }

    override fun onLevelUp() {
        if (isReleased) return
        if (soundEnabled && levelUpLoaded) {
            playSound(soundId = levelUpSoundId, volume = 0.85f, rate = 1.0f)
        }
        if (hapticsEnabled) {
            vibrate(levelUpHapticEffect)
        }
    }

    override fun onCountdownTick() {
        if (isReleased) return
        if (soundEnabled && tickLoaded) {
            playSound(soundId = tickSoundId, volume = 0.55f, rate = 1.0f)
        }
        if (hapticsEnabled) {
            vibrate(tickHapticEffect)
        }
    }

    override fun updateSettings(soundEnabled: Boolean, hapticsEnabled: Boolean) {
        this.soundEnabled = soundEnabled
        this.hapticsEnabled = hapticsEnabled
    }

    override fun release() {
        synchronized(loadLock) {
            if (isReleased) return
            isReleased = true
            tapLoaded = false
            correctLoaded = false
            wrongLoaded = false
            timeoutLoaded = false
            levelUpLoaded = false
            tickLoaded = false
            runCatching { soundPool?.release() }
            soundPool = null
        }
    }

    private fun playSound(soundId: Int, volume: Float, rate: Float) {
        if (soundId <= 0) return
        val pool = soundPool ?: return
        runCatching {
            pool.play(soundId, volume, volume, 1, 0, rate)
        }
    }

    private fun vibrate(effect: VibrationEffect?) {
        val vib = vibrator ?: return
        val eff = effect ?: return
        runCatching {
            vib.vibrate(eff)
        }
    }

    private fun createOneShotSafe(durationMs: Long, amplitude: Int): VibrationEffect {
        val effectiveAmplitude = if (supportsAmplitudeControl) {
            amplitude.coerceIn(1, 255)
        } else {
            VibrationEffect.DEFAULT_AMPLITUDE
        }
        return VibrationEffect.createOneShot(durationMs, effectiveAmplitude)
    }

    private fun initializeAudioEngine() {
        runCatching {
            if (isReleased) return

            val cacheDir = appContext.cacheDir.apply { mkdirs() }
            val tapFile = ensureWavFile(cacheDir, FILE_TAP, 0.018, ::synthesizeTap)
            val correctFile = ensureWavFile(cacheDir, FILE_CORRECT, 0.090, ::synthesizeCorrect)
            val wrongFile = ensureWavFile(cacheDir, FILE_WRONG, 0.110, ::synthesizeWrong)
            val timeoutFile = ensureWavFile(cacheDir, FILE_TIMEOUT, 0.150, ::synthesizeTimeout)
            val levelUpFile = ensureWavFile(cacheDir, FILE_LEVEL_UP, 0.220, ::synthesizeLevelUp)
            val tickFile = ensureWavFile(cacheDir, FILE_TICK, 0.025, ::synthesizeTick)

            if (isReleased) return

            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val pool = SoundPool.Builder()
                .setMaxStreams(MAX_STREAMS)
                .setAudioAttributes(attributes)
                .build()

            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status != 0) return@setOnLoadCompleteListener
                synchronized(loadLock) {
                    if (isReleased) return@setOnLoadCompleteListener
                    when (sampleId) {
                        tapSoundId -> tapLoaded = true
                        correctSoundId -> correctLoaded = true
                        wrongSoundId -> wrongLoaded = true
                        timeoutSoundId -> timeoutLoaded = true
                        levelUpSoundId -> levelUpLoaded = true
                        tickSoundId -> tickLoaded = true
                    }
                }
            }

            synchronized(loadLock) {
                if (isReleased) {
                    runCatching { pool.release() }
                    return
                }
                soundPool = pool
                tapSoundId = pool.load(tapFile.absolutePath, 1)
                correctSoundId = pool.load(correctFile.absolutePath, 1)
                wrongSoundId = pool.load(wrongFile.absolutePath, 1)
                timeoutSoundId = pool.load(timeoutFile.absolutePath, 1)
                levelUpSoundId = pool.load(levelUpFile.absolutePath, 1)
                tickSoundId = pool.load(tickFile.absolutePath, 1)
            }
        }
    }

    private fun ensureWavFile(
        dir: File,
        fileName: String,
        durationSec: Double,
        generator: () -> ShortArray
    ): File {
        val target = File(dir, fileName)
        val expectedSamples = (SAMPLE_RATE * durationSec).roundToInt()
        val expectedBytes = (WAV_HEADER_BYTES + expectedSamples * 2).toLong()
        if (target.exists() && target.length() == expectedBytes) {
            return target
        }

        val samples = generator()
        val tempFile = File(dir, "$fileName.tmp")
        writePcm16MonoWav(tempFile, samples)
        if (!tempFile.renameTo(target)) {
            writePcm16MonoWav(target, samples)
            tempFile.delete()
        }
        return target
    }

    // --- Procedural DSP synthesizers (16-bit PCM, 44.1kHz mono, click-free envelopes) ---

    /**
     * Ultra-short subtle soft click (18ms, ~900Hz).
     */
    private fun synthesizeTap(): ShortArray {
        val durationSec = 0.018
        val count = (SAMPLE_RATE * durationSec).roundToInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count
            val freq = 960.0 - 140.0 * progress
            phase += TWO_PI * freq / SAMPLE_RATE

            val attack = raisedCosineAttack(t, 0.002)
            val decay = exp(-t / 0.0045)
            val tail = raisedCosineTail(durationSec - t, 0.0025)
            val wave = sin(phase) * 0.86 + sin(phase * 2.0) * 0.14
            out[i] = toPcm16(wave * attack * decay * tail * 0.38)
        }
        return out
    }

    /**
     * Bright warm chime (90ms, C6 + E6 harmonic).
     */
    private fun synthesizeCorrect(): ShortArray {
        val durationSec = 0.090
        val count = (SAMPLE_RATE * durationSec).roundToInt()
        val out = ShortArray(count)
        val fC6 = 1046.50
        val fE6 = 1318.51
        val fC5 = 523.25
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = raisedCosineAttack(t, 0.004)
            val decay = exp(-t / 0.032)
            val tail = raisedCosineTail(durationSec - t, 0.008)
            val wave = sin(TWO_PI * fC6 * t) * 0.54 +
                sin(TWO_PI * fE6 * t) * 0.36 +
                sin(TWO_PI * fC5 * t) * 0.10
            out[i] = toPcm16(wave * attack * decay * tail * 0.62)
        }
        return out
    }

    /**
     * Gentle low muted thud (110ms, ~210Hz).
     */
    private fun synthesizeWrong(): ShortArray {
        val durationSec = 0.110
        val count = (SAMPLE_RATE * durationSec).roundToInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count
            val freq = 228.0 - 44.0 * progress
            phase += TWO_PI * freq / SAMPLE_RATE

            val attack = raisedCosineAttack(t, 0.005)
            val decay = exp(-t / 0.036)
            val tail = raisedCosineTail(durationSec - t, 0.012)
            val wave = sin(phase) * 0.84 + sin(phase * 2.0) * 0.16
            out[i] = toPcm16(wave * attack * decay * tail * 0.56)
        }
        return out
    }

    /**
     * Soft double descending tone (150ms).
     */
    private fun synthesizeTimeout(): ShortArray {
        val durationSec = 0.150
        val count = (SAMPLE_RATE * durationSec).roundToInt()
        val out = ShortArray(count)

        val note1End = 0.068
        val note2Start = 0.074
        val fHigh = 523.25 // C5
        val fLow = 392.00  // G4

        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val sample = when {
                t < note1End -> {
                    val attack = raisedCosineAttack(t, 0.004)
                    val decay = exp(-t / 0.028)
                    val tail = raisedCosineTail(note1End - t, 0.008)
                    val wave = sin(TWO_PI * fHigh * t) * 0.82 + sin(TWO_PI * fHigh * 2.0 * t) * 0.18
                    wave * attack * decay * tail * 0.52
                }
                t >= note2Start -> {
                    val localT = t - note2Start
                    val localDur = durationSec - note2Start
                    val attack = raisedCosineAttack(localT, 0.004)
                    val decay = exp(-localT / 0.034)
                    val tail = raisedCosineTail(localDur - localT, 0.010)
                    val wave = sin(TWO_PI * fLow * localT) * 0.84 + sin(TWO_PI * fLow * 2.0 * localT) * 0.16
                    wave * attack * decay * tail * 0.52
                }
                else -> 0.0
            }
            out[i] = toPcm16(sample)
        }
        return out
    }

    /**
     * Uplifting 3-note arpeggio (220ms, C5-E5-G5).
     */
    private fun synthesizeLevelUp(): ShortArray {
        val durationSec = 0.220
        val count = (SAMPLE_RATE * durationSec).roundToInt()
        val buffer = DoubleArray(count)

        val notes = arrayOf(
            Triple(523.25, 0.000, 0.105), // C5
            Triple(659.25, 0.058, 0.110), // E5
            Triple(783.99, 0.116, 0.104)  // G5
        )

        for ((freq, startSec, noteDur) in notes) {
            val startIdx = (startSec * SAMPLE_RATE).roundToInt()
            val endIdx = ((startSec + noteDur) * SAMPLE_RATE).roundToInt().coerceAtMost(count)
            for (i in startIdx until endIdx) {
                val localT = (i - startIdx).toDouble() / SAMPLE_RATE
                val attack = raisedCosineAttack(localT, 0.004)
                val decay = exp(-localT / 0.042)
                val tail = raisedCosineTail(noteDur - localT, 0.010)
                val wave = sin(TWO_PI * freq * localT) * 0.76 +
                    sin(TWO_PI * freq * 2.0 * localT) * 0.24
                buffer[i] += wave * attack * decay * tail
            }
        }

        var peak = 0.0001
        for (v in buffer) {
            val absV = abs(v)
            if (absV > peak) peak = absV
        }

        val scale = 0.66 / peak
        val out = ShortArray(count)
        for (i in 0 until count) {
            val remainingSec = durationSec - (i.toDouble() / SAMPLE_RATE)
            val masterTail = raisedCosineTail(remainingSec, 0.008)
            out[i] = toPcm16(buffer[i] * scale * masterTail)
        }
        return out
    }

    /**
     * Crisp subtle wooden tick (25ms, ~1200Hz).
     */
    private fun synthesizeTick(): ShortArray {
        val durationSec = 0.025
        val count = (SAMPLE_RATE * durationSec).roundToInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = raisedCosineAttack(t, 0.0015)
            val bodyEnv = exp(-t / 0.0062)
            val clickEnv = exp(-t / 0.0024)
            val tail = raisedCosineTail(durationSec - t, 0.003)
            val wave = sin(TWO_PI * 1200.0 * t) * bodyEnv * 0.78 +
                sin(TWO_PI * 2180.0 * t) * clickEnv * 0.22
            out[i] = toPcm16(wave * attack * tail * 0.44)
        }
        return out
    }

    private fun raisedCosineAttack(t: Double, attackSec: Double): Double {
        if (t <= 0.0) return 0.0
        if (t >= attackSec) return 1.0
        return 0.5 * (1.0 - cos(PI * t / attackSec))
    }

    private fun raisedCosineTail(remainingSec: Double, tailSec: Double): Double {
        if (remainingSec <= 0.0) return 0.0
        if (remainingSec >= tailSec) return 1.0
        return 0.5 * (1.0 - cos(PI * remainingSec / tailSec))
    }

    private fun toPcm16(sample: Double): Short {
        val clamped = sample.coerceIn(-1.0, 1.0)
        return (clamped * Short.MAX_VALUE).roundToInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
    }

    private fun writePcm16MonoWav(file: File, samples: ShortArray) {
        val dataSize = samples.size * 2
        val byteBuffer = ByteBuffer.allocate(WAV_HEADER_BYTES + dataSize)
            .order(ByteOrder.LITTLE_ENDIAN)

        // RIFF header
        byteBuffer.put('R'.code.toByte())
        byteBuffer.put('I'.code.toByte())
        byteBuffer.put('F'.code.toByte())
        byteBuffer.put('F'.code.toByte())
        byteBuffer.putInt(36 + dataSize)
        byteBuffer.put('W'.code.toByte())
        byteBuffer.put('A'.code.toByte())
        byteBuffer.put('V'.code.toByte())
        byteBuffer.put('E'.code.toByte())

        // fmt subchunk
        byteBuffer.put('f'.code.toByte())
        byteBuffer.put('m'.code.toByte())
        byteBuffer.put('t'.code.toByte())
        byteBuffer.put(' '.code.toByte())
        byteBuffer.putInt(16) // PCM chunk size
        byteBuffer.putShort(1) // AudioFormat = PCM
        byteBuffer.putShort(1) // Channels = Mono
        byteBuffer.putInt(SAMPLE_RATE)
        byteBuffer.putInt(SAMPLE_RATE * 2) // ByteRate = SampleRate * Channels * BitsPerSample/8
        byteBuffer.putShort(2) // BlockAlign = Channels * BitsPerSample/8
        byteBuffer.putShort(16) // BitsPerSample

        // data subchunk
        byteBuffer.put('d'.code.toByte())
        byteBuffer.put('a'.code.toByte())
        byteBuffer.put('t'.code.toByte())
        byteBuffer.put('a'.code.toByte())
        byteBuffer.putInt(dataSize)

        for (sample in samples) {
            byteBuffer.putShort(sample)
        }

        FileOutputStream(file).use { fos ->
            fos.write(byteBuffer.array())
            fos.flush()
        }
    }

    companion object {
        private const val SAMPLE_RATE = 44_100
        private const val WAV_HEADER_BYTES = 44
        private const val MAX_STREAMS = 6
        private const val MAX_CORRECT_PITCH = 1.35f
        private const val TWO_PI = 2.0 * PI

        private const val FILE_TAP = "sfx_tap.wav"
        private const val FILE_CORRECT = "sfx_correct.wav"
        private const val FILE_WRONG = "sfx_wrong.wav"
        private const val FILE_TIMEOUT = "sfx_timeout.wav"
        private const val FILE_LEVEL_UP = "sfx_levelup.wav"
        private const val FILE_TICK = "sfx_tick.wav"
    }
}
