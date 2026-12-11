package com.kanjiforge.app.domain

import java.util.Locale

/**
 * Pure-Kotlin Hepburn / Kunrei-shiki romaji-to-kana converter and typed-answer matcher.
 */
object RomajiConverter {
    private val romajiToHiraganaMap: Map<String, String> = mapOf(
        // 3-char combinations & palatalized
        "kya" to "きゃ", "kyu" to "きゅ", "kyo" to "きょ",
        "gya" to "ぎゃ", "gyu" to "ぎゅ", "gyo" to "ぎょ",
        "sha" to "しゃ", "shi" to "し", "shu" to "しゅ", "sho" to "しょ", "she" to "しぇ",
        "sya" to "しゃ", "syu" to "しゅ", "syo" to "しょ",
        "ja" to "じゃ", "jya" to "じゃ", "jyu" to "じゅ", "jyo" to "じょ",
        "zya" to "じゃ", "zyu" to "じゅ", "zyo" to "じょ",
        "ju" to "じゅ", "jo" to "じょ", "je" to "じぇ", "ji" to "じ",
        "cha" to "ちゃ", "chi" to "ち", "chu" to "ちゅ", "cho" to "ちょ", "che" to "ちぇ",
        "tya" to "ちゃ", "tyu" to "ちゅ", "tyo" to "ちょ",
        "cya" to "ちゃ", "cyu" to "ちゅ", "cyo" to "ちょ",
        "tsu" to "つ", "dzu" to "づ",
        "dya" to "ぢゃ", "dyu" to "ぢゅ", "dyo" to "ぢょ",
        "nya" to "にゃ", "nyu" to "にゅ", "nyo" to "にょ",
        "hya" to "ひゃ", "hyu" to "ひゅ", "hyo" to "ひょ",
        "bya" to "びゃ", "byu" to "びゅ", "byo" to "びょ",
        "pya" to "ぴゃ", "pyu" to "ぴゅ", "pyo" to "ぴょ",
        "mya" to "みゃ", "myu" to "みゅ", "myo" to "みょ",
        "rya" to "りゃ", "ryu" to "りゅ", "ryo" to "りょ",
        "fya" to "ふゃ", "fyu" to "ふゅ", "fyo" to "ふょ",
        // Foreign/extended combinations
        "fa" to "ふぁ", "fi" to "ふぃ", "fe" to "ふぇ", "fo" to "ふぉ",
        "va" to "ゔぁ", "vi" to "ゔぃ", "vu" to "ゔ", "ve" to "ゔぇ", "vo" to "ゔぉ",
        "wi" to "うぃ", "we" to "うぇ", "wo" to "を",
        // 2-char standard
        "ka" to "か", "ki" to "き", "ku" to "く", "ke" to "け", "ko" to "こ",
        "ga" to "が", "gi" to "ぎ", "gu" to "ぐ", "ge" to "げ", "go" to "ご",
        "sa" to "さ", "si" to "し", "su" to "す", "se" to "せ", "so" to "そ",
        "za" to "ざ", "zi" to "じ", "zu" to "ず", "ze" to "ぜ", "zo" to "ぞ",
        "ta" to "た", "ti" to "ち", "tu" to "つ", "te" to "て", "to" to "と",
        "da" to "だ", "di" to "ぢ", "du" to "づ", "de" to "で", "do" to "ど",
        "na" to "な", "ni" to "に", "nu" to "ぬ", "ne" to "ね", "no" to "の",
        "ha" to "は", "hi" to "ひ", "hu" to "ふ", "fu" to "ふ", "he" to "へ", "ho" to "ほ",
        "ba" to "ば", "bi" to "び", "bu" to "ぶ", "be" to "べ", "bo" to "ぼ",
        "pa" to "ぱ", "pi" to "ぴ", "pu" to "ぷ", "pe" to "ぺ", "po" to "ぽ",
        "ma" to "ま", "mi" to "み", "mu" to "む", "me" to "め", "mo" to "も",
        "ya" to "や", "yu" to "ゆ", "yo" to "よ",
        "ra" to "ら", "ri" to "り", "ru" to "る", "re" to "れ", "ro" to "ろ",
        "la" to "ら", "li" to "り", "lu" to "る", "le" to "れ", "lo" to "ろ",
        "wa" to "わ",
        // Small vowels/ya/yu/yo/tsu
        "xa" to "ぁ", "xi" to "ぃ", "xu" to "ぅ", "xe" to "ぇ", "xo" to "ぉ",
        "xtu" to "っ", "xtsu" to "っ", "xya" to "ゃ", "xyu" to "ゅ", "xyo" to "ょ",
        // Vowels & syllabic n
        "a" to "あ", "i" to "い", "u" to "う", "e" to "え", "o" to "お",
        "-" to "ー",
    )

    private val sokuonConsonants = setOf(
        'k', 'g', 's', 'z', 'j', 't', 'd', 'h', 'b', 'p', 'm', 'r', 'f', 'v', 'w', 'y', 'c',
    )

    fun isAsciiRomaji(input: String): Boolean {
        val trimmed = input.trim()
        return trimmed.isNotEmpty() && trimmed.all { it in 'a'..'z' || it in 'A'..'Z' || it == '-' || it == '\'' }
    }

    fun toHiragana(input: String): String {
        val normalized = katakanaToHiragana(input.trim().lowercase(Locale.ROOT))
        if (normalized.isEmpty()) return ""
        val out = StringBuilder(normalized.length)
        var i = 0
        while (i < normalized.length) {
            val ch = normalized[i]
            if (ch == 'n') {
                val next = normalized.getOrNull(i + 1)
                if (next == 'n' || next == '\'') {
                    out.append('ん')
                    i += 2
                    continue
                }
                if (next == null || (next !in "aiueoy" && next !in romajiVowelsOrY())) {
                    out.append('ん')
                    i += 1
                    continue
                }
            }
            if (i + 1 < normalized.length && ch == 't' && normalized[i + 1] == 'c' && normalized.getOrNull(i + 2) == 'h') {
                out.append('っ')
                i += 1
                continue
            }
            if (i + 1 < normalized.length && ch == normalized[i + 1] && ch in sokuonConsonants) {
                out.append('っ')
                i += 1
                continue
            }
            val three = if (i + 3 <= normalized.length) normalized.substring(i, i + 3) else null
            if (three != null && three in romajiToHiraganaMap) {
                out.append(romajiToHiraganaMap.getValue(three))
                i += 3
                continue
            }
            val two = if (i + 2 <= normalized.length) normalized.substring(i, i + 2) else null
            if (two != null && two in romajiToHiraganaMap) {
                out.append(romajiToHiraganaMap.getValue(two))
                i += 2
                continue
            }
            val one = normalized.substring(i, i + 1)
            if (one in romajiToHiraganaMap) {
                out.append(romajiToHiraganaMap.getValue(one))
                i += 1
                continue
            }
            out.append(ch)
            i += 1
        }
        return out.toString()
    }

    private fun romajiVowelsOrY(): String = "aiueoyn"

    fun toKatakana(input: String): String = hiraganaToKatakana(toHiragana(input))

    fun katakanaToHiragana(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '\u30A1'..'\u30F6') {
                sb.append((ch.code - 0x60).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun hiraganaToKatakana(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '\u3041'..'\u3096') {
                sb.append((ch.code + 0x60).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeReadingForMatch(raw: String): String {
        val withoutMarkers = raw
            .replace(".", "")
            .replace("-", "")
            .replace("〜", "")
            .replace("~", "")
            .replace(" ", "")
            .replace("　", "")
            .trim()
        return toHiragana(withoutMarkers)
    }

    fun matchesReading(answer: String, validReadings: Collection<String>): Boolean {
        val normalizedAnswer = normalizeReadingForMatch(answer)
        if (normalizedAnswer.isEmpty()) return false
        return validReadings.any { candidate ->
            val clean = normalizeReadingForMatch(candidate)
            clean.isNotEmpty() && clean == normalizedAnswer
        }
    }

    fun matchesMeaning(answer: String, validGlosses: Collection<String>): Boolean {
        val cleanAnswer = normalizeMeaning(answer)
        if (cleanAnswer.isEmpty()) return false
        return validGlosses.any { rawGloss ->
            val variants = rawGloss
                .split(',', ';', '/')
                .flatMap { part ->
                    val trimmed = part.trim()
                    val withoutParens = trimmed.replace(Regex("""\([^)]*\)"""), " ").trim()
                    listOf(trimmed, withoutParens)
                } + rawGloss
            variants.any { variant ->
                val norm = normalizeMeaning(variant)
                norm.isNotEmpty() && norm == cleanAnswer
            }
        }
    }

    private fun normalizeMeaning(raw: String): String = raw
        .lowercase(Locale.ROOT)
        .replace(Regex("""\bto\s+"""), "")
        .replace(Regex("""[^a-z0-9\s]"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()

    private val kanaDigraphToRomaji: Map<String, String> = mapOf(
        "きゃ" to "kya", "きゅ" to "kyu", "きょ" to "kyo",
        "ぎゃ" to "gya", "ぎゅ" to "gyu", "ぎょ" to "gyo",
        "しゃ" to "sha", "しゅ" to "shu", "しょ" to "sho", "しぇ" to "she",
        "じゃ" to "ja", "じゅ" to "ju", "じょ" to "jo", "じぇ" to "je",
        "ちゃ" to "cha", "ちゅ" to "chu", "ちょ" to "cho", "ちぇ" to "che",
        "ぢゃ" to "dya", "ぢゅ" to "dyu", "ぢょ" to "dyo",
        "にゃ" to "nya", "にゅ" to "nyu", "にょ" to "nyo",
        "ひゃ" to "hya", "ひゅ" to "hyu", "ひょ" to "hyo",
        "びゃ" to "bya", "びゅ" to "byu", "びょ" to "byo",
        "ぴゃ" to "pya", "ぴゅ" to "pyu", "ぴょ" to "pyo",
        "みゃ" to "mya", "みゅ" to "myu", "みょ" to "myo",
        "りゃ" to "rya", "りゅ" to "ryu", "りょ" to "ryo",
        "ふぁ" to "fa", "ふぃ" to "fi", "ふぇ" to "fe", "ふぉ" to "fo",
        "ふゃ" to "fya", "ふゅ" to "fyu", "ふょ" to "fyo",
        "うぃ" to "wi", "うぇ" to "we", "うぉ" to "wo",
        "ゔぁ" to "va", "ゔぃ" to "vi", "ゔぇ" to "ve", "ゔぉ" to "vo",
        "てぃ" to "ti", "でぃ" to "di",
        "つぁ" to "tsa", "つぃ" to "tsi", "つぇ" to "tse", "つぉ" to "tso",
        "くぁ" to "kwa", "ぐぁ" to "gwa",
    )

    private val kanaCharToRomaji: Map<Char, String> = mapOf(
        'あ' to "a", 'い' to "i", 'う' to "u", 'え' to "e", 'お' to "o",
        'ぁ' to "a", 'ぃ' to "i", 'ぅ' to "u", 'ぇ' to "e", 'ぉ' to "o",
        'か' to "ka", 'き' to "ki", 'く' to "ku", 'け' to "ke", 'こ' to "ko",
        'が' to "ga", 'ぎ' to "gi", 'ぐ' to "gu", 'げ' to "ge", 'ご' to "go",
        'さ' to "sa", 'し' to "shi", 'す' to "su", 'せ' to "se", 'そ' to "so",
        'ざ' to "za", 'じ' to "ji", 'ず' to "zu", 'ぜ' to "ze", 'ぞ' to "zo",
        'た' to "ta", 'ち' to "chi", 'つ' to "tsu", 'て' to "te", 'と' to "to",
        'だ' to "da", 'ぢ' to "ji", 'づ' to "zu", 'で' to "de", 'ど' to "do",
        'な' to "na", 'に' to "ni", 'ぬ' to "nu", 'ね' to "ne", 'の' to "no",
        'は' to "ha", 'ひ' to "hi", 'ふ' to "fu", 'へ' to "he", 'ほ' to "ho",
        'ば' to "ba", 'び' to "bi", 'ぶ' to "bu", 'べ' to "be", 'ぼ' to "bo",
        'ぱ' to "pa", 'ぴ' to "pi", 'ぷ' to "pu", 'ぺ' to "pe", 'ぽ' to "po",
        'ま' to "ma", 'み' to "mi", 'む' to "mu", 'め' to "me", 'も' to "mo",
        'や' to "ya", 'ゆ' to "yu", 'よ' to "yo",
        'ゃ' to "ya", 'ゅ' to "yu", 'ょ' to "yo",
        'ら' to "ra", 'り' to "ri", 'る' to "ru", 'れ' to "re", 'ろ' to "ro",
        'わ' to "wa", 'ゐ' to "wi", 'ゑ' to "we", 'を' to "wo",
        'ん' to "n", 'ゔ' to "vu",
    )

    fun kanaToRomaji(input: String): String {
        val cleaned = katakanaToHiragana(
            input
                .replace(".", "")
                .replace("-", "")
                .replace("〜", "")
                .replace("~", "")
                .replace(" ", "")
                .replace("　", "")
                .trim(),
        )
        if (cleaned.isEmpty()) return ""
        val out = StringBuilder(cleaned.length * 2)
        var i = 0
        while (i < cleaned.length) {
            val ch = cleaned[i]
            if (ch == 'っ') {
                val nextDigraph = if (i + 2 < cleaned.length) {
                    kanaDigraphToRomaji[cleaned.substring(i + 1, i + 3)]
                } else {
                    null
                }
                val nextRomaji = nextDigraph ?: cleaned.getOrNull(i + 1)?.let { kanaCharToRomaji[it] }.orEmpty()
                val first = nextRomaji.firstOrNull()
                if (first != null && first !in "aeiou") {
                    out.append(if (nextRomaji.startsWith("ch")) 't' else first)
                }
                i += 1
                continue
            }
            if (ch == 'ー') {
                val prev = out.lastOrNull()
                if (prev != null && prev in "aiueo") {
                    out.append(prev)
                } else {
                    out.append('-')
                }
                i += 1
                continue
            }
            val two = if (i + 2 <= cleaned.length) cleaned.substring(i, i + 2) else null
            val digraph = two?.let { kanaDigraphToRomaji[it] }
            if (digraph != null) {
                out.append(digraph)
                i += 2
                continue
            }
            val single = kanaCharToRomaji[ch]
            if (single != null) {
                out.append(single)
            } else {
                out.append(ch)
            }
            i += 1
        }
        return out.toString()
    }
}
