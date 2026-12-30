# Quran settings animation: design

**Status:** approved in conversation, 2026-12-30.

## Intent
Takes the place of the gray 354 × 320 rectangle in the "Check out new features" sheet
(Figma 📜 Quran, 1757:54259). It shows what people can adjust in the Mushaf, so
they open إعدادات المصحف. (Purpose is our reading; not stated by the requester.)

## What it shows
Storyboard: Figma section "Animation 02" (1772:26183), second row. The first version showed each
setting on its own card; the requester asked for the settings to be applied on a real view.

One Mushaf page (Ad-Duha) stays on screen. While reading it is whole, 330 × 404, with its top line
and the tab bar over it. When the settings open it gets shorter, and keeps that one size, 330 × 262,
for every setting. Each choice changes the page, and the page keeps it, except word size. 18.9 s, then a rest, transparent
background, no phone frame.

**Size: 354 × 406**, 86 taller than the gray rectangle. The requester allowed a taller page for more
space between the surah name, the basmala, the first line and the edges. The sheet grows by 86.

| # | Moment | Seconds | What changes on the page |
|---|---|---|---|
| 1 | Reading, tab bar | 0–1.4 | A touch point taps الإعدادات |
| 2 | Reading mode | 1.8–4.8 | Mushaf → translation view of verse 1: Arabic, Franco, English |
| 3 | Mushaf colour | 5.1–8.2 | Paper, surah header and verse marks: gold → blue → green |
| 4 | Line height | 8.5–11.1 | The slider moves up a step at a time; the lines spread, and the first line keeps its place |
| 5 | Word size | 11.4–14.5 | Two fingers move apart, then back together; words grow, then return to their normal size |
| 6 | Ornament | 14.8–18.2 | مقوّس → مسنن → مستطيل on the page's own surah header |
| 7 | Reading again | 18.3–18.9 | The settings close; the whole page is back, at the normal word size |
| 8 | Rest, then again | 18.9–24.7 | It rests for 5 s, goes back to gold, and starts over |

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
- Loops with a 5 s rest on the whole page, as Bookmark first did. No replay button (requester).
- It runs past 5 s, so a tap on the picture pauses and resumes it (WCAG 2.2.2).
- Reduce Motion: one still frame.
- DL motion tokens: 100 ms select, 250 ms component change, 400 ms scene change.
- The Mushaf is gone before its translation shows, so nothing shows through the Quran text.
- Arabic, light theme only. Hidden from screen readers: the sheet's headline carries the meaning.

## Approaches
1. **Native timeline over Figma artwork (chosen).** Cards, slider and touches drawn in code;
   artwork and Arabic labels exported. Sharp, small, and matches Bookmark's structure.
2. Full-frame images cross-fading: quicker, but nothing can move, spread or rewrap.
3. Video or Lottie: heavier, no transparency on all targets, and a new dependency.

## Deliverables
iOS `QuranSettingsView.swift`, Android `QuranSettings.kt`, a "Quran settings" row in both
catalogues, a share package, pushed to General.

## Out of scope
Building the sheet itself, dark theme, English, and changing the sheet's headline.

## Known limit
This Mac has no Java runtime, so the Android version cannot be compiled or run here.
