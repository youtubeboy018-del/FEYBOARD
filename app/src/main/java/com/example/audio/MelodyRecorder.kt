package com.example.audio

import com.example.data.InstrumentType
import com.example.data.MelodyNote
import com.example.data.MusicalScale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Captures keystrokes in real time so every message typed becomes a playable ringtone clip.
 */
class MelodyRecorder {

    private val _isRecording = MutableStateFlow(true)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _notes = MutableStateFlow<List<MelodyNote>>(emptyList())
    val notes: StateFlow<List<MelodyNote>> = _notes.asStateFlow()

    private val _sessionText = MutableStateFlow("")
    val sessionText: StateFlow<String> = _sessionText.asStateFlow()

    private var startTimeMs: Long = 0L

    fun setRecording(enabled: Boolean) {
        _isRecording.value = enabled
    }

    fun recordKey(
        noteIndex: Int,
        keyLabel: String,
        instrument: InstrumentType,
        isChord: Boolean = false
    ) {
        if (!_isRecording.value) return
        val now = System.currentTimeMillis()
        val current = _notes.value
        if (current.isEmpty()) {
            startTimeMs = now
        }
        // Keep melodies compact and punchy for ringtones (max 120 notes, cap long idle pauses)
        val rawOffset = if (current.isEmpty()) 0L else now - startTimeMs
        val lastOffset = current.lastOrNull()?.timeOffsetMs ?: 0L
        val clampedDelta = (rawOffset - lastOffset).coerceIn(if (current.isEmpty()) 0L else 120L, 900L)
        val offset = if (current.isEmpty()) 0L else lastOffset + clampedDelta
        val nextList = (current + MelodyNote(noteIndex, keyLabel, offset, isChord, instrument.id)).takeLast(120)
        _notes.value = nextList

        if (keyLabel == "⌫") {
            if (_sessionText.value.isNotEmpty()) {
                _sessionText.value = _sessionText.value.dropLast(1)
            }
        } else if (keyLabel == "↵") {
            _sessionText.value += " "
        } else if (keyLabel.length <= 2) {
            _sessionText.value = (_sessionText.value + keyLabel).takeLast(120)
        }
    }

    fun clearSession() {
        _notes.value = emptyList()
        _sessionText.value = ""
        startTimeMs = 0L
    }

    fun estimatedDurationMs(): Long {
        val list = _notes.value
        return if (list.isEmpty()) 0L else (list.last().timeOffsetMs + 750L)
    }

    fun generatePoeticTitle(text: String, instrument: InstrumentType, scale: MusicalScale): String {
        val words = text.trim().split(Regex("\\s+")).filter { it.length >= 2 }
        return if (words.isNotEmpty()) {
            val lead = words.take(3).joinToString(" ") { w ->
                w.replaceFirstChar { it.uppercaseChar() }
            }
            if (lead.length > 26) lead.take(26).trim() else lead
        } else {
            val prefixes = listOf("Midnight", "Velvet", "Neon", "Golden", "Echo", "Dawn")
            val prefix = prefixes[((System.currentTimeMillis() / 1000) % prefixes.size).toInt()]
            "$prefix ${instrument.shortLabel} ${scale.label.split(" ").first()}"
        }
    }
}
