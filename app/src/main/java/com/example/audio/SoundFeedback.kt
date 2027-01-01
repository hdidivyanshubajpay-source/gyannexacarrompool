package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Zero-asset synthesized wooden Carrom sound effects + tactile haptics.
 * Pre-generates tiny PCM buffers for crisp, low-latency wooden clacks,
 * soft pocket thuds, queen chimes, foul buzz, and match victory chords.
 */
class SoundFeedback(context: Context) {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (e: Throwable) {
        e.printStackTrace()
        null
    }

    var soundEnabled: Boolean = true
    var hapticsEnabled: Boolean = true

    private val clackBuffer = synthesizeWoodClack(0.065f, 520f, 980f, 0.85f)
    private val softClackBuffer = synthesizeWoodClack(0.048f, 410f, 760f, 0.45f)
    private val launchBuffer = synthesizeWoodClack(0.08f, 240f, 560f, 0.72f)
    private val pocketBuffer = synthesizeToneSequence(
        notes = listOf(190f to 0.08f, 125f to 0.11f),
        volume = 0.85f,
    )
    private val queenBuffer = synthesizeToneSequence(
        notes = listOf(587.3f to 0.09f, 783.9f to 0.10f, 1046.5f to 0.18f),
        volume = 0.65f,
    )
    private val foulBuffer = synthesizeToneSequence(
        notes = listOf(220f to 0.12f, 164.8f to 0.18f),
        volume = 0.55f,
    )
    private val winBuffer = synthesizeToneSequence(
        notes = listOf(523.2f to 0.11f, 659.2f to 0.11f, 783.9f to 0.12f, 1046.5f to 0.28f),
        volume = 0.68f,
    )

    private var lastClackMs = 0L

    fun playClack(intensity: Float) {
        val now = System.currentTimeMillis()
        if (now - lastClackMs < 42L) return
        lastClackMs = now
        if (soundEnabled) {
            playBuffer(if (intensity > 0.48f) clackBuffer else softClackBuffer, intensity.coerceIn(0.25f, 1f))
        }
        if (hapticsEnabled && intensity > 0.5f) {
            vibrate(14L, (intensity * 110).toInt().coerceIn(30, 140))
        }
    }

    fun playLaunch(power: Float) {
        if (soundEnabled) playBuffer(launchBuffer, (0.4f + power * 0.6f).coerceIn(0.3f, 1f))
        if (hapticsEnabled) vibrate(22L, (70 + power * 120).toInt().coerceIn(40, 190))
    }

    fun playPocket() {
        if (soundEnabled) playBuffer(pocketBuffer, 0.9f)
        if (hapticsEnabled) vibrate(38L, 185)
    }

    fun playQueen() {
        if (soundEnabled) playBuffer(queenBuffer, 0.85f)
        if (hapticsEnabled) vibrate(65L, 220)
    }

    fun playFoul() {
        if (soundEnabled) playBuffer(foulBuffer, 0.75f)
        if (hapticsEnabled) vibrate(90L, 190)
    }

    fun playWin() {
        if (soundEnabled) playBuffer(winBuffer, 0.85f)
        if (hapticsEnabled) vibrate(110L, 210)
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        val v = vibrator ?: return
        runCatching {
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }

    private fun playBuffer(samples: ShortArray, volume: Float) {
        scope.launch {
            runCatching {
                val byteSize = samples.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(byteSize)
                    .build()
                track.write(samples, 0, samples.size)
                track.setVolume(volume.coerceIn(0f, 1f))
                track.play()
                Thread.sleep((samples.size * 1000L / sampleRate) + 45L)
                track.stop()
                track.release()
            }
        }
    }

    private fun synthesizeWoodClack(
        durationSec: Float,
        freqA: Float,
        freqB: Float,
        volume: Float,
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 58f)
            val tone = sin(2.0 * PI * freqA * t) * 0.55 +
                sin(2.0 * PI * freqB * t) * 0.35 +
                sin(2.0 * PI * (freqB * 1.9f) * t) * 0.1
            out[i] = (tone * env * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizeToneSequence(
        notes: List<Pair<Float, Float>>,
        volume: Float,
    ): ShortArray {
        val totalSamples = notes.sumOf { (sampleRate * it.second).toInt() }
        val out = ShortArray(totalSamples)
        var offset = 0
        for ((freq, dur) in notes) {
            val len = (sampleRate * dur).toInt()
            for (i in 0 until len) {
                val t = i.toFloat() / sampleRate
                val env = (1f - exp(-t * 140f)) * exp(-t * (4.5f / dur))
                val sample = sin(2.0 * PI * freq * t) * 0.78 +
                    sin(2.0 * PI * freq * 2.0 * t) * 0.22
                out[offset + i] = (sample * env * volume * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            offset += len
        }
        return out
    }
}
