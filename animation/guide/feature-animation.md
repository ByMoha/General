# Feature animations (Proposed)

A feature animation is a small moving picture of a real Nusuk screen. It sits in a sheet or an empty state and shows what a feature can do, or a gesture people have not learned yet. It is native code that runs in the app.

**Use this page for:** "an animation for this sheet", "replace the gray rectangle", "highlight what people can do in …", "show how to …"; the "Check out new features" sheet; the phone in an empty state that teaches a gesture (DESIGN.md › Empty State, *Actionable + Onboarding*).

**Not for:** one thing that changes on a working screen (`in-app.md`, MI01–MI14), or a video for a store or social media (the film route).

**●** marks a correction from the requester (30–31 December 2026). Never trade one. The rest is how the two accepted animations were made: keep it, or say what you changed and why.

## What it is, from start to end

One picture that plays by itself, in this order:

1. ● **Opening.** In a sheet that shows Bilal, he and the sheet's line are the first scene: he rises in, and the words arrive one by one from the right. Take the sheet's own Bilal and line out, or they show twice. Without Bilal in the design, it starts on the screen.
2. ● **The real screen.** One screen of the app, in one piece, as the app draws it. It may stop before the bottom of the screen, but nothing is taken out of it or moved apart. It stays until the closing, and every change happens on it.
3. **One change at a time.** A finger touches the real control, and the screen answers the moment it lands.
4. ● **The largest change last**, such as text size. The same touch brings it back to normal: two fingers move apart and together again, or a slider goes there and back.
5. ● **Closing.** Bilal and the line come back and stay. Without Bilal, it ends on the screen with the result on it.
6. ● **Rest, then again.** The last scene stands still for 4 to 5 s, then the picture goes round, for as long as it is on screen.

It takes the time it needs: 6 s for one gesture, 28 s for five settings.

## Where it differs from the other rules

For feature animations only. Everywhere else the rule on the left stands. The first four were confirmed on the DL Advisor's account on 31 December 2026. The times in the last line come from the two animations.

| Rule | In a feature animation |
|---|---|
| M8, M10, DL-17: a cue plays once, stops within 5 s, and nothing loops | It runs longer, rests and repeats. A tap on the picture pauses it, and a tap resumes it: WCAG 2.2.2 asks for a way to pause, not for an end |
| `companion.md`: Bilal moves on three beats only, and never on a spiritual screen | He opens and closes the picture. He and the screen are never in one frame |
| `companion.md`: never re-colour him | His gold stays. Only the light on him moves, so that his eyes show |
| `in-app.md`, TY01: words one by one on the onboarding hero only | Also the line under Bilal |
| M8: 100, 250 and 400 ms | Also the ring of a touch (600 ms), his eyes (400–700 ms) and a sheet that rises inside the picture (900 ms) |

## Never

- ● **A Replay button**, on the picture, under it, or as a screen reader action. It repeats by itself.
- ● **Separate cards**, or pieces of the screen with the rest left out. No captions, page dots or swiping between demos either: it is one picture.
- ● **A step that only goes back.** The screen returns by itself while the next setting opens.
- ● **A setting whose screen has a size of its own.**
- ● **Movement, or a new size, in anything the step is not about.**
- ● **One shape swapped or cross-faded for the next.** It changes into it.
- **Quran text that is typed, redrawn, cut or half faded.**
- **Sound or vibration.**

## The picture

- ● **Size.** As wide as the space it replaces (354 in the sheet), and one size from the first frame to the last. When something needs room, make the whole picture taller and let the sheet follow it: the Quran settings went from 320 to 406 high.
- ● **The screen in it** has the full height while no setting is open. It gets shorter when the first setting opens, and keeps that one size for all of them: 404, then 262 in the Quran settings.
- ● **Where it comes from.** Sizes and behaviour: the screen recording, when there is one. Words, colours and artwork: Figma.
- ● **Air.** Leave 13 to 20 between the screen's title, its first line and its edges. Leave 20 between the screen and the setting under it, and 12 between the setting's name and its options.
- ● **The name of a setting** stands in the centre, under the screen. A gesture has no name: the finger shows it.
- **In a sheet, no phone.** The screen's content fills the width: the Mushaf page is 330 of the 354.
- **In an empty state, the phone is part of the design.** Around a 402-wide screen with corners of 54 it has an edge of 17.5 in `text-heading`, and the outer 3 of that edge are `surface-04-mist`: 437 in all. Show as much of the screen as the gesture and its result need (the top 438 in the Bookmark), and let the last 14% fade out.
- The background is clear, so it sits on any sheet. The screen in it is light and Arabic in both modes, also the controls and touches drawn over it, and it never mirrors. What stands on the sheet itself follows dark mode: the line under Bilal and the name of a setting take the sheet's text colour. What is dark (the chosen button, the ring of a touch, the pause sign) keeps its colour and gets a thin edge in that text colour at 50%.

## One setting, second by second

| Time | What happens |
|---|---|
| 0 | Its name and controls rise 8 and fade in: 400 ms, ease-out |
| 0.4 | A finger appears over the control |
| 0.9 | It lands. The control is selected in 150 ms, and the screen changes in 300 to 400 ms |
| 1.2 later | The next option, the same way. ● Three options or fewer: show them all. More: show two |
| After the last change | Nothing moves for 1 s: time to look |
| End | The controls fade out in 200 ms, ease-in. The next setting starts 250 ms after that fade begins |

- The screen keeps each change while the next settings open, except the largest one.
- ● **Hold the rest still.** When the space between lines grows, the first line keeps its place, only the lines under it move, and the words keep their size.
- ● **Draw what nobody can see.** While that space grows, a band fills it: `surface-shade-5`, with a line of 0.8 in `surface-longing` on its two edges.

## Touches

● Every touch is drawn, so that people see where to tap and where the finger goes. It shows on text, on a sheet and on a dimmed page. (Proposed: not a DL component yet.)

| Part | Value |
|---|---|
| Finger | A circle: 40 in a sheet's picture. On the screen of a phone, 56 of its 402. `text-heading` at 24%, an edge of 1 in the same ink at 50%, and inside it a white edge of 2 at 90%. These lines keep their width in points when the screen is drawn smaller |
| Arrives | Fades in over 0.25 s where it will land, 0.5 s before it lands |
| Lands | Shrinks to 0.85 in 0.15 s |
| ● Tap | As it lands, a ring leaves it: from 0.85 to 1.8 times the finger in 0.6 s, ease-out, fading to nothing. Fill 12%, edge 2 at 50% |
| Long press | The same ring, and an arc of 2 in full ink that runs once round the finger, from 12 o'clock, while the press lasts (0.5 s) |
| ● Drag | The same ring, and a trail from where the finger was 0.3 s ago: a third of its width at the tail, its full width at the finger, from clear to 24%. It moves off 0.35 s after it lands and lifts 0.2 s after it stops. On a control with steps, each step takes 0.3 s, and one starts every 0.55 s |
| Two fingers | Two of the same touch, on the content itself: apart in 0.9 s, back together in 0.85 s |
| Leaves | Back to full size in 0.15 s, then gone in 0.25 s |

## Time and curves

- What arrives rises 8 and fades in, ease-out. What leaves takes 200 ms, ease-in. What moves takes 300 to 450 ms, ease-in-out. The curves are M8's.
- A sheet inside the picture rises in 0.9 s, slower than a real one, so that the eye can follow it. It leaves in 0.4 s.
- ● A shape changes into the next, place and form together, on one smooth curve (3x² − 2x³), with no change of pace in the middle.
- One text never shows through another: the first is gone before the next one comes.
- **No cut when it goes round.** With Bilal, the last scene is also the first: after the rest he looks up, and the screen opens again. Without him, only what changed goes back, by itself, in 0.4 s: a mark fades out, a thing that moved moves back. The first finger comes 0.8 s into the picture, and 1.2 s after it went back.

## Bilal

- The form the sheet's design shows (Makkah in the Quran settings), from Figma, 80 × 92, in the centre. The line is Headline 1 Regular (24 / 30.72) in two lines, 40 under him. ● Both the text and the space are larger than in the sheet.
- ● **His eyes always show.** In Figma the light runs over his face and hides them. Keep its direction, and let it slide to his lower right edge as he comes. The eyes are white on his gold.
- He rises in over 400 ms. The words start at 0.5 s, 90 ms apart, 250 ms each. He looks along the line from right to left, looks up, and blinks once.
- ● **His eyes move from one DL face (`_Eyes`) into the next** in 400 to 700 ms.
- He and the line leave in 200 ms before the screen arrives. At the end the screen leaves first.
- While the picture rests, he is still.

## Words

- ● Arabic lists take the Arabic comma «،» (U+060C). Never the Latin one, and never «٬» (U+066C), which separates thousands.
- The line starts with a verb and names what people can change: «تحكم في اللغة، تباعد الأسطر، حجم الكلمات، والألوان».
- ● A setting has the shortest name that is clear: «تباعد الأسطر», not «المسافة بين الأسطر».
- New words go through `nusuk-content-writer`.

## Quran text and supplications

- Never typed and never redrawn. Cut whole words from Figma's Mushaf artwork, and only move and scale them.
- A line shows whole or not at all. A verse mark stays after its verse. When words grow, the lines rewrap and no word crosses another.
- ● A translation shows three lines together: Arabic, Franco (the Arabic in Latin letters) and English. One verse is enough.
- A supplication is the approved text from Figma, never reworded.

## Code

- **One timeline.** One function takes a time in seconds and returns everything the picture shows at that moment; the view only draws it. No chained animations. So a pause stops the clock, a video asks the same function 60 times a second, and any moment can be checked on its own.
- iOS: SwiftUI, `TimelineView(.animation(paused:))` and `Canvas`. Android: Compose, `withFrameNanos` and `Canvas`. Both files have the same numbers.
- Draw in Figma's units and scale by the width.
- Artwork with text goes in as images at 4 times its size. Controls and touches are drawn with the DL's tokens.
- The view takes `theme`, `isPlaying` and `restartID`. It starts again when it comes back on screen.
- Start from a worked example (below): keep its clock, touches and curves, and change what it draws.

## Pause, less motion, screen readers

- A tap anywhere on the picture pauses it, and the next tap goes on from there. While it is paused, a play sign stands in the middle: `surface-01-white`, on a circle of 40 to 48 in `surface-10-ink` at 90%.
- Reduce Motion (Remove animations on Android): one still picture, the last scene without a finger. A tap does nothing.
- When only the picture shows the line, a screen reader reads the line there. When the words stand beside it, the picture is hidden from the screen reader.
- **Not solved in the two examples:** people who use a switch or a keyboard cannot pause it, and the line in the picture does not grow with the phone's text size. Solve both in a new one, or say in the hand-over that they are open.

## How the work goes

- Look at the real screen first: its Figma frames, and the recording.
- ● Decide the details yourself, and say what you decided.
- ● Change only what was asked. "As it was before" means exactly as it was.
- ● A correction to one animation goes to every animation that has the same thing, in the same round.

## What you hand over

1. The iOS view and the Android composable, with their artwork and the DL's token files.
2. ● Two MP4s of the picture: one that plays once, from the first frame to the end of the rest, and one that repeats without a cut.
3. ● An MP4 of the whole screen with the animation in its place. The sheet's height follows the picture.
4. A line on what is not the design's: words you wrote, colours without a token, anything not tried on a device.

The videos are H.264 at 60 frames a second, drawn by the same code, on the colour the picture sits on: white in the sheet, `surface-02-ivory` in an empty state. The picture is about 4 times its size in the app (1416 × 1624 for the Quran settings), the whole screen 3 times (1206 × 2622). Only Figma's desktop app can place a video in a frame (the shapes menu, *Image/video…*). The Figma connection takes no video, and a GIF stays still.

## Check it before you send it

Make stills of the first frame, the moment each touch lands, the end of each step, the rest, and the first second of the second round.

- [ ] One real screen from the opening to the closing. The picture has one size, and so has the screen in every setting.
- [ ] Each touch shows at the size it has on a phone. A tap has its ring, a drag its trail.
- [ ] In each step nothing moved that the step is not about: lay its first and last still over each other.
- [ ] The largest change is last, and it is back to normal before the closing.
- [ ] It rests 4 to 5 s and goes round without a cut. No Replay anywhere. A tap pauses and resumes it.
- [ ] Bilal's eyes show in every still, and he is never in one frame with the screen.
- [ ] Arabic commas. No word of the Quran is cut or typed.
- [ ] Reduce Motion shows the last scene. On a dark sheet the line and the names can be read (4.5 to 1 or more), and nothing dark loses its shape.
- [ ] iOS and Android have the same numbers. The videos are made.
- [ ] What was corrected here is right in the other animations too.

## Worked examples

| | Bookmark | Quran settings |
|---|---|---|
| Where | The phone in an empty state, 235 wide | "Check out new features", 354 × 406 |
| Shows | One gesture: long press a verse, pick a type, close | Bilal, then five settings on one Mushaf page |
| Time | 5.7 s, rests 5 s | 28.3 s, rests 4 s |
| iOS | [BookmarkHintView.swift](https://github.com/ByMoha/General/blob/main/animation/NusukMotion/BookmarkHintView.swift) | [QuranSettingsView.swift](https://github.com/ByMoha/General/blob/main/animation/NusukMotion/QuranSettingsView.swift) |
| Android (not run on a device yet) | [BookmarkHint.kt](https://github.com/ByMoha/General/blob/main/animation/android/app/src/main/java/sa/nusuk/motion/BookmarkHint.kt) | [QuranSettings.kt](https://github.com/ByMoha/General/blob/main/animation/android/app/src/main/java/sa/nusuk/motion/QuranSettings.kt) |
| Copy from it | The clock, a tap, a long press, a sheet that rises | Bilal and his line, a drag, two fingers, a round without a cut |

The videos are in [Exports](https://github.com/ByMoha/General/tree/main/animation/Exports), and the second-by-second scenes of the Quran settings in its [design note](https://github.com/ByMoha/General/blob/main/docs/superpowers/specs/2026-12-30-quran-settings-animation-design.md).
