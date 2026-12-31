# Quran settings animation: design

**Status:** approved in conversation, 2026-12-30.

## Intent
Takes the place of the gray 354 × 320 rectangle in the "Check out new features" sheet
(Figma 📜 Quran, 1757:54259). It shows what people can adjust in the Mushaf, so
they open إعدادات المصحف. (Purpose is our reading; not stated by the requester.)

## What it shows
Storyboard: Figma section "Animation 02" (1772:26183), second row. The first version showed each
setting on its own card; the requester asked for the settings to be applied on a real view.

Bilal opens it, with the sheet's text under him: "تحكم في اللغة، تباعد الأسطر، حجم الكلمات، والألوان".
Then one Mushaf page (Ad-Duha). While reading it is whole, 330 × 404, with its top line and the tab bar over
it. When the settings open it gets shorter, and keeps that one size, 330 × 262, for every setting. Each
choice changes the page, and the page keeps it, except word size. Then Bilal and the text come back, rest
for 4 s, and it repeats. 28.3 s to the rest, transparent background, no phone frame.

**Size: 354 × 406**, 86 taller than the gray rectangle. The requester allowed a taller page for more
space between the surah name, the basmala, the first line and the edges. The sheet's own Bilal and text
come out, since the picture shows them, so the sheet ends about 43 shorter than in Figma.

| # | Moment | Seconds | What happens |
|---|---|---|---|
| 1 | Bilal and the text | 0–3.7 | He rises in, the words arrive from the right, he follows them, looks up and blinks |
| 2 | Reading, tab bar | 3.7–5.1 | A touch point taps الإعدادات |
| 3 | Reading mode | 5.5–8.5 | Mushaf → translation view of verse 1: Arabic, Franco, English |
| 4 | Mushaf colour | 8.8–11.9 | Paper, surah header and verse marks: gold → blue → green |
| 5 | Line height | 12.2–15.6 | The slider moves up a step at a time. The lines spread, bands show the space between them, and the first line keeps its place |
| 6 | Ornament | 15.9–19.3 | مقوّس → مسنن → مستطيل on the page's own surah header |
| 7 | Word size | 19.6–23.0 | Two fingers move apart, then back together; words grow, then return to their normal size |
| 8 | Reading again | 23.1–24.8 | The settings close; the whole page is back, at the normal word size |
| 9 | Bilal and the text again | 24.8–28.3 | As at the start, then he looks left as in the sheet |
| 10 | Rest | 28.3–32.3 | Nothing moves |
| 11 | Round again | from 32.3 | He looks up, blinks and leaves, and the page opens. The last scene is also the first, so he does not leave and come back. A round takes 30.55 s |

Nobody taps المصحف again: the Mushaf comes back by itself as the colour setting opens.
Word size has no Figma frame. It follows the requester's screen recording of the Quran view.
Figma's translation sample is another surah's verse; here it shows Ad-Duha, verse 1. Its Franco and
English lines are typed and need a check against the app's own text.
Green ornament artwork is the Figma gold artwork recoloured with the Mushaf's green.

## Rules
- **Quran text is never typed or redrawn.** Words are cut from the Figma Mushaf
  artwork (Ad-Duha, 1629:85668 and 1797:29052). A word stays whole; verse marks stay after their verse.
- A line shows whole or not at all: no word is cut at the edge of the page.
- The first line stays where it is when the line height changes.
- Repeats after a rest on Bilal and the text (requester; 4 s is our reading of "for a bit"). No replay
  button (requester).
- Bilal is never in one frame with the Quran text. He has one face, the neutral one.
- The setting titles are centred under the page (requester).
- A touch shows where it lands: a ring leaves it, and a trail follows it while it drags. It is not a DL
  component (Proposed); its colours are DL tokens.
- It runs past 5 s, so a tap on the picture pauses and resumes it (WCAG 2.2.2).
- Reduce Motion: Bilal and the text, still.
- DL motion tokens: 100 ms select, 250 ms component change, 400 ms scene change.
- The Mushaf is gone before its translation shows, so nothing shows through the Quran text.
- Arabic. The page and its cards are light in both modes. On a dark sheet the words take the sheet's text
  colour, and what is dark gets a thin light edge. Screen readers read the sheet's text on the picture.

## Bilal
Makkah form from the DL (72465:50), 80 × 92, with these changes the requester asked for:
- **Light.** In Figma his gold fades to white across his face, and hides his eyes. Here the light keeps its
  direction but falls on his lower right edge. It slides off his face as he comes, and the eyes appear.
  The eyes are white, without a glow around them.
- **Eyes.** Faces from the DL set `_Eyes` (72465:56): ahead, left, right, down. One face changes into the
  next in 400 to 700 ms, place and shape together, on the smoothstep curve the DL's own eyes use.
- **Text.** 24 / 30.72 (Headline 1), 18 in the sheet, in two lines, 40 under him (22 in the sheet), set in
  the DL's IBM Plex Sans Arabic Regular. Arabic commas; the sheet has Latin ones. "تباعد الأسطر" (line
  spacing) in place of the sheet's "المسافة بين الاسطر" (requester).

The DL's companion rules keep Bilal's motion off spiritual screens. He opens and closes this picture at
the requester's wish. This was confirmed on the DL Advisor's account on 31 December 2026, for feature
animations only.

## Video
`animation/Exports/quran-settings.mp4` plays from the first frame to the end of the rest.
`quran-settings-loop.mp4` is one round, and repeats without a cut in players that loop. Both are
1416 × 1624 (4×), 60 fps, on white, drawn by the view's own code.

`quran-settings-in-sheet.mp4` is the whole screen with the animation in the sheet: 1206 × 2622 (3×),
60 fps, 32.3 s. Behind it is Figma's own export of the Player frame.

In Figma, the loop video sits in the sheet of the Player frame (page "📜 Mushaf V3", section
"Animation 02"), over a still of its first picture. The sheet's placeholder is 354 × 406 pt, the
animation's own size, which makes the sheet 620 pt high (it was 668). It plays and repeats in
prototype view. The Figma connection takes no video and does not play the GIFs it uploads, so a new
video has to be placed in the Figma app.

## Approaches
1. **Native timeline over Figma artwork (chosen).** Cards, slider and touches drawn in code;
   artwork and Arabic labels exported. Sharp, small, and matches Bookmark's structure.
2. Full-frame images cross-fading: quicker, but nothing can move, spread or rewrap.
3. Video or Lottie: heavier, no transparency on all targets, and a new dependency.

## Deliverables
iOS `QuranSettingsView.swift`, Android `QuranSettings.kt`, a "Quran settings" row in both
catalogues, a share package, pushed to General.

## Out of scope
Building the sheet itself, a dark Mushaf page, English, and changing the sheet's headline.

## Known limit
This Mac has no Java runtime, so the Android version cannot be compiled or run here.
