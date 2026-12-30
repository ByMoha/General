# Quran settings animation: design

**Status:** approved in conversation, 2026-12-30.

## Intent
Replaces the gray 354 × 320 rectangle in the "Check out new features" sheet
(Figma 📜 Quran, 1757:54259). It shows what people can adjust in the Mushaf, so
they open إعدادات المصحف. (Purpose is our reading; not stated by the requester.)

## What it shows
Storyboard: Figma section "Animation 02" (1772:26183), second row. The first version showed each
setting on its own card; the requester asked for the settings to be applied on a real view.

One Mushaf page (Ad-Duha) stays on screen. Settings open under it, each choice changes the page, and
the page keeps every change. 17.6 s, transparent background, no phone frame.

| # | Moment | Seconds | What changes on the page |
|---|---|---|---|
| 1 | Reading, tab bar | 0–1.3 | A touch point taps الإعدادات; the page moves up to make room |
| 2 | Reading mode | 1.6–4.9 | Mushaf → translation view → back |
| 3 | Mushaf colour | 5.1–8.3 | Paper, surah header and verse marks: gold → blue → green |
| 4 | Line height | 8.6–11.4 | The slider moves up a step at a time; the lines spread |
| 5 | Word size | 11.7–14.3 | Two fingers move apart on the page; words grow and rewrap |
| 6 | Ornament | 14.6–16.9 | مقوّس → مسنن on the page's own surah header |
| 7 | Reading again | 17–17.6 | The settings close; the page rests as it was set |

Word size has no Figma frame. It follows the requester's screen recording of the Quran view.
Figma's translation sample is another surah's verse; here it shows Ad-Duha, verse 1, so the page
stays the same surah. Its English line is typed and needs a check against the app's own translation.

## Rules
- **Quran text is never typed or redrawn.** Words are cut from the Figma Mushaf
  artwork (Ad-Duha, 1629:85668 and 1797:29052). A word stays whole; verse marks stay after their verse.
- A line shows whole or not at all: no word is cut at the edge of the page.
- Plays once, rests on the whole page. Optional replay button, as in Bookmark.
- It runs past 5 s, so a tap on the picture pauses and resumes it (WCAG 2.2.2).
- Reduce Motion: one still frame, no replay.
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
