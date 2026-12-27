package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MelodyViewModel
import com.example.data.FeatureCatalog
import com.example.data.InstrumentType
import com.example.data.SavedMelodyEntity
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LuminousTeal
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.WarmAmber
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun StudioScreen(
    viewModel: MelodyViewModel,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val savedMelodies by viewModel.savedMelodies.collectAsStateWithLifecycle()
    val recordedNotes by viewModel.recordedNotes.collectAsStateWithLifecycle()
    val sessionText by viewModel.recordedSessionText.collectAsStateWithLifecycle()
    val playingId by viewModel.playingMelodyId.collectAsStateWithLifecycle()
    val isLoop by viewModel.isLoopPreview.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()

    var customTitle by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Ringtone Studio", style = MaterialTheme.typography.headlineLarge, color = InkPrimary)
                Text(
                    "Turn every word you type into a real downloadable WAV ringtone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            }
        }

        // Current Live Recording Deck
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = StudioSurfaceElevated,
                border = BorderStroke(1.dp, ElectricCoral.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = ElectricCoral, modifier = Modifier.size(20.dp))
                            Text("Active Typing Capture", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        }
                        Surface(shape = CircleShape, color = ElectricCoral.copy(alpha = 0.18f)) {
                            Text(
                                text = "${recordedNotes.size} notes",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                color = ElectricCoral,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    WaveformStrip(
                        seedCount = recordedNotes.size.coerceAtLeast(16),
                        isPlaying = playingId == -1,
                        accent = ElectricCoral,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    )

                    if (sessionText.isNotBlank()) {
                        Text(
                            text = "\"$sessionText\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedTextField(
                        value = customTitle,
                        onValueChange = { customTitle = it },
                        placeholder = { Text("Optional ringtone title (auto-names if empty)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ringtone_title_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (playingId == -1) viewModel.stopPlayback() else viewModel.playLiveSession()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                if (playingId == -1) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (playingId == -1) "Stop" else "Preview")
                        }
                        Button(
                            onClick = {
                                viewModel.saveCurrentSessionAsMelody(customTitle.takeIf { it.isNotBlank() })
                                customTitle = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCoral, contentColor = ObsidianBg),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_save_melody_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save Clip")
                        }
                    }
                }
            }
        }

        // Studio Engine Controls (Volume, BPM, Loop, Drums)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Master Synth Volume", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        Text(
                            "${(settings.volume * 100).toInt()}%",
                            fontFamily = MonoFontFamily,
                            color = LuminousTeal,
                            fontSize = 12.sp
                        )
                    }
                    Slider(
                        value = settings.volume,
                        onValueChange = { viewModel.updateVolume(it) },
                        colors = SliderDefaults.colors(thumbColor = LuminousTeal, activeTrackColor = LuminousTeal)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Playback Tempo", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        Text(
                            "${settings.bpm} BPM",
                            fontFamily = MonoFontFamily,
                            color = WarmAmber,
                            fontSize = 12.sp
                        )
                    }
                    Slider(
                        value = settings.bpm.toFloat(),
                        onValueChange = { viewModel.updateBpm(it.toInt()) },
                        valueRange = 60f..180f,
                        colors = SliderDefaults.colors(thumbColor = WarmAmber, activeTrackColor = WarmAmber)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = isLoop,
                            onClick = { viewModel.toggleLoopPreview() },
                            label = { Text("Loop Repeat") },
                            leadingIcon = { Icon(Icons.Filled.Loop, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LuminousTeal.copy(alpha = 0.22f),
                                selectedLabelColor = LuminousTeal
                            )
                        )
                        FilterChip(
                            selected = settings.hasFeature(FeatureCatalog.F_DRUM_LOOP),
                            onClick = { viewModel.toggleFeature(FeatureCatalog.F_DRUM_LOOP) },
                            label = { Text("Backing Drums") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WarmAmber.copy(alpha = 0.22f),
                                selectedLabelColor = WarmAmber
                            )
                        )
                    }
                }
            }
        }

        // Library Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Saved Ringtones (${savedMelodies.size})", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                if (isExporting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = ElectricCoral)
                }
            }
        }

        if (savedMelodies.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = InkMuted, modifier = Modifier.size(38.dp))
                        Text("No saved ringtones yet", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        Text(
                            "Type a message on the Play tab keyboard, then tap Save Ringtone to compose and export real WAV audio.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                    }
                }
            }
        } else {
            items(savedMelodies, key = { it.id }) { melody ->
                SavedMelodyCard(
                    melody = melody,
                    isPlaying = playingId == melody.id,
                    onPlay = { viewModel.playSavedMelody(melody) },
                    onRemix = { viewModel.remixMelodyInstrument(melody) },
                    onExport = { viewModel.exportRingtone(melody, shareAfter = false) },
                    onShare = { viewModel.exportRingtone(melody, shareAfter = true) },
                    onDelete = { viewModel.deleteMelody(melody) }
                )
            }
        }
    }
}

@Composable
private fun SavedMelodyCard(
    melody: SavedMelodyEntity,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onRemix: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val instrument = InstrumentType.fromId(melody.instrumentId)
    val accent = Color(instrument.badgeColorHex)
    val durationSec = (melody.durationMs / 1000f).coerceAtLeast(1f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, if (isPlaying) accent else StudioBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = onPlay,
                    shape = CircleShape,
                    color = accent,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Stop playback" else "Play melody",
                            tint = ObsidianBg,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = melody.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${instrument.shortLabel} · ${melody.noteCount}♪ · ${"%.1f".format(durationSec)}s · ${melody.bpm} BPM",
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        color = accent
                    )
                    Text(
                        text = melody.typedText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            WaveformStrip(
                seedCount = melody.noteCount + melody.id,
                isPlaying = isPlaying,
                accent = accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(
                        onClick = onExport,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save WAV", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onRemix,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Remix", fontSize = 12.sp)
                    }
                }
                Row {
                    IconButton(onClick = onShare) {
                        Icon(Icons.Filled.Share, contentDescription = "Share WAV ringtone", tint = LuminousTeal)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete ringtone", tint = InkMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun WaveformStrip(
    seedCount: Int,
    isPlaying: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "wf")
    val anim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "wf_phase"
    )
    Canvas(modifier = modifier) {
        val bars = 36
        val step = size.width / bars
        for (i in 0 until bars) {
            val base = (0.28f + 0.62f * abs(sin((i + seedCount) * 0.65f))).coerceIn(0.18f, 0.95f)
            val motion = if (isPlaying) (0.55f + 0.45f * abs(sin(anim + i * 0.4f))) else 0.72f
            val h = size.height * base * motion
            drawRoundRect(
                color = accent.copy(alpha = if (isPlaying) 0.92f else 0.48f),
                topLeft = Offset(i * step + 1f, (size.height - h) / 2f),
                size = Size((step - 3f).coerceAtLeast(2f), h),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }
}
