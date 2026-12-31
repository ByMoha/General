# Add feature animations to the Nusuk plugin

For the chat that releases `nusuk-dl`. Written against DESIGN.md 3.20.1 and plugin 2026.12.310145 (31 December 2026). If a newer release is out, find each place by its heading.

On 30 and 31 December 2026 two animations for the app, Bookmark and Quran settings, were corrected on the DL Advisor's account until they were right. The plugin has films and micro-interactions, and nothing for this kind: a moving picture of a real screen, in a sheet or an empty state, that shows a feature. [feature-animation.md](feature-animation.md) is the missing page.

**In this order:** get the answers in 1, add the page (2) and the lines (3), fold in the learnings (4), add the checks (5), then release as usual.

## 1 · Rules this replaces: ask the DL Advisor first

Each request below goes against a written rule. Without a decision on record, the next chat follows the old rule and undoes the work. If an answer is no, change the page before it goes in.

| | Written today | Asked for | The change |
|---|---|---|---|
| A | M8, M10, DL-17: a cue plays once, stops within 5 s, and nothing loops | The animation rests at the end, then repeats. No Replay button | Feature animations may run longer and repeat, because a tap pauses them |
| B | M7 and `companion.md`: Bilal moves on three beats only, never on a spiritual screen | Bilal and the sheet's line open and close the Quran settings animation | A place for him: the opening and the closing of a feature animation. He and the screen are never in one frame |
| C | `companion.md`: never re-colour him | His eyes must show, so the light on him moves | The light may move. His gold, shape and faces stay the DL's |
| D | `in-app.md`, TY01: words one by one on the onboarding hero only | The line under him arrives in motion | Also that line |

## 2 · The page to add

`feature-animation.md` goes to `skills/nusuk-motion/references/feature-animation.md`, unchanged. Its links to code and videos are public.

## 3 · The lines to add

Everything here is an addition. "After" means right after those words, in the same line. "New line" means a line of its own.

### `skills/nusuk-motion/SKILL.md`

**Description**, after `In the app:`
~~~text
 feature animations (a moving picture of a real screen, in a sheet or an empty state, that shows a feature or a gesture) and
~~~

**Description**, after `Use when asked for`
~~~text
 an animation for a sheet or an empty state, to show how a feature works, for
~~~

The description may not pass 1,024 characters. It has 951 and these add 201, so shorten its part on films by 128 or more.

**The table of what is here**, the `references/` row, after `` `in-app.md`, ``
~~~text
`feature-animation.md` (a moving picture of a real screen in a sheet or an empty state), 
~~~

**Choose the route first**, new line after the one with `**Crafted flagship**`
~~~text
- **Feature animation** (`references/feature-animation.md`): a moving picture of a real screen, in a sheet or an empty state, that shows what a feature does or how a gesture works. Native code, and an MP4 of it. For this kind only, that page wins over M8's play-once rule and over `companion.md`: it runs past 5 s, rests and repeats, and Bilal may open and close it. Read the whole page before you design one.
~~~

**Choose the route first**, the line on Bilal, after `(nudge, hand off, step back)`
~~~text
 and at the start and the end of a feature animation
~~~

**Rules that are never traded**, after `auto-motion stops within 5 s.`
~~~text
 A feature animation may run longer, because a tap pauses it.
~~~

### `skills/nusuk-motion/references/in-app.md`

**Resting loops**, after `only while the wait lasts.`
~~~text
 The one exception is a feature animation (`feature-animation.md`): it rests on its last scene and repeats, and a tap pauses it.
~~~

**TY01**, after `no stagger elsewhere`
~~~text
, except the line under Bilal in a feature animation: 250 ms, 90 ms apart
~~~

### `skills/nusuk-motion/references/companion.md`

**A new section**, new line before the one with `## Bilal Side`
~~~text
## In a feature animation (Proposed)

He opens and closes the picture in a sheet that shows him, with the sheet's line under him: values and faces in `feature-animation.md` › Bilal. His light moves off his face so that his eyes show, and his eyes move from one DL face into the next. He and the screen are never in one frame. Outside a feature animation the three beats stand.

~~~

### `skills/nusuk-motion/references/qa.md`

**The list with the libraries check**, new line after the one with `libraries.md`
~~~text
- [ ] A feature animation passed its own list, at the end of `feature-animation.md`.
~~~

### `skills/nusuk-motion/PROMPTS.md`, `library/docs/17-prompt-library.md`

**A new prompt**, new line before the one with `### Motion that may ship in the app`
~~~text
### An animation that shows a feature
> Using nusuk-motion, make a feature animation for [feature] in [the sheet or empty state, with its Figma link]. It shows [what people can do, in order]. Here is a screen recording of the feature: [file]. For iOS and Android, with the videos.

~~~

### `library/DESIGN.md`, `skills/nusuk-design-language/DESIGN.md`

**M8 › Motion**, after `may loop, and only while the wait lasts.`
~~~text
 A feature animation is the one exception (below).
~~~

**M8 › Motion**, new line after the one with `**Micro-interactions (Proposed, 31 December 2026, DL-58).**`
~~~text

**Feature animations (Proposed, 31 December 2026, DL-59).** A small moving picture of a real screen, in a sheet or an empty state, that shows what a feature does or how a gesture works. It runs as long as it needs, rests 4 to 5 s on its last scene and repeats; a tap pauses it (WCAG 2.2.2), it has no Replay button, and Reduce Motion shows its last scene. In a sheet that shows Bilal, he opens and closes it. The page: `nusuk-motion` › `feature-animation.md`.
~~~

**M10 › Text and motion**, after `loops are only for a wait in progress (M8).`
~~~text
 A feature animation may run longer and repeat, because a tap pauses it (DL-59).
~~~

**M7, the line on Bilal**, after `identity only; support is the door).`
~~~text
 He also opens and closes a feature animation in a sheet that shows him (M8, DL-59).
~~~

**M9P › Empty State**, after `one teaching line, then the button.`
~~~text
 How the phone moves: `nusuk-motion` › `feature-animation.md`.
~~~

**The decision log**, new line after the one with `- **DL-58** · 31 Dec 2026`
~~~text
- **DL-59** · 31 Dec 2026 · Feature animations are a kind of their own: a moving picture of a real screen, in a sheet or an empty state, that shows a feature or a gesture. For them only, DL-17 gives way: they run past 5 s, rest on the last scene and repeat, with a tap to pause and no Replay button. Bilal may open and close them, with the light off his face. From the corrections on the Bookmark and Quran settings animations, 30 and 31 December.
~~~

If DL-59 is taken, use the next free number everywhere.

### `skills/nusuk-design-language/SKILL.md`

**The table of skills**, after `the app overview film;`
~~~text
 an animation that shows a feature in a sheet or an empty state;
~~~

### `README.md`

**The `nusuk-motion` row**, after `with real DL components;`
~~~text
 animations that show a feature in a sheet or an empty state;
~~~

### `library/docs/11-using-with-claude.md`

**The `nusuk-motion` row**, after `motion studies;`
~~~text
 an animation that shows a feature in a sheet or an empty state;
~~~

## 4 · The entry for `UNRELEASED.md`

Reasons marked *inferred* were not given with the correction: confirm them with the answers to 1.

~~~text
## 31 December 2026, 17:30 (+03:00) · App animations chat (General repo) · Learnings

### Learnings

All from the app animations chat, on the DL Advisor's account. The page: https://github.com/ByMoha/General/blob/main/animation/guide/feature-animation.md

- Show a feature on one real app screen, never on separate cards; decide the details yourself and say them. Why (inferred): people should see what they will get. (App animations chat, 30 December 2026)
- An animation has one size from start to end, and its screen one size for all settings; when one needs room, all of them get it. Why (inferred): a size that changes reads as a jump. (App animations chat, 30 December 2026)
- Three options or fewer are all shown, and no step only goes back. Why (inferred): every second shows something new. (App animations chat, 30 December 2026)
- What a step is not about keeps its place and its size. Why (inferred): then the one change is easy to see. (App animations chat, 30 December 2026)
- The largest change comes last, and the same touch brings it back to normal. Why (inferred): it would disturb every step after it. (App animations chat, 30 December 2026)
- Draw what nobody can see, such as a band in the space between two lines while it grows. Why: to highlight the space. (App animations chat, 30 December 2026)
- No Replay button on an animation, ever: it rests on the last scene, then repeats, and a tap pauses it. Why (inferred): it is a picture, not a player. (App animations chat, 30 and 31 December 2026)
- Every touch is drawn and easy to see: a ring on a tap, a trail on a drag. Why: so that people see where to tap or drag. (App animations chat, 30 and 31 December 2026)
- A shape changes into the next smoothly, place and form together; it is never swapped. Bilal's eyes first. Why (inferred): a swap looks like a fault. (App animations chat, 30 December 2026)
- Bilal's eyes always show: light that hides them moves away. Why (inferred): without eyes he has no face. (App animations chat, 30 December 2026)
- In a sheet that shows Bilal, he and the sheet's line open the animation and close it. Why (inferred): the line says what the animation shows. (App animations chat, 30 December 2026)
- Arabic lists take the Arabic comma «،», never the Latin one and never «٬». Why: Arabic words take Arabic separators. (App animations chat, 30 December 2026)
- A setting has the shortest name that is clear, centred under the screen: «تباعد الأسطر». Why (inferred): it is read in a second. (App animations chat, 30 December 2026)
- A translation shows Arabic, Franco and English together; one verse is enough. Why: there is little space. (App animations chat, 30 December 2026)
- A finished animation comes with its videos: once, repeating, and in its place; the sheet is as high as the picture needs. (App animations chat, 30 December 2026)
- Change only what was asked; "as it was before" means exactly as it was. (App animations chat, 30 December 2026)
- A correction to one animation goes to every animation that has the same thing. Why: Replay and the faint touches had to be asked for a second time, on the second animation. (App animations chat, 31 December 2026)
~~~

## 5 · Checks to add

1. **Arabic commas.** In the text of code and copy files, not in the docs: `[\u0621-\u064A\u0671-\u06D3][\u064B-\u0652]*\s*[,\u066C]\s*[\u0621-\u064A\u0671-\u06D3]`. In 3.20.1 it finds four strings to fix: two in SupportSheet and one more («الخطوط السعودية, فندق الماريوت») in `components/bundle.js`, and one in `TabBar/preview.html`. The two it finds in `nk-chat.js` are the old side of a fix. N21 asks for the same comma in the landing greeting.
2. **No Replay.** In a feature animation's code: `(?i)replay|أعد (العرض|التشغيل)|إعادة (العرض|التشغيل)`. Bookmark and Quran settings pass.
3. **Less motion.** A Swift file with `TimelineView(.animation` also has `accessibilityReduceMotion`; a Kotlin file with `withFrameNanos` also has `areAnimatorsEnabled`. Both animations pass.

## 6 · Still open

- The drawn finger and the phone's frame are not DL components yet (Proposed). Prototypes have `Device` (DL-45); native code has nothing like it.
- People who use a switch or a keyboard cannot pause it yet. Reduce Motion stops it for people who need that.
- The line under Bilal is part of the picture, so it does not grow with the phone's text size (M10 asks for 200%). A screen reader reads it.
- The Android versions have not been built or run yet.
- The blue, green and purple of the Mushaf themes, and their papers, have no tokens.
- In dark mode the line under Bilal and the names of the settings stay dark, so they cannot be read on a dark sheet. The page asks for the sheet's text colour; the Quran settings animation does not do it yet.
- The animations exist in Arabic only.

## 7 · Left out on purpose

What concerned one animation and no other: which verse and which colours it shows, the exact wording of its line, and the size of its sheet in Figma. A request that was taken back is left out too.

## 8 · Tested

Fresh readers wrote the spec of a new animation from the plugin's files alone. Two had plugin 2026.12.310145 as it is, and both broke the corrections: the screen in pieces or in pages to swipe, Bilal without movement, the largest change in the middle, nothing that repeats. Five had this page and the lines above in place, for settings in a sheet and for a gesture in an empty state, and all five kept them. What they found unclear is fixed in the page. They wrote specs, not code.
