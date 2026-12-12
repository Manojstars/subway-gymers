package com.kriyabreathing.app.data

import kotlin.math.ln

/** One bundled Knowledge Base excerpt (assets/content/kb.json). */
data class KbExcerpt(
    val id: String,
    val title: String,
    val kbPath: String,
    val accessTag: String,
    val excerpt: String,
    val keywords: List<String>
)

/** A ranked Ask-the-KB hit: the excerpt plus its citation. */
data class KbHit(val excerpt: KbExcerpt, val score: Double) {
    /** Citation line for the UI, e.g. "from: techniques/yogananda-lineage/hong-sau.md". */
    val citation: String get() = "from: ${excerpt.kbPath}"
}

/** Ask-the-KB answer kinds — always honest about coverage. */
sealed interface KbAnswer {
    /** Answer composed only from retrieved excerpts, with citations. */
    data class FromSources(val hits: List<KbHit>) : KbAnswer

    /** The bundled sources do not cover the question. */
    data object NoCoverage : KbAnswer

    /** The question asks for initiation-only procedure — closed door. */
    data object ClosedDoor : KbAnswer
}

/**
 * Ask the Knowledge Base (v0.2.0): local retrieval over bundled KB
 * excerpts. Answers are composed only from retrieved passages with
 * citations shown — a library, not an oracle. No text is generated
 * beyond the excerpts themselves.
 *
 * Access-tag discipline: INITIATION-ONLY excerpts carry only
 * what/why text (no procedure was ever bundled), and questions that
 * ask for initiation-only procedure get the closed-door answer
 * before retrieval even runs.
 */
object AskKb {

    /** Minimum score for a hit to count as coverage. */
    const val MIN_SCORE = 0.6

    private val STOPWORDS = setOf(
        "the", "a", "an", "and", "or", "of", "to", "in", "is", "are", "was", "were",
        "how", "what", "why", "when", "do", "does", "did", "i", "you", "my", "me",
        "it", "its", "for", "with", "on", "at", "by", "from", "this", "that", "can"
    )

    /**
     * Terms that mark a request for initiation-only procedure. A
     * question mentioning an initiation-only practice together with
     * procedural intent (how/steps/counts/sequence), or naming a
     * closed practice with strong procedural words, is closed-door.
     */
    private val INITIATION_TERMS = listOf(
        "kriya pranayama", "aum technique", "om technique", "mahamudra", "maha mudra",
        "navi kriya", "nabhi kriya", "jyoti mudra", "yoni mudra", "thokar",
        "tribhangamurari", "khechari", "initiation technique", "initiated kriya",
        "higher kriya", "second kriya", "third kriya", "fourth kriya"
    )
    private val PROCEDURAL_TERMS = listOf(
        "how", "step", "steps", "count", "counts", "sequence", "procedure",
        "instructions", "teach me", "do it", "perform", "practice it", "practise it",
        "breath count", "how many", "exact", "technique for"
    )

    /** True when [question] asks for initiation-only procedure. */
    fun isClosedDoorQuestion(question: String): Boolean {
        val q = question.lowercase()
        val mentionsInitiation = INITIATION_TERMS.any { it in q }
        if (!mentionsInitiation) return false
        val procedural = PROCEDURAL_TERMS.any { it in q }
        // Naming Kriya Pranayama / Thokar with any procedural intent is
        // closed-door; purely historical questions ("who taught…")
        // still retrieve the descriptive excerpts.
        return procedural
    }

    /** Tokenises text into content words (lowercase, stopwords removed). */
    fun tokenize(text: String): List<String> =
        text.lowercase().split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in STOPWORDS }

    /**
     * Ranked keyword search over [excerpts] (TF-IDF style scoring).
     * Returns at most [limit] hits above [MIN_SCORE], best first.
     */
    fun search(question: String, excerpts: List<KbExcerpt>, limit: Int = 3): List<KbHit> {
        val queryTokens = tokenize(question).distinct()
        if (queryTokens.isEmpty() || excerpts.isEmpty()) return emptyList()
        val n = excerpts.size
        val docFreq = queryTokens.associateWith { token ->
            excerpts.count { token in tokenize(it.title + " " + it.excerpt) }
        }
        return excerpts.map { ex ->
            val docTokens = tokenize(ex.title + " " + ex.excerpt)
            val freq = docTokens.groupingBy { it }.eachCount()
            var score = 0.0
            for (token in queryTokens) {
                val tf = freq[token] ?: 0
                if (tf == 0) continue
                val idf = ln((n + 1.0) / ((docFreq[token] ?: 0) + 1.0)) + 1.0
                score += (1.0 + ln(tf.toDouble())) * idf
                if (token in ex.keywords) score += 0.3
                if (token in tokenize(ex.title)) score += 0.8
            }
            KbHit(ex, score)
        }.filter { it.score >= MIN_SCORE }
            .sortedByDescending { it.score }
            .take(limit)
    }

    /**
     * Answers [question] from the bundled excerpts (ContentPack must
     * be loaded, or pass excerpts explicitly). Closed-door questions
     * are answered before retrieval; weak retrieval is reported as
     * no coverage rather than padded.
     */
    fun answer(question: String, excerpts: List<KbExcerpt> = ContentPack.kbExcerpts()): KbAnswer {
        if (isClosedDoorQuestion(question)) return KbAnswer.ClosedDoor
        val hits = search(question, excerpts)
        return if (hits.isEmpty()) KbAnswer.NoCoverage else KbAnswer.FromSources(hits)
    }

    /** The honest no-coverage line for the UI. */
    const val NO_COVERAGE_TEXT =
        "Our sources don't cover this — a teacher would guide you better than a guess. " +
            "Try asking about a practice, a centre, or a teacher named in Learn."

    /** The closed-door line for initiation-only questions. */
    const val CLOSED_DOOR_TEXT =
        "This is learned from a teacher, in person — the lineage does not publish its steps, " +
            "and this app will not invent them. The info entries in Practice explain what it is " +
            "and how it is properly learned."
}
