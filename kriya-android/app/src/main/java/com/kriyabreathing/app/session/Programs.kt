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

    private fun settleBreath(cueIn: String, cueOut: String, secIn: Long = 5, secOut: Long = 6) =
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

    /**
     * v0.8.2 gentler pump start: a pulse round ramps to its
     * lineage tempo instead of starting there — 15 s at the first
     * [rampRates] entry, 15 s at the second, then the remaining
     * time at [targetRate]. Short rounds split into thirds.
     * Breath of Fire / Ego Eradicator ramp 60% → 80% → target;
     * Sat Kriya ramps 0.5 → 0.65 → 0.8 cycles/s (its ~8 chants
     * per 10 s lineage tempo is unchanged once built up).
     */
    private fun pulseRampSteps(
        totalMs: Long,
        targetRate: Float,
        rampRates: List<Float>,
        phaseLabel: String,
        cue: String? = null,
        subCue: String? = null,
        voiceStart: String? = null,
        roundLabel: String = "",
        pulseCalls: List<String> = emptyList(),
        pulseCueA: String = "",
        pulseCueB: String = ""
    ): List<Step> {
        val rampMs = if (totalMs >= 45_000L) 15_000L else totalMs / 3
        val segments = listOf(
            rampMs to rampRates[0],
            rampMs to rampRates[1],
            (totalMs - 2 * rampMs) to targetRate
        ).filter { it.first > 0 }
        return segments.mapIndexed { i, (millis, rate) ->
            Step(
                kind = StepKind.PULSE, millis = millis, phaseLabel = phaseLabel,
                cue = cue, subCue = subCue,
                voiceStart = if (i == 0) voiceStart else null,
                bellAtStart = i == 0,
                pulseRate = rate, fillFrom = 0.15f, fillTo = 0.15f,
                roundLabel = roundLabel,
                pulseCalls = pulseCalls, pulseCueA = pulseCueA, pulseCueB = pulseCueB
            )
        }
    }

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
        "kirtan_kriya" -> kirtanKriya(o)
        "ego_eradicator" -> egoEradicator(o)
        "laya_yoga" -> layaYoga(o)
        "chakra_anusandhana" -> chakraAnusandhana(o)
        "sushumna_darshan" -> sushumnaDarshan(o)
        "prana_ahuti" -> pranaAhuti(o)
        "swaroopa_darshan" -> swaroopaDarshan(o)
        "golden_egg_dhyana" -> goldenEgg(o)
        "utthan" -> utthan(o)
        "shambhavi" -> shambhavi(o)
        "trataka" -> trataka(o)
        "om_japa_chakras" -> omJapa(o)
        "vipareeta_karani" -> vipareetaKarani(o)
        "sitkari" -> sitkari(o)
        "meditation_basics" -> meditationBasics(o)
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
                millis = 1_250, phaseLabel = "Breathe in",
                cue = "Breathe in — stroke $n",
                subCue = "Through the nose · sit tall",
                voiceStart = "Stroke ${NUMBER_WORDS[n - 1]}",
                breathSound = if (n == 1) 1 else 0,
                fillFrom = (n - 1) / 8f * 0.95f, fillTo = n / 8f * 0.95f,
                segmentIndex = n - 1, segmentCount = 8, segmentInhale = true
            )
        }
        cycle += Step(
            millis = 6000, phaseLabel = "Breathe out",
            cue = "One long breath out", subCue = "Through the nose · sit tall",
            voiceStart = "One long breath out", breathSound = -1,
            fillFrom = 0.95f, fillTo = 0.03f,
            segmentIndex = 7, segmentCount = 8, segmentInhale = false
        )
        val post = listOf(
            Step(
                millis = 5000, phaseLabel = "Finish", cue = "Inhale — fill completely",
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
                millis = 6000, phaseLabel = "Relax", cue = "Exhale — relax completely",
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
                millis = 1500, phaseLabel = "Breathe in",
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
                millis = 1500, phaseLabel = "Breathe out",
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
                millis = 5500, phaseLabel = "Breathe in", cue = inCue,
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
                millis = 5500, phaseLabel = "Breathe out",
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
        // Gentler start (v0.8.2): 0.5 → 0.65 → 0.8 cycles/s; the
        // built-up tempo is the lineage ~8 chants per 10 seconds.
        val practice = pulseRampSteps(
            totalMs = limit, targetRate = 0.8f,
            rampRates = listOf(0.5f, 0.65f),
            phaseLabel = "Sat Kriya",
            subCue = "Eyes closed · focus at the brow point",
            pulseCalls = listOf("Sat", "Naam"),
            pulseCueA = "SAT — pull the navel in and up",
            pulseCueB = "NAAM — let the belly go"
        ).map { it.copy(fillFrom = 0.35f, fillTo = 0.35f, bellAtStart = false) }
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
            "Breathe in — long and deep", "Breathe out — let everything settle", 5, 6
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
            // Each round builds gently to the chosen pace (60% → 80% → full).
            steps += pulseRampSteps(
                totalMs = 60_000, targetRate = o.bofPace,
                rampRates = listOf(o.bofPace * 0.6f, o.bofPace * 0.8f),
                phaseLabel = "Breath of Fire",
                cue = "Equal in · equal out — powered from the navel",
                subCue = "Through the nose · no pauses · pace builds gently",
                voiceStart = "Round $round. Begin.",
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
        steps += settleBreath("Breathe in", "And out — finish", 5, 6)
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
                millis = 5000, phaseLabel = "Breathe in", cue = "Breathe in — long and deep",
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

    // ------------------------------------------------------------ v0.2.0 wave
    // Fifteen PUBLIC-DETAILED sessions (see Techniques.kbSource per id).
    // Patterns reuse the existing step vocabulary; new spoken cues are
    // listed in voice-cues-manifest.json (TTS fallback until rendered).

    /** Guided-to-silent fade levels (AdaptivePlan drives the choice). */
    enum class FadeLevel { FULL_GUIDED, GUIDED_START_END, MINIMAL_CUES, SILENT_WITH_BELLS }

    /**
     * Builds a plan and applies a guided-to-silent fade: the voice
     * accompanies every phase at FULL_GUIDED, only the opening and
     * closing at GUIDED_START_END, only phase changes at MINIMAL_CUES
     * (cycle voice removed), and nothing but bells at SILENT_WITH_BELLS.
     * Visual cues always remain, so the session stays followable.
     */
    fun buildWithFade(t: Technique, o: SessionOptions, fade: FadeLevel): Plan {
        val plan = build(t, o)
        if (fade == FadeLevel.FULL_GUIDED) return plan
        fun strip(steps: List<Step>, keepFirst: Boolean): List<Step> =
            steps.mapIndexed { i, s ->
                if (keepFirst && i == 0) s else s.copy(voiceStart = null, voiceMarks = emptyList(), pulseCalls = emptyList())
            }
        return when (fade) {
            FadeLevel.GUIDED_START_END -> Plan(
                strip(plan.preSteps, keepFirst = true), strip(plan.cycleSteps, keepFirst = true),
                plan.limitMs, plan.postSteps, plan.dynamicCycles, plan.totalMs
            )
            FadeLevel.MINIMAL_CUES -> Plan(
                strip(plan.preSteps, keepFirst = true), strip(plan.cycleSteps, keepFirst = false),
                plan.limitMs, strip(plan.postSteps, keepFirst = true), plan.dynamicCycles, plan.totalMs
            )
            FadeLevel.SILENT_WITH_BELLS -> Plan(
                strip(plan.preSteps, keepFirst = false), strip(plan.cycleSteps, keepFirst = false),
                plan.limitMs, strip(plan.postSteps, keepFirst = false), plan.dynamicCycles, plan.totalMs
            )
            FadeLevel.FULL_GUIDED -> plan
        }
    }

    private fun stillnessCycle(cue: String, sub: String, millis: Long = 60_000): List<Step> = listOf(
        Step(
            kind = StepKind.STILLNESS, millis = millis, phaseLabel = "Stillness",
            cue = cue, subCue = sub, fillFrom = 0.3f, fillTo = 0.3f
        )
    )

    private fun returnStep(): List<Step> = listOf(
        Step(
            millis = 10_000, phaseLabel = "Return",
            cue = "Slowly open your eyes", subCue = "Carry this stillness with you",
            voiceStart = "Slowly open your eyes. Carry this stillness with you.",
            bellAtStart = true, fillFrom = 0.3f, fillTo = 0.06f
        )
    )

    // ----------------------------------------------------------- Kirtan Kriya
    private fun kirtanKriya(o: SessionOptions): Plan {
        val limit = limitMs(o)
        val pre = listOf(
            Step(
                millis = 12_000, phaseLabel = "Begin",
                cue = "Wrists on knees — touch thumb to each fingertip in turn",
                subCue = "Saa index · Taa middle · Naa ring · Maa little finger",
                voiceStart = "Touch thumb to each fingertip in turn.",
                bellAtStart = true, fillFrom = 0.05f, fillTo = 0.3f
            )
        )
        fun voicePhase(label: String, cueText: String, voice: String?, marks: List<Pair<Long, String>>): Step =
            Step(
                kind = StepKind.MANTRA, millis = 12_000, phaseLabel = label,
                cue = cueText, subCue = "Energy enters at the crown, out through the brow",
                voiceStart = voice, voiceMarks = marks,
                mantraText = "SAA TAA NAA MAA", mantraSyllables = 4,
                fillFrom = 0.3f, fillTo = 0.5f
            )
        val syllables = listOf(0L to "Saa", 3000L to "Taa", 6000L to "Naa", 9000L to "Maa")
        val cycle = listOf(
            voicePhase("Aloud", "Saa Taa Naa Maa — chant aloud", "Chant aloud.", syllables),
            voicePhase("Whisper", "Saa Taa Naa Maa — whisper", "Whisper now.", syllables),
            voicePhase("Silent", "Saa Taa Naa Maa — vibrate silently", "Now vibrate silently.", emptyList()),
            voicePhase("Silent", "Saa Taa Naa Maa — vibrate silently", null, emptyList()),
            voicePhase("Whisper", "Saa Taa Naa Maa — whisper", "Whisper now.", syllables),
            voicePhase("Aloud", "Saa Taa Naa Maa — chant aloud", "Chant aloud.", syllables)
        )
        val post = listOf(
            Step(
                millis = 6_000, phaseLabel = "Finish", cue = "Inhale — stretch arms overhead, fingers spread",
                voiceStart = "Inhale deeply. Bring the thumb tips together.",
                breathSound = 1, fillFrom = 0.5f, fillTo = 0.92f
            ),
            Step(
                millis = 5_000, phaseLabel = "Finish", cue = "Exhale — release and relax",
                voiceStart = "Exhale. Relax completely.", breathSound = -1,
                fillFrom = 0.92f, fillTo = 0.05f
            )
        ) + returnStep()
        val total = pre.sumOf { it.millis } + limit + post.sumOf { it.millis }
        return Plan(pre, cycle, limit, post, totalMs = total)
    }

    // --------------------------------------------------------- Ego Eradicator
    private fun egoEradicator(o: SessionOptions): Plan {
        val steps = mutableListOf<Step>()
        steps += Step(
            millis = 10_000, phaseLabel = "Prepare",
            cue = "Arms at sixty degrees — thumbs toward each other",
            subCue = "Fingertips curled onto the finger pads · eyes at the brow point",
            voiceStart = "Arms at sixty degrees. Thumbs toward each other.",
            bellAtStart = true, fillFrom = 0.05f, fillTo = 0.3f
        )
        steps += Step(
            kind = StepKind.PULSE, millis = 30_000, phaseLabel = "Rehearsal",
            cue = "Rehearsal — slow: navel pulls in as you breathe out",
            subCue = "Through the nose · no pauses",
            voiceStart = "Rehearsal. Slow and gentle. The navel pulls in as you breathe out.",
            pulseRate = 0.5f, fillFrom = 0.15f, fillTo = 0.15f, roundLabel = "Rehearsal"
        )
        val rounds = when (o.scale) {
            SessionScale.SHORT -> 1
            SessionScale.STANDARD -> 2
            SessionScale.LONG -> 3
        }
        for (round in 1..rounds) {
            steps += pulseRampSteps(
                totalMs = 60_000, targetRate = o.bofPace,
                rampRates = listOf(o.bofPace * 0.6f, o.bofPace * 0.8f),
                phaseLabel = "Breath of Fire",
                cue = "Equal in · equal out — powered from the navel",
                subCue = "Arms at sixty degrees · pace builds gently · lower briefly if shoulders give sharp pain",
                voiceStart = "Round $round. Begin.",
                roundLabel = "Round $round of $rounds"
            )
            steps += Step(
                millis = 30_000, phaseLabel = "Rest", cue = "Rest — breathe normally",
                voiceStart = "Rest. Breathe normally.", breathSound = 1,
                fillFrom = 0.15f, fillTo = 0.4f, roundLabel = "Rest"
            )
        }
        steps += Step(
            millis = 6_000, phaseLabel = "Finish",
            cue = "Inhale — thumb tips together overhead, fingers spread",
            voiceStart = "Inhale deeply. Bring the thumb tips together.",
            breathSound = 1, fillFrom = 0.4f, fillTo = 0.92f
        )
        steps += Step(
            millis = 6_000, phaseLabel = "Finish", cue = "Exhale — sweep the arms down, sit tall",
            voiceStart = "Exhale. Release.", breathSound = -1,
            fillFrom = 0.92f, fillTo = 0.05f
        )
        steps += settleBreath("Long deep breathing — breathe in", "And out")
        return Plan(cycleSteps = steps, limitMs = null, totalMs = steps.sumOf { it.millis })
    }

    // ------------------------------------------------------------- Laya Yoga
    private fun layaYoga(o: SessionOptions): Plan {
        val limit = limitMs(o)
        val pre = listOf(
            Step(
                millis = 12_000, phaseLabel = "Begin",
                cue = "Palms together at your heart — chin level, spine tall",
                subCue = "A light neck lock only — never forced",
                voiceStart = "Palms together at your heart.",
                bellAtStart = true, fillFrom = 0.05f, fillTo = 0.3f
            )
        )
        val cycle = listOf(
            Step(
                kind = StepKind.MANTRA, millis = 6_000, phaseLabel = "Ek Ong Kaar",
                cue = "EK ONG KAAR — pull the navel in, lift the diaphragm",
                subCue = "The 'uh' is the diaphragm lifting — not a separate word",
                voiceStart = "Ek Ong Kaar", voiceMarks = listOf(3000L to "Pull the navel in lightly."),
                mantraText = "EK ONG KAAR", mantraSyllables = 3, fillFrom = 0.3f, fillTo = 0.45f
            ),
            Step(
                kind = StepKind.MANTRA, millis = 6_000, phaseLabel = "Saa Taa Naa Maa",
                cue = "SAA TAA NAA MAA — lift the diaphragm on the final sound",
                subCue = "Sound spirals up the spine, out the crown",
                voiceStart = "Saa Taa Naa Maa", voiceMarks = listOf(3000L to "Lift the diaphragm."),
                mantraText = "SAA TAA NAA MAA", mantraSyllables = 4, fillFrom = 0.45f, fillTo = 0.6f
            ),
            Step(
                kind = StepKind.MANTRA, millis = 6_000, phaseLabel = "Siree Whaa Hay Guroo",
                cue = "SIREE WHAA HAY GUROO — relax the navel",
                subCue = "Three and a half turns, base to crown",
                voiceStart = "Siree Whaa Hay Guroo", voiceMarks = listOf(3000L to "Relax the navel."),
                mantraText = "SIREE WHAA HAY GUROO", mantraSyllables = 4, fillFrom = 0.6f, fillTo = 0.35f
            )
        )
        val total = pre.sumOf { it.millis } + limit + 10_000L
        return Plan(pre, cycle, limit, returnStep(), totalMs = total)
    }

    // --------------------------------------------------- Chakra Anusandhana
    private val CENTRES_UP = listOf(
        "Mooladhara", "Swadhisthana", "Manipura", "Anahata", "Vishuddhi", "Ajna", "Bindu"
    )

    private fun chakraAnusandhana(o: SessionOptions): Plan {
        val limit = limitMs(o)
        val stepMs = when (o.scale) {
            SessionScale.SHORT -> 6_000L
            SessionScale.STANDARD -> 5_000L
            SessionScale.LONG -> 4_000L
        }
        val pre = listOf(
            Step(
                millis = 8_000, phaseLabel = "Begin",
                cue = "Awareness at mooladhara — the base of the spine",
                subCue = "Concentration is not forced — awareness keeps moving",
                voiceStart = "Awareness at mooladhara.",
                bellAtStart = true, fillFrom = 0.05f, fillTo = 0.15f
            ),
            Step(
                millis = 6_000, phaseLabel = "Ascent",
                cue = "Rise through the frontal passage, naming each centre",
                voiceStart = "Rise through the frontal passage.",
                fillFrom = 0.15f, fillTo = 0.25f
            )
        )
        val cycle = mutableListOf<Step>()
        CENTRES_UP.forEachIndexed { i, name ->
            cycle += Step(
                millis = stepMs, phaseLabel = "Ascent", cue = name,
                subCue = "Frontal passage — name and touch the point",
                voiceStart = name,
                fillFrom = 0.1f + i * 0.12f, fillTo = 0.22f + i * 0.12f,
                segmentIndex = i, segmentCount = 7, segmentInhale = true
            )
        }
        cycle += Step(
            millis = 6_000, phaseLabel = "Descent",
            cue = "Descend through the spinal passage, naming each centre",
            voiceStart = "Descend through the spinal passage.",
            fillFrom = 0.95f, fillTo = 0.85f
        )
        CENTRES_UP.asReversed().forEachIndexed { i, name ->
            cycle += Step(
                millis = stepMs, phaseLabel = "Descent", cue = name,
                subCue = "Spinal passage — name the centre",
                voiceStart = name,
                fillFrom = 0.95f - i * 0.12f, fillTo = 0.83f - i * 0.12f,
                segmentIndex = i, segmentCount = 7, segmentInhale = false
            )
        }
        val total = pre.sumOf { it.millis } + limit + 10_000L
        return Plan(pre, cycle, limit, returnStep(), totalMs = total)
    }

    // ----------------------------------------------------- visualisation base
    private fun visualisation(
        o: SessionOptions,
        opening: Step,
        sequence: List<Step>,
        stillCue: String,
        stillSub: String
    ): Plan {
        val limit = limitMs(o)
        val pre = listOf(opening) + sequence
        val cycle = stillnessCycle(stillCue, stillSub)
        val total = pre.sumOf { it.millis } + limit + 10_000L
        return Plan(pre, cycle, limit, returnStep(), totalMs = total)
    }

    private fun vizStep(millis: Long, cue: String, sub: String, voice: String, fill: Float) = Step(
        millis = millis, phaseLabel = "Visualise", cue = cue, subCue = sub,
        voiceStart = voice, fillFrom = fill, fillTo = fill + 0.08f
    )

    private fun sushumnaDarshan(o: SessionOptions): Plan = visualisation(
        o,
        opening = Step(
            millis = 10_000, phaseLabel = "Begin",
            cue = "Eyes closed — breathe normally; breath and awareness are unrelated",
            subCue = "Build each centre as if drawing with a pencil",
            voiceStart = "Watch the breath flow.", bellAtStart = true,
            fillFrom = 0.05f, fillTo = 0.15f
        ),
        sequence = listOf(
            vizStep(20_000, "Mooladhara — a square, a triangle, four petals", "Largest square · inverted triangle · circle", "See a square at the base of the spine.", 0.15f),
            vizStep(20_000, "Swadhisthana — a crescent circle, six petals", "Crescent moon inside the circle", "See a crescent moon.", 0.25f),
            vizStep(20_000, "Manipura — a fiery triangle, ten petals", "Ball of fire at the centre", "See a ball of fire at the navel.", 0.35f),
            vizStep(20_000, "Anahata — two interlaced triangles, twelve petals", "One triangle up, one down", "See two triangles interlaced at the heart.", 0.45f),
            vizStep(20_000, "Vishuddhi — a nectar drop, sixteen petals", "A smaller circle like a drop of nectar", "See a drop of nectar at the throat.", 0.55f),
            vizStep(20_000, "Ajna — Om in a circle, two great petals", "A large Om between the eyebrows", "See Om between the eyebrows.", 0.65f),
            vizStep(20_000, "Bindu — a crescent with a tiny circle", "Top-back of the head", "See a crescent moon.", 0.72f),
            vizStep(25_000, "Sahasrara — a thousand petals", "Circle · upward triangle · a thousand petals", "See a thousand petals at the crown.", 0.8f),
            vizStep(25_000, "See all the centres at one glance", "The whole spine, in proper places", "See all the centres at one glance.", 0.3f)
        ),
        stillCue = "Rest with the whole spine in view",
        stillSub = "If an image fades, rest at its place and let it return"
    )

    private fun pranaAhuti(o: SessionOptions): Plan = visualisation(
        o,
        opening = Step(
            millis = 10_000, phaseLabel = "Begin",
            cue = "Eyes closed — breathe normally, spine tall and soft",
            subCue = "The offering is received once, without grasping",
            voiceStart = "Rest in the stillness.", bellAtStart = true,
            fillFrom = 0.05f, fillTo = 0.15f
        ),
        sequence = listOf(
            vizStep(25_000, "Feel a hand resting on your head", "Soft touch — prana infusing body and mind", "Feel a hand resting on your head.", 0.8f),
            vizStep(40_000, "Let the current flow down the spine", "From sahasrara through the spinal passage", "Let the current flow down the spine.", 0.6f),
            vizStep(40_000, "Down to mooladhara — then rest", "Coolness, warmth, or light — whatever comes, receive it", "Let the current flow down the spine.", 0.3f)
        ),
        stillCue = "Rest — the offering received",
        stillSub = "Do not wait to experience it a second time"
    )

    private fun swaroopaDarshan(o: SessionOptions): Plan = visualisation(
        o,
        opening = Step(
            millis = 10_000, phaseLabel = "Begin",
            cue = "Sit so still that stillness itself becomes the object",
            subCue = "Adjust once now — then let the body be",
            voiceStart = "Rest in the stillness.", bellAtStart = true,
            fillFrom = 0.05f, fillTo = 0.15f
        ),
        sequence = listOf(
            vizStep(40_000, "The body is steady, like a rock", "Completely motionless — be sure of the steadiness", "The body is steady, like a rock.", 0.2f),
            vizStep(40_000, "Watch the breath flow", "The body stays steady; awareness rests on the breath", "Watch the breath flow.", 0.3f)
        ),
        stillCue = "Body steady — breath flowing",
        stillSub = "If discomfort becomes pain, move gently and re-settle"
    )

    private fun goldenEgg(o: SessionOptions): Plan = visualisation(
        o,
        opening = Step(
            millis = 10_000, phaseLabel = "Begin",
            cue = "Eyes closed — let the image arise, do not force it",
            subCue = "A point of light is enough to begin",
            voiceStart = "Rest in the stillness.", bellAtStart = true,
            fillFrom = 0.05f, fillTo = 0.15f
        ),
        sequence = listOf(
            vizStep(40_000, "See a point of light", "Your astral body as a single point of light", "See a point of light.", 0.3f),
            vizStep(40_000, "The light becomes a golden egg", "Luminous, glowing — yet giving off no rays", "The light becomes a golden egg.", 0.45f),
            vizStep(50_000, "The egg expands into light", "Taking your own shape, made of glowing light", "The egg expands into light.", 0.6f)
        ),
        stillCue = "Rest in this meditation",
        stillSub = "The series ends here — remain"
    )

    private fun utthan(o: SessionOptions): Plan = visualisation(
        o,
        opening = Step(
            millis = 10_000, phaseLabel = "Begin",
            cue = "Eyes closed — breathing normal, unrelated to the image",
            subCue = "Visualisation, not force",
            voiceStart = "Awareness at mooladhara.", bellAtStart = true,
            fillFrom = 0.05f, fillTo = 0.15f
        ),
        sequence = listOf(
            vizStep(40_000, "See the coiled snake at the base", "A red snake circling a dark shivalingam", "See the coiled snake at the base.", 0.2f),
            vizStep(50_000, "The snake tries to rise", "Head and body rise, and fall back — tail fixed at the base", "The snake tries to rise.", 0.35f)
        ),
        stillCue = "Rest at the base",
        stillSub = "If the imagery feels intense, open the eyes and breathe slowly"
    )

    // --------------------------------------------------------------- gaze pair
    private fun shambhavi(o: SessionOptions): Plan {
        val limit = limitMs(o)
        val gazeMs = when (o.scale) {
            SessionScale.SHORT -> 45_000L
            SessionScale.STANDARD -> 75_000L
            SessionScale.LONG -> 105_000L
        }
        val pre = listOf(
            Step(
                millis = 10_000, phaseLabel = "Begin",
                cue = "Sit tall — eyes open, gaze soft",
                subCue = "The attention matters, not the eye position",
                voiceStart = "Rest your gaze between the eyebrows.",
                bellAtStart = true, fillFrom = 0.05f, fillTo = 0.25f
            )
        )
        val cycle = listOf(
            Step(
                kind = StepKind.STILLNESS, millis = gazeMs, phaseLabel = "Gaze",
                cue = "Rest your gaze between the eyebrows",
                subCue = "Eyes softly seeing outward · attention within",
                voiceStart = "Rest your gaze between the eyebrows.",
                fillFrom = 0.3f, fillTo = 0.3f
            ),
            Step(
                kind = StepKind.STILLNESS, millis = 20_000, phaseLabel = "Rest",
                cue = "Blink softly — rest your eyes",
                subCue = "Close the eyes if they wish",
                voiceStart = "Blink softly. Rest your eyes.",
                fillFrom = 0.3f, fillTo = 0.25f
            )
        )
        val total = pre.sumOf { it.millis } + limit + 10_000L
        return Plan(pre, cycle, limit, returnStep(), totalMs = total)
    }

    private fun trataka(o: SessionOptions): Plan {
        val rounds = when (o.scale) {
            SessionScale.SHORT -> 2
            SessionScale.STANDARD -> 3
            SessionScale.LONG -> 5
        }
        val steps = mutableListOf<Step>()
        steps += Step(
            millis = 12_000, phaseLabel = "Begin",
            cue = "Choose one small point at eye level",
            subCue = "A dot on the wall is perfect · no flame is required",
            voiceStart = "Gaze softly at one point.",
            bellAtStart = true, fillFrom = 0.05f, fillTo = 0.25f
        )
        for (round in 1..rounds) {
            steps += Step(
                kind = StepKind.STILLNESS, millis = 45_000, phaseLabel = "Gaze",
                cue = "Gaze softly at one point",
                subCue = "Blink whenever you must — steadiness is the goal",
                voiceStart = "Gaze softly at one point.",
                fillFrom = 0.3f, fillTo = 0.3f, roundLabel = "Round $round of $rounds"
            )
            steps += Step(
                kind = StepKind.STILLNESS, millis = 30_000, phaseLabel = "Rest",
                cue = "Let the eyes rest",
                subCue = "Close the eyes · palms over them if you wish",
                voiceStart = "Let the eyes rest.",
                fillFrom = 0.3f, fillTo = 0.2f, roundLabel = "Rest"
            )
        }
        steps += returnStep()
        return Plan(cycleSteps = steps, limitMs = null, totalMs = steps.sumOf { it.millis })
    }

    // ---------------------------------------------------------- Om Japa (Lahiri)
    private fun omJapa(o: SessionOptions): Plan {
        val limit = limitMs(o)
        val pre = listOf(
            Step(
                millis = 10_000, phaseLabel = "Begin",
                cue = "Awareness at mooladhara — the breath stays natural",
                subCue = "Mental Om at each centre · correctness of focus, never force",
                voiceStart = "Awareness at mooladhara.",
                bellAtStart = true, fillFrom = 0.05f, fillTo = 0.15f
            )
        )
        val cycle = mutableListOf<Step>()
        (CENTRES_UP + "Sahasrara").forEachIndexed { i, name ->
            cycle += Step(
                kind = StepKind.MANTRA, millis = 10_000, phaseLabel = "Om Japa",
                cue = "Om — $name",
                subCue = "Repeat Om mentally at the centre",
                voiceStart = "Om", voiceMarks = listOf(5000L to "Om"),
                mantraText = "OM", mantraSyllables = 1,
                fillFrom = 0.1f + i * 0.11f, fillTo = 0.2f + i * 0.11f,
                segmentIndex = i, segmentCount = 8, segmentInhale = true
            )
        }
        val post = listOf(
            Step(
                kind = StepKind.STILLNESS, millis = 120_000, phaseLabel = "Paravastha",
                cue = "Rest in the stillness after practice",
                subCue = "Remain — the sources suggest ten to twenty minutes",
                voiceStart = "Rest in the stillness.", bellAtStart = true,
                fillFrom = 0.3f, fillTo = 0.3f, skippable = true
            )
        ) + returnStep()
        val total = pre.sumOf { it.millis } + limit + post.sumOf { it.millis }
        return Plan(pre, cycle, limit, post, totalMs = total)
    }

    // ------------------------------------------------------- Vipareeta Karani
    private fun vipareetaKarani(o: SessionOptions): Plan {
        val limit = limitMs(o)
        val pre = listOf(
            Step(
                millis = 15_000, phaseLabel = "Prepare",
                cue = "Lie back — legs raised and supported",
                subCue = "Wall or cushions · neck free · chin never presses the chest",
                voiceStart = "Lie back. Legs raised and supported.",
                bellAtStart = true, fillFrom = 0.05f, fillTo = 0.25f
            )
        )
        val cycle = listOf(
            Step(
                millis = 5000, phaseLabel = "Breathe in",
                cue = "Breathe in — feel the current rise to the throat",
                subCue = "From manipura to vishuddhi · no hold",
                voiceStart = "Breathe in.", breathSound = 1,
                fillFrom = 0.3f, fillTo = 0.8f, ombPhase = 0
            ),
            Step(
                millis = 6000, phaseLabel = "Breathe out",
                cue = "Breathe out — as comfortably as you wish",
                subCue = "No fixed passage on the exhale",
                voiceStart = "Breathe out.", breathSound = -1,
                fillFrom = 0.8f, fillTo = 0.3f, ombPhase = 2
            )
        )
        val post = listOf(
            Step(
                millis = 10_000, phaseLabel = "Return",
                cue = "Come down slowly — rest on your back",
                voiceStart = "Come down slowly. Rest.",
                bellAtStart = true, fillFrom = 0.3f, fillTo = 0.06f
            ),
            Step(
                kind = StepKind.REST, millis = 60_000, phaseLabel = "Rest",
                cue = "Rest — let the circulation settle",
                voiceStart = "Rest. Breathe normally.",
                fillFrom = 0.06f, fillTo = 0.06f, skippable = true
            )
        )
        val total = pre.sumOf { it.millis } + limit + post.sumOf { it.millis }
        return Plan(pre, cycle, limit, post, totalMs = total)
    }

    // ---------------------------------------------------------------- Sitkari
    private fun sitkari(o: SessionOptions): Plan {
        val count = when (o.scale) {
            SessionScale.SHORT -> 13
            SessionScale.STANDARD -> 26
            SessionScale.LONG -> 52
        }
        val steps = mutableListOf<Step>()
        for (i in 1..count) {
            steps += Step(
                millis = 5500, phaseLabel = "Breathe in",
                cue = "Sip the air in through your teeth",
                subCue = "Feel the coolness · go slowly",
                voiceStart = when {
                    i <= 3 -> "Sip the air in through your teeth"
                    else -> "Breath ${NUMBER_WORDS.getOrElse(i - 1) { i.toString() }}"
                },
                breathSound = 1, fillFrom = 0.03f, fillTo = 0.97f,
                countValue = i, countTotal = count
            )
            steps += Step(
                millis = 5500, phaseLabel = "Breathe out",
                cue = "Close your mouth — out through the nose",
                subCue = "Feel the coolness · go slowly",
                voiceStart = if (i <= 3) "Close your mouth. Out through the nose." else null,
                breathSound = -1, fillFrom = 0.97f, fillTo = 0.03f,
                countValue = i, countTotal = count
            )
        }
        steps += Step(
            kind = StepKind.STILLNESS, millis = 60_000, phaseLabel = "Rest",
            cue = "Sit quietly — feel the coolness",
            voiceStart = "Now sit quietly. Feel the coolness.",
            fillFrom = 0.1f, fillTo = 0.1f, skippable = true
        )
        return Plan(cycleSteps = steps, limitMs = null, totalMs = steps.sumOf { it.millis })
    }

    // ------------------------------------------------------- Meditation Basics
    private fun meditationBasics(o: SessionOptions): Plan {
        val limit = limitMs(o)
        val pre = mutableListOf<Step>()
        pre += Step(
            millis = 12_000, phaseLabel = "Pray",
            cue = "Offer a prayer from the heart",
            subCue = "Ask blessings on this meditation",
            voiceStart = "Offer a prayer from the heart.",
            bellAtStart = true, fillFrom = 0.05f, fillTo = 0.2f
        )
        repeat(3) {
            pre += Step(
                millis = 5_000, phaseLabel = "Release tension",
                cue = "Inhale — tense the whole body, clench the fists",
                subCue = "Tense only as much as is comfortable",
                voiceStart = "Tense the whole body.", breathSound = 1,
                fillFrom = 0.2f, fillTo = 0.85f
            )
            pre += Step(
                millis = 6_000, phaseLabel = "Release tension",
                cue = "Relax everything at once — let the breath go",
                voiceStart = "Relax everything at once.", breathSound = -1,
                fillFrom = 0.85f, fillTo = 0.05f
            )
        }
        pre += Step(
            millis = 8_000, phaseLabel = "Settle",
            cue = "Watch the natural breath — attention between the eyebrows",
            subCue = "Do not control the breath — just watch it",
            voiceStart = "Watch the natural breath.",
            fillFrom = 0.1f, fillTo = 0.25f
        )
        val cycle = listOf(
            Step(
                millis = 5000, phaseLabel = "Breathe in", cue = "The breath flows in",
                subCue = "Watch it — do not control it",
                voiceStart = "Breathe in.", breathSound = 1,
                fillFrom = 0.05f, fillTo = 0.8f, segmentInhale = true
            ),
            Step(
                millis = 6000, phaseLabel = "Breathe out", cue = "The breath flows out",
                subCue = "Watch it — do not control it",
                voiceStart = "Breathe out.", breathSound = -1,
                fillFrom = 0.8f, fillTo = 0.05f, segmentInhale = false
            )
        )
        val post = listOf(
            Step(
                kind = StepKind.STILLNESS, millis = 120_000, phaseLabel = "Stillness",
                cue = "Sit in the stillness",
                voiceStart = "Rest in the stillness.", bellAtStart = true,
                fillFrom = 0.05f, fillTo = 0.05f, skippable = true
            )
        ) + returnStep()
        val total = pre.sumOf { it.millis } + limit + post.sumOf { it.millis }
        return Plan(pre, cycle, limit, post, totalMs = total)
    }
}
