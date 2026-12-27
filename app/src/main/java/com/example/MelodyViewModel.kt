package com.example

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundSynthEngine
import com.example.audio.WavExporter
import com.example.data.AnimatedScene
import com.example.data.BackdropMode
import com.example.data.BuiltinArtTheme
import com.example.data.FeatureCatalog
import com.example.data.InstrumentType
import com.example.data.KeyShapeMode
import com.example.data.KeyboardHeightMode
import com.example.data.KeyboardLanguage
import com.example.data.KeyboardSettings
import com.example.data.MelodyNote
import com.example.data.MusicalScale
import com.example.data.OneHandMode
import com.example.data.SavedMelodyEntity
import com.example.data.decodeNotes
import com.example.data.encodeToStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MelodyViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as MelodyKeysApp).container
    private val settingsStore = container.settingsStore
    private val repository = container.melodyRepository
    val synth: SoundSynthEngine = container.soundSynth
    val recorder = container.melodyRecorder

    val settings: StateFlow<KeyboardSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KeyboardSettings())

    val savedMelodies: StateFlow<List<SavedMelodyEntity>> = repository.allMelodies
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audioEnergy: StateFlow<Float> = synth.audioEnergy
    val lastNoteName: StateFlow<String> = synth.lastNoteName
    val isRecording: StateFlow<Boolean> = recorder.isRecording
    val recordedNotes: StateFlow<List<MelodyNote>> = recorder.notes
    val recordedSessionText: StateFlow<String> = recorder.sessionText

    private val _playingMelodyId = MutableStateFlow<Int?>(null)
    val playingMelodyId: StateFlow<Int?> = _playingMelodyId.asStateFlow()

    private val _isLoopPreview = MutableStateFlow(true)
    val isLoopPreview: StateFlow<Boolean> = _isLoopPreview.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var playbackJob: Job? = null

    init {
        viewModelScope.launch {
            settings.collectLatest { s ->
                synth.updateSettings(
                    volume = s.volume,
                    muted = s.isMuted,
                    echo = s.hasFeature(FeatureCatalog.F_ECHO_DELAY),
                    vinyl = s.hasFeature(FeatureCatalog.F_VINYL_CRACKLE)
                )
            }
        }
    }

    fun selectInstrument(instrument: InstrumentType) {
        viewModelScope.launch {
            settingsStore.updateInstrument(instrument)
            val s = settings.value
            if (!s.isMuted) {
                synth.playChord(0, instrument, s.scale, gain = 0.55f)
            }
        }
    }

    fun cycleInstrument() {
        val list = InstrumentType.entries
        val next = list[(settings.value.instrument.ordinal + 1) % list.size]
        selectInstrument(next)
    }

    fun selectScale(scale: MusicalScale) {
        viewModelScope.launch {
            settingsStore.updateScale(scale)
            val s = settings.value
            if (!s.isMuted) synth.playArpeggio(0, s.instrument, scale)
        }
    }

    fun updateVolume(volume: Float) = viewModelScope.launch { settingsStore.updateVolume(volume) }
    fun updateBpm(bpm: Int) = viewModelScope.launch { settingsStore.updateBpm(bpm) }
    fun toggleMute() = viewModelScope.launch { settingsStore.updateMuted(!settings.value.isMuted) }
    fun toggleLanguage() = viewModelScope.launch {
        val next = if (settings.value.language == KeyboardLanguage.ENGLISH) KeyboardLanguage.BANGLA else KeyboardLanguage.ENGLISH
        settingsStore.updateLanguage(next)
    }

    fun setBackdropMode(mode: BackdropMode) = viewModelScope.launch { settingsStore.updateBackdropMode(mode) }
    fun selectAnimatedScene(scene: AnimatedScene) = viewModelScope.launch { settingsStore.updateAnimatedScene(scene) }
    fun selectBuiltinArt(art: BuiltinArtTheme) = viewModelScope.launch { settingsStore.updateBuiltinArt(art) }
    fun updateVideoDim(alpha: Float) = viewModelScope.launch { settingsStore.updateVideoDim(alpha) }
    fun updateKeyOpacity(opacity: Float) = viewModelScope.launch { settingsStore.updateKeyOpacity(opacity) }
    fun updateHeightMode(mode: KeyboardHeightMode) = viewModelScope.launch { settingsStore.updateHeightMode(mode) }
    fun updateKeyShape(mode: KeyShapeMode) = viewModelScope.launch { settingsStore.updateKeyShape(mode) }
    fun updateOneHand(mode: OneHandMode) = viewModelScope.launch { settingsStore.updateOneHand(mode) }

    fun toggleFeature(id: String) = viewModelScope.launch { settingsStore.toggleFeature(id) }
    fun enableAllFeatures() = viewModelScope.launch {
        settingsStore.setAllFeatures(FeatureCatalog.allFeatures.map { it.id }.toSet())
        _messages.emit("All 45 features enabled!")
    }

    fun resetFeatureDefaults() = viewModelScope.launch {
        settingsStore.setAllFeatures(FeatureCatalog.defaultEnabledIds)
        _messages.emit("Restored Studio default preset")
    }

    fun addClipboardSnippet(text: String) = viewModelScope.launch {
        settingsStore.addSnippet(text)
        _messages.emit("Saved phrase to keyboard clipboard vault")
    }

    /**
     * Copies a user-picked video from Photo Picker into internal app storage
     * so the real InputMethodService can loop it reliably offline without permission expiry.
     */
    fun importVideoBackdrop(uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                try {
                    val dest = File(getApplication<Application>().filesDir, "keyboard_bg_video.mp4")
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(dest).use { output ->
                            input.copyTo(output, bufferSize = 32 * 1024)
                        }
                    }
                    if (dest.exists() && dest.length() > 0L) dest.absolutePath else null
                } catch (_: Throwable) {
                    null
                }
            }
            if (savedPath != null) {
                settingsStore.updateCustomVideoPath(savedPath)
                _messages.emit("Looping video applied to keyboard!")
            } else {
                _messages.emit("Could not load selected video.")
            }
        }
    }

    fun importImageBackdrop(uri: Uri) {
        viewModelScope.launch {
            val savedPath = withContext(Dispatchers.IO) {
                try {
                    val dest = File(getApplication<Application>().filesDir, "keyboard_bg_image.jpg")
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(dest).use { output ->
                            input.copyTo(output, bufferSize = 16 * 1024)
                        }
                    }
                    if (dest.exists() && dest.length() > 0L) dest.absolutePath else null
                } catch (_: Throwable) {
                    null
                }
            }
            if (savedPath != null) {
                settingsStore.updateCustomImagePath(savedPath)
                _messages.emit("Custom image applied to keyboard!")
            } else {
                _messages.emit("Could not load selected image.")
            }
        }
    }

    fun clearCustomVideo() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                File(getApplication<Application>().filesDir, "keyboard_bg_video.mp4").delete()
            }
            settingsStore.updateCustomVideoPath(null)
            _messages.emit("Switched back to live motion backdrop")
        }
    }

    fun toggleRecording() {
        recorder.setRecording(!recorder.isRecording.value)
    }

    fun recordKey(noteIndex: Int, keyLabel: String, isChord: Boolean) {
        val s = settings.value
        if (s.hasFeature(FeatureCatalog.F_AUTO_RECORD)) {
            recorder.recordKey(noteIndex, keyLabel, s.instrument, isChord)
        }
    }

    fun clearCurrentRecording() {
        stopPlayback()
        recorder.clearSession()
    }

    fun saveCurrentSessionAsMelody(customTitle: String? = null) {
        val notes = recorder.notes.value
        if (notes.isEmpty()) {
            viewModelScope.launch { _messages.emit("Type on the musical keyboard first to record notes!") }
            return
        }
        val s = settings.value
        val text = recorder.sessionText.value
        val title = if (!customTitle.isNullOrBlank()) {
            customTitle.trim()
        } else if (s.hasFeature(FeatureCatalog.F_AUTO_TITLE)) {
            recorder.generatePoeticTitle(text, s.instrument, s.scale)
        } else {
            "${s.instrument.shortLabel} Clip ${savedMelodies.value.size + 1}"
        }
        viewModelScope.launch {
            repository.saveMelody(
                SavedMelodyEntity(
                    title = title,
                    typedText = text.ifBlank { "Musical freestyle" },
                    instrumentId = s.instrument.id,
                    scaleId = s.scale.id,
                    bpm = s.bpm,
                    notesEncoded = notes.encodeToStorage(),
                    noteCount = notes.size,
                    durationMs = recorder.estimatedDurationMs()
                )
            )
            _messages.emit("Saved \"$title\" to Ringtone Studio!")
        }
    }

    fun toggleLoopPreview() {
        _isLoopPreview.value = !_isLoopPreview.value
    }

    fun playLiveSession() {
        val notes = recorder.notes.value
        if (notes.isEmpty()) {
            viewModelScope.launch { _messages.emit("Type a word on the keyboard to hear your melody!") }
            return
        }
        val s = settings.value
        playNoteList(id = -1, notes = notes, instrument = s.instrument, scale = s.scale, bpm = s.bpm)
    }

    fun playSavedMelody(melody: SavedMelodyEntity) {
        if (_playingMelodyId.value == melody.id) {
            stopPlayback()
            return
        }
        val notes = melody.notesEncoded.decodeNotes()
        if (notes.isEmpty()) return
        playNoteList(
            id = melody.id,
            notes = notes,
            instrument = InstrumentType.fromId(melody.instrumentId),
            scale = MusicalScale.fromId(melody.scaleId),
            bpm = melody.bpm
        )
    }

    private fun playNoteList(
        id: Int,
        notes: List<MelodyNote>,
        instrument: InstrumentType,
        scale: MusicalScale,
        bpm: Int
    ) {
        stopPlayback()
        _playingMelodyId.value = id
        playbackJob = viewModelScope.launch {
            val s = settings.value
            val loopAllowed = s.hasFeature(FeatureCatalog.F_LOOP_REPEAT) && _isLoopPreview.value
            val drumsAllowed = s.hasFeature(FeatureCatalog.F_DRUM_LOOP)
            val speedScale = 112f / bpm.coerceIn(60, 180)
            do {
                var elapsed = 0L
                val beatMs = (60_000f / bpm.coerceIn(60, 180)).toLong()
                var nextBeat = 0L
                var beatCount = 0

                for (note in notes) {
                    val target = (note.timeOffsetMs * speedScale).toLong()
                    while (drumsAllowed && nextBeat < target) {
                        val waitDrum = (nextBeat - elapsed).coerceAtLeast(0L)
                        if (waitDrum > 0L) delay(waitDrum)
                        elapsed = nextBeat
                        val hit = if (beatCount % 2 == 0) SoundSynthEngine.DrumType.KICK else SoundSynthEngine.DrumType.HAT
                        synth.playDrumHit(hit, gain = 0.34f)
                        nextBeat += beatMs / 2
                        beatCount++
                    }
                    val waitMs = (target - elapsed).coerceAtLeast(0L)
                    if (waitMs > 0L) delay(waitMs)
                    elapsed = target
                    if (note.isChord) {
                        synth.playChord(note.noteIndex, instrument, scale)
                    } else {
                        synth.playNote(note.noteIndex, instrument, scale)
                    }
                }
                delay(650L)
            } while (loopAllowed && _playingMelodyId.value == id)
            _playingMelodyId.value = null
        }
    }

    fun stopPlayback() {
        playbackJob?.cancel()
        playbackJob = null
        _playingMelodyId.value = null
    }

    fun remixMelodyInstrument(melody: SavedMelodyEntity) {
        val list = InstrumentType.entries
        val current = InstrumentType.fromId(melody.instrumentId)
        val next = list[(current.ordinal + 1) % list.size]
        viewModelScope.launch {
            repository.updateInstrument(melody.id, next.id)
            _messages.emit("Remixed \"${melody.title}\" to ${next.shortLabel}")
        }
    }

    fun deleteMelody(melody: SavedMelodyEntity) {
        if (_playingMelodyId.value == melody.id) stopPlayback()
        viewModelScope.launch {
            repository.deleteMelody(melody.id)
            _messages.emit("Deleted \"${melody.title}\"")
        }
    }

    fun exportRingtone(melody: SavedMelodyEntity, shareAfter: Boolean) {
        if (_isExporting.value) return
        viewModelScope.launch {
            _isExporting.value = true
            val s = settings.value
            val result = WavExporter.renderAndExportRingtone(
                context = getApplication(),
                synth = synth,
                title = melody.title,
                notes = melody.notesEncoded.decodeNotes(),
                instrument = InstrumentType.fromId(melody.instrumentId),
                scale = MusicalScale.fromId(melody.scaleId),
                bpm = melody.bpm,
                includeEcho = s.hasFeature(FeatureCatalog.F_ECHO_DELAY),
                includeDrums = s.hasFeature(FeatureCatalog.F_DRUM_LOOP)
            )
            _isExporting.value = false
            if (result.success) {
                if (shareAfter && result.shareFile != null) {
                    WavExporter.shareWavFile(getApplication(), result.shareFile, melody.title)
                } else {
                    _messages.emit("Ringtone saved: ${result.displayPath}")
                }
            } else {
                _messages.emit(result.error ?: "Could not export WAV ringtone")
            }
        }
    }

    override fun onCleared() {
        stopPlayback()
        super.onCleared()
    }
}
