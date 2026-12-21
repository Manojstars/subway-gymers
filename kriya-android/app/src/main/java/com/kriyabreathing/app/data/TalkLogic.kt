package com.kriyabreathing.app.data

/**
 * Talk upgrade (v0.8.1) — pure logic for Talk with Kriyaba and the
 * Kriya Talk player, kept JVM-testable: the name-aware greeting,
 * practice-grounded suggestion chips, language-follows-the-user
 * detection, honest offline/cap copy, partial-reply Continue, and
 * player seek/speed arithmetic.
 *
 * Boundaries held here, not just in copy review:
 *  - chips never name initiation-only material (a closed-door
 *    lesson title falls back to a generic chip) and never make a
 *    medical claim;
 *  - offline answers are labelled excerpts, never live Kriyaba;
 *  - while Premium is hidden the cap copy never mentions Premium
 *    (no paywall theatre for a surface that does not exist).
 */
object TalkLogic {

    // ------------------------------------------------------------ greeting

    /** First name only, letters kept, capped — safe to speak aloud. */
    fun spokenName(profileName: String?): String =
        profileName.orEmpty().trim()
            .substringBefore(' ')
            .filter { it.isLetter() || it == '-' || it == '\'' }
            .take(24)

    /**
     * Talk-first greeting: Kriyaba opens with one gentle question.
     * Name-aware when the profile has a name; warm without one.
     * [hour] is local 0–23 for the time-of-day salutation.
     */
    fun greeting(profileName: String?, hindi: Boolean, hour: Int): String {
        val name = spokenName(profileName)
        return if (hindi) {
            val salutation = when (hour) {
                in 4..11 -> "सुप्रभात"
                in 17..21 -> "शुभ संध्या"
                else -> "नमस्ते"
            }
            val address = if (name.isEmpty()) "प्रिय साधक" else name
            "$salutation, $address। मैं क्रियाबा हूँ। आज आपकी श्वास कैसी है — कुछ बेचैन, या थोड़ी शांत?"
        } else {
            val salutation = when (hour) {
                in 4..11 -> "Good morning"
                in 17..21 -> "Good evening"
                else -> "Namaste"
            }
            val address = if (name.isEmpty()) "dear one" else name
            "$salutation, $address. I am Kriyaba. How is your breath today — a little restless, or a little quiet?"
        }
    }

    // --------------------------------------------------------------- chips

    /**
     * Terms that must never appear in a suggestion chip: the chip
     * would invite procedural teaching of initiation-only material.
     * Matched case-insensitively against technique/lesson titles.
     */
    private val INITIATION_TERMS = listOf(
        "kriya pranayama", "talabya", "navi kriya", "maha mudra",
        "initiation", "closed-door", "closed door", "diksha", "दीक्षा"
    )

    /** True when [title] is safe to name in a chip. */
    fun chipSafeTitle(title: String?): Boolean {
        val t = title.orEmpty().trim()
        if (t.isEmpty()) return false
        val lower = t.lowercase()
        return INITIATION_TERMS.none { it in lower }
    }

    /**
     * Three chips grounded in the practitioner's actual practice:
     * today's technique, the current Learn stage/lesson, and one
     * breathing question. Unsafe or missing titles fall back to
     * generic practice questions — never initiation-only content,
     * never a medical claim.
     */
    fun suggestionChips(
        todayTechniqueName: String?,
        learnStageTitle: String?,
        learnLessonTitle: String?,
        hindi: Boolean
    ): List<String> {
        val techniqueChip = if (chipSafeTitle(todayTechniqueName)) {
            if (hindi) "आज की साधना में ${todayTechniqueName!!.trim()} को सहजता से कैसे करूँ?"
            else "How do I practise ${todayTechniqueName!!.trim()} gently in today's sitting?"
        } else {
            if (hindi) "आज की साधना सहजता से कैसे आरंभ करूँ?"
            else "How do I begin today's sitting gently?"
        }
        val learnChip = when {
            chipSafeTitle(learnLessonTitle) && chipSafeTitle(learnStageTitle) ->
                if (hindi) "मैं ${learnStageTitle!!.trim()} में “${learnLessonTitle!!.trim()}” पर हूँ — मुझे क्या ध्यान देना चाहिए?"
                else "I am on “${learnLessonTitle!!.trim()}” in ${learnStageTitle!!.trim()} — what should I notice?"
            chipSafeTitle(learnLessonTitle) ->
                if (hindi) "मैं “${learnLessonTitle!!.trim()}” पढ़ रहा हूँ — मुझे क्या ध्यान देना चाहिए?"
                else "I am reading “${learnLessonTitle!!.trim()}” — what should I notice?"
            else ->
                if (hindi) "मेरे अभ्यास को गहरा करने के लिए अगला छोटा कदम क्या है?"
                else "What is one small next step to deepen my practice?"
        }
        val breathingChip =
            if (hindi) "बैठने से पहले मेरी श्वास बेचैन लगती है — उसे कैसे शांत करूँ?"
            else "My breath feels restless before sitting — how do I settle it?"
        return listOf(techniqueChip, learnChip, breathingChip)
    }

    // ------------------------------------------------------------ language

    /**
     * Language follows the user: Devanagari means Hindi, Latin
     * letters mean English (Hinglish included — the backend answers
     * Hinglish in kind, recognition/UI stay English). No letters at
     * all keeps the current language, so a stray "ॐ" or emoji never
     * flips the conversation.
     */
    fun detectHindi(text: String, currentHindi: Boolean): Boolean {
        var devanagari = 0
        var latin = 0
        for (ch in text) {
            when {
                ch in '\u0900'..'\u097F' && ch.isLetter() && ch != '\u0950' -> devanagari++ // ॐ alone never flips language
                ch in 'a'..'z' || ch in 'A'..'Z' -> latin++
            }
        }
        return when {
            devanagari > 0 && devanagari >= latin -> true
            latin > 0 -> false
            else -> currentHindi
        }
    }

    /** Mic/status hint for every voice-loop state, EN/HI. */
    fun micHint(listening: Boolean, speaking: Boolean, asking: Boolean, hindi: Boolean): String =
        when {
            listening -> if (hindi) "सुन रहे हैं… रोकने के लिए दबाएँ" else "Listening… tap to stop"
            speaking -> if (hindi) "क्रियाबा बोल रहे हैं — उत्तर देने के लिए माइक दबाएँ"
                        else "Kriyaba is speaking — tap the microphone to reply"
            asking -> if (hindi) "क्रियाबा सोच रहे हैं — बीच में बोलने के लिए माइक दबाएँ"
                      else "Kriyaba is thinking — tap the microphone to interrupt"
            else -> if (hindi) "बोलने के लिए दबाएँ" else "Tap to speak"
        }

    // -------------------------------------------------------- honest states

    /** Label for an answer that did NOT come from live Kriyaba. */
    fun offlineExcerptLabel(hindi: Boolean): String =
        if (hindi) "ऑफ़लाइन अंश — लाइव क्रियाबा नहीं"
        else "Offline excerpt — not live Kriyaba"

    /** Slow-reply status (stream alive, first sentence not yet in). */
    fun slowReplyNote(hindi: Boolean): String =
        if (hindi) "क्रियाबा थोड़ा समय ले रहे हैं… आप रोक सकते हैं, या माइक दबाकर बीच में बोल सकते हैं।"
        else "Kriyaba is taking a little longer… you can stop, or tap the microphone to interrupt."

    /** Note under a reply whose stream ended early. */
    fun partialReplyNote(hindi: Boolean): String =
        if (hindi) "उत्तर बीच में रुक गया।"
        else "The reply stopped partway."

    /** The question a Continue tap sends after a partial reply. */
    fun continuePrompt(hindi: Boolean): String =
        if (hindi) "कृपया वहीं से आगे बढ़िए जहाँ आप रुके थे।"
        else "Please continue from where you stopped."

    fun continueLabel(hindi: Boolean): String =
        if (hindi) "आगे बढ़िए" else "Continue"

    /**
     * Daily-cap copy. While Premium is hidden ([premiumEnabled]
     * false) the copy never mentions Premium or a purchase — the
     * library and tomorrow are the honest next steps. When Premium
     * returns, the upsell copy returns with it.
     */
    fun capBody(premiumEnabled: Boolean, freeDailyQuestions: Int, hindi: Boolean): String =
        if (!premiumEnabled) {
            if (hindi) "आज के $freeDailyQuestions मुफ़्त प्रश्न पूर्ण हुए। लाइब्रेरी हमारी पुस्तकों से उत्तर देती है, हमेशा मुफ़्त — और लाइव प्रश्न कल फिर खुलेंगे।"
            else "You've asked your $freeDailyQuestions free questions today. The library answers from our books, free, always — and live questions open again tomorrow."
        } else {
            if (hindi) "आपने आज अपने $freeDailyQuestions मुफ़्त प्रश्न पूछ लिए हैं। Premium क्रियाबा से असीमित बातचीत खोलता है — या लाइब्रेरी से पूछिए, जो हमारी पुस्तकों से उत्तर देती है, हमेशा मुफ़्त।"
            else "You've asked your $freeDailyQuestions free questions today. Premium opens unlimited conversation with Kriyaba — or ask the library, which answers from our books, free, always."
        }

    /**
     * Footer line under the conversation: null means show nothing.
     * Premium hidden → plain "unlimited", never a cap countdown.
     */
    fun footerLine(
        premiumEnabled: Boolean,
        isPremium: Boolean,
        consent: Boolean,
        libraryMode: Boolean,
        remaining: Int,
        freeDailyQuestions: Int,
        hindi: Boolean
    ): String? = when {
        !premiumEnabled -> if (hindi) "असीमित प्रश्न" else "Unlimited questions"
        isPremium -> if (hindi) "Premium · असीमित प्रश्न" else "Premium · unlimited questions"
        consent && !libraryMode ->
            if (hindi) "आज $freeDailyQuestions मुफ़्त प्रश्नों में से $remaining शेष"
            else "$remaining of $freeDailyQuestions free questions left today"
        else -> null
    }

    // ------------------------------------------------------------- player

    /** Playback speeds offered on the Kriya Talk player. */
    val SPEEDS = listOf(0.75f, 1.0f, 1.25f, 1.5f)

    /** Seek target clamped inside the talk. */
    fun clampSeek(positionSec: Float, deltaSec: Float, durationSec: Float): Float =
        (positionSec + deltaSec).coerceIn(0f, durationSec.coerceAtLeast(0f))

    /** Speed label, e.g. "0.75×", "1×", "1.25×". */
    fun speedLabel(speed: Float): String {
        val trimmed = if (speed % 1f == 0f) speed.toInt().toString()
            else speed.toString().trimEnd('0').trimEnd('.')
        return "$trimmed×"
    }
}
