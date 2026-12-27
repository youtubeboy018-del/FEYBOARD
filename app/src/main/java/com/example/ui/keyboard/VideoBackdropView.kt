package com.example.ui.keyboard

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AnimatedScene
import com.example.data.BackdropMode
import com.example.data.BuiltinArtTheme
import com.example.data.FeatureCatalog
import com.example.data.KeyboardSettings
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.LuminousTeal
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.WarmAmber
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun BuiltinArtTheme.drawableRes(): Int = when (this) {
    BuiltinArtTheme.AURORA -> R.drawable.img_theme_aurora_1798359810364
    BuiltinArtTheme.SUNSET -> R.drawable.img_theme_sunset_1798359811372
    BuiltinArtTheme.RAIN -> R.drawable.img_theme_rain_1798359808899
    BuiltinArtTheme.HERO -> R.drawable.img_hero_studio_1798359810013
}

/**
 * Renders the keyboard backdrop layer:
 * 1) Real muted infinitely looping video via TextureView + MediaPlayer
 * 2) Built-in generated artwork or custom picked image via Coil AsyncImage
 * 3) Procedural 60fps Canvas animated scenes reactive to keystroke audio energy
 */
@Composable
fun KeyboardBackdropLayer(
    settings: KeyboardSettings,
    audioEnergy: Float,
    modifier: Modifier = Modifier
) {
    val videoAllowed = settings.hasFeature(FeatureCatalog.F_VIDEO_LOOP)
    val motionAllowed = settings.hasFeature(FeatureCatalog.F_ANIMATED_SHADERS)
    val dimAlpha = if (settings.hasFeature(FeatureCatalog.F_VIDEO_DIMMER)) settings.videoDimAlpha else 0.12f
    val nightEyeCare = settings.hasFeature(FeatureCatalog.F_STEALTH_NIGHT)

    Box(modifier = modifier.background(ObsidianBg)) {
        when {
            settings.backdropMode == BackdropMode.CUSTOM_VIDEO &&
                videoAllowed &&
                !settings.customVideoPath.isNullOrBlank() &&
                File(settings.customVideoPath).exists() -> {
                LoopingVideoTexture(
                    videoPath = settings.customVideoPath,
                    modifier = Modifier.fillMaxSize()
                )
            }

            settings.backdropMode == BackdropMode.CUSTOM_IMAGE &&
                !settings.customImagePath.isNullOrBlank() &&
                File(settings.customImagePath).exists() -> {
                AsyncImage(
                    model = File(settings.customImagePath),
                    contentDescription = "Custom keyboard background",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            settings.backdropMode == BackdropMode.THEME_IMAGE -> {
                val resId = settings.builtinArtTheme.drawableRes()
                val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
                AsyncImage(
                    model = resId,
                    contentDescription = settings.builtinArtTheme.label,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            motionAllowed -> {
                AnimatedMotionScene(
                    scene = settings.animatedScene,
                    audioEnergy = audioEnergy,
                    modifier = Modifier.fillMaxSize()
                )
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF151828), ObsidianBg)
                            )
                        )
                )
            }
        }

        // Smart dimmer overlay keeps key labels razor-sharp on bright videos/photos
        if (dimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg.copy(alpha = dimAlpha))
            )
        }

        // Night eye-care warm tint
        if (nightEyeCare) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x663B1E08))
            )
        }
    }
}

@Composable
private fun LoopingVideoTexture(
    videoPath: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mediaPlayerHolder = remember { arrayOfNulls<MediaPlayer>(1) }
    val surfaceHolder = remember { arrayOfNulls<Surface>(1) }

    fun configureAndStart(textureView: TextureView, surfaceTexture: SurfaceTexture) {
        try {
            mediaPlayerHolder[0]?.release()
            surfaceHolder[0]?.release()
            val surface = Surface(surfaceTexture)
            surfaceHolder[0] = surface
            val mp = MediaPlayer().apply {
                setDataSource(videoPath)
                setSurface(surface)
                isLooping = true
                setVolume(0f, 0f) // Silent looping video so guitar key sounds shine cleanly
                setOnPreparedListener { player ->
                    applyCenterCropMatrix(textureView, player.videoWidth, player.videoHeight)
                    player.start()
                }
                setOnVideoSizeChangedListener { _, w, h ->
                    applyCenterCropMatrix(textureView, w, h)
                }
                prepareAsync()
            }
            mediaPlayerHolder[0] = mp
        } catch (_: Throwable) {
            // Gracefully ignore unreadable media file
        }
    }

    val textureRef = remember { arrayOfNulls<TextureView>(1) }

    LaunchedEffect(videoPath) {
        val tv = textureRef[0]
        if (tv != null && tv.isAvailable) {
            tv.surfaceTexture?.let { configureAndStart(tv, it) }
        }
    }

    DisposableEffect(context) {
        onDispose {
            try {
                mediaPlayerHolder[0]?.stop()
            } catch (_: Throwable) {
            }
            try {
                mediaPlayerHolder[0]?.release()
                surfaceHolder[0]?.release()
            } catch (_: Throwable) {
            }
            mediaPlayerHolder[0] = null
            surfaceHolder[0] = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                textureRef[0] = this
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        configureAndStart(this@apply, surface)
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                        mediaPlayerHolder[0]?.let {
                            applyCenterCropMatrix(this@apply, it.videoWidth, it.videoHeight)
                        }
                    }

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        try {
                            mediaPlayerHolder[0]?.stop()
                            mediaPlayerHolder[0]?.release()
                        } catch (_: Throwable) {
                        }
                        mediaPlayerHolder[0] = null
                        surfaceHolder[0]?.release()
                        surfaceHolder[0] = null
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                }
            }
        }
    )
}

private fun applyCenterCropMatrix(view: TextureView, videoWidth: Int, videoHeight: Int) {
    if (videoWidth <= 0 || videoHeight <= 0 || view.width <= 0 || view.height <= 0) return
    val viewRatio = view.width.toFloat() / view.height.toFloat()
    val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
    val scaleX: Float
    val scaleY: Float
    if (videoRatio > viewRatio) {
        scaleX = videoRatio / viewRatio
        scaleY = 1f
    } else {
        scaleX = 1f
        scaleY = viewRatio / videoRatio
    }
    val matrix = Matrix()
    matrix.setScale(scaleX, scaleY, view.width / 2f, view.height / 2f)
    view.setTransform(matrix)
}

@Composable
private fun AnimatedMotionScene(
    scene: AnimatedScene,
    audioEnergy: Float,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "backdrop_motion")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scene_phase"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scene_pulse"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val t = phase * 2f * PI.toFloat()
        val boost = audioEnergy.coerceIn(0f, 1f)

        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF0E101C), Color(0xFF171324), Color(0xFF0A0B12))
            )
        )

        when (scene) {
            AnimatedScene.AURORA_WAVE -> {
                val c1 = Offset(w * (0.25f + 0.16f * sin(t)), h * (0.35f + 0.12f * cos(t)))
                val c2 = Offset(w * (0.78f - 0.18f * cos(t)), h * (0.65f + 0.14f * sin(t)))
                val c3 = Offset(w * (0.5f + 0.22f * sin(t * 1.5f)), h * (0.28f + 0.18f * sin(t)))
                drawCircle(
                    brush = Brush.radialGradient(listOf(LuminousTeal.copy(alpha = 0.48f + boost * 0.2f), Color.Transparent), c1, w * 0.58f),
                    radius = w * 0.58f,
                    center = c1
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(ElectricCoral.copy(alpha = 0.44f + boost * 0.2f), Color.Transparent), c2, w * 0.52f),
                    radius = w * 0.52f,
                    center = c2
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(WarmAmber.copy(alpha = 0.26f + boost * 0.18f), Color.Transparent), c3, w * 0.45f),
                    radius = w * 0.45f,
                    center = c3
                )
                // Flowing guitar-string wave lines
                for (lineIdx in 0..3) {
                    val path = Path()
                    val yBase = h * (0.28f + lineIdx * 0.16f)
                    val amp = h * (0.04f + boost * 0.08f)
                    val steps = 28
                    for (s in 0..steps) {
                        val x = w * s / steps
                        val y = yBase + sin((s / 4.2f) + t + lineIdx * 1.1f) * amp
                        if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    val color = when (lineIdx % 3) {
                        0 -> LuminousTeal
                        1 -> ElectricCoral
                        else -> WarmAmber
                    }
                    drawPath(
                        path = path,
                        color = color.copy(alpha = 0.28f + boost * 0.22f),
                        style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                    )
                }
            }

            AnimatedScene.EQUALIZER_PULSE -> {
                val barCount = 24
                val barW = w / (barCount * 1.35f)
                val gap = barW * 0.35f
                for (i in 0 until barCount) {
                    val norm = i.toFloat() / barCount
                    val wave = (0.28f + 0.36f * sin(t * 2f + i * 0.65f) + 0.25f * pulse).coerceIn(0.12f, 1f)
                    val barH = h * (wave * 0.55f + boost * 0.38f).coerceAtMost(0.92f)
                    val x = gap + i * (barW + gap)
                    val col = when {
                        norm < 0.35f -> LuminousTeal
                        norm < 0.7f -> ElectricCoral
                        else -> WarmAmber
                    }
                    drawRoundRect(
                        color = col.copy(alpha = 0.35f + boost * 0.3f),
                        topLeft = Offset(x, h - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }

            AnimatedScene.EMBER_SPARKS -> {
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1A0D12), Color(0xFF2B1316), Color(0xFF0E0910))
                    )
                )
                for (i in 0..22) {
                    val seed = i * 73.13f
                    val progress = ((phase + (i * 0.09f)) % 1f)
                    val x = (w * ((sin(seed) * 0.5f + 0.5f) + 0.05f * sin(t + i))).coerceIn(0f, w)
                    val y = h * (1f - progress)
                    val rad = (2.5f + (i % 5) * 2.2f) * (1f + boost * 0.6f)
                    val alpha = sin(progress * PI.toFloat()).coerceIn(0f, 1f) * 0.75f
                    val color = if (i % 2 == 0) ElectricCoral else WarmAmber
                    drawCircle(color.copy(alpha = alpha), rad, Offset(x, y))
                }
            }

            AnimatedScene.RAIN_STREAKS -> {
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0B1320), Color(0xFF101C2C), Color(0xFF090D16))
                    )
                )
                // Soft city bokeh circles
                drawCircle(ElectricCoral.copy(alpha = 0.16f), w * 0.2f, Offset(w * 0.2f, h * 0.75f))
                drawCircle(LuminousTeal.copy(alpha = 0.18f), w * 0.22f, Offset(w * 0.8f, h * 0.62f))
                drawCircle(WarmAmber.copy(alpha = 0.14f), w * 0.16f, Offset(w * 0.5f, h * 0.45f))
                for (i in 0..32) {
                    val xStart = ((i * 67f) % 100f) / 100f * w
                    val dropProgress = (phase * 2.2f + (i * 0.13f)) % 1f
                    val yStart = dropProgress * (h + 60f) - 40f
                    drawLine(
                        color = Color(0xFFA5F3FC).copy(alpha = 0.28f + (i % 3) * 0.08f),
                        start = Offset(xStart, yStart),
                        end = Offset(xStart - 10f, yStart + 34f),
                        strokeWidth = 2f,
                        cap = StrokeCap.Round
                    )
                }
            }

            AnimatedScene.MATRIX_NOTES -> {
                for (i in 0..20) {
                    val x = w * ((i + 0.5f) / 21f)
                    val p = (phase * 1.4f + (i * 0.17f)) % 1f
                    val y = p * h
                    val col = if (i % 3 == 0) LuminousTeal else if (i % 3 == 1) ElectricCoral else WarmAmber
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, col.copy(alpha = 0.55f + boost * 0.2f)),
                            startY = y - 80f,
                            endY = y
                        ),
                        start = Offset(x, y - 80f),
                        end = Offset(x, y),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(col.copy(alpha = 0.8f), 4.5f + boost * 2.5f, Offset(x, y))
                }
            }

            AnimatedScene.STARFIELD_DRIFT -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF312E81).copy(alpha = 0.55f), Color.Transparent), Offset(w * 0.3f, h * 0.35f), w * 0.6f),
                    radius = w * 0.6f,
                    center = Offset(w * 0.3f, h * 0.35f)
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(ElectricCoral.copy(alpha = 0.22f), Color.Transparent), Offset(w * 0.78f, h * 0.72f), w * 0.5f),
                    radius = w * 0.5f,
                    center = Offset(w * 0.78f, h * 0.72f)
                )
                for (i in 0..38) {
                    val x = ((i * 97f + phase * 180f * (1f + (i % 3) * 0.4f)) % w)
                    val y = ((i * 53f) % h)
                    val twinkle = (0.4f + 0.6f * sin(t + i * 1.3f)).coerceIn(0.2f, 1f)
                    val radius = (1.5f + (i % 3) * 1.3f) * (1f + boost * 0.4f)
                    drawCircle(Color.White.copy(alpha = twinkle * 0.72f), radius, Offset(x, y))
                }
            }
        }
    }
}
