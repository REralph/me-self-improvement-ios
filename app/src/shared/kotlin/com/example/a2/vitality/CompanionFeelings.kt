package com.example.a2.vitality

// How the companion feels because of what was recorded on a day (2026-12-07): an effect drawn round him for each habit, and a few words that pop up round him. Each word comes with the look that shows it (see
// PosePack.kt). He holds ONE of those looks — what he feels most — and moves slowly in it while the words come and go (2026-12-14: he no longer changes pose with every word; see [companionLook]). The private
// habits' rules are in PrivateHabits.kt. The same file on the phone and the desktop apart from the package line (a test compares them).

/** What is drawn round him. */
enum class FeelingEffect { CLEAR, HAZE, MOTES, RAINBOW, SPARKS, BUBBLES, DIM, RINGS, ARCS, HALO }

/**
 * A habit recognised by its name — [words] it may start a word with, or [names] it may be called — with what it draws, in which colour, and the words for the feeling, each paired with the look that shows it.
 * A word is paired with the same look wherever it is said.
 */
data class FeelingRule(val words: List<String>, val effect: FeelingEffect, val colorArgb: Int, val feelings: List<Pair<String, String>>, val names: List<String> = emptyList())

/** One thing affecting him: the [label] the card writes it by (its emoji and name), what it draws, its colour and its words with their looks. */
data class Feeling(val label: String, val effect: FeelingEffect, val colorArgb: Int, val words: List<Pair<String, String>>)

/** One word that pops up, in its colour, and the look he takes while it is the newest. */
data class FeelingWord(val word: String, val colorArgb: Int, val look: String = "calm")

private val GYM_RULE = FeelingRule(listOf("gym", "workout", "run", "lift", "exercise"), FeelingEffect.SPARKS, 0xFFFDD835.toInt(), listOf("strong" to "flex", "pumped" to "jump", "proud" to "proud"))

private val PLAIN_FEELINGS = listOf(
    GYM_RULE,
    FeelingRule(listOf("drink", "alcohol", "wine", "beer"), FeelingEffect.BUBBLES, 0xFFFB8C00.toInt(), listOf("loose" to "lean", "foggy" to "stressed", "thirsty" to "cheeky")),
    FeelingRule(listOf("meditat"), FeelingEffect.RINGS, 0xFF5C6BC0.toInt(), listOf("calm" to "calm", "grounded" to "easy", "quiet" to "think")),
    FeelingRule(listOf("stretch", "yoga"), FeelingEffect.ARCS, 0xFF26A69A.toInt(), listOf("limber" to "chill", "light" to "wave", "loose" to "lean")),
)

private const val CLEAR_COLOUR = 0xFF81D4FA.toInt()
private const val GOOD_COLOUR = 0xFF69F0AE.toInt()
private const val BAD_COLOUR = 0xFFFF5A5F.toInt()
private const val MOOD_COLOUR = 0xFF8FB8E8.toInt()

/** The most things that affect him at once (more than this is a blur). */
const val MAX_FEELINGS = 3

/**
 * What is affecting him on [day]: each habit recorded then (the ones that cost points first, then the others, the gym once), no more than [limit]. [streakLabel] is the streak habit as the card writes it — a day that
 * has it is a clear day.
 */
fun feelingsOf(day: DayVitality?, streakLabel: String?, limit: Int = MAX_FEELINGS): List<Feeling> {
    if (day == null) return emptyList()
    val found = LinkedHashMap<FeelingEffect, Feeling>()
    fun add(label: String, bad: Boolean) {
        val name = label.substringAfter(' ', label)
        val rule = (PRIVATE_FEELINGS + PLAIN_FEELINGS).firstOrNull { habitMatches(name, it.words, it.names) }
        val feeling = when {
            label == streakLabel -> Feeling(label, FeelingEffect.CLEAR, CLEAR_COLOUR, listOf("clear" to "thumbs", "steady" to "easy", "present" to "salute"))
            rule != null -> Feeling(label, rule.effect, rule.colorArgb, rule.feelings)
            bad -> Feeling(label, FeelingEffect.DIM, BAD_COLOUR, listOf("heavy" to "stressed", "sluggish" to "sleepy", "off" to "doubt"))
            else -> Feeling(label, FeelingEffect.HALO, GOOD_COLOUR, listOf("pleased" to "wink", "glad" to "joy", "content" to "cool"))
        }
        found.putIfAbsent(feeling.effect, feeling)
    }
    day.badHabits.forEach { add(it, bad = true) }
    day.goodHabits.forEach { add(it, bad = false) }
    if (day.gym) found.putIfAbsent(GYM_RULE.effect, Feeling("🏋️ Gym", GYM_RULE.effect, GYM_RULE.colorArgb, GYM_RULE.feelings))
    return found.values.take(limit)
}

/** His mood in a few words with their looks, for when nothing in particular is affecting him (a few, so that different words come up: 2026-12-08). */
fun moodWords(band: VitalityBand?): List<Pair<String, String>> = when (band) {
    null -> listOf("sleepy" to "sleepy", "dozy" to "sleepy", "waiting" to "hmm")
    VitalityBand.RADIANT -> listOf("glowing" to "love", "bright" to "joy", "buzzing" to "jump")
    VitalityBand.STRONG -> listOf("good" to "thumbs", "solid" to "crossed", "upbeat" to "guns")
    VitalityBand.STEADY -> listOf("okay" to "calm", "steady" to "easy", "fine" to "cool")
    VitalityBand.RUN_DOWN -> listOf("tired" to "stressed", "worn" to "shrug", "slow" to "sleepy")
    VitalityBand.DRAINED -> listOf("drained" to "worried", "flat" to "unimpressed", "foggy" to "stressed")
    VitalityBand.OUT_COLD -> listOf("wiped out" to "collapsed", "empty" to "shrug", "done in" to "woozy")
}

/** The pose for a mood, from watching what each of his poses says: delighted, proud, at ease, rubbing his neck, flat, slumped, dozing. */
fun moodLook(band: VitalityBand?): String = when (band) {
    null -> "sleepy"
    VitalityBand.RADIANT -> "joy"
    VitalityBand.STRONG -> "proud"
    VitalityBand.STEADY -> "calm"
    VitalityBand.RUN_DOWN -> "stressed"
    VitalityBand.DRAINED -> "unimpressed"
    VitalityBand.OUT_COLD -> "collapsed"
}

/** The one pose he holds: what the first thing affecting him says (the habits that cost points come first), and with nothing in particular, his mood. */
fun companionLook(feelings: List<Feeling>, band: VitalityBand?): String = feelings.firstOrNull()?.words?.firstOrNull()?.second ?: moodLook(band)

/** The words that pop up in turn: a word from each thing, then their next ones — no word twice, no more than [limit]; the mood's own words when nothing in particular is affecting him. */
fun companionWords(feelings: List<Feeling>, band: VitalityBand?, limit: Int = 6): List<FeelingWord> {
    if (feelings.isEmpty()) return moodWords(band).map { (word, look) -> FeelingWord(word, MOOD_COLOUR, look) }
    val longest = feelings.maxOf { it.words.size }
    return (0 until longest).flatMap { i -> feelings.mapNotNull { f -> f.words.getOrNull(i)?.let { (word, look) -> FeelingWord(word, f.colorArgb, look) } } }
        .distinctBy { it.word }
        .take(limit)
}

/** What the feeling is from: "from 🧘 · 🏋️", or null when nothing in particular is. */
fun feelingsFrom(feelings: List<Feeling>): String? = if (feelings.isEmpty()) null else "from " + feelings.joinToString(" · ") { habitFace(it.label) }
