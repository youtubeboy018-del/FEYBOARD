package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.melodyDataStore by preferencesDataStore(name = "melodykeys_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val INSTRUMENT = stringPreferencesKey("instrument")
        val SCALE = stringPreferencesKey("scale")
        val VOLUME = floatPreferencesKey("volume")
        val BPM = intPreferencesKey("bpm")
        val MUTED = booleanPreferencesKey("muted")
        val BACKDROP_MODE = stringPreferencesKey("backdrop_mode")
        val ANIMATED_SCENE = stringPreferencesKey("animated_scene")
        val BUILTIN_ART = stringPreferencesKey("builtin_art")
        val CUSTOM_VIDEO = stringPreferencesKey("custom_video")
        val CUSTOM_IMAGE = stringPreferencesKey("custom_image")
        val VIDEO_DIM = floatPreferencesKey("video_dim")
        val KEY_OPACITY = floatPreferencesKey("key_opacity")
        val LANGUAGE = stringPreferencesKey("language")
        val HEIGHT_MODE = stringPreferencesKey("height_mode")
        val KEY_SHAPE = stringPreferencesKey("key_shape")
        val ONE_HAND = stringPreferencesKey("one_hand")
        val ENABLED_FEATURES = stringSetPreferencesKey("enabled_features")
        val CLIPBOARD_SNIPPETS = stringPreferencesKey("clipboard_snippets")
    }

    val settingsFlow: Flow<KeyboardSettings> = context.melodyDataStore.data.map { prefs ->
        val rawSnippets = prefs[Keys.CLIPBOARD_SNIPPETS]
        val snippets = if (rawSnippets.isNullOrBlank()) {
            KeyboardSettings().clipboardSnippets
        } else {
            rawSnippets.split("||").filter { it.isNotBlank() }
        }
        KeyboardSettings(
            instrument = InstrumentType.fromId(prefs[Keys.INSTRUMENT] ?: InstrumentType.ACOUSTIC_GUITAR.id),
            scale = MusicalScale.fromId(prefs[Keys.SCALE] ?: MusicalScale.PENTATONIC.id),
            volume = prefs[Keys.VOLUME] ?: 0.85f,
            bpm = prefs[Keys.BPM] ?: 112,
            isMuted = prefs[Keys.MUTED] ?: false,
            backdropMode = BackdropMode.fromId(prefs[Keys.BACKDROP_MODE] ?: BackdropMode.ANIMATED_SCENE.id),
            animatedScene = AnimatedScene.fromId(prefs[Keys.ANIMATED_SCENE] ?: AnimatedScene.AURORA_WAVE.id),
            builtinArtTheme = BuiltinArtTheme.fromId(prefs[Keys.BUILTIN_ART] ?: BuiltinArtTheme.AURORA.id),
            customVideoPath = prefs[Keys.CUSTOM_VIDEO]?.takeIf { it.isNotBlank() },
            customImagePath = prefs[Keys.CUSTOM_IMAGE]?.takeIf { it.isNotBlank() },
            videoDimAlpha = prefs[Keys.VIDEO_DIM] ?: 0.42f,
            keyOpacity = prefs[Keys.KEY_OPACITY] ?: 0.56f,
            language = KeyboardLanguage.fromId(prefs[Keys.LANGUAGE] ?: KeyboardLanguage.ENGLISH.id),
            heightMode = KeyboardHeightMode.fromId(prefs[Keys.HEIGHT_MODE] ?: KeyboardHeightMode.NORMAL.id),
            keyShapeMode = KeyShapeMode.fromId(prefs[Keys.KEY_SHAPE] ?: KeyShapeMode.SOFT.id),
            oneHandMode = OneHandMode.fromId(prefs[Keys.ONE_HAND] ?: OneHandMode.OFF.id),
            enabledFeatures = prefs[Keys.ENABLED_FEATURES] ?: FeatureCatalog.defaultEnabledIds,
            clipboardSnippets = snippets
        )
    }

    suspend fun updateInstrument(instrument: InstrumentType) {
        context.melodyDataStore.edit { it[Keys.INSTRUMENT] = instrument.id }
    }

    suspend fun updateScale(scale: MusicalScale) {
        context.melodyDataStore.edit { it[Keys.SCALE] = scale.id }
    }

    suspend fun updateVolume(volume: Float) {
        context.melodyDataStore.edit { it[Keys.VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun updateBpm(bpm: Int) {
        context.melodyDataStore.edit { it[Keys.BPM] = bpm.coerceIn(60, 180) }
    }

    suspend fun updateMuted(muted: Boolean) {
        context.melodyDataStore.edit { it[Keys.MUTED] = muted }
    }

    suspend fun updateBackdropMode(mode: BackdropMode) {
        context.melodyDataStore.edit { it[Keys.BACKDROP_MODE] = mode.id }
    }

    suspend fun updateAnimatedScene(scene: AnimatedScene) {
        context.melodyDataStore.edit {
            it[Keys.ANIMATED_SCENE] = scene.id
            it[Keys.BACKDROP_MODE] = BackdropMode.ANIMATED_SCENE.id
        }
    }

    suspend fun updateBuiltinArt(art: BuiltinArtTheme) {
        context.melodyDataStore.edit {
            it[Keys.BUILTIN_ART] = art.id
            it[Keys.BACKDROP_MODE] = BackdropMode.THEME_IMAGE.id
        }
    }

    suspend fun updateCustomVideoPath(path: String?) {
        context.melodyDataStore.edit {
            if (path.isNullOrBlank()) {
                it.remove(Keys.CUSTOM_VIDEO)
                it[Keys.BACKDROP_MODE] = BackdropMode.ANIMATED_SCENE.id
            } else {
                it[Keys.CUSTOM_VIDEO] = path
                it[Keys.BACKDROP_MODE] = BackdropMode.CUSTOM_VIDEO.id
            }
        }
    }

    suspend fun updateCustomImagePath(path: String?) {
        context.melodyDataStore.edit {
            if (path.isNullOrBlank()) {
                it.remove(Keys.CUSTOM_IMAGE)
                it[Keys.BACKDROP_MODE] = BackdropMode.ANIMATED_SCENE.id
            } else {
                it[Keys.CUSTOM_IMAGE] = path
                it[Keys.BACKDROP_MODE] = BackdropMode.CUSTOM_IMAGE.id
            }
        }
    }

    suspend fun updateVideoDim(alpha: Float) {
        context.melodyDataStore.edit { it[Keys.VIDEO_DIM] = alpha.coerceIn(0f, 0.85f) }
    }

    suspend fun updateKeyOpacity(opacity: Float) {
        context.melodyDataStore.edit { it[Keys.KEY_OPACITY] = opacity.coerceIn(0.12f, 0.95f) }
    }

    suspend fun updateLanguage(language: KeyboardLanguage) {
        context.melodyDataStore.edit { it[Keys.LANGUAGE] = language.id }
    }

    suspend fun updateHeightMode(mode: KeyboardHeightMode) {
        context.melodyDataStore.edit { it[Keys.HEIGHT_MODE] = mode.id }
    }

    suspend fun updateKeyShape(mode: KeyShapeMode) {
        context.melodyDataStore.edit { it[Keys.KEY_SHAPE] = mode.id }
    }

    suspend fun updateOneHand(mode: OneHandMode) {
        context.melodyDataStore.edit { it[Keys.ONE_HAND] = mode.id }
    }

    suspend fun toggleFeature(featureId: String) {
        context.melodyDataStore.edit { prefs ->
            val current = (prefs[Keys.ENABLED_FEATURES] ?: FeatureCatalog.defaultEnabledIds).toMutableSet()
            if (featureId in current) current.remove(featureId) else current.add(featureId)
            prefs[Keys.ENABLED_FEATURES] = current
        }
    }

    suspend fun setAllFeatures(ids: Set<String>) {
        context.melodyDataStore.edit { it[Keys.ENABLED_FEATURES] = ids }
    }

    suspend fun addSnippet(snippet: String) {
        val clean = snippet.trim().replace("||", " ")
        if (clean.isEmpty()) return
        context.melodyDataStore.edit { prefs ->
            val existing = prefs[Keys.CLIPBOARD_SNIPPETS]?.split("||")?.filter { it.isNotBlank() }
                ?: KeyboardSettings().clipboardSnippets
            val updated = (listOf(clean) + existing.filter { it != clean }).take(8)
            prefs[Keys.CLIPBOARD_SNIPPETS] = updated.joinToString("||")
        }
    }

    suspend fun removeSnippet(snippet: String) {
        context.melodyDataStore.edit { prefs ->
            val existing = prefs[Keys.CLIPBOARD_SNIPPETS]?.split("||")?.filter { it.isNotBlank() }
                ?: return@edit
            val updated = existing.filter { it != snippet }
            prefs[Keys.CLIPBOARD_SNIPPETS] = updated.joinToString("||")
        }
    }
}
