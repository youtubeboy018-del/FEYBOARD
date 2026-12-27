package com.example.ime

import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MelodyKeysApp
import com.example.data.FeatureCatalog
import com.example.data.InstrumentType
import com.example.data.KeyboardLanguage
import com.example.data.KeyboardSettings
import com.example.ui.keyboard.MusicalKeyboardView
import com.example.ui.theme.MelodyKeysTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Real Android system keyboard (InputMethodService) that hosts our Jetpack Compose
 * glassmorphic musical keyboard with looping video background and Karplus-Strong guitar audio.
 */
class MelodyInputMethodService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var undoBuffer = ArrayDeque<String>()
    private var redoBuffer = ArrayDeque<String>()

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        val app = application as MelodyKeysApp
        serviceScope.launch {
            app.container.settingsStore.settingsFlow.collectLatest { settings ->
                app.container.soundSynth.updateSettings(
                    volume = settings.volume,
                    muted = settings.isMuted,
                    echo = settings.hasFeature(FeatureCatalog.F_ECHO_DELAY),
                    vinyl = settings.hasFeature(FeatureCatalog.F_VINYL_CRACKLE)
                )
            }
        }
    }

    override fun onCreateInputView(): View {
        val app = application as MelodyKeysApp
        val settingsStore = app.container.settingsStore
        val synth = app.container.soundSynth
        val recorder = app.container.melodyRecorder

        // Attach lifecycle owners to the IME window decor view so Compose works seamlessly
        window?.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
        }

        return ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@MelodyInputMethodService)
            setViewTreeViewModelStoreOwner(this@MelodyInputMethodService)
            setViewTreeSavedStateRegistryOwner(this@MelodyInputMethodService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

            setContent {
                val settings by settingsStore.settingsFlow.collectAsState(initial = KeyboardSettings())
                val energy by synth.audioEnergy.collectAsState()
                val lastNote by synth.lastNoteName.collectAsState()
                val isRec by recorder.isRecording.collectAsState()
                val recNotes by recorder.notes.collectAsState()

                MelodyKeysTheme {
                    MusicalKeyboardView(
                        settings = settings,
                        audioEnergy = energy,
                        lastNoteName = lastNote,
                        isRecording = isRec,
                        recordedCount = recNotes.size,
                        synth = synth,
                        modifier = Modifier.fillMaxWidth(),
                        onCommitText = { text ->
                            currentInputConnection?.commitText(text, 1)
                            undoBuffer.addLast(text)
                            if (undoBuffer.size > 40) undoBuffer.removeFirst()
                            redoBuffer.clear()
                        },
                        onBackspace = {
                            val ic = currentInputConnection ?: return@MusicalKeyboardView
                            val selected = ic.getSelectedText(0)
                            if (!selected.isNullOrEmpty()) {
                                ic.commitText("", 1)
                            } else {
                                ic.deleteSurroundingText(1, 0)
                            }
                        },
                        onDeleteWord = {
                            val ic = currentInputConnection ?: return@MusicalKeyboardView
                            val before = ic.getTextBeforeCursor(40, 0)?.toString().orEmpty()
                            if (before.isNotEmpty()) {
                                val trimmed = before.trimEnd()
                                val lastSpace = trimmed.lastIndexOf(' ')
                                val deleteLen = if (lastSpace >= 0) before.length - lastSpace - 1 else before.length
                                ic.deleteSurroundingText(deleteLen.coerceAtLeast(1), 0)
                            }
                        },
                        onEnter = {
                            val ic = currentInputConnection ?: return@MusicalKeyboardView
                            val action = currentInputEditorInfo?.imeOptions ?: 0
                            val actionId = action and EditorInfo.IME_MASK_ACTION
                            if (actionId == EditorInfo.IME_ACTION_SEND ||
                                actionId == EditorInfo.IME_ACTION_SEARCH ||
                                actionId == EditorInfo.IME_ACTION_GO ||
                                actionId == EditorInfo.IME_ACTION_DONE
                            ) {
                                ic.performEditorAction(actionId)
                            } else {
                                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
                            }
                        },
                        onMoveCursor = { delta ->
                            val ic = currentInputConnection ?: return@MusicalKeyboardView
                            val keyCode = if (delta > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
                            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
                            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
                        },
                        onUndo = {
                            val last = undoBuffer.removeLastOrNull() ?: return@MusicalKeyboardView
                            currentInputConnection?.deleteSurroundingText(last.length, 0)
                            redoBuffer.addLast(last)
                        },
                        onRedo = {
                            val next = redoBuffer.removeLastOrNull() ?: return@MusicalKeyboardView
                            currentInputConnection?.commitText(next, 1)
                            undoBuffer.addLast(next)
                        },
                        onToggleMute = {
                            serviceScope.launch { settingsStore.updateMuted(!settings.isMuted) }
                        },
                        onToggleLanguage = {
                            val nextLang = if (settings.language == KeyboardLanguage.ENGLISH) {
                                KeyboardLanguage.BANGLA
                            } else {
                                KeyboardLanguage.ENGLISH
                            }
                            serviceScope.launch { settingsStore.updateLanguage(nextLang) }
                        },
                        onToggleRecord = {
                            recorder.setRecording(!isRec)
                        },
                        onCycleInstrument = {
                            val list = InstrumentType.entries
                            val next = list[(settings.instrument.ordinal + 1) % list.size]
                            serviceScope.launch { settingsStore.updateInstrument(next) }
                        },
                        onNotePlayed = { noteIndex, label, isChord ->
                            if (settings.hasFeature(FeatureCatalog.F_AUTO_RECORD)) {
                                recorder.recordKey(noteIndex, label, settings.instrument, isChord)
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        serviceScope.cancel()
        store.clear()
        super.onDestroy()
    }
}
