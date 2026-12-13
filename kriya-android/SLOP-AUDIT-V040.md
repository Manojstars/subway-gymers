# Kriya Breathing — Visual Slop Audit for v0.4.0

Date: 2026-12-13  
Method: every shipped or candidate visual asset below was opened and inspected as an image, including decoded Android `.b64` artwork, masks, launcher/store assets, web icons/emblems, and hand-drawn proof material. Scores are pre-overhaul quality scores out of 10 (10 = premium/sellable; 0 = unusable). “Slop” here means visible AI/generic-production tells or production shortcuts that undermine trust.

## Executive verdict

Manu's criticism is substantiated. The current visual system is not one coherent premium artwork set. It combines:

1. a 414px sepia medallion enlarged to 1000px, with a youthful waxy face and merged/unclear fingers;
2. bright comic-style golden bodybuilder illustrations whose identity differs from the medallion;
3. overbusy cosmic fantasy scenes with plastic gold skin, planets, bubbles, sparkles, and generic mandala glow;
4. crude geometric masks that do not faithfully follow the figures;
5. store and web icons that amplify those defects at the exact surfaces meant to sell the app.

The app architecture and breathing system are strong; the artwork is now the limiting factor. v0.4.0 therefore replaces the shipped figure set rather than applying another grade or glow pass.

## Per-asset audit

| Asset | Size / use | Score | Verdict and visible defects |
|---|---:|---:|---|
| `kriyaba-medallion-face.png` / `art_front.webp` / `art_calm.webp` | 414×414 source; shipped 1000×1000 | **3/10** | **Replace as primary hero.** Face reads young, smooth and waxy rather than an elderly Babaji; eyes and mouth have an uncanny, doll-like symmetry; skin lacks pores and age; hands/fingers merge into the lap; cloth folds become generic; the enlarged file is visibly soft. The circular composition is strong and personally chosen by Manu, so preserve it as “Classic Medallion” in a secondary identity surface. |
| `art_satkriya.webp` | 1000×2000 | **3/10** | **Replace.** Comic/anime bodybuilder anatomy, plastic gold skin, exaggerated abdominal blocks, inconsistent face, tangled interlaced fingers, ambiguous feet/toes, and a cream poster background that fights the Dark Temple. It does not read as photoreal devotional painting. |
| `art_antarnaad.webp` | 1000×2000 | **3/10** | **Replace.** Same comic golden-body treatment; oversized hands, malformed thumb/finger geometry around the forehead, youthful face inconsistent with the medallion, flat moon disc, and bodybuilder torso. The pose idea is usable; the rendering is not. |
| `kriyaba-hero-calm.webp` | 1000×1333 candidate | **4/10** | **Replace.** Better composition than the pose art, but still a glossy golden comic figure with repetitive hair waves, plastic highlights, decorative lotus stamps, and a different identity. Hands are simplified and the body is over-muscled for Babaji. |
| `kriyaba-peak.webp` | 1120×2240 candidate | **3/10** | **Replace.** Crown beam, bubbles, stars, rings, and sparkle clutter overwhelm the figure. Gold reads as foil/plastic; anatomy is comic; feet and hand junction are weak. Generic “spiritual energy” poster language. |
| `kriyaba-fusion-hero.webp` | 1000×1244 candidate | **4/10** | **Replace.** Face is more natural than the golden-body version, but the scene is overloaded: planets, nebula, water reflection, mandala, chest starburst, and particle swirls all compete. Hands/feet merge into the lap and cloth. It reads as AI fantasy wallpaper, not a premium meditation product. |
| `kriyaba-golden-body.webp` | 1000×1244 candidate | **3/10** | **Replace.** Metallic mannequin face, plastic gold skin, excessive glow, cosmic clutter, malformed lap/hand/foot transitions, and a chest flare hiding anatomy. The identity also differs from both the medallion and fusion hero. |
| Media-generation variants (`media-generation-kriyaba-*.webp`) | 1120–1376px candidates | **2–4/10** | **Do not ship.** They are near-duplicates of the rejected styles and preserve the same defects. One Antar Naad variant replaces the mudra with a lotus crown, which is wrong for the technique. |
| `mask_front.png` | 1000×1000 | **4/10** | **Regenerate.** Broad blob silhouette; usable for a soft glow but not faithful around hair, arms, hands, and crossed legs. It can spill light outside anatomy and makes the breathing effect feel pasted on. |
| `mask_satkriya.png` | 1000×2000 | **2/10** | **Regenerate.** Disconnected geometric blobs rather than a body silhouette; head/arms/torso/legs do not align credibly with the artwork. Any clipped glow will look artificial. |
| `mask_antarnaad.png` | 1000×2000 | **2/10** | **Regenerate.** Abstract disconnected shapes, not a faithful raised-hands/seated-figure silhouette. Unsuitable for premium clipped light. |
| `kriyaba-medallion-mask-test.jpg` | 1000×1000 proof | **3/10** | **Proof only.** Demonstrates the old fill approach and exposes flat yellow blocking over the lower body. Not a shippable visual. |
| Android launcher foreground (`ic_launcher_foreground.xml`) | Vector | **5/10** | **Redo from new identity.** Functional but generic; it does not carry the premium Babaji presence expected from the store icon. Needs a simplified, instantly legible mark derived from the new hero, tested at small sizes. |
| Android line icons (`ic_home`, `ic_bell`, `ic_lotus`, `ic_moon`, in-code `KriyaIcons`) | Vector/code | **6/10** | **Retain with polish.** Consistent enough and not the main slop problem. Check stroke weight, optical size, and selected states against the new artwork; no emoji fallback. |
| Store `icon-512.png` | 512×512 | **3/10** | **Replace.** Directly exposes the waxy medallion face and merged hands. At store size it signals low production value rather than trust. |
| Store `feature-graphic-1024x500.png` | 1024×500 | **4/10** | **Replace.** Typography/layout are clean, but the medallion defect dominates and the composition is sparse/flat. It sells the weakest asset instead of the breathing experience. |
| Web `icon-512.png`, `icon-192.png`, `apple-touch-icon.png`, emblem crop | 512/192/180px | **3/10** | **Replace.** Cropped golden-body/mandala art: metallic face, excessive detail at small sizes, chest flare, and poor thumbnail legibility. |
| Web `kriyaba-moon-banner.jpg` | 1000×260 | **4/10** | **Replace or retire.** Flat moon slice with little material quality; reads as a placeholder banner rather than a composed scene. |
| Web golden-yogi statue emblem candidate | 1280×1920 | **5/10** | **Do not ship as Babaji.** Material rendering is cleaner, but it is a feminine-looking golden statue with mask-like face and simplified hands/feet. Wrong identity and wrong emotional register. |
| Hand-drawn proof set (`hand-drawn/proof-555/*`, character sheet) | 1120–1920px | **5/10** | **Reference only.** Coherent and charming, but deliberately cartoon-like and youthful. It proves motion/mask staging, not the premium photoreal direction Manu requested. |
| SVG figure drafts (`kriyaba-calm.svg`, `kriyaba-peak.svg`, `kriyaba-satkriya.svg`, `kriyaba-antarnaad.svg`) | Vector drafts | **3/10** | **Retire from shipped surfaces.** Simplified vector treatment conflicts with Manu's explicit quality bar and cannot carry the breathing portrait. |
| Splash | Code/theme surface | **5/10** | **Polish.** Needs the new medallion/hero, temple-black background, restrained bloom, and no generic glow. Verify first-frame quality on device. |
| Glance widget art | Code-drawn surface | **5/10** | **Polish.** Functionally useful but visually plain. Add the new compact emblem/quote hierarchy and test launcher sizes. |
| Share cards | Code-rendered from `art_front` | **3/10** | **Rebuild on new hero.** They inherit the medallion defects and are meant to travel on WhatsApp; this is a commercial surface, not an afterthought. |

## Cross-cutting defects

- **Identity drift:** at least four different Babajis appear across the medallion, comic poses, fusion hero, golden body, and statue candidate.
- **Age mismatch:** the brief calls for an elderly Indian yogi; most assets show a youthful model or comic hero.
- **Material failure:** gold is repeatedly rendered as plastic, foil, or body paint rather than light on skin/cloth or aged brass.
- **Anatomy failure:** hands, fingers, feet, and lap transitions are the most frequent tells.
- **Composition overload:** planets, bubbles, mandalas, reflections, starbursts, and particles compete with the breath.
- **Resolution failure:** the primary shipped face begins at 414px and is enlarged; it cannot support a premium full-screen session.
- **Mask failure:** pose masks are geometric approximations, so clipped light cannot feel physically attached to the body.
- **Commercial mismatch:** the weakest face is used in the launcher/store/feature/share surfaces—the places where trust is won or lost.

## v0.4.0 replacement standard

A replacement asset passes only if it has:

1. one consistent elderly Babaji identity across all poses;
2. natural skin texture, age, hair, cloth, and restrained temple light;
3. anatomically credible eyes, hands, fingers, feet, and seated/kneeling posture;
4. no plastic gold body, cosmic clutter, bubble sparkles, or generic mandala wallpaper;
5. ≥1024px delivery, with the hero targeted at 2048px;
6. a faithful silhouette mask and measured crown/nose/heart/navel anchors;
7. legibility at icon, card, session, tablet, and store sizes;
8. panel average ≥9/10 with no judge below 8/10.

Manu's uploaded medallion remains the **Classic Medallion** identity in a secondary surface unless the new set clearly supersedes it in panel review. It will no longer be the default full-screen hero if the replacement passes.
