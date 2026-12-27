package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.MelodyViewModel
import com.example.R
import com.example.data.BackdropMode
import com.example.data.InstrumentType
import com.example.data.MusicalScale
import com.example.ime.ImeStatusHelper
import com.example.ui.keyboard.MusicalKeyboardView
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LuminousTeal
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmAmber

@Composable
fun PlayScreen(
    viewModel: MelodyViewModel,
    onOpenBackdrop: () -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val audioEnergy by viewModel.audioEnergy.collectAsStateWithLifecycle()
    val lastNoteName by viewModel.lastNoteName.collectAsStateWithLifecycle()
    val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
    val recordedNotes by viewModel.recordedNotes.collectAsStateWithLifecycle()
    val playingId by viewModel.playingMelodyId.collectAsStateWithLifecycle()

    var imeStatus by remember { mutableStateOf(ImeStatusHelper.checkStatus(context)) }
    var typedPreview by remember { mutableStateOf("Tap keys to play guitar!") }
    var undoStack by remember { mutableStateOf(listOf<String>()) }
    var redoStack by remember { mutableStateOf(listOf<String>()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                imeStatus = ImeStatusHelper.checkStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Scrollable studio header + controls + typing pad
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Studio Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.2f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(StudioSurface)
            ) {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_hero_studio_1798359810013)
                } else null
                AsyncImage(
                    model = R.drawable.img_hero_studio_1798359810013,
                    contentDescription = "FEYBOARD guitar and keyboard studio banner",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    ObsidianBg.copy(alpha = 0.90f),
                                    ObsidianBg.copy(alpha = 0.45f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ElectricCoral.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, ElectricCoral.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = ElectricCoral, modifier = Modifier.size(12.dp))
                            Text(
                                text = "${settings.enabledFeatures.size}/45 FEATURES ON",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkPrimary
                            )
                        }
                    }
                    Text(
                        text = "FEYBOARD",
                        style = MaterialTheme.typography.headlineLarge,
                        color = InkPrimary
                    )
                    Text(
                        text = "Type words. Strum guitar. Save ringtones.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                }
            }

            // System Keyboard Activation Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioSurfaceElevated,
                border = BorderStroke(
                    1.dp,
                    if (imeStatus.isDefault) SuccessGreen.copy(alpha = 0.55f) else ElectricCoral.copy(alpha = 0.45f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (imeStatus.isDefault) SuccessGreen.copy(alpha = 0.16f) else ElectricCoral.copy(alpha = 0.16f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (imeStatus.isDefault) Icons.Filled.CheckCircle else Icons.Filled.Keyboard,
                                        contentDescription = null,
                                        tint = if (imeStatus.isDefault) SuccessGreen else ElectricCoral,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = when {
                                        imeStatus.isDefault -> "FEYBOARD is Active"
                                        imeStatus.isEnabled -> "Step 2: Select Default"
                                        else -> "Set as Default Keyboard"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPrimary
                                )
                                Text(
                                    text = when {
                                        imeStatus.isDefault -> "Active across WhatsApp, SMS & all apps"
                                        imeStatus.isEnabled -> "Tap Select below to switch from your old keyboard"
                                        else -> "Enable FEYBOARD in Android settings"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { ImeStatusHelper.openInputMethodSettings(context) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("enable_ime_button"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (imeStatus.isEnabled) "Enabled ✓" else "1. Enable", maxLines = 1)
                        }
                        Button(
                            onClick = { ImeStatusHelper.showKeyboardPicker(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCoral, contentColor = ObsidianBg),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_ime_button"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.Keyboard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (imeStatus.isDefault) "Switch" else "2. Select", maxLines = 1)
                        }
                    }
                }
            }

            // Quick Instrument Selector Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Sound Instrument", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                Surface(
                    onClick = onOpenBackdrop,
                    shape = CircleShape,
                    color = LuminousTeal.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, LuminousTeal.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Videocam, contentDescription = null, tint = LuminousTeal, modifier = Modifier.size(14.dp))
                        Text(
                            text = if (settings.backdropMode == BackdropMode.CUSTOM_VIDEO) "Video Active" else "Add Video BG",
                            style = MaterialTheme.typography.labelSmall,
                            color = LuminousTeal
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InstrumentType.entries.forEach { inst ->
                    val selected = settings.instrument == inst
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectInstrument(inst) },
                        label = { Text(inst.shortLabel, maxLines = 1) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(15.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(inst.badgeColorHex).copy(alpha = 0.25f),
                            selectedLabelColor = InkPrimary,
                            selectedLeadingIconColor = Color(inst.badgeColorHex)
                        ),
                        modifier = Modifier.testTag("instrument_${inst.id}")
                    )
                }
            }

            // Scale Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MusicalScale.entries.forEach { scale ->
                    val selected = settings.scale == scale
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectScale(scale) },
                        label = { Text(scale.label, maxLines = 1, fontFamily = MonoFontFamily, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LuminousTeal.copy(alpha = 0.22f),
                            selectedLabelColor = LuminousTeal
                        )
                    )
                }
            }

            // Live Typing & Ringtone Capture Pad
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (typedPreview.isEmpty()) "Start typing below..." else typedPreview,
                            fontFamily = DisplayFontFamily,
                            fontSize = 16.sp,
                            color = if (typedPreview.isEmpty()) InkSecondary else InkPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                typedPreview = ""
                                viewModel.clearCurrentRecording()
                            },
                            modifier = Modifier.testTag("clear_typing_pad")
                        ) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear text and recording", tint = InkSecondary)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isPlayingLive = playingId == -1
                        OutlinedButton(
                            onClick = {
                                if (isPlayingLive) viewModel.stopPlayback() else viewModel.playLiveSession()
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("play_live_melody_button")
                        ) {
                            Icon(
                                imageVector = if (isPlayingLive) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isPlayingLive) "Stop" else "Play (${recordedNotes.size}♪)", maxLines = 1)
                        }

                        Button(
                            onClick = {
                                viewModel.saveCurrentSessionAsMelody()
                                onOpenStudio()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = WarmAmber, contentColor = ObsidianBg),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_ringtone_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Save Ringtone", maxLines = 1)
                        }

                        IconButton(onClick = onOpenStudio) {
                            Icon(Icons.Filled.LibraryMusic, contentDescription = "Open Ringtone Studio", tint = LuminousTeal)
                        }
                    }
                }
            }
        }

        // Docked Real Live Musical Keyboard Preview
        MusicalKeyboardView(
            settings = settings,
            audioEnergy = audioEnergy,
            lastNoteName = lastNoteName,
            isRecording = isRecording,
            recordedCount = recordedNotes.size,
            synth = viewModel.synth,
            onCommitText = { text ->
                undoStack = (undoStack + typedPreview).takeLast(25)
                redoStack = emptyList()
                typedPreview = (typedPreview + text).takeLast(140)
            },
            onBackspace = {
                if (typedPreview.isNotEmpty()) {
                    undoStack = (undoStack + typedPreview).takeLast(25)
                    typedPreview = typedPreview.dropLast(1)
                }
            },
            onDeleteWord = {
                if (typedPreview.isNotEmpty()) {
                    undoStack = (undoStack + typedPreview).takeLast(25)
                    val trimmed = typedPreview.trimEnd()
                    val idx = trimmed.lastIndexOf(' ')
                    typedPreview = if (idx >= 0) trimmed.substring(0, idx + 1) else ""
                }
            },
            onEnter = {
                typedPreview += "\n"
            },
            onMoveCursor = { _ -> },
            onUndo = {
                if (undoStack.isNotEmpty()) {
                    redoStack = (redoStack + typedPreview).takeLast(25)
                    typedPreview = undoStack.last()
                    undoStack = undoStack.dropLast(1)
                }
            },
            onRedo = {
                if (redoStack.isNotEmpty()) {
                    undoStack = (undoStack + typedPreview).takeLast(25)
                    typedPreview = redoStack.last()
                    redoStack = redoStack.dropLast(1)
                }
            },
            onToggleMute = { viewModel.toggleMute() },
            onToggleLanguage = { viewModel.toggleLanguage() },
            onToggleRecord = { viewModel.toggleRecording() },
            onCycleInstrument = { viewModel.cycleInstrument() },
            onNotePlayed = { noteIndex, label, isChord ->
                viewModel.recordKey(noteIndex, label, isChord)
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
