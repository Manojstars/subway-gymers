package com.kriyabreathing.app.data

import androidx.annotation.RawRes
import com.kriyabreathing.app.R

/** One caption line of a Kriya Talk, timed to a bundled voice render. */
data class KriyaCaptionLine(
    val startSec: Float,
    val endSec: Float,
    val english: String,
    val hindi: String
)

/**
 * Voice + caption language for a Kriya Talk (v0.7.0 dual voice).
 * [OFF] hides captions and keeps the last voice track.
 */
enum class TalkLanguage { ENGLISH, HINDI, OFF }

/**
 * One Kriya Talk: a ~60–90 second direct-address talk — Baba speaks
 * to the devotee ("Beta…"), golden stage, captions, and a reflection
 * into the diary at the end. Distinct in kind from the long study
 * Talks in [Talks].
 *
 * v0.7.0: every talk carries two voice renders — Hindi and English —
 * each with its own measured caption timings (caption text is
 * identical; only the timings differ). The language toggle switches
 * voice track and captions together; a mid-talk switch jumps to the
 * same line index in the new track.
 */
data class KriyaTalk(
    val id: String,
    val title: String,
    val titleHindi: String,
    val theme: String,
    /** Hindi render length (the default voice; shelf display). */
    val seconds: Int,
    val secondsEnglish: Int,
    @RawRes val audioResHindi: Int,
    @RawRes val audioResEnglish: Int,
    val captionsHindi: List<KriyaCaptionLine>,
    val captionsEnglish: List<KriyaCaptionLine>,
    /** Index of the blessing-peak caption (light blooms at the hand). */
    val blessingLineIndex: Int,
    val reflectionPrompt: String,
    /** "Sit with this" practice offered after the talk, if any. */
    val practiseTechniqueId: String? = null
) {
    /** Caption timings for [language] (OFF keeps the Hindi timings). */
    fun captionsFor(language: TalkLanguage): List<KriyaCaptionLine> =
        if (language == TalkLanguage.ENGLISH) captionsEnglish else captionsHindi

    /** Voice render for [language] (OFF keeps the last voice). */
    @RawRes
    fun audioResFor(language: TalkLanguage, lastVoice: TalkLanguage): Int = when (language) {
        TalkLanguage.ENGLISH -> audioResEnglish
        TalkLanguage.HINDI -> audioResHindi
        TalkLanguage.OFF ->
            if (lastVoice == TalkLanguage.ENGLISH) audioResEnglish else audioResHindi
    }

    /** Render length in seconds for [language]. */
    fun secondsFor(language: TalkLanguage): Int =
        if (language == TalkLanguage.ENGLISH) secondsEnglish else seconds
}

object KriyaTalks {

    /** Framing line on every talk's opening/closing cards. */
    const val FRAMING_LINE = "Kriyaba speaks — inspired by the teachings of Mahavatar Babaji"

    /** First [FREE_TALK_COUNT] talks are free; the rest Premium. */
    const val FREE_TALK_COUNT = 3

    /** Fraction listened that counts a talk as heard (v0.7.0). */
    const val HEARD_FRACTION = 0.9f

    /** True when the talk at [index] (0-based, shelf order) is free. */
    fun isFree(index: Int): Boolean = index in 0 until FREE_TALK_COUNT

    /** True when the talk may play for this practitioner. */
    fun canPlay(index: Int, isPremium: Boolean): Boolean = isFree(index) || isPremium

    /** True when [positionSec] of [durationSec] counts as heard. */
    fun isHeardAt(positionSec: Float, durationSec: Float): Boolean =
        durationSec > 0f && positionSec >= durationSec * HEARD_FRACTION

    /** The caption showing at [positionSec] in [captions], or null. */
    fun captionAt(captions: List<KriyaCaptionLine>, positionSec: Float): KriyaCaptionLine? =
        captions.firstOrNull { positionSec >= it.startSec && positionSec < it.endSec }

    /** Index of the caption showing at [positionSec], or -1. */
    fun captionIndexAt(captions: List<KriyaCaptionLine>, positionSec: Float): Int =
        captions.indexOfFirst { positionSec >= it.startSec && positionSec < it.endSec }

    /**
     * Where a mid-talk language switch lands: the start of the same
     * line index in the target track. Before the first line (title
     * card) the switch keeps the position proportionally at 0; after
     * the last line it lands at the last line's start.
     */
    fun switchTargetSec(
        fromCaptions: List<KriyaCaptionLine>,
        toCaptions: List<KriyaCaptionLine>,
        positionSec: Float
    ): Float {
        if (toCaptions.isEmpty()) return 0f
        val index = captionIndexAt(fromCaptions, positionSec)
        return when {
            index >= 0 -> toCaptions[index.coerceAtMost(toCaptions.lastIndex)].startSec
            positionSec < (fromCaptions.firstOrNull()?.startSec ?: 0f) -> positionSec
            else -> toCaptions.last().startSec
        }
    }

    /** Today's talk (rotates as the roster grows; Talk 1 for now). */
    fun todaysTalk(): KriyaTalk = all.first()

    fun byId(id: String): KriyaTalk? = all.firstOrNull { it.id == id }

    val all: List<KriyaTalk> = listOf(
        KriyaTalk(
            id = "yaad-remembrance",
            title = "Yaad — Do You Remember Me?",
            titleHindi = "याद",
            theme = "Remembrance",
            seconds = 62,
            secondsEnglish = 70,
            // Hindi voice: Cautious Harbor (Manu's pick — crisper Hindi
            // diction). English voice: Solemn Pillar. Renders and
            // measured timings: voice-v4 / voice-v3 production notes.
            audioResHindi = R.raw.kriya_talk_yaad,
            audioResEnglish = R.raw.kriya_talk_yaad_en,
            blessingLineIndex = 5,
            reflectionPrompt = "What is one small moment tomorrow morning when you can sit, breathe, and remember?",
            practiseTechniqueId = "hong_sau",
            captionsHindi = listOf(
                KriyaCaptionLine(2.50f, 6.13f,
                    "Child… do you not remember me?",
                    "बेटा… क्या तुम्हें मेरी याद नहीं आती?"),
                KriyaCaptionLine(6.13f, 12.69f,
                    "I am the one who walks with your every breath — waking and sleeping.",
                    "मैं वही हूँ जो तुम्हारी हर साँस के साथ चलता है — जागते में भी, सोते में भी।"),
                KriyaCaptionLine(12.69f, 19.97f,
                    "When the mind runs toward the world, I still sit silent in your heart, waiting for you.",
                    "जब मन संसार की ओर दौड़ता है, तब भी मैं तुम्हारे हृदय में मौन बैठा तुम्हारी प्रतीक्षा करता हूँ।"),
                KriyaCaptionLine(19.97f, 27.39f,
                    "Your spine is no ordinary bone, child — it is my temple, where the flame of prana burns.",
                    "तुम्हारी रीढ़ कोई साधारण हड्डी नहीं, बेटा — वह मेरा मंदिर है, जहाँ प्राण की ज्योति जलती है।"),
                KriyaCaptionLine(27.39f, 35.18f,
                    "Sit a little each morning. Watch the breath come and go. Let the mind slowly come home.",
                    "रोज़ प्रातः थोड़ी देर बैठो। साँस को आते-जाते देखो। मन को धीरे-धीरे घर लौटने दो।"),
                KriyaCaptionLine(35.18f, 42.81f,
                    "Sadhana is not a burden — it is the remembrance of love, the thread between guru and disciple that never breaks.",
                    "साधना बोझ नहीं है — साधना प्रेम की याद है, गुरु और शिष्य के बीच का वह धागा जो कभी टूटता नहीं।"),
                KriyaCaptionLine(42.81f, 49.81f,
                    "Whoever remembers me is never alone. In every breath of theirs, my grace flows.",
                    "जो मुझे याद करता है, वह कभी अकेला नहीं होता। उसकी हर साँस में मेरी कृपा बहती है।"),
                KriyaCaptionLine(49.81f, 56.87f,
                    "Come, child, begin again today. I am with you — always with you.",
                    "आओ बेटा, आज फिर से आरंभ करो। मैं तुम्हारे साथ हूँ — सदा तुम्हारे साथ हूँ।"),
                KriyaCaptionLine(56.87f, 60.08f,
                    "Om Kriya Babaji Namah.",
                    "ओम् क्रिया बाबाजी नमः।")
            ),
            captionsEnglish = listOf(
                KriyaCaptionLine(2.50f, 6.55f,
                    "Child… do you not remember me?",
                    "बेटा… क्या तुम्हें मेरी याद नहीं आती?"),
                KriyaCaptionLine(6.55f, 12.98f,
                    "I am the one who walks with your every breath — waking and sleeping.",
                    "मैं वही हूँ जो तुम्हारी हर साँस के साथ चलता है — जागते में भी, सोते में भी।"),
                KriyaCaptionLine(12.98f, 20.62f,
                    "When the mind runs toward the world, I still sit silent in your heart, waiting for you.",
                    "जब मन संसार की ओर दौड़ता है, तब भी मैं तुम्हारे हृदय में मौन बैठा तुम्हारी प्रतीक्षा करता हूँ।"),
                KriyaCaptionLine(20.62f, 29.26f,
                    "Your spine is no ordinary bone, child — it is my temple, where the flame of prana burns.",
                    "तुम्हारी रीढ़ कोई साधारण हड्डी नहीं, बेटा — वह मेरा मंदिर है, जहाँ प्राण की ज्योति जलती है।"),
                KriyaCaptionLine(29.26f, 38.13f,
                    "Sit a little each morning. Watch the breath come and go. Let the mind slowly come home.",
                    "रोज़ प्रातः थोड़ी देर बैठो। साँस को आते-जाते देखो। मन को धीरे-धीरे घर लौटने दो।"),
                KriyaCaptionLine(38.13f, 48.55f,
                    "Sadhana is not a burden — it is the remembrance of love, the thread between guru and disciple that never breaks.",
                    "साधना बोझ नहीं है — साधना प्रेम की याद है, गुरु और शिष्य के बीच का वह धागा जो कभी टूटता नहीं।"),
                KriyaCaptionLine(48.55f, 56.99f,
                    "Whoever remembers me is never alone. In every breath of theirs, my grace flows.",
                    "जो मुझे याद करता है, वह कभी अकेला नहीं होता। उसकी हर साँस में मेरी कृपा बहती है।"),
                KriyaCaptionLine(56.99f, 64.07f,
                    "Come, child, begin again today. I am with you — always with you.",
                    "आओ बेटा, आज फिर से आरंभ करो। मैं तुम्हारे साथ हूँ — सदा तुम्हारे साथ हूँ।"),
                KriyaCaptionLine(64.07f, 68.03f,
                    "Om Kriya Babaji Namah.",
                    "ओम् क्रिया बाबाजी नमः।")
            )
        )
    )
}
