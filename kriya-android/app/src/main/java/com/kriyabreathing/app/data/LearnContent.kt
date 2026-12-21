package com.kriyabreathing.app.data

/**
 * Learn curriculum content (content only; UI reads this).
 *
 * v0.2.0 Curriculum Engine: 28 lessons in 4 stages, produced from the
 * Kriya Knowledge Base (~/workspace/kriya-knowledge-base) in our own
 * words; tradition claims are labelled as claims. Stage 1 is free;
 * Stages 2-4 are Premium. Access tags gate what may be taught:
 * PUBLIC-DETAILED lessons may guide a practise; PUBLIC-DESCRIBED
 * lessons teach about a practice; INITIATION-ONLY lessons are
 * closed-door info cards with no procedure at any tier.
 *
 * Every lesson carries Read text, a Listen script (English + Hindi),
 * a Practise technique link, a Reflect prompt and KB citations.
 * The same content ships as versioned JSON in assets/content/
 * (see ContentPack) so the curriculum can update without an app
 * release; this Kotlin copy is the bundled fallback and the two are
 * generated from one source.
 */
data class Lesson(
    val id: String,
    val title: String,
    val minutes: Int,
    val read: String,
    val practiseTechniqueId: String?,
    val practiseNote: String,
    val reflectPrompt: String,
    val talkId: String? = null,
    /** Spoken Listen script (English). Empty means: read [read] aloud. */
    val listenText: String = "",
    /** Spoken Listen script (Hindi). Empty means: English fallback. */
    val listenTextHi: String = "",
    /** Knowledge Base files and published sources behind this lesson. */
    val citations: List<String> = emptyList(),
    /** PUBLIC-DETAILED | PUBLIC-DESCRIBED | INITIATION-ONLY. */
    val accessTag: String = "PUBLIC-DETAILED",
    /** True for closed-door info-card lessons (no procedure taught). */
    val closedDoor: Boolean = false
) {
    /** The text to speak for Listen in [language] (Hindi falls back to English). */
    fun listenFor(language: ContentLanguage): String = when (language) {
        ContentLanguage.HI -> listenTextHi.ifBlank { listenText.ifBlank { read } }
        ContentLanguage.EN -> listenText.ifBlank { read }
    }
}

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
                    listenText = """
Kriya comes from the Sanskrit root kri — to do, to act. The same root gives us karma. Yogananda called Kriya Yoga union with the Infinite through a certain action. Patanjali defined it as three threads woven together: discipline, honest self-study, and surrender. Across every school, one thread is shared: a kriya is action performed with sustained awareness. The doer watches the action from within. Today, choose one ordinary action and do it with full effort, honest observation, and the result released. Then sit for the Eight Stroke Breath, and notice how counting keeps awareness inside the act.
            """.trimIndent(),
                    listenTextHi = """
क्रिया शब्द संस्कृत धातु 'कृ' से बना है — अर्थात करना, कर्म करना। योगानंद ने क्रिया योग को 'एक निश्चित क्रिया द्वारा अनंत से एकता' कहा। पतंजलि ने इसे तीन सूत्रों का संगम बताया: तप अर्थात अनुशासन, स्वाध्याय अर्थात आत्म-अध्ययन, और ईश्वर-प्रणिधान अर्थात समर्पण। हर परंपरा में एक बात समान है — क्रिया वह कर्म है जो पूरी सजगता से किया जाए। आज कोई एक साधारण काम चुनिए और उसे पूरे प्रयत्न, ईमानदार आत्म-दर्शन और फल-त्याग के साथ कीजिए। फिर आठ-स्ट्रोक श्वास का अभ्यास कीजिए।
            """.trimIndent(),
                    practiseTechniqueId = "eight_stroke",
                    practiseNote = """
Practise the Eight Stroke Breath for 3 minutes. Let the counting do its quiet work: each stroke is a small act, and your attention stays inside the act.
            """.trimIndent(),
                    reflectPrompt = """
Where in your day do you act on autopilot? Choose one ordinary action tomorrow and do it with full effort, honest self-observation, and the result released. What changed?
            """.trimIndent(),
                    talkId = "what-is-kriya",
                    citations = listOf("topics/what-is-kriya.md", "Yoga Sutras 2.1–2.2", "Paramahansa Yogananda, Autobiography of a Yogi"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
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
                    listenText = """
The spine is the centre of every Kriya map. The traditions speak of prana, the life current, doing five kinds of work called the five vayus. The breath is the graspable handle on that current: when the breath moves, the mind moves; when the breath is still, the mind is still. Two currents matter most — prana drawing upward and inward, apana drawing downward and outward. Their union, the tradition teaches, opens the central channel of the spine. Sit with the spine erect, breathe slowly without force, and let attention rest along the spine as you practise Hong-Sau.
            """.trimIndent(),
                    listenTextHi = """
रीढ़ हर क्रिया-परंपरा के मानचित्र का केंद्र है। परंपरा प्राण की बात करती है — जीवन-धारा, जो पाँच वायुओं के रूप में पाँच प्रकार के कार्य करती है। श्वास इस धारा को पकड़ने का साधन है: जब श्वास चलता है, मन चलता है; जब श्वास स्थिर होता है, मन स्थिर होता है। दो धाराएँ सबसे महत्वपूर्ण हैं — प्राण ऊपर और भीतर की ओर, अपान नीचे और बाहर की ओर। परंपरा कहती है कि इनके मिलन से रीढ़ की मध्य नाड़ी खुलती है। रीढ़ सीधी रखकर बैठिए और हांग-सॉ का अभ्यास कीजिए।
            """.trimIndent(),
                    practiseTechniqueId = "hong_sau",
                    practiseNote = """
Sit for Hong-Sau with the spine erect and free. Let attention rest along the spine, rising softly toward the point between the eyebrows as you inhale, settling as you exhale. Do not strain after sensations.
            """.trimIndent(),
                    reflectPrompt = """
Check your nostrils a few times today: which flows more freely? Note it without judging it. What does your breath do when you are anxious, and what does it do when you are at peace?
            """.trimIndent(),
                    talkId = "prana-and-the-spine",
                    citations = listOf("topics/prana-and-the-spine.md", "Hatha Yoga Pradipika 2.2"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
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
                    listenText = """
Every practice begins by sitting well. Sit on a straight chair with feet flat, or cross-legged on a cushion. Spine erect, chest open, shoulders back, chin level, hands resting palms-up. Cast off tension: inhale while tensing the whole body, then relax everything at once. Let the gaze rest gently toward the point between the eyebrows — never strain the eyes. And remember the no-hold kindness: a breath hold is always optional. If you are pregnant, or have high blood pressure or a heart condition, skip holds entirely. Sit well, breathe gently, hold nothing by force.
            """.trimIndent(),
                    listenTextHi = """
हर अभ्यास अच्छी बैठक से शुरू होता है। सीधी कुर्सी पर पैर ज़मीन पर रखकर बैठिए, या गद्दी पर पालथी मारकर। रीढ़ सीधी, छाती खुली, कंधे पीछे, हाथ गोद में हथेली ऊपर। तनाव छोड़िए: साँस भरते हुए पूरे शरीर को कसिए, फिर एक साथ सब ढीला छोड़ दीजिए। दृष्टि को भ्रूमध्य की ओर कोमलता से रखिए — आँखों पर कभी ज़ोर न डालिए। और याद रखिए: श्वास रोकना हमेशा वैकल्पिक है। गर्भावस्था, उच्च रक्तचाप या हृदय-रोग में श्वास कभी न रोकिए।
            """.trimIndent(),
                    practiseTechniqueId = "sitali",
                    practiseNote = """
Practise Sitali for 26 gentle breaths. Settle your posture first: spine tall, shoulders back, hands resting palms-up. Keep every inhale soft — never gasp through the curled tongue.
            """.trimIndent(),
                    reflectPrompt = """
How does your body usually sit when you meditate — and what small adjustment made today easier? Where do you tend to force, in posture or in life, when a gentler way is available?
            """.trimIndent(),
                    talkId = null,
                    citations = listOf("techniques/yogananda-lineage/beginner-meditation-basics.md", "techniques/kundalini-3ho/sitali-pranayama.md"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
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
                    listenText = """
Hong-Sau is the gentlest practice in this app, and among the most powerful. Its whole method is one sentence: do not control the breath at all. Sit erect, eyes closed, gaze resting toward the point between the eyebrows. When the breath flows in of its own accord, follow it mentally with the sound Hong. When it flows out, follow it with Sau. Chant only mentally — no movement of tongue or lips. If the breath pauses naturally, rest in the pause. Practise at least ten minutes. When the mind wanders, return it gently, the way you would guide a child back by the hand.
            """.trimIndent(),
                    listenTextHi = """
हांग-सॉ इस ऐप का सबसे कोमल अभ्यास है, और सबसे शक्तिशाली में से एक। इसकी पूरी विधि एक वाक्य में है: श्वास को बिल्कुल नियंत्रित न कीजिए। रीढ़ सीधी रखकर बैठिए, आँखें बंद, दृष्टि भ्रूमध्य की ओर। जब श्वास स्वयं भीतर आए, मन में 'हांग' ध्वनि से उसका अनुसरण कीजिए। जब बाहर जाए, 'सॉ' से। जाप केवल मानसिक हो — जीभ या होंठ न हिलें। श्वास स्वाभाविक रूप से रुके तो उस ठहराव में विश्राम कीजिए। कम से कम दस मिनट अभ्यास कीजिए। मन भटके तो उसे कोमलता से वापस लाइए।
            """.trimIndent(),
                    practiseTechniqueId = "hong_sau",
                    practiseNote = """
Practise Hong-Sau for at least 10 minutes. Do not control the breath at all: the app first learns your own rhythm, then simply keeps you company at your pace.
            """.trimIndent(),
                    reflectPrompt = """
What did you notice in the pauses between breaths? When your mind wandered, what brought it back — and can you thank that moment instead of scolding it?
            """.trimIndent(),
                    talkId = null,
                    citations = listOf("techniques/yogananda-lineage/hong-sau.md"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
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
                    listenText = """
Kriya's story begins in the high Himalayas with Mahavatar Babaji — Babaji is a title of love, revered father. In the lineage's account, in 1861 near Ranikhet he initiated Lahiri Mahasaya, a married government accountant, and charged him to teach openly. At the Kumbha Mela of 1894 he commissioned Sri Yukteswar to write The Holy Science, and promised him a disciple for the West. That disciple was Yogananda, who carried Kriya to America in 1920. This is the tradition's sacred account, offered as testimony. Knowing whose house you have entered, practise with reverence.
            """.trimIndent(),
                    listenTextHi = """
क्रिया की कथा उच्च हिमालय से शुरू होती है — महावतार बाबाजी से। 'बाबाजी' प्रेम का संबोधन है, अर्थात पूज्य पिता। परंपरा के अनुसार 1861 में रानीखेत के पास उन्होंने लाहिड़ी महाशय को दीक्षा दी — एक विवाहित सरकारी कर्मचारी को — और उन्हें खुलकर सिखाने का आदेश दिया। 1894 के कुंभ मेले में उन्होंने श्री युक्तेश्वर को 'द होली साइंस' लिखने का कार्य सौंपा और पश्चिम के लिए एक शिष्य का वचन दिया। वह शिष्य योगानंद थे, जो 1920 में क्रिया को अमेरिका ले गए। यह परंपरा का पवित्र वृत्तांत है — श्रद्धा से सुनिए और अभ्यास कीजिए।
            """.trimIndent(),
                    practiseTechniqueId = null,
                    practiseNote = """
No guided practice with this lesson. Sit quietly for a few minutes after reading, spine erect, and let the story settle. If you wish, open the talk below and listen with your eyes closed.
            """.trimIndent(),
                    reflectPrompt = """
Which moment in this story speaks most directly to your own life — the householder chosen, the Master washing feet, or the words Fear not? Sit with that moment before you write.
            """.trimIndent(),
                    talkId = "the-master-who-watches-over-kriya",
                    citations = listOf("topics/history-of-the-lineage.md", "Paramahansa Yogananda, Autobiography of a Yogi"),
                    accessTag = "PUBLIC-DESCRIBED",
                    closedDoor = false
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
                    listenText = """
Real practice does not belong only to monks. When Babaji gave Kriya again to the world, he gave it to Lahiri Mahasaya — a married man with a family and a government post. Your duties are not the obstacle to the path; done in the right spirit, they are its very material. Even a little practice, the Gita promises, protects one from great fear. Build small and kindly: anchor your sit to a moment that already happens, judge steadiness by your weekly average, and begin again after a missed day without guilt. The door was never closed to you.
            """.trimIndent(),
                    listenTextHi = """
वास्तविक अभ्यास केवल संन्यासियों के लिए नहीं है। जब बाबाजी ने क्रिया पुनः संसार को दी, तो उन्होंने इसे लाहिड़ी महाशय को दिया — परिवार और सरकारी पद वाले गृहस्थ को। आपके कर्तव्य पथ की बाधा नहीं हैं; सही भावना से किए जाएँ तो वही पथ की सामग्री हैं। गीता का वचन है — इस धर्म का थोड़ा-सा अभ्यास भी महान भय से रक्षा करता है। छोटा और कोमल आरंभ कीजिए: अपने अभ्यास को दिन के किसी निश्चित क्षण से जोड़िए, और छूटे हुए दिन के बाद बिना अपराध-बोध के पुनः शुरू कीजिए।
            """.trimIndent(),
                    practiseTechniqueId = "come_back",
                    practiseNote = """
Practise Come Back to Yourself for 3 minutes: sit tall, hands at the heart, inhale 5, hold 5, exhale 5. If you are pregnant or have a heart or blood-pressure condition, use the no-hold version, 5 in and 5 out.
            """.trimIndent(),
                    reflectPrompt = """
Where could a small, honest practice live inside your real day — morning, midday, or night? Name the moment, and what you will gently set aside to protect it.
            """.trimIndent(),
                    talkId = null,
                    citations = listOf("topics/kriya-and-the-householder.md", "Bhagavad Gita 2.40"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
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
                    listenText = """
Some doors in this app open onto a guided session. Others open onto an honest page that says: this is learned from a teacher. Five practices of the Yogananda path are information only here — the Aum Technique, Kriya Pranayama, Mahamudra, Navi Kriya and Jyoti Mudra. The lineage's own teachers decline to publish their steps; Ananda says the Aum Technique is best learned from a qualified instructor in person. If the lineage will not print the steps, this app will not invent them. Kriya is transmitted, not assembled. This app can prepare you; it cannot initiate you — and honesty about that limit is part of the teaching.
            """.trimIndent(),
                    listenTextHi = """
इस ऐप के कुछ द्वार मार्गदर्शित सत्र की ओर खुलते हैं। कुछ एक ईमानदार पृष्ठ की ओर, जो कहता है: यह गुरु से सीखा जाता है। योगानंद-पथ की पाँच साधनाएँ यहाँ केवल सूचना के रूप में हैं — ओम तकनीक, क्रिया प्राणायाम, महामुद्रा, नाभि क्रिया और ज्योति मुद्रा। परंपरा के अपने गुरु इनके चरण प्रकाशित नहीं करते। यदि परंपरा चरण नहीं छापती, तो यह ऐप उन्हें गढ़ेगा नहीं। क्रिया संचारित होती है, जोड़ी नहीं जाती। यह ऐप आपको तैयार कर सकता है; दीक्षा नहीं दे सकता — और इस सीमा की ईमानदारी ही शिक्षा का भाग है।
            """.trimIndent(),
                    practiseTechniqueId = null,
                    practiseNote = """
No guided practice with this lesson. Instead, open the info entries for the Aum Technique, Kriya Pranayama, Mahamudra, Navi Kriya, and Jyoti Mudra in the Practice section, and read what each one is and how it is learned.
            """.trimIndent(),
                    reflectPrompt = """
What is your honest response to a teaching that cannot be downloaded — impatience, relief, reverence? What would learning from a teacher, slowly and in person, ask of you?
            """.trimIndent(),
                    talkId = null,
                    citations = listOf("techniques/yogananda-lineage/aum-technique.md", "techniques/yogananda-lineage/kriya-pranayama.md", "techniques/yogananda-lineage/kriya-yoga-path-overview.md"),
                    accessTag = "INITIATION-ONLY",
                    closedDoor = true
                )
            ),
            lockedTitles = listOf()
        ),
        LearnStage(
            id = "stage-2-core-breath-kriyas",
            title = "Core Breath Kriyas",
            subtitle = "The breath practices in depth — ratios, fire, cooling, and the essential Sat Kriya.",
            premium = true,
            lessons = listOf(
                Lesson(
                    id = "core-1-eight-stroke-mastery",
                    title = "Eight Stroke Breath — Mastery of the Segmented Inhale",
                    minutes = 7,
                    read = """
The Eight Stroke Breath is the first breath many students of this app learn, and it repays a second, slower look. The published source, Yogi Bhajan's Praana, Praanee, Praanayam, prescribes eleven minutes; the Imagine Yoga Academy teaching that inspired this app's version gives three to seven. Both numbers are shown honestly in the app, and the practice begins at three. That small disagreement between sources is itself a lesson: even published traditions carry variants, and a good practitioner learns to work with the practice in front of them rather than argue with the page.

The mechanics deserve precision. Inhale through the nose in eight equal strokes — not eight gasps, but eight measured increments, like climbing steps of equal height. The lungs fill gradually: the lower lobes first, then the middle, then the upper chest, until the eighth stroke completes the breath. Then exhale in one deep, powerful stroke, emptying completely. The equality of the strokes is the training. If the first strokes are large and the last are squeezed, the breath is telling you that effort is unevenly distributed — a small, exact mirror of how we spend energy through a day.

Why segment the inhale at all? The tradition's answer is that the segmented breath builds the capacity to take in prana deliberately, stroke by stroke, and to release it in one decisive act. Set the doctrine gently aside and notice the plain effect: counting eight strokes holds attention inside the breath for the whole inhale. There is no room for the mind to leave. This is Patanjali's Kriya in miniature — action with sustained awareness.

Mastery, here, is not speed or volume. It is evenness. Practise until the eight strokes feel like eight beads on one string: same size, same pace, same quiet effort. The app's staircase instrument shows your progress stroke by stroke; let it teach your body the rhythm until you no longer need to look. When the breath is complete, the closing sequence — inhale fully, hold while rolling the shoulders, exhale and relax — gathers the practice and lets it go. Remember the no-hold kindness: if you are pregnant or hypertensive, skip the closing hold and simply breathe.

Build duration the traditional way: three minutes until it is easy, then five, then seven, and in time the full eleven. The tradition claims this breath brings energy and releases stress; receive the claim as the tradition's, and keep your own counsel from your own experience. What you can verify today is simpler and enough: eight even strokes, one long release, and a mind that stayed home for the whole journey.
            """.trimIndent(),
                    listenText = """
Inhale through the nose in eight equal strokes, like climbing steps of equal height. Then exhale in one deep, complete stroke. The equality of the strokes is the training: if the first are large and the last squeezed, effort is uneven. Counting eight strokes holds attention inside the breath for the whole inhale — action with sustained awareness. Build from three minutes toward the traditional eleven. At the close, inhale fully, hold while rolling the shoulders, then exhale and relax. If you are pregnant or hypertensive, skip the hold. Eight even strokes, one long release, and a mind that stayed home.
            """.trimIndent(),
                    listenTextHi = """
नाक से आठ समान स्ट्रोक में साँस भीतर लीजिए — जैसे समान ऊँचाई की सीढ़ियाँ चढ़ रहे हों। फिर एक गहरे, पूर्ण स्ट्रोक में साँस बाहर छोड़िए। स्ट्रोक की समानता ही प्रशिक्षण है। आठ स्ट्रोक गिनने से ध्यान पूरे श्वास में बना रहता है — यही सजग कर्म है। तीन मिनट से शुरू करके पारंपरिक ग्यारह मिनट तक बढ़िए। अंत में पूरी साँस भरिए, कंधे घुमाते हुए रोकिए, फिर छोड़कर विश्राम कीजिए। गर्भावस्था या उच्च रक्तचाप में श्वास न रोकिए।
            """.trimIndent(),
                    practiseTechniqueId = "eight_stroke",
                    practiseNote = """
Practise the Eight Stroke Breath for 5 minutes. Attend to evenness above all: eight beads on one string. Notice which stroke tends to shrink or swell, and correct it gently on the next cycle.
            """.trimIndent(),
                    reflectPrompt = """
Where in your life is effort uneven — large at the start, squeezed at the end? What would eight even strokes look like in that part of your day?
            """.trimIndent(),
                    talkId = null,
                    citations = listOf("techniques/kundalini-3ho/eight-stroke-breath.md", "Praana, Praanee, Praanayam (KRI, 2006)"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
                ),
                Lesson(
                    id = "core-2-segmented-ratios",
                    title = "Segmented Breath Ratios — 4:4, 8:8, and 4:8",
                    minutes = 7,
                    read = """
Segmented breathing divides the inhale, the exhale, or both into equal strokes with a slight suspension between segments. The KRI manuals publish a family of ratios, and each ratio is taught with a purpose. Four strokes in and four out — 4:4 — is the ratio of clarity and balance. Eight and eight — 8:8 — is taught for calm. Four in and eight out — 4:8 — lengthens the exhale, and is taught for letting go: grief, tension, the day's residue. These purposes are the tradition's claims, stated here as such; what is verifiable is the mechanics, and the mechanics are worth learning exactly.

The slight suspension between strokes is the soul of the practice. Not a hold — a pause so brief it is almost only a punctuation mark, the breath suspended for an instant before the next stroke begins. In that micro-pause, attention gathers. Stroke, pause, stroke, pause: the breath becomes a string of deliberate acts instead of one blurred movement. Practitioners often find the exhale strokes harder to keep equal than the inhale strokes; the exhale wants to rush. Let the app's tracks pace you until equality becomes habit.

Choosing a ratio is choosing an intention. Begin a practice with 4:4 to gather the mind. Move to 8:8 when the mind is scattered and needs a longer leash. Close with 4:8 when something needs releasing — the long exhale is the body's own signal of safety, and modern breath research agrees with the tradition on this much: extended exhales settle the nervous system. We state that carefully: the effect of slow exhalation is evidenced; the ratio purposes remain the tradition's teaching.

Duration builds from about three minutes toward eleven. The practice is mild; the only caution is the universal one — stop if dizzy, and never force the segmentation into gasping. The strokes should feel like steps, not like sips through a straw.

Try this progression across one week: two days of 4:4, two of 8:8, two of 4:8, and one day of your choosing. In your diary, note not which ratio felt best, but which felt most honest to the day you were having. The ratios are a small vocabulary; fluency is learning which word the moment needs.
            """.trimIndent(),
                    listenText = """
Segmented breathing divides the breath into equal strokes with a slight suspension between each. The manuals publish three ratios: four in and four out for clarity, eight and eight for calm, four in and eight out for letting go. The micro-pause between strokes is the soul of the practice — attention gathers there. Begin with four-four to gather the mind, eight-eight when scattered, and close with four-eight to release. Build from three minutes toward eleven. Stop if dizzy, and never force the strokes into gasping.
            """.trimIndent(),
                    listenTextHi = """
खंडित श्वास में साँस को समान स्ट्रोक में बाँटा जाता है, हर स्ट्रोक के बीच हल्का ठहराव। तीन अनुपात प्रकाशित हैं: चार-चार स्पष्टता के लिए, आठ-आठ शांति के लिए, और चार-आठ छोड़ने के लिए। स्ट्रोक के बीच का सूक्ष्म ठहराव ही इस अभ्यास की आत्मा है — वहीं ध्यान एकत्र होता है। चार-चार से मन को एकत्र कीजिए, आठ-आठ से स्थिर कीजिए, और चार-आठ से मुक्त कीजिए। तीन मिनट से ग्यारह मिनट तक बढ़िए। चक्कर आए तो रुक जाइए।
            """.trimIndent(),
                    practiseTechniqueId = "segmented",
                    practiseNote = """
Practise Segmented Breath 4:8 for 5 minutes — four strokes in, eight strokes out. Let the long exhale be slow and complete, and notice what it releases.
            """.trimIndent(),
                    reflectPrompt = """
Which ratio did today need — clarity, calm, or release? What told you so, in the body or in the mind?
            """.trimIndent(),
                    talkId = null,
                    citations = listOf("techniques/kundalini-3ho/segmented-breath.md", "3HO, 'Pranayam: A Complete Guide to Yogic Breathing'"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
                ),
                Lesson(
                    id = "core-3-breath-of-fire-safely",
                    title = "Breath of Fire — Safely, From the Navel",
                    minutes = 7,
                    read = """
Breath of Fire is the engine breath of the Kundalini tradition: rapid, even, continuous breathing through the nose, driven by the navel. The navel pulls in and up on the exhale and releases on the inhale; in and out are equal, with no pauses. Beginners build gently to one cycle per second, in rounds with rests, exactly as this app's rehearsal round teaches — slow first, the navel pulling in as you breathe out, until the mechanics are in the body and only then the pace rises.

The tradition's claims for this breath are large — it is said to strengthen the nervous system, cleanse the blood, and build the capacity to hold energy. Receive those as the tradition's claims. What matters for practice is the safety frame, which 3HO itself publishes plainly: avoid Breath of Fire during pregnancy and menstruation; stop at once if dizzy; light-headedness means slow down or switch to normal breathing. And 3HO's own wisdom, built into this app: when in doubt, Long Deep Breathing instead. The gentle alternative is always one tap away, and choosing it is not failure — it is the tradition's own instruction.

Technique details that protect you: the breath is through the nose only; the mouth stays closed. The movement is at the navel, not the chest — if your shoulders are pumping, slow down and return to the rehearsal pace. Equal in, equal out: the commonest error is a strong exhale and a passive, gasping inhale. Let the inhale be as deliberate as the exhale, the navel releasing outward to draw the air in.

Structure your practice in rounds: one minute of work, thirty seconds of rest, building toward three rounds. The rest is part of the practice — sit tall, breathe normally, and notice the afterglow without chasing it. Close with long deep breathing, as the app does, so the nervous system lands softly.

Two related practices are described in this lesson but not guided, and honesty requires naming why. Cannon Breath is Breath of Fire through the mouth; the sources describe it but its full teaching is manual-based, so it stays descriptive. Sodarshan Chakra Kriya suspends the breath for sixteen mantra repetitions with forty-eight navel pumps — an advanced retention practice that KRI builds gradually under a teacher. Both are part of the map; neither belongs in a beginner's unsupervised session. Knowing where the road goes, and which stretches need a guide, is itself progress.
            """.trimIndent(),
                    listenText = """
Breath of Fire is rapid, even, continuous breathing through the nose, driven by the navel. The navel pulls in on the exhale and releases on the inhale; in and out are equal, with no pauses. Begin slowly, building gently to one cycle per second, in rounds with rests. The safety frame is plain: avoid during pregnancy and menstruation, stop if dizzy, and when in doubt choose Long Deep Breathing instead — that is 3HO's own instruction. Keep the movement at the navel, not the chest. Close with long deep breathing so the nervous system lands softly.
            """.trimIndent(),
                    listenTextHi = """
अग्नि-श्वास नाक से तेज़, समान और निरंतर श्वास है, जो नाभि से संचालित होता है। साँस छोड़ते समय नाभि भीतर खिंचती है, भरते समय ढीली होती है; भीतर और बाहर समान, बिना ठहराव के। धीरे शुरू कीजिए — प्रति सेकंड एक चक्र, विश्राम सहित चक्रों में। सुरक्षा स्पष्ट है: गर्भावस्था और मासिक धर्म में न करें, चक्कर आए तो रुकें, और संदेह हो तो लंबा गहरा श्वास चुनें। गति नाभि में रहे, छाती में नहीं। अंत में लंबे गहरे श्वास से समापन कीजिए।
            """.trimIndent(),
                    practiseTechniqueId = "breath_of_fire",
                    practiseNote = """
Practise Breath of Fire at the rehearsal pace first, then the standard rounds. Keep the movement at the navel and the inhale as deliberate as the exhale. Choose Long Deep Breathing instead if today is not a day for fire.
            """.trimIndent(),
                    reflectPrompt = """
How did you know whether today was a day for fire or for gentleness? What signal did the body give, and did you listen to it?
            """.trimIndent(),
                    talkId = null,
                    citations = listOf("techniques/kundalini-3ho/breath-of-fire.md", "techniques/kundalini-3ho/cannon-breath.md", "techniques/kundalini-3ho/sodarshan-chakra-kriya.md"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
                ),
                Lesson(
                    id = "core-4-sat-kriya-foundations",
                    title = "Sat Kriya Foundations — The Essential Practice",
                    minutes = 8,
                    read = """
Sat Kriya is called the essential practice of the Kundalini tradition — the one exercise the Sadhana Guidelines say should be practised every day for at least three minutes. Its form is exact: sit on the heels in Rock Pose, arms overhead with fingers interlaced and index fingers pointing up, eyes closed, attention at the brow point. Chant SAT as you pull the navel in and up; NAAM as you release — about eight chants per ten seconds, a steady rhythm rather than a race.

The chant and the navel move together: SAT is the pull, NAAM is the release. The breath is not separately controlled; it rides the rhythm of the chant and the pumping. This unity is the point — sound, movement and attention locked into one act. The tradition teaches that Sat Kriya works on the lower centres and raises energy upward; receive that as the tradition's teaching. What you can observe is plainer: the navel strengthens, the rhythm steadies the mind, and the practice has a unmistakable beginning, middle and end.

The ending is as prescribed as the practice. Inhale deeply, squeeze from the base of the spine upward and hold briefly, then exhale and release. Then rest — lying back, for at least as long as you practised. The rest is not optional garnish; the manuals insist on it, and this app enforces a minimum before the rest can be skipped. Energy raised must be allowed to settle and distribute; rising abruptly from Sat Kriya is the classic beginner's error.

Cautions are published and plain: the navel pumping is strong, so avoid Sat Kriya in pregnancy, use a gentler pull with high blood pressure, and build duration gradually — the traditional texts warn explicitly against jumping to long sessions. Three minutes, then five, then eleven, over weeks. Rock Pose can be modified without apology: a cushion between the heels, or sitting in a chair with the same arm position and chant, preserves the practice's heart.

Sat Kriya also teaches the householder's lesson of Stage 1 in physical form: a little, daily, faithfully. Three honest minutes every morning will do more than thirty ambitious minutes once a month. The essential practice is essential precisely because it fits inside a real life.
            """.trimIndent(),
                    listenText = """
Sat Kriya is the essential practice of the Kundalini tradition. Sit on your heels, arms overhead, fingers interlaced, index fingers up. Chant Sat as you pull the navel in and up; Naam as you release — about eight chants per ten seconds. Sound, movement and attention move as one act. To end: inhale deeply, squeeze upward from the base of the spine, hold briefly, exhale and release. Then rest lying back, at least as long as you practised — the rest is part of the practice. Avoid in pregnancy, go gently with high blood pressure, and build from three minutes over weeks.
            """.trimIndent(),
                    listenTextHi = """
सत् क्रिया कुंडलिनी परंपरा का आवश्यक अभ्यास है। एड़ियों पर बैठिए, भुजाएँ ऊपर, उँगलियाँ गुँथी हुई, तर्जनियाँ ऊपर। 'सत्' पर नाभि भीतर और ऊपर खींचिए; 'नाम' पर ढीली छोड़िए — प्रति दस सेकंड लगभग आठ जाप। ध्वनि, गति और ध्यान एक ही कर्म में बँधे हैं। समापन पर गहरी साँस भरिए, रीढ़ के मूल से ऊपर की ओर संकुचन कीजिए, क्षण भर रोकिए, फिर छोड़िए। फिर लेटकर उतना ही विश्राम कीजिए जितना अभ्यास किया — विश्राम अभ्यास का भाग है। गर्भावस्था में न करें; तीन मिनट से धीरे-धीरे बढ़िए।
            """.trimIndent(),
                    practiseTechniqueId = "sat_kriya",
                    practiseNote = """
Practise Sat Kriya for 3 minutes, then rest for at least 3 minutes without skipping. Let SAT and NAAM stay one rhythm; if the arms tire, lower them briefly and resume.
            """.trimIndent(),
                    reflectPrompt = """
What did the rest after Sat Kriya feel like — and what changes when rest is treated as part of the practice rather than its end?
            """.trimIndent(),
                    talkId = null,
                    citations = listOf("techniques/kundalini-3ho/sat-kriya.md", "The Aquarian Teacher (KRI Level One), p. 348", "Sadhana Guidelines (KRI)"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
                ),
                Lesson(
                    id = "core-5-one-minute-breath-levels",
                    title = "One-Minute Breath — Building Through the Levels",
                    minutes = 7,
                    read = """
One breath per minute — twenty seconds in, twenty held, twenty out — is the benchmark breath of the Kundalini tradition, and nobody starts there. The published path is a ladder of levels: 5-5-5, then 10-10-10, then 15-15-15, then the full 20-20-20. Each level is practised until it is comfortable — the app's guidance is a week of ease before moving up — because the achievement is not the number but the softness with which it is held.

The hold is the heart of the teaching, and its rule is absolute: the hold must always feel soft. Release it early the moment it strains. A strained hold trains strain; a soft hold trains the capacity to be still inside effort. The tradition associates the long, slow breath with a calm and mastered mind, and the levels with stages of that mastery; receive the association as the tradition's. Modern research supports the direction of travel — slow breathing at a few breaths per minute measurably settles stress — while the full one-minute breath remains a trained capacity, not a first-week goal.

Retention cautions apply in full: not for pregnancy or uncontrolled hypertension; stop if dizzy; never compete with the clock. The app's triple-arc instrument shows inhale, hold and exhale as three arcs so the eyes can follow what the body is learning. Use it, then gradually practise with eyes closed, letting the arcs live in the breath itself.

A practical ladder: Level 1 (5-5-5) for the first week, three to five minutes daily. Level 2 (10-10-10) when Level 1 feels like rest. Level 3 (15-15-15) when the hold at Level 2 is soft throughout. Level 4 (20-20-20) only when Level 3 is genuinely comfortable — for many practitioners this is months of work, and the tradition is content with that pace. Sessions of three to eleven minutes are typical; at the full pattern, that is three to eleven complete breaths. The pattern itself, not the session length, is the achievement.

Notice, as the levels rise, what happens in the hold. At first the mind negotiates. Later it watches. Later still, the hold becomes the quietest part of the breath — a small room of stillness visited once a minute. That room is what the ladder is building.
            """.trimIndent(),
                    listenText = """
One breath per minute — twenty seconds in, twenty held, twenty out — is the benchmark breath, and nobody starts there. Build through the levels: five-five-five, ten-ten-ten, fifteen-fifteen-fifteen, then the full twenty. Spend about a week of ease at each level. The hold must always feel soft; release it the moment it strains. Not for pregnancy or uncontrolled hypertension; stop if dizzy. Three to eleven minutes is a full session. Notice what happens in the hold as the levels rise — the mind first negotiates, then watches, then rests.
            """.trimIndent(),
                    listenTextHi = """
प्रति मिनट एक श्वास — बीस सेकंड भीतर, बीस रोका हुआ, बीस बाहर — यह आदर्श श्वास है, और कोई वहाँ से शुरू नहीं करता। स्तरों से बढ़िए: पाँच-पाँच-पाँच, दस-दस-दस, पंद्रह-पंद्रह-पंद्रह, फिर पूर्ण बीस। हर स्तर पर लगभग एक सप्ताह की सहजता रखिए। रोका हुआ श्वास हमेशा कोमल लगे; तनाव आते ही छोड़ दीजिए। गर्भावस्था या अनियंत्रित उच्च रक्तचाप में न करें; चक्कर आए तो रुकें। तीन से ग्यारह मिनट पूर्ण सत्र है।
            """.trimIndent(),
                    practiseTechniqueId = "one_minute",
                    practiseNote = """
Practise One-Minute Breath at your current level for 5 minutes. If the hold strains even once, that is information: stay at this level another week.
            """.trimIndent(),
                    reflectPrompt = """
What happens in your hold — negotiation, watching, or rest? What does the hold reveal about how you meet effort in the rest of life?
            """.trimIndent(),
                    talkId = null,
                    citations = listOf("techniques/kundalini-3ho/one-minute-breath.md", "3HO, 'Pranayam: A Complete Guide to Yogic Breathing'"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
                ),
                Lesson(
                    id = "core-6-cooling-breaths",
                    title = "Cooling Breaths — Sitali and Sitkari in Depth",
                    minutes = 6,
                    read = """
The cooling breaths are the gentlest fire-extinguishers in the yogic pharmacy. Sitali curls the tongue into a tube and sips the air in through it; Sitkari, its companion, sips through gently clenched teeth for those whose tongues will not curl — a matter of genetics, not failure. In both, the mouth closes and the exhale leaves through the nose. The tradition claims these breaths cool the body and calm anger; receive the claim as the tradition's, and verify the small part you can: a slow, cool inhale does something noticeable to a heated mind.

Dosing is where the published sources divide, and the app shows its working. Three dosings appear in the Kundalini sources: three minutes; twenty-six breaths morning and evening; and one hundred and eight breaths as a deep practice. This app counts breaths rather than minutes — twenty-six to begin — because counting is itself the concentration: each sip is numbered, and the numbering keeps the mind inside the act. Short scale halves the count, Long doubles it toward the traditional one hundred and eight.

Technique protects the gentleness. The sip is slow — a cool stream, never a gasp through the curl. The tongue protrudes only slightly; the teeth in Sitkari are gently clenched, lips parted just enough. If the throat dries or the breath roughens, pause and breathe normally. General pranayama guidance advises avoiding cooling breaths in very cold weather or with respiratory irritation, and the universal rule stands: stop if dizzy.

When are cooling breaths the right choice? The tradition's answer: heat — of body, of temper, of a mind that has been arguing with itself. Practically: after a stimulating practice like Breath of Fire, after a difficult conversation, on a hot afternoon when the nerves feel frayed. Sitali in the evening routine of this app is there for exactly this landing.

There is a quiet teaching inside the mechanics. The inhale is received through a narrowed, shaped passage — the breath must slow down to enter. Cooling begins with constriction and slowness, not with force. Much of practice is like that: shape the doorway, and what enters changes its nature.
            """.trimIndent(),
                    listenText = """
Sitali curls the tongue into a tube and sips the air in; Sitkari sips through gently clenched teeth. Close the mouth and breathe out through the nose. The tradition claims these breaths cool the body and calm anger. This app counts breaths — twenty-six to begin — because counting keeps the mind inside the act. Keep every sip slow, never a gasp. Avoid cooling breaths in very cold weather or with respiratory irritation. Use them when heat rises — after stimulating practice, after a hard conversation, on a frayed afternoon.
            """.trimIndent(),
                    listenTextHi = """
शीतली में जीभ को नली बनाकर हवा सिप की जाती है; सीत्कारी में हल्के बंद दाँतों से। मुँह बंद करके नाक से साँस छोड़िए। परंपरा कहती है कि ये श्वास शरीर को ठंडा और क्रोध को शांत करते हैं। यह ऐप श्वास गिनता है — शुरुआत में छब्बीस — क्योंकि गिनती मन को कर्म में रखती है। हर सिप धीमी हो, कभी हाँफना नहीं। बहुत ठंडे मौसम या श्वसन-जलन में न करें। जब भीतर गर्मी उठे, तब इनका प्रयोग कीजिए।
            """.trimIndent(),
                    practiseTechniqueId = "sitkari",
                    practiseNote = """
Practise Sitkari for 26 counted breaths, even if you can curl your tongue — learn both doorways. Compare the coolness of the two sips in your diary.
            """.trimIndent(),
                    reflectPrompt = """
When did heat last rise in you — body, temper, or mind? What would a slow, shaped inhale have changed in that moment?
            """.trimIndent(),
                    talkId = null,
                    citations = listOf("techniques/kundalini-3ho/sitali-pranayama.md", "3HO, 'Pranayam: A Complete Guide to Yogic Breathing'"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
                ),
                Lesson(
                    id = "core-7-mantra-breaths",
                    title = "Mantra Breaths — Kirtan Kriya and Laya Yoga",
                    minutes = 8,
                    read = """
Two of the Kundalini tradition's great meditations join sound to the breath's neighbourhood — not controlling the breath, but giving the mind a current to ride. Kirtan Kriya chants the five primal sounds, Saa Taa Naa Maa, touching thumb to each fingertip in turn: index for Saa, middle for Taa, ring for Naa, little for Maa. The sounds are glossed as infinity, life, death and rebirth — the whole cycle in four syllables, turning under the fingers like a wheel. With each sound, the energy is visualised entering at the crown and projecting out through the brow point, an L of light.

Kirtan Kriya's genius is its three voices. Chant aloud — the human voice. Then in a strong whisper — the lover's voice. Then vibrate silently — the divine voice — for twice as long. Then return: whisper, then aloud. The descent into silence and the return from it are both practised, so silence is learned as a place you can enter and leave at will, not a cliff edge. The Library of Teachings text adds a practical mercy: if the mind wanders uncontrollably in the silent phase, drop back to whisper, then aloud, then whisper, then silence. The ladder has rungs for bad days.

Laya Yoga Kriya works differently: the mantra Ek Ong Kaar, Saa Taa Naa Maa, Siree Whaa Hay Guroo is driven by the navel and diaphragm. On Ek the navel pulls in lightly and holds; on each final 'uh' the diaphragm lifts firmly, and the sound is the result of the movement rather than a spoken word. The sound is visualised spiralling up the spine and out the crown in three and a half turns. Where Kirtan Kriya refines sound into silence, Laya Yoga refines sound into movement — prana and apana, the tradition teaches, are commuted across the heart by each lift of the diaphragm.

Both practices carry the tradition's large claims, and both are received here as the tradition's teachings. Their verifiable gift is structural: they give restless minds a task with edges. Fingers touching in sequence, a diaphragm lifting on cue — attention has somewhere exact to stand. Many practitioners who cannot 'empty the mind' discover they can follow a sequence perfectly well, and that following, sustained, becomes its own stillness.

Begin Kirtan Kriya at eleven minutes, the standard beginner prescription, and let the app's proportional voices carry the structure. Begin Laya Yoga at three to seven minutes, building slowly, because the diaphragm work is real exercise. Practise one for a week before alternating; mantra practices deepen by acquaintance, like friendships.
            """.trimIndent(),
                    listenText = """
Kirtan Kriya chants Saa Taa Naa Maa, touching thumb to each fingertip in turn. It moves through three voices: aloud, then a strong whisper, then silent vibration for twice as long — then whisper and aloud again to return. Silence is learned as a place you can enter and leave at will. Laya Yoga drives its mantra with the navel and diaphragm: on Ek the navel pulls in, on each final 'uh' the diaphragm lifts, and the sound spirals up the spine. Begin Kirtan Kriya at eleven minutes, Laya Yoga at three to seven. Follow the sequence exactly, and following becomes its own stillness.
            """.trimIndent(),
                    listenTextHi = """
कीर्तन क्रिया में 'सा ता ना मा' का जाप होता है, अँगूठा क्रम से हर उँगली को छूता है। यह तीन वाणियों से गुजरती है: ऊँची आवाज़, फिर तेज़ फुसफुसाहट, फिर दोगुने समय तक मौन कंपन — और फिर फुसफुसाहट व ऊँची आवाज़ से वापसी। मौन एक ऐसा स्थान बनता है जहाँ इच्छा से प्रवेश और प्रस्थान संभव है। लय योग मंत्र को नाभि और डायाफ्राम से चलाता है। कीर्तन क्रिया ग्यारह मिनट से और लय योग तीन से सात मिनट से शुरू कीजिए।
            """.trimIndent(),
                    practiseTechniqueId = "kirtan_kriya",
                    practiseNote = """
Practise Kirtan Kriya for 11 minutes through all five voices. If the silent phase scatters, use the tradition's own mercy: drop back to whisper, then return to silence.
            """.trimIndent(),
                    reflectPrompt = """
Which voice was hardest — aloud, whisper, or silent? What does that tell you about where your mind prefers to live?
            """.trimIndent(),
                    talkId = null,
                    citations = listOf("techniques/kundalini-3ho/kirtan-kriya.md", "techniques/kundalini-3ho/laya-yoga-kriya.md"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
                )
            ),
            lockedTitles = listOf("Eight Stroke Breath — Mastery of the Segmented Inhale", "Segmented Breath Ratios — 4:4, 8:8, and 4:8", "Breath of Fire — Safely, From the Navel", "Sat Kriya Foundations — The Essential Practice", "One-Minute Breath — Building Through the Levels", "Cooling Breaths — Sitali and Sitkari in Depth", "Mantra Breaths — Kirtan Kriya and Laya Yoga")
        ),
        LearnStage(
            id = "stage-3-meditation-and-the-spine",
            title = "Meditation & the Spine",
            subtitle = "From guided breath toward stillness: mantra, the central channel, and the spinal map.",
            premium = true,
            lessons = listOf(
                Lesson(
                    id = "spine-1-antar-naad",
                    title = "Antar Naad — Mantra, Mudra, and the Full Moon",
                    minutes = 7,
                    read = """
Antar Naad is honestly classified in our knowledge base as not a breath technique at all — and that honesty is its teaching. The breath stays natural and uncounted throughout; what moves is mantra and mudra together. Palms together at the navel rise slowly on Sa Re Sa Sa, open like a lotus at the brow on Sa Rang, float back down on Har Re Har Har, and rest at the navel on Har Rang. The hands travel the spine's geography externally while attention travels it internally.

The mantra is glossed in the tradition as a call to the primal sound current: Sa Re Sa Sa, the infinite; Sa Rang, the infinite coloured into form; Har Re Har Har, the creative; Har Rang, creativity coloured into form. Receive the glosses as the tradition's. The practice is associated with the full moon — the Imagine Yoga Academy teaching behind this app's version never skips it on a full-moon night — and the Sacred Calendar in this app marks full moons so you can keep that appointment. Eleven minutes is the beginner prescription; thirty-one is the deep practice.

Two versions of the hand journey circulate in the sources, differing in where the hands begin; this app follows the academy caption's version, beginning at the navel, and says so. Small fidelities like this matter: a practice transmitted through living teachers carries their choices, and naming the source keeps the transmission honest.

The shoulders are the only caution: hands rise only to brow height with relaxed arms, and resting the hands in the lap for a cycle whenever the shoulders tire is always permitted. The breath needs no caution because it is never touched. For practitioners whose minds fight breath-counting, Antar Naad often succeeds where counting failed: the hands give attention a slow, visible task, and the mantra gives it a sound to ride.

Practise it on the next full moon, in the evening, and notice what the tradition means by a full-moon practice: not magic, but rhythm — a practice that knows what night it is. The calendar is part of the curriculum.
            """.trimIndent(),
                    listenText = """
Antar Naad is not a breath technique — the breath stays natural and uncounted. Palms together at the navel rise on Sa Re Sa Sa, open like a lotus at the brow on Sa Rang, float back down on Har Re Har Har, and rest on Har Rang. The hands travel the spine's geography while attention travels it within. It is the full-moon practice: eleven minutes to begin, thirty-one for depth. Rest the hands in the lap whenever the shoulders tire. Practise it on the next full moon, and let the calendar become part of the curriculum.
            """.trimIndent(),
                    listenTextHi = """
अंतर नाद श्वास-तकनीक नहीं है — श्वास स्वाभाविक और अगणित रहता है। नाभि पर जुड़ी हथेलियाँ 'सा रे सा सा' पर उठती हैं, 'सा रंग' पर भ्रूमध्य पर कमल की तरह खुलती हैं, 'हर रे हर हर' पर नीचे आती हैं और 'हर रंग' पर विश्राम करती हैं। हाथ रीढ़ की भूगोल यात्रा करते हैं, ध्यान भीतर यात्रा करता है। यह पूर्णिमा का अभ्यास है: शुरुआत में ग्यारह मिनट, गहराई के लिए इकतीस। कंधे थकें तो हाथ गोद में रख लीजिए। अगली पूर्णिमा पर इसका अभ्यास कीजिए।
            """.trimIndent(),
                    practiseTechniqueId = "antar_naad",
                    practiseNote = """
Practise Antar Naad for 11 minutes. Let the breath stay completely natural; if you catch yourself counting breaths, return attention to the hands and the sound.
            """.trimIndent(),
                    reflectPrompt = """
What changed when the breath was left alone and the hands were given the task? Where does your attention rest most easily — breath, sound, or movement?
            """.trimIndent(),
                    talkId = null,
                    citations = listOf("techniques/kundalini-3ho/antar-naad.md"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
                ),
                Lesson(
                    id = "spine-2-five-winds",
                    title = "Prana and the Five Winds",
                    minutes = 8,
                    read = """
Stage 1 introduced prana as the tradition's picture of aliveness. Now we take the picture apart, joint by joint, because Kriya practice constantly refers to its parts. The one life current is said to perform five functions, the five vayus. Prana, seated in the chest, governs intake — breath drawn in, food swallowed, impressions received. Apana, below the navel, governs outflow — elimination and all that must be released. Samana, at the navel, digests and balances, weighing what comes in against what goes out. Udana, in the throat and head, governs speech and expression, and the upward movement the texts associate with sleep and liberation. Vyana pervades the whole body, carrying coordination to every limb.

Receive this as the tradition's functional map of experience — drawn by practitioners over centuries, not a finding of anatomy. The map's usefulness is practical. When a practice pulls the navel in and up, as Sat Kriya does, the tradition reads it as apana being drawn upward to meet prana. When Breath of Fire pumps the navel, samana's seat is being worked like a bellows. When Hong-Sau stills the breath, prana's intake quiets, and the whole system settles. The vayus give these practices a shared language.

Kriya concerns itself above all with two of the five: prana and apana, pictured as currents pulling the embodied self in opposite directions — prana upward and inward toward light, apana downward and outward into the senses. The classical texts describe the self tossed between them like a ball struck alternately by two hands. Yoga, in one of its oldest technical definitions, is the ending of that tug-of-war: the union of prana and apana, after which the combined current is said to enter the central channel and meditation proper begins.

Yogananda taught the same picture in his own words: the outward-flowing life current, moving through the senses, keeps consciousness identified with the body; the work of Kriya is to reverse that flow — to withdraw the life force from the senses and offer it upward in the spine. That reversal is the whole journey in one image, and it is why so many practices in this app work at the navel: the navel is where the two currents are negotiated.

Test the map at its observable edge. Through the day, one nostril flows more freely, then the other — a genuine rhythm anyone can verify. The yogis read that alternation as the signature of a mind still swinging between opposites, and teach that when both flow evenly, the mind turns within. Whether you receive that as doctrine or poetry, the observation at its root is yours. This week, check your nostrils morning, midday and night, and note the pattern without judging it.
            """.trimIndent(),
                    listenText = """
The one life current is said to do five kinds of work. Prana in the chest governs intake. Apana below the navel governs outflow. Samana at the navel digests and balances. Udana in the throat governs speech. Vyana pervades the whole body. Kriya works above all with prana and apana — one drawing upward and inward, the other downward and outward. Their union, the tradition teaches, opens the central channel. That is why so many practices work at the navel: it is where the two currents are negotiated. Check your nostrils through the day — one flows more freely, then the other.
            """.trimIndent(),
                    listenTextHi = """
एक ही जीवन-धारा पाँच प्रकार के कार्य करती है। छाती में प्राण ग्रहण का संचालन करता है। नाभि के नीचे अपान उत्सर्जन का। नाभि पर समान पाचन और संतुलन का। कंठ में उदान वाणी का। और व्यान पूरे शरीर में व्याप्त है। क्रिया मुख्यतः प्राण और अपान पर कार्य करती है — एक ऊपर और भीतर की ओर, दूसरा नीचे और बाहर की ओर। परंपरा कहती है कि इनके मिलन से मध्य नाड़ी खुलती है। इसीलिए अनेक अभ्यास नाभि पर कार्य करते हैं। दिन भर अपनी नासिकाएँ जाँचिए — कभी एक अधिक बहती है, कभी दूसरी।
            """.trimIndent(),
                    practiseTechniqueId = "hong_sau",
                    practiseNote = """
Sit for Hong-Sau for 10 minutes. Before you begin, note which nostril flows more freely. After the sit, check again — and simply record what you find.
            """.trimIndent(),
                    reflectPrompt = """
What did your nostril checks show across the day? When both flowed evenly, if they did, what was the mind doing?
            """.trimIndent(),
                    talkId = "the-five-winds",
                    citations = listOf("topics/prana-and-the-spine.md"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
                ),
                Lesson(
                    id = "spine-3-central-channel",
                    title = "The Central Channel — Ida, Pingala, and Sushumna",
                    minutes = 8,
                    read = """
The currents of the last lesson are said to flow in channels called nadis. Of the thousands the texts enumerate, three matter for practice. On the left runs ida, lunar and cooling, linked with the left nostril. On the right runs pingala, solar and heating, linked with the right nostril. And in the centre, through the spinal axis itself, runs sushumna — ordinarily closed at its base, opening, the tradition teaches, when the side currents are balanced.

Why should the road run up the back? The traditions answer in layers. Cosmically, the spine is Mount Meru, the axis of the world, in miniature — meru-danda, the Meru staff, is a Sanskrit name for the spinal column itself. To ascend the spine in meditation is to ascend the axis of the universe. Practically, the spine houses the centres along its length, and the whole work of Kriya is defined in relation to them: in his Autobiography, Yogananda describes the Kriya Yogi mentally directing the life energy to revolve upward and downward around six spinal centres — a broad published description of an initiated practice, spoken of here, never procedurally taught. Experientially, meditators across centuries report sensations of current, warmth and light along the spine, and a felt difference between attention scattered in the limbs and attention gathered at the spinal axis.

The Satyananda series gives this geography a trainable form. Chakra Anusandhana rotates awareness up the frontal passage and down the spinal passage, naming each centre — mooladhara at the perineum, swadhisthana at the pubic bone, manipura at the navel, anahata at the sternum, vishuddhi at the throat pit, ajna at the eyebrow centre, bindu at the top-back of the head — then descending the spine naming each again. The rotation is quick and light; concentration is not forced. You are learning the map by travelling it, the way a city becomes known by walking its streets.

Notice the two passages: up the front of the body, down the spine. The frontal passage is where the centres are touched and named; the spinal passage is where they are rooted. Ascent gathers; descent grounds. A round is a complete breath of attention, and like a breath it has two halves that need each other.

Practise the rotation until the names become places. That is the whole aim of this lesson: not to feel anything special, but to know where you are. The deeper kriyas of the series — the drawing of the centres, the offering of prana — all presuppose this geography. First the map, then the journey.
            """.trimIndent(),
                    listenText = """
Three channels matter: ida on the left, lunar and cooling; pingala on the right, solar and heating; and sushumna in the centre, through the spine itself, opening when the side currents balance. The spine is Mount Meru in miniature — the axis of the world. Chakra Anusandhana trains this geography: awareness ascends the frontal passage naming each centre, then descends the spinal passage naming each again. Ascent gathers; descent grounds. Practise until the names become places. First the map, then the journey.
            """.trimIndent(),
                    listenTextHi = """
तीन नाड़ियाँ महत्वपूर्ण हैं: बाईं ओर इड़ा — चंद्र, शीतल; दाईं ओर पिंगला — सूर्य, उष्ण; और केंद्र में सुषुम्ना, रीढ़ के भीतर, जो पार्श्व धाराओं के संतुलन पर खुलती है। रीढ़ लघु मेरु पर्वत है — संसार की धुरी। चक्र अनुसंधान इस भूगोल का प्रशिक्षण देता है: चेतना अग्र-पथ से प्रत्येक चक्र का नाम लेते हुए ऊपर जाती है, फिर मेरु-पथ से नाम लेते हुए नीचे आती है। आरोहण एकत्र करता है; अवरोहण स्थिर करता है। अभ्यास कीजिए जब तक नाम स्थान न बन जाएँ। पहले मानचित्र, फिर यात्रा।
            """.trimIndent(),
                    practiseTechniqueId = "chakra_anusandhana",
                    practiseNote = """
Practise Chakra Anusandhana for 11 minutes. Keep the rotation quick and light; if you lose the thread, return to mooladhara and begin the round again without comment.
            """.trimIndent(),
                    reflectPrompt = """
Which centres were easy to locate, and which were only names? What does that map of ease and vagueness show about where your attention habitually lives?
            """.trimIndent(),
                    talkId = "the-central-channel",
                    citations = listOf("topics/prana-and-the-spine.md", "topics/chakras-in-kriya.md", "techniques/satyananda/chakra-anusandhana.md"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
                ),
                Lesson(
                    id = "spine-4-chakras-map",
                    title = "Chakras Along the Spine — A Map, Not a Machine",
                    minutes = 8,
                    read = """
The chakras are the most borrowed idea in modern yoga and the most easily misunderstood. In the Kriya traditions they are centres along the spinal axis — lotuses, in the old image — each with a location, a colour, a petal count and a seed sound in the tantric schemes. Yogananda's published account speaks of six spinal centres with the crown above them. The Satyananda series works with seven plus bindu. The schemes differ in detail between schools, and an honest app says so: the map has regional editions, like any old atlas.

What the centres are not, in the traditions' own careful telling, is machinery. They are not glands, not nerve plexuses with Sanskrit names, and not buttons that produce effects when pressed. They are places where attention gathers and where experience is reported to concentrate — a phenomenology, a map of where things are felt. Modern claims that map chakras one-to-one onto anatomy go beyond both the texts and the evidence; our knowledge base keeps the two kinds of knowing labelled, and so does this lesson.

Sushumna Darshan, the Satyananda practice paired with this lesson, treats the centres as drawings to be made with inner attention: mooladhara a square with an inverted triangle and four petals; swadhisthana a crescent circle of six; manipura a circle with a ball of fire and ten petals; anahata two interlaced triangles of twelve; vishuddhi a nectar drop of sixteen; ajna a circle bearing Om with two great petals; bindu a crescent with a tiny circle; sahasrara a thousand-petalled circle. Building each image slowly, centre by centre, is concentration training of a high order — the mind is given detailed, meaningful work, and steadiness follows the work.

Why draw at all? Because vague attention wanders, and detailed attention stays. A practitioner who can hold the image of anahata's interlaced triangles for a minute has trained a capacity that transfers to every other practice: the capacity to keep the mind on one chosen thing. The tradition adds its own reading — that the centres awaken and the current rises — and that reading is honoured here as the tradition's. The training effect needs no doctrine to be real.

Hold the map lightly and use it exactly. Lightly, because it is a map of experience, not a machine to be serviced. Exactly, because the petal counts and shapes are the discipline. When the drawing is complete, the practice asks for one final act: try to see all the centres at one glance, in their proper places — the whole spine lit at once. Whether or not the glance succeeds, the attempt gathers everything this stage has taught into a single act of attention.
            """.trimIndent(),
                    listenText = """
The chakras are centres along the spine — places where attention gathers, not machinery and not glands. The schools' schemes differ in detail, like regional editions of an old atlas. Sushumna Darshan draws each centre with inner attention: a square of four petals at the base, a crescent of six, a fiery triangle of ten, interlaced triangles of twelve, a nectar drop of sixteen, an Om of two petals, and a thousand-petalled crown. Detailed attention stays where vague attention wanders. Hold the map lightly, and use it exactly. Finally, try to see all the centres at one glance.
            """.trimIndent(),
                    listenTextHi = """
चक्र रीढ़ के साथ स्थित केंद्र हैं — वे स्थान जहाँ ध्यान एकत्र होता है, कोई मशीन या ग्रंथि नहीं। विभिन्न परंपराओं की योजनाएँ विवरण में भिन्न हैं। सुषुम्ना दर्शन प्रत्येक चक्र को आंतरिक ध्यान से बनाता है: मूल में चार पंखुड़ियों का वर्ग, छह का चंद्र, दस का अग्नि-त्रिकोण, बारह के गुँथे त्रिकोण, सोलह की अमृत-बूँद, दो पंखुड़ियों का ओम और सहस्र पंखुड़ियों का मुकुट। विस्तृत ध्यान वहीं ठहरता है जहाँ अस्पष्ट ध्यान भटकता है। मानचित्र को हल्के से धारण कीजिए, प्रयोग ठीक से कीजिए। अंत में सभी चक्रों को एक दृष्टि में देखने का प्रयास कीजिए।
            """.trimIndent(),
                    practiseTechniqueId = "sushumna_darshan",
                    practiseNote = """
Practise Sushumna Darshan for 15 minutes. Draw each centre slowly; where the image will not form, rest at its place and move on. End by attempting the single glance at the whole spine.
            """.trimIndent(),
                    reflectPrompt = """
Which centre's image held longest, and which dissolved? What does the quality of your drawing — patient or grasping — show about your attention today?
            """.trimIndent(),
                    talkId = "chakras-along-the-spine",
                    citations = listOf("topics/chakras-in-kriya.md", "techniques/satyananda/sushumna-darshan.md"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
                ),
                Lesson(
                    id = "spine-5-awareness-kriyas",
                    title = "The Awareness Kriyas — Sound, Flow, and the Offering",
                    minutes = 8,
                    read = """
The middle of the Satyananda series turns from geography to flow. Three kriyas — Nada Sanchalana, Pawan Sanchalana and Shabda Sanchalana — conduct sound and breath through the passages you have learned: awareness and the ujjayi breath ascend the frontal passage and descend the spinal, with the sound of Aum or the syllables So and Ham carried along the route. They are beautiful, exact practices — and they are described in this lesson rather than guided in this app, for a reason that must be stated plainly: each is performed throughout in khechari mudra, the folded-tongue seal, and Nada Sanchalana adds breath retention and an explosive Aum exhalation. Khechari is an advanced component the classical texts place under a guru's instruction. This app describes these kriyas so the map is complete, and leaves their teaching to teachers.

What can be guided, and is, are the series' awareness practices that need no seal and no retention. Prana Ahuti — the offering — asks you to feel a divine hand resting on the head, infusing prana that travels down the spinal passage from sahasrara to mooladhara. Swaroopa Darshan stills the body like a rock until awareness shifts wholly to the breath. Utthan visualises the coiled energy at the base, the red snake trying to rise. And the series closes with Dhyana: the astral body as a point of light expanding into a golden egg, then into a body of light. These four are guided in this app, in the book's order, as a small arc of their own.

The series has an architecture worth seeing whole. Kriyas 1 to 9 are classed as pratyahara — sense-withdrawal: rotation, sound, flow, the seals. Kriyas 10 to 19 are dharana — concentration: piercing, seeing, offering, rising. Kriya 20 is dhyana — meditation itself. The book also gives the series a pace: learn the kriyas one per week, in order, under guidance; do not strain; build retention capacity gradually or not at all. An app cannot supply the guidance, so it supplies the order, the pace, and the honesty about which steps need a teacher.

Prana Ahuti, this lesson's practice, carries the series' most tender instruction: when the prana has reached mooladhara, go on immediately — do not wait to experience it a second time. The offering is received once, without grasping for repetition. That single sentence is a complete teaching on how to meet every experience in practice: receive, release, proceed. The guided session honours it — one descent, then stillness, no encore demanded.

Practise the four guided awareness kriyas across four weeks, in order, before returning to favourites. Sequence is the teacher the app can honestly provide.
            """.trimIndent(),
                    listenText = """
The middle of the Satyananda series conducts sound and breath through the passages: Nada, Pawan and Shabda Sanchalana. They are described here, not guided, because each is performed in khechari mudra — an advanced seal the texts place under a guru's instruction. What is guided are the awareness practices needing no seal: Prana Ahuti, the offering flowing down the spine; Swaroopa Darshan, the body still as a rock; Utthan, the coiled energy rising; and Dhyana, the golden egg of light. Learn them one per week, in order. Receive each experience once, without grasping for repetition.
            """.trimIndent(),
                    listenTextHi = """
सत्यानंद श्रृंखला का मध्य भाग ध्वनि और श्वास को पथों में संचालित करता है: नाद, पवन और शब्द संचालन। ये यहाँ वर्णित हैं, मार्गदर्शित नहीं, क्योंकि प्रत्येक खेचरी मुद्रा में होता है — एक उन्नत मुद्रा जिसे ग्रंथ गुरु के निर्देश में रखते हैं। जो मार्गदर्शित हैं, वे जागरूकता-अभ्यास हैं जिन्हें किसी मुद्रा की आवश्यकता नहीं: प्राण आहुति, स्वरूप दर्शन, उत्थान और ध्यान। इन्हें क्रम से, प्रति सप्ताह एक, सीखिए। प्रत्येक अनुभव को एक बार ग्रहण कीजिए, पुनरावृत्ति की लालसा के बिना।
            """.trimIndent(),
                    practiseTechniqueId = "prana_ahuti",
                    practiseNote = """
Practise Prana Ahuti for 11 minutes. One descent only: when the current reaches the base, rest in stillness without asking for it again. Notice the urge to repeat, and let it pass.
            """.trimIndent(),
                    reflectPrompt = """
Where do you grasp for a second helping of a good experience — in practice or in life? What changes when one receiving is enough?
            """.trimIndent(),
                    talkId = null,
                    citations = listOf("techniques/satyananda/satyananda-kriya-series-overview.md", "techniques/satyananda/nada-sanchalana.md", "techniques/satyananda/pawan-sanchalana.md", "techniques/satyananda/shabda-sanchalana.md", "techniques/satyananda/prana-ahuti.md"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
                ),
                Lesson(
                    id = "spine-6-gaze-and-stillness",
                    title = "Gaze and Stillness — Shambhavi and Trataka",
                    minutes = 7,
                    read = """
Two classical practices train attention through the eyes themselves. Shambhavi Mudra fixes the gaze between the eyebrows — eyes open, softly seeing outward, attention resting on the Self within, as the Gheranda Samhita puts it. The texts give no blink rule and no object; Shambhavi is a soft, sustained inward gaze, the same resting of attention that Hong-Sau uses with eyes closed. Trataka is its sterner sibling: gaze steadily, without blinking, at a small mark until tears flow, say the Hatha Yoga Pradipika and the Gheranda Samhita — and neither text names a candle, whatever modern classes assume. The candle is a modern object choice; the verses say only a small mark or target.

This app guides both, with trataka softened into a gentle adaptation: gaze at one small point, blink whenever you must, rest the eyes fully between rounds. Tears are never the goal here; steadiness is. The classical form, pursued to tears, belongs to supervised practice. Shambhavi needs no softening — it is already gentle — but both practices carry eye cautions: avoid with glaucoma or eye strain, never cross or strain the eyes, and stop if the eyes ache or burn. The attention matters, not the eye position; that sentence, repeated in the posture cards, is the safety rule and the teaching in one.

Why train the gaze at all? Because the eyes are attention's most restless servants. A gaze that can rest, unmoving, on one point for a minute has quieted the whole scanning machinery of the mind. Practitioners of Hong-Sau know the brow point as attention's home; Shambhavi makes that home literal, practised with open eyes so the stillness can eventually be carried into the waking day, eyes open, in the middle of life.

The two practices form a pair of opposites worth alternating. Trataka gazes outward at a mark until the outer world steadies. Shambhavi gazes inward until the inner world steadies. Outward steadiness and inward steadiness are, in the end, one steadiness seen from two sides — the point where the seer and the seen stop arguing.

Practise Shambhavi first, for a week, in short sittings with generous eye-rests. Add trataka when the gaze has learned softness. And carry the fruit out of the session: once a day, in an ordinary moment, let your gaze rest steadily on one thing — a tree, a cup, a face you love — and simply see it, without scanning away. That is trataka in the wild, and it is what the practice is for.
            """.trimIndent(),
                    listenText = """
Shambhavi rests the gaze between the eyebrows — eyes open, softly seeing outward, attention within. Trataka gazes steadily at one small mark; the classical texts say until tears flow, and name no candle. This app guides trataka gently: blink whenever you must, rest the eyes between rounds, steadiness is the goal. Avoid both with glaucoma or eye strain; never strain the eyes. The attention matters, not the eye position. Outward steadiness and inward steadiness are one steadiness seen from two sides.
            """.trimIndent(),
                    listenTextHi = """
शांभवी में दृष्टि भ्रूमध्य पर ठहरती है — आँखें खुली, कोमलता से बाहर देखती हुई, ध्यान भीतर। त्राटक में एक छोटे बिंदु पर स्थिर दृष्टि रहती है; ग्रंथ कहते हैं आँसू आने तक, और मोमबत्ती का नाम नहीं लेते। यह ऐप त्राटक को कोमलता से मार्गदर्शित करता है: आवश्यकता पर पलक झपकाइए, चक्रों के बीच आँखों को विश्राम दीजिए। ग्लूकोमा या नेत्र-तनाव में दोनों न करें। ध्यान महत्वपूर्ण है, आँखों की स्थिति नहीं।
            """.trimIndent(),
                    practiseTechniqueId = "shambhavi",
                    practiseNote = """
Practise Shambhavi for 5 minutes, honouring every eye-rest step. Keep the gaze soft; the moment the eyes strain, close them and rest attention at the brow point instead.
            """.trimIndent(),
                    reflectPrompt = """
Where does your gaze scatter during the day — screens, faces, exits? What happens in the mind during one full minute of steady seeing?
            """.trimIndent(),
                    talkId = null,
                    citations = listOf("techniques/classical/shambhavi-mudra.md", "techniques/classical/trataka.md", "Gheranda Samhita 3.64", "Hatha Yoga Pradipika 2.31"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
                ),
                Lesson(
                    id = "spine-7-silence-and-paravastha",
                    title = "Silence and Paravastha — From Guided Breath to Stillness",
                    minutes = 8,
                    read = """
Every practice in this app is a road to one place: stillness that no longer needs the road. The Lahiri-tradition sources name the destination Paravastha — the state after Kriya, in which, as the published accounts put it, a deep silence settles in the consciousness and in the body. Mental Pranayama, the practice that precedes it in those sources, is followed by remaining in the after-state for ten to twenty minutes. The tradition's architecture is consistent everywhere: technique, then the stillness technique makes possible, then simply remaining.

Om Japa in the Chakras, this lesson's practice, stands at that threshold. Awareness rests at each centre in turn, repeating Om mentally, the breath left natural, until attention steadies at the brow centre — the Kutastha, where the sources say stability can bring the perception of the spiritual eye. It is japa, repetition, but repetition in the service of arrival: the Om is a boat, and Paravastha is the far shore where the boat is left.

Sit in Silence, the app's silent Dhyana, is the same shore approached directly: no counting, no mantra, no control of the breath, attention resting between the eyebrows, a bowl at the threshold and a bowl at the return. The panel that shaped this app placed silence first among its selections, presented as sitting with Babaji — Kriyaba holding the screen while you sit. Guided practices prepare the sitting; the sitting itself is unadorned.

The guided-to-silent fade in this app's Adaptive Plan exists to walk you along this exact road. At first the voice accompanies every phase. Then it speaks only at the beginning and end. Then only bells mark the thresholds. Finally, silence with bells — the practice carrying itself. The fade is not the app withdrawing help; it is the tradition's own pedagogy, mechanised gently: every technique in this curriculum is designed to make itself unnecessary.

So let this lesson end the stage the way the stage ends every session: with remaining. Practise Om Japa, and when the final stillness comes, stay the full time without reaching for the phone. Notice the difference between silence you are producing and silence you are inhabiting. The first is effort; the second is Paravastha's doorway, and it opens only to those who stop knocking.
            """.trimIndent(),
                    listenText = """
Every practice is a road to one place: stillness that no longer needs the road. The Lahiri sources name it Paravastha — a deep silence settling in consciousness and body. Om Japa rests awareness at each centre with mental Om, the breath natural, until attention steadies at the brow. Sit in Silence approaches the same shore directly: no counting, no mantra, a bowl at the threshold and a bowl at the return. The guided-to-silent fade walks this road: voice at every phase, then only beginnings and endings, then only bells. Stay the full stillness. The doorway opens to those who stop knocking.
            """.trimIndent(),
                    listenTextHi = """
हर अभ्यास एक ही स्थान का मार्ग है: वह स्थिरता जिसे मार्ग की आवश्यकता नहीं रहती। लाहिड़ी-परंपरा इसे परावस्था कहती है — चेतना और शरीर में गहरा मौन। ओम-जप में चेतना मानसिक ओम के साथ प्रत्येक चक्र पर ठहरती है, श्वास स्वाभाविक रहता है, जब तक ध्यान भ्रूमध्य पर स्थिर न हो जाए। मौन में बैठना उसी तट तक सीधे पहुँचता है: न गिनती, न मंत्र, केवल आरंभ और अंत में घंटी। पूर्ण स्थिरता तक ठहरिए। द्वार उन्हीं के लिए खुलता है जो दस्तक देना बंद कर देते हैं।
            """.trimIndent(),
                    practiseTechniqueId = "om_japa_chakras",
                    practiseNote = """
Practise Om Japa in the Chakras for 15 minutes, and remain in the closing stillness for its full length. Afterwards, sit in Silence for 5 minutes without any guidance at all.
            """.trimIndent(),
                    reflectPrompt = """
What is the difference, in your own experience, between silence you produce and silence you inhabit? Which one visited you today?
            """.trimIndent(),
                    talkId = null,
                    citations = listOf("techniques/lahiri-tradition/om-japa-in-the-chakras.md", "techniques/lahiri-tradition/mental-pranayama-and-paravastha.md"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
                )
            ),
            lockedTitles = listOf("Antar Naad — Mantra, Mudra, and the Full Moon", "Prana and the Five Winds", "The Central Channel — Ida, Pingala, and Sushumna", "Chakras Along the Spine — A Map, Not a Machine", "The Awareness Kriyas — Sound, Flow, and the Offering", "Gaze and Stillness — Shambhavi and Trataka", "Silence and Paravastha — From Guided Breath to Stillness")
        ),
        LearnStage(
            id = "stage-4-the-lineage",
            title = "The Lineage",
            subtitle = "The teachers and schools behind the practice, told plainly and in their own terms.",
            premium = true,
            lessons = listOf(
                Lesson(
                    id = "lineage-1-patanjali",
                    title = "Patanjali's Kriya — Discipline, Study, Surrender",
                    minutes = 7,
                    read = """
Before Kriya was a spinal technique, it was a definition. In the Yoga Sutras, Patanjali writes: tapah-svadhyaya-ishvara-pranidhanani kriya-yogah — discipline, self-study and surrender to the Divine constitute Kriya Yoga. Its purpose, he adds, is to weaken the afflictions that bind consciousness and to ripen the mind for samadhi. This is the oldest definition we must reckon with, and it names no breathing technique at all.

Hold the three threads separately. Tapas is willing discipline: the heat of effort freely chosen — rising for the morning sit, keeping the small promise. Svadhyaya is honest study: of scripture, and of oneself — the diary, the weekly introspection, the refusal to lie about one's motives. Ishvara-pranidhana is surrender: offering the act and its fruit to the Divine instead of clutching at results. The three correct one another. Discipline without study becomes rigidity. Study without discipline becomes commentary. Either without surrender becomes grasping, and grasping is the affliction itself.

Patanjali's definition gives this app its test, stated in Stage 1 and worth restating at the summit of the curriculum: a person who works with discipline, studies herself honestly and acts without grasping is practising Kriya Yoga in Patanjali's sense, even before any special technique. And a person who moves breath mechanically while the mind schemes and strains is mostly doing exercise. The technique matters; the spirit inside it matters more. Every guided session in this app is, by this measure, only half the practice. The other half is how you meet your work, your family and your failures between sittings.

The Yoga Sutras also supply the tradition's most quoted sentence on the whole enterprise: yoga is the stilling of the movements of consciousness. Kriya Yoga, in Patanjali's architecture, is the preparatory path that makes that stilling possible for minds not yet able to simply stop. It is, in other words, a path designed for householders and beginners — for people whose minds move. The ancient definition and the modern app agree on the audience.

Practise the definition directly this week. Choose one act of tapas: the sit you keep even when inconvenient. One act of svadhyaya: the diary entry that tells the truth. One act of surrender: a result you release without rehearsing it. Then sit for Meditation Basics — pray, release tension, watch the breath — and notice that the oldest Kriya and the newest session are the same shape: effort, honesty, offering.
            """.trimIndent(),
                    listenText = """
Patanjali defined Kriya Yoga as three threads: tapas, willing discipline; svadhyaya, honest self-study; and ishvara-pranidhana, surrender of the act and its fruit. Its purpose is to weaken the afflictions and ripen the mind for stillness. Discipline without study becomes rigidity; study without discipline becomes commentary; either without surrender becomes grasping. A person who works with discipline, studies honestly and acts without grasping is practising Kriya Yoga, even before any technique. This week: one act of discipline, one of honest study, one of surrender — then sit, and notice the same shape.
            """.trimIndent(),
                    listenTextHi = """
पतंजलि ने क्रिया योग को तीन सूत्रों से परिभाषित किया: तप — स्वेच्छा से अनुशासन; स्वाध्याय — ईमानदार आत्म-अध्ययन; और ईश्वर-प्रणिधान — कर्म और फल का समर्पण। इसका उद्देश्य क्लेशों को दुर्बल करना और मन को स्थिरता के लिए परिपक्व करना है। अध्ययन के बिना अनुशासन कठोरता बनता है; अनुशासन के बिना अध्ययन केवल टिप्पणी; और समर्पण के बिना दोनों आसक्ति बनते हैं। जो व्यक्ति अनुशासन से कार्य करता है, ईमानदारी से अध्ययन करता है और बिना आसक्ति के कर्म करता है, वह किसी तकनीक से पहले ही क्रिया योग का अभ्यास कर रहा है।
            """.trimIndent(),
                    practiseTechniqueId = "meditation_basics",
                    practiseNote = """
Practise Meditation Basics for 10 minutes: pray, tense and release, watch the breath. Before you sit, name your one act each of discipline, study and surrender for this week.
            """.trimIndent(),
                    reflectPrompt = """
Which of the three threads is thinnest in your practice — discipline, study, or surrender? What is one concrete act that would thicken it this week?
            """.trimIndent(),
                    talkId = "patanjalis-kriya",
                    citations = listOf("topics/what-is-kriya.md", "Yoga Sutras 1.2, 2.1–2.2"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
                ),
                Lesson(
                    id = "lineage-2-lahiri",
                    title = "Lahiri Mahasaya — The Householder Teacher",
                    minutes = 8,
                    read = """
Shyama Charan Lahiri was born in 1828 into a Bengali Brahmin family, educated in Sanskrit, Persian, Urdu and English, and employed as an accountant in the British government's Military Engineering Department. He married, raised children, kept his post, and — in the lineage's account — was initiated into Kriya Yoga by Babaji in the autumn of 1861 near Ranikhet, where his work had taken him. The account tells of a golden palace materialised to free him from an old desire, of past lives remembered at the Master's touch, and of a commission: teach Kriya openly, to all who humbly ask.

What Lahiri did with the commission is the historical core around which the sacred account turns. He taught from his home in Varanasi, to householders above all, and he taught in a new way for his time: he explained the Gita and the scriptures in Bengali, the language of his listeners, and he wrote commentaries — the published record counts his commentaries and twenty-six diaries of practice and teaching. A government accountant who rose before dawn for his own sadhana, worked his office hours, and taught in the evenings: the pattern of his life is the strongest argument the tradition makes for the householder path. He did not escape his life to practise. He practised inside it, and the life became the proof.

Lahiri's teaching carried a distinctive emphasis the sources preserve: Kriya as the meeting of prana and apana, the stilling of the breath-mind, and the state after practice, Paravastha, in which he urged students to remain. His published commentaries interpret the Gita's verses through Kriya's lens — the war of Kurukshetra read as the inner struggle of the currents. Whether one receives those readings as exegesis or as poetry, they show a teacher translating an ancient text into the idiom of his students' practice, in their own tongue.

He died in 1895, leaving disciples who carried the teaching in several streams: Sri Yukteswar toward Yogananda and the West; others toward the lines that still teach in India today. The dynastic and institutional histories differ, and our knowledge base records them as the schools present them. What does not differ is the figure at the source: a householder, chosen — in the account's own words — so that the millions bound by family ties and heavy duties would take heart from one like themselves.

Sit with that sentence a moment. The revival of Kriya was entrusted to a man with a salary, a family and a commute. Every sit you keep inside a working life is in his lineage, whether or not you ever receive initiation. He is the patron of everyone practising at 5 a.m. before the household wakes.
            """.trimIndent(),
                    listenText = """
Lahiri Mahasaya was a government accountant, a husband and father, who in the lineage's account received Kriya from Babaji in 1861 and was charged to teach it openly. He taught householders from his home in Varanasi, explained the Gita in Bengali, and left commentaries and twenty-six diaries. He rose before dawn, worked his office hours, and taught in the evenings — he did not escape his life to practise; he practised inside it. He was chosen, the account says, so that the millions bound by family ties would take heart from one like themselves. Every sit you keep inside a working life is in his lineage.
            """.trimIndent(),
                    listenTextHi = """
लाहिड़ी महाशय एक सरकारी लेखाकार, पति और पिता थे, जिन्हें परंपरा के अनुसार 1861 में बाबाजी से क्रिया प्राप्त हुई और खुलकर सिखाने का आदेश मिला। उन्होंने वाराणसी के अपने घर से गृहस्थों को सिखाया, गीता को बंगला में समझाया, और टीकाएँ तथा छब्बीस दैनंदिनियाँ छोड़ीं। वे भोर से पहले उठते, कार्यालय का कार्य करते और संध्या को सिखाते — उन्होंने अभ्यास के लिए जीवन से पलायन नहीं किया; जीवन के भीतर अभ्यास किया। वे इसलिए चुने गए कि परिवार और कर्तव्यों से बँधे लाखों लोग अपने जैसे व्यक्ति से साहस पाएँ।
            """.trimIndent(),
                    practiseTechniqueId = "silence",
                    practiseNote = """
Sit in Silence for 10 minutes, in Lahiri's honour, at the edge of your working day — before the household wakes or after it sleeps. Let the sit be short, honest, and kept.
            """.trimIndent(),
                    reflectPrompt = """
Lahiri kept a job, a family and a dawn practice. What is the exact shape of that faithfulness inside your own schedule — and what is the smallest version of it you can keep daily?
            """.trimIndent(),
                    talkId = "lahiri-the-householder-teacher",
                    citations = listOf("topics/history-of-the-lineage.md", "techniques/lahiri-tradition/lahiri-commentaries-and-diaries.md", "Paramahansa Yogananda, Autobiography of a Yogi"),
                    accessTag = "PUBLIC-DESCRIBED",
                    closedDoor = false
                ),
                Lesson(
                    id = "lineage-3-yukteswar",
                    title = "Sri Yukteswar — The Holy Science and East–West Harmony",
                    minutes = 7,
                    read = """
Swami Sri Yukteswar Giri — born Priya Nath Karar in 1855 — was Lahiri Mahasaya's disciple, an astronomer and astrologer of formidable learning, and Yogananda's guru. In the lineage's account, Babaji met him at the Kumbha Mela of 1894 and set him a task that defines his place in the story: write a book showing the deep harmony of the Hindu and Christian scriptures, for the West was strong in material achievement and poor in spiritual realisation, and India the reverse. The book, published in 1894, became The Holy Science.

The Holy Science is a small, dense work. It reads the scriptures of East and West side by side — the Gita and the Gospels, the Upanishads and the Revelation — arguing that beneath their different idioms the same truths about the soul's evolution are taught. It also presents Yukteswar's yuga chronology: a great cycle of ages in which human consciousness rises and falls, and in which — his calculations held — the world had entered an ascending age of energy and awakening. Receive the chronology as his teaching, held in reverence by the lineage; historians and astronomers read the yuga literature differently, and the honest app keeps both labels visible.

Yukteswar's manner as a teacher is preserved in Yogananda's account: precise, unsparing, almost scientific in temper — a guru who corrected his disciple's every imprecision and demanded that spiritual claims survive daylight. 'Wisdom is the greatest cleanser,' he is quoted as saying; and his hermitage at Puri and Serampore trained Yogananda for a decade before sending him West. The East–West harmony he wrote about, he also enacted: an Indian monk, trained in astronomy, preparing a disciple to lecture in Boston.

He died in 1936 at Puri. His place in this curriculum is the bridge: Lahiri gave Kriya to the householder; Yukteswar gave it a philosophy that could travel. When this app labels a claim as the tradition's and an effect as evidenced, it is working in Yukteswar's spirit — reverence and rigour in one hand.

Practise the bridge in your own reading this week: take one verse of the Gita and one saying of Jesus, and sit with what they share before you argue with what divides them. Then sit in silence, and let harmony be an experience before it is a thesis.
            """.trimIndent(),
                    listenText = """
Sri Yukteswar, Lahiri's disciple and Yogananda's guru, was commissioned in the lineage's account to write a book showing the harmony of Hindu and Christian scriptures. The Holy Science reads the Gita and the Gospels side by side, and presents his teaching of the great ages of consciousness. His manner was precise and unsparing — a guru who demanded that spiritual claims survive daylight. Lahiri gave Kriya to the householder; Yukteswar gave it a philosophy that could travel. When this app labels claims and evidence separately, it works in his spirit.
            """.trimIndent(),
                    listenTextHi = """
श्री युक्तेश्वर — लाहिड़ी के शिष्य और योगानंद के गुरु — को परंपरा के अनुसार हिंदू और ईसाई शास्त्रों की सामंजस्यता दिखाने वाली पुस्तक लिखने का कार्य मिला। 'द होली साइंस' गीता और सुसमाचारों को साथ-साथ पढ़ती है। उनका स्वभाव सटीक और कठोर था — ऐसे गुरु जो माँग करते थे कि आध्यात्मिक दावे दिन के प्रकाश में टिकें। लाहिड़ी ने क्रिया गृहस्थ को दी; युक्तेश्वर ने उसे यात्रा करने योग्य दर्शन दिया। जब यह ऐप दावों और प्रमाणों को अलग-अलग चिह्नित करता है, तो वह उनकी ही भावना में कार्य करता है।
            """.trimIndent(),
                    practiseTechniqueId = "silence",
                    practiseNote = """
Read one Gita verse and one saying of Jesus, then Sit in Silence for 10 minutes. Let the harmony be felt before it is argued.
            """.trimIndent(),
                    reflectPrompt = """
Where in your life do two of your own worlds — work and practice, East and West, reason and devotion — need a bridge rather than a winner?
            """.trimIndent(),
                    talkId = "yukteswar-the-holy-science",
                    citations = listOf("topics/history-of-the-lineage.md", "Sri Yukteswar, The Holy Science (1894)", "Paramahansa Yogananda, Autobiography of a Yogi"),
                    accessTag = "PUBLIC-DESCRIBED",
                    closedDoor = false
                ),
                Lesson(
                    id = "lineage-4-yogananda",
                    title = "Yogananda — Bringing Kriya to the West",
                    minutes = 8,
                    read = """
Mukunda Lal Ghosh was born in Gorakhpur in 1893, met Sri Yukteswar in 1910, and took monastic vows as Yogananda in 1915. In 1920 he sailed to Boston as India's delegate to an international congress of religious liberals, and — in the account he preserved — Babaji came to him in Calcutta before the sailing with the words this app loves best: follow the behest of your guru and go to America; fear not, you shall be protected. He founded Self-Realization Fellowship in Los Angeles, lectured across America for three decades, and in 1946 published Autobiography of a Yogi, the book through which most of the world met Babaji, Lahiri and Yukteswar.

Yogananda's gift to the West was structure. Where Lahiri taught householders in his home, Yogananda built a curriculum that could cross an ocean: home-study Lessons, arriving by post, preparing the student over months — energisation of the body, the Hong-Sau technique of concentration, the Aum technique of meditation — before application for Kriya initiation. The preparatory techniques were published openly, Hong-Sau in full; the initiated Kriya was not. That architecture — open preparation, transmitted initiation — is the direct ancestor of this app's own boundary, and Stage 1's seventh lesson explained it from the inside.

His prose did the rest. Autobiography of a Yogi taught a generation of Western readers to take Indian spirituality seriously as a lived science rather than an exotic curiosity, and it remains, for many, the door. The tradition's claims in it — Babaji's deathlessness, the miracles, the ancient pedigree of Kriya reaching back to Krishna and Patanjali — are received here as the tradition's testimony. Historians trace the modern movement to the nineteenth-century revival around Lahiri. Both labels stay visible; Yogananda himself, who wrote that truth is not afraid of questions, would not have feared the labelling.

He died in Los Angeles in 1952, at a banquet in honour of the Indian ambassador, having spoken of India and America as two halves of one world. The Lessons continue through SRF in the West and YSS in India; Ananda, founded by his disciple Kriyananda, teaches the same preparation in its own courses. The app you are holding is a small, honest tributary of the river he dug: preparation, concentration, stillness — and a closed door where he himself closed it.

Practise Hong-Sau this week as he taught it: at least ten minutes, the breath uncontrolled, the mind returned gently. It is the one technique of his path given whole to the world, and it is enough to change a life.
            """.trimIndent(),
                    listenText = """
Yogananda sailed to America in 1920 and founded Self-Realization Fellowship. His gift was structure: home-study Lessons preparing the student over months — energisation, Hong-Sau concentration, Aum meditation — before application for Kriya initiation. The preparation was published openly; the initiated Kriya was not. His Autobiography of a Yogi carried Babaji, Lahiri and Yukteswar to the world. He died in 1952, having spoken of India and America as two halves of one world. Practise Hong-Sau as he taught it: ten minutes, the breath uncontrolled, the mind returned gently.
            """.trimIndent(),
                    listenTextHi = """
योगानंद 1920 में अमेरिका गए और सेल्फ़-रियलाइज़ेशन फ़ेलोशिप की स्थापना की। उनका उपहार संरचना था: गृह-अध्ययन पाठ, जो महीनों तक विद्यार्थी को तैयार करते — ऊर्जाकरण, हांग-सॉ एकाग्रता, ओम ध्यान — फिर क्रिया दीक्षा के लिए आवेदन। तैयारी खुलकर प्रकाशित हुई; दीक्षित क्रिया नहीं। उनकी 'योगी कथामृत' बाबाजी, लाहिड़ी और युक्तेश्वर को संसार तक ले गई। 1952 में उनका देहावसान हुआ। हांग-सॉ का अभ्यास उनकी शिक्षा अनुसार कीजिए: दस मिनट, श्वास अनियंत्रित, मन कोमलता से वापस।
            """.trimIndent(),
                    practiseTechniqueId = "hong_sau",
                    practiseNote = """
Practise Hong-Sau for 15 minutes — longer than the minimum, as the teachers recommend. Let the pauses lengthen of their own accord; do not prolong them by will.
            """.trimIndent(),
                    reflectPrompt = """
Yogananda built a curriculum that could cross an ocean. What structure — a time, a place, a sequence — would let your practice survive your busiest season?
            """.trimIndent(),
                    talkId = null,
                    citations = listOf("topics/history-of-the-lineage.md", "techniques/yogananda-lineage/kriya-yoga-path-overview.md", "Paramahansa Yogananda, Autobiography of a Yogi"),
                    accessTag = "PUBLIC-DESCRIBED",
                    closedDoor = false
                ),
                Lesson(
                    id = "lineage-5-schools",
                    title = "The Schools of Kriya — Many Families, One Word",
                    minutes = 8,
                    read = """
The word kriya names a family, not a single practice, and this lesson walks the family home by home. Our knowledge base catalogued 243 techniques, sets and practices across seven traditions. They share a name and a reverence. They are not the same practice, and no honest teacher blurs them into one.

The Yogananda lineage — SRF and YSS, and Ananda — prepares the student through Lessons toward initiation: energisation, Hong-Sau, Aum meditation, then the initiated Kriya Pranayama with its companion practices. Preparation is public; initiation is transmitted. The wider Lahiri tradition, descending through Lahiri's many disciples, teaches in its own seminars and stages: the published sources describe four stages of Kriya, First Kriya with its components — Kriya Pranayama in Lahiri's form, Talabya, Maha Mudra, Navi Kriya, Yoni Mudra, Om Japa in the chakras — and higher Kriyas that are described publicly but given by teachers. Where those sources publish procedures openly, this app may draw on them with attribution, as it does for Om Japa; where they describe without detailing, the app describes.

The Satyananda or Bihar School teaches a tantric system of twenty kundalini kriyas, published in full procedural detail in Kundalini Tantra — the series this curriculum's Stage 3 walks through, from Chakra Anusandhana to the golden-egg Dhyana. The classical texts — Hatha Yoga Pradipika, Gheranda Samhita, Shiva Samhita — contribute some forty-five named practices: shatkarmas, mudras and bandhas, verse-cited and public for centuries. The Kundalini tradition of Yogi Bhajan catalogues ninety-three published kriya sets and meditations, of which this app guides the breath and mantra foundations. Babaji's Kriya Yoga in the Govindan line presents one hundred and forty-four kriyas in five phases — hatha, kundalini pranayama, dhyana, mantra, bhakti — a Siddha-tradition system labelled as its own, not shared by SRF. And other lines — the Kriya Yoga Institute of Hariharananda's successors, the Haidakhan Babaji teachings, the academic history of the word itself — complete a census no single school would draw.

Why teach the census? Because confusion between families is the commonest source of error in this field. A practice that is public in one family may be initiation-only in another — Maha Mudra is a published classical seal and also a lineage-gated teaching in the Yogananda path, and both facts are true in their homes. The access tags in this app exist to keep the homes distinct: PUBLIC-DETAILED may be guided, PUBLIC-DESCRIBED may be taught about, INITIATION-ONLY is honoured at a closed door. The tags are the safety pipeline, and the census is its map.

Practise Sat Kriya after this lesson and feel the families distinctly: this is 3HO's essential practice, not Lahiri's Kriya, and its power does not need borrowed pedigree. Knowing whose house each practice lives in is a form of respect — for the teachers, and for your own intelligence.
            """.trimIndent(),
                    listenText = """
The word kriya names a family, not one practice. The Yogananda lineage prepares students through Lessons toward initiation. The wider Lahiri tradition teaches four stages, with First Kriya's components published and higher Kriyas given by teachers. The Satyananda school publishes twenty kundalini kriyas in full. The classical texts contribute forty-five named practices. The Kundalini tradition catalogues ninety-three sets. The Govindan line presents one hundred and forty-four kriyas in five phases. A practice public in one family may be initiation-only in another — the access tags keep the homes distinct. Knowing whose house each practice lives in is a form of respect.
            """.trimIndent(),
                    listenTextHi = """
'क्रिया' शब्द एक परिवार का नाम है, एक अभ्यास का नहीं। योगानंद-परंपरा पाठों द्वारा विद्यार्थियों को दीक्षा के लिए तैयार करती है। व्यापक लाहिड़ी-परंपरा चार चरण सिखाती है। सत्यानंद विद्यालय बीस कुंडलिनी क्रियाएँ पूर्ण विवरण सहित प्रकाशित करता है। शास्त्रीय ग्रंथ पैंतालीस अभ्यास देते हैं। कुंडलिनी परंपरा तिरानवे सेट सूचीबद्ध करती है। गोविंदन-परंपरा पाँच चरणों में एक सौ चवालीस क्रियाएँ प्रस्तुत करती है। एक परिवार में सार्वजनिक अभ्यास दूसरे में दीक्षा-केवल हो सकता है — पहुँच-चिह्न घरों को अलग रखते हैं।
            """.trimIndent(),
                    practiseTechniqueId = "sat_kriya",
                    practiseNote = """
Practise Sat Kriya for 5 minutes, then rest fully. In your diary, name its family and its source correctly — 3HO's essential practice, from The Aquarian Teacher — as an act of respect.
            """.trimIndent(),
                    reflectPrompt = """
Which family's approach draws you most — the Lessons path, the Satyananda series, the classical texts, the Kundalini sets? What in you recognises itself there?
            """.trimIndent(),
                    talkId = "many-schools-one-word",
                    citations = listOf("INDEX.md (Kriya Knowledge Base census)", "techniques/yogananda-lineage/kriya-yoga-path-overview.md", "techniques/lahiri-tradition/lahiri-four-stages-overview.md", "techniques/satyananda/satyananda-kriya-series-overview.md", "techniques/govindan-siddha/govindan-144-kriya-framework-overview.md"),
                    accessTag = "PUBLIC-DESCRIBED",
                    closedDoor = false
                ),
                Lesson(
                    id = "lineage-6-karma",
                    title = "Karma and Kriya — Action, Consequence, Freedom",
                    minutes = 7,
                    read = """
Kriya and karma share a root — kri, to do — and the tradition insists the kinship is the teaching. Karma is action and its consequence: every act plants a seed, and the seeds ripen into the conditions of future experience. Kriya is action performed with awareness, and its promise, in the tradition's telling, is that aware action loosens the very mechanism by which seeds bind us. The two words are the problem and the answer built from one root.

The Gita is the tradition's central text on this knot. Its counsel to Arjuna — act, but do not clutch at the fruits of action — is Patanjali's third thread, surrender, in battlefield dress. Yogananda's commentaries read the Gita's war as the inner struggle of the currents; Lahiri's commentaries do the same. Both readings make the same practical point: the battlefield is not elsewhere. The consequences you meet each day are the ripening of seeds, and the actions you choose each day are new planting. Practice works at the planting end.

How, exactly, does the tradition say Kriya loosens karma? In the lineage's teaching, the breath and the mind are bound together: restless breath, restless mind, and a restless mind acts from habit and craving, planting more of the same. Still the breath and the mind stills; a stilled mind acts from clarity, and its actions carry less binding force. Yogananda's published description of Kriya Pranayama — the life energy revolving around the spinal centres — is framed in this economy: each revolution is said to burn the seeds of past karma and hasten evolution. Receive the mechanism as the tradition's teaching; the observable half is yours to test: a person who sits daily acts differently by the third month, and different actions ripen differently.

The householder's version of this teaching is the one this app serves. You cannot stop acting — family, work and duty see to that. You can change the quality of the acting: discipline in the act, honesty about its motives, surrender of its fruit. That is Patanjali's Kriya, the Gita's karma yoga, and the whole of Stage 1's first lesson, now seen from the far end of the curriculum. The circle closes: action with awareness was the first definition, and it is also the last.

Practise Come Back to Yourself after this lesson — the in-the-moment recentering for when a comment lands wrong or an old thought surfaces. That small practice is karma yoga at street level: the seed of reaction noticed before it is planted, and a different act chosen instead.
            """.trimIndent(),
                    listenText = """
Kriya and karma share one root: to do. Karma is action and its consequence; Kriya is action performed with awareness. The Gita's counsel — act, but do not clutch at the fruits — is surrender in battlefield dress. The tradition teaches that restless breath and restless mind act from habit and plant more of the same, while a stilled mind acts from clarity. You cannot stop acting; you can change the quality of the acting: discipline, honesty, surrender. That was the first definition of this curriculum, and it is also the last.
            """.trimIndent(),
                    listenTextHi = """
क्रिया और कर्म एक ही धातु से हैं: करना। कर्म क्रिया और उसका परिणाम है; क्रिया सजगता से किया गया कर्म है। गीता का उपदेश — कर्म करो, पर फल से आसक्ति न रखो — समर्पण ही है। परंपरा कहती है कि अशांत श्वास और अशांत मन आदत से कर्म करते हैं और वैसा ही बोते हैं, जबकि स्थिर मन स्पष्टता से कर्म करता है। आप कर्म रोक नहीं सकते; कर्म की गुणवत्ता बदल सकते हैं: अनुशासन, ईमानदारी, समर्पण। यही इस पाठ्यक्रम की पहली परिभाषा थी, और यही अंतिम भी है।
            """.trimIndent(),
                    practiseTechniqueId = "come_back",
                    practiseNote = """
Practise Come Back to Yourself for 5 minutes. Then, once today, use it in the wild: when a reaction rises, take the four breaths before you answer, and note what changed.
            """.trimIndent(),
                    reflectPrompt = """
Which of your recurring reactions plants the same seed most often? What would the aware version of that act look like — discipline, honesty, surrender?
            """.trimIndent(),
                    talkId = "karma-and-kriya",
                    citations = listOf("topics/karma-and-kriya.md", "Bhagavad Gita 2.47, 2.40"),
                    accessTag = "PUBLIC-DETAILED",
                    closedDoor = false
                ),
                Lesson(
                    id = "lineage-7-closed-door",
                    title = "The Closed Door — Initiation-Only Practices, Honoured",
                    minutes = 7,
                    read = """
This final lesson is a closed door, and it is the most important lesson in the curriculum. Behind it stand the practices this app will never guide: the Aum Technique, Kriya Pranayama, Mahamudra, Navi Kriya and Jyoti Mudra of the Yogananda path; the higher Kriyas of the Lahiri tradition, including the advanced Thokar practices; the initiation-only elements of the Govindan framework; and, by this app's own safety rule, the advanced classical practices of retention, bandha and shatkarma, and the khechari seal on which some published kriyas depend. For each, the app tells you what it is, why it is not guided, and how it is properly learned. Nothing is teased. Premium changes nothing: the door is closed to everyone equally, which is how you know it is a door and not a shop.

The reasons are layered, and each layer is sufficient alone. The tradition's own rule: Kriya Pranayama is given at initiation after a preliminary period of study and practice — about eight months of Lessons study by YSS's account — and Ananda explicitly declines to publish the Aum Technique's how-to, saying it is best learned from a qualified instructor in person. Safety: Jyoti Mudra involves pressure at the eyes; the bandhas are retention practices; shatkarmas are physical procedures. Accuracy: published counts for Navi Kriya conflict between sources, and guiding it would mean teaching an initiation technique from contested numbers. And transmission: Kriya is given heart to heart, as it was given to Lahiri. An app can prepare, inform and accompany. It cannot initiate, and pretending otherwise would be the one true betrayal available to it.

Notice what the closed door gives you, since it gives more than it withholds. It gives you the shape of the whole path: energisation, concentration, meditation, and at last the initiated Kriya — so that when you practise Hong-Sau you know where you stand and what the road ahead actually looks like. It gives you a reason to find a teacher, which is the tradition's own intended outcome for sincere students. And it gives you protection from the internet's leaked manuals, which this app deliberately never used: a practice torn from its transmission is not the practice, whatever its steps claim to be.

If the path calls to you, the road is clear and unhurried. Study through the SRF/YSS Lessons or Ananda's Kriya preparation courses; establish the preparatory techniques with a teacher's guidance; in time, apply for initiation. Or walk the Lahiri-tradition lines through their own teachers and seminars. Or study the Satyananda series with a Bihar School teacher, one kriya per week as the book directs. The app will keep you company on every step it honestly can: the sitting, the breath, the curriculum, the calendar, the diary.

You have completed the curriculum. What remains is the curriculum's whole point: sit tomorrow. The door ahead is closed, and the door behind you — the one into your own stillness — stands open every morning. Walk through the open one daily, and let the closed one teach you reverence. That is the last lesson, and it is enough.
            """.trimIndent(),
                    listenText = """
This final lesson is a closed door, and it is the most important in the curriculum. Behind it stand the practices this app will never guide: the Aum Technique, Kriya Pranayama, Mahamudra, Navi Kriya, Jyoti Mudra, the higher Kriyas, and the advanced classical practices of retention and cleansing. The lineage's own teachers decline to publish their steps; some involve pressure at the eyes or long retentions; some published counts conflict. Kriya is transmitted, not assembled. This app can prepare and accompany you; it cannot initiate you. If the path calls, study through the Lessons and find a teacher. And sit tomorrow — the door into your own stillness stands open every morning.
            """.trimIndent(),
                    listenTextHi = """
यह अंतिम पाठ एक बंद द्वार है, और पाठ्यक्रम का सबसे महत्वपूर्ण पाठ है। इसके पीछे वे साधनाएँ हैं जिन्हें यह ऐप कभी मार्गदर्शित नहीं करेगा: ओम तकनीक, क्रिया प्राणायाम, महामुद्रा, नाभि क्रिया, ज्योति मुद्रा, उच्च क्रियाएँ और उन्नत शास्त्रीय अभ्यास। परंपरा के अपने गुरु इनके चरण प्रकाशित नहीं करते। क्रिया संचारित होती है, जोड़ी नहीं जाती। यह ऐप आपको तैयार कर सकता है और साथ दे सकता है; दीक्षा नहीं दे सकता। यदि पथ बुलाए, तो पाठों से अध्ययन कीजिए और गुरु खोजिए। और कल बैठिए — आपकी अपनी स्थिरता का द्वार हर सुबह खुला है।
            """.trimIndent(),
                    practiseTechniqueId = null,
                    practiseNote = """
No guided practice with this lesson. Read the info entries in the Practice section — Aum Technique, Kriya Pranayama, Mahamudra, Navi Kriya, Jyoti Mudra, Khechari, the Bandhas, Shatkarma and Sodarshan — and sit in silence for five minutes with what they teach about the shape of the path.
            """.trimIndent(),
                    reflectPrompt = """
What is your honest response to a teaching that cannot be downloaded — impatience, relief, reverence? If you were to seek a teacher, what would the first small step be, and when will you take it?
            """.trimIndent(),
                    talkId = null,
                    citations = listOf("techniques/yogananda-lineage/kriya-pranayama.md", "techniques/yogananda-lineage/aum-technique.md", "techniques/lahiri-tradition/third-kriya-advanced-thokar.md", "techniques/classical/khechari.md", "techniques/classical/maha-bandha.md"),
                    accessTag = "INITIATION-ONLY",
                    closedDoor = true
                )
            ),
            lockedTitles = listOf("Patanjali's Kriya — Discipline, Study, Surrender", "Lahiri Mahasaya — The Householder Teacher", "Sri Yukteswar — The Holy Science and East–West Harmony", "Yogananda — Bringing Kriya to the West", "The Schools of Kriya — Many Families, One Word", "Karma and Kriya — Action, Consequence, Freedom", "The Closed Door — Initiation-Only Practices, Honoured")
        )
    )

    fun lessonById(id: String): Lesson? =
        stages.asSequence().flatMap { it.lessons }.firstOrNull { it.id == id }

    /** Lessons of one stage, in curriculum order (empty for unknown stage). */
    fun lessonsByStage(stageId: String): List<Lesson> =
        stages.firstOrNull { it.id == stageId }?.lessons ?: emptyList()

    /** Every lesson in curriculum order, Stage 1 first. */
    fun allLessons(): List<Lesson> = stages.flatMap { it.lessons }

    /** The stage a lesson belongs to, or null. */
    fun stageOf(lessonId: String): LearnStage? =
        stages.firstOrNull { stage -> stage.lessons.any { it.id == lessonId } }

    /** True when [lesson] is behind the Premium gate right now. */
    fun isLocked(lesson: Lesson): Boolean =
        (stageOf(lesson.id)?.premium == true) && !PremiumGate.premiumUnlocked

    /** Next lesson after [completedIds] in curriculum order, or null when finished. */
    fun nextLesson(completedIds: Set<String>): Lesson? =
        allLessons().firstOrNull { it.id !in completedIds }
}
