package com.kanjiforge.app.domain

import com.kanjiforge.app.data.reference.model.KanjiDetail
import com.kanjiforge.app.data.reference.model.OutlierSummary

data class RadicalPiece(
    val character: String,
    val meaning: String,
)

data class KanjiMemoryHook(
    val radicalEquation: String,
    val pieces: List<RadicalPiece>,
    val story: String,
    val isPersonalNote: Boolean,
    val phoneticCue: String?,
    val twinContrast: String?,
)

object MnemonicStoryEngine {

    private val CURATED_STORIES: Map<String, String> = mapOf(
        "一" to "One brush stroke sweeps from left to right. One line, one thing.",
        "二" to "Two shelves, the shorter one on top. Count them as you draw.",
        "三" to "Stack three lines. The shortest sits in the middle and the longest forms the base.",
        "十" to "Cross the two strokes like the Roman numeral X standing upright. Both mean ten.",
        "年" to "Picture a tree with a new branch for each year. Draw the long trunk down through the branches last.",
        "日" to "Picture the glowing sun boxed inside a wooden window frame — each crossing marks a bright new day.",
        "月" to "A slender crescent moon floating at night with two soft cloud bands drifting across it.",
        "木" to "A sturdy tree with a tall trunk, wide branches reaching out, and roots anchoring into soil.",
        "林" to "Two trees standing side by side make a quiet neighborhood grove.",
        "森" to "Three trees towering together become a deep, echoing forest.",
        "休" to "A person (亻) leaning back against a shady tree (木) to take a well-earned rest.",
        "明" to "When the bright sun (日) and glowing moon (月) shine together, the world is brilliantly bright.",
        "好" to "A woman (女) holding her beloved child (子) — the purest picture of what you like and love.",
        "男" to "Strength (力) working across the rice field (田) marks a classic image of a man.",
        "女" to "A graceful figure kneeling in calm posture, representing woman.",
        "子" to "A baby swaddled in blankets with two tiny arms reaching happily upward.",
        "安" to "A woman (女) comes home under a roof (宀) and breathes a sigh of relief. She’s safe.",
        "家" to "A roof (宀) sheltering a prized pig (豕) meant a wealthy, established family home.",
        "学" to "A child (子) under a schoolhouse roof (⺍冖) soaking up bright sparks of study and learning.",
        "校" to "A wooden (木) building where students cross paths (交) — your local school.",
        "先" to "Two legs (儿) stepping out ahead of the earth (土) always come first and lead ahead.",
        "生" to "A fresh green sprout breaking upward out of the ground — pure life, birth, and growth.",
        "友" to "Two hands (𠂇 + 又) reaching out to grip one another make a loyal friend.",
        "本" to "A single slash marks the roots of a tree (木): the true origin, root, and bound book.",
        "大" to "A person standing tall with arms stretched wide as if to say: it is this BIG!",
        "小" to "A center line neatly split into two tiny flecks — small and delicate.",
        "中" to "An arrow piercing straight through the exact middle of a square target.",
        "上" to "A flagpole rising boldly above the ground line points clearly UP.",
        "下" to "A signpost hanging below the horizon line drops cleanly DOWN.",
        "山" to "Three jagged mountain peaks rising against the skyline.",
        "川" to "Three swift water currents curving side by side down a river.",
        "田" to "A birds-eye view of a rice field divided cleanly into four plots.",
        "力" to "A flexed arm muscle coiled with raw power and strength.",
        "火" to "A leaping campfire tossing two bright sparks off to either side.",
        "水" to "A rushing stream splitting into gentle droplets as water splashes outward.",
        "雨" to "Clouds trapped beneath a sky canopy dropping neat lines of rain.",
        "電" to "Rain clouds (雨) crackling down like a flashing dragon tail — pure electricity!",
        "車" to "Look down at a wooden cart (車): two wheels pinned across one straight axle.",
        "駅" to "A relay horse (馬) stopping at a traveler's post (尺) became the modern train station.",
        "見" to "A giant wide-open eye (目) balanced on two walking legs (儿) going out to look and see.",
        "聞" to "An ear (耳) pressed gently inside a wooden gate (門) to listen and hear every whisper.",
        "食" to "A cozy roof (𠆢) covering a steaming bowl of good food (良) ready to eat.",
        "飲" to "Taking a refreshing sip of food-liquid (飠) while yawning wide (欠) to drink.",
        "書" to "A swift brush hand (聿) tracing lines across a sunny day (日) page to write.",
        "読" to "Words (言) sold (売) in neat rows across a page — pick them up and read!",
        "話" to "Words (言) dancing lightly off a wagging tongue (舌) turn into conversation and talk.",
        "語" to "Your mouth (口) speaking five (五) layered words (言) becomes a full language.",
        "買" to "A net (罒) scooping up shiny shell money (貝) means you are about to buy.",
        "売" to "A samurai scholar (士) passing goods out under a roof (冖) with legs (儿) — selling!",
        "行" to "Two intersecting street corners guiding your feet forward as you go.",
        "来" to "A golden stalk of wheat drooping with harvest — blessings have finally come!",
        "出" to "Two mountain peaks rising out, one pushing boldly through the other to exit.",
        "入" to "Two converging strokes leaning inward like a doorway inviting you to enter.",
        "立" to "A person planting both feet firmly on the flat ground to stand tall.",
        "待" to "Walking slowly (彳) toward a quiet temple (寺) means you patiently wait.",
        "持" to "Your hand (扌) at a temple (寺) carefully holds onto a precious offering.",
        "時" to "The sun (日) climbing steadily over the temple (寺) roof tells exact time.",
        "寺" to "Grounded earth (土) measured by a careful hand (寸) — a tranquil Buddhist temple.",
        "海" to "Droplets of water (氵) splashing against every (毎) single shore — the vast sea.",
        "毎" to "A mother (母) wearing a hairpin who faithfully tends her home every single day.",
        "母" to "A warm embracing figure cradling life twice inside — mother.",
        "父" to "Two crossed walking sticks held steady by a guiding father.",
        "心" to "A beating heart chamber with three delicate drops of feeling around it.",
        "思" to "A rice field brain (田) wired straight to the heart (心) — deep thought.",
        "意" to "Listening to the sound (音) echoing in your heart (心) reveals true intention.",
        "音" to "Standing (立) tall above the sun (日) singing clear sound into the morning.",
        "新" to "An axe (斤) chopping a fresh standing tree (立 + 木) to carve something brand new.",
        "古" to "A story passed down through ten (十) generations of mouths (口) is truly old.",
        "長" to "Long flowing hair combed back with a pin — long, lasting, and senior.",
        "高" to "A tall watchtower gate rising story after story high into the sky.",
        "白" to "One crisp ray gleaming off the top of the sun (日) — bright white.",
        "百" to "One (一) beaming sheet of white (白) paper worth a clean hundred.",
        "千" to "Ten (十) topped with a quick flick — ten times a hundred makes a thousand.",
        "万" to "Ten thousand written with one bold sweeping stroke of infinity.",
        "円" to "A crisp round coin sealed neatly inside a frame — one yen circle.",
        "花" to "Wild grass (艹) that transforms (化) into color — a blooming flower.",
        "草" to "Twin blades of grass (艹) greeting the early (早) morning dew.",
        "茶" to "Leafy grass (艹) picked beneath a shelter (𠆢) and dried over wood (木) for tea.",
        "魚" to "A scaly fish head (𠂊), grid-scaled belly (田), and four sizzling tail fins (灬).",
        "鳥" to "A proud crested bird with bright eye, folded wing, and four perched claws.",
        "犬" to "A big playful dog (大) with one floppy ear dot flicking to the side.",
        "空" to "A wide cave (穴) opening straight into craftwork (工) blue — the open sky.",
        "天" to "One bold bar (一) stretching above a giant person (大) — vast heaven.",
        "気" to "Rising steam lines drifting softly off cooking rice — vital energy and spirit.",
        "手" to "Five open fingers fanned across a sturdy palm — your hand.",
        "足" to "A knee and open mouth footprint stepping firmly forward — foot and leg.",
        "目" to "Tip an eye upright and count the two clear iris lines inside.",
        "耳" to "Follow the curving shell of a human ear listening closely.",
        "口" to "A simple square mouth wide open to speak or eat.",
        "言" to "Crisp sound waves rippling straight up above a speaking mouth (口).",
        "道" to "Your own head (首) moving briskly down the walking road (辶) — the way.",
        "国" to "A precious jewel (玉) safely guarded inside four sturdy kingdom walls (囗).",
        "人" to "Two sturdy legs leaning gently against each other — people support people.",
        "今" to "A sharp roof clamping right down on the exact present moment — now.",
        "何" to "A person (亻) asking 'can I carry this?' (可) — what?!",
        "会" to "Gathered under one roof (𠆢) exchanging clouds of words (云) — time to meet.",
        "社" to "A sacred altar (礻) built solidly upon the earth (土) — shrine and company.",
        "仕" to "A person (亻) serving beside a samurai scholar (士) — devoted service.",
        "事" to "A steady hand gripping a brush and banner — an important affair or thing.",
        "作" to "A person (亻) quickly sawing notches (乍) to craft and make something.",
        "使" to "A person (亻) carrying an official scroll (吏) sent to use and serve.",
        "住" to "A person (亻) standing beside the master (主) hearth where they dwell and live.",
        "働" to "A person (亻) who keeps moving (動) tirelessly all day to work.",
        "動" to "Heavy weight (重) pushed forward by raw strength (力) springs into motion.",
        "重" to "A thousand (千) sacks stacked upon the village earth (里) feel truly heavy.",
        "漢" to "Splash water (氵) across a vast dry river valley to honor the Han dynasty.",
        "字" to "A child (子) sheltered under a roof (宀) carefully practicing their first letter.",
        "週" to "A full circuit (周) stepping along the walking road (辶) wraps up one week.",
        "曜" to "The sun (日) trailing bird wings (羽 + 隹) across the sky — weekday!",
        "朝" to "The morning sun rising through mist (十+日+十) as the pale moon (月) fades.",
        "昼" to "Between morning and dusk, the sun hangs steadily under a clear horizon — noon.",
        "晩" to "As the sun (日) slips away to escape (免) the sky, evening arrives.",
        "夜" to "A person (亻) gazing beneath a lid (亠) as twilight fades (夕) into deep night.",
        "春" to "Three layers of life warming under a bright sun (日) — fresh spring.",
        "夏" to "A sun-drenched face walking steadily on warm summer legs (夂).",
        "秋" to "Golden grain (禾) glowing like warm campfire embers (火) signals autumn.",
        "冬" to "Walking legs (夂) gliding over two crisp ice crystals (冫) — winter.",
        "東" to "The bright sunrise (日) peeking straight through the branches of a tree (木) in the east.",
        "西" to "A bird settling into its square nest as daylight dips into the west.",
        "南" to "Warm sunbeams pouring through an open lattice pavilion in the sunny south.",
        "北" to "Two people turning their backs to escape the icy wind from the north.",
        "右" to "A hand (𠂇) reaching smoothly toward your mouth (口) to eat with the right hand.",
        "左" to "A hand (𠂇) holding a carpenter's tool (工) steady on the left side.",
        "外" to "A fortune-teller's crack (卜) glowing in the evening (夕) sky outside the walls.",
        "内" to "Stepping right inside (入) the open frame (冂) — interior and within.",
        "名" to "Calling out with your mouth (口) in the dark evening (夕) to ask someone's name.",
        "前" to "Cutting cleanly before a boat sets off under a bright moon — in front.",
        "後" to "Slow footsteps (彳) trailing delicate thread (幺) behind you — after and behind.",
        "未" to "The top branch is still SHORT — not yet grown to its full height!",
        "末" to "The top branch has grown SUPER wide — you've reached the very end!",
        "土" to "A sturdy cross rooted into a long flat ground base — earth and soil.",
        "士" to "Broad proud shoulders above a narrow base — a disciplined samurai scholar.",
        "刀" to "A single curved steel blade edge gleaming sharp — a sword.",
        "王" to "Heaven, humanity, and earth linked by one upright line — a reigning king.",
        "玉" to "A king (王) guarding one sparkling jewel dot inside — a precious gem.",
        "午" to "One flat crossbar below a tiny sprout marks high noon.",
        "牛" to "One horn poking straight above the crossbar marks a sturdy cow.",
        "貝" to "An ancient cowrie shell standing on two little legs — classic money.",
        "体" to "A person (亻) standing beside their living root (本) — the human body.",
        "間" to "A bright sunbeam (日) peeking through double gate doors (門) — space between.",
        "問" to "A mouth (口) calling out through double gate doors (門) to ask a question.",
        "氷" to "A crystal dot frozen right onto flowing water (水) turns it solid ice.",
        "永" to "Flowing water stretching seamlessly downward — eternity.",
        "島" to "A perched bird (鳥) resting atop a rugged mountain (山) peak — an island.",
        "早" to "The bright sun (日) rising fast above a ten-branch plant (十) — early!",
        "晴" to "When the sun (日) clears to pure blue-green (青), the weather is bright and sunny.",
        "清" to "Sparkling water (氵) tinged pure blue-green (青) is crystal clear and pure.",
        "精" to "Refined rice (米) polished to pure blue perfection (青) — pure spirit and essence.",
    )

    fun buildMemoryHook(
        detail: KanjiDetail,
        userNote: String = "",
        outlierEntries: List<OutlierSummary> = emptyList(),
        confusedWith: KanjiDetail? = null,
    ): KanjiMemoryHook {
        val targetChar = detail.summary.character
        val pieces = extractPieces(detail)
        val radicalEquation = if (pieces.isNotEmpty()) {
            pieces.joinToString(" + ") { piece ->
                if (piece.meaning.isNotBlank()) "${piece.character} (${piece.meaning})" else piece.character
            } + " = $targetChar"
        } else {
            ""
        }

        val trimmedNote = userNote.trim()
        val curated = CURATED_STORIES[targetChar]
        val outlierSnippet = outlierEntries
            .firstOrNull { it.text.isNotBlank() }
            ?.text
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?.let { raw ->
                if (raw.length > 160) raw.take(157).trimEnd() + "…" else raw
            }

        val (story, isPersonalNote) = when {
            trimmedNote.isNotEmpty() -> trimmedNote to true
            curated != null -> curated to false
            outlierSnippet != null -> outlierSnippet to false
            else -> synthesizeStory(detail, pieces) to false
        }

        val phoneticCue = buildPhoneticCue(detail)
        val twinContrast = confusedWith?.let { buildTwinContrast(detail, it) }

        return KanjiMemoryHook(
            radicalEquation = radicalEquation,
            pieces = pieces,
            story = story,
            isPersonalNote = isPersonalNote,
            phoneticCue = phoneticCue,
            twinContrast = twinContrast,
        )
    }

    fun buildTwinContrast(target: KanjiDetail, confused: KanjiDetail): String {
        val targetMeaning = shortMeaning(target)
        val confusedMeaning = shortMeaning(confused)
        val targetRads = target.radicals
            .filter { it.character.isNotBlank() && it.character != target.summary.character }
            .distinctBy { it.character }
        val confusedRads = confused.radicals
            .filter { it.character.isNotBlank() && it.character != confused.summary.character }
            .distinctBy { it.character }

        val targetSet = targetRads.map { it.character }.toSet()
        val confusedSet = confusedRads.map { it.character }.toSet()
        val uniqueToTarget = targetRads.filter { it.character !in confusedSet }.take(2)
        val uniqueToConfused = confusedRads.filter { it.character !in targetSet }.take(2)

        if (uniqueToTarget.isNotEmpty() && uniqueToConfused.isNotEmpty()) {
            val tDesc = uniqueToTarget.joinToString("+") { formatPieceShort(it.character, it.meaning) }
            val cDesc = uniqueToConfused.joinToString("+") { formatPieceShort(it.character, it.meaning) }
            return "You picked ${confused.summary.character} ($confusedMeaning · $cDesc) — ${target.summary.character} ($targetMeaning) uses $tDesc!"
        }
        if (uniqueToTarget.isNotEmpty()) {
            val tDesc = uniqueToTarget.joinToString("+") { formatPieceShort(it.character, it.meaning) }
            return "${target.summary.character} ($targetMeaning) adds $tDesc, while ${confused.summary.character} means \"$confusedMeaning\"."
        }
        if (uniqueToConfused.isNotEmpty()) {
            val cDesc = uniqueToConfused.joinToString("+") { formatPieceShort(it.character, it.meaning) }
            return "${confused.summary.character} ($confusedMeaning) includes $cDesc — ${target.summary.character} means \"$targetMeaning\"."
        }
        val tStrokes = target.summary.strokeCount?.let { "$it strokes" }
        val cStrokes = confused.summary.strokeCount?.let { "$it strokes" }
        return if (tStrokes != null && cStrokes != null && tStrokes != cStrokes) {
            "Look closely: ${target.summary.character} ($targetMeaning, $tStrokes) vs ${confused.summary.character} ($confusedMeaning, $cStrokes)."
        } else {
            "Watch this pair: ${target.summary.character} = \"$targetMeaning\" vs ${confused.summary.character} = \"$confusedMeaning\"."
        }
    }

    private fun extractPieces(detail: KanjiDetail): List<RadicalPiece> {
        val targetChar = detail.summary.character
        val fromRadicals = detail.radicals
            .filter { it.character.isNotBlank() && it.character != targetChar }
            .distinctBy { it.character }
            .take(4)
            .map { RadicalPiece(it.character, shortGloss(it.meaning)) }
        if (fromRadicals.isNotEmpty()) return fromRadicals

        val fromDecomp = detail.decomposition
            .filter { ch ->
                val type = Character.getType(ch)
                type == Character.OTHER_LETTER.toInt() && ch.toString() != targetChar
            }
            .map { it.toString() }
            .distinct()
            .take(4)
            .map { RadicalPiece(it, "") }
        return fromDecomp
    }

    private fun synthesizeStory(detail: KanjiDetail, pieces: List<RadicalPiece>): String {
        val meaning = shortMeaning(detail)
        val topWord = detail.words.firstOrNull()
        val wordHook = topWord?.let { word ->
            val form = word.forms.firstOrNull().orEmpty()
            val gloss = word.glosses.firstOrNull()?.take(28).orEmpty()
            if (form.isNotBlank() && gloss.isNotBlank()) " Anchor it in $form ($gloss)." else ""
        }.orEmpty()

        return if (pieces.size >= 2) {
            val described = pieces.joinToString(" and ") { piece ->
                if (piece.meaning.isNotBlank()) "${piece.character} (${piece.meaning})" else piece.character
            }
            "Picture $described coming together to spark the meaning \"$meaning\".$wordHook"
        } else if (pieces.size == 1) {
            val piece = pieces.first()
            val label = if (piece.meaning.isNotBlank()) "${piece.character} (${piece.meaning})" else piece.character
            "Anchor \"$meaning\" around the key component $label.$wordHook"
        } else {
            val strokes = detail.summary.strokeCount?.let { "$it crisp strokes" } ?: "a distinct shape"
            "Trace $strokes in your mind and link ${detail.summary.character} directly to \"$meaning\".$wordHook"
        }
    }

    private fun buildPhoneticCue(detail: KanjiDetail): String? {
        val primaryOn = detail.on.firstOrNull { it.isNotBlank() }
        val primaryKun = detail.kun.firstOrNull { it.isNotBlank() }
        val reading = primaryOn ?: primaryKun ?: return null
        val romaji = RomajiConverter.kanaToRomaji(reading)
        val kind = if (primaryOn != null) "On" else "Kun"
        val word = detail.words.firstOrNull()?.forms?.firstOrNull().orEmpty()
        val core = if (romaji.isNotBlank()) "$kind: $reading ($romaji)" else "$kind: $reading"
        return if (word.isNotBlank()) "$core · $word" else core
    }

    private fun shortMeaning(detail: KanjiDetail): String =
        shortGloss(detail.summary.meaning.ifBlank { detail.translation }).ifBlank { detail.summary.character }

    private fun shortGloss(raw: String): String =
        raw.split(';', ',').firstOrNull()?.trim().orEmpty().take(28)

    private fun formatPieceShort(character: String, meaning: String): String {
        val clean = shortGloss(meaning)
        return if (clean.isNotBlank()) "$character $clean" else character
    }
}
