package com.centimusic.player.playback

import androidx.media3.common.C
import androidx.media3.exoplayer.audio.AudioSink
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Loudness envelope of the audio CentiMusic is actually playing, measured from decoded PCM inside
 * ExoPlayer's audio sink (see [LevelMeteringAudioSink]) — no microphone or RECORD_AUDIO permission.
 *
 * Each [FRAME_US] slice of audio is stored with its presentation timestamp. The sink also reports
 * the timestamp currently coming out of the speaker, so readers get the level being *heard* now,
 * not the level of audio still queued in the output buffer.
 *
 * Writes happen on ExoPlayer's playback thread; reads on the main thread.
 */
object AudioLevelMeter {
    const val FRAME_US = 25_000L
    private const val CAPACITY = 512 // ~12.8 s of history
    private const val FLOOR_DB = -48f

    /** Frequency bands per slice, log-spaced from bass (0) to treble ([BANDS] - 1). */
    const val BANDS = 16
    private const val FFT_N = 512

    private val pts = LongArray(CAPACITY)
    private val levels = FloatArray(CAPACITY)
    private val bandStore = FloatArray(CAPACITY * BANDS)
    /** Per-slice RMS of the left and right channels in dBFS (a full-scale sine reads −3). */
    private val dbL = FloatArray(CAPACITY)
    private val dbR = FloatArray(CAPACITY)

    // Spectrum analysis (playback thread): the last FFT_N mono samples, analysed once per slice.
    private val window = FloatArray(FFT_N) { (0.5 - 0.5 * cos(2.0 * PI * it / (FFT_N - 1))).toFloat() }
    private val ring = FloatArray(FFT_N)
    private var ringPos = 0
    private val re = FloatArray(FFT_N)
    private val im = FloatArray(FFT_N)
    private val sliceBands = FloatArray(BANDS)
    private val bandEdges = IntArray(BANDS + 1)
    private val bandTilt = FloatArray(BANDS)
    private var head = 0 // next write slot
    private var count = 0

    private val consumers = AtomicInteger(0)

    @Volatile var supported = true
        private set

    /** Presentation time currently audible, in the sink's timebase; [C.TIME_UNSET] if unknown. */
    @Volatile var audibleUs = C.TIME_UNSET
        private set

    // Playback-thread state.
    private var encoding = C.ENCODING_INVALID
    private var channels = 0
    private var sampleRate = 0
    private var lastBufferPts = Long.MIN_VALUE
    private var acc = 0.0
    private var accL = 0.0
    private var accR = 0.0
    private var accFrames = 0
    private var accStartUs = 0L

    /** Measuring costs a little CPU, so it only runs while the artwork pulse is on screen. */
    val isActive: Boolean get() = consumers.get() > 0

    fun acquire() {
        consumers.incrementAndGet()
    }

    fun release() {
        if (consumers.decrementAndGet() <= 0) {
            consumers.set(0)
            reset()
        }
    }

    internal fun configure(pcmEncoding: Int, channelCount: Int, rate: Int) {
        encoding = pcmEncoding
        channels = channelCount
        sampleRate = rate
        supported = channelCount > 0 && rate > 0 && pcmEncoding in SUPPORTED
        if (rate > 0) computeBandEdges(rate)
        reset()
    }

    @Synchronized
    internal fun reset() {
        head = 0
        count = 0
        lastBufferPts = Long.MIN_VALUE
        acc = 0.0
        accL = 0.0
        accR = 0.0
        accFrames = 0
        ring.fill(0f)
        ringPos = 0
        audibleUs = C.TIME_UNSET
    }

    internal fun onPosition(positionUs: Long) {
        if (positionUs != AudioSink.CURRENT_POSITION_NOT_SET) audibleUs = positionUs
    }

    /** Called for every handleBuffer; the sink may re-offer a partially consumed buffer, so dedupe by pts. */
    internal fun onBuffer(buffer: ByteBuffer, presentationTimeUs: Long) {
        if (!isActive || !supported || presentationTimeUs == lastBufferPts) return
        lastBufferPts = presentationTimeUs
        val data = buffer.duplicate().order(ByteOrder.nativeOrder())
        val bytesPerSample = when (encoding) {
            C.ENCODING_PCM_16BIT -> 2
            C.ENCODING_PCM_24BIT -> 3
            C.ENCODING_PCM_32BIT, C.ENCODING_PCM_FLOAT -> 4
            else -> return
        }
        val frameBytes = bytesPerSample * channels
        val frames = data.remaining() / frameBytes
        val samplesPerSlice = (sampleRate * FRAME_US / 1_000_000L).toInt().coerceAtLeast(1)
        if (accFrames == 0) accStartUs = presentationTimeUs
        var frameIndex = 0
        while (frameIndex < frames) {
            var mono = 0.0
            var left = 0.0
            var right = 0.0
            for (c in 0 until channels) {
                val v = readSample(data)
                mono += v
                if (c == 0) left = v
                if (c == 1) right = v
            }
            if (channels == 1) right = left
            mono /= channels
            accL += left * left
            accR += right * right
            ring[ringPos] = mono.toFloat()
            ringPos = (ringPos + 1) % FFT_N
            acc += mono * mono
            accFrames++
            frameIndex++
            if (accFrames >= samplesPerSlice) {
                analyseSpectrum()
                push(accStartUs, toLevel(sqrt(acc / accFrames)), sliceBands, toDb(sqrt(accL / accFrames)), toDb(sqrt(accR / accFrames)))
                acc = 0.0
                accL = 0.0
                accR = 0.0
                accFrames = 0
                accStartUs = presentationTimeUs + frameIndex * 1_000_000L / sampleRate
            }
        }
    }

    private fun readSample(b: ByteBuffer): Double = when (encoding) {
        C.ENCODING_PCM_16BIT -> b.short / 32768.0
        C.ENCODING_PCM_FLOAT -> b.float.toDouble()
        C.ENCODING_PCM_32BIT -> b.int / 2147483648.0
        else -> { // 24-bit little endian
            val lo = b.get().toInt() and 0xFF
            val mid = b.get().toInt() and 0xFF
            val hi = b.get().toInt()
            ((hi shl 16) or (mid shl 8) or lo) / 8388608.0
        }
    }

    /** RMS → 0..1 on a dB scale, which matches perceived loudness far better than linear RMS. */
    private fun toLevel(rms: Double): Float {
        if (rms <= 1e-6) return 0f
        val db = 20f * log10(rms).toFloat()
        return ((db - FLOOR_DB) / -FLOOR_DB).coerceIn(0f, 1f)
    }

    private fun toDb(rms: Double): Float = if (rms <= 1e-6) SILENT_DB else (20.0 * log10(rms)).toFloat().coerceAtLeast(SILENT_DB)

    @Synchronized
    private fun push(timeUs: Long, level: Float, bands: FloatArray, leftDb: Float, rightDb: Float) {
        pts[head] = timeUs
        levels[head] = level
        dbL[head] = leftDb
        dbR[head] = rightDb
        bands.copyInto(bandStore, head * BANDS)
        head = (head + 1) % CAPACITY
        if (count < CAPACITY) count++
    }

    /**
     * Fills [out] with the most recent levels that are already audible (oldest first), skipping
     * anything older than [notBeforeUs]. Returns how many slots were filled from the right.
     */
    @Synchronized
    fun snapshot(out: FloatArray, notBeforeUs: Long = Long.MIN_VALUE): Int {
        out.fill(0f)
        val now = audibleUs
        if (now == C.TIME_UNSET || count == 0) return 0
        var filled = 0
        var i = (head - 1 + CAPACITY) % CAPACITY
        var seen = 0
        while (seen < count && filled < out.size) {
            val t = pts[i]
            if (t < notBeforeUs) break
            if (t <= now) {
                out[out.size - 1 - filled] = levels[i]
                filled++
            }
            i = (i - 1 + CAPACITY) % CAPACITY
            seen++
        }
        return filled
    }

    /**
     * Copies the frequency bands of the newest slice that is already audible into [out] (size
     * [BANDS], 0..1 each). Returns false when nothing audible has been measured.
     */
    @Synchronized
    fun snapshotBands(out: FloatArray, notBeforeUs: Long = Long.MIN_VALUE): Boolean {
        val now = audibleUs
        if (now == C.TIME_UNSET || count == 0) return false
        var i = (head - 1 + CAPACITY) % CAPACITY
        var seen = 0
        while (seen < count) {
            val t = pts[i]
            if (t < notBeforeUs) return false
            if (t <= now) {
                bandStore.copyInto(out, 0, i * BANDS, i * BANDS + minOf(BANDS, out.size))
                return true
            }
            i = (i - 1 + CAPACITY) % CAPACITY
            seen++
        }
        return false
    }

    /**
     * Writes the RMS level of the left ([out] 0) and right ([out] 1) channels, in dBFS, of the
     * newest slice that is already audible. Mono files report the same level on both. Returns
     * false when nothing audible has been measured.
     */
    @Synchronized
    fun snapshotStereo(out: FloatArray): Boolean {
        val now = audibleUs
        if (now == C.TIME_UNSET || count == 0) return false
        var i = (head - 1 + CAPACITY) % CAPACITY
        var seen = 0
        while (seen < count) {
            if (pts[i] <= now) {
                out[0] = dbL[i]
                out[1] = dbR[i]
                return true
            }
            i = (i - 1 + CAPACITY) % CAPACITY
            seen++
        }
        return false
    }

    /** Log-spaced FFT bin ranges from ~40 Hz to ~16 kHz, each at least one bin wide. */
    private fun computeBandEdges(rate: Int) {
        val binHz = rate.toFloat() / FFT_N
        val maxBin = minOf(FFT_N / 2 - 1, (16_000f / binHz).toInt())
        val lo = ln(40f.coerceAtLeast(binHz))
        val hi = ln(maxBin * binHz)
        var prev = 1
        bandEdges[0] = 1
        for (b in 1..BANDS) {
            val f = kotlin.math.exp(lo + (hi - lo) * b / BANDS)
            val bin = (f / binHz).toInt().coerceAtLeast(prev + 1).coerceAtMost(maxBin + 1)
            bandEdges[b] = bin
            prev = bin
        }
        // Music has far less energy up top; lift the treble so every band can move.
        for (b in 0 until BANDS) {
            val centre = (bandEdges[b] + bandEdges[b + 1]) * 0.5f * binHz
            bandTilt[b] = (3f * (ln(centre / 250f) / ln(2f))).coerceIn(0f, 15f)
        }
    }

    /** Hann-windowed FFT of the last [FFT_N] samples → [sliceBands] on a dB scale. */
    private fun analyseSpectrum() {
        for (k in 0 until FFT_N) {
            re[k] = ring[(ringPos + k) % FFT_N] * window[k]
            im[k] = 0f
        }
        fft(re, im)
        val ref = FFT_N / 4f // magnitude of a full-scale sine through the Hann window
        for (b in 0 until BANDS) {
            var peak = 0f
            val end = bandEdges[b + 1].coerceAtMost(FFT_N / 2)
            for (k in bandEdges[b] until end) {
                val m = re[k] * re[k] + im[k] * im[k]
                if (m > peak) peak = m
            }
            val mag = sqrt(peak) / ref
            sliceBands[b] = if (mag <= 1e-6f) 0f else {
                val db = 20f * log10(mag) + bandTilt[b]
                ((db - BAND_FLOOR_DB) / -BAND_FLOOR_DB).coerceIn(0f, 1f)
            }
        }
    }

    /** In-place iterative radix-2 FFT; [r] and [i] have length [FFT_N]. */
    private fun fft(r: FloatArray, i: FloatArray) {
        val n = r.size
        var j = 0
        for (k in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
            j = j xor bit
            if (k < j) {
                val tr = r[k]; r[k] = r[j]; r[j] = tr
                val ti = i[k]; i[k] = i[j]; i[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val ang = -2.0 * PI / len
            val wr = cos(ang).toFloat()
            val wi = sin(ang).toFloat()
            var s = 0
            while (s < n) {
                var cr = 1f
                var ci = 0f
                for (k in 0 until len / 2) {
                    val a = s + k
                    val b = a + len / 2
                    val xr = r[b] * cr - i[b] * ci
                    val xi = r[b] * ci + i[b] * cr
                    r[b] = r[a] - xr; i[b] = i[a] - xi
                    r[a] += xr; i[a] += xi
                    val ncr = cr * wr - ci * wi
                    ci = cr * wi + ci * wr
                    cr = ncr
                }
                s += len
            }
            len = len shl 1
        }
    }

    private const val BAND_FLOOR_DB = -54f
    const val SILENT_DB = -96f

    private val SUPPORTED = setOf(C.ENCODING_PCM_16BIT, C.ENCODING_PCM_24BIT, C.ENCODING_PCM_32BIT, C.ENCODING_PCM_FLOAT)
}
