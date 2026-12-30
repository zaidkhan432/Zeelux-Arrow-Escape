package com.example.arrowescape.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.arrowescape.engine.PraiseTier
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

enum class BgmTrack {
    MAIN_MENU,
    GAMEPLAY,
    VICTORY,
}

/**
 * Complete offline synthesized audio system for ZeeLux Arrow Escape:
 * - Main menu & gameplay background music tracks (plus victory ambient shimmer) with smooth crossfading
 * - Arrow selection, successful escape, incorrect move, heart lost, button click,
 *   level completed, game over, and achievement sound effects
 * - Separate Music & Sound Effects ON/OFF toggles and volume sliders
 */
class AudioEngine {

    private val sampleRate = 22050

    @Volatile var musicEnabled: Boolean = true
    @Volatile var musicVolume: Float = 0.50f
    @Volatile var sfxEnabled: Boolean = true
    @Volatile var sfxVolume: Float = 0.85f

    @Volatile private var targetTrack: BgmTrack = BgmTrack.MAIN_MENU
    @Volatile private var currentTrack: BgmTrack = BgmTrack.MAIN_MENU
    @Volatile private var fadeGain: Float = 1f
    @Volatile private var bgmRunning = false
    @Volatile private var bgmPaused = false
    private var bgmThread: Thread? = null

    private fun playPcm(samples: ShortArray, gainScale: Float = 1f) {
        val vol = computeGain(sfxVolume, sfxEnabled) * gainScale
        if (vol <= 0.004f || samples.isEmpty()) return
        val clamped = vol.coerceIn(0f, 1f)

        thread(start = true, isDaemon = true, name = "zeelux_sfx") {
            runCatching {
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
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.setVolume(clamped)
                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep((samples.size * 1000L / sampleRate) + 40L)
                track.stop()
                track.release()
            }
        }
    }

    /** Soft crisp ink-tap sound when selecting an arrow. */
    fun playArrowSelect() {
        val dur = 0.038f
        val len = (sampleRate * dur).toInt()
        val buf = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 92f)
            val s = (sin(2.0 * PI * 640.0 * t) * 0.24 + sin(2.0 * PI * 1040.0 * t) * 0.10) * env
            buf[i] = toShort(s)
        }
        playPcm(buf, 0.44f)
    }

    /** Smooth sliding escape sound rising gently with streak count. */
    fun playArrowEscape(streak: Int) {
        val semitones = (streak - 1).coerceIn(0, 12)
        val base = 392f * 2f.pow(semitones / 12f)
        val dur = 0.22f
        val len = (sampleRate * dur).toInt()
        val buf = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val p = t / dur
            val freq = base * (1f + 0.58f * p * p)
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 11.5f) * (t / 0.008f).coerceAtMost(1f)
            val body = (sin(phase) * 0.42 + sin(phase * 2.0) * 0.14) * env
            val swoosh = sin(2.0 * PI * (980f + 1600f * p) * t) * 0.07 * exp(-t * 18f)
            buf[i] = toShort(body + swoosh)
        }
        playPcm(buf, 0.72f)
    }

    /** Soft sliding snake-like movement swoosh as the arrow body snakes around its path. */
    fun playSnakeMove() {
        val dur = 0.24f
        val len = (sampleRate * dur).toInt()
        val buf = ShortArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val p = t / dur
            val freq = 220f + 340f * p * (1f - 0.35f * p)
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(PI * p).toFloat().pow(0.9f)
            val glide = sin(phase) * 0.24 + sin(phase * 1.5) * 0.08
            val air = sin(2.0 * PI * (680f + 920f * p) * t) * 0.06
            buf[i] = toShort((glide + air) * env)
        }
        playPcm(buf, 0.42f)
    }

    /** Sparkling 3-note cue when activating a valid hint. */
    fun playHint() {
        playSequence(floatArrayOf(659.25f, 880.00f, 1174.66f), noteDur = 0.14f, gap = 0.055f, gain = 0.62f)
    }

    /** Short crisp incorrect-move thud when an arrow is blocked. */
    fun playIncorrectMove() {
        val dur = 0.18f
        val len = (sampleRate * dur).toInt()
        val buf = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 20f)
            val low = sin(2.0 * PI * (165f - 45f * (t / dur)) * t) * 0.52 * env
            val buzz = sin(2.0 * PI * 224f * t) * 0.22 * exp(-t * 26f)
            buf[i] = toShort(low + buzz)
        }
        playPcm(buf, 0.78f)
    }

    /** Subtle descending glass chime when losing a heart. */
    fun playHeartLost() {
        playSequence(floatArrayOf(440.0f, 349.23f, 261.63f), noteDur = 0.14f, gap = 0.06f, gain = 0.60f)
    }

    /** Minimal tactile UI button click. */
    fun playButtonClick() {
        val dur = 0.048f
        val len = (sampleRate * dur).toInt()
        val buf = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 64f)
            val f = 520f + 130f * (1f - t / dur)
            buf[i] = toShort(sin(2.0 * PI * f * t) * 0.34 * env)
        }
        playPcm(buf, 0.52f)
    }

    /** Bright celebratory sound when clearing an entire level. */
    fun playLevelCompleted() {
        playSequence(
            floatArrayOf(523.25f, 659.25f, 783.99f, 1046.50f, 1318.51f, 1567.98f),
            noteDur = 0.28f,
            gap = 0.075f,
            gain = 0.82f,
        )
    }

    /** Gentle descending cadence when all 3 hearts are lost. */
    fun playGameOver() {
        playSequence(
            floatArrayOf(392.00f, 349.23f, 311.13f, 261.63f),
            noteDur = 0.28f,
            gap = 0.14f,
            gain = 0.72f,
        )
    }

    /** Varied achievement sound matching the praise tier. */
    fun playAchievement(tier: PraiseTier) {
        val notes = when (tier) {
            PraiseTier.GOOD_JOB -> floatArrayOf(523.25f, 659.25f)
            PraiseTier.VERY_GOOD -> floatArrayOf(523.25f, 659.25f, 783.99f)
            PraiseTier.EXCELLENT -> floatArrayOf(587.33f, 739.99f, 880.00f, 1174.66f)
            PraiseTier.FANTASTIC -> floatArrayOf(659.25f, 830.61f, 987.77f, 1318.51f)
            PraiseTier.AMAZING -> floatArrayOf(523.25f, 659.25f, 783.99f, 1046.50f, 1318.51f)
            PraiseTier.PERFECT -> floatArrayOf(587.33f, 783.99f, 987.77f, 1174.66f, 1567.98f)
            PraiseTier.MASTER_SOLVER -> floatArrayOf(523.25f, 659.25f, 783.99f, 1046.50f, 1318.51f, 1567.98f)
        }
        playSequence(notes, noteDur = 0.15f, gap = 0.055f, gain = 0.64f)
    }

    private fun playSequence(freqs: FloatArray, noteDur: Float, gap: Float, gain: Float) {
        val totalDur = (freqs.size - 1) * gap + noteDur + 0.09f
        val totalLen = (sampleRate * totalDur).toInt()
        val mix = FloatArray(totalLen)
        freqs.forEachIndexed { idx, freq ->
            val start = (idx * gap * sampleRate).toInt()
            val nLen = (noteDur * sampleRate).toInt()
            for (i in 0 until nLen) {
                val out = start + i
                if (out >= totalLen) break
                val t = i.toFloat() / sampleRate
                val env = exp(-t * 8.2f) * (t / 0.01f).coerceAtMost(1f)
                val v = (sin(2.0 * PI * freq * t) * 0.34 + sin(2.0 * PI * freq * 2f * t) * 0.11) * env
                mix[out] += v.toFloat()
            }
        }
        val buf = ShortArray(totalLen)
        for (i in 0 until totalLen) {
            buf[i] = (mix[i].coerceIn(-0.98f, 0.98f) * 32767).toInt().toShort()
        }
        playPcm(buf, gain)
    }

    private fun toShort(s: Double): Short =
        (s * 32767.0).toInt().coerceIn(-32767, 32767).toShort()

    fun setTrack(track: BgmTrack) {
        targetTrack = track
    }

    fun startMusic() {
        if (bgmRunning) return
        bgmRunning = true
        bgmThread = thread(start = true, isDaemon = true, name = "zeelux_bgm") {
            val menuBuf = buildLoop(BgmTrack.MAIN_MENU)
            val gameBuf = buildLoop(BgmTrack.GAMEPLAY)
            val victoryBuf = buildLoop(BgmTrack.VICTORY)
            val map = mapOf(
                BgmTrack.MAIN_MENU to menuBuf,
                BgmTrack.GAMEPLAY to gameBuf,
                BgmTrack.VICTORY to victoryBuf,
            )

            var track: AudioTrack? = null
            var offset = 0
            val chunk = 1024

            try {
                while (bgmRunning) {
                    val targetGain = computeGain(musicVolume, musicEnabled) * 0.56f
                    if (bgmPaused || targetGain <= 0.004f) {
                        track?.let { runCatching { it.pause() } }
                        Thread.sleep(150L)
                        continue
                    }

                    if (track == null) {
                        val minBuf = AudioTrack.getMinBufferSize(
                            sampleRate,
                            AudioFormat.CHANNEL_OUT_MONO,
                            AudioFormat.ENCODING_PCM_16BIT,
                        ).coerceAtLeast(4096)
                        track = AudioTrack.Builder()
                            .setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_GAME)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                    .build()
                            )
                            .setAudioFormat(
                                AudioFormat.Builder()
                                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                    .setSampleRate(sampleRate)
                                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                    .build()
                            )
                            .setBufferSizeInBytes(minBuf)
                            .setTransferMode(AudioTrack.MODE_STREAM)
                            .build()
                        track.play()
                    } else if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                        track.play()
                    }

                    if (currentTrack != targetTrack) {
                        fadeGain = (fadeGain - 0.14f).coerceAtLeast(0f)
                        if (fadeGain <= 0.01f) {
                            currentTrack = targetTrack
                            offset = 0
                        }
                    } else if (fadeGain < 1f) {
                        fadeGain = (fadeGain + 0.10f).coerceAtMost(1f)
                    }

                    val buf = map.getValue(currentTrack)
                    if (offset >= buf.size) offset = 0
                    val count = minOf(chunk, buf.size - offset)
                    track.setVolume((targetGain * fadeGain).coerceIn(0f, 1f))
                    track.write(buf, offset, count)
                    offset += count
                }
            } catch (_: Throwable) {
                // Safe no-op on JVM / Robolectric headless environments
            } finally {
                runCatching {
                    track?.stop()
                    track?.release()
                }
            }
        }
    }

    private fun buildLoop(bgm: BgmTrack): ShortArray {
        val (noteDur, notes, bass, decay) = when (bgm) {
            BgmTrack.MAIN_MENU -> LoopSpec(
                noteDur = 0.66f,
                notes = floatArrayOf(
                    293.66f, 369.99f, 440.00f, 554.37f, 440.00f, 369.99f, 659.25f, 554.37f,
                    246.94f, 369.99f, 440.00f, 493.88f, 587.33f, 493.88f, 440.00f, 369.99f,
                    196.00f, 293.66f, 369.99f, 440.00f, 587.33f, 440.00f, 369.99f, 293.66f,
                    220.00f, 329.63f, 440.00f, 554.37f, 493.88f, 440.00f, 369.99f, 329.63f,
                ),
                bass = floatArrayOf(146.83f, 123.47f, 98.00f, 110.00f),
                decay = 3.2f,
            )
            BgmTrack.GAMEPLAY -> LoopSpec(
                noteDur = 0.48f,
                notes = floatArrayOf(
                    261.63f, 329.63f, 392.00f, 493.88f, 392.00f, 523.25f, 392.00f, 329.63f,
                    220.00f, 261.63f, 329.63f, 392.00f, 440.00f, 392.00f, 329.63f, 261.63f,
                    174.61f, 220.00f, 261.63f, 329.63f, 349.23f, 329.63f, 261.63f, 220.00f,
                    196.00f, 246.94f, 293.66f, 392.00f, 440.00f, 392.00f, 293.66f, 246.94f,
                ),
                bass = floatArrayOf(130.81f, 110.00f, 87.31f, 98.00f),
                decay = 4.4f,
            )
            BgmTrack.VICTORY -> LoopSpec(
                noteDur = 0.45f,
                notes = floatArrayOf(
                    392.00f, 493.88f, 587.33f, 783.99f, 587.33f, 493.88f, 783.99f, 987.77f,
                    293.66f, 369.99f, 440.00f, 587.33f, 739.99f, 587.33f, 440.00f, 587.33f,
                ),
                bass = floatArrayOf(196.00f, 146.83f),
                decay = 3.6f,
            )
        }

        val totalLen = (sampleRate * noteDur * notes.size).toInt()
        val mix = FloatArray(totalLen)
        val barLen = totalLen / bass.size
        bass.forEachIndexed { bIdx, root ->
            val start = bIdx * barLen
            val span = ((start + barLen).coerceAtMost(totalLen) - start).coerceAtLeast(1)
            for (i in 0 until span) {
                val t = i.toFloat() / sampleRate
                val pos = i.toFloat() / span
                val env = (pos / 0.08f).coerceAtMost(1f) * ((1f - pos) / 0.08f).coerceAtMost(1f)
                mix[start + i] += ((sin(2.0 * PI * root * t) * 0.09 + sin(2.0 * PI * (root * 1.5) * t) * 0.04) * env).toFloat()
            }
        }
        notes.forEachIndexed { idx, freq ->
            val start = (idx * noteDur * sampleRate).toInt()
            val nLen = (noteDur * 1.35f * sampleRate).toInt()
            for (i in 0 until nLen) {
                val out = (start + i) % totalLen
                val t = i.toFloat() / sampleRate
                val env = exp(-t * decay) * (t / 0.03f).coerceAtMost(1f)
                mix[out] += ((sin(2.0 * PI * freq * t) * 0.14 + sin(2.0 * PI * (freq * 2f) * t) * 0.03) * env).toFloat()
            }
        }

        return ShortArray(totalLen) { i ->
            (mix[i].coerceIn(-0.95f, 0.95f) * 32767).toInt().toShort()
        }
    }

    private data class LoopSpec(
        val noteDur: Float,
        val notes: FloatArray,
        val bass: FloatArray,
        val decay: Float,
    )

    fun setPaused(paused: Boolean) {
        bgmPaused = paused
    }

    fun release() {
        bgmRunning = false
        bgmThread?.interrupt()
        bgmThread = null
    }

    companion object {
        fun computeGain(volume: Float, enabled: Boolean): Float =
            if (!enabled) 0f else volume.coerceIn(0f, 1f)
    }
}
