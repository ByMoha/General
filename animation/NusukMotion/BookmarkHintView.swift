import SwiftUI

/// Teaches how to bookmark a verse: long press the verse, pick a bookmark type in the sheet,
/// close the sheet, and the verse shows its bookmark.
///
/// Screens: Figma 📜 Quran › section "Animation" (1609:81761).
/// The view is the top of a phone showing those screens, fading out at the bottom so it sits on
/// any background. Its shape is 437 × 455.5 (235 × 245 points in the empty state); it scales
/// with its width. The four screen layers are images exported from the Figma screens
/// (`BookmarkMushaf`, `BookmarkMushafSaved`, `BookmarkSheet`, `BookmarkSheetSaved`); the Quran
/// text is the Mushaf artwork itself and is never redrawn. They show the light theme in Arabic.
///
/// It rests on the bookmarked verse, then repeats, for as long as it is on screen. Change `restartID` to
/// start again from the first frame. It moves by itself for longer than 5 s, so a tap on the picture pauses
/// and resumes it (WCAG 2.2.2). With Reduce Motion it shows the bookmarked verse, still.
/// The phone frame and the touch point are not DL components (Proposed): they are drawn with
/// DL colours, radii and opacities.
struct BookmarkHintView: View {
    var theme: NusukBrandTheme = .gold
    /// Pauses and resumes it where it is.
    var isPlaying: Bool = true
    /// Change this value to start again from the first frame.
    var restartID: Int = 0

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    /// Time already played before the last pause, and when the current run began.
    @State private var banked: TimeInterval = 0
    @State private var resumedAt: Date?
    /// Paused by a tap on the picture.
    @State private var tapPaused = false

    var body: some View {
        // The exported screens are light, so the overlays use the light palette in both modes.
        let colors = NusukColors.resolve(theme, dark: false)
        let running = isPlaying && !tapPaused && !reduceMotion

        Color.clear
            .aspectRatio(Spec.canvas, contentMode: .fit)
            .overlay {
                GeometryReader { proxy in
                    TimelineView(.animation(paused: !running)) { context in
                        let frame = reduceMotion ? Spec.Frame.rest : Spec.frame(at: elapsed(at: context.date))
                        scene(frame, colors: colors, scale: proxy.size.width / Spec.canvas.width)
                    }
                }
            }
            .overlay { if tapPaused { pausedBadge(colors) } }
            // A picture of the screen: it never mirrors.
            .environment(\.layoutDirection, .leftToRight)
            .contentShape(Rectangle())
            .onTapGesture {
                if !reduceMotion && isPlaying { tapPaused.toggle() }
            }
            .accessibilityHidden(true)
            // Coming back to the screen starts it again.
            .onAppear(perform: restart)
            .onChange(of: running) { _, now in
                if now {
                    resumedAt = .now
                } else {
                    banked = elapsed(at: .now)
                    resumedAt = nil
                }
            }
            .onChange(of: restartID) { restart() }
    }

    private func elapsed(at date: Date) -> TimeInterval {
        banked + (resumedAt.map { max(0, date.timeIntervalSince($0)) } ?? 0)
    }

    private func restart() {
        banked = 0
        tapPaused = false
        resumedAt = isPlaying && !reduceMotion ? .now : nil
    }

    /// Says that a tap will play it again.
    private func pausedBadge(_ colors: NusukColors) -> some View {
        Image(systemName: "play.fill")
            .font(.system(size: 16))
            .foregroundStyle(colors.surface.white01)
            .frame(width: 40, height: 40)
            .background(colors.surface.ink10.opacity(NusukOpacity.strong), in: Circle())
    }

    /// The phone: its body, the screen inside it, and the fade at the bottom.
    private func scene(_ frame: Spec.Frame, colors: NusukColors, scale: CGFloat) -> some View {
        let canvas = CGSize(width: Spec.canvas.width * scale, height: Spec.canvas.height * scale)
        let bezel = Spec.bezel * scale
        let screenRadius = NusukRadius.ios * scale
        let body = RoundedRectangle(cornerRadius: screenRadius + bezel, style: .continuous)

        return ZStack(alignment: .topLeading) {
            // Taller than the view, so its bottom corners are never seen.
            body.fill(colors.text.heading)
                .overlay { body.strokeBorder(colors.surface.mist04, lineWidth: Spec.rim * scale) }
                .frame(width: canvas.width, height: canvas.height * 2)

            screen(frame, colors: colors, scale: scale)
                .clipShape(UnevenRoundedRectangle(
                    topLeadingRadius: screenRadius, topTrailingRadius: screenRadius, style: .continuous))
                .offset(x: bezel, y: bezel)
        }
        .frame(width: canvas.width, height: canvas.height, alignment: .topLeading)
        .clipped()
        .mask {
            LinearGradient(
                stops: [.init(color: .black, location: 0), .init(color: .black, location: Spec.fadeFrom),
                        .init(color: .clear, location: 1)],
                startPoint: .top, endPoint: .bottom)
        }
    }

    /// What the phone shows, in screen units (402 wide).
    private func screen(_ frame: Spec.Frame, colors: NusukColors, scale: CGFloat) -> some View {
        let size = CGSize(width: Spec.screen.width * scale, height: Spec.screen.height * scale)
        let sheetTop = (Spec.sheetStart - (Spec.sheetStart - Spec.sheetTop) * frame.sheet) * scale

        return ZStack(alignment: .topLeading) {
            Image("BookmarkMushaf").resizable().frame(width: size.width, height: size.height)
            Image("BookmarkMushafSaved").resizable().frame(width: size.width, height: size.height)
                .opacity(frame.saved)

            colors.overlay.backdrop.opacity(frame.sheet)

            // The finger on the verse stays on the page: the sheet rises over it.
            if let touch = frame.touch, touch.onPage {
                touchPoint(touch, colors: colors, scale: scale)
            }

            ZStack {
                Image("BookmarkSheet").resizable()
                Image("BookmarkSheetSaved").resizable().opacity(frame.chipSaved)
            }
            .frame(width: size.width, height: Spec.sheetHeight * scale)
            .offset(y: sheetTop)

            if let touch = frame.touch, !touch.onPage {
                touchPoint(touch, colors: colors, scale: scale)
            }
        }
        .frame(width: size.width, height: size.height, alignment: .topLeading)
        .clipped()
    }

    /// A finger. A ring leaves it when it lands.
    private func touchPoint(_ touch: Spec.Touch, colors: NusukColors, scale: CGFloat) -> some View {
        let ink = colors.text.heading
        let diameter = Spec.touchDiameter * scale
        let ring = diameter * Spec.ringSize(touch.pulse)

        return ZStack {
            Circle().fill(ink.opacity(NusukOpacity.focus))
                .overlay { Circle().stroke(ink.opacity(NusukOpacity.medium), lineWidth: NusukBorder.thick) }
                .frame(width: ring, height: ring)
                .opacity(touch.pulse > 0 ? 1 - touch.pulse : 0)

            ZStack {
                // Dark with a white edge inside, so that it shows on the text, the dimmed page and the sheet.
                Circle().fill(ink.opacity(Spec.touchFill))
                Circle().stroke(ink.opacity(NusukOpacity.medium), lineWidth: NusukBorder.thin)
                Circle().inset(by: NusukBorder.medium)
                    .stroke(colors.surface.white01.opacity(NusukOpacity.strong), lineWidth: NusukBorder.thick)
                // Fills round while the finger stays down: the press is a long one.
                Circle()
                    .trim(from: 0, to: touch.hold)
                    .stroke(ink, style: StrokeStyle(lineWidth: NusukBorder.thick, lineCap: .round))
                    .rotationEffect(.degrees(-90))
                    .padding(-NusukSpace.xxs)
                    .opacity(touch.hold > 0 ? 1 : 0)
            }
            .frame(width: diameter, height: diameter)
            .scaleEffect(touch.scale)
            .opacity(touch.opacity)
        }
        .position(x: touch.point.x * scale, y: touch.point.y * scale)
    }
}

// MARK: - Spec

private enum Spec {
    /// The part of the 402 × 874 screen that is shown: its top 438.
    static let screen = CGSize(width: 402, height: 438)
    /// The phone's edge around the screen, and the lighter rim on it, in screen units.
    static let bezel: CGFloat = 17.5
    static let rim: CGFloat = 3
    /// The whole view: the screen plus the edge on the left, right and top.
    static let canvas = CGSize(width: screen.width + bezel * 2, height: screen.height + bezel)
    /// Where the fade to nothing begins, as a share of the height.
    static let fadeFrom: CGFloat = 0.86

    /// Where the top of the sheet rests and where it starts from (just below the part of the screen that is shown),
    /// and the height of the sheet image, in screen units.
    static let sheetTop: CGFloat = 71
    static let sheetStart: CGFloat = 480
    static let sheetHeight: CGFloat = 400
    static let touchDiameter: CGFloat = 56
    static let touchFill = 0.24

    // Where the finger goes, in screen units.
    static let verse = CGPoint(x: 80, y: 309)             // verse 21 of Al-Layl, the last on its line
    static let chip = CGPoint(x: 333, y: sheetTop + 177)   // the «توقف» chip
    static let close = CGPoint(x: 40, y: sheetTop + 41)   // the sheet's close button

    // Timeline, in seconds.
    static let pressAt: Double = 0.8
    static let pressHold: Double = 0.5
    static let sheetUpAt: Double = 1.7
    static let sheetUp: Double = 0.9        // slower than a real sheet, so the eye can follow it
    static let chipAt: Double = 3.2
    static let closeAt: Double = 4.8
    static let sheetDown: Double = 0.4      // DL `page` token
    /// From a touch appearing to the finger being down.
    static let tapDown: Double = 0.5
    /// The ring that leaves a touch when it lands.
    static let ring: Double = 0.6
    /// The sheet has gone: it rests on the bookmarked verse, the bookmark fades, and it goes round.
    static let end: Double = closeAt + tapDown + sheetDown
    static let rest: Double = 5
    static let reset: Double = 0.4
    static let cycle: Double = end + rest + reset + 0.4

    struct Touch {
        var point: CGPoint
        var opacity: Double
        var scale: Double
        /// How far the ring that left it when it landed has gone, from 0 to 1.
        var pulse: Double
        /// 0…1 while a long press is held; 0 for a tap.
        var hold: Double
        /// True for the touch on the verse, which is under the sheet.
        var onPage: Bool
    }

    struct Frame {
        /// 0…1: the verse shows its bookmark.
        var saved: Double
        /// 0…1: the sheet is up.
        var sheet: Double
        /// 0…1: the chip is filled.
        var chipSaved: Double
        var touch: Touch?

        static let rest = Frame(saved: 1, sheet: 0, chipSaved: 1, touch: nil)
    }

    static func frame(at elapsed: TimeInterval) -> Frame {
        let t = elapsed.truncatingRemainder(dividingBy: cycle)
        let chipDown = chipAt + tapDown
        let closeDown = closeAt + tapDown

        // The sheet rises with the DL ease-in-out and leaves with the DL ease-in.
        let up = bezier(0.4, 0, 0.2, 1, at: ramp(t, sheetUpAt, sheetUp))
        let down = bezier(0.4, 0, 1, 1, at: ramp(t, closeDown, sheetDown))

        let chipSaved = ramp(t, chipDown, 0.25)
        // The verse changes under the sheet, with the chip, and goes back at the end of the rest.
        let saved = chipSaved * (1 - ramp(t, end + rest, reset))

        let touch = gesture(t, at: pressAt, hold: pressHold, point: verse)
            ?? gesture(t, at: chipAt, hold: 0, point: chip)
            ?? gesture(t, at: closeAt, hold: 0, point: close)

        return Frame(saved: saved, sheet: up * (1 - down), chipSaved: chipSaved, touch: touch)
    }

    /// One touch: the point fades in, presses, holds for `hold`, lifts and fades out. Its ring leaves as it lands.
    private static func gesture(_ t: Double, at start: Double, hold: Double, point: CGPoint) -> Touch? {
        let end = start + max(0.9 + hold, tapDown + ring)
        guard t >= start, t < end else { return nil }
        let appear = ramp(t, start, 0.25)
        let press = ramp(t, start + 0.35, 0.15)
        let lift = ramp(t, start + tapDown + hold, 0.15)
        let leave = ramp(t, start + 0.65 + hold, 0.25)
        return Touch(
            point: point,
            opacity: appear * (1 - leave),
            scale: 1 - 0.15 * (press - lift),
            pulse: ramp(t, start + tapDown, ring),
            hold: hold > 0 ? ramp(t, start + tapDown, hold) * (1 - lift) : 0,
            onPage: hold > 0
        )
    }

    /// The ring grows from the edge of the pressed finger, with the DL ease-out. In sizes of the finger.
    static func ringSize(_ pulse: Double) -> Double { 0.85 + 0.95 * bezier(0, 0, 0.2, 1, at: pulse) }

    /// 0 before `start`, 1 after `start + duration`, linear between.
    private static func ramp(_ t: Double, _ start: Double, _ duration: Double) -> Double {
        min(1, max(0, (t - start) / duration))
    }

    /// y of cubic-bezier(x1, y1, x2, y2) at x, by bisection on the curve parameter.
    private static func bezier(_ x1: Double, _ y1: Double, _ x2: Double, _ y2: Double, at x: Double) -> Double {
        func value(_ a: Double, _ b: Double, _ s: Double) -> Double {
            let r = 1 - s
            return 3 * r * r * s * a + 3 * r * s * s * b + s * s * s
        }
        var low = 0.0, high = 1.0
        for _ in 0..<24 {
            let mid = (low + high) / 2
            if value(x1, x2, mid) < x { low = mid } else { high = mid }
        }
        return value(y1, y2, (low + high) / 2)
    }
}

#Preview {
    BookmarkHintView().frame(width: 235)
}
