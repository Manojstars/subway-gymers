package com.kriyabreathing.app.data

/**
 * Learn Talks with transcripts.
 *
 * The Babaji Guidance Teachings, repackaged inside Learn: listen and
 * read the same words. Claims are spoken as the tradition's teaching
 * where they are doctrine; initiation-only techniques are spoken
 * about, never procedurally taught.
 */
data class Talk(
    val id: String,
    val title: String,
    val minutes: Int,
    val series: String,
    val paragraphs: List<String>
)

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
            )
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
            )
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
            )
        ),
    )

    fun byId(id: String): Talk? = all.firstOrNull { it.id == id }
}
