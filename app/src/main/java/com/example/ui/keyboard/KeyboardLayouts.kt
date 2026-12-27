package com.example.ui.keyboard

object KeyboardLayouts {
    val numberRow = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")

    val englishRow1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    val englishRow2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    val englishRow3 = listOf("z", "x", "c", "v", "b", "n", "m")

    // Practical Bangla keyboard rows (vowels, kars & high-frequency consonants)
    val banglaRow1 = listOf("অ", "আ", "ই", "ঈ", "উ", "এ", "ও", "া", "ি", "ু")
    val banglaRow2 = listOf("ক", "খ", "গ", "চ", "জ", "ট", "ত", "দ", "ন", "প")
    val banglaRow3 = listOf("ব", "ভ", "ম", "য", "র", "ল", "স", "হ", "ে", "ো")

    val banglaShiftRow1 = listOf("ঊ", "ঋ", "ঐ", "ঔ", "ী", "ূ", "ৃ", "ৈ", "ৌ", "্")
    val banglaShiftRow2 = listOf("ঘ", "ঙ", "ছ", "ঝ", "ঞ", "ঠ", "ড", "ঢ", "ণ", "থ")
    val banglaShiftRow3 = listOf("ধ", "ফ", "শ", "ষ", "ড়", "ঢ়", "য়", "ং", "ঃ", "ঁ")

    val symbolsRow1 = listOf("!", "@", "#", "$", "%", "^", "&", "*", "(", ")")
    val symbolsRow2 = listOf("-", "_", "=", "+", "/", ":", ";", "'", "\"")
    val symbolsRow3 = listOf("?", ",", ".", "~", "`", "[", "]", "{", "}")

    val musicEmojis = listOf(
        "🎸", "🎹", "🎵", "🎶", "🎧", "🔥", "✨", "❤️",
        "😎", "😍", "🥳", "🎤", "🥁", "🌙", "💫", "👏",
        "♪", "♫", "♬", "🎼", "(づ｡◕‿‿◕｡)づ", "ヽ(>∀<☆)ノ"
    )

    val pianoNotes = listOf(
        0 to "C", 1 to "D", 2 to "E", 3 to "G",
        4 to "A", 5 to "C+", 6 to "D+", 7 to "E+"
    )
}
