package app.qinbly.teste

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

// Som sintetizado: cada música é uma melodia gerada a partir do "seed" dela (nada copiado de ninguém).
// A função é pura (posição -> amostra), então dá para pular para qualquer ponto da música.
object Synth {
    const val SR = 22050
    private val SCALE = intArrayOf(0, 2, 4, 7, 9)
    private val CHORD = intArrayOf(0, -3, -5, -1)

    private fun freq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    private fun degree(n: Int): Int = SCALE[n % 5] + 12 * (n / 5)

    private fun pluck(midi: Int, t: Double): Double {
        val f = freq(midi)
        val attack = if (t < 0.005) t / 0.005 else 1.0
        val body = sin(2 * PI * f * t) + 0.4 * sin(4 * PI * f * t) + 0.15 * sin(6 * PI * f * t)
        return body * exp(-t * 4.5) * attack
    }

    fun sample(seed: Int, i: Long): Float {
        val bpm = 84 + (seed % 5) * 10
        val stepLen = (SR * 60.0 / bpm / 2.0).toLong()
        val step = i / stepLen
        val within = (i % stepLen).toDouble() / SR
        val root = 48 + (seed * 5) % 12
        var out = 0.0
        for (k in 0..2) {
            val s = step - k
            if (s < 0) continue
            val tIn = within + k * stepLen.toDouble() / SR
            val code = ((s * 7 + seed * 13 + (s / 16) * 5) % 11).toInt()
            if (code >= 3) out += pluck(root + 12 + degree(code % 8), tIn) * 0.32
        }
        val bar = step / 4
        val bt = (i - bar * 4 * stepLen).toDouble() / SR
        val chord = CHORD[((bar + seed) % 4).toInt()]
        out += sin(2 * PI * freq(root - 12 + chord) * bt) * exp(-bt * 1.2) * 0.35
        if (step % 2L == 0L) {
            val kt = within
            out += sin(2 * PI * (110.0 - 60.0 * kt) * kt) * exp(-kt * 14.0) * 0.25
        }
        return out.coerceIn(-1.0, 1.0).toFloat()
    }
}

class AudioEngine {
    private val minBuf = AudioTrack.getMinBufferSize(Synth.SR, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
    private var track: AudioTrack? = null
    @Volatile private var seed = 0
    @Volatile private var pos = 0L
    @Volatile private var playing = false
    @Volatile private var alive = true
    @Volatile private var generation = 0
    private var worker: Thread? = null

    private fun ensure() {
        if (track != null) return
        try {
            val t = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(Synth.SR)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, 8192) * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            t.play()
            track = t
            val w = Thread {
                val buf = ShortArray(1024)
                while (alive) {
                    if (!playing) {
                        try { Thread.sleep(25) } catch (_: InterruptedException) { }
                        continue
                    }
                    val gen = generation
                    val s = seed
                    var p = pos
                    for (k in buf.indices) buf[k] = (Synth.sample(s, p + k) * 20000f).toInt().toShort()
                    if (gen == generation) pos = p + buf.size
                    try { track?.write(buf, 0, buf.size) } catch (_: Exception) { }
                }
            }
            w.isDaemon = true
            w.start()
            worker = w
        } catch (_: Exception) {
            track = null
        }
    }

    fun load(newSeed: Int, startSec: Float) {
        ensure()
        generation++
        seed = newSeed
        pos = (startSec * Synth.SR).toLong()
        try { track?.flush() } catch (_: Exception) { }
    }

    fun setPlaying(on: Boolean) {
        ensure()
        playing = on
        try { if (on) track?.play() else track?.pause() } catch (_: Exception) { }
    }

    fun seekTo(sec: Float) {
        generation++
        pos = (sec * Synth.SR).toLong()
        try { track?.flush() } catch (_: Exception) { }
    }

    fun positionSec(): Float = pos.toFloat() / Synth.SR

    fun release() {
        alive = false
        playing = false
        try { track?.stop() } catch (_: Exception) { }
        try { track?.release() } catch (_: Exception) { }
        track = null
    }
}
