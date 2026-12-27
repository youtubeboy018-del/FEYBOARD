package com.example.data

import androidx.compose.runtime.Immutable

enum class InstrumentType(
    val id: String,
    val label: String,
    val shortLabel: String,
    val tagline: String,
    val badgeColorHex: Long
) {
    ACOUSTIC_GUITAR("acoustic_guitar", "Acoustic Guitar", "Guitar", "Warm plucked strings", 0xFFFF6B4A),
    ELECTRIC_GUITAR("electric_guitar", "Electric Guitar", "E-Guitar", "Bright driven lead pluck", 0xFFFB7185),
    GRAND_PIANO("grand_piano", "Grand Piano", "Piano", "Rich harmonic keys", 0xFF2DD4BF),
    KALIMBA("kalimba", "Kalimba", "Kalimba", "Warm thumb-piano tine", 0xFFFBBF24),
    LOFI_RHODES("lofi_rhodes", "Lo-Fi Bell", "Lo-Fi", "Dreamy warm chords", 0xFFA78BFA),
    BANSURI_FLUTE("bansuri_flute", "Bansuri Flute", "Flute", "Soft airy bamboo tone", 0xFF34D399),
    SYNTH_PAD("synth_pad", "Neon Synth", "Synth", "Lush detuned analog wave", 0xFF38BDF8),
    TABLA_DRUM("tabla_drum", "Tabla Beat", "Tabla", "Pitched rhythmic percussion", 0xFFF97316),
    CHIPTUNE_8BIT("chiptune", "8-Bit Retro", "8-Bit", "Classic arcade pulse melody", 0xFFE879F9),
    MUSIC_BOX("music_box", "Music Box", "Crystal", "Delicate shimmering chimes", 0xFF67E8F9);

    companion object {
        fun fromId(id: String): InstrumentType = entries.find { it.id == id } ?: ACOUSTIC_GUITAR
    }
}

enum class MusicalScale(
    val id: String,
    val label: String,
    val semitones: IntArray
) {
    PENTATONIC("pentatonic", "Pentatonic", intArrayOf(0, 2, 4, 7, 9, 12, 14, 16, 19, 21, 24)),
    MAJOR("major", "Major Happy", intArrayOf(0, 2, 4, 5, 7, 9, 11, 12, 14, 16, 17)),
    MINOR("minor", "Midnight Minor", intArrayOf(0, 2, 3, 5, 7, 8, 10, 12, 14, 15, 17)),
    RAGA_BHAIRAV("raga", "Raga Mood", intArrayOf(0, 1, 4, 5, 7, 8, 11, 12, 13, 16, 17)),
    JAZZ_LOFI("lofi", "Lo-Fi Jazz", intArrayOf(0, 3, 5, 7, 10, 12, 15, 17, 19, 22, 24)),
    CHROMATIC("chromatic", "Chromatic", intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11));

    companion object {
        fun fromId(id: String): MusicalScale = entries.find { it.id == id } ?: PENTATONIC
    }
}

enum class BackdropMode(val id: String, val label: String) {
    ANIMATED_SCENE("animated", "Live Motion"),
    CUSTOM_VIDEO("video", "Looping Video"),
    THEME_IMAGE("image", "Art Photo"),
    CUSTOM_IMAGE("custom_image", "My Photo");

    companion object {
        fun fromId(id: String): BackdropMode = entries.find { it.id == id } ?: ANIMATED_SCENE
    }
}

enum class AnimatedScene(val id: String, val label: String, val subtitle: String) {
    AURORA_WAVE("aurora_wave", "Aurora Wave", "Flowing emerald & coral ribbons"),
    EQUALIZER_PULSE("eq_pulse", "Soundwave Bars", "Audio-reactive glowing spectrum"),
    EMBER_SPARKS("ember_sparks", "Guitar Embers", "Rising warm studio sparks"),
    RAIN_STREAKS("rain_streaks", "Lo-Fi Rain", "Diagonal midnight rain trails"),
    MATRIX_NOTES("matrix_notes", "Melody Cascade", "Falling musical note streams"),
    STARFIELD_DRIFT("starfield", "Cosmic Drift", "Slow parallax nebula stars");

    companion object {
        fun fromId(id: String): AnimatedScene = entries.find { it.id == id } ?: AURORA_WAVE
    }
}

enum class BuiltinArtTheme(val id: String, val label: String) {
    AURORA("art_aurora", "Aurora Sky"),
    SUNSET("art_sunset", "Synth Sunset"),
    RAIN("art_rain", "Rainy Studio"),
    HERO("art_hero", "Guitar Deck");

    companion object {
        fun fromId(id: String): BuiltinArtTheme = entries.find { it.id == id } ?: AURORA
    }
}

enum class KeyboardLanguage(val id: String, val shortLabel: String, val fullLabel: String) {
    ENGLISH("en", "EN", "English"),
    BANGLA("bn", "বাংলা", "Bangla");

    companion object {
        fun fromId(id: String): KeyboardLanguage = entries.find { it.id == id } ?: ENGLISH
    }
}

enum class KeyboardHeightMode(val id: String, val label: String, val keyHeightDp: Float) {
    COMPACT("compact", "Compact", 40f),
    NORMAL("normal", "Normal", 46f),
    TALL("tall", "Tall", 52f),
    STUDIO("studio", "Studio", 57f);

    companion object {
        fun fromId(id: String): KeyboardHeightMode = entries.find { it.id == id } ?: NORMAL
    }
}

enum class KeyShapeMode(val id: String, val label: String, val cornerDp: Float) {
    CRISP("crisp", "Crisp", 5f),
    SOFT("soft", "Soft", 11f),
    PILL("pill", "Pill", 22f);

    companion object {
        fun fromId(id: String): KeyShapeMode = entries.find { it.id == id } ?: SOFT
    }
}

enum class OneHandMode(val id: String, val label: String) {
    OFF("off", "Full"),
    LEFT("left", "Left"),
    RIGHT("right", "Right");

    companion object {
        fun fromId(id: String): OneHandMode = entries.find { it.id == id } ?: OFF
    }
}

enum class FeatureCategory(val label: String) {
    AUDIO("Audio & Guitar"),
    VISUAL("Video & FX"),
    TYPING("Smart Typing"),
    STUDIO("Ringtone Studio"),
    ERGONOMICS("Ergonomics")
}

@Immutable
data class FeatureItem(
    val id: String,
    val number: Int,
    val title: String,
    val description: String,
    val category: FeatureCategory,
    val defaultEnabled: Boolean = true
)

object FeatureCatalog {
    const val F_GUITAR_SOUND = "guitar_sound"
    const val F_SPACE_CHORD = "space_chord"
    const val F_SCALE_LOCK = "scale_lock"
    const val F_WORD_ARPEGGIO = "word_arpeggio"
    const val F_VELOCITY_PITCH = "velocity_pitch"
    const val F_ECHO_DELAY = "echo_delay"
    const val F_VINYL_CRACKLE = "vinyl_crackle"
    const val F_ENTER_BASS = "enter_bass"
    const val F_MUTE_PILL = "mute_pill"

    const val F_VIDEO_LOOP = "video_loop"
    const val F_ANIMATED_SHADERS = "animated_shaders"
    const val F_RIPPLE_WAVE = "ripple_wave"
    const val F_EQ_BAR = "eq_bar"
    const val F_VIDEO_DIMMER = "video_dimmer"
    const val F_FROSTED_KEYS = "frosted_keys"
    const val F_NOTE_PARTICLES = "note_particles"
    const val F_NEON_BORDER = "neon_border"
    const val F_RGB_WAVE = "rgb_wave"

    const val F_BILINGUAL_BN = "bilingual_bn"
    const val F_KEY_POPUP = "key_popup"
    const val F_NUMBER_ROW = "number_row"
    const val F_AUTO_CAPS = "auto_caps"
    const val F_DOUBLE_SPACE_DOT = "double_space_dot"
    const val F_WPM_METER = "wpm_meter"
    const val F_EMOJI_BAR = "emoji_bar"
    const val F_CLIPBOARD_VAULT = "clipboard_vault"
    const val F_UNDO_REDO = "undo_redo"

    const val F_AUTO_RECORD = "auto_record"
    const val F_WAV_EXPORT = "wav_export"
    const val F_DRUM_LOOP = "drum_loop"
    const val F_BPM_CONTROL = "bpm_control"
    const val F_LOOP_REPEAT = "loop_repeat"
    const val F_AUTO_TITLE = "auto_title"
    const val F_INSTRUMENT_REMIX = "instrument_remix"
    const val F_PIANO_STRIP = "piano_strip"
    const val F_SHARE_CLIP = "share_clip"

    const val F_HAPTIC_RHYTHM = "haptic_rhythm"
    const val F_ONE_HAND = "one_hand"
    const val F_HEIGHT_ADJUST = "height_adjust"
    const val F_CORNER_ROUND = "corner_round"
    const val F_SPACE_SCRUB = "space_scrub"
    const val F_WORD_DELETE = "word_delete"
    const val F_STEALTH_NIGHT = "stealth_night"
    const val F_NOTE_LABELS = "note_labels"
    const val F_OFFLINE_PRIVACY = "offline_privacy"

    val allFeatures: List<FeatureItem> = listOf(
        // Audio & Guitar (1-9)
        FeatureItem(F_GUITAR_SOUND, 1, "Musical Key Sounds", "Play real-time plucked guitar & instrument notes on every tap", FeatureCategory.AUDIO, true),
        FeatureItem(F_SPACE_CHORD, 2, "Spacebar Chord Strum", "Strum a rich harmonic triad whenever you finish a word", FeatureCategory.AUDIO, true),
        FeatureItem(F_SCALE_LOCK, 3, "Harmony Scale Lock", "Keeps every letter key perfectly in tune within your scale", FeatureCategory.AUDIO, true),
        FeatureItem(F_WORD_ARPEGGIO, 4, "Sentence End Arpeggio", "Plays a rising 3-note flourish on period, ?, and ! keys", FeatureCategory.AUDIO, true),
        FeatureItem(F_VELOCITY_PITCH, 5, "Fast-Typing Octave Boost", "Rapid typing lifts notes brighter for energetic melodies", FeatureCategory.AUDIO, true),
        FeatureItem(F_ECHO_DELAY, 6, "Studio Echo Tail", "Adds lush ambient feedback repeat behind every key note", FeatureCategory.AUDIO, true),
        FeatureItem(F_VINYL_CRACKLE, 7, "Warm Lo-Fi Texture", "Subtle acoustic warmth and soft analog noise during playback", FeatureCategory.AUDIO, false),
        FeatureItem(F_ENTER_BASS, 8, "Enter Key Bass Drop", "Deep sub-octave guitar bass accent when sending a message", FeatureCategory.AUDIO, true),
        FeatureItem(F_MUTE_PILL, 9, "Instant Mute Pill", "One-tap quiet button right inside the keyboard toolbar", FeatureCategory.AUDIO, true),

        // Video & FX (10-18)
        FeatureItem(F_VIDEO_LOOP, 10, "Looping Video Background", "Play your own MP4/MOV video repeating silently behind keys", FeatureCategory.VISUAL, true),
        FeatureItem(F_ANIMATED_SHADERS, 11, "Live Motion Backdrops", "Built-in Aurora, Rain, Embers, and Cosmic animated scenes", FeatureCategory.VISUAL, true),
        FeatureItem(F_RIPPLE_WAVE, 12, "Keystroke Ripple Rings", "Expanding circular soundwave ripple radiating from each tap", FeatureCategory.VISUAL, true),
        FeatureItem(F_EQ_BAR, 13, "Reactive Beat Equalizer", "Animated audio spectrum bars dancing across the top strip", FeatureCategory.VISUAL, true),
        FeatureItem(F_VIDEO_DIMMER, 14, "Smart Video Dimmer", "Adaptive dark veil keeps letters sharp over bright videos", FeatureCategory.VISUAL, true),
        FeatureItem(F_FROSTED_KEYS, 15, "Glass Key Transparency", "Translucent studio keycaps revealing looping motion below", FeatureCategory.VISUAL, true),
        FeatureItem(F_NOTE_PARTICLES, 16, "Floating Note Sparks", "Musical ♪ ♫ particles float upward on active keystrokes", FeatureCategory.VISUAL, true),
        FeatureItem(F_NEON_BORDER, 17, "Neon Rim Key Glow", "Tactile luminous outline around special & pressed keys", FeatureCategory.VISUAL, true),
        FeatureItem(F_RGB_WAVE, 18, "Chromatic RGB Wave", "Gentle flowing coral-teal-gold hue drift across key rims", FeatureCategory.VISUAL, false),

        // Smart Typing (19-27)
        FeatureItem(F_BILINGUAL_BN, 19, "EN / বাংলা Switch", "Instant toggle between English QWERTY and Bangla layout", FeatureCategory.TYPING, true),
        FeatureItem(F_KEY_POPUP, 20, "Floating Key Popup", "Elevated preview bubble shows tapped letter and note pitch", FeatureCategory.TYPING, true),
        FeatureItem(F_NUMBER_ROW, 21, "Dedicated Number Row", "Always-visible 1–0 row positioned right above top letters", FeatureCategory.TYPING, true),
        FeatureItem(F_AUTO_CAPS, 22, "Auto-Capitalize", "Automatically activates Shift after sentence endings", FeatureCategory.TYPING, true),
        FeatureItem(F_DOUBLE_SPACE_DOT, 23, "Double-Space Period", "Double tap spacebar to insert a period and space quickly", FeatureCategory.TYPING, true),
        FeatureItem(F_WPM_METER, 24, "Live WPM & Word Counter", "Real-time typing speed and word tally on the toolbar", FeatureCategory.TYPING, true),
        FeatureItem(F_EMOJI_BAR, 25, "Musical Emoji Bar", "Quick access strip with expressive & music-themed emojis", FeatureCategory.TYPING, true),
        FeatureItem(F_CLIPBOARD_VAULT, 26, "Clipboard Snippet Vault", "One-tap paste tray for saved phrases and copied lyrics", FeatureCategory.TYPING, true),
        FeatureItem(F_UNDO_REDO, 27, "Undo / Redo Strip", "Instant character undo & redo buttons inside the toolbar", FeatureCategory.TYPING, true),

        // Ringtone Studio (28-36)
        FeatureItem(F_AUTO_RECORD, 28, "Auto-Record Typing", "Automatically captures typed keys into a playable ringtone", FeatureCategory.STUDIO, true),
        FeatureItem(F_WAV_EXPORT, 29, "Ringtone WAV Exporter", "Renders real 16-bit WAV audio straight to your Ringtones folder", FeatureCategory.STUDIO, true),
        FeatureItem(F_DRUM_LOOP, 30, "Lo-Fi Backing Beat", "Adds a soft kick & hat groove during ringtone playback", FeatureCategory.STUDIO, true),
        FeatureItem(F_BPM_CONTROL, 31, "Tempo BPM Engine", "Adjust playback speed smoothly from 60 to 180 BPM", FeatureCategory.STUDIO, true),
        FeatureItem(F_LOOP_REPEAT, 32, "Infinite Ringtone Loop", "Repeats your saved melody continuously while previewing", FeatureCategory.STUDIO, true),
        FeatureItem(F_AUTO_TITLE, 33, "Smart Melody Namer", "Crafts poetic song titles from your typed words", FeatureCategory.STUDIO, true),
        FeatureItem(F_INSTRUMENT_REMIX, 34, "Instrument Swap Remix", "Switch saved typing clips between guitar, piano, & flute", FeatureCategory.STUDIO, true),
        FeatureItem(F_PIANO_STRIP, 35, "Live Piano Key Strip", "Playable musical octave keys docked right above letters", FeatureCategory.STUDIO, false),
        FeatureItem(F_SHARE_CLIP, 36, "One-Tap Audio Share", "Share exported WAV ringtones to any messaging app", FeatureCategory.STUDIO, true),

        // Ergonomics & Privacy (37-45)
        FeatureItem(F_HAPTIC_RHYTHM, 37, "Musical Haptic Pulse", "Crisp tactile vibration tuned to each key press", FeatureCategory.ERGONOMICS, true),
        FeatureItem(F_ONE_HAND, 38, "One-Handed Reach Dock", "Compact keyboard alignment for effortless thumb typing", FeatureCategory.ERGONOMICS, false),
        FeatureItem(F_HEIGHT_ADJUST, 39, "Custom Key Height", "Switch between Compact, Normal, Tall, and Studio sizing", FeatureCategory.ERGONOMICS, true),
        FeatureItem(F_CORNER_ROUND, 40, "Keycap Shape Morph", "Style keycaps as Crisp, Soft rounded, or Pill capsules", FeatureCategory.ERGONOMICS, true),
        FeatureItem(F_SPACE_SCRUB, 41, "Spacebar Cursor Scrub", "Slide thumb left or right on spacebar to move cursor", FeatureCategory.ERGONOMICS, true),
        FeatureItem(F_WORD_DELETE, 42, "Quick Word Delete", "Long-press or tap toolbar action to erase a full word", FeatureCategory.ERGONOMICS, true),
        FeatureItem(F_STEALTH_NIGHT, 43, "Night Eye-Care Filter", "Warm extra-dim overlay for late-night comfortable typing", FeatureCategory.ERGONOMICS, false),
        FeatureItem(F_NOTE_LABELS, 44, "Show Note Pitch Badges", "Displays tiny C4, D4, E4, G4 note tags on every keycap", FeatureCategory.ERGONOMICS, true),
        FeatureItem(F_OFFLINE_PRIVACY, 45, "100% On-Device Privacy", "Zero keystroke uploads, zero cloud logs, strictly offline", FeatureCategory.ERGONOMICS, true)
    )

    val defaultEnabledIds: Set<String> = allFeatures.filter { it.defaultEnabled }.map { it.id }.toSet()
}

@Immutable
data class MelodyNote(
    val noteIndex: Int,
    val keyLabel: String,
    val timeOffsetMs: Long,
    val isChord: Boolean = false,
    val instrumentId: String = InstrumentType.ACOUSTIC_GUITAR.id
)

@Immutable
data class KeyboardSettings(
    val instrument: InstrumentType = InstrumentType.ACOUSTIC_GUITAR,
    val scale: MusicalScale = MusicalScale.PENTATONIC,
    val volume: Float = 0.85f,
    val bpm: Int = 112,
    val isMuted: Boolean = false,
    val backdropMode: BackdropMode = BackdropMode.ANIMATED_SCENE,
    val animatedScene: AnimatedScene = AnimatedScene.AURORA_WAVE,
    val builtinArtTheme: BuiltinArtTheme = BuiltinArtTheme.AURORA,
    val customVideoPath: String? = null,
    val customImagePath: String? = null,
    val videoDimAlpha: Float = 0.42f,
    val keyOpacity: Float = 0.56f,
    val language: KeyboardLanguage = KeyboardLanguage.ENGLISH,
    val heightMode: KeyboardHeightMode = KeyboardHeightMode.NORMAL,
    val keyShapeMode: KeyShapeMode = KeyShapeMode.SOFT,
    val oneHandMode: OneHandMode = OneHandMode.OFF,
    val enabledFeatures: Set<String> = FeatureCatalog.defaultEnabledIds,
    val clipboardSnippets: List<String> = listOf(
        "Made this beat while typing!",
        "Listen to my new guitar ringtone",
        "আসসালামু আলাইকুম, কেমন আছেন?"
    )
) {
    fun hasFeature(id: String): Boolean = id in enabledFeatures
}
