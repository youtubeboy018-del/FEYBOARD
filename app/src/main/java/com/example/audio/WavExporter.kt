package com.example.audio

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.InstrumentType
import com.example.data.MelodyNote
import com.example.data.MusicalScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.tanh

data class ExportResult(
    val success: Boolean,
    val displayPath: String,
    val shareFile: File? = null,
    val error: String? = null
)

/**
 * Renders any recorded typing melody into a real 16-bit PCM WAV ringtone file,
 * optionally adding studio echo tail and lo-fi backing drums, then exports it to
 * MediaStore Ringtones/ (API 29+) or app storage for sharing.
 */
object WavExporter {

    private const val SAMPLE_RATE = 22050

    suspend fun renderAndExportRingtone(
        context: Context,
        synth: SoundSynthEngine,
        title: String,
        notes: List<MelodyNote>,
        instrument: InstrumentType,
        scale: MusicalScale,
        bpm: Int,
        includeEcho: Boolean,
        includeDrums: Boolean
    ): ExportResult = withContext(Dispatchers.IO) {
        try {
            if (notes.isEmpty()) {
                return@withContext ExportResult(false, "", error = "No notes recorded yet.")
            }
            val safeName = title.lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "melody_ringtone" }
                .take(28)
            val fileName = "${safeName}_${System.currentTimeMillis() % 10000}.wav"

            val wavBytes = renderWavBytes(
                synth = synth,
                notes = notes,
                instrument = instrument,
                scale = scale,
                bpm = bpm,
                includeEcho = includeEcho,
                includeDrums = includeDrums
            )

            // Always save a shareable copy in cache/melodies/
            val shareDir = File(context.cacheDir, "melodies").apply { mkdirs() }
            val shareFile = File(shareDir, fileName)
            FileOutputStream(shareFile).use { it.write(wavBytes) }

            val displayPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
                    put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_RINGTONES}/FEYBOARD")
                    put(MediaStore.Audio.Media.IS_RINGTONE, 1)
                    put(MediaStore.Audio.Media.IS_NOTIFICATION, 1)
                    put(MediaStore.Audio.Media.TITLE, title)
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { it.write(wavBytes) }
                    values.clear()
                    values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    "Ringtones/FEYBOARD/$fileName"
                } else {
                    shareFile.name
                }
            } else {
                val appDir = File(context.getExternalFilesDir(Environment.DIRECTORY_RINGTONES), "FEYBOARD")
                    .apply { mkdirs() }
                val dest = File(appDir, fileName)
                FileOutputStream(dest).use { it.write(wavBytes) }
                "FEYBOARD/$fileName"
            }

            ExportResult(true, displayPath, shareFile)
        } catch (t: Throwable) {
            ExportResult(false, "", error = t.message ?: "Export failed")
        }
    }

    fun shareWavFile(context: Context, file: File, title: String) {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/wav"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "$title - FEYBOARD Ringtone")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Share Ringtone")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    private fun renderWavBytes(
        synth: SoundSynthEngine,
        notes: List<MelodyNote>,
        instrument: InstrumentType,
        scale: MusicalScale,
        bpm: Int,
        includeEcho: Boolean,
        includeDrums: Boolean
    ): ByteArray {
        val speedScale = 112f / bpm.coerceIn(60, 180)
        val lastScaledMs = (notes.last().timeOffsetMs * speedScale).toLong()
        val totalDurationMs = (lastScaledMs + 1400L).coerceIn(1800L, 25000L)
        val totalSamples = ((totalDurationMs / 1000.0) * SAMPLE_RATE).toInt()
        val mix = FloatArray(totalSamples)

        // Mix melody notes
        notes.forEach { note ->
            val startIdx = (((note.timeOffsetMs * speedScale) / 1000.0) * SAMPLE_RATE).toInt()
            if (note.isChord) {
                intArrayOf(0, 2, 4).forEachIndexed { cIdx, step ->
                    val midi = SoundSynthEngine.noteIndexToMidi(note.noteIndex + step, scale)
                    val pcm = synth.getOrRenderNote(instrument, midi, SAMPLE_RATE)
                    val strum = startIdx + (cIdx * SAMPLE_RATE * 0.022).toInt()
                    mixInto(mix, pcm, strum, 0.42f)
                }
            } else {
                val midi = SoundSynthEngine.noteIndexToMidi(note.noteIndex, scale)
                val pcm = synth.getOrRenderNote(instrument, midi, SAMPLE_RATE)
                mixInto(mix, pcm, startIdx, 0.72f)
            }
        }

        // Optional backing drum beat loop synced to BPM
        if (includeDrums) {
            val beatSamples = ((60.0 / bpm.coerceIn(60, 180)) * SAMPLE_RATE).toInt()
            val kick = synth.getOrRenderDrum(SoundSynthEngine.DrumType.KICK, SAMPLE_RATE)
            val hat = synth.getOrRenderDrum(SoundSynthEngine.DrumType.HAT, SAMPLE_RATE)
            val snare = synth.getOrRenderDrum(SoundSynthEngine.DrumType.SNARE, SAMPLE_RATE)
            var beatIndex = 0
            var pos = 0
            while (pos < totalSamples - beatSamples / 2) {
                when (beatIndex % 4) {
                    0, 2 -> mixInto(mix, kick, pos, 0.42f)
                    1, 3 -> mixInto(mix, snare, pos, 0.28f)
                }
                mixInto(mix, hat, pos + beatSamples / 2, 0.22f)
                pos += beatSamples
                beatIndex++
            }
        }

        // Optional studio echo
        if (includeEcho) {
            val delay = (SAMPLE_RATE * 0.24).toInt()
            for (i in delay until totalSamples) {
                mix[i] += mix[i - delay] * 0.24f
            }
        }

        // Normalize & encode 16-bit PCM mono WAV
        var maxAmp = 0.001f
        for (s in mix) {
            val a = abs(s)
            if (a > maxAmp) maxAmp = a
        }
        val norm = (0.92f / maxAmp).coerceAtMost(1.8f)

        val pcmDataSize = totalSamples * 2
        val stream = ByteArrayOutputStream(44 + pcmDataSize)
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + pcmDataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16) // PCM chunk size
            putShort(1) // AudioFormat PCM
            putShort(1) // Mono
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2) // ByteRate
            putShort(2) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray())
            putInt(pcmDataSize)
        }
        stream.write(header.array())

        val pcmBuf = ByteBuffer.allocate(pcmDataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in mix) {
            val v = tanh((s * norm).toDouble())
            pcmBuf.putShort((v * 31500.0).toInt().coerceIn(-32768, 32767).toShort())
        }
        stream.write(pcmBuf.array())
        return stream.toByteArray()
    }

    private fun mixInto(dest: FloatArray, src: FloatArray, start: Int, gain: Float) {
        if (start < 0 || start >= dest.size) return
        val end = (start + src.size).coerceAtMost(dest.size)
        var d = start
        var s = 0
        while (d < end) {
            dest[d] += src[s] * gain
            d++
            s++
        }
    }
}
