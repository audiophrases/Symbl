# Symbl

An Android training app for **dyslexia** and **dyscalculia** — for kids, teens and adults.
Eight fast, adaptive mini-games target the specific cognitive skills that research shows
are trainable, using the phone's sensors to make practice physical and playful.

Built with zero external dependencies: pure Kotlin + Android platform APIs, everything
custom-drawn on Canvas. All audio is synthesized at first launch; speech uses the
system TTS engine. Fully offline.

## The games

### Letters · reading (dyslexia track)

| Game | Skill | How it plays |
| --- | --- | --- |
| **Mirror Match** | Mirror-letter discrimination (b/d/p/q) | A letter appears; *tilt the phone* toward the side its belly points to. Speed pressure rises with level. |
| **Sound Forge** | Phonological awareness + letter-sound mapping | TTS speaks; you map first/last sounds to letters, find rhymes, drum syllable beats, and catch stretched-out words. |
| **Letter Trace** | Letterform motor memory (multisensory) | Trace reversal-prone letters and digits stroke by stroke with haptic feedback — feel the shape. |
| **Glyph Rain** | Visuo-spatial attention | Letters rain down; tap only the target while its mirror twins fall as distractors. |

### Numbers · math (dyscalculia track)

| Game | Skill | How it plays |
| --- | --- | --- |
| **Dot Duel** | Approximate number system | Two dot clouds — tap the side with more. Ratios shrink, exposure drops, dot area is controlled so you can't cheat with surface. |
| **Number Line** | Number line estimation | *Tilt to roll a marble* along a 0–10/100/1000 line to where the target number lives; hold still to lock in. |
| **Flash Count** | Subitizing | Dot patterns flash briefly; tap how many. Dice patterns first, random scatters and shorter flashes later. |
| **Math Sprint** | Fact fluency | 60 seconds of adaptive arithmetic with combo multipliers. |

## Shared systems

- **Adaptive difficulty**: each game keeps a persistent level (staircase: ≥85% accuracy → up, <50% → down), so every session sits at the edge of ability.
- **Stars, XP, daily streak** for motivation; progress shown on the home cards.
- **Dyslexia-friendly presentation**: warm cream background (no glare), large bold type, wide letter spacing on word displays, minimal text, and every instruction can be spoken aloud (🔊).
- **Sensors**: accelerometer for the tilt games, haptics for tracing feedback, TTS for all phonics prompts. No permissions beyond vibration; no network use.

## Research grounding

- Phoneme-letter mapping and blending is the strongest-evidence dyslexia intervention family (e.g. [GraphoGame RCT](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC8455992/)) → *Sound Forge*.
- Action video games improved reading speed/accuracy in dyslexic children via visuo-spatial attention ([Franceschini et al., Current Biology](https://www.cell.com/current-biology/fulltext/S0960-9822(13)00079-1), [RCT replication](https://www.nature.com/articles/s41598-021-98146-x)) → *Glyph Rain*, and the pace of all games.
- Number line estimation training is the core task of validated dyscalculia trainers ([Calcularis / Rescue Calcularis](https://www.sciencedirect.com/science/article/abs/pii/S1053811911001066)) → *Number Line*.
- Approximate-number-system comparison and magnitude training improve arithmetic ([non-symbolic + symbolic magnitude training](https://journals.plos.org/plosone/article?id=10.1371%2Fjournal.pone.0166685)) → *Dot Duel*, *Flash Count*.
- Wide letter spacing improves reading in dyslexia ([Zorzi et al.](https://pmc.ncbi.nlm.nih.gov/articles/PMC7283807/)) → typography throughout.

> Symbl is a training aid, not a medical treatment. Consistent short daily sessions
> (streak!) matter more than long ones.

## Building

Requires Android SDK 36 and JDK 17+. No other dependencies.

```bash
gradle assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Min SDK 26 (Android 8.0), target SDK 36.
