package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.InstrumentType
import com.example.data.MusicalScale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Pure Kotlin polyphonic musical synthesizer engine using real-time DSP synthesis
 * (Karplus-Strong plucked guitar strings, additive piano, kalimba, bansuri flute,
 * tabla percussion, lo-fi Rhodes bell, synth pad, 8-bit chiptune, music box).
 * Pre-renders cached PCM buffers per note for zero-latency keystroke playback
 * and mixes up to 14 simultaneous voices with optional echo delay tail.
 */
class SoundSynthEngine {

    private val sampleRate = 22050
    private val maxVoices = 14
    private val echoDelaySamples = (sampleRate * 0.24).toInt()
    private val echoBuffer = FloatArray(echoDelaySamples)
    private var echoWritePos = 0

    private val noteCache = LinkedHashMap<String, FloatArray>(80, 0.75f, true)
    private val pendingVoices = ConcurrentLinkedQueue<ActiveVoice>()
    private val activeVoices = ArrayList<ActiveVoice>(maxVoices)

    @Volatile private var running = false
    @Volatile private var audioThread: Thread? = null
    @Volatile private var echoEnabled = true
    @Volatile private var vinylEnabled = false
    @Volatile private var masterVolume = 0.85f
    @Volatile private var muted = false

    private val _audioEnergy = MutableStateFlow(0f)
    val audioEnergy: StateFlow<Float> = _audioEnergy.asStateFlow()

    private val _lastNoteName = MutableStateFlow("♪")
    val lastNoteName: StateFlow<String> = _lastNoteName.asStateFlow()

    private class ActiveVoice(
        val samples: FloatArray,
        var pos: Int = 0,
        val gain: Float = 1f
    )

    companion object {
        private val NOTE_NAMES = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

        fun midiToFreq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

        fun noteIndexToMidi(noteIndex: Int, scale: MusicalScale, octaveBoost: Int = 0): Int {
            val semi = scale.semitones
            val safeIdx = ((noteIndex % semi.size) + semi.size) % semi.size
            val baseMidi = 60 // C4
            return (baseMidi + semi[safeIdx] + (octaveBoost * 12)).coerceIn(36, 96)
        }

        fun noteNameFor(noteIndex: Int, scale: MusicalScale): String {
            val midi = noteIndexToMidi(noteIndex, scale)
            val name = NOTE_NAMES[midi % 12]
            val oct = (midi / 12) - 1
            return "$name$oct"
        }

        /**
         * Deterministic musical mapping so typing any letter always sounds harmonious.
         */
        fun keyToNoteIndex(key: String, scale: MusicalScale): Int {
            if (key.isEmpty()) return 0
            val ch = key[0].lowercaseChar()
            val keyboardOrder = "qwertyuiopasdfghjklzxcvbnm0123456789"
            val idx = keyboardOrder.indexOf(ch)
            return if (idx >= 0) {
                idx % scale.semitones.size
            } else {
                // Bangla & punctuation Unicode deterministic melodic mapping
                abs(ch.code) % scale.semitones.size
            }
        }
    }

    fun updateSettings(volume: Float, muted: Boolean, echo: Boolean, vinyl: Boolean) {
        this.masterVolume = volume.coerceIn(0f, 1f)
        this.muted = muted
        this.echoEnabled = echo
        this.vinylEnabled = vinyl
    }

    fun ensureStarted() {
        if (running) return
        synchronized(this) {
            if (running) return
            running = true
            audioThread = Thread({ runMixerLoop() }, "MelodySynthMixer").apply {
                priority = Thread.MAX_PRIORITY
                isDaemon = true
                start()
            }
        }
    }

    fun playNote(
        noteIndex: Int,
        instrument: InstrumentType,
        scale: MusicalScale,
        gain: Float = 0.8f,
        octaveShift: Int = 0
    ) {
        if (muted || masterVolume <= 0.01f) return
        ensureStarted()
        val midi = noteIndexToMidi(noteIndex, scale, octaveShift)
        val name = "${NOTE_NAMES[midi % 12]}${(midi / 12) - 1}"
        _lastNoteName.value = name
        val pcm = getOrRenderNote(instrument, midi, sampleRate)
        pendingVoices.offer(ActiveVoice(pcm, 0, gain.coerceIn(0.1f, 1.2f)))
    }

    fun playChord(
        rootNoteIndex: Int,
        instrument: InstrumentType,
        scale: MusicalScale,
        gain: Float = 0.55f
    ) {
        if (muted || masterVolume <= 0.01f) return
        ensureStarted()
        val offsets = intArrayOf(0, 2, 4)
        offsets.forEachIndexed { idx, step ->
            val midi = noteIndexToMidi(rootNoteIndex + step, scale)
            val pcm = getOrRenderNote(instrument, midi, sampleRate)
            // Tiny strum delay offset (negative start) gives authentic guitar strum feel
            val voice = ActiveVoice(pcm, pos = -(idx * (sampleRate * 0.022).toInt()), gain = gain * (1f - idx * 0.08f))
            pendingVoices.offer(voice)
        }
        val name = noteNameFor(rootNoteIndex, scale)
        _lastNoteName.value = "$name chord"
    }

    fun playArpeggio(
        startNoteIndex: Int,
        instrument: InstrumentType,
        scale: MusicalScale
    ) {
        if (muted || masterVolume <= 0.01f) return
        ensureStarted()
        intArrayOf(0, 2, 4, 5).forEachIndexed { idx, step ->
            val midi = noteIndexToMidi(startNoteIndex + step, scale)
            val pcm = getOrRenderNote(instrument, midi, sampleRate)
            pendingVoices.offer(
                ActiveVoice(
                    pcm,
                    pos = -(idx * (sampleRate * 0.055).toInt()),
                    gain = 0.55f
                )
            )
        }
        _lastNoteName.value = "♫ Arp"
    }

    fun playBassDrop(instrument: InstrumentType, scale: MusicalScale) {
        if (muted || masterVolume <= 0.01f) return
        ensureStarted()
        val midi = noteIndexToMidi(0, scale, octaveBoost = -1)
        val pcm = getOrRenderNote(instrument, midi, sampleRate)
        pendingVoices.offer(ActiveVoice(pcm, 0, 0.9f))
        _lastNoteName.value = "Bass"
    }

    fun playDrumHit(type: DrumType, gain: Float = 0.55f) {
        if (muted || masterVolume <= 0.01f) return
        ensureStarted()
        val pcm = getOrRenderDrum(type, sampleRate)
        pendingVoices.offer(ActiveVoice(pcm, 0, gain))
    }

    enum class DrumType { KICK, HAT, SNARE }

    fun getOrRenderNote(instrument: InstrumentType, midi: Int, sr: Int): FloatArray {
        val key = "${instrument.id}_${midi}_$sr"
        synchronized(noteCache) {
            noteCache[key]?.let { return it }
        }
        val rendered = synthesizeInstrumentNote(instrument, midiToFreq(midi), sr)
        synchronized(noteCache) {
            if (noteCache.size > 96) {
                val iter = noteCache.entries.iterator()
                if (iter.hasNext()) {
                    iter.next()
                    iter.remove()
                }
            }
            noteCache[key] = rendered
        }
        return rendered
    }

    fun getOrRenderDrum(type: DrumType, sr: Int): FloatArray {
        val key = "drum_${type.name}_$sr"
        synchronized(noteCache) {
            noteCache[key]?.let { return it }
        }
        val rendered = synthesizeDrum(type, sr)
        synchronized(noteCache) {
            noteCache[key] = rendered
        }
        return rendered
    }

    private fun runMixerLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(1024)

        val chunkSize = 512
        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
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
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            running = false
            return
        }

        val outBuf = ShortArray(chunkSize)
        val rng = Random(42)
        try {
            track.play()
            while (running) {
                // Drain newly triggered voices
                while (true) {
                    val v = pendingVoices.poll() ?: break
                    if (activeVoices.size >= maxVoices) {
                        activeVoices.removeAt(0)
                    }
                    activeVoices.add(v)
                }

                var peak = 0f
                val hasWork = activeVoices.isNotEmpty() || echoEnabled || vinylEnabled
                if (hasWork) {
                    for (i in 0 until chunkSize) {
                        var sum = 0f
                        var idx = activeVoices.size - 1
                        while (idx >= 0) {
                            val v = activeVoices[idx]
                            if (v.pos >= 0) {
                                if (v.pos < v.samples.size) {
                                    sum += v.samples[v.pos] * v.gain
                                } else {
                                    activeVoices.removeAt(idx)
                                    idx--
                                    continue
                                }
                            }
                            v.pos++
                            idx--
                        }

                        if (echoEnabled) {
                            val delayed = echoBuffer[echoWritePos]
                            echoBuffer[echoWritePos] = sum + delayed * 0.28f
                            sum += delayed * 0.22f
                            echoWritePos = (echoWritePos + 1) % echoDelaySamples
                        }

                        if (vinylEnabled && (activeVoices.isNotEmpty() || abs(sum) > 0.002f)) {
                            val crackle = if (rng.nextInt(1800) == 0) (rng.nextFloat() - 0.5f) * 0.05f else 0f
                            sum += crackle + (rng.nextFloat() - 0.5f) * 0.004f
                        }

                        val shaped = tanh((sum * masterVolume).toDouble()).toFloat()
                        val absVal = abs(shaped)
                        if (absVal > peak) peak = absVal
                        outBuf[i] = (shaped * 31000f).toInt().coerceIn(-32768, 32767).toShort()
                    }
                } else {
                    outBuf.fill(0)
                }

                val smooth = _audioEnergy.value * 0.65f + peak * 0.35f
                _audioEnergy.value = if (smooth < 0.01f) 0f else smooth
                track.write(outBuf, 0, chunkSize)
            }
        } catch (_: Throwable) {
            // AudioTrack interrupted during teardown
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Throwable) {
            }
        }
    }

    fun release() {
        running = false
        audioThread?.interrupt()
        audioThread = null
    }

    /**
     * Synthesizes a single realistic note for the selected instrument.
     */
    private fun synthesizeInstrumentNote(
        instrument: InstrumentType,
        freq: Double,
        sr: Int
    ): FloatArray {
        val durationSec = when (instrument) {
            InstrumentType.TABLA_DRUM -> 0.42
            InstrumentType.CHIPTUNE_8BIT -> 0.36
            InstrumentType.ACOUSTIC_GUITAR -> 0.95
            InstrumentType.ELECTRIC_GUITAR -> 0.85
            InstrumentType.GRAND_PIANO -> 0.85
            InstrumentType.KALIMBA -> 0.78
            InstrumentType.LOFI_RHODES -> 0.92
            InstrumentType.BANSURI_FLUTE -> 0.72
            InstrumentType.SYNTH_PAD -> 0.88
            InstrumentType.MUSIC_BOX -> 0.90
        }
        val length = (sr * durationSec).toInt()
        return when (instrument) {
            InstrumentType.ACOUSTIC_GUITAR -> karplusStrongGuitar(freq, length, sr, decay = 0.994f, bright = false)
            InstrumentType.ELECTRIC_GUITAR -> karplusStrongGuitar(freq, length, sr, decay = 0.996f, bright = true)
            InstrumentType.GRAND_PIANO -> additivePiano(freq, length, sr)
            InstrumentType.KALIMBA -> kalimbaTone(freq, length, sr)
            InstrumentType.LOFI_RHODES -> rhodesBell(freq, length, sr)
            InstrumentType.BANSURI_FLUTE -> bansuriFlute(freq, length, sr)
            InstrumentType.SYNTH_PAD -> warmSynth(freq, length, sr)
            InstrumentType.TABLA_DRUM -> tablaStroke(freq, length, sr)
            InstrumentType.CHIPTUNE_8BIT -> chiptunePulse(freq, length, sr)
            InstrumentType.MUSIC_BOX -> musicBoxChime(freq, length, sr)
        }
    }

    private fun karplusStrongGuitar(
        freq: Double,
        length: Int,
        sr: Int,
        decay: Float,
        bright: Boolean
    ): FloatArray {
        val period = (sr / freq).toInt().coerceAtLeast(2)
        val ring = FloatArray(period)
        val rng = Random((freq * 100).toInt())
        // Warm plucked excitation burst
        var prev = 0f
        for (i in 0 until period) {
            val white = rng.nextFloat() * 2f - 1f
            ring[i] = if (bright) white else (white * 0.55f + prev * 0.45f)
            prev = white
        }
        val out = FloatArray(length)
        var idx = 0
        for (i in 0 until length) {
            val nextIdx = (idx + 1) % period
            val sample = ring[idx]
            val filtered = 0.5f * (ring[idx] + ring[nextIdx]) * decay
            ring[idx] = filtered
            idx = nextIdx
            val env = exp(-i.toDouble() / (sr * (if (bright) 0.55 else 0.48))).toFloat()
            val body = if (bright) tanh((sample * 2.1).toDouble()).toFloat() * 0.72f else sample * 0.92f
            out[i] = body * env
        }
        applyFadeOut(out, (sr * 0.04).toInt())
        return out
    }

    private fun additivePiano(freq: Double, length: Int, sr: Int): FloatArray {
        val out = FloatArray(length)
        val twoPiF = 2.0 * PI * freq / sr
        for (i in 0 until length) {
            val t = i.toDouble() / sr
            val attack = (i / (sr * 0.008).coerceAtLeast(1.0)).coerceAtMost(1.0)
            val env = attack * exp(-t * 4.2)
            val h1 = sin(twoPiF * i) * 0.62
            val h2 = sin(twoPiF * 2.0 * i) * 0.24 * exp(-t * 3.0)
            val h3 = sin(twoPiF * 3.0 * i) * 0.11 * exp(-t * 6.5)
            val h4 = sin(twoPiF * 4.0 * i) * 0.05 * exp(-t * 9.0)
            out[i] = ((h1 + h2 + h3 + h4) * env).toFloat()
        }
        applyFadeOut(out, (sr * 0.04).toInt())
        return out
    }

    private fun kalimbaTone(freq: Double, length: Int, sr: Int): FloatArray {
        val out = FloatArray(length)
        val twoPiF = 2.0 * PI * freq / sr
        for (i in 0 until length) {
            val t = i.toDouble() / sr
            val attack = (i / (sr * 0.004).coerceAtLeast(1.0)).coerceAtMost(1.0)
            val fund = sin(twoPiF * i) * exp(-t * 4.8)
            val tine = sin(twoPiF * 2.96 * i) * 0.22 * exp(-t * 14.0)
            out[i] = ((fund * 0.8 + tine) * attack).toFloat()
        }
        applyFadeOut(out, (sr * 0.03).toInt())
        return out
    }

    private fun rhodesBell(freq: Double, length: Int, sr: Int): FloatArray {
        val out = FloatArray(length)
        val twoPiF = 2.0 * PI * freq / sr
        for (i in 0 until length) {
            val t = i.toDouble() / sr
            val attack = (i / (sr * 0.012).coerceAtLeast(1.0)).coerceAtMost(1.0)
            val tremolo = 0.86 + 0.14 * sin(2.0 * PI * 4.5 * t)
            val mod = sin(twoPiF * 2.0 * i) * 0.35 * exp(-t * 6.0)
            val sig = sin(twoPiF * i + mod) * exp(-t * 3.1)
            out[i] = (sig * attack * tremolo * 0.82).toFloat()
        }
        applyFadeOut(out, (sr * 0.04).toInt())
        return out
    }

    private fun bansuriFlute(freq: Double, length: Int, sr: Int): FloatArray {
        val out = FloatArray(length)
        val rng = Random(7)
        val twoPiF = 2.0 * PI * freq / sr
        for (i in 0 until length) {
            val t = i.toDouble() / sr
            val attack = (i / (sr * 0.055).coerceAtLeast(1.0)).coerceAtMost(1.0)
            val release = exp(-((t - 0.18).coerceAtLeast(0.0)) * 4.8)
            val vibrato = 1.0 + 0.008 * sin(2.0 * PI * 5.2 * t)
            val tone = sin(twoPiF * i * vibrato) * 0.65 + sin(twoPiF * 2.0 * i * vibrato) * 0.14
            val breath = (rng.nextFloat() * 2f - 1f) * 0.06 * exp(-t * 4.0)
            out[i] = ((tone + breath) * attack * release).toFloat()
        }
        applyFadeOut(out, (sr * 0.05).toInt())
        return out
    }

    private fun warmSynth(freq: Double, length: Int, sr: Int): FloatArray {
        val out = FloatArray(length)
        for (i in 0 until length) {
            val t = i.toDouble() / sr
            val attack = (i / (sr * 0.035).coerceAtLeast(1.0)).coerceAtMost(1.0)
            val env = attack * exp(-t * 2.9)
            val p1 = (t * freq) % 1.0
            val p2 = (t * freq * 1.007) % 1.0
            val tri1 = 1.0 - 4.0 * abs(p1 - 0.5)
            val tri2 = 1.0 - 4.0 * abs(p2 - 0.5)
            val sine = sin(2.0 * PI * freq * t)
            out[i] = ((tri1 * 0.35 + tri2 * 0.35 + sine * 0.35) * env * 0.72).toFloat()
        }
        applyFadeOut(out, (sr * 0.05).toInt())
        return out
    }

    private fun tablaStroke(freq: Double, length: Int, sr: Int): FloatArray {
        val out = FloatArray(length)
        val rng = Random(19)
        var phase = 0.0
        for (i in 0 until length) {
            val t = i.toDouble() / sr
            val pitchDrop = freq * (0.62 + 0.55 * exp(-t * 22.0))
            phase += 2.0 * PI * pitchDrop / sr
            val body = sin(phase) * exp(-t * 9.5)
            val rim = (rng.nextFloat() * 2f - 1f) * exp(-t * 48.0) * 0.32
            out[i] = ((body * 0.85 + rim)).toFloat()
        }
        applyFadeOut(out, (sr * 0.025).toInt())
        return out
    }

    private fun chiptunePulse(freq: Double, length: Int, sr: Int): FloatArray {
        val out = FloatArray(length)
        for (i in 0 until length) {
            val t = i.toDouble() / sr
            val phase = (t * freq) % 1.0
            val pulse = if (phase < 0.25) 0.55 else -0.55
            val env = exp(-t * 6.5)
            out[i] = (pulse * env * 0.72).toFloat()
        }
        applyFadeOut(out, (sr * 0.02).toInt())
        return out
    }

    private fun musicBoxChime(freq: Double, length: Int, sr: Int): FloatArray {
        val out = FloatArray(length)
        val f = freq * 2.0
        val twoPiF = 2.0 * PI * f / sr
        for (i in 0 until length) {
            val t = i.toDouble() / sr
            val attack = (i / (sr * 0.002).coerceAtLeast(1.0)).coerceAtMost(1.0)
            val sig = sin(twoPiF * i) * 0.55 * exp(-t * 4.5) +
                sin(twoPiF * 2.75 * i) * 0.22 * exp(-t * 10.0) +
                sin(twoPiF * 5.0 * i) * 0.1 * exp(-t * 18.0)
            out[i] = (sig * attack).toFloat()
        }
        applyFadeOut(out, (sr * 0.04).toInt())
        return out
    }

    private fun synthesizeDrum(type: DrumType, sr: Int): FloatArray {
        val dur = when (type) {
            DrumType.KICK -> 0.22
            DrumType.SNARE -> 0.16
            DrumType.HAT -> 0.07
        }
        val length = (sr * dur).toInt()
        val out = FloatArray(length)
        val rng = Random(type.ordinal * 31 + 5)
        var phase = 0.0
        for (i in 0 until length) {
            val t = i.toDouble() / sr
            out[i] = when (type) {
                DrumType.KICK -> {
                    val f = 48.0 + 115.0 * exp(-t * 34.0)
                    phase += 2.0 * PI * f / sr
                    (sin(phase) * exp(-t * 16.0) * 0.9).toFloat()
                }
                DrumType.SNARE -> {
                    val tone = sin(2.0 * PI * 190.0 * t) * exp(-t * 28.0) * 0.45
                    val noise = (rng.nextFloat() * 2f - 1f) * exp(-t * 24.0) * 0.55
                    (tone + noise).toFloat()
                }
                DrumType.HAT -> {
                    val noise = (rng.nextFloat() * 2f - 1f) * exp(-t * 58.0) * 0.35
                    noise.toFloat()
                }
            }
        }
        return out
    }

    private fun applyFadeOut(buffer: FloatArray, fadeSamples: Int) {
        val count = fadeSamples.coerceAtMost(buffer.size / 2)
        val start = buffer.size - count
        for (i in 0 until count) {
            val mult = 1f - (i.toFloat() / count.toFloat())
            buffer[start + i] *= mult
        }
    }
}
