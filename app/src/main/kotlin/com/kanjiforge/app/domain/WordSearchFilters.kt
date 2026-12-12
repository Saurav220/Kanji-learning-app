package com.kanjiforge.app.domain

import com.kanjiforge.app.data.reference.model.WordFilter
import java.util.Locale

enum class WordTagGroup(
    val title: String,
    val subtitle: String,
) {
    FIELD(
        title = "Field of application",
        subtitle = "Select one or more tags to filter results",
    ),
    PART_OF_SPEECH(
        title = "Part of speech",
        subtitle = "Select one or more tags to filter results",
    ),
    MISC(
        title = "Usage & dialect",
        subtitle = "Select one or more tags to filter results",
    ),
}

data class WordTagDefinition(
    val code: String,
    val label: String,
    val group: WordTagGroup,
)

data class SearchCommandHint(
    val token: String,
    val description: String,
    val insertToken: String = token,
)

object WordSearchTags {
    val definitions: List<WordTagDefinition> = listOf(
        // Field of application
        WordTagDefinition("comp", "Computing", WordTagGroup.FIELD),
        WordTagDefinition("med", "Medicine", WordTagGroup.FIELD),
        WordTagDefinition("food", "Food, cooking", WordTagGroup.FIELD),
        WordTagDefinition("buddh", "Buddhism", WordTagGroup.FIELD),
        WordTagDefinition("math", "Mathematics", WordTagGroup.FIELD),
        WordTagDefinition("chem", "Chemistry", WordTagGroup.FIELD),
        WordTagDefinition("law", "Law", WordTagGroup.FIELD),
        WordTagDefinition("anat", "Anatomy", WordTagGroup.FIELD),
        WordTagDefinition("physics", "Physics", WordTagGroup.FIELD),
        WordTagDefinition("music", "Music", WordTagGroup.FIELD),
        WordTagDefinition("sports", "Sports", WordTagGroup.FIELD),
        WordTagDefinition("astron", "Astronomy", WordTagGroup.FIELD),
        WordTagDefinition("ling", "Linguistics", WordTagGroup.FIELD),
        WordTagDefinition("baseb", "Baseball", WordTagGroup.FIELD),
        WordTagDefinition("sumo", "Sumo", WordTagGroup.FIELD),
        WordTagDefinition("biol", "Biology", WordTagGroup.FIELD),
        WordTagDefinition("gramm", "Grammar", WordTagGroup.FIELD),
        WordTagDefinition("finc", "Finance", WordTagGroup.FIELD),
        WordTagDefinition("geol", "Geology", WordTagGroup.FIELD),
        WordTagDefinition("bot", "Botany", WordTagGroup.FIELD),
        WordTagDefinition("mahj", "Mahjong", WordTagGroup.FIELD),
        WordTagDefinition("internet", "Internet", WordTagGroup.FIELD),
        WordTagDefinition("mil", "Military", WordTagGroup.FIELD),
        WordTagDefinition("gogame", "Go (game)", WordTagGroup.FIELD),
        WordTagDefinition("vidg", "Video games", WordTagGroup.FIELD),
        WordTagDefinition("ma", "Martial arts", WordTagGroup.FIELD),
        WordTagDefinition("phil", "Philosophy", WordTagGroup.FIELD),
        WordTagDefinition("christn", "Christianity", WordTagGroup.FIELD),
        WordTagDefinition("bus", "Business", WordTagGroup.FIELD),
        WordTagDefinition("print", "Printing", WordTagGroup.FIELD),
        WordTagDefinition("cards", "Card games", WordTagGroup.FIELD),
        WordTagDefinition("econ", "Economics", WordTagGroup.FIELD),
        WordTagDefinition("archit", "Architecture", WordTagGroup.FIELD),
        WordTagDefinition("shinto", "Shinto", WordTagGroup.FIELD),
        WordTagDefinition("shogi", "Shogi", WordTagGroup.FIELD),
        WordTagDefinition("photo", "Photography", WordTagGroup.FIELD),
        WordTagDefinition("psy", "Psychiatry", WordTagGroup.FIELD),
        WordTagDefinition("golf", "Golf", WordTagGroup.FIELD),
        WordTagDefinition("pharm", "Pharmacology", WordTagGroup.FIELD),
        WordTagDefinition("physiol", "Physiology", WordTagGroup.FIELD),
        WordTagDefinition("hanaf", "Hanafuda", WordTagGroup.FIELD),
        WordTagDefinition("art", "Art, aesthetics", WordTagGroup.FIELD),
        WordTagDefinition("biochem", "Biochemistry", WordTagGroup.FIELD),
        WordTagDefinition("psych", "Psychology", WordTagGroup.FIELD),
        WordTagDefinition("telec", "Telecommunications", WordTagGroup.FIELD),
        WordTagDefinition("electr", "Electronics", WordTagGroup.FIELD),
        WordTagDefinition("zool", "Zoology", WordTagGroup.FIELD),
        WordTagDefinition("elec", "Electricity", WordTagGroup.FIELD),
        WordTagDefinition("genet", "Genetics", WordTagGroup.FIELD),
        WordTagDefinition("cloth", "Clothing", WordTagGroup.FIELD),
        WordTagDefinition("aviat", "Aviation", WordTagGroup.FIELD),
        WordTagDefinition("grmyth", "Greek mythology", WordTagGroup.FIELD),
        WordTagDefinition("geom", "Geometry", WordTagGroup.FIELD),
        WordTagDefinition("logic", "Logic", WordTagGroup.FIELD),
        WordTagDefinition("met", "Meteorology", WordTagGroup.FIELD),
        WordTagDefinition("engr", "Engineering", WordTagGroup.FIELD),
        WordTagDefinition("fish", "Fishing", WordTagGroup.FIELD),
        WordTagDefinition("stockm", "Stock market", WordTagGroup.FIELD),
        WordTagDefinition("horse", "Horse racing", WordTagGroup.FIELD),
        WordTagDefinition("boxing", "Boxing", WordTagGroup.FIELD),
        WordTagDefinition("film", "Film", WordTagGroup.FIELD),
        WordTagDefinition("ski", "Skiing", WordTagGroup.FIELD),
        WordTagDefinition("rail", "Railway", WordTagGroup.FIELD),
        WordTagDefinition("dent", "Dentistry", WordTagGroup.FIELD),
        WordTagDefinition("agric", "Agriculture", WordTagGroup.FIELD),
        WordTagDefinition("archeol", "Archeology", WordTagGroup.FIELD),
        WordTagDefinition("stat", "Statistics", WordTagGroup.FIELD),
        WordTagDefinition("jpmyth", "Japanese mythology", WordTagGroup.FIELD),
        WordTagDefinition("kabuki", "Kabuki", WordTagGroup.FIELD),
        WordTagDefinition("prowres", "Pro wrestling", WordTagGroup.FIELD),
        WordTagDefinition("noh", "Noh", WordTagGroup.FIELD),
        WordTagDefinition("politics", "Politics", WordTagGroup.FIELD),
        WordTagDefinition("tv", "Television", WordTagGroup.FIELD),

        // Part of speech
        WordTagDefinition("n", "Noun", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("vs", "Suru verb", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("exp", "Expression", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("vt", "Transitive verb", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("vi", "Intransitive verb", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("adjno", "No-adjective", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("adjna", "Na-adjective", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("adv", "Adverb", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("v1", "Ichidan verb", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("v5r", "Godan verb (-ru)", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("adji", "I-adjective", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("v5s", "Godan verb (-su)", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("advto", "Adverb taking 'to'", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("adjf", "Pre-noun modifier", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("v5k", "Godan verb (-ku)", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("v5u", "Godan verb (-u)", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("int", "Interjection", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("v5m", "Godan verb (-mu)", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("nsuf", "Noun suffix", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("suf", "Suffix", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("pn", "Pronoun", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("v5t", "Godan verb (-tsu)", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("pref", "Prefix", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("conj", "Conjunction", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("ctr", "Counter", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("prt", "Particle", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("v5g", "Godan verb (-gu)", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("auxv", "Auxiliary verb", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("num", "Numeric", WordTagGroup.PART_OF_SPEECH),
        WordTagDefinition("v5b", "Godan verb (-bu)", WordTagGroup.PART_OF_SPEECH),

        // Usage, style & dialect
        WordTagDefinition("uk", "Usually kana", WordTagGroup.MISC),
        WordTagDefinition("abbr", "Abbreviation", WordTagGroup.MISC),
        WordTagDefinition("arch", "Archaic", WordTagGroup.MISC),
        WordTagDefinition("rare", "Rare", WordTagGroup.MISC),
        WordTagDefinition("hist", "Historical", WordTagGroup.MISC),
        WordTagDefinition("col", "Colloquial", WordTagGroup.MISC),
        WordTagDefinition("yoji", "Yojijukugo", WordTagGroup.MISC),
        WordTagDefinition("id", "Idiomatic", WordTagGroup.MISC),
        WordTagDefinition("sl", "Slang", WordTagGroup.MISC),
        WordTagDefinition("onmim", "Onomatopoeia", WordTagGroup.MISC),
        WordTagDefinition("proverb", "Proverb", WordTagGroup.MISC),
        WordTagDefinition("ateji", "Ateji", WordTagGroup.MISC),
        WordTagDefinition("obs", "Obsolete", WordTagGroup.MISC),
        WordTagDefinition("form", "Formal / literary", WordTagGroup.MISC),
        WordTagDefinition("hon", "Honorific", WordTagGroup.MISC),
        WordTagDefinition("dated", "Dated", WordTagGroup.MISC),
        WordTagDefinition("derog", "Derogatory", WordTagGroup.MISC),
        WordTagDefinition("netsl", "Internet slang", WordTagGroup.MISC),
        WordTagDefinition("pol", "Polite", WordTagGroup.MISC),
        WordTagDefinition("ksb", "Kansai dialect", WordTagGroup.MISC),
        WordTagDefinition("hum", "Humble", WordTagGroup.MISC),
        WordTagDefinition("joc", "Humorous", WordTagGroup.MISC),
        WordTagDefinition("vulg", "Vulgar", WordTagGroup.MISC),
        WordTagDefinition("poet", "Poetic", WordTagGroup.MISC),
        WordTagDefinition("fam", "Familiar", WordTagGroup.MISC),
        WordTagDefinition("chn", "Children's language", WordTagGroup.MISC),
        WordTagDefinition("fem", "Female term", WordTagGroup.MISC),
        WordTagDefinition("male", "Male term", WordTagGroup.MISC),
        WordTagDefinition("osb", "Osaka dialect", WordTagGroup.MISC),
        WordTagDefinition("ktb", "Kantou dialect", WordTagGroup.MISC),
        WordTagDefinition("kyb", "Kyoto dialect", WordTagGroup.MISC),
        WordTagDefinition("kyu", "Kyuushuu dialect", WordTagGroup.MISC),
        WordTagDefinition("lfre", "From French", WordTagGroup.MISC),
        WordTagDefinition("lger", "From German", WordTagGroup.MISC),
        WordTagDefinition("leng", "From English", WordTagGroup.MISC),
        WordTagDefinition("lita", "From Italian", WordTagGroup.MISC),
        WordTagDefinition("lchi", "From Chinese", WordTagGroup.MISC),
    )

    val byCode: Map<String, WordTagDefinition> = definitions.associateBy { it.code }
    val fieldTags: List<WordTagDefinition> = definitions.filter { it.group == WordTagGroup.FIELD }
    val posTags: List<WordTagDefinition> = definitions.filter { it.group == WordTagGroup.PART_OF_SPEECH }
    val miscTags: List<WordTagDefinition> = definitions.filter { it.group == WordTagGroup.MISC }

    fun definitionsFor(group: WordTagGroup): List<WordTagDefinition> = when (group) {
        WordTagGroup.FIELD -> fieldTags
        WordTagGroup.PART_OF_SPEECH -> posTags
        WordTagGroup.MISC -> miscTags
    }

    fun codesFor(group: WordTagGroup): Set<String> = definitionsFor(group).mapTo(linkedSetOf()) { it.code }

    fun isFieldTag(code: String): Boolean = byCode[code]?.group == WordTagGroup.FIELD

    fun labelForTag(code: String): String? = byCode[code]?.label
}

object WordSearchQueryParser {
    private val jlptRegex = Regex("^n([1-5])$", RegexOption.IGNORE_CASE)
    private val charLenRegex = Regex("^-c([1-9]|1[0-9]|20)$", RegexOption.IGNORE_CASE)
    private val kanjiCountCmdRegex = Regex("^-k([0-9]|1[0-5])$", RegexOption.IGNORE_CASE)
    private val standaloneKanjiCountRegex = Regex("^[0-9]$")

    val commandHints: List<SearchCommandHint> = listOf(
        SearchCommandHint("進化", "Search for words containing \"進化\". Add spaces between multiple terms."),
        SearchCommandHint("たか", "Search for words with readings matching \"たか\"."),
        SearchCommandHint("toy", "Search English meanings or romaji matching \"toy\"."),
        SearchCommandHint("\"age\"", "Use quotes to match English glosses without romaji reading matches."),
        SearchCommandHint("n5", "Filter words belonging to JLPT N5 (also supports n4, n3, n2, n1)."),
        SearchCommandHint("2", "Filter words written with exactly two kanji (0–9 supported)."),
        SearchCommandHint("-c3", "Filter words with an exact primary character length (-c1 to -c20)."),
        SearchCommandHint("-c", "Filter words marked as common."),
        SearchCommandHint("-f", "Filter words added to favorites."),
        SearchCommandHint("-comp", "Filter by field or tag code such as -comp (Computing) or -med (Medicine)."),
    )

    data class ParsedWordQuery(
        val text: String,
        val effectiveFilter: WordFilter,
    )

    fun tokenize(rawQuery: String): List<String> {
        val tokens = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (ch in rawQuery.trim()) {
            when {
                ch == '"' -> {
                    current.append(ch)
                    inQuotes = !inQuotes
                }
                ch.isWhitespace() && !inQuotes -> {
                    if (current.isNotEmpty()) {
                        tokens += current.toString()
                        current.setLength(0)
                    }
                }
                else -> current.append(ch)
            }
        }
        if (current.isNotEmpty()) tokens += current.toString()
        return tokens
    }

    fun parse(rawQuery: String, baseFilter: WordFilter = WordFilter()): ParsedWordQuery {
        val tokens = tokenize(rawQuery)
        var jlpt = baseFilter.jlpt
        var commonOnly = baseFilter.commonOnly
        var savedOnly = baseFilter.savedOnly
        var exactMeaningOnly = baseFilter.exactMeaningOnly
        val tags = baseFilter.tags.toMutableSet()
        val textTerms = mutableListOf<String>()

        for (token in tokens) {
            val lower = token.lowercase(Locale.ROOT)
            val jlptMatch = jlptRegex.matchEntire(lower)
            val charLenMatch = charLenRegex.matchEntire(lower)
            val kanjiCmdMatch = kanjiCountCmdRegex.matchEntire(lower)
            when {
                jlptMatch != null -> {
                    jlpt = jlptMatch.groupValues[1].toInt()
                }
                lower == "-c" -> {
                    commonOnly = true
                }
                lower == "-f" -> {
                    savedOnly = true
                }
                charLenMatch != null -> {
                    tags += "c${charLenMatch.groupValues[1]}"
                }
                kanjiCmdMatch != null -> {
                    tags += "k${kanjiCmdMatch.groupValues[1]}"
                }
                standaloneKanjiCountRegex.matches(lower) -> {
                    tags += "k$lower"
                }
                lower.startsWith("-") && lower.length > 1 && WordSearchTags.byCode.containsKey(lower.substring(1)) -> {
                    tags += lower.substring(1)
                }
                token.length >= 2 && token.startsWith("\"") && token.endsWith("\"") -> {
                    val inner = token.substring(1, token.length - 1).trim()
                    if (inner.isNotEmpty()) {
                        exactMeaningOnly = true
                        textTerms += inner
                    }
                }
                else -> textTerms += token
            }
        }

        return ParsedWordQuery(
            text = textTerms.joinToString(" "),
            effectiveFilter = baseFilter.copy(
                jlpt = jlpt,
                commonOnly = commonOnly,
                savedOnly = savedOnly,
                tags = tags,
                exactMeaningOnly = exactMeaningOnly,
            ),
        )
    }

    fun replaceGroupTagsInQuery(
        rawQuery: String,
        groupCodes: Set<String>,
        selectedCodes: Set<String>,
    ): String {
        val remaining = tokenize(rawQuery).filterNot { token ->
            val lower = token.lowercase(Locale.ROOT)
            lower.startsWith("-") && lower.length > 1 && lower.substring(1) in groupCodes
        }
        val appended = selectedCodes.sorted().map { "-$it" }
        return (remaining + appended).joinToString(" ")
    }

    fun updateQuickOptionsInQuery(
        rawQuery: String,
        jlpt: Int?,
        commonOnly: Boolean,
        savedOnly: Boolean,
    ): String {
        val remaining = tokenize(rawQuery).filterNot { token ->
            val lower = token.lowercase(Locale.ROOT)
            jlptRegex.matches(lower) || lower == "-c" || lower == "-f"
        }
        val additions = buildList {
            if (jlpt != null) add("n$jlpt")
            if (commonOnly) add("-c")
            if (savedOnly) add("-f")
        }
        return (remaining + additions).joinToString(" ")
    }

    fun suggestDeckName(rawQuery: String, effectiveFilter: WordFilter): String {
        val parts = mutableListOf<String>()
        effectiveFilter.tags.sorted().forEach { code ->
            WordSearchTags.labelForTag(code)?.let { parts += it }
        }
        effectiveFilter.jlpt?.let { parts += "N$it" }
        val text = parse(rawQuery, effectiveFilter).text.trim()
        if (text.isNotEmpty()) parts += text
        return if (parts.isEmpty()) "Selected words" else parts.take(3).joinToString(" · ")
    }
}
