package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.MelodyViewModel
import com.example.data.AnimatedScene
import com.example.data.BackdropMode
import com.example.data.BuiltinArtTheme
import com.example.data.KeyShapeMode
import com.example.data.KeyboardHeightMode
import com.example.data.OneHandMode
import com.example.ui.keyboard.KeyboardBackdropLayer
import com.example.ui.keyboard.drawableRes
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LuminousTeal
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.WarmAmber
import java.io.File

@Composable
fun BackdropScreen(
    viewModel: MelodyViewModel,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val audioEnergy by viewModel.audioEnergy.collectAsStateWithLifecycle()

    // Zero-permission Android Photo Picker for looping Video Background!
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.importVideoBackdrop(uri)
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.importImageBackdrop(uri)
    }

    val hasCustomVideo = !settings.customVideoPath.isNullOrBlank() && File(settings.customVideoPath!!).exists()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Video & Theme Studio", style = MaterialTheme.typography.headlineLarge, color = InkPrimary)
            Text(
                "Set a repeating looping video, live motion shader, or artwork right behind your keyboard keys.",
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary
            )
        }

        // Live Keyboard Backdrop Mini Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(StudioSurface)
        ) {
            KeyboardBackdropLayer(
                settings = settings,
                audioEnergy = audioEnergy,
                modifier = Modifier.fillMaxSize()
            )
            // Simulated translucent keycap grid preview
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom)
            ) {
                Surface(
                    shape = CircleShape,
                    color = ObsidianBg.copy(alpha = 0.68f),
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            if (settings.backdropMode == BackdropMode.CUSTOM_VIDEO) Icons.Filled.Repeat else Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = LuminousTeal,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = when (settings.backdropMode) {
                                BackdropMode.CUSTOM_VIDEO -> "LOOPING VIDEO ACTIVE"
                                BackdropMode.CUSTOM_IMAGE -> "CUSTOM PHOTO ACTIVE"
                                BackdropMode.THEME_IMAGE -> settings.builtinArtTheme.label.uppercase()
                                BackdropMode.ANIMATED_SCENE -> settings.animatedScene.label.uppercase()
                            },
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            color = InkPrimary
                        )
                    }
                }
                listOf(listOf("Q", "W", "E", "R", "T", "Y", "U", "I"), listOf("A", "S", "D", "F", "G", "H", "J", "K")).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        row.forEach { key ->
                            Surface(
                                shape = RoundedCornerShape(settings.keyShapeMode.cornerDp.dp),
                                color = Color(0xFF1A1D2D).copy(alpha = settings.keyOpacity),
                                border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.18f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(key, color = InkPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Video Background Upload Card (standout requested feature!)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = StudioSurfaceElevated,
            border = BorderStroke(1.dp, LuminousTeal.copy(alpha = 0.55f))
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LuminousTeal.copy(alpha = 0.18f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = LuminousTeal, modifier = Modifier.size(22.dp))
                            }
                        }
                        Column {
                            Text("Looping Video Background", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                            Text(
                                "Pick any MP4/MOV video — plays silently on infinite loop behind your keys.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary
                            )
                        }
                    }
                    if (hasCustomVideo) {
                        IconButton(onClick = { viewModel.clearCustomVideo() }) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove custom video", tint = InkSecondary)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LuminousTeal, contentColor = ObsidianBg),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_video_button")
                    ) {
                        Icon(Icons.Filled.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (hasCustomVideo) "Change Video" else "Pick Video", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_image_button")
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Photo", maxLines = 1)
                    }
                }
            }
        }

        // Built-in Live Animated Motion Scenes
        Text("Live Motion Backdrops", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AnimatedScene.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { scene ->
                        val selected = settings.backdropMode == BackdropMode.ANIMATED_SCENE && settings.animatedScene == scene
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = StudioSurfaceElevated,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) ElectricCoral else StudioBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(86.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { viewModel.selectAnimatedScene(scene) }
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                KeyboardBackdropLayer(
                                    settings = settings.copy(
                                        backdropMode = BackdropMode.ANIMATED_SCENE,
                                        animatedScene = scene,
                                        videoDimAlpha = 0.2f
                                    ),
                                    audioEnergy = audioEnergy,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.85f))
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(10.dp)
                                ) {
                                    Text(scene.label, style = MaterialTheme.typography.titleMedium, color = InkPrimary, maxLines = 1)
                                    Text(scene.subtitle, fontSize = 10.sp, color = InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (selected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = ElectricCoral,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Generated Theme Artwork Gallery
        Text("Studio Artwork Themes", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BuiltinArtTheme.entries.forEach { art ->
                val selected = settings.backdropMode == BackdropMode.THEME_IMAGE && settings.builtinArtTheme == art
                val resId = art.drawableRes()
                val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) WarmAmber else StudioBorder),
                    modifier = Modifier
                        .width(148.dp)
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { viewModel.selectBuiltinArt(art) }
                ) {
                    Box {
                        AsyncImage(
                            model = resId,
                            contentDescription = art.label,
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.82f))))
                        )
                        Text(
                            text = art.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = InkPrimary,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                        )
                    }
                }
            }
        }

        // Fine-tune Sliders & Keycap Shape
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Key Glass Opacity", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Text("${(settings.keyOpacity * 100).toInt()}%", fontFamily = MonoFontFamily, fontSize = 12.sp, color = ElectricCoral)
                }
                Slider(
                    value = settings.keyOpacity,
                    onValueChange = { viewModel.updateKeyOpacity(it) },
                    valueRange = 0.12f..0.95f,
                    colors = SliderDefaults.colors(thumbColor = ElectricCoral, activeTrackColor = ElectricCoral)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Video Dimmer Veil", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Text("${(settings.videoDimAlpha * 100).toInt()}%", fontFamily = MonoFontFamily, fontSize = 12.sp, color = LuminousTeal)
                }
                Slider(
                    value = settings.videoDimAlpha,
                    onValueChange = { viewModel.updateVideoDim(it) },
                    valueRange = 0f..0.85f,
                    colors = SliderDefaults.colors(thumbColor = LuminousTeal, activeTrackColor = LuminousTeal)
                )

                Text("Keycap Shape", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KeyShapeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.keyShapeMode == mode,
                            onClick = { viewModel.updateKeyShape(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }

                Text("Keyboard Height", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeyboardHeightMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.heightMode == mode,
                            onClick = { viewModel.updateHeightMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }

                Text("One-Handed Reach Dock", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OneHandMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.oneHandMode == mode,
                            onClick = { viewModel.updateOneHand(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
