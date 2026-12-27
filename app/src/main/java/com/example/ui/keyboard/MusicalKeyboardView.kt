package com.example.ui.keyboard

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundSynthEngine
import com.example.data.FeatureCatalog
import com.example.data.InstrumentType
import com.example.data.KeyboardLanguage
import com.example.data.KeyboardSettings
import com.example.data.OneHandMode
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LuminousTeal
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.WarmAmber
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin

private data class RippleParticle(
    val id: Long,
    val label: String,
    val noteName: String,
    val color: Color,
    val xFraction: Float,
    val yFraction: Float
)

/**
 * Shared flagship glassmorphic musical keyboard composable.
 * Used identically in both the real Android InputMethodService AND the in-app Playground!
 */
@Composable
fun MusicalKeyboardView(
    settings: KeyboardSettings,
    audioEnergy: Float,
    lastNoteName: String,
    isRecording: Boolean,
    recordedCount: Int,
    onCommitText: (String) -> Unit,
    onBackspace: () -> Unit,
    onDeleteWord: () -> Unit,
    onEnter: () -> Unit,
    onMoveCursor: (Int) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleRecord: () -> Unit,
    onCycleInstrument: () -> Unit,
    onNotePlayed: (noteIndex: Int, keyLabel: String, isChord: Boolean) -> Unit,
    synth: SoundSynthEngine,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isShifted by remember { mutableStateOf(settings.hasFeature(FeatureCatalog.F_AUTO_CAPS)) }
    var isSymbols by remember { mutableStateOf(false) }
    var showEmojiPanel by remember { mutableStateOf(false) }
    var showClipboardPanel by remember { mutableStateOf(false) }
    var showPianoStrip by remember { mutableStateOf(settings.hasFeature(FeatureCatalog.F_PIANO_STRIP)) }

    var lastSpaceMs by remember { mutableLongStateOf(0L) }
    var lastKeyMs by remember { mutableLongStateOf(0L) }
    var wordCount by remember { mutableIntStateOf(0) }
    var typingStartMs by remember { mutableLongStateOf(0L) }
    var popupText by remember { mutableStateOf<Pair<String, String>?>(null) }
    var popupToken by remember { mutableLongStateOf(0L) }
    val particles = remember { mutableStateListOf<RippleParticle>() }
    var particleCounter by remember { mutableLongStateOf(0L) }

    LaunchedEffect(settings.enabledFeatures) {
        if (settings.hasFeature(FeatureCatalog.F_PIANO_STRIP)) {
            showPianoStrip = true
        }
    }

    LaunchedEffect(popupToken) {
        if (popupToken > 0L) {
            delay(460)
            popupText = null
        }
    }

    // Auto-clear floating particles smoothly
    LaunchedEffect(particles.size) {
        if (particles.isNotEmpty()) {
            delay(650)
            if (particles.isNotEmpty()) particles.removeAt(0)
        }
    }

    val rgbTransition = rememberInfiniteTransition(label = "rgb_wave")
    val rgbPhase by rgbTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rgb_phase"
    )

    val dynamicAccent = if (settings.hasFeature(FeatureCatalog.F_RGB_WAVE)) {
        when {
            rgbPhase < 0.33f -> lerp(ElectricCoral, LuminousTeal, rgbPhase * 3f)
            rgbPhase < 0.66f -> lerp(LuminousTeal, WarmAmber, (rgbPhase - 0.33f) * 3f)
            else -> lerp(WarmAmber, ElectricCoral, (rgbPhase - 0.66f) * 3f)
        }
    } else {
        Color(settings.instrument.badgeColorHex)
    }

    fun triggerHaptic(heavy: Boolean = false) {
        if (!settings.hasFeature(FeatureCatalog.F_HAPTIC_RHYTHM)) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createOneShot(
                        if (heavy) 24L else 12L,
                        if (heavy) 160 else 95
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(if (heavy) 22L else 11L)
            }
        } catch (_: Throwable) {
        }
    }

    fun spawnParticle(label: String, noteName: String, keyIdx: Int, rowIdx: Int) {
        if (!settings.hasFeature(FeatureCatalog.F_NOTE_PARTICLES) &&
            !settings.hasFeature(FeatureCatalog.F_RIPPLE_WAVE)
        ) return
        val xFrac = ((keyIdx + 0.5f) / 10f).coerceIn(0.08f, 0.92f)
        val yFrac = (0.35f + rowIdx * 0.2f).coerceIn(0.2f, 0.9f)
        particleCounter++
        if (particles.size > 6) particles.removeAt(0)
        particles.add(RippleParticle(particleCounter, label, noteName, dynamicAccent, xFrac, yFrac))
    }

    fun fireMusicalKey(key: String, rowIdx: Int = 1, keyIdx: Int = 4, isSpace: Boolean = false) {
        val now = System.currentTimeMillis()
        if (typingStartMs == 0L) typingStartMs = now
        val fastBoost = settings.hasFeature(FeatureCatalog.F_VELOCITY_PITCH) && (now - lastKeyMs < 170L)
        lastKeyMs = now

        val noteIdx = if (settings.hasFeature(FeatureCatalog.F_SCALE_LOCK)) {
            SoundSynthEngine.keyToNoteIndex(key, settings.scale)
        } else {
            abs(key.hashCode()) % 12
        }
        val octaveShift = if (fastBoost) 1 else 0
        val noteName = SoundSynthEngine.noteNameFor(noteIdx, settings.scale)

        if (settings.hasFeature(FeatureCatalog.F_GUITAR_SOUND)) {
            when {
                isSpace && settings.hasFeature(FeatureCatalog.F_SPACE_CHORD) -> {
                    synth.playChord(noteIdx, settings.instrument, settings.scale)
                    onNotePlayed(noteIdx, " ", true)
                }
                (key == "." || key == "!" || key == "?") && settings.hasFeature(FeatureCatalog.F_WORD_ARPEGGIO) -> {
                    synth.playArpeggio(noteIdx, settings.instrument, settings.scale)
                    onNotePlayed(noteIdx, key, true)
                }
                else -> {
                    synth.playNote(noteIdx, settings.instrument, settings.scale, octaveShift = octaveShift)
                    onNotePlayed(noteIdx, key, false)
                }
            }
        } else {
            onNotePlayed(noteIdx, key, isSpace)
        }

        if (settings.hasFeature(FeatureCatalog.F_KEY_POPUP) && !isSpace) {
            popupText = key to noteName
            popupToken++
        }
        spawnParticle(if (isSpace) "♫" else key, noteName, keyIdx, rowIdx)
        triggerHaptic(heavy = isSpace)
    }

    val keyHeight = if (settings.hasFeature(FeatureCatalog.F_HEIGHT_ADJUST)) {
        settings.heightMode.keyHeightDp.dp
    } else {
        46.dp
    }
    val keyRadius = if (settings.hasFeature(FeatureCatalog.F_CORNER_ROUND)) {
        settings.keyShapeMode.cornerDp.dp
    } else {
        11.dp
    }
    val keyAlpha = if (settings.hasFeature(FeatureCatalog.F_FROSTED_KEYS)) {
        settings.keyOpacity
    } else {
        0.92f
    }

    val wpm = if (typingStartMs == 0L || wordCount == 0) 0 else {
        val elapsedMin = ((System.currentTimeMillis() - typingStartMs).coerceAtLeast(1000L)) / 60000f
        (wordCount / elapsedMin).toInt().coerceIn(0, 199)
    }

    val oneHandActive = settings.hasFeature(FeatureCatalog.F_ONE_HAND) && settings.oneHandMode != OneHandMode.OFF
    val sidePaddingStart = if (oneHandActive && settings.oneHandMode == OneHandMode.RIGHT) 52.dp else 4.dp
    val sidePaddingEnd = if (oneHandActive && settings.oneHandMode == OneHandMode.LEFT) 52.dp else 4.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
    ) {
        // Backdrop: real looping video, generated art photo, custom photo, or procedural animation
        KeyboardBackdropLayer(
            settings = settings,
            audioEnergy = audioEnergy,
            modifier = Modifier.matchParentSize()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = sidePaddingStart, end = sidePaddingEnd, top = 6.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Reactive top audio equalizer strip
            if (settings.hasFeature(FeatureCatalog.F_EQ_BAR)) {
                LiveEqualizerBar(
                    energy = audioEnergy,
                    accent = dynamicAccent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .padding(horizontal = 8.dp)
                )
            }

            // Studio toolbar strip
            KeyboardToolbar(
                settings = settings,
                dynamicAccent = dynamicAccent,
                lastNoteName = lastNoteName,
                isRecording = isRecording,
                recordedCount = recordedCount,
                wpm = wpm,
                wordCount = wordCount,
                showEmoji = showEmojiPanel,
                showClipboard = showClipboardPanel,
                showPiano = showPianoStrip,
                onCycleInstrument = onCycleInstrument,
                onToggleMute = onToggleMute,
                onToggleRecord = onToggleRecord,
                onToggleEmoji = {
                    showEmojiPanel = !showEmojiPanel
                    if (showEmojiPanel) showClipboardPanel = false
                },
                onToggleClipboard = {
                    showClipboardPanel = !showClipboardPanel
                    if (showClipboardPanel) showEmojiPanel = false
                },
                onTogglePiano = { showPianoStrip = !showPianoStrip },
                onUndo = onUndo,
                onRedo = onRedo,
                onDeleteWord = {
                    triggerHaptic(true)
                    onDeleteWord()
                }
            )

            // Optional Playable Piano Strip
            AnimatedVisibility(visible = showPianoStrip) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    KeyboardLayouts.pianoNotes.forEach { (idx, noteLabel) ->
                        Surface(
                            onClick = {
                                synth.playNote(idx, settings.instrument, settings.scale, gain = 0.95f)
                                onNotePlayed(idx, noteLabel, false)
                                spawnParticle("♪", noteLabel, idx, 0)
                                triggerHaptic()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("piano_key_$noteLabel"),
                            shape = RoundedCornerShape(6.dp),
                            color = if (idx % 2 == 0) InkPrimary.copy(alpha = 0.85f) else dynamicAccent.copy(alpha = 0.38f),
                            border = BorderStroke(1.dp, dynamicAccent.copy(alpha = 0.55f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = noteLabel,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (idx % 2 == 0) ObsidianBg else InkPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Emoji quick strip
            AnimatedVisibility(visible = showEmojiPanel && settings.hasFeature(FeatureCatalog.F_EMOJI_BAR)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KeyboardLayouts.musicEmojis.forEachIndexed { idx, emoji ->
                        Surface(
                            onClick = {
                                onCommitText(emoji)
                                fireMusicalKey(emoji, 0, idx % 10)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF191C2B).copy(alpha = 0.78f),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = emoji, fontSize = 16.sp, color = InkPrimary)
                            }
                        }
                    }
                }
            }

            // Clipboard snippets vault
            AnimatedVisibility(visible = showClipboardPanel && settings.hasFeature(FeatureCatalog.F_CLIPBOARD_VAULT)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    settings.clipboardSnippets.forEach { snippet ->
                        Surface(
                            onClick = {
                                onCommitText(snippet)
                                synth.playChord(0, settings.instrument, settings.scale)
                                showClipboardPanel = false
                                triggerHaptic(true)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF191C2B).copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, LuminousTeal.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = snippet,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Dedicated number row
            if (settings.hasFeature(FeatureCatalog.F_NUMBER_ROW)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    KeyboardLayouts.numberRow.forEachIndexed { idx, digit ->
                        KeyCap(
                            label = digit,
                            noteTag = if (settings.hasFeature(FeatureCatalog.F_NOTE_LABELS)) {
                                SoundSynthEngine.noteNameFor(idx, settings.scale)
                            } else null,
                            height = (keyHeight * 0.78f).coerceAtLeast(31.dp),
                            radius = keyRadius,
                            keyAlpha = keyAlpha * 0.9f,
                            accent = dynamicAccent,
                            neonBorder = settings.hasFeature(FeatureCatalog.F_NEON_BORDER),
                            onClick = {
                                onCommitText(digit)
                                fireMusicalKey(digit, 0, idx)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Select active character rows
            val row1: List<String>
            val row2: List<String>
            val row3: List<String>
            when {
                isSymbols -> {
                    row1 = KeyboardLayouts.symbolsRow1
                    row2 = KeyboardLayouts.symbolsRow2
                    row3 = KeyboardLayouts.symbolsRow3
                }
                settings.language == KeyboardLanguage.BANGLA -> {
                    row1 = if (isShifted) KeyboardLayouts.banglaShiftRow1 else KeyboardLayouts.banglaRow1
                    row2 = if (isShifted) KeyboardLayouts.banglaShiftRow2 else KeyboardLayouts.banglaRow2
                    row3 = if (isShifted) KeyboardLayouts.banglaShiftRow3 else KeyboardLayouts.banglaRow3
                }
                else -> {
                    row1 = KeyboardLayouts.englishRow1
                    row2 = KeyboardLayouts.englishRow2
                    row3 = KeyboardLayouts.englishRow3
                }
            }

            // Row 1
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                row1.forEachIndexed { idx, raw ->
                    val disp = if (!isSymbols && settings.language == KeyboardLanguage.ENGLISH && isShifted) raw.uppercase() else raw
                    KeyCap(
                        label = disp,
                        noteTag = if (settings.hasFeature(FeatureCatalog.F_NOTE_LABELS)) {
                            SoundSynthEngine.noteNameFor(SoundSynthEngine.keyToNoteIndex(raw, settings.scale), settings.scale)
                        } else null,
                        height = keyHeight,
                        radius = keyRadius,
                        keyAlpha = keyAlpha,
                        accent = dynamicAccent,
                        neonBorder = settings.hasFeature(FeatureCatalog.F_NEON_BORDER),
                        onClick = {
                            onCommitText(disp)
                            fireMusicalKey(raw, 1, idx)
                            if (isShifted && settings.language == KeyboardLanguage.ENGLISH) isShifted = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("key_$raw")
                    )
                }
            }

            // Row 2
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (row2.size == 9) 14.dp else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                row2.forEachIndexed { idx, raw ->
                    val disp = if (!isSymbols && settings.language == KeyboardLanguage.ENGLISH && isShifted) raw.uppercase() else raw
                    KeyCap(
                        label = disp,
                        noteTag = if (settings.hasFeature(FeatureCatalog.F_NOTE_LABELS)) {
                            SoundSynthEngine.noteNameFor(SoundSynthEngine.keyToNoteIndex(raw, settings.scale), settings.scale)
                        } else null,
                        height = keyHeight,
                        radius = keyRadius,
                        keyAlpha = keyAlpha,
                        accent = dynamicAccent,
                        neonBorder = settings.hasFeature(FeatureCatalog.F_NEON_BORDER),
                        onClick = {
                            onCommitText(disp)
                            fireMusicalKey(raw, 2, idx)
                            if (isShifted && settings.language == KeyboardLanguage.ENGLISH) isShifted = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("key_$raw")
                    )
                }
            }

            // Row 3 with Shift + Letters + Backspace
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SpecialIconKey(
                    icon = if (isShifted) Icons.Filled.KeyboardCapslock else Icons.Filled.KeyboardArrowUp,
                    contentDescription = "Shift",
                    active = isShifted,
                    height = keyHeight,
                    radius = keyRadius,
                    keyAlpha = keyAlpha,
                    accent = dynamicAccent,
                    onClick = {
                        isShifted = !isShifted
                        triggerHaptic()
                    },
                    modifier = Modifier.weight(1.35f)
                )
                row3.forEachIndexed { idx, raw ->
                    val disp = if (!isSymbols && settings.language == KeyboardLanguage.ENGLISH && isShifted) raw.uppercase() else raw
                    KeyCap(
                        label = disp,
                        noteTag = if (settings.hasFeature(FeatureCatalog.F_NOTE_LABELS)) {
                            SoundSynthEngine.noteNameFor(SoundSynthEngine.keyToNoteIndex(raw, settings.scale), settings.scale)
                        } else null,
                        height = keyHeight,
                        radius = keyRadius,
                        keyAlpha = keyAlpha,
                        accent = dynamicAccent,
                        neonBorder = settings.hasFeature(FeatureCatalog.F_NEON_BORDER),
                        onClick = {
                            onCommitText(disp)
                            fireMusicalKey(raw, 3, idx + 1)
                            if (isShifted && settings.language == KeyboardLanguage.ENGLISH) isShifted = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("key_$raw")
                    )
                }
                SpecialIconKey(
                    icon = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Backspace",
                    active = false,
                    height = keyHeight,
                    radius = keyRadius,
                    keyAlpha = keyAlpha,
                    accent = dynamicAccent,
                    onClick = {
                        onBackspace()
                        onNotePlayed(0, "⌫", false)
                        triggerHaptic(true)
                    },
                    modifier = Modifier
                        .weight(1.35f)
                        .testTag("key_backspace")
                )
            }

            // Bottom Spacebar Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SpecialTextKey(
                    label = if (isSymbols) "ABC" else "?123",
                    height = keyHeight,
                    radius = keyRadius,
                    keyAlpha = keyAlpha,
                    accent = dynamicAccent,
                    onClick = {
                        isSymbols = !isSymbols
                        triggerHaptic()
                    },
                    modifier = Modifier.weight(1.3f)
                )

                if (settings.hasFeature(FeatureCatalog.F_BILINGUAL_BN)) {
                    SpecialTextKey(
                        label = if (settings.language == KeyboardLanguage.ENGLISH) "বাংলা" else "EN",
                        height = keyHeight,
                        radius = keyRadius,
                        keyAlpha = keyAlpha,
                        accent = LuminousTeal,
                        highlight = settings.language == KeyboardLanguage.BANGLA,
                        onClick = {
                            onToggleLanguage()
                            isSymbols = false
                            isShifted = false
                            triggerHaptic(true)
                        },
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("key_lang_toggle")
                    )
                }

                // Spacebar with Guitar Chord Strum + Cursor Scrubbing + Double-Space Period
                var dragAccum by remember { mutableStateOf(0f) }
                Surface(
                    onClick = {
                        val now = System.currentTimeMillis()
                        if (settings.hasFeature(FeatureCatalog.F_DOUBLE_SPACE_DOT) && now - lastSpaceMs < 310L) {
                            onBackspace()
                            onCommitText(". ")
                            if (settings.hasFeature(FeatureCatalog.F_AUTO_CAPS)) isShifted = true
                            fireMusicalKey(".", 4, 5, isSpace = false)
                        } else {
                            onCommitText(" ")
                            wordCount++
                            fireMusicalKey(" ", 4, 5, isSpace = true)
                        }
                        lastSpaceMs = now
                    },
                    shape = RoundedCornerShape(keyRadius),
                    color = Color(0xFF1A1E2F).copy(alpha = keyAlpha),
                    border = BorderStroke(
                        1.dp,
                        if (settings.hasFeature(FeatureCatalog.F_NEON_BORDER)) dynamicAccent.copy(alpha = 0.55f)
                        else Color.White.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier
                        .weight(4.2f)
                        .height(keyHeight)
                        .testTag("key_space")
                        .then(
                            if (settings.hasFeature(FeatureCatalog.F_SPACE_SCRUB)) {
                                Modifier.pointerInput(Unit) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { dragAccum = 0f },
                                        onHorizontalDrag = { _, dragAmount ->
                                            dragAccum += dragAmount
                                            if (abs(dragAccum) >= 22f) {
                                                val delta = if (dragAccum > 0) 1 else -1
                                                onMoveCursor(delta)
                                                dragAccum = 0f
                                            }
                                        }
                                    )
                                }
                            } else Modifier
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = dynamicAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${settings.instrument.shortLabel} • ${settings.scale.label}",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = InkPrimary.copy(alpha = 0.88f)
                            )
                        }
                    }
                }

                SpecialTextKey(
                    label = ".",
                    height = keyHeight,
                    radius = keyRadius,
                    keyAlpha = keyAlpha,
                    accent = dynamicAccent,
                    onClick = {
                        onCommitText(".")
                        if (settings.hasFeature(FeatureCatalog.F_AUTO_CAPS)) isShifted = true
                        fireMusicalKey(".", 4, 8)
                    },
                    modifier = Modifier.weight(0.85f)
                )

                Surface(
                    onClick = {
                        if (settings.hasFeature(FeatureCatalog.F_ENTER_BASS) && settings.hasFeature(FeatureCatalog.F_GUITAR_SOUND)) {
                            synth.playBassDrop(settings.instrument, settings.scale)
                        }
                        onEnter()
                        onNotePlayed(0, "↵", true)
                        if (settings.hasFeature(FeatureCatalog.F_AUTO_CAPS)) isShifted = true
                        triggerHaptic(true)
                    },
                    shape = RoundedCornerShape(keyRadius),
                    color = dynamicAccent.copy(alpha = 0.9f),
                    modifier = Modifier
                        .weight(1.55f)
                        .height(keyHeight)
                        .testTag("key_enter")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                            contentDescription = "Enter",
                            tint = ObsidianBg,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Expanding ripple rings & floating musical notes overlay
        if (particles.isNotEmpty()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                particles.forEachIndexed { idx, p ->
                    val age = 1f - ((particles.size - 1 - idx) * 0.16f).coerceIn(0f, 0.85f)
                    val cx = size.width * p.xFraction
                    val cy = size.height * p.yFraction - (1f - age) * 24f
                    if (settings.hasFeature(FeatureCatalog.F_RIPPLE_WAVE)) {
                        drawCircle(
                            color = p.color.copy(alpha = age * 0.42f),
                            radius = (26f + (1f - age) * 52f),
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.4f)
                        )
                    }
                    if (settings.hasFeature(FeatureCatalog.F_NOTE_PARTICLES)) {
                        drawCircle(
                            color = p.color.copy(alpha = age * 0.65f),
                            radius = 5f * age,
                            center = Offset(cx + sin(p.id.toFloat()) * 18f, cy - 22f)
                        )
                    }
                }
            }
        }

        // Floating key popup bubble
        val activePopup = popupText
        if (activePopup != null && settings.hasFeature(FeatureCatalog.F_KEY_POPUP)) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = dynamicAccent,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(0, -10) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = activePopup.first,
                        fontFamily = DisplayFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = ObsidianBg
                    )
                    Text(
                        text = activePopup.second,
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = ObsidianBg.copy(alpha = 0.82f)
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyboardToolbar(
    settings: KeyboardSettings,
    dynamicAccent: Color,
    lastNoteName: String,
    isRecording: Boolean,
    recordedCount: Int,
    wpm: Int,
    wordCount: Int,
    showEmoji: Boolean,
    showClipboard: Boolean,
    showPiano: Boolean,
    onCycleInstrument: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleRecord: () -> Unit,
    onToggleEmoji: () -> Unit,
    onToggleClipboard: () -> Unit,
    onTogglePiano: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onDeleteWord: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Instrument switcher pill
        Surface(
            onClick = onCycleInstrument,
            shape = CircleShape,
            color = Color(0xFF171A29).copy(alpha = 0.82f),
            border = BorderStroke(1.dp, dynamicAccent.copy(alpha = 0.5f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("toolbar_instrument")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Filled.MusicNote, contentDescription = "Instrument", tint = dynamicAccent, modifier = Modifier.size(14.dp))
                Text(
                    text = "${settings.instrument.shortLabel} · $lastNoteName",
                    fontFamily = MonoFontFamily,
                    fontSize = 11.sp,
                    color = InkPrimary,
                    maxLines = 1
                )
            }
        }

        // Mute pill
        if (settings.hasFeature(FeatureCatalog.F_MUTE_PILL)) {
            ToolbarIconChip(
                icon = if (settings.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = if (settings.isMuted) "Unmute sound" else "Mute sound",
                active = settings.isMuted,
                activeColor = WarmAmber,
                onClick = onToggleMute
            )
        }

        // Record pill
        if (settings.hasFeature(FeatureCatalog.F_AUTO_RECORD)) {
            Surface(
                onClick = onToggleRecord,
                shape = CircleShape,
                color = if (isRecording) ElectricCoral.copy(alpha = 0.25f) else Color(0xFF171A29).copy(alpha = 0.78f),
                border = BorderStroke(1.dp, if (isRecording) ElectricCoral else Color.White.copy(alpha = 0.16f)),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Filled.FiberManualRecord,
                        contentDescription = "Recording toggle",
                        tint = if (isRecording) ElectricCoral else InkSecondary,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (recordedCount > 0) "$recordedCount♪" else "REC",
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        color = InkPrimary
                    )
                }
            }
        }

        // Piano strip toggle
        ToolbarIconChip(
            icon = Icons.Filled.Piano,
            contentDescription = "Toggle piano octave strip",
            active = showPiano,
            activeColor = LuminousTeal,
            onClick = onTogglePiano
        )

        if (settings.hasFeature(FeatureCatalog.F_EMOJI_BAR)) {
            ToolbarIconChip(
                icon = Icons.Filled.EmojiEmotions,
                contentDescription = "Toggle emojis",
                active = showEmoji,
                activeColor = WarmAmber,
                onClick = onToggleEmoji
            )
        }

        if (settings.hasFeature(FeatureCatalog.F_CLIPBOARD_VAULT)) {
            ToolbarIconChip(
                icon = Icons.Filled.ContentPaste,
                contentDescription = "Clipboard snippets",
                active = showClipboard,
                activeColor = LuminousTeal,
                onClick = onToggleClipboard
            )
        }

        if (settings.hasFeature(FeatureCatalog.F_UNDO_REDO)) {
            ToolbarIconChip(
                icon = Icons.AutoMirrored.Filled.Undo,
                contentDescription = "Undo",
                active = false,
                activeColor = dynamicAccent,
                onClick = onUndo
            )
            ToolbarIconChip(
                icon = Icons.AutoMirrored.Filled.Redo,
                contentDescription = "Redo",
                active = false,
                activeColor = dynamicAccent,
                onClick = onRedo
            )
        }

        if (settings.hasFeature(FeatureCatalog.F_WORD_DELETE)) {
            ToolbarIconChip(
                icon = Icons.Filled.DeleteSweep,
                contentDescription = "Delete last word",
                active = false,
                activeColor = ElectricCoral,
                onClick = onDeleteWord
            )
        }

        if (settings.hasFeature(FeatureCatalog.F_WPM_METER)) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF171A29).copy(alpha = 0.72f)
            ) {
                Text(
                    text = "${wpm} WPM · ${wordCount}w",
                    fontFamily = MonoFontFamily,
                    fontSize = 10.sp,
                    color = LuminousTeal,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun ToolbarIconChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) activeColor.copy(alpha = 0.25f) else Color(0xFF171A29).copy(alpha = 0.76f),
        border = BorderStroke(1.dp, if (active) activeColor.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.14f)),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) activeColor else InkPrimary.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun KeyCap(
    label: String,
    noteTag: String?,
    height: Dp,
    radius: Dp,
    keyAlpha: Float,
    accent: Color,
    neonBorder: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(radius),
        color = Color(0xFF181B2C).copy(alpha = keyAlpha),
        border = BorderStroke(
            width = if (neonBorder) 0.9.dp else 0.5.dp,
            color = if (neonBorder) accent.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.13f)
        ),
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(radius))
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = accent),
                onClick = onClick
            )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (noteTag != null) {
                Text(
                    text = noteTag,
                    fontFamily = MonoFontFamily,
                    fontSize = 7.sp,
                    color = accent.copy(alpha = 0.75f),
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp, end = 3.dp)
                )
            }
            Text(
                text = label,
                fontFamily = DisplayFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = InkPrimary,
                maxLines = 1,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun SpecialIconKey(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    height: Dp,
    radius: Dp,
    keyAlpha: Float,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(radius),
        color = if (active) accent.copy(alpha = 0.85f) else Color(0xFF23273E).copy(alpha = keyAlpha),
        border = BorderStroke(0.8.dp, if (active) accent else Color.White.copy(alpha = 0.12f)),
        modifier = modifier.height(height)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) ObsidianBg else InkPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SpecialTextKey(
    label: String,
    height: Dp,
    radius: Dp,
    keyAlpha: Float,
    accent: Color,
    highlight: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(radius),
        color = if (highlight) accent.copy(alpha = 0.35f) else Color(0xFF23273E).copy(alpha = keyAlpha),
        border = BorderStroke(0.8.dp, if (highlight) accent else Color.White.copy(alpha = 0.14f)),
        modifier = modifier.height(height)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = DisplayFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (highlight) accent else InkPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LiveEqualizerBar(
    energy: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val anim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "eq_wave"
    )
    Canvas(modifier = modifier) {
        val count = 28
        val step = size.width / count
        for (i in 0 until count) {
            val wave = (0.3f + 0.4f * sin(anim + i * 0.55f)).coerceIn(0.12f, 1f)
            val level = (wave * (0.28f + energy * 1.4f)).coerceIn(0.15f, 1f)
            val h = size.height * level
            val color = if (i % 3 == 0) LuminousTeal else if (i % 3 == 1) accent else WarmAmber
            drawRoundRect(
                color = color.copy(alpha = 0.55f + energy * 0.45f),
                topLeft = Offset(i * step + 1f, (size.height - h) / 2f),
                size = Size((step - 3f).coerceAtLeast(2f), h),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
    }
}
