package com.kriyabreathing.app.session

import com.kriyabreathing.app.data.Technique

/**
 * Builds the step program for every technique, straight from
 * KRIYA-RESEARCH.md — patterns, beginner-safe defaults and cautions are
 * encoded here and nowhere else.
 */
object Programs {

    private val NUMBER_WORDS = listOf(
        "one", "two", "three", "four", "five", "six", "seven", "eight",
        "nine", "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen",
        "sixteen", "seventeen", "eighteen", "nineteen", "twenty",
        "twenty-one", "twenty-two", "twenty-three", "twenty-four",
        "twenty-five", "twenty-six", "twenty-seven", "twenty-eight",
        "twenty-nine", "thirty", "thirty-one", "thirty-two", "thirty-three",
        "thirty-four", "thirty-five", "thirty-six", "thirty-seven",
        "thirty-eight", "thirty-nine", "forty", "forty-one", "forty-two",
        "forty-three", "forty-four", "forty-five", "forty-six", "forty-seven",
        "forty-eight", "forty-nine", "fifty", "fifty-one", "fifty-two"
    )

    private fun settleBreath(cueIn: String, cueOut: String, secIn: Long = 4, secOut: Long = 4) =
        listOf(
            Step(
                millis = secIn * 1000, cue = cueIn, phaseLabel = "Settle",
                voiceStart = cueIn, breathSound = 1, fillFrom = 0f, fillTo = 0.9f
            ),
            Step(
                millis = secOut * 1000, cue = cueOut, phaseLabel = "Settle",
                voiceStart = cueOut, breathSound = -1, fillFrom = 0.9f, fillTo = 0.04f
            )
        )

    /** Flexible scaling: Short ≈ half, Long ≈ 1.5× (capped at 45 min). */
    fun scaledMinutes(minutes: Int, scale: SessionScale): Int = when (scale) {
        SessionScale.SHORT -> maxOf(2, (minutes * 0.5).toInt())
        SessionScale.STANDARD -> minutes
        SessionScale.LONG -> minOf(45, (minutes * 1.5).toInt())
    }

    private fun limitMs(o: SessionOptions): Long =
        scaledMinutes(o.minutes, o.scale) * 60_000L

    fun build(t: Technique, o: SessionOptions): Plan = when (t.id) {
        "silence" -> silence(o)
        "eight_stroke" -> eightStroke(o)
        "segmented" -> segmented(o)
        "sitali" -> sitali(o)
        "antar_naad" -> antarNaad(o)
        "sat_kriya" -> satKriya(o)
        "one_minute" -> oneMinute(o)
        "come_back" -> comeBack(o)
        "breath_of_fire" -> breathOfFire(o)
        "hong_sau" -> hongSau(o)
        "long_deep" -> longDeep(o)
        else -> eightStroke(o)
    }

    // ---------------------------------------------------------------- 8 Stroke
    private fun eightStroke(o: SessionOptions): Plan {
        val limit = limitMs(o)
        val pre = settleBreath("Breathe in — long and deep", "Breathe out — let everything settle") +
            settleBreath("Breathe in — long and deep", "Breathe out — let everything settle") +
            settleBreath("Breathe in — long and deep", "Breathe out — sit tall")
        val cycle = mutableListOf<Step>()
        for (n in 1..8) {
            cycle += Step(
                millis = 900, phaseLabel = "Breathe in",
                cue = "Breathe in — stroke $n",
                subCue = "Through the nose · sit tall",
                voiceStart = "Stroke ${NUMBER_WORDS[n - 1]}",
                breathSound = if (n == 1) 1 else 0,
                fillFrom = (n - 1) / 8f * 0.95f, fillTo = n / 8f * 0.95f,
                segmentIndex = n - 1, segmentCount = 8, segmentInhale = true
            )
        }
        cycle += Step(
            millis = 4000, phaseLabel = "Breathe out",
            cue = "One long breath out", subCue = "Through the nose · sit tall",
            voiceStart = "One long breath out", breathSound = -1,
            fillFrom = 0.95f, fillTo = 0.03f,
            segmentIndex = 7, segmentCount = 8, segmentInhale = false
        )
        val post = listOf(
            Step(
                millis = 4000, phaseLabel = "Finish", cue = "Inhale — fill completely",
                voiceStart = "Inhale. Fill completely.", breathSound = 1,
                fillFrom = 0.03f, fillTo = 0.95f
            ),
            Step(
                millis = 5000, phaseLabel = "Hold", cue = "Hold — roll your shoulders slowly",
                subCue = "Skip the hold if you are pregnant or hypertensive",
                voiceStart = "Hold. Roll your shoulders slowly.",
                fillFrom = 0.95f, fillTo = 0.95f, ombPhase = 1
            ),
            Step(
                millis = 4000, phaseLabel = "Relax", cue = "Exhale — relax completely",
                voiceStart = "Exhale. Relax completely.", breathSound = -1,
                fillFrom = 0.95f, fillTo = 0.02f
            )
        )
        val cycleMs = cycle.sumOf { it.millis }
        val total = pre.sumOf { it.millis } + limit + post.sumOf { it.millis } + cycleMs
        return Plan(pre, cycle, limit, post, totalMs = total)
    }

    // -------------------------------------------------------------- Segmented
    private fun segmented(o: SessionOptions): Plan {
        val limit = limitMs(o)
        val pre = settleBreath("Breathe in — smooth and full", "Breathe out — smooth and full") +
            settleBreath("Breathe in — smooth and full", "Breathe out — smooth and full")
        val cycle = mutableListOf<Step>()
        val inN = o.ratioIn
        val outN = o.ratioOut
        for (k in 1..inN) {
            cycle += Step(
                millis = 1150, phaseLabel = "Breathe in",
                cue = "In — ${List(inN) { (it + 1).toString() }.joinToString(" · ")}",
                subCue = "Equal strokes · tiny pause between each",
                voiceStart = NUMBER_WORDS[k - 1].replaceFirstChar { it.uppercase() },
                breathSound = if (k == 1) 1 else 0,
                fillFrom = (k - 1) / inN.toFloat(), fillTo = k / inN.toFloat() * 0.97f,
                segmentIndex = k - 1, segmentCount = inN, segmentInhale = true
            )
        }
        for (k in 1..outN) {
            cycle += Step(
                millis = 1150, phaseLabel = "Breathe out",
                cue = "Out — ${List(outN) { (it + 1).toString() }.joinToString(" · ")}",
                subCue = "Equal strokes · tiny pause between each",
                voiceStart = NUMBER_WORDS[k - 1].replaceFirstChar { it.uppercase() },
                breathSound = if (k == 1) -1 else 0,
                fillFrom = 0.97f * (1f - (k - 1) / outN.toFloat()),
                fillTo = 0.97f * (1f - k / outN.toFloat()),
                segmentIndex = k - 1, segmentCount = outN, segmentInhale = false
            )
        }
        val post = settleBreath("One last full breath in", "And let it go")
        val total = pre.sumOf { it.millis } + limit + post.sumOf { it.millis } +
            cycle.sumOf { it.millis }
        return Plan(pre, cycle, limit, post, totalMs = total)
    }

    // ----------------------------------------------------------------- Sitali
    private fun sitali(o: SessionOptions): Plan {
        val count = when (o.scale) {
            SessionScale.SHORT -> maxOf(9, o.breathCount / 2)
            SessionScale.STANDARD -> o.breathCount
            SessionScale.LONG -> minOf(108, o.breathCount * 2)
        }
        val steps = mutableListOf<Step>()
        for (i in 1..count) {
            val inCue = if (o.sitkari) "Sip the air in through your teeth"
            else "Sip the air in through your curled tongue"
            steps += Step(
                millis = 4000, phaseLabel = "Breathe in", cue = inCue,
                subCue = "Feel the coolness · go slowly",
                voiceStart = when {
                    i <= 3 -> inCue
                    else -> "Breath ${NUMBER_WORDS.getOrElse(i - 1) { i.toString() }}"
                },
                breathSound = 1,
                fillFrom = 0.03f, fillTo = 0.97f,
                countValue = i, countTotal = count
            )
            steps += Step(
                millis = 4000, phaseLabel = "Breathe out",
                cue = "Close your mouth — out through the nose",
                subCue = "Feel the coolness · go slowly",
                voiceStart = if (i <= 3) "Close your mouth. Out through the nose." else null,
                breathSound = -1,
                fillFrom = 0.97f, fillTo = 0.03f,
                countValue = i, countTotal = count
            )
        }
        steps += Step(
            kind = StepKind.STILLNESS, millis = 60_000, phaseLabel = "Rest",
            cue = "Sit quietly — feel the coolness",
            voiceStart = "Now sit quietly. Feel the coolness.",
            fillFrom = 0.1f, fillTo = 0.1f, skippable = true
        )
        return Plan(cycleSteps = steps, limitMs = null,
            totalMs = steps.sumOf { it.millis })
    }

    // ------------------------------------------------------------- Antar Naad
    private fun antarNaad(o: SessionOptions): Plan {
        val limit = limitMs(o)
        val pre = listOf(
            Step(
                millis = 6000, phaseLabel = "Begin",
                cue = "Sit tall — palms together at your navel",
                subCue = "Your breath stays natural — nothing to count",
                voiceStart = "Sit tall. Palms together at your navel.",
                fillFrom = 0.05f, fillTo = 0.25f
            )
        )
        fun marks(phrase: String): List<Pair<Long, String>> =
            if (o.chantAloud) listOf(0L to phrase, 4000L to phrase, 8000L to phrase)
            else emptyList()
        val cycle = listOf(
            Step(
                kind = StepKind.MANTRA, millis = 12_000, phaseLabel = "Rise",
                cue = "Palms together — rise slowly",
                subCue = "Your breath stays natural — nothing to count",
                voiceStart = if (o.chantAloud) null else "Rise slowly.",
                voiceMarks = marks("Sa Re Sa Sa"),
                mantraText = "SA RE SA SA", mantraSyllables = 12,
                handFrom = 0f, handTo = 1f, fillFrom = 0.25f, fillTo = 0.7f
            ),
            Step(
                kind = StepKind.MANTRA, millis = 3000, phaseLabel = "Sa Rang",
                cue = "Open like a lotus at your brow",
                subCue = "Your breath stays natural — nothing to count",
                voiceStart = if (o.chantAloud) "Sa Rang" else "Open like a lotus at your brow.",
                mantraText = "SA RANG", mantraSyllables = 2,
                handFrom = 1f, handTo = 1f, fillFrom = 0.7f, fillTo = 0.78f
            ),
            Step(
                kind = StepKind.MANTRA, millis = 12_000, phaseLabel = "Return",
                cue = "Fingers turn down — float back to your navel",
                subCue = "Your breath stays natural — nothing to count",
                voiceStart = if (o.chantAloud) null else "Float back down.",
                voiceMarks = marks("Har Re Har Har"),
                mantraText = "HAR RE HAR HAR", mantraSyllables = 12,
                handFrom = 1f, handTo = 0f, fillFrom = 0.7f, fillTo = 0.28f
            ),
            Step(
                kind = StepKind.MANTRA, millis = 3000, phaseLabel = "Har Rang",
                cue = "Rest the hands at your navel",
                subCue = "Your breath stays natural — nothing to count",
                voiceStart = if (o.chantAloud) "Har Rang" else "Rest at your navel.",
                mantraText = "HAR RANG", mantraSyllables = 2,
                handFrom = 0f, handTo = 0f, fillFrom = 0.28f, fillTo = 0.25f
            )
        )
        val total = pre.sumOf { it.millis } + limit + 30_000L
        return Plan(pre, cycle, limit, emptyList(), totalMs = total)
    }

    // -------------------------------------------------------------- Sat Kriya
    private fun satKriya(o: SessionOptions): Plan {
        val limit = limitMs(o)
        val pre = listOf(
            Step(
                millis = 8000, phaseLabel = "Prepare",
                cue = "Arms overhead — fingers interlaced, index fingers up",
                subCue = "Eyes closed · focus at the brow point",
                voiceStart = "Arms overhead. Fingers interlaced, index fingers pointing up. Eyes closed, focus at the brow point.",
                fillFrom = 0.05f, fillTo = 0.3f
            )
        )
        val practice = listOf(
            Step(
                kind = StepKind.PULSE, millis = limit, phaseLabel = "Sat Kriya",
                subCue = "Eyes closed · focus at the brow point",
                pulseRate = 0.8f,                       // one Sat-Naam cycle ≈ 1.25 s
                pulseCalls = listOf("Sat", "Naam"),
                pulseCueA = "SAT — pull the navel in and up",
                pulseCueB = "NAAM — let the belly go",
                fillFrom = 0.35f, fillTo = 0.35f
            )
        )
        val post = listOf(
            Step(
                millis = 4000, phaseLabel = "Finish", cue = "Breathe in deeply",
                voiceStart = "Breathe in deeply.", breathSound = 1,
                fillFrom = 0.35f, fillTo = 0.92f
            ),
            Step(
                millis = 6000, phaseLabel = "Finish",
                cue = "Squeeze from the base of the spine upward — hold",
                voiceStart = "Squeeze from the base of the spine upward. Hold.",
                fillFrom = 0.92f, fillTo = 0.92f, ombPhase = 1
            ),
            Step(
                millis = 4000, phaseLabel = "Finish", cue = "Exhale — release",
                voiceStart = "Exhale. Release.", breathSound = -1,
                fillFrom = 0.92f, fillTo = 0.05f
            ),
            Step(
                kind = StepKind.REST, millis = limit, phaseLabel = "Rest",
                cue = "Rest — at least as long as you practised",
                subCue = "Stay longer if you can — up to twice your practice",
                voiceStart = "Now rest. Lie back, and rest at least as long as you practised.",
                bellAtStart = true,
                fillFrom = 0.06f, fillTo = 0.06f,
                skippable = true, skipAfterFraction = 0.5f
            )
        )
        val total = pre.sumOf { it.millis } + limit + post.sumOf { it.millis }
        return Plan(pre, practice, null, post, totalMs = total)
    }

    // --------------------------------------------------------- One-Minute Breath
    private fun oneMinute(o: SessionOptions): Plan {
        val limit = limitMs(o)
        val sec = (o.ombLevel.coerceIn(1, 4) * 5).toLong()
        val pre = settleBreath("Breathe in — smooth and full", "Breathe out — smooth and full") +
            settleBreath("Breathe in — smooth and full", "Breathe out — smooth and full")
        val holdSub = if (o.ombLevel >= 3) "Release the hold any time" else "Soft, no strain"
        val cycle = listOf(
            Step(
                millis = sec * 1000, phaseLabel = "Inhale", cue = "In — smooth and full",
                voiceStart = "In. Smooth and full.", breathSound = 1,
                fillFrom = 0.02f, fillTo = 1f, ombPhase = 0
            ),
            Step(
                millis = sec * 1000, phaseLabel = "Hold", cue = "Hold — soft, no strain",
                subCue = holdSub, voiceStart = "Hold. Soft, no strain.",
                fillFrom = 1f, fillTo = 1f, ombPhase = 1
            ),
            Step(
                millis = sec * 1000, phaseLabel = "Exhale", cue = "Out — slow and complete",
                voiceStart = "Out. Slow and complete.", breathSound = -1,
                fillFrom = 1f, fillTo = 0.02f, ombPhase = 2
            )
        )
        val total = pre.sumOf { it.millis } + limit + cycle.sumOf { it.millis }
        return Plan(pre, cycle, limit, emptyList(), totalMs = total)
    }

    // ------------------------------------------------- Come Back to Yourself
    private fun comeBack(o: SessionOptions): Plan {
        val limit = limitMs(o)
        val pre = listOf(
            Step(
                millis = 10_000, phaseLabel = "Settle",
                cue = "Hands at your heart — thumb tips touching, fingertips matched",
                subCue = "Sit tall · gaze rests at the tip of your nose",
                voiceStart = "Sit tall. Bring your hands to the centre of your chest — " +
                    "thumb tips touching, each fingertip touching its match, a little " +
                    "space between the palms. Rest your gaze at the tip of your nose.",
                fillFrom = 0.05f, fillTo = 0.3f
            )
        ) + settleBreath(
            "Breathe in — long and deep", "Breathe out — let everything settle", 5, 5
        )
        val cycle = if (o.noHold) listOf(
            Step(
                millis = 5000, phaseLabel = "Breathe in", cue = "In — five slow seconds",
                subCue = "No-hold version · a natural pause follows — no holding",
                voiceStart = "Breathe in.", breathSound = 1,
                fillFrom = 0.03f, fillTo = 0.95f, ombPhase = 0
            ),
            Step(
                millis = 5000, phaseLabel = "Breathe out", cue = "Out — five slow seconds",
                subCue = "No-hold version · a natural pause follows — no holding",
                voiceStart = "Breathe out.", breathSound = -1,
                fillFrom = 0.95f, fillTo = 0.03f, ombPhase = 2
            )
        ) else listOf(
            Step(
                millis = 5000, phaseLabel = "Breathe in", cue = "In — five slow seconds",
                subCue = "Gaze at the tip of your nose · hands rest at your heart",
                voiceStart = "Breathe in.", breathSound = 1,
                fillFrom = 0.03f, fillTo = 0.95f, ombPhase = 0
            ),
            Step(
                millis = 5000, phaseLabel = "Hold", cue = "Hold — soft, no strain",
                subCue = "Release the hold at once if you feel dizzy",
                voiceStart = "Hold. Soft, no strain.",
                fillFrom = 0.95f, fillTo = 0.95f, ombPhase = 1
            ),
            Step(
                millis = 5000, phaseLabel = "Breathe out", cue = "Out — five slow seconds",
                subCue = "Gaze at the tip of your nose · hands rest at your heart",
                voiceStart = "Breathe out.", breathSound = -1,
                fillFrom = 0.95f, fillTo = 0.03f, ombPhase = 2
            )
        )
        val total = pre.sumOf { it.millis } + limit + cycle.sumOf { it.millis }
        return Plan(pre, cycle, limit, emptyList(), totalMs = total)
    }

    // ----------------------------------------------------------- Breath of Fire
    private fun breathOfFire(o: SessionOptions): Plan {
        val steps = mutableListOf<Step>()
        steps += Step(
            kind = StepKind.PULSE, millis = 30_000, phaseLabel = "Rehearsal",
            cue = "Rehearsal — slow: navel pulls in as you breathe out",
            subCue = "Through the nose · no pauses",
            voiceStart = "Rehearsal. Slow and gentle. The navel pulls in as you breathe out.",
            bellAtStart = true,
            pulseRate = 0.5f, fillFrom = 0.15f, fillTo = 0.15f,
            roundLabel = "Rehearsal"
        )
        val rounds = when (o.scale) {
            SessionScale.SHORT -> 2
            SessionScale.STANDARD -> 3
            SessionScale.LONG -> 5
        }
        for (round in 1..rounds) {
            steps += Step(
                kind = StepKind.PULSE, millis = 60_000, phaseLabel = "Breath of Fire",
                cue = "Equal in · equal out — powered from the navel",
                subCue = "Through the nose · no pauses",
                voiceStart = "Round $round. Begin.",
                bellAtStart = true,
                pulseRate = o.bofPace, fillFrom = 0.15f, fillTo = 0.15f,
                roundLabel = "Round $round of $rounds"
            )
            if (round < rounds) {
                steps += Step(
                    millis = 15_000, phaseLabel = "Rest", cue = "Rest — breathe normally",
                    voiceStart = "Rest. Breathe normally.", breathSound = 1,
                    fillFrom = 0.15f, fillTo = 0.5f, roundLabel = "Rest"
                )
                steps += Step(
                    millis = 15_000, phaseLabel = "Rest", cue = "Rest — breathe normally",
                    breathSound = -1,
                    fillFrom = 0.5f, fillTo = 0.1f, roundLabel = "Rest"
                )
            }
        }
        steps += settleBreath("Long deep breathing — breathe in", "And out")
        steps += settleBreath("Breathe in", "And out — finish", 5, 5)
        return Plan(cycleSteps = steps, limitMs = null,
            totalMs = steps.sumOf { it.millis })
    }

    // --------------------------------------------------------------- Hong-Sau
    private fun hongSau(o: SessionOptions): Plan {
        val limit = limitMs(o)
        val pre = mutableListOf<Step>()
        // Optional even-count preparation: 8-8-8 × 6 rounds (skippable section).
        for (r in 1..6) {
            pre += Step(
                millis = 8000, phaseLabel = "Preparation", cue = "Prep — breathe in",
                subCue = "Even-count preparation · tap Skip to go straight to Hong-Sau",
                voiceStart = if (r == 1) "Preparation. Breathe in." else "In.",
                breathSound = 1, fillFrom = 0.04f, fillTo = 0.95f, skippable = true
            )
            pre += Step(
                millis = 8000, phaseLabel = "Preparation", cue = "Prep — hold gently",
                voiceStart = "Hold.", fillFrom = 0.95f, fillTo = 0.95f,
                ombPhase = 1, skippable = true
            )
            pre += Step(
                millis = 8000, phaseLabel = "Preparation", cue = "Prep — breathe out",
                voiceStart = "Out.", breathSound = -1,
                fillFrom = 0.95f, fillTo = 0.04f, skippable = true
            )
        }
        pre += Step(
            kind = StepKind.CALIBRATE, millis = 240_000, phaseLabel = "Your rhythm",
            cue = "Tap the circle each time a new breath begins",
            subCue = "Three breaths — the app learns your pace, then follows you",
            voiceStart = "Now let the breath flow naturally. Tap the circle each time a new breath begins. Three breaths.",
            fillFrom = 0.15f, fillTo = 0.15f
        )
        val post = mutableListOf<Step>()
        for (i in 1..3) {
            post += Step(
                millis = 6000, phaseLabel = "Ending", cue = "One deep breath in",
                voiceStart = if (i == 1) "One deep breath in." else "Again — deep breath in.",
                breathSound = 1, fillFrom = 0.05f, fillTo = 1f
            )
            post += Step(
                millis = 6000, phaseLabel = "Ending", cue = "And let it go",
                voiceStart = "And let it go.", breathSound = -1,
                fillFrom = 1f, fillTo = 0.04f
            )
        }
        post += Step(
            kind = StepKind.STILLNESS, millis = 300_000, phaseLabel = "Stillness",
            cue = "Sit in the stillness",
            voiceStart = "Now sit in the stillness. Five minutes.",
            bellAtStart = true,
            fillFrom = 0.04f, fillTo = 0.04f, skippable = true
        )
        val total = 6 * 24_000L + 30_000L + limit + post.sumOf { it.millis }
        return Plan(pre, emptyList(), limit, post,
            dynamicCycles = true, totalMs = total)
    }

    /** Hong-Sau practice cycles at the user's own calibrated rhythm. */
    fun hongSauCycles(inMs: Long, outMs: Long): List<Step> = listOf(
        Step(
            millis = inMs, phaseLabel = "Hong", cue = "Hong — the breath flows in",
            subCue = "Do not control the breath — just watch it",
            voiceStart = "Hong", breathSound = 1,
            fillFrom = 0.04f, fillTo = 0.85f, segmentInhale = true
        ),
        Step(
            millis = outMs, phaseLabel = "Sau", cue = "Sau — the breath flows out",
            subCue = "Do not control the breath — just watch it",
            voiceStart = "Sau", breathSound = -1,
            fillFrom = 0.85f, fillTo = 0.04f, segmentInhale = false
        )
    )

    // -------------------------------------------------------- Sit in Silence
    /**
     * Silent Dhyana with Babaji (panel selection): one stillness step under
     * the medallion, bowl at the threshold of silence and at the return.
     * The invocation/dedication ritual wraps it like every session.
     */
    private fun silence(o: SessionOptions): Plan {
        // 1..60 so a Sit Together late-join can run the exact remainder.
        val limit = o.minutes.coerceIn(1, 60) * 60_000L
        val pre = mutableListOf(
            Step(
                millis = 12_000, phaseLabel = "Settle",
                cue = "Sit tall — spine straight, shoulders soft",
                subCue = "Let the breath flow naturally · attention between the eyebrows",
                voiceStart = "Sit tall. Let the breath flow naturally. Rest your attention gently between the eyebrows.",
                bellAtStart = true,
                fillFrom = 0.08f, fillTo = 0.3f
            )
        )
        if (o.silenceThemeName != null && o.silenceThemeLine != null) {
            pre += Step(
                millis = 20_000, phaseLabel = o.silenceThemeName,
                cue = o.silenceThemeName,
                subCue = o.silenceThemeLine,
                voiceStart = o.silenceThemeLine,
                fillFrom = 0.3f, fillTo = 0.35f
            )
        }
        val sit = listOf(
            Step(
                kind = StepKind.STILLNESS, millis = limit, phaseLabel = "Silence",
                cue = "Sit in silence — Babaji is with you",
                subCue = "When the mind wanders, return gently to the breath",
                fillFrom = 0.3f, fillTo = 0.3f
            )
        )
        val post = listOf(
            Step(
                millis = 10_000, phaseLabel = "Return",
                cue = "Slowly open your eyes",
                subCue = "Carry this stillness with you",
                voiceStart = "Slowly open your eyes. Carry this stillness with you.",
                bellAtStart = true,
                fillFrom = 0.3f, fillTo = 0.06f
            )
        )
        val total = pre.sumOf { it.millis } + limit + post.sumOf { it.millis }
        return Plan(pre, sit, null, post, totalMs = total)
    }

    // ------------------------------------------- Long Deep Breathing (BoF swap)
    private fun longDeep(o: SessionOptions): Plan {
        val limit = limitMs(o)
        val cycle = listOf(
            Step(
                millis = 4000, phaseLabel = "Breathe in", cue = "Breathe in — long and deep",
                voiceStart = "Breathe in. Long and deep.", breathSound = 1,
                fillFrom = 0.03f, fillTo = 0.95f
            ),
            Step(
                millis = 6000, phaseLabel = "Breathe out", cue = "Breathe out — slow and complete",
                voiceStart = "Breathe out. Slow and complete.", breathSound = -1,
                fillFrom = 0.95f, fillTo = 0.03f
            )
        )
        return Plan(cycleSteps = cycle, limitMs = limit, totalMs = limit + 10_000L)
    }
}
