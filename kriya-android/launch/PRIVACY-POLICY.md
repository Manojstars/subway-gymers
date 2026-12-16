# Privacy Policy — Kriya Breathing

*Publishable page: `launch/privacy/index.html`, live at
https://manojstars.github.io/subway-gymers/kriya-breathing/privacy/
Keep this file and the page in sync. Last synced: 15 December 2026 (v0.7.0 voice questions + microphone disclosure).*

**Effective date:** 15 December 2026
**App:** Kriya Breathing (`com.kriyabreathing.app`)
**Developer:** Manoj Ramamurthy, Bengaluru, Karnataka, India
**Support & grievance contact:** krishnaformanu@gmail.com

## The short version

Kriya Breathing is built so that your practice stays yours. The app
has **no ads and no trackers**, and sign-in is **optional** — never
required to practise. Your diary, your practice history, and your
preferences are stored **only on your phone** and are never sent to
us or anyone else. Apart from the optional **Talk with Kriyaba** AI
companion described below — which sends nothing until you explicitly
agree — we receive no personal data from the app, and we do not sell
personal data.

## What stays on your device

- **Your spiritual diary** — reflections written after a sitting.
  Encrypted at rest (AES-256-GCM, key in the Android Keystore) and
  excluded from Android cloud backup and device-to-device transfer.
- **Your practice log, saved routines, Learn progress and settings**
  — also excluded from cloud backup and device transfer, so app data
  does not leave the phone through Google backup either.
- **Your Premium status** — a small on-device record re-derived from
  Google Play whenever Play is reachable.
- **Your practitioner profile** — the name Kriyaba calls you, your
  age **band** (a range such as 35–44, never a birth date), and
  what brought you to Kriya. Asked once in the welcome flow, stored
  encrypted on-device (AES-256-GCM), used only to greet you and
  order your sittings. Editable in Settings → Profile; erased by
  account deletion or "Delete all my data". Practitioners who
  state an under-18 age band get free practice with no account and
  no Premium purchase (parent/guardian consent is required for
  those under India's DPDP Act).
- **Your optional Google sign-in profile** — only if you sign in:
  Google account ID, email, display name and profile-photo URL,
  stored on-device so the app can show your account and recognise
  whose Premium to restore. The sign-in token is never stored; the
  profile is excluded from cloud backup and device transfer.

Purpose/lawful basis: solely to provide the practice features you
choose to use. Because the data never reaches us, we process none of
it on any server. Any future change would update this policy and the
Play Data Safety declaration **before** that version ships.

## Optional Google sign-in

Sign-in is optional; the full free practice works without it. The
sign-in itself is handled by Google (Android Credential Manager).
There is no Kriya Breathing account server: the profile is not sent
to us, the diary is never uploaded, and signing in changes nothing
about what leaves your phone. Sign out any time in Settings →
Account, which erases the stored profile.

## Talk with Kriyaba — optional AI companion

Kriya Talk's recorded talks are bundled in the app and play
offline. **Talk with Kriyaba** is a separate, optional AI companion.
It is off until you read the in-app consent card and tap to agree;
no question is sent before that consent. You can withdraw consent
at any time in Settings → AI companion. When consent is off, the
same screen answers only from the app's on-device Kriya library,
with citations, and nothing leaves your phone.

When consent is on and you ask a question:

- The **text of your question** and a temporary random session
  identifier are sent over HTTPS to our Kriyaba server. We do not
  send your name, email, Google profile, diary, practice history,
  location, contacts, or device identifiers.

**Asking by voice (microphone).** You may ask by voice instead of
typing. Before the microphone is used the first time, the app
shows a disclosure and asks for the microphone permission; the
microphone is used only while you are speaking a question, and
only in Talk with Kriyaba. Your voice is turned into text by your
phone's speech-recognition service (Android's built-in recognizer,
preferring on-device recognition where your device offers it).
Depending on your device and its settings, that service — provided
by your device maker or Google, not by us — may process your voice
on its own servers under its own privacy policy. **Kriya Breathing
does not record, store, or send your audio**; only the recognised
text reaches the app, and it is then treated exactly like a typed
question (sent to our server only after your AI consent, or
answered from the on-device library when consent is off). If you
decline the microphone permission, typing works exactly as before.
You can revoke the microphone permission at any time in Android
Settings → Apps → Kriya Breathing → Permissions.
- Our server retrieves relevant passages from the Kriya knowledge
  base and sends your question with those passages to AI model
  providers through FreeLLMAPI routing so a reply can be composed.
  Those providers act as processors/service providers for this
  purpose. Routes may include Google, Groq, OpenRouter, Cohere,
  Cloudflare, NVIDIA, Zhipu, and other FreeLLMAPI providers as
  availability changes.
- Conversation context is held in server memory for up to two
  hours so follow-up questions make sense, then discarded.
  Transcripts are not written to a database. We do not use your
  questions to advertise to you or sell them.
- Replies are generated by AI and can be wrong. Kriyaba is an AI
  companion inspired by Mahavatar Babaji's teachings — not Babaji
  himself — and does not teach initiation-only practices or give
  medical advice.

**Reporting a reply.** Every AI reply has a “Report this reply”
action. If you use it, the reported reply text, your selected
reason, any note you choose to add, and a short prefix of the
temporary session identifier are stored in an append-only safety
review file. No account identity is attached. Reports are kept
only for safety review and product improvement and are deleted
when no longer needed, and no later than 12 months after receipt.
If sending a report fails, the app offers email instead; emailing
us shares whatever you put in that email.

**Under-18 practitioners.** If the on-device profile says the
practitioner is under 18, AI chat is unavailable. The offline
library answers and recorded talks remain available.

Lawful basis for AI chat is your consent. Turning consent off
stops future sends immediately; because transcripts are not stored
after the short in-memory session, there is no transcript copy to
delete.

## Deleting your account and data

The account exists only on your device, so deletion is immediate
and complete:

- **In the app:** Settings → Account → "Delete account & all my
  data" erases the sign-in profile and all local data at once.
  Settings → "Delete all my data" does the same erasure.
- **Without the app:** clearing app storage or uninstalling erases
  everything. There is no server copy to request deletion of.
- **Subscriptions:** deleting the account does not cancel a Google
  Play subscription — cancel in Play Store → Payments &
  subscriptions. Premium stays until the end of the paid period and
  returns via Restore Purchases after reinstall.
- **Help:** krishnaformanu@gmail.com. We cannot delete data from
  your phone remotely, because we never receive it.

## Your rights over your data

- **Access & portability:** export the diary (plain text or JSON via
  the Android share sheet) from the Diary screen or Settings.
- **Erasure:** delete any entry, delete the whole diary, or "Delete
  all my data" in Settings. Clearing app data or uninstalling also
  erases everything; we hold no copy, so erasure is complete.
- **Correction:** entries are yours to delete and re-write; there is
  no server record to correct.
- **Retention:** until you delete it. The diary keeps at most the
  200 most recent entries; older ones are removed automatically.

These controls honour India's DPDP Act 2023 and, for EEA/UK users,
the GDPR. Since the developer receives no personal data, most
requests are answered by the in-app controls; for anything else,
write to the grievance contact.

## Premium purchases

**The current version of the app offers no purchases** — Premium
is not available in it, nothing can be bought, and no purchase
data is collected. This section applies only if a future version
offers Premium again.

Subscriptions and the Founding Lifetime purchase are processed by
**Google Play**. We never see card/UPI/bank details. Play tells the
app only that a purchase is active. Google Play is the only
third-party processor involved; there are no analytics, advertising
or crash-reporting SDKs. Manage/pause/cancel in Play Store →
Payments & subscriptions. Refunds follow Google Play's refund
policy.

## Notifications

Presence and Sit Together reminders are scheduled **locally**. No
push service, no device token sent anywhere. Turn them off in the
app or Android Settings.

## What we do not do

- No required accounts, sign-ups or passwords — Google sign-in is
  optional and its profile never leaves the device.
- No advertising or advertising identifiers.
- No analytics or behavioural tracking.
- No selling of personal data. The only sharing is the consented
  AI-question processing and optional reply reports described
  above.
- No contacts/photos/location/camera access; those permissions
  are not requested. The microphone permission is requested only
  for optional voice questions in Talk with Kriyaba, after an
  in-app disclosure; audio is never recorded, stored or sent by
  us (see "Asking by voice" above).
- No network connection required for practice: sittings, lessons,
  recorded talks, diary and library answers work offline. Only the
  optional AI companion needs the internet, and only after consent.

## Children

Intended for users aged 13+; breath-retention practices are not for
unsupervised children. Practitioners whose on-device profile states
an under-18 age band cannot use AI chat or Premium purchases; the
offline library and recorded talks remain available. We do not
knowingly collect personal information from children.

## Security

Diary encrypted on-device (AES-256-GCM, Keystore-held key). App data
excluded from cloud backup and device transfer. Purchases handled by
Google Play. AI questions travel over HTTPS/TLS; transcripts are not
stored after the short in-memory session, while optional reply
reports are held in a restricted append-only file for safety review.
Report security issues to the contact below; acknowledged within 7
working days. Practice and diary data are not held on our servers, so
a server-side breach of that data is not possible; if our own systems
(website/email/AI service) were ever compromised in a way that
affects you, we will notify affected users and the relevant
authority as required by law.

## Grievances

**Grievance contact:** Manoj Ramamurthy — krishnaformanu@gmail.com.
Acknowledged within 7 working days; resolution aimed within 30 days.
Unsatisfied users may approach India's Data Protection Board (once
constituted) or their local data-protection authority.

## Changes

Updates are published at the policy page with a new effective date;
material changes (e.g. any future off-device data flow) are described
**before** they take effect.

## सारांश (हिंदी)

इस ऐप में साइन-इन वैकल्पिक है — अभ्यास के लिए कभी आवश्यक नहीं। ऐप
कोई विज्ञापन नहीं दिखाता और कोई ट्रैकिंग नहीं करता। आपकी डायरी,
अभ्यास का इतिहास, सेटिंग्स और (यदि आप साइन इन करें तो) आपकी Google
प्रोफ़ाइल केवल आपके फोन पर रहते हैं और हमें या किसी अन्य को नहीं
भेजे जाते। डायरी फोन पर एन्क्रिप्ट की जाती है और क्लाउड बैकअप में
शामिल नहीं होती। वर्तमान संस्करण में कोई खरीदारी उपलब्ध नहीं है —
प्रीमियम इस संस्करण में नहीं है। आप अपनी डायरी कभी भी निर्यात
कर सकते हैं या ऐप की सेटिंग्स से अपना खाता और सारा डेटा मिटा सकते
हैं। वैकल्पिक AI साथी “Talk with Kriyaba” केवल आपकी स्पष्ट सहमति के
बाद आपका प्रश्न हमारे सर्वर और AI सेवा प्रदाताओं को भेजता
है; बातचीत का ट्रांसक्रिप्ट सत्र के बाद संग्रहीत नहीं किया जाता, और
आप सेटिंग्स से यह सहमति कभी भी बंद कर सकते हैं। आप प्रश्न आवाज़ से
भी पूछ सकते हैं: माइक्रोफ़ोन पहली बार उपयोग से पहले ऐप में सूचना
दिखाई जाती है, आपकी आवाज़ आपके फ़ोन की वाक्-पहचान सेवा द्वारा पाठ
में बदली जाती है, और ऐप आपकी ऑडियो रिकॉर्ड, संग्रहीत या भेजता
नहीं है — केवल पहचाना गया पाठ उपयोग होता है। प्रश्नों के लिए ऊपर
दिए गए ईमेल पर लिखें। (यह सारांश सुविधा के लिए है; अंग्रेज़ी पाठ ही
मान्य है।)

## Contact

krishnaformanu@gmail.com — we read every message.
