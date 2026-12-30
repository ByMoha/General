# Quran settings animation: design

**Status:** approved in conversation, 2026-12-30.

## Intent
Replaces the gray 354 × 320 rectangle in the "Check out new features" sheet
(Figma 📜 Quran, 1757:54259). It shows what people can adjust in the Mushaf, so
they open إعدادات المصحف. (Purpose is our reading; not stated by the requester.)

## What it shows
Storyboard: Figma section "Animation 02" (1772:26183). One setting at a time, centred,
on a transparent background, no phone frame.

| # | Scene | About | Motion |
|---|---|---|---|
| 1 | Tab bar | 1.6 s | A touch point taps الإعدادات |
| 2 | Reading mode | 2.6 s | Selection moves المصحف → الترجمة, then the language field appears |
| 3 | Mushaf colour | 2.7 s | Selection steps ذهبي → أخضر → أزرق |
| 4 | Line height | 2.8 s | The slider moves up a step at a time; the two verse lines spread |
| 5 | Word size | 3.3 s | Two fingers pinch out: words grow and rewrap onto new lines |
| 6 | Ornament | 1.9 s | مقوّس → مسنن, and the surah header changes with it |

Scene 5 has no Figma frame. It follows the requester's screen recording of the Quran view:
at each step the lines rewrap at once and the page grows into the new size, reading order kept.

## Rules
- **Quran text is never typed or redrawn.** Lines and words are cut from the Figma Mushaf
  artwork (Ad-Duha, 1629:85668). A word stays whole; verse marks stay after their verse.
- Plays once, rests on the last scene. Optional replay button, as in Bookmark.
- It runs past 5 s, so a tap on the picture pauses and resumes it (WCAG 2.2.2).
- Reduce Motion: one still frame, no replay.
- DL motion tokens: 100 ms select, 250 ms component change, 400 ms scene change.
- One scene is gone before the next arrives, so nothing shows through the Quran text.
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
