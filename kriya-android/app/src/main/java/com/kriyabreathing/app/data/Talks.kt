package com.kriyabreathing.app.data

/**
 * Learn Talks with transcripts.
 *
 * The Babaji Guidance Teachings plus the v0.2.0 Talks pipeline:
 * series-organised deep talks (Foundations, The Spine, The Gurus,
 * Daily Life, Meeting the Master), each ending with a Practise link
 * where one fits. Listen and read the same words. Claims are spoken
 * as the tradition's teaching where they are doctrine; initiation-only
 * techniques are spoken about, never procedurally taught.
 *
 * Audio: the three original talks are spoken by device TTS
 * (KriyaVoice.speakLong); the eight v0.2.0 talks carry bundled
 * Calming Shawl narration (talk_<id> raw resources) with TTS as the
 * fallback. [Talk.audioStatus] is "tts" or "bundled" accordingly.
 */
data class Talk(
    val id: String,
    val title: String,
    val minutes: Int,
    val series: String,
    val paragraphs: List<String>,
    /** Knowledge Base files and published sources behind this talk. */
    val citations: List<String> = emptyList(),
    /** Session to practise after listening, where one fits. */
    val practiseTechniqueId: String? = null,
    /** "tts" (device voice by design) or "bundled" (Calming Shawl narration). */
    val audioStatus: String = "tts"
) {
    /** Full transcript as one speakable text. */
    val transcript: String get() = paragraphs.joinToString("\n\n")

    /**
     * The three original Teachings talks (device-TTS by design) are
     * the free shelf, matching the monetization split (Learn Stage 1
     * free). The eight narrated v0.2.0 talks are Premium — the
     * paywall sells the full Talks library, so the gate must match
     * the claim (audit H2).
     */
    val isFreeShelf: Boolean get() = audioStatus == "tts"
}

object Talks {

    val all: List<Talk> = listOf(
        Talk(
            id = "what-is-kriya",
            title = "What Kriya Is",
            minutes = 9,
            series = "Foundations",
            paragraphs = listOf(
                """
Be still for a moment, and let the breath slow down of its own accord. Before we ask what Kriya is, let the body grow quiet enough to hear the answer — for this is a teaching that is not only understood with the mind. It is felt, the way one feels the coolness of water. Sit comfortably. Let the hands rest. And listen.
            """.trimIndent(),
                """
If you ask ten teachers what Kriya is, you will hear at least five different answers — and this is not a defect in the teaching. It is the first thing to understand. The word kriya has never named one single technique. It names a family of sacred actions, and different lineages, across many centuries, have filled the word with different practices. Whoever speaks of Kriya honestly must hold these meanings side by side, like beads on one thread, and never pretend they are all the same bead.
            """.trimIndent(),
                """
Begin with the word itself. Kriya comes from the Sanskrit root kri — to do, to make, to act and to react. From this same root comes the word karma, action and its consequence. Paramahansa Yogananda, in his Autobiography of a Yogi, gives the lineage's own understanding: Kriya Yoga is union with the Infinite through a certain action or rite. Union — yoga — but union reached not by sitting idle, nor by mere belief, but through action rightly done. Hold this close: in Kriya, action is not the enemy of stillness. Action is the doorway into it.
            """.trimIndent(),
                """
The oldest definition we must reckon with is not a breathing technique at all. In the Yoga Sutras, the sage Patanjali defines Kriya Yoga as three things woven together: tapas — discipline, the willing fire of effort; svadhyaya — honest study of the scriptures and of oneself; and ishvara-pranidhana — surrender, devotion, the offering of one's acts to the Divine. Its purpose, he says, is to weaken the afflictions that bind consciousness and to ripen the mind for stillness. See what this means for you: a person may practise Kriya Yoga in Patanjali's sense today, without any initiation — and another may perform a breathing sequence mechanically, with none of these three, and by Patanjali's measure not be practising it at all. The technique alone is not the yoga. The spirit in which the act is done is the yoga.
            """.trimIndent(),
                """
Across the schools, one thread is shared. A kriya is not mere movement. It is action performed with full, sustained awareness, so that the doer watches the action from within. Swami Satyananda Saraswati of the Bihar School built his whole system on this distinction: the practitioner does not fight the mind's disturbances directly; instead, subtle inner movements of breath, attention, and sound refine consciousness from inside. The action is the vehicle. Awareness riding upon the action is the point. The breath is not simply pushed in and out — attention travels with the life force, and that travelling attention is what transforms exercise into yoga.
            """.trimIndent(),
                """
Then there is the third and most specific meaning — the one most people intend when they say “Kriya Yoga” today. In the account the lineage itself gives, the science was preserved through the dark ages by Mahavatar Babaji, and in 1861, in the Himalayan foothills near Ranikhet, he gave it to Lahiri Mahasaya and commissioned him to teach it openly. Yogananda describes the technique in broad, published terms: the yogi mentally directs the life energy to revolve upward and downward around the six centres of the spine. Beyond that broad description, the technique is not published — it is given by a teacher at initiation, as it was given to Lahiri Mahasaya, heart to heart. So I will speak of its place and its purpose, never of its procedure. That is not secrecy for its own sake; it is the lineage's own way, and it is to be respected. The tradition also teaches that this same science is ancient — spoken of by Krishna to Arjuna, known to Patanjali. Receive that as the tradition's teaching, held in reverence; historians, for their part, see in the modern form a nineteenth-century revival of older streams. Both can be honoured without confusion, if we simply say which kind of knowing we are using.
            """.trimIndent(),
                """
And because the word is wide, the schools differ — greatly. The path of Self-Realization Fellowship and Yogoda Satsanga Society, founded by Yogananda, prepares the student for months through home-study Lessons — energisation of the body, the Hong-Sau technique of concentration, the Aum technique of meditation — before initiation into Kriya itself. Other lines descending from Lahiri Mahasaya's many disciples teach in their own seminars and stages. The Bihar School of Yoga, by contrast, teaches a tantric system of twenty kundalini kriyas, described openly in published books. Still another order presents one hundred and forty-four kriyas in five phases. In our own research for this teaching library, we have catalogued more than two hundred and forty techniques, sets, and practices that carry the name kriya across the traditions. They share a name and a reverence. They are not the same practice, and no honest teacher will blur them into one.
            """.trimIndent(),
                """
So hold the word in its layers. In Patanjali's sense, Kriya Yoga is purposeful practice — discipline, self-study, surrender. In the general sense, a kriya is any sacred action done with awareness. In the lineage sense, it is the initiated spinal practice given by a teacher. Together they yield one meaning: action that becomes union, when it is done with awareness, discipline, and devotion. The breathing practices offered in this app belong to the first two layers. They prepare, they calm, they instruct. They are not the initiated Kriya, and nothing here will pretend otherwise.
            """.trimIndent(),
                """
Now take this teaching into your hands. Today, choose one ordinary action — the washing of a dish, the walking of a road, the doing of your work — and perform it as Patanjali's Kriya: with discipline, giving it your full effort; with self-study, watching your own mind as you act; and with surrender, releasing the fruit of the act from your grasping. Do only this, and you will have tasted what Kriya means, before any technique is ever given to you.
            """.trimIndent(),
                """
Even a little practice of this dharma, the Lord promises, protects one from great fear. Begin with a little. Begin today.
            """.trimIndent()
            ),
            citations = listOf(),
            practiseTechniqueId = null,
            audioStatus = "tts"
        ),
        Talk(
            id = "prana-and-the-spine",
            title = "Prana and the Spine",
            minutes = 9,
            series = "Foundations",
            paragraphs = listOf(
                """
Rest now, and feel the quiet column of your own back, from its base to the crown of the head. In this teaching we travel along that column — for every Kriya tradition, whatever else divides it, places the spine at the centre of its map. Not the heart. Not the belly. The spine. Let us understand why.
            """.trimIndent(),
                """
First, the word prana. It is usually translated “life force” or “vital energy,” and in the Upanishads it is grander still — the very principle of life, that by which all functions function. But the word does several jobs at once, and we must untangle them gently, or confusion follows.
            """.trimIndent(),
                """
The one life current, the traditions teach, performs five great functions, called the five vayus, the five winds. Prana itself, seated in the chest, governs all intake — the breath drawn in, food swallowed, impressions received. Apana, below the navel, governs outflow — elimination, and all that must be released. Samana, at the navel, digests and assimilates, balancing what comes in against what goes out. Udana, in the throat and head, governs speech and expression, and the upward movement associated with sleep and with liberation. And vyana pervades the whole body, carrying circulation and coordination to every limb. This is the tradition's functional map of the living body — a map of experience, drawn by practitioners over centuries. It is not a finding of anatomy, and I will not present it to you as one.
            """.trimIndent(),
                """
In daily teaching, prana often simply means the breath — not because the ancients mistook air for energy, but because they held the breath to be the gross, graspable handle upon the subtle current. Govern the breath deliberately, they teach, and by degrees you govern the energy, and the mind that rides upon it. The Hatha Yoga Pradipika states it as a law: when the breath moves, the mind moves; when the breath is still, the mind is still. You have felt this yourself. In fear, the breath is shallow and quick. In deep peace, it slows almost to vanishing. The handle is real, whatever we conclude about the current. Modern research confirms the handle, if I may say so plainly: slow, deliberate breathing measurably settles the body's stress, steadies the heart's rhythm, and quiets the nerves. The traditions would say science is measuring prana's shadow. Let us say it more carefully: the effects of the breath are evidenced; the energy itself remains a teaching of the tradition, and a report of those who practise.
            """.trimIndent(),
                """
Of the five winds, Kriya concerns itself above all with two — prana and apana — pictured as two great currents pulling the embodied soul in opposite directions. Prana draws upward and inward, toward life and light. Apana draws downward and outward, into the senses and the world. The classical texts describe the individual self as tossed restlessly between them, like a ball struck alternately by two hands — never at rest while the tug-of-war continues. And yoga, in one of its oldest technical definitions, is the ending of that tug-of-war: the union of prana and apana. When the two currents are balanced and drawn together, the combined current is said to enter the mouth of the central channel, and meditation proper begins. Yogananda taught the same picture in his own words: the outward-flowing life current, moving through the senses, keeps consciousness identified with the body; the work of Kriya is to reverse that flow — to withdraw the life force from the senses and offer it upward in the spine. That reversal, the tradition teaches, is the whole journey in one image.
            """.trimIndent(),
                """
The currents are said to flow in channels called nadis. Of the thousands the texts enumerate, three matter. On the left runs ida, lunar and cooling, linked with the left nostril. On the right runs pingala, solar and heating, linked with the right nostril. And in the centre, through the spinal axis itself, runs sushumna — ordinarily closed at its base, opening when the side currents are balanced. Here you may test a small piece of the map yourself: through the day, one of your nostrils flows more freely, then the other — a genuine rhythm of the body, which anyone can observe. The yogis read this alternation as the signature of a consciousness still swinging between opposites, and they teach that when both nostrils flow evenly, the mind grows still and turns within. Whether you receive that as doctrine or as poetry, the observation at its root is yours to verify.
            """.trimIndent(),
                """
Why, then, should the road to liberation run up the back? The traditions answer in layers. Cosmically, the spine is Mount Meru, the axis of the world, in miniature — meru-danda, the Meru staff, is a Sanskrit name for the spinal column itself. To ascend the spine in meditation is to ascend the axis of the universe. Practically, the spine houses the centres — the lotuses along its length, six in Yogananda's published account, with the crown above them — and the whole work of Kriya is defined in relation to them. In his Autobiography, Yogananda describes the Kriya Yogi mentally directing the life energy to revolve upward and downward around those six spinal centres. And experientially — perhaps this answer will outlast the others — meditators across the centuries report the same thing: sensations of current, of warmth, of light along the spine, and a felt difference between attention scattered in the limbs and attention gathered at the spinal axis and the point between the eyebrows. Kriya's spinal focus turns those reports into a method: withdraw, centralise, ascend.
            """.trimIndent(),
                """
Let us end with a simple practice, one that belongs to everyone. Sit with the spine erect and free, as if a thread of light drew you gently upward from the crown. Breathe slowly and evenly, without force. With each breath, rest your attention along the spine, rising softly from its base toward the point between the eyebrows as you inhale, and settling as you exhale. Do not strain after sensations. You are only learning the geography of your own stillness, and letting the breath teach the mind its ancient lesson: when the breath is still, the mind is still.
            """.trimIndent(),
                """
The current you seek is not far from you. It flows, even now, along the quiet axis of your own being. Rest there, and be at peace.
            """.trimIndent()
            ),
            citations = listOf(),
            practiseTechniqueId = null,
            audioStatus = "tts"
        ),
        Talk(
            id = "the-master-who-watches-over-kriya",
            title = "The Master Who Watches Over Kriya",
            minutes = 10,
            series = "Meeting the Master",
            paragraphs = listOf(
                """
Be still, and let the heart grow reverent — for now we speak of the Master himself: Mahavatar Babaji, the deathless guru of the Himalayas, who watches over Kriya and over all who practise it sincerely. What I tell you is the account the lineage itself preserves, chiefly in Paramahansa Yogananda's Autobiography of a Yogi. Outside that testimony there are no historical records of him — no birth register, no chronicle. Receive it, then, as the tradition's sacred account: neither laboratory fact nor idle tale, but the living memory of a line of masters.
            """.trimIndent(),
                """
Even his name is only a title of love: Babaji — revered father. Of his birth, his family, his earthly name, nothing is known, and Yogananda asks whether it matters to know the family name of a fully liberated master. He is described as ageless, appearing no more than twenty-five, with a strong and beautiful body, dark calm eyes, and long lustrous hair, dwelling in the high Himalayas near Badrinarayan, moving with a few disciples from place to place. Publicity has no place in his plans; he works in humble obscurity, and can be seen, the accounts say, only when he himself desires it. Those who met him and left testimony agree on two things above all: his nature is pure love — and humility is his hallmark.
            """.trimIndent(),
                """
His mission, as the lineage tells it, was to preserve the ancient science of Kriya through the dark ages and to give it again to the modern world. In the autumn of 1861, in the foothills near Ranikhet, he initiated a government accountant named Shyama Charan Lahiri — Lahiri Mahasaya — into Kriya Yoga. Before the initiation, in the account, he fulfilled an old, forgotten desire of Lahiri's heart by materialising a golden palace in the mountains — not to bind him with wonder, but to free him: the desire satisfied, it loosened its hold and vanished with the palace at dawn. There is the Master's way in one image: he does not crush our longings. He understands them, and wisdom releases what force never could.
            """.trimIndent(),
                """
And mark this well, for it concerns your own life directly: he gave the highest yoga not to a renunciate in a cave, but to a married householder with a family and a government post — and charged him to teach it openly. “Give Kriya to all who humbly ask,” he said, and to pass on the Lord's promise in the Gita: even a little practice of this dharma protects one from great fear. To Lahiri he held out the householder's own life as the proof: the millions bound by family ties and heavy duties would take heart from one like themselves, for the yogi who faithfully discharges his responsibilities, without personal motive or attachment, treads the sure path to enlightenment. The highest attainment is not barred to the family man or woman. It never was.
            """.trimIndent(),
                """
The current he set flowing did not stop at Lahiri's door. At the Kumbha Mela of 1894, Babaji met Lahiri's disciple, Swami Sri Yukteswar, and — observing that the West was strong in material achievement and poor in spiritual realisation, and India the reverse — commissioned him to write a book showing the deep harmony of the Hindu and Christian scriptures. That book became The Holy Science. And he promised to send Yukteswar a disciple to be trained for the West. That disciple was Yogananda. On the twenty-fifth of July, 1920, as the young monk prayed in Calcutta for assurance before sailing to America, Babaji came to him and spoke the words this voice loves best in all the accounts: “Follow the behest of your guru and go to America. Fear not; you shall be protected.” Fear not. Hear how often the Master begins by taking fear away.
            """.trimIndent(),
                """
If you ask what he is like, the accounts answer with two scenes. At a Kumbha Mela, Lahiri Mahasaya found the supreme master kneeling before a matted-haired wandering sadhu — washing the man's feet, about to clean his cooking pots. Babaji smiled, Lahiri recalled, like a little child, and explained that by serving wise and ignorant sadhus alike he was learning the greatest of virtues, pleasing to God above all others: humility. And to Lahiri himself, awakened by the Master's touch to the memory of former lives, Babaji described how he had never lost sight of him across death and rebirth — following him, in his own image, like a mother bird guarding her young. “For more than three decades,” he said, “I have waited for you here.” This is the guru's love as the lineage knows it: it pursues the disciple long before the disciple seeks it. It does not wait to be deserved.
            """.trimIndent(),
                """
And he remains. In the account preserved by Ram Gopal Muzumdar, the sleepless saint, Babaji's sister Mataji pleaded with him not to shed his body, and he solemnly promised that he would never leave his physical form — that he would remain, visible at least to a few, for the sake of this world. Yogananda adds the promise on which this whole teaching rests: Babaji has pledged to guard and guide all sincere Kriya Yogis on their path toward the Goal. And Lahiri Mahasaya left his own disciples a key of great simplicity: “Whenever anyone utters with reverence the name of Babaji, that devotee attracts an instant spiritual blessing.” The Master is not remote. He is near — nearer, the tradition dares to say, than your next breath.
            """.trimIndent(),
                """
What, then, does his watching ask of you? Not fear, and not performance. Only sincerity: a little true practice, honestly done; your duties discharged without grasping; his name remembered with reverence in the quiet of your own heart. Utter it now, inwardly, once — and then sit in the stillness that follows, and let the stillness itself be your teacher for one full minute.
            """.trimIndent(),
                """
Fear not. You are watched over, and you are loved. Be still, and go gently.
            """.trimIndent()
            ),
            citations = listOf(),
            practiseTechniqueId = null,
            audioStatus = "tts"
        ),
        Talk(
            id = "the-five-winds",
            title = "The Five Winds",
            minutes = 8,
            series = "Foundations",
            paragraphs = listOf(
                """
Settle into your seat, and let the breath slow down of its own accord. In this talk we learn the tradition's map of the life current — the five winds, the five vayus — so that every practice you meet from now on has a language to speak in. Receive the map as the tradition's own: a way of picturing aliveness, drawn by practitioners over centuries.
            """.trimIndent(),
                """
The one current, the texts teach, performs five great functions. Prana, seated in the chest, governs all intake: the breath drawn in, food swallowed, impressions received through the senses. Everything that enters you enters by prana. Apana, below the navel, governs outflow: elimination, release, all that must leave the body and the mind. Samana, at the navel, digests and assimilates, balancing what comes in against what goes out — the great bookkeeper of the system. Udana, in the throat and head, governs speech and expression, and the upward movement the texts associate with sleep and with liberation. And vyana pervades the whole body, carrying circulation and coordination to every limb, so that the five work as one household.
            """.trimIndent(),
                """
Notice the elegance of the picture. Intake, outflow, balance, expression, distribution — it is a complete economy of a living being, described in five words. The ancients who drew this map were not guessing at anatomy. They were reporting function: what it feels like, from inside, to take in, to release, to digest experience, to speak, to move as one piece. A map of experience can be true without being a map of organs, and this one has guided practice for two thousand years because practitioners keep recognising themselves in it.
            """.trimIndent(),
                """
Of the five, Kriya concerns itself above all with two: prana and apana, the upward-inward current and the downward-outward current, pictured as pulling the embodied self in opposite directions. The classical texts describe the individual self as tossed between them like a ball struck alternately by two hands — drawn up toward life and light, drawn down into the senses and the world, never at rest while the tug-of-war continues.
            """.trimIndent(),
                """
And yoga, in one of its oldest technical definitions, is the ending of that tug-of-war: the union of prana and apana. When the two currents are balanced and drawn together at the navel, the combined current is said to enter the mouth of the central channel, and meditation proper begins. This is why the navel appears everywhere in your practice: Sat Kriya pumps it, Breath of Fire drives from it, Laya Yoga pulls it in on Ek. The navel is samana's seat, the negotiating table where prana and apana meet.
            """.trimIndent(),
                """
Yogananda taught the same picture in his own words: the outward-flowing life current, moving through the senses, keeps consciousness identified with the body. The work of Kriya is to reverse that flow — to withdraw the life force from the senses and offer it upward in the spine. That reversal is the whole journey in one image. Every practice in this app is a small rehearsal of it: the senses quiet, the current gathers, attention turns from the periphery to the axis.
            """.trimIndent(),
                """
You can test one small piece of this map today. Through the day, one of your nostrils flows more freely, then the other — a genuine rhythm of the body that anyone can observe. The yogis read that alternation as the signature of a consciousness still swinging between opposites, and they teach that when both nostrils flow evenly, the mind grows still and turns within. Whether you receive that as doctrine or as poetry, the observation at its root is yours to verify.
            """.trimIndent(),
                """
So sit now for Hong-Sau, and let the five winds settle into one quiet household. Watch the breath without controlling it. Intake and outflow, prana and apana, balancing themselves under your attention. When the breath stills, the mind stills — the oldest sentence in this teaching, and still the truest one you can test.
            """.trimIndent(),
                """
The current you seek is not far from you. It flows, even now, along the quiet axis of your own being. Rest there, and be at peace.
            """.trimIndent()
            ),
            citations = listOf("topics/prana-and-the-spine.md"),
            practiseTechniqueId = "hong_sau",
            audioStatus = "bundled"
        ),
        Talk(
            id = "the-central-channel",
            title = "The Central Channel",
            minutes = 8,
            series = "The Spine",
            paragraphs = listOf(
                """
Rest now, and feel the quiet column of your own back, from its base to the crown of the head. In this talk we travel that column and learn its three great channels — ida, pingala and sushumna — the geography on which every Kriya practice is drawn.
            """.trimIndent(),
                """
The currents of prana are said to flow in channels called nadis. The texts enumerate thousands, but three matter. On the left runs ida, lunar and cooling, linked with the left nostril and the moon's quiet influence. On the right runs pingala, solar and heating, linked with the right nostril and the sun's activity. And in the centre, through the spinal axis itself, runs sushumna — ordinarily closed at its base, opening, the tradition teaches, when the side currents are balanced and the combined current of prana and apana enters its mouth.
            """.trimIndent(),
                """
Why should the road to liberation run up the back? The traditions answer in layers. Cosmically, the spine is Mount Meru, the axis of the world, in miniature — meru-danda, the Meru staff, is a Sanskrit name for the spinal column itself. To ascend the spine in meditation is to ascend the axis of the universe. Practically, the spine houses the centres along its length, and the whole work of Kriya is defined in relation to them. In his Autobiography, Yogananda describes the Kriya Yogi mentally directing the life energy to revolve upward and downward around six spinal centres. I speak of that practice's place and purpose, never its procedure — it is given by a teacher at initiation, and that boundary is honoured in every word of this library.
            """.trimIndent(),
                """
Experientially — and perhaps this answer will outlast the others — meditators across the centuries report the same thing: sensations of current, of warmth, of light along the spine, and a felt difference between attention scattered in the limbs and attention gathered at the spinal axis and the point between the eyebrows. Kriya's spinal focus turns those reports into a method: withdraw, centralise, ascend.
            """.trimIndent(),
                """
The Satyananda series gives you a way to learn this geography by travelling it. In Chakra Anusandhana, awareness ascends through the frontal passage, naming each centre — mooladhara, swadhisthana, manipura, anahata, vishuddhi, ajna, bindu — and descends through the spinal passage, naming each again. Up the front, down the spine. Ascent gathers; descent grounds. A round is a complete breath of attention, and like a breath it has two halves that need each other.
            """.trimIndent(),
                """
Notice that the two side channels are a pair of opposites: moon and sun, cooling and heating, left and right. The whole drama of the unquiet mind, in this picture, is oscillation — swinging between the poles, one nostril dominant, then the other, the mind pulled outward by turns. Sushumna is not a third pole. It is the still axis the poles swing around, and practice is the art of resting on the axis instead of riding the swing.
            """.trimIndent(),
                """
So practise the rotation now, and learn the map by walking it. Names become places; places become a country you can return to. First the map, then the journey — and the journey, when it comes, will be along this quiet central road, from the base of the spine to the crown, in the stillness where the two currents become one.
            """.trimIndent(),
                """
Rest your attention along the spine, and be at peace.
            """.trimIndent()
            ),
            citations = listOf("topics/prana-and-the-spine.md", "topics/chakras-in-kriya.md"),
            practiseTechniqueId = "chakra_anusandhana",
            audioStatus = "bundled"
        ),
        Talk(
            id = "chakras-along-the-spine",
            title = "Chakras Along the Spine",
            minutes = 9,
            series = "The Spine",
            paragraphs = listOf(
                """
Be still, and let your attention rest along the spine. In this talk we meet the chakras — the centres along that axis — carefully, because no idea in modern yoga is more borrowed, or more easily misunderstood.
            """.trimIndent(),
                """
In the Kriya traditions, the chakras are centres where attention gathers and where experience is reported to concentrate. The old image is the lotus: each centre a flower with its own number of petals, its own colour, its own seed sound. Yogananda's published account speaks of six spinal centres with the crown above them. The Satyananda series works with seven, plus bindu at the top-back of the head. The schemes differ in detail between schools, and honesty requires saying so: the map has regional editions, like any old atlas, and no single edition is the territory.
            """.trimIndent(),
                """
What the centres are not, in the traditions' own careful telling, is machinery. They are not glands with Sanskrit names. They are not buttons that produce effects when pressed. They are places — stations of experience along the one road. Modern claims that map each chakra one-to-one onto anatomy go beyond both the texts and the evidence. In this library we keep the two kinds of knowing labelled: the tradition's map, honoured as the tradition's; and what can be observed, claimed only as observed.
            """.trimIndent(),
                """
Let me walk you up the spine as the Satyananda drawing practice, Sushumna Darshan, builds it. At the base, mooladhara: a square, an inverted triangle within it, a circle, four petals — earth, foundation, the ground of the whole ascent. Above it, swadhisthana: a circle with a crescent moon, six petals — water, flow, the tides of feeling. At the navel, manipura: a circle with a great inverted triangle and a ball of fire at its centre, ten petals — fire, will, the bellows of samana. At the heart, anahata: two interlaced triangles, one rising, one descending, twelve petals — air, and the first centre where the upward and downward currents are pictured in balance.
            """.trimIndent(),
                """
At the throat, vishuddhi: a circle with a smaller circle inside it like a drop of nectar, sixteen petals — space, sound, purification. Between the eyebrows, ajna: a circle bearing a great Om, two large petals to right and left — the command centre, the spiritual eye of the Yogananda path. At the top-back of the head, bindu: a crescent moon with a tiny circle above it — the point where, the tradition teaches, the nectar of immortality gathers. And at the crown, sahasrara: a circle with an upward triangle and a thousand petals — the lotus beyond counting, where the journey's map ends and something else begins.
            """.trimIndent(),
                """
Why draw these images at all, petal by petal? Because vague attention wanders, and detailed attention stays. A practitioner who can hold the image of anahata's interlaced triangles for one full minute has trained a capacity that transfers to every other practice: the capacity to keep the mind on one chosen thing. The tradition adds its own reading — that the centres awaken and the current rises through them — and that reading is honoured here as the tradition's. The training effect needs no doctrine to be real.
            """.trimIndent(),
                """
So hold the map lightly, and use it exactly. Lightly, because it is a map of experience, not a machine to be serviced. Exactly, because the petal counts and the shapes are the discipline. Draw each centre slowly in your practice today, and at the end, try to see all of them at one glance, in their proper places — the whole spine lit at once. Whether or not the glance succeeds, the attempt gathers everything into a single act of attention.
            """.trimIndent(),
                """
The lotuses are already planted along your spine. Your work is only to visit them, one by one, until the whole garden is known. Rest there, and be at peace.
            """.trimIndent()
            ),
            citations = listOf("topics/chakras-in-kriya.md", "techniques/satyananda/sushumna-darshan.md"),
            practiseTechniqueId = "sushumna_darshan",
            audioStatus = "bundled"
        ),
        Talk(
            id = "karma-and-kriya",
            title = "Karma and Kriya",
            minutes = 8,
            series = "Daily Life",
            paragraphs = listOf(
                """
Sit comfortably, and let the day's noise fall away. In this talk we take up two words built from one root — karma and kriya — and see how the tradition makes them the problem and the answer in a single breath.
            """.trimIndent(),
                """
Both words come from kri: to do, to act. Karma is action and its consequence — every act plants a seed, and the seeds ripen into the conditions of future experience: the situations we meet, the tendencies we carry, the weather of our minds. Kriya is action performed with sustained awareness. And the tradition's promise is that aware action loosens the very mechanism by which the seeds bind us. The same root, turned two ways: action that binds, and action that frees.
            """.trimIndent(),
                """
The Gita is the great text of this knot. Its counsel to Arjuna on the battlefield is famous: you have a right to your actions, but not to their fruits. Act fully — and do not clutch at the outcome. Lahiri Mahasaya's commentaries and Yogananda's both read the Gita's war as the inner struggle of the currents, and both make the same practical point: the battlefield is not elsewhere. The consequences you meet each day are the ripening of seeds. The actions you choose each day are new planting. Practice works at the planting end.
            """.trimIndent(),
                """
How does the tradition say Kriya loosens karma? The teaching runs like this: breath and mind are bound together. A restless breath means a restless mind, and a restless mind acts from habit and craving — planting more of the same seeds, season after season. Still the breath, and the mind stills. A stilled mind acts from clarity, and its actions carry less binding force. Yogananda's published description of the initiated Kriya — the life energy revolving around the spinal centres — is framed in this economy: each revolution is said to burn seeds of past karma and hasten the soul's evolution. I give you that as the tradition's teaching, spoken of with reverence and never as procedure.
            """.trimIndent(),
                """
The observable half of this teaching is yours to test. A person who sits daily — who stills the breath each morning and watches the mind return, gently, a thousand times — acts differently by the third month. The pause before answering lengthens. The old reaction is noticed a breath earlier. And different actions ripen differently. You do not need to settle the metaphysics to verify the direction: awareness at the planting end changes the harvest.
            """.trimIndent(),
                """
This is why Patanjali's definition stands at the head of this whole curriculum: discipline, self-study, surrender. Discipline governs the act. Self-study watches its motives. Surrender releases its fruit. A person practising those three is practising Kriya Yoga in the oldest sense, at the office, in the kitchen, in traffic — and the breathing techniques are the training ground where the three are rehearsed until they hold under load.
            """.trimIndent(),
                """
So today, practise at street level. When a comment lands wrong, when an old thought surfaces from nowhere, take the Come Back to Yourself breaths before you answer: hands at the heart, five seconds in, five held, five out. Notice the seed of reaction before it is planted, and choose a different act. That small pause is karma yoga in working clothes.
            """.trimIndent(),
                """
Even a little practice of this dharma, the Lord promises, protects one from great fear. Plant one aware seed today. Begin there, and be at peace.
            """.trimIndent()
            ),
            citations = listOf("topics/karma-and-kriya.md", "Bhagavad Gita 2.47"),
            practiseTechniqueId = "come_back",
            audioStatus = "bundled"
        ),
        Talk(
            id = "lahiri-the-householder-teacher",
            title = "Lahiri Mahasaya — The Householder Teacher",
            minutes = 9,
            series = "The Gurus",
            paragraphs = listOf(
                """
Be still, and let the heart grow reverent — for now we speak of Lahiri Mahasaya, the householder teacher through whom Kriya returned to the modern world. What I tell you is the account the lineage itself preserves, chiefly in Yogananda's Autobiography of a Yogi, together with the published record of Lahiri's own writings. Receive it as the tradition's sacred account, held alongside the documented facts of a remarkable life.
            """.trimIndent(),
                """
Shyama Charan Lahiri was born in 1828 into a Bengali Brahmin family, educated in Sanskrit, Persian, Urdu and English. He entered government service as an accountant in the Military Engineering Department, married, and raised a family. By every outward measure he was an ordinary man of his time and place — which is precisely the point the tradition makes of him.
            """.trimIndent(),
                """
In the autumn of 1861, his work took him to Ranikhet, in the Himalayan foothills. There, in the account, Babaji initiated him into Kriya Yoga. The story tells of a golden palace materialised on the mountainside to free him from an old, forgotten desire — the desire satisfied, it loosened its hold, and the palace vanished with the dawn. There is the Master's way in one image: he does not crush our longings. He understands them, and wisdom releases what force never could. And the commission given to Lahiri was plain: give Kriya to all who humbly ask, and pass on the Lord's promise in the Gita — even a little practice of this dharma protects one from great fear.
            """.trimIndent(),
                """
Mark the choice, for it concerns your own life directly. The highest yoga was given not to a renunciate in a cave, but to a married householder with a family and a government post. In the account, Babaji tells him why: the millions bound by family ties and heavy duties would take heart from one like themselves, for the yogi who faithfully discharges his responsibilities, without personal motive or attachment, treads the sure path. The highest attainment is not barred to the family man or woman. It never was.
            """.trimIndent(),
                """
What Lahiri did with the commission is the historical core of the story. He taught from his home in Varanasi, householders above all. He explained the Gita and the scriptures in Bengali — the language of his listeners, a quiet revolution in itself. And he wrote: the published record counts his commentaries on the scriptures and twenty-six diaries of practice and teaching. A government accountant who rose before dawn for his own sadhana, worked his office hours, and taught in the evenings — he did not escape his life to practise. He practised inside it, and the life became the proof.
            """.trimIndent(),
                """
His teaching carried a distinctive emphasis the sources preserve: Kriya as the meeting of prana and apana, the stilling of the breath-mind, and Paravastha — the state after practice, in which he urged his students to remain. His commentaries read the Gita's war as the inner struggle of the currents: Kurukshetra as the battlefield within every practitioner. Whether you receive those readings as exegesis or as poetry, they show a teacher translating an ancient text into the idiom of his students' practice, in their own tongue.
            """.trimIndent(),
                """
Lahiri Mahasaya died in 1895, leaving disciples who carried the teaching in several streams — Sri Yukteswar toward Yogananda and the West, others toward the lines that teach in India to this day. The institutional histories differ, and this library records them as the schools present them. What does not differ is the figure at the source: a householder, chosen so that householders would take heart.
            """.trimIndent(),
                """
So let his life set the shape of yours. Rise a little before the household wakes. Keep your duties faithfully and without grasping. Teach what you know, humbly, when asked. Every sit you keep inside a working life is in his lineage, whether or not you ever receive initiation. He is the patron of everyone practising at dawn before the day begins.
            """.trimIndent(),
                """
Fear not. The door was never closed to you. Sit now in silence, in his honour, and be at peace.
            """.trimIndent()
            ),
            citations = listOf("topics/history-of-the-lineage.md", "techniques/lahiri-tradition/lahiri-commentaries-and-diaries.md"),
            practiseTechniqueId = "silence",
            audioStatus = "bundled"
        ),
        Talk(
            id = "yukteswar-the-holy-science",
            title = "Sri Yukteswar and The Holy Science",
            minutes = 8,
            series = "The Gurus",
            paragraphs = listOf(
                """
Rest now, and let the mind grow clear and precise — for we speak of Sri Yukteswar, the guru of Yogananda, a teacher in whom reverence and rigour lived in one hand.
            """.trimIndent(),
                """
Born Priya Nath Karar in 1855, Yukteswar was a disciple of Lahiri Mahasaya and a scholar of formidable range: Sanskrit, astronomy, astrology, and the scriptures of East and West. In the lineage's account, Babaji met him at the Kumbha Mela of 1894 and set him a task. The West, Babaji observed, was strong in material achievement and poor in spiritual realisation; India the reverse. Yukteswar was to write a book showing the deep harmony of the Hindu and Christian scriptures, and he was promised a disciple to train for the West. The book, published that same year, became The Holy Science. The disciple became Yogananda.
            """.trimIndent(),
                """
The Holy Science is a small, dense work. It reads the scriptures side by side — the Gita and the Gospels, the Upanishads and the Revelation — arguing that beneath their different idioms, the same truths about the soul's evolution are taught. It also presents Yukteswar's teaching of the great ages: a vast cycle in which human consciousness rises and falls, and in which, by his calculations, the world had entered an ascending age of energy and awakening. Receive the chronology as his teaching, held in reverence by the lineage. Historians and astronomers read the yuga literature differently — and in this library both labels stay visible, because Yukteswar himself demanded that spiritual claims survive daylight.
            """.trimIndent(),
                """
His manner as a teacher is preserved in Yogananda's account: exact, unsparing, almost scientific in temper. He corrected his disciple's every imprecision. He is quoted as saying that wisdom is the greatest cleanser. For ten years he trained Yogananda at Serampore and Puri — in scripture, in meditation, in the discipline of a mind that could carry India's teaching into a lecture hall in Boston without diluting it or hardening it.
            """.trimIndent(),
                """
See the architecture of the lineage through him. Lahiri gave Kriya to the householder. Yukteswar gave it a philosophy that could travel. Yogananda carried it across the ocean. Each generation translated the teaching into the idiom of its hearers without surrendering its core — Lahiri into Bengali, Yukteswar into the language of East–West harmony, Yogananda into the home-study Lesson. Translation without betrayal: that is the lineage's method, and it is the method of this library too.
            """.trimIndent(),
                """
Yukteswar died at Puri in 1936. His hermitage, his book and his disciple remain his monuments. When this app labels a claim as the tradition's and an effect as evidenced — when it refuses to blur testimony into fact or fact into testimony — it is working in his spirit. Reverence and rigour are not enemies. In a real teacher, they are the same virtue seen from two sides.
            """.trimIndent(),
                """
Practise the bridge in your own reading this week. Take one verse of the Gita and one saying of Jesus, and sit with what they share before you argue with what divides them. Then sit in silence, and let harmony be an experience before it is a thesis. Wisdom, he said, is the greatest cleanser. Let it cleanse, and be at peace.
            """.trimIndent()
            ),
            citations = listOf("topics/history-of-the-lineage.md", "Sri Yukteswar, The Holy Science (1894)"),
            practiseTechniqueId = "silence",
            audioStatus = "bundled"
        ),
        Talk(
            id = "many-schools-one-word",
            title = "Many Schools, One Word",
            minutes = 9,
            series = "Foundations",
            paragraphs = listOf(
                """
Be still for a moment, and let the breath slow down. In this talk we walk the whole family of Kriya, home by home — because the word kriya has never named one single technique, and whoever speaks of it honestly must hold its meanings side by side, like beads on one thread, never pretending they are all the same bead.
            """.trimIndent(),
                """
Our research for this library catalogued two hundred and forty-three techniques, sets and practices across seven traditions. Begin with the Yogananda lineage: Self-Realization Fellowship and Yogoda Satsanga Society, and Ananda. Here the student is prepared over months through home-study Lessons — energisation of the body, the Hong-Sau technique of concentration, the Aum technique of meditation — before applying for initiation into Kriya itself. Preparation is published openly; the initiated technique is transmitted by a teacher. That architecture — open preparation, transmitted initiation — shapes everything in this app.
            """.trimIndent(),
                """
The wider Lahiri tradition, descending through Lahiri Mahasaya's many disciples, teaches in its own seminars and stages. Its published sources describe four stages of Kriya. First Kriya, in those sources, gathers its components: Kriya Pranayama in Lahiri's form, Talabya Kriya, Maha Mudra, Navi Kriya, Yoni Mudra, Om Japa in the chakras. The higher Kriyas are described publicly and given by teachers. Where those sources publish openly, this library draws on them with attribution; where they describe without detailing, we describe. The tags decide, every time.
            """.trimIndent(),
                """
The Satyananda school of Bihar teaches a different system entirely: twenty kundalini kriyas published in full procedural detail in Kundalini Tantra, classed as pratyahara, dharana and dhyana — sense-withdrawal, concentration, and meditation itself. Chakra Anusandhana, the sanchalana flows, Sushumna Darshan, Prana Ahuti, the golden-egg Dhyana: you have met them in this curriculum, in the book's order, with the book's own pace — one kriya per week, under guidance, without strain.
            """.trimIndent(),
                """
Behind them all stand the classical texts: the Hatha Yoga Pradipika, the Gheranda Samhita, the Shiva Samhita — some forty-five named practices of shatkarma, mudra and bandha, verse-cited and public for centuries. Shambhavi's soft gaze and Trataka's steady mark live here, and so do the great locks and cleansings this app describes but leaves to teachers. The Kundalini tradition of Yogi Bhajan catalogues ninety-three published kriya sets and meditations — Sat Kriya, Kirtan Kriya, the Eight Stroke Breath, Breath of Fire. And Babaji's Kriya Yoga in the Govindan line presents one hundred and forty-four kriyas in five phases — hatha, kundalini pranayama, dhyana, mantra, bhakti — a Siddha-tradition system, labelled as its own.
            """.trimIndent(),
                """
Why teach the census? Because confusion between families is the commonest source of error in this field. Maha Mudra is a published classical seal — and also a lineage-gated teaching in the Yogananda path. Both facts are true, in their own homes. A practice public in one family may be initiation-only in another, and the access tags in this app exist to keep the homes distinct: what is published in detail may be guided; what is described may be taught about; what is initiation-only is honoured at a closed door. The tags are the safety pipeline. The census is its map.
            """.trimIndent(),
                """
So hold the word in its layers. In Patanjali's sense, Kriya Yoga is discipline, self-study and surrender. In the general sense, a kriya is any sacred action done with awareness. In the lineage sense, it is the initiated spinal practice given by a teacher. The breathing practices of this app belong to the first two layers. They prepare, they calm, they instruct. They are not the initiated Kriya, and nothing here will pretend otherwise.
            """.trimIndent(),
                """
Practise Sat Kriya now, and feel its family distinctly: the Kundalini tradition's essential practice, powerful in its own right, needing no borrowed pedigree. Knowing whose house each practice lives in is a form of respect — for the teachers, and for your own intelligence. Rest in that clarity, and be at peace.
            """.trimIndent()
            ),
            citations = listOf("INDEX.md (Kriya Knowledge Base census)"),
            practiseTechniqueId = "sat_kriya",
            audioStatus = "bundled"
        ),
        Talk(
            id = "patanjalis-kriya",
            title = "Patanjali's Kriya",
            minutes = 8,
            series = "Foundations",
            paragraphs = listOf(
                """
Sit tall, and let the breath grow quiet. In this talk we return to the oldest definition of Kriya Yoga we possess — older than any technique in this app — and we let it judge everything else we practise.
                """.trimIndent(),
                """
In the Yoga Sutras, Patanjali writes: tapah-svadhyaya-ishvara-pranidhanani kriya-yogah. Discipline, self-study, and surrender to the Divine constitute Kriya Yoga. And he gives its purpose in the next breath: to weaken the afflictions that bind consciousness, and to ripen the mind for samadhi. Notice what is absent: no posture, no breath count, no spinal technique. The oldest definition names a way of living, not a manoeuvre.
                """.trimIndent(),
                """
Take the three threads one by one. Tapas is willing discipline — the heat of effort freely chosen. It is rising for the morning sit when the bed argues. It is keeping the small promise you made to yourself yesterday. Tapas is not punishment; the root tap means to burn, and the burning is of impurity, not of the practitioner. Svadhyaya is honest study: of scripture, and of oneself. It is the diary entry that tells the truth. It is watching your own motives without flinching and without theatre. Ishvara-pranidhana is surrender: offering the act and its fruit to the Divine instead of clutching at results. It is doing the work fully and then opening the hands.
                """.trimIndent(),
                """
The three threads correct one another, and this correction is the genius of the definition. Discipline without study becomes rigidity — the sit kept grimly, the heart untouched. Study without discipline becomes commentary — endless insight, no transformation. And either without surrender becomes grasping, and grasping is the affliction itself, wearing spiritual clothes. Patanjali wove the three together because each alone fails in a characteristic way, and together they hold.
                """.trimIndent(),
                """
Now see what this definition does to everything else in this library. A person who works with discipline, studies herself honestly, and acts without grasping is practising Kriya Yoga in Patanjali's sense — at the office, in the kitchen, in traffic — even before any special technique is given. And a person who moves the breath mechanically through the most advanced sequence, while the mind schemes and strains and clutches, is mostly doing exercise. The technique matters. The spirit inside it matters more. Every guided session here is, by this measure, only half the practice. The other half is how you meet your work, your family and your failures between sittings.
                """.trimIndent(),
                """
Patanjali also gives the whole enterprise its most famous sentence: yoga is the stilling of the movements of consciousness. Kriya Yoga, in his architecture, is the preparatory path that makes that stilling possible for minds not yet able to simply stop. It is, in other words, a path designed for householders and beginners — for people whose minds move. The ancient definition and this modern app agree completely on the audience.
                """.trimIndent(),
                """
So practise the definition directly this week. One act of tapas: the sit you keep even when it is inconvenient. One act of svadhyaya: the diary entry that tells the truth. One act of surrender: a result you release without rehearsing it. Then sit for Meditation Basics — pray, release the body's tension, watch the breath — and notice that the oldest Kriya and the newest session have the same shape: effort, honesty, offering.
                """.trimIndent(),
                """
Discipline, study, surrender. Carry the three threads into your day, and the day itself becomes the practice. Rest now in stillness, and be at peace.
                """.trimIndent()
            ),
            citations = listOf("topics/what-is-kriya.md", "Yoga Sutras 1.2, 2.1–2.2"),
            practiseTechniqueId = "meditation_basics",
            audioStatus = "bundled"
        )
    )

    fun byId(id: String): Talk? = all.firstOrNull { it.id == id }

    /** Series names in first-appearance order. */
    fun seriesNames(): List<String> = all.map { it.series }.distinct()

    /** Talks of one series, in library order. */
    fun bySeries(series: String): List<Talk> = all.filter { it.series == series }
}
