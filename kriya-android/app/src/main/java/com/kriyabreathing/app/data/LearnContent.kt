package com.kriyabreathing.app.data

/**
 * Learn curriculum content (content only; UI reads this).
 *
 * Stage 1 "Foundations" is free and fully written from the Kriya
 * Knowledge Base in our own words; tradition claims are labelled as
 * claims. Stages 2-4 are Premium placeholders: titles only, lessons
 * not yet written. Initiation-only techniques stay info-only at every
 * tier (see Techniques.infoEntries).
 */
data class Lesson(
    val id: String,
    val title: String,
    val minutes: Int,
    val read: String,
    val practiseTechniqueId: String?,
    val practiseNote: String,
    val reflectPrompt: String,
    val talkId: String? = null
)

data class LearnStage(
    val id: String,
    val title: String,
    val subtitle: String,
    val premium: Boolean,
    val lessons: List<Lesson>,
    val lockedTitles: List<String> = emptyList()
)

object LearnContent {

    val stages: List<LearnStage> = listOf(
        LearnStage(
            id = "stage-1-foundations",
            title = "Foundations",
            subtitle = "Begin where every Kriya begins: the breath, the spine, and a steady seat.",
            premium = false,
            lessons = listOf(
                Lesson(
                    id = "foundations-1-what-kriya-is",
                    title = "What Kriya Is — Action with Awareness",
                    minutes = 7,
                    read = """
            Kriya is a Sanskrit word built on the root kri, to do or to act. The same root gives us karma, action and its consequence. That simple origin already tells you something important: Kriya is not first of all a belief. It is something you do — deliberately, carefully, and with your whole attention.

            Paramahansa Yogananda, whose books brought this path to much of the modern world, described Kriya Yoga as union with the Infinite through a certain action or rite. Read that slowly. Union is the goal; action is the doorway. You do not wait for stillness to arrive and then begin. You act in a way that makes stillness possible.

            Long before modern breath practices, the sage Patanjali gave Kriya Yoga a definition that still steadies everything in this app. In his Yoga Sutras, Kriya Yoga is three things woven together: tapas, willing discipline; svadhyaya, honest study of yourself and of wisdom; and ishvara-pranidhana, surrender — offering your efforts to the Divine instead of clutching at results. Its purpose, he says, is to weaken the habits that cloud the mind and to prepare you for meditation.

            This gives us a useful test. A person who works with discipline, studies herself honestly, and acts without grasping is practising Kriya Yoga in Patanjali's sense, even before any special technique. And a person who moves breath mechanically while the mind schemes and strains is mostly doing exercise. The technique matters, but the spirit inside it matters more.

            Across the schools, one thread is shared: a kriya is action performed with sustained awareness. The doer watches the action from within. In breath practice, that means attention travels with the breath — stroke by stroke, pause by pause — instead of wandering off while the lungs do the work. Awareness riding on action is what turns movement into yoga.

            The word also has a narrower, more specific meaning. In the lineage of Babaji and Lahiri Mahasaya, Kriya Yoga names an initiated spinal practice, given personally by a teacher. The tradition teaches that it is ancient; historians describe its modern form as a nineteenth-century revival of older streams. This app honours both ways of speaking by labelling which is which. The practices guided here prepare and instruct; they are not the initiated Kriya, and they will never pretend to be.

            Begin simply. Today, choose one ordinary action — washing a dish, walking a road, finishing a task — and do it as Patanjali's Kriya: with full effort, with honest self-observation, and with the result released. Then sit for the Eight Stroke Breath and notice how counting each stroke keeps awareness inside the action. That noticing is the seed of everything that follows.
            """.trimIndent(),
                    practiseTechniqueId = "eight_stroke",
                    practiseNote = """
            Practise the Eight Stroke Breath for 3 minutes. Let the counting do its quiet work: each stroke is a small act, and your attention stays inside the act.
            """.trimIndent(),
                    reflectPrompt = """
            Where in your day do you act on autopilot? Choose one ordinary action tomorrow and do it with full effort, honest self-observation, and the result released. What changed?
            """.trimIndent(),
                    talkId = "what-is-kriya"
                ),
                Lesson(
                    id = "foundations-2-spine-and-breath",
                    title = "The Spine and the Breath — Prana in the Tradition's Picture",
                    minutes = 7,
                    read = """
            The spine is the quiet column at the centre of your back, and in every Kriya tradition it is also the centre of the map. Not the heart, not the belly — the spine.The traditions speak of prana, usually translated as life force or vital energy. In the old Upanishads, prana is the very principle of life, that by which all the body's functions function. That is a teaching of the tradition — a way of picturing aliveness — presented here as such, not as a finding of anatomy.

            The one life current is said to do five kinds of work, called the five vayus, or winds. Prana in the chest governs intake; apana below the navel governs outflow; samana at the navel digests and balances; udana in the throat governs speech; vyana pervades the whole body, coordinating every limb. Receive this as the tradition's map of experience, drawn by practitioners over centuries.

            In everyday teaching, prana often simply means the breath. The traditions held that the breath is the graspable handle on the subtle current: govern the breath deliberately, and by degrees the mind that rides on it grows governable too. The Hatha Yoga Pradipika states it plainly: when the breath moves, the mind moves; when the breath is still, the mind is still.You can test the handle yourself. In fear, your breath is shallow and quick. In deep peace, it slows almost to vanishing. Modern research confirms this much: slow, deliberate breathing settles stress and quiets the nerves. We say it carefully: the effects of breath are evidenced; the energy itself remains a teaching of the tradition.

            Kriya concerns itself above all with two currents: prana, drawing upward and inward toward light, and apana, drawing downward and outward into the senses. The classical picture is of the self tossed between them, like a ball struck alternately by two hands. Yoga, in one of its oldest definitions, is the ending of that tug-of-war — the union of prana and apana — after which, the tradition teaches, the combined current enters the central channel of the spine and meditation proper begins.

            That central channel is called sushumna, flanked in the tradition's picture by ida on the left, lunar and cooling, and pingala on the right, solar and heating. You can observe one small piece of this map: through the day, one nostril flows more freely, then the other. The yogis read that alternation as the sign of a mind still swinging between opposites, and teach that when both flow evenly, the mind turns within. For practice, sit with the spine erect and free, breathe slowly without force, and let attention rest along the spine as you sit for Hong-Sau.
            """.trimIndent(),
                    practiseTechniqueId = "hong_sau",
                    practiseNote = """
            Sit for Hong-Sau with the spine erect and free. Let attention rest along the spine, rising softly toward the point between the eyebrows as you inhale, settling as you exhale. Do not strain after sensations.
            """.trimIndent(),
                    reflectPrompt = """
            Check your nostrils a few times today: which flows more freely? Note it without judging it. What does your breath do when you are anxious, and what does it do when you are at peace?
            """.trimIndent(),
                    talkId = "prana-and-the-spine"
                ),
                Lesson(
                    id = "foundations-3-sitting-well",
                    title = "Sitting Well — Posture, Spine, Hands, and the No-Hold Kindness",
                    minutes = 7,
                    read = """
            Every practice in this app begins the same way: by sitting well. A stable, comfortable seat lets the body grow quiet so the mind can follow. The tradition's guidance, published openly for beginners, is simple and kind.Sit on a straight, armless chair with your feet flat on the floor, or cross-legged on a cushion if your legs are supple. Let the spine be erect, the abdomen drawn slightly in, the chest open, the shoulders back, and the chin parallel to the ground. Rest your hands palms-up on your legs, where the thighs meet the abdomen. The body should feel stable yet relaxed — able to remain still without fighting itself.

            Before you begin, cast off the day's tension. Inhale while tensing the whole body and clenching the fists, then relax everything at once and let the breath go. Repeat two or three times. Then let the eyes close, or half-close, and allow the gaze to rest upward toward the point between the eyebrows — the centre the tradition calls the spiritual eye. Never cross the eyes and never strain them. What matters is fixing your whole attention there, not forcing your eyes anywhere.

            Choose a quiet place where you will be undisturbed, and never practise eyes-closed meditation while driving. Common-sense adjustments are always allowed: a cushion under the knees, a chair instead of the floor, a shorter sit on a difficult day. Strive toward the ideal posture, but never punish the body into it. Pain is information, not devotion.

            Now the most important kindness in this app: the no-hold rule. Some traditional preparations include holding the breath. A hold is always optional here. If you are pregnant, if your blood pressure is uncontrolled, if you have a heart condition or a history of fainting, skip holds entirely and breathe comfortably — or check with your doctor first. If you feel dizzy or unwell, return to your normal breath and rest. The tradition itself says do not strain; this app takes that instruction seriously, every time.

            With the seat settled, try the cooling breath, Sitali. Curl your tongue into a tube, protruding slightly from the lips, and sip the air in gently through the curl. Close the mouth and breathe out through the nose. If you cannot curl your tongue, use Sitkari instead: sip through gently clenched teeth. Keep the pace natural and unforced, and count 26 breaths to begin. The tradition claims this breath cools the body and calms anger; receive that as the tradition's claim, and notice for yourself what a slow, cool inhale does to a heated mind.

            Sit well, breathe gently, hold nothing by force. Most days, that is exactly the practice we need.
            """.trimIndent(),
                    practiseTechniqueId = "sitali",
                    practiseNote = """
            Practise Sitali for 26 gentle breaths. Settle your posture first: spine tall, shoulders back, hands resting palms-up. Keep every inhale soft — never gasp through the curled tongue.
            """.trimIndent(),
                    reflectPrompt = """
            How does your body usually sit when you meditate — and what small adjustment made today easier? Where do you tend to force, in posture or in life, when a gentler way is available?
            """.trimIndent(),
                    talkId = null
                ),
                Lesson(
                    id = "foundations-4-watching-the-breath",
                    title = "Watching the Breath — Hong-Sau and Concentration",
                    minutes = 8,
                    read = """
            Of all the practices in this app, Hong-Sau is the gentlest — and, the tradition teaches, among the most powerful. It is the concentration technique of the Yogananda path, taught openly in full by teachers of that lineage, and its whole method can be said in one sentence: do not control the breath at all.

            Sit erect, spine straight, body deeply relaxed, eyes closed or gaze resting softly toward the point between the eyebrows. First, exhale slowly and deliberately. Then simply watch. When the breath flows in of its own accord, follow it mentally with the sound Hong, imagining that the breath itself is making the sound. When the breath flows out, follow it with Sau, pronounced to rhyme with saw. Chant only mentally: no movement of tongue or lips, no tension in jaw or throat. The lineage explains the words from an old Sanskrit saying, rendered as I am He, I am Spirit — receive that as the tradition's own explanation of its mantra.

            If the breathing stops naturally, accept the pause calmly and rest in it until the breath flows again of its own accord. Do not prolong a breathless pause by an act of will. This is the heart of the technique: the breath leads, and you follow. An optional aid, published by the lineage's teachers, is to bring the forefinger of the right hand toward the palm as the breath flows in, and away as it flows out, helping the mind tell inhale from exhale. Use it if it helps; leave it if it does not.

            Attention will deepen in stages, and the teachers describe them so you can recognise where you are. At first, awareness may rest on the physical movement — ribs, diaphragm, navel. Then it settles on the breath itself, where it enters the nostrils, and gradually higher, toward the point between the eyebrows. In time, the pauses grow longer and sweeter, and you feel less identified with the body's need for air and more with the stillness the breath moves through. Do not hurry these stages. They ripen; they are not achieved.

            Practise for at least ten minutes to begin with; the longer the practice, the teachers say, the better. Sit very still. When the mind wanders — and it will — return it to the breath without scolding, the way you would guide a child back by the hand. In this app, the session first learns your own rhythm from three taps, then keeps you company at your pace. The app follows your breath, never the reverse. That is Hong-Sau's first lesson, and it is also its last: concentration is not force. It is faithful, gentle returning.
            """.trimIndent(),
                    practiseTechniqueId = "hong_sau",
                    practiseNote = """
            Practise Hong-Sau for at least 10 minutes. Do not control the breath at all: the app first learns your own rhythm, then simply keeps you company at your pace.
            """.trimIndent(),
                    reflectPrompt = """
            What did you notice in the pauses between breaths? When your mind wandered, what brought it back — and can you thank that moment instead of scolding it?
            """.trimIndent(),
                    talkId = null
                ),
                Lesson(
                    id = "foundations-5-the-lineage",
                    title = "The Lineage — Babaji to Yogananda, as the Tradition Tells It",
                    minutes = 8,
                    read = """
            Every path has a story of how it reached us, and Kriya's story begins in the high Himalayas with a master almost nothing is historically known about. He is called Mahavatar Babaji — Babaji is a title of love, revered father, not a family name. There are no historical records of him outside the lineage's own testimony, chiefly Yogananda's Autobiography of a Yogi. Receive what follows, then, as the tradition's sacred account: the living memory of a line of masters, offered as testimony rather than laboratory fact.

            In that account, Babaji's mission was to preserve the ancient science of Kriya through the dark ages and give it again to the modern world. In the autumn of 1861, near Ranikhet, he initiated a government accountant named Shyama Charan Lahiri — Lahiri Mahasaya — into Kriya Yoga, and charged him to teach it openly. Mark the choice: the highest yoga was given not to a renunciate in a cave, but to a married householder.

            The current flowed on. At the Kumbha Mela of 1894, Babaji met Lahiri's disciple Swami Sri Yukteswar and commissioned him to write a book showing the deep harmony of the Hindu and Christian scriptures; that book became The Holy Science. He also promised to send Yukteswar a disciple for the West. That disciple was Yogananda. In July 1920, as the young monk prayed in Calcutta before sailing to America, Babaji is said to have come to him: follow the behest of your guru and go to America. Fear not; you shall be protected. Yogananda carried Kriya to the West and set out the path in home-study Lessons that prepare students, over months, for initiation.

            If you ask what Babaji is like, the accounts answer with humility. Lahiri once found the supreme master kneeling before a wandering sadhu, washing the man's feet and about to clean his cooking pots — learning, Babaji smiled, the greatest of virtues: humility. The tradition holds that he remains, having promised to guard and guide all sincere Kriya Yogis, and Lahiri left a simple key: whenever anyone utters with reverence the name of Babaji, that devotee attracts an instant spiritual blessing. These are the tradition's claims; historians trace the modern movement to this nineteenth-century revival. Both ways of knowing can be honoured, if we say which one we are using.

            Why does the lineage matter to a beginner with an app? Because it explains the shape of everything here: why preparation comes before initiation, why the householder's life is honoured rather than escaped, and why certain techniques are given by a teacher instead of printed. You are invited to know whose house you have entered, and to practise with the reverence that knowledge brings.
            """.trimIndent(),
                    practiseTechniqueId = null,
                    practiseNote = """
            No guided practice with this lesson. Sit quietly for a few minutes after reading, spine erect, and let the story settle. If you wish, open the talk below and listen with your eyes closed.
            """.trimIndent(),
                    reflectPrompt = """
            Which moment in this story speaks most directly to your own life — the householder chosen, the Master washing feet, or the words Fear not? Sit with that moment before you write.
            """.trimIndent(),
                    talkId = "the-master-who-watches-over-kriya"
                ),
                Lesson(
                    id = "foundations-6-householder",
                    title = "Kriya for the Householder — Practice Inside a Working Life",
                    minutes = 7,
                    read = """
            It is easy to imagine that real practice belongs to someone else: a monk in a cave, a person whose life is quieter than yours. The Kriya tradition disagrees, and it disagrees from its very first modern chapter. When Babaji gave Kriya again to the world, he gave it to Lahiri Mahasaya — a married man with children, a government post, and a household to run — and charged him to teach it openly to people exactly like himself.

            The reasoning, as the lineage tells it, is tender and practical. The millions bound by family ties and heavy duties would take heart from one like themselves. The yogi who faithfully discharges his responsibilities, without personal motive or attachment, treads the sure path. Your duties are not the obstacle to the path. Done in the right spirit, they are the path's very material: discipline in keeping your word, self-study in watching your reactions, surrender in releasing outcomes you cannot control.

            The Gita's promise, which Babaji asked Lahiri to pass on, belongs to the householder above all: even a little practice of this dharma protects one from great fear. A little practice. Not a perfect practice, not a heroic practice. The tradition's own measure for a working life is sincerity and steadiness, not volume. Five honest minutes daily will do more for you than an ambitious hour attempted twice a month and abandoned in guilt.

            So build small and build kindly. Anchor your sit to something that already happens: after waking, before the phone; at midday, before lunch; at night, after the house quiets. Keep the same place and cushion if you can, so the body learns the signal. Judge your steadiness the forgiving way — by your average across the week, not by an unbroken streak. A missed day is weather, not failure. Begin again the next morning without rehearsing your disappointment.

            And for the moments when life knocks you off centre mid-day — a comment that lands wrong, an old thought surfacing from nowhere — this app offers Come Back to Yourself: hands resting at the heart, four slow breaths a minute, inhale five seconds, hold five, exhale five. It is taught as an in-the-moment recentering, not a performance. Start with a few rounds and add more day by day. If you feel dizzy, return to your normal breath; if you are pregnant or have a heart or blood-pressure condition, skip the hold and use the no-hold version, five in and five out.Your family, your work, your obligations — bring them with you. Kriya was given to a householder so that householders would know: the door was never closed to you.
            """.trimIndent(),
                    practiseTechniqueId = "come_back",
                    practiseNote = """
            Practise Come Back to Yourself for 3 minutes: sit tall, hands at the heart, inhale 5, hold 5, exhale 5. If you are pregnant or have a heart or blood-pressure condition, use the no-hold version, 5 in and 5 out.
            """.trimIndent(),
                    reflectPrompt = """
            Where could a small, honest practice live inside your real day — morning, midday, or night? Name the moment, and what you will gently set aside to protect it.
            """.trimIndent(),
                    talkId = null
                ),
                Lesson(
                    id = "foundations-7-given-by-a-teacher",
                    title = "What Is Given by a Teacher — Honouring Initiation-Only Techniques",
                    minutes = 6,
                    read = """
            Some doors in this app open onto a guided session. Others open onto a short, honest page that says: this is learned from a teacher. This lesson explains why, so that the boundary feels like what it is — respect, not a sales trick.Five practices of the Yogananda path are presented here as information only: the Aum Technique, listening for the inner Aum sound; Kriya Pranayama, the central spinal practice of the path; Mahamudra, a posture-and-bandha practice taught inside the preparation; Navi Kriya, a navel-centre practice of the initiation; and Jyoti Mudra, sealing the senses to perceive inner light. For each, the app tells you what it is, why it is not guided here, and how it is properly learned. Nothing is teased and nothing is hidden behind a paywall: premium or not, these remain info-only for everyone.

            The reason is the tradition's own rule, stated in its published sources. Kriya Pranayama is given at initiation, to students who have completed a preliminary period of study and practice — about eight months of Lessons study, by the Yogoda Satsanga Society's account — and then applied. The Aum Technique is a telling case: Ananda, the most open publisher in this lineage, explicitly declines to print the how-to, saying it is best learned from a qualified instructor in person. If the lineage's own teachers will not publish the steps, this app will not invent them. Leaked third-party manuals exist online; they were deliberately not used here, and they will never become app content.

            There are practical reasons beneath the reverence. Some of these practices involve pressure at the eyes or breath retention, and deserve a teacher's eye on the student. Some are described by secondary sources with conflicting counts, so guiding them would mean teaching an initiation technique from contested numbers. And all of them belong to a transmission: heart to heart, as they were given to Lahiri Mahasaya. Kriya, the teachers say, is transmitted, not assembled. An app can prepare you, inform you, and keep you company in the practices that are openly published. It cannot initiate you, and honesty about that limit is part of the teaching.

            If this path calls to you, the road is clear and unhurried: study through the SRF/YSS Lessons, or Ananda's Kriya preparation courses, establish the preparatory techniques with a teacher's guidance, and in time apply for initiation. Meanwhile, let the info entries do their quiet work. Read them slowly. Let them teach you the shape of the whole path — energisation, concentration, meditation, and at last the initiated Kriya — so that when you practise Hong-Sau or sit in silence, you know where you stand, and what the road ahead actually looks like.
            """.trimIndent(),
                    practiseTechniqueId = null,
                    practiseNote = """
            No guided practice with this lesson. Instead, open the info entries for the Aum Technique, Kriya Pranayama, Mahamudra, Navi Kriya, and Jyoti Mudra in the Practice section, and read what each one is and how it is learned.
            """.trimIndent(),
                    reflectPrompt = """
            What is your honest response to a teaching that cannot be downloaded — impatience, relief, reverence? What would learning from a teacher, slowly and in person, ask of you?
            """.trimIndent(),
                    talkId = null
                ),
            )
        ),
        LearnStage(
            id = "stage-2-core-breath-kriyas",
            title = "Core Breath Kriyas",
            subtitle = "The breath practices in depth — ratios, fire, cooling, and the essential Sat Kriya.",
            premium = true,
            lessons = emptyList(),
            lockedTitles = listOf(
                "Eight Stroke Breath — Mastery of the Segmented Inhale",
                "Segmented Breath Ratios — 4:4, 8:8, and 4:8",
                "Breath of Fire — Safely, From the Navel",
                "Sat Kriya Foundations — The Essential Practice",
                "One-Minute Breath — Building Through the Levels",
                "Cooling Breaths — Sitali and Sitkari in Depth"
            )
        ),
        LearnStage(
            id = "stage-3-meditation-and-the-spine",
            title = "Meditation & the Spine",
            subtitle = "From guided breath toward stillness: mantra, the central channel, and the spinal map.",
            premium = true,
            lessons = emptyList(),
            lockedTitles = listOf(
                "Antar Naad — Mantra, Mudra, and the Full Moon",
                "Prana and the Five Winds",
                "The Central Channel — Ida, Pingala, and Sushumna",
                "Chakras Along the Spine — A Map, Not a Machine",
                "Sitting in Silence — From Guided Breath to Stillness"
            )
        ),
        LearnStage(
            id = "stage-4-the-lineage",
            title = "The Lineage",
            subtitle = "The teachers and schools behind the practice, told plainly and in their own terms.",
            premium = true,
            lessons = emptyList(),
            lockedTitles = listOf(
                "Patanjali's Kriya — Discipline, Study, Surrender",
                "Lahiri Mahasaya — The Householder Teacher",
                "Sri Yukteswar — The Holy Science and East–West Harmony",
                "Yogananda — Bringing Kriya to the West",
                "The Schools of Kriya — Many Families, One Word"
            )
        ),
    )

    fun lessonById(id: String): Lesson? =
        stages.asSequence().flatMap { it.lessons }.firstOrNull { it.id == id }
}
