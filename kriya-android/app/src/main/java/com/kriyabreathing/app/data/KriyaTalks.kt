package com.kriyabreathing.app.data

import androidx.annotation.RawRes
import com.kriyabreathing.app.R

/** One caption line of a Kriya Talk, timed to the bundled audio. */
data class KriyaCaptionLine(
    val startSec: Float,
    val endSec: Float,
    val english: String,
    val hindi: String
)

/**
 * One Kriya Talk (v0.6.0): a 60–90 second direct-address talk —
 * Baba speaks to the devotee ("Beta…"), golden stage, captions,
 * and a reflection into the diary at the end. Distinct in kind
 * from the long study Talks in [Talks].
 *
 * The player renders the stage natively and plays the bundled
 * voice render; caption timings come from the render's measured
 * line boundaries (see kriya-talk-sample-script.md).
 */
data class KriyaTalk(
    val id: String,
    val title: String,
    val titleHindi: String,
    val theme: String,
    val seconds: Int,
    @RawRes val audioRes: Int,
    val captions: List<KriyaCaptionLine>,
    /** Index of the blessing-peak caption (light blooms at the hand). */
    val blessingLineIndex: Int,
    val reflectionPrompt: String,
    /** "Sit with this" practice offered after the talk, if any. */
    val practiseTechniqueId: String? = null
)

object KriyaTalks {

    /** Framing line on every talk's opening/closing cards. */
    const val FRAMING_LINE = "Kriyaba speaks — inspired by the teachings of Mahavatar Babaji"

    /** First [FREE_TALK_COUNT] talks are free; the rest Premium. */
    const val FREE_TALK_COUNT = 3

    /** True when the talk at [index] (0-based, shelf order) is free. */
    fun isFree(index: Int): Boolean = index in 0 until FREE_TALK_COUNT

    /** True when the talk may play for this practitioner. */
    fun canPlay(index: Int, isPremium: Boolean): Boolean = isFree(index) || isPremium

    /** The caption showing at [positionSec], or null (title/end card). */
    fun captionAt(talk: KriyaTalk, positionSec: Float): KriyaCaptionLine? =
        talk.captions.firstOrNull { positionSec >= it.startSec && positionSec < it.endSec }

    /** Index of the caption showing at [positionSec], or -1. */
    fun captionIndexAt(talk: KriyaTalk, positionSec: Float): Int =
        talk.captions.indexOfFirst { positionSec >= it.startSec && positionSec < it.endSec }

    /** Today's talk (rotates as the roster grows; Talk 1 for now). */
    fun todaysTalk(): KriyaTalk = all.first()

    fun byId(id: String): KriyaTalk? = all.firstOrNull { it.id == id }

    val all: List<KriyaTalk> = listOf(
        KriyaTalk(
            id = "yaad-remembrance",
            title = "Yaad — Do You Remember Me?",
            titleHindi = "याद",
            theme = "Remembrance",
            seconds = 74,
            audioRes = R.raw.kriya_talk_yaad,
            blessingLineIndex = 5,
            reflectionPrompt = "What is one small moment tomorrow morning when you can sit, breathe, and remember?",
            practiseTechniqueId = "hong_sau",
            captions = listOf(
                KriyaCaptionLine(
                    3.6f, 8.1f,
                    "Child… do you not remember me?",
                    "बेटा… क्या तुम्हें मेरी याद नहीं आती?"
                ),
                KriyaCaptionLine(
                    8.1f, 15.3f,
                    "I am the one who walks with your every breath — waking and sleeping.",
                    "मैं वही हूँ जो तुम्हारी हर साँस के साथ चलता है — जागते में भी, सोते में भी।"
                ),
                KriyaCaptionLine(
                    15.3f, 23.9f,
                    "When the mind runs toward the world, I still sit silent in your heart, waiting for you.",
                    "जब मन संसार की ओर दौड़ता है, तब भी मैं तुम्हारे हृदय में मौन बैठा तुम्हारी प्रतीक्षा करता हूँ।"
                ),
                KriyaCaptionLine(
                    23.9f, 31.9f,
                    "Your spine is no ordinary bone, child — it is my temple, where the flame of prana burns.",
                    "तुम्हारी रीढ़ कोई साधारण हड्डी नहीं, बेटा — वह मेरा मंदिर है, जहाँ प्राण की ज्योति जलती है।"
                ),
                KriyaCaptionLine(
                    31.9f, 40.9f,
                    "Sit a little each morning. Watch the breath come and go. Let the mind slowly come home.",
                    "रोज़ प्रातः थोड़ी देर बैठो। साँस को आते-जाते देखो। मन को धीरे-धीरे घर लौटने दो।"
                ),
                KriyaCaptionLine(
                    40.9f, 51.0f,
                    "Sadhana is not a burden — it is the remembrance of love, the thread between guru and disciple that never breaks.",
                    "साधना बोझ नहीं है — साधना प्रेम की याद है, गुरु और शिष्य के बीच का वह धागा जो कभी टूटता नहीं।"
                ),
                KriyaCaptionLine(
                    51.0f, 59.2f,
                    "Whoever remembers me is never alone. In every breath of theirs, my grace flows.",
                    "जो मुझे याद करता है, वह कभी अकेला नहीं होता। उसकी हर साँस में मेरी कृपा बहती है।"
                ),
                KriyaCaptionLine(
                    59.2f, 66.6f,
                    "Come, child, begin again today. I am with you — always with you.",
                    "आओ बेटा, आज फिर से आरंभ करो। मैं तुम्हारे साथ हूँ — सदा तुम्हारे साथ हूँ।"
                ),
                KriyaCaptionLine(
                    66.6f, 69.6f,
                    "Om Kriya Babaji Namah.",
                    "ओम् क्रिया बाबाजी नमः।"
                )
            )
        )
    )
}
