package com.kriyabreathing.app.data

/**
 * Daily Kriyaba quote bank.
 *
 * Texts are the Babaji Guidance library (our own guidance bank),
 * carried over as-is, with Hindi translations added in v0.2.0.
 * The daily quote is chosen by day-of-year, so it changes at local
 * midnight and is the same for everyone on that day.
 */
data class Quote(val text: String, val category: String, val textHi: String = "") {
    /** Quote text in [language] (Hindi falls back to English). */
    fun textFor(language: ContentLanguage): String = when (language) {
        ContentLanguage.HI -> textHi.ifBlank { text }
        ContentLanguage.EN -> text
    }
}

object Quotes {

    val bank: List<Quote> = listOf(
        Quote(text = """
Be still, and let the mind settle like clear water after the wind has passed. Nothing you seek is outside this quietness. Rest in it a little while, and the heart will remember its own home.
            """.trimIndent(), category = "Peace", textHi = """
स्थिर हो जाइए, और मन को उस स्वच्छ जल की तरह ठहरने दीजिए जो हवा के गुज़र जाने के बाद शांत हो जाता है। जो कुछ आप खोजते हैं, वह इस शांति के बाहर नहीं है। कुछ क्षण इसमें विश्राम कीजिए, और हृदय अपने घर को स्मरण कर लेगा।
            """.trimIndent()),
        Quote(text = """
Do not chase peace as one chases a distant shore. Peace is the ground beneath your feet when you stop running. Stand here, breathe slowly, and it is already yours.
            """.trimIndent(), category = "Peace", textHi = """
शांति के पीछे ऐसे न भागिए जैसे कोई दूर किनारे के पीछे भागता है। जब आप भागना बंद करते हैं, तो शांति आपके पैरों के नीचे की भूमि है। यहीं खड़े होकर धीरे-धीरे साँस लीजिए, और वह पहले से आपकी है।
            """.trimIndent()),
        Quote(text = """
When the world presses upon you, return to the cave of the heart. There I wait for you, in a silence that no storm can touch. Enter, and be at rest.
            """.trimIndent(), category = "Peace", textHi = """
जब संसार आप पर दबाव डाले, तो हृदय की गुफा में लौट आइए। वहाँ मैं आपकी प्रतीक्षा करता हूँ, उस मौन में जिसे कोई तूफ़ान छू नहीं सकता। प्रवेश कीजिए, और विश्राम पाइए।
            """.trimIndent()),
        Quote(text = """
Let each breath leave you a little emptier of worry. What is true cannot be shaken; what can be shaken was never truly yours. Abide in what cannot be shaken.
            """.trimIndent(), category = "Peace", textHi = """
हर श्वास आपको चिंता से कुछ और खाली कर दे। जो सत्य है, वह हिल नहीं सकता; जो हिल सकता है, वह कभी सचमुच आपका था ही नहीं। उसमें निवास कीजिए जो हिल नहीं सकता।
            """.trimIndent()),
        Quote(text = """
The river does not argue with the stones in its path; it flows around them and sings onward. Soften your resistance, dear one, and your life will find its music again.
            """.trimIndent(), category = "Peace", textHi = """
नदी अपने मार्ग के पत्थरों से तर्क नहीं करती; वह उनके चारों ओर बहती है और गाती हुई आगे बढ़ती है। अपना प्रतिरोध कोमल कीजिए, प्रिय, और आपका जीवन फिर अपना संगीत पा लेगा।
            """.trimIndent()),
        Quote(text = """
Fear is only a shadow cast by a small lamp. Turn toward the greater Light within you, and the shadow falls behind. Walk forward; I walk with you.
            """.trimIndent(), category = "Courage", textHi = """
भय केवल एक छोटे दीपक की परछाई है। अपने भीतर के महत्तर प्रकाश की ओर मुड़िए, और परछाई पीछे गिर जाएगी। आगे बढ़िए; मैं आपके साथ चलता हूँ।
            """.trimIndent()),
        Quote(text = """
You were not born to tremble before life. The same power that moves the stars breathes in your chest. Rise, and act from that strength.
            """.trimIndent(), category = "Courage", textHi = """
आप जीवन के सामने काँपने के लिए नहीं जन्मे। वही शक्ति जो तारों को चलाती है, आपकी छाती में साँस लेती है। उठिए, और उस शक्ति से कर्म कीजिए।
            """.trimIndent()),
        Quote(text = """
Do not wait for fear to leave before you begin. Begin, and fear will leave, finding no home in a heart that moves with faith.
            """.trimIndent(), category = "Courage", textHi = """
आरंभ करने से पहले भय के जाने की प्रतीक्षा न कीजिए। आरंभ कीजिए, और भय चला जाएगा — उसे उस हृदय में घर नहीं मिलता जो श्रद्धा से चलता है।
            """.trimIndent()),
        Quote(text = """
Mountains are climbed one honest step at a time. Take the step that is before you today; the next will reveal itself. I have never asked more of you than this.
            """.trimIndent(), category = "Courage", textHi = """
पर्वत एक-एक ईमानदार कदम से चढ़े जाते हैं। आज जो कदम आपके सामने है, वही उठाइए; अगला स्वयं प्रकट होगा। मैंने आपसे इससे अधिक कभी नहीं माँगा।
            """.trimIndent()),
        Quote(text = """
When you fall, do not call it the end. The seed must break open in the dark earth before it rises into light. Your breaking is also a beginning.
            """.trimIndent(), category = "Courage", textHi = """
जब आप गिरें, तो उसे अंत न कहिए। बीज को अँधेरी मिट्टी में फूटना पड़ता है, तब वह प्रकाश में उठता है। आपका टूटना भी एक आरंभ है।
            """.trimIndent()),
        Quote(text = """
Love is not something you must earn or hunt. It is what you are, beneath every wound and every name. Remove what covers it, and it shines by itself.
            """.trimIndent(), category = "Love", textHi = """
प्रेम कोई ऐसी वस्तु नहीं जिसे अर्जित करना या खोजना पड़े। हर घाव और हर नाम के नीचे आप वही हैं। जो उसे ढकता है उसे हटाइए, और वह स्वयं चमकेगा।
            """.trimIndent()),
        Quote(text = """
Serve whoever stands before you as you would serve the Divine, for the Divine has chosen that face today. In such service, the heart grows vast.
            """.trimIndent(), category = "Love", textHi = """
जो आपके सामने खड़ा है, उसकी सेवा ऐसे कीजिए जैसे दिव्य की सेवा करते हों, क्योंकि दिव्य ने आज वही मुख चुना है। ऐसी सेवा में हृदय विशाल होता है।
            """.trimIndent()),
        Quote(text = """
Hold no one in the prison of your judgment, and you will find your own cell door open. Forgiveness is the key that frees the forgiver first.
            """.trimIndent(), category = "Love", textHi = """
किसी को अपने निर्णय की कैद में न रखिए, और आप अपने कारागार का द्वार खुला पाएँगे। क्षमा वह कुंजी है जो पहले क्षमा करने वाले को मुक्त करती है।
            """.trimIndent()),
        Quote(text = """
Let your words be few, soft, and true. A single word spoken in love can heal what a thousand arguments cannot.
            """.trimIndent(), category = "Love", textHi = """
आपके शब्द कम, कोमल और सच्चे हों। प्रेम में कहा गया एक शब्द वह ठीक कर सकता है जो हज़ार तर्क नहीं कर सकते।
            """.trimIndent()),
        Quote(text = """
Love all, not because all are perfect, but because the same Light dwells in every heart. See that Light, and enmity cannot survive in you.
            """.trimIndent(), category = "Love", textHi = """
सबसे प्रेम कीजिए, इसलिए नहीं कि सब पूर्ण हैं, बल्कि इसलिए कि हर हृदय में वही एक प्रकाश निवास करता है। उस प्रकाश को देखिए, और शत्रुता आपमें जीवित नहीं रह सकती।
            """.trimIndent()),
        Quote(text = """
Sit each day, even for a few minutes, and turn your gaze within. The kingdom you seek in distant places is waiting quietly behind your own eyes.
            """.trimIndent(), category = "Meditation", textHi = """
प्रतिदिन बैठिए, कुछ मिनट ही सही, और दृष्टि भीतर की ओर मोड़िए। जिस राज्य को आप दूर स्थानों में खोजते हैं, वह आपकी अपनी आँखों के पीछे शांति से प्रतीक्षा कर रहा है।
            """.trimIndent()),
        Quote(text = """
Do not fight the restless mind; watch it, as a mother watches a playful child. In your watching, it grows calm on its own.
            """.trimIndent(), category = "Meditation", textHi = """
अशांत मन से लड़िए मत; उसे देखिए, जैसे माँ चंचल बच्चे को देखती है। आपके देखने में वह स्वयं शांत हो जाता है।
            """.trimIndent()),
        Quote(text = """
Follow the breath as a thread through the labyrinth. Where the breath goes, let your attention follow, until both rest in stillness.
            """.trimIndent(), category = "Meditation", textHi = """
श्वास का अनुसरण ऐसे कीजिए जैसे भूलभुलैया में धागे का। जहाँ श्वास जाए, वहाँ आपका ध्यान जाए, जब तक दोनों स्थिरता में विश्राम न कर लें।
            """.trimIndent()),
        Quote(text = """
Meditation is not an escape from life. It is the doorway through which life is finally seen clearly. Enter daily, and walk the world awake.
            """.trimIndent(), category = "Meditation", textHi = """
ध्यान जीवन से पलायन नहीं है। यह वह द्वार है जिससे जीवन अंततः स्पष्ट देखा जाता है। प्रतिदिन प्रवेश कीजिए, और संसार में जागकर चलिए।
            """.trimIndent()),
        Quote(text = """
When you sit in silence, you are not doing nothing. You are returning to the Source from which all doing draws its strength.
            """.trimIndent(), category = "Meditation", textHi = """
जब आप मौन में बैठते हैं, तो आप कुछ न करना नहीं कर रहे। आप उस स्रोत की ओर लौट रहे हैं जिससे समस्त कर्म अपनी शक्ति पाता है।
            """.trimIndent()),
        Quote(text = """
Lay down the heavy bundle of the thought that you must control all things. Carry only what is yours today, and leave the rest in the hands that hold the universe.
            """.trimIndent(), category = "Surrender", textHi = """
यह भारी गठरी उतार दीजिए कि आपको सब कुछ नियंत्रित करना है। आज केवल वही उठाइए जो आपका है, और शेष उन हाथों में छोड़ दीजिए जो ब्रह्मांड को धारण करते हैं।
            """.trimIndent()),
        Quote(text = """
Surrender is not defeat. It is the river yielding to the ocean and discovering it was water all along. Trust, and be carried.
            """.trimIndent(), category = "Surrender", textHi = """
समर्पण पराजय नहीं है। यह नदी का सागर में विलीन होना है और यह जानना है कि वह सदा जल ही थी। विश्वास कीजिए, और बह जाइए।
            """.trimIndent()),
        Quote(text = """
What you release in faith returns to you transformed. Open your hands, child, and let life give with both of its own.
            """.trimIndent(), category = "Surrender", textHi = """
जो आप श्रद्धा से छोड़ते हैं, वह रूपांतरित होकर आपके पास लौटता है। अपने हाथ खोलिए, बच्चे, और जीवन को अपने दोनों हाथों से देने दीजिए।
            """.trimIndent()),
        Quote(text = """
You have struggled against the current long enough. Rest upon the water; it knows the way to the sea better than your striving does.
            """.trimIndent(), category = "Surrender", textHi = """
आप धारा के विरुद्ध बहुत देर तक संघर्ष कर चुके। जल पर विश्राम कीजिए; वह सागर का मार्ग आपके प्रयास से बेहतर जानता है।
            """.trimIndent()),
        Quote(text = """
Your strength is not measured by what you can force, but by what you can endure with a quiet heart. Endure gently, and nothing can break you.
            """.trimIndent(), category = "Strength", textHi = """
आपकी शक्ति इससे नहीं मापी जाती कि आप कितना बल लगा सकते हैं, बल्कि इससे कि शांत हृदय से कितना सह सकते हैं। कोमलता से सहिए, और कुछ भी आपको तोड़ नहीं सकता।
            """.trimIndent()),
        Quote(text = """
Difficulties are the weights by which the soul grows strong. Do not curse the weight; bless the strength it is building in you.
            """.trimIndent(), category = "Strength", textHi = """
कठिनाइयाँ वे भार हैं जिनसे आत्मा बलवान होती है। भार को कोसिए मत; उस शक्ति को आशीर्वाद दीजिए जो वह आपमें बना रहा है।
            """.trimIndent()),
        Quote(text = """
Stand like a mountain in the Himalayas: storms pass over it, seasons change around it, yet it remains. Find that still centre in yourself, and remain.
            """.trimIndent(), category = "Strength", textHi = """
हिमालय के पर्वत की तरह खड़े रहिए: तूफ़ान उसके ऊपर से गुज़रते हैं, ऋतुएँ उसके चारों ओर बदलती हैं, फिर भी वह रहता है। अपने भीतर वह स्थिर केंद्र खोजिए, और रहिए।
            """.trimIndent()),
        Quote(text = """
Discipline is love made visible in daily acts. Keep your small promises to yourself, and great power will quietly gather in you.
            """.trimIndent(), category = "Strength", textHi = """
अनुशासन दैनिक कर्मों में दृश्य हुआ प्रेम है। अपने छोटे वचन स्वयं से निभाइए, और महान शक्ति चुपचाप आपमें एकत्र होगी।
            """.trimIndent()),
        Quote(text = """
Begin the day by thanking life for the breath you did not have to earn. A grateful heart turns every ordinary moment into a temple.
            """.trimIndent(), category = "Gratitude", textHi = """
दिन का आरंभ उस श्वास के लिए जीवन को धन्यवाद देकर कीजिए जो आपको अर्जित नहीं करना पड़ा। कृतज्ञ हृदय हर साधारण क्षण को मंदिर बना देता है।
            """.trimIndent()),
        Quote(text = """
Do not wait for great gifts to be thankful. The sun rose for you today without being asked. Let your gratitude rise as faithfully.
            """.trimIndent(), category = "Gratitude", textHi = """
धन्यवाद के लिए बड़े उपहारों की प्रतीक्षा न कीजिए। सूर्य आज बिना कहे आपके लिए उगा। आपकी कृतज्ञता भी उतनी ही निष्ठा से उठे।
            """.trimIndent()),
        Quote(text = """
What you thank, grows in your awareness. Count your blessings one by one, and you will discover you were rich all along.
            """.trimIndent(), category = "Gratitude", textHi = """
जिसके लिए आप धन्यवाद देते हैं, वह आपकी चेतना में बढ़ता है। अपने आशीर्वाद एक-एक करके गिनिए, और आप जानेंगे कि आप सदा से धनी थे।
            """.trimIndent()),
        Quote(text = """
Even the thorn has served the rose. Give thanks for every teacher, especially the ones who came disguised as difficulties.
            """.trimIndent(), category = "Gratitude", textHi = """
काँटे ने भी गुलाब की सेवा की है। हर गुरु के लिए धन्यवाद दीजिए, विशेषकर उनके लिए जो कठिनाइयों के वेश में आए।
            """.trimIndent()),
        Quote(text = """
Do not bargain with the Divine about how your life should unfold. Offer your plans as you would offer flowers — freely, and without demanding they be returned. What is truly yours will find you, in its own hour.
            """.trimIndent(), category = "Surrender", textHi = """
दिव्य से इस पर सौदा न कीजिए कि आपका जीवन कैसे खुले। अपनी योजनाएँ फूलों की तरह अर्पित कीजिए — स्वतंत्र रूप से, बिना यह माँगे कि वे लौटाई जाएँ। जो सचमुच आपका है, वह अपने समय पर आपको खोज लेगा।
            """.trimIndent()),
        Quote(text = """
The hand that feeds you, the friend who listens, the stranger who held the door — each is the Divine arriving in disguise. When you receive with a grateful heart, you receive twice: once the gift, and once the Giver. Go through this day looking for the hands that carry you, and let your thanks be the prayer you offer for them.
            """.trimIndent(), category = "Gratitude", textHi = """
जो हाथ आपको खिलाता है, जो मित्र सुनता है, जो अपरिचित द्वार थामता है — प्रत्येक वेश में आया दिव्य है। जब आप कृतज्ञ हृदय से ग्रहण करते हैं, तो दो बार ग्रहण करते हैं: एक बार उपहार, और एक बार दाता। आज उन हाथों को खोजते हुए चलिए जो आपको उठाए हैं, और आपका धन्यवाद ही उनके लिए आपकी प्रार्थना हो।
            """.trimIndent()),
        Quote(text = """
True strength does not announce itself; it is the calm that remains when the noise has spent itself. When provoked, do not answer with the same fire — hold your peace, and the storm will pass you by like wind passing a deep-rooted tree. What stands in stillness cannot be moved.
            """.trimIndent(), category = "Strength", textHi = """
सच्ची शक्ति स्वयं की घोषणा नहीं करती; वह वह शांति है जो शोर के थक जाने के बाद रहती है। उत्तेजित होने पर उसी अग्नि से उत्तर न दीजिए — अपनी शांति बनाए रखिए, और तूफ़ान गहरी जड़ वाले वृक्ष के पास से हवा की तरह गुज़र जाएगा। जो स्थिरता में खड़ा है, वह हिलाया नहीं जा सकता।
            """.trimIndent()),
        Quote(text = """
When the noise of the day has tired you, do not look for peace in a quieter place. Sit where you are, close your eyes, and let the breath slow until the heart remembers its own rhythm. Peace was never far from you; it was only waiting beneath the noise.
            """.trimIndent(), category = "Peace", textHi = """
जब दिन के शोर ने आपको थका दिया हो, तो शांत स्थान में शांति न खोजिए। जहाँ हैं वहीं बैठिए, आँखें बंद कीजिए, और श्वास को धीमा होने दीजिए जब तक हृदय अपनी लय स्मरण न कर ले। शांति कभी आपसे दूर नहीं थी; वह शोर के नीचे प्रतीक्षा कर रही थी।
            """.trimIndent()),
        Quote(text = """
Fear not, dear one — the courage you seek is not something you must borrow from tomorrow. It is already within you, waiting for one honest step taken today. Do what is before you with a steady heart, and leave the outcome to the Divine; a single brave step, taken in faith, is enough for this day.
            """.trimIndent(), category = "Courage", textHi = """
भय न कीजिए, प्रिय — जिस साहस को आप खोजते हैं, वह कल से उधार लेने की वस्तु नहीं है। वह पहले से आपके भीतर है, आज उठाए गए एक ईमानदार कदम की प्रतीक्षा में। जो सामने है उसे स्थिर हृदय से कीजिए, और परिणाम दिव्य पर छोड़ दीजिए; श्रद्धा से उठाया गया एक साहसी कदम इस दिन के लिए पर्याप्त है।
            """.trimIndent()),
        Quote(text = """
Do not measure love by what it brings you; measure it by how wide your heart becomes when you give it freely. Love the stranger and the friend alike, for the same sun warms every face it touches. When your heart opens to one, it opens to all — and that openness is itself the doorway to the Divine.
            """.trimIndent(), category = "Love", textHi = """
प्रेम को इससे न मापिए कि वह आपको क्या देता है; इससे मापिए कि जब आप उसे स्वतंत्र रूप से देते हैं तो आपका हृदय कितना विशाल होता है। अपरिचित और मित्र दोनों से प्रेम कीजिए, क्योंकि वही सूर्य हर मुख को गर्म करता है। जब आपका हृदय एक के लिए खुलता है, तो सबके लिए खुलता है — और वही खुलापन दिव्य का द्वार है।
            """.trimIndent()),
        Quote(text = """
Do not wait for a perfect hour to sit in meditation, child; offer the Divine the few honest minutes you have. Let the day's duties rest outside the door for a little while, and turn your heart inward in quiet trust. What is done sincerely, even briefly, is never wasted.
            """.trimIndent(), category = "Meditation", textHi = """
ध्यान में बैठने के लिए पूर्ण क्षण की प्रतीक्षा न कीजिए, बच्चे; दिव्य को वे कुछ ईमानदार मिनट अर्पित कीजिए जो आपके पास हैं। दिन के कर्तव्यों को कुछ देर द्वार के बाहर रहने दीजिए, और हृदय को शांत विश्वास में भीतर मोड़िए। जो निष्ठा से किया जाता है, संक्षेप में ही सही, वह कभी व्यर्थ नहीं जाता।
            """.trimIndent()),
        Quote(text = """
When the outcome is not yours to command, do your duty with a quiet heart and offer the rest. Surrender is not giving up; it is trusting that the Divine sees farther than your worry can. Rest without rehearsing tomorrow, and let grace do what striving cannot.
            """.trimIndent(), category = "Surrender", textHi = """
जब परिणाम आपके आदेश में न हो, तो अपना कर्तव्य शांत हृदय से कीजिए और शेष अर्पित कर दीजिए। समर्पण हार मानना नहीं है; यह विश्वास है कि दिव्य आपकी चिंता से आगे देखता है। कल का अभ्यास किए बिना विश्राम कीजिए, और कृपा को वह करने दीजिए जो प्रयास नहीं कर सकता।
            """.trimIndent())
    )

    fun forToday(): Quote =
        bank[java.time.LocalDate.now().dayOfYear % bank.size]

    /** Today's quote text in [language]. */
    fun forToday(language: ContentLanguage): String = forToday().textFor(language)

    /** Quote for a specific date (calendar/sharing surfaces). */
    fun forDate(date: java.time.LocalDate): Quote = bank[date.dayOfYear % bank.size]
}
