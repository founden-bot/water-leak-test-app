package now.waterdamagerepair.leaktest

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/** One second-order filter (the Audio EQ Cookbook's low and high pass, Q 0.707). */
private class Filter(frequency: Double, rate: Double, high: Boolean) {
    private val w = 2 * PI * frequency / rate
    private val alpha = sin(w) / (2 * 0.707)
    private val a0 = 1 + alpha
    private val b1 = (if (high) -(1 + cos(w)) else 1 - cos(w)) / a0
    private val b0 = (if (high) (1 + cos(w)) / 2 else (1 - cos(w)) / 2) / a0
    private val a1 = -2 * cos(w) / a0
    private val a2 = (1 - alpha) / a0
    private var x1 = 0.0
    private var x2 = 0.0
    private var y1 = 0.0
    private var y2 = 0.0

    fun next(x: Double): Double {
        val y = b0 * x + b1 * x1 + b0 * x2 - a1 * y1 - a2 * y2
        x2 = x1; x1 = x; y2 = y1; y1 = y
        return y
    }
}

/**
 * How loud the hiss of water is at the phone's microphone, 300 to 3,000 hertz, ten times a second, as 0 to 100. It says which of two spots
 * is louder and nothing else. Each buffer is measured and overwritten: no sound is kept or sent.
 */
class Ears(private val context: Context, private val heard: (Float) -> Unit) {
    @Volatile private var on = false

    @SuppressLint("MissingPermission") // The Listen screen starts this only once the microphone is allowed.
    fun start(): Boolean {
        val rate = 16_000
        val least = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (least <= 0) return false
        // The source without automatic volume, or two spots could not be compared.
        val raw = context.getSystemService(AudioManager::class.java).getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED) == "true"
        val source = if (raw) MediaRecorder.AudioSource.UNPROCESSED else MediaRecorder.AudioSource.VOICE_RECOGNITION
        val mic = try {
            AudioRecord(source, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(least, rate / 5 * 2))
        } catch (_: IllegalArgumentException) {
            return false
        }
        if (mic.state != AudioRecord.STATE_INITIALIZED) { mic.release(); return false }
        on = true
        Thread({
            val low = Filter(3000.0, rate.toDouble(), high = false)
            val high = Filter(300.0, rate.toDouble(), high = true)
            val buffer = ShortArray(rate / 10)
            try {
                mic.startRecording()
                while (on) {
                    val n = mic.read(buffer, 0, buffer.size)
                    if (n <= 0) break
                    var sum = 0.0
                    for (i in 0 until n) high.next(low.next(buffer[i] / 32768.0)).let { sum += it * it }
                    heard(scale(sqrt(sum / n)))
                }
            } catch (_: IllegalStateException) {
            } finally {
                buffer.fill(0)
                mic.release()
            }
        }, "ears").start()
        return true
    }

    fun stop() { on = false }

    companion object {
        /** -80 decibels of full scale is 0, -10 is 100. */
        fun scale(level: Double): Float = ((20 * log10(maxOf(level, 1e-6)) + 80) / 70 * 100).coerceIn(0.0, 100.0).toFloat()
    }
}
