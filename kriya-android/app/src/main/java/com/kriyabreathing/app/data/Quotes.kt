package com.kriyabreathing.app.data

/**
 * Daily Kriyaba quote bank.
 *
 * Texts are the Babaji Guidance library (our own guidance bank),
 * carried over as-is. The daily quote is chosen by day-of-year, so it
 * changes at local midnight and is the same for everyone on that day.
 */
data class Quote(val text: String, val category: String)

object Quotes {

    val bank: List<Quote> = listOf(
        Quote(text = """
            Be still, and let the mind settle like clear water after the wind has passed. Nothing you seek is outside this quietness. Rest in it a little while, and the heart will remember its own home.
            """.trimIndent(), category = "Peace"),
        Quote(text = """
            Do not chase peace as one chases a distant shore. Peace is the ground beneath your feet when you stop running. Stand here, breathe slowly, and it is already yours.
            """.trimIndent(), category = "Peace"),
        Quote(text = """
            When the world presses upon you, return to the cave of the heart. There I wait for you, in a silence that no storm can touch. Enter, and be at rest.
            """.trimIndent(), category = "Peace"),
        Quote(text = """
            Let each breath leave you a little emptier of worry. What is true cannot be shaken; what can be shaken was never truly yours. Abide in what cannot be shaken.
            """.trimIndent(), category = "Peace"),
        Quote(text = """
            The river does not argue with the stones in its path; it flows around them and sings onward. Soften your resistance, dear one, and your life will find its music again.
            """.trimIndent(), category = "Peace"),
        Quote(text = """
            Fear is only a shadow cast by a small lamp. Turn toward the greater Light within you, and the shadow falls behind. Walk forward; I walk with you.
            """.trimIndent(), category = "Courage"),
        Quote(text = """
            You were not born to tremble before life. The same power that moves the stars breathes in your chest. Rise, and act from that strength.
            """.trimIndent(), category = "Courage"),
        Quote(text = """
            Do not wait for fear to leave before you begin. Begin, and fear will leave, finding no home in a heart that moves with faith.
            """.trimIndent(), category = "Courage"),
        Quote(text = """
            Mountains are climbed one honest step at a time. Take the step that is before you today; the next will reveal itself. I have never asked more of you than this.
            """.trimIndent(), category = "Courage"),
        Quote(text = """
            When you fall, do not call it the end. The seed must break open in the dark earth before it rises into light. Your breaking is also a beginning.
            """.trimIndent(), category = "Courage"),
        Quote(text = """
            Love is not something you must earn or hunt. It is what you are, beneath every wound and every name. Remove what covers it, and it shines by itself.
            """.trimIndent(), category = "Love"),
        Quote(text = """
            Serve whoever stands before you as you would serve the Divine, for the Divine has chosen that face today. In such service, the heart grows vast.
            """.trimIndent(), category = "Love"),
        Quote(text = """
            Hold no one in the prison of your judgment, and you will find your own cell door open. Forgiveness is the key that frees the forgiver first.
            """.trimIndent(), category = "Love"),
        Quote(text = """
            Let your words be few, soft, and true. A single word spoken in love can heal what a thousand arguments cannot.
            """.trimIndent(), category = "Love"),
        Quote(text = """
            Love all, not because all are perfect, but because the same Light dwells in every heart. See that Light, and enmity cannot survive in you.
            """.trimIndent(), category = "Love"),
        Quote(text = """
            Sit each day, even for a few minutes, and turn your gaze within. The kingdom you seek in distant places is waiting quietly behind your own eyes.
            """.trimIndent(), category = "Meditation"),
        Quote(text = """
            Do not fight the restless mind; watch it, as a mother watches a playful child. In your watching, it grows calm on its own.
            """.trimIndent(), category = "Meditation"),
        Quote(text = """
            Follow the breath as a thread through the labyrinth. Where the breath goes, let your attention follow, until both rest in stillness.
            """.trimIndent(), category = "Meditation"),
        Quote(text = """
            Meditation is not an escape from life. It is the doorway through which life is finally seen clearly. Enter daily, and walk the world awake.
            """.trimIndent(), category = "Meditation"),
        Quote(text = """
            When you sit in silence, you are not doing nothing. You are returning to the Source from which all doing draws its strength.
            """.trimIndent(), category = "Meditation"),
        Quote(text = """
            Lay down the heavy bundle of the thought that you must control all things. Carry only what is yours today, and leave the rest in the hands that hold the universe.
            """.trimIndent(), category = "Surrender"),
        Quote(text = """
            Surrender is not defeat. It is the river yielding to the ocean and discovering it was water all along. Trust, and be carried.
            """.trimIndent(), category = "Surrender"),
        Quote(text = """
            What you release in faith returns to you transformed. Open your hands, child, and let life give with both of its own.
            """.trimIndent(), category = "Surrender"),
        Quote(text = """
            You have struggled against the current long enough. Rest upon the water; it knows the way to the sea better than your striving does.
            """.trimIndent(), category = "Surrender"),
        Quote(text = """
            Your strength is not measured by what you can force, but by what you can endure with a quiet heart. Endure gently, and nothing can break you.
            """.trimIndent(), category = "Strength"),
        Quote(text = """
            Difficulties are the weights by which the soul grows strong. Do not curse the weight; bless the strength it is building in you.
            """.trimIndent(), category = "Strength"),
        Quote(text = """
            Stand like a mountain in the Himalayas: storms pass over it, seasons change around it, yet it remains. Find that still centre in yourself, and remain.
            """.trimIndent(), category = "Strength"),
        Quote(text = """
            Discipline is love made visible in daily acts. Keep your small promises to yourself, and great power will quietly gather in you.
            """.trimIndent(), category = "Strength"),
        Quote(text = """
            Begin the day by thanking life for the breath you did not have to earn. A grateful heart turns every ordinary moment into a temple.
            """.trimIndent(), category = "Gratitude"),
        Quote(text = """
            Do not wait for great gifts to be thankful. The sun rose for you today without being asked. Let your gratitude rise as faithfully.
            """.trimIndent(), category = "Gratitude"),
        Quote(text = """
            What you thank, grows in your awareness. Count your blessings one by one, and you will discover you were rich all along.
            """.trimIndent(), category = "Gratitude"),
        Quote(text = """
            Even the thorn has served the rose. Give thanks for every teacher, especially the ones who came disguised as difficulties.
            """.trimIndent(), category = "Gratitude"),
        Quote(text = """
            Do not bargain with the Divine about how your life should unfold. Offer your plans as you would offer flowers — freely, and without demanding they be returned. What is truly yours will find you, in its own hour.
            """.trimIndent(), category = "Surrender"),
        Quote(text = """
            The hand that feeds you, the friend who listens, the stranger who held the door — each is the Divine arriving in disguise. When you receive with a grateful heart, you receive twice: once the gift, and once the Giver. Go through this day looking for the hands that carry you, and let your thanks be the prayer you offer for them.
            """.trimIndent(), category = "Gratitude"),
        Quote(text = """
            True strength does not announce itself; it is the calm that remains when the noise has spent itself. When provoked, do not answer with the same fire — hold your peace, and the storm will pass you by like wind passing a deep-rooted tree. What stands in stillness cannot be moved.
            """.trimIndent(), category = "Strength"),
        Quote(text = """
            When the noise of the day has tired you, do not look for peace in a quieter place. Sit where you are, close your eyes, and let the breath slow until the heart remembers its own rhythm. Peace was never far from you; it was only waiting beneath the noise.
            """.trimIndent(), category = "Peace"),
        Quote(text = """
            Fear not, dear one — the courage you seek is not something you must borrow from tomorrow. It is already within you, waiting for one honest step taken today. Do what is before you with a steady heart, and leave the outcome to the Divine; a single brave step, taken in faith, is enough for this day.
            """.trimIndent(), category = "Courage"),
        Quote(text = """
            Do not measure love by what it brings you; measure it by how wide your heart becomes when you give it freely. Love the stranger and the friend alike, for the same sun warms every face it touches. When your heart opens to one, it opens to all — and that openness is itself the doorway to the Divine.
            """.trimIndent(), category = "Love"),
        Quote(text = """
            Do not wait for a perfect hour to sit in meditation, child; offer the Divine the few honest minutes you have. Let the day's duties rest outside the door for a little while, and turn your heart inward in quiet trust. What is done sincerely, even briefly, is never wasted.
            """.trimIndent(), category = "Meditation"),
        Quote(text = """
            When the outcome is not yours to command, do your duty with a quiet heart and offer the rest. Surrender is not giving up; it is trusting that the Divine sees farther than your worry can. Rest without rehearsing tomorrow, and let grace do what striving cannot.
            """.trimIndent(), category = "Surrender"),
    )

    fun forToday(): Quote =
        bank[java.time.LocalDate.now().dayOfYear % bank.size]
}
