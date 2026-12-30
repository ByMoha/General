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
/// It plays once and rests on the bookmarked verse. Change `restartID` to play it again, or give a
/// `replayLabel` to show a replay button under the picture. With Reduce Motion it shows that last
/// frame, still, and there is nothing to replay.
/// The phone frame and the touch point are not DL components (Proposed): they are drawn with
/// DL colours, radii and opacities.
struct BookmarkHintView: View {
    var theme: NusukBrandTheme = .gold
    /// Pauses and resumes it where it is.
    var isPlaying: Bool = true
    /// Change this value to start again from the first frame.
    var restartID: Int = 0
    /// Text of the replay button, already localized. The button appears under the picture once it has
    /// played; its space is kept from the start, so nothing moves. `nil` leaves it out.
    var replayLabel: String? = nil

    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    /// Time already played before the last pause, and when the current run began.
    @State private var banked: TimeInterval = 0
    @State private var resumedAt: Date?
    /// True once it has played: the timeline stops asking for frames.
    @State private var finished = false

    var body: some View {
        if let replayLabel, !reduceMotion {
            VStack(spacing: NusukSpace.xs) {
                picture
                replayButton(replayLabel)
            }
        } else {
            picture
        }
    }

    private func replayButton(_ label: String) -> some View {
        let colors = NusukColors.resolve(theme, dark: colorScheme == .dark)
        return Button(action: restart) {
            Text(label)
                .font(.system(size: NusukType.notes1Regular.size))
                .foregroundStyle(colors.button.secondaryContent)
                .padding(.horizontal, NusukButton.paddingMd)
                .frame(minHeight: NusukButton.heightMd)
                .background(colors.button.secondarySurface, in: Capsule())
        }
        .buttonStyle(.plain)
        .opacity(finished ? 1 : 0)
        .disabled(!finished)
        .accessibilityHidden(!finished)
        // DL `ui` token, ease-out, to arrive; it leaves at once when tapped.
        .animation(finished ? Animation.timingCurve(0, 0, 0.2, 1, duration: 0.25) : nil, value: finished)
    }

    private var picture: some View {
        // The exported screens are light, so the overlays use the light palette in both modes.
        let colors = NusukColors.resolve(theme, dark: false)
        let running = isPlaying && !reduceMotion && !finished

        return Color.clear
            .aspectRatio(Spec.canvas, contentMode: .fit)
            .overlay {
                GeometryReader { proxy in
                    TimelineView(.animation(paused: !running)) { context in
                        let frame = reduceMotion ? Spec.Frame.rest : Spec.frame(at: elapsed(at: context.date))
                        scene(frame, colors: colors, scale: proxy.size.width / Spec.canvas.width)
                    }
                }
            }
            // A picture of the screen: it never mirrors.
            .environment(\.layoutDirection, .leftToRight)
            .accessibilityHidden(true)
            .onAppear {
                // Coming back to the screen after it finished plays it again.
                if finished { restart() } else if running { resumedAt = .now }
            }
            .onChange(of: running) { _, now in
                if now {
                    resumedAt = .now
                } else {
                    banked = elapsed(at: .now)
                    resumedAt = nil
                }
            }
            .onChange(of: restartID) { restart() }
            .task(id: Run(isRunning: running, restartID: restartID)) {
                if running { await finishWhenDone() }
            }
    }

    private func elapsed(at date: Date) -> TimeInterval {
        banked + (resumedAt.map { max(0, date.timeIntervalSince($0)) } ?? 0)
    }

    private struct Run: Equatable {
        var isRunning: Bool
        var restartID: Int
    }

    private func restart() {
        banked = 0
        resumedAt = isPlaying && !reduceMotion ? .now : nil
        finished = false
    }

    /// Waits out what is left to play. Cancelled when it is paused, restarted or leaves the screen.
    private func finishWhenDone() async {
        while !Task.isCancelled {
            let left = Spec.end - elapsed(at: .now)
            if left <= 0 {
                finished = true
                return
            }
            try? await Task.sleep(for: .seconds(left))
        }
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
                touchPoint(touch, color: colors.text.heading, scale: scale)
            }

            ZStack {
                Image("BookmarkSheet").resizable()
                Image("BookmarkSheetSaved").resizable().opacity(frame.chipSaved)
            }
            .frame(width: size.width, height: Spec.sheetHeight * scale)
            .offset(y: sheetTop)

            if let touch = frame.touch, !touch.onPage {
                touchPoint(touch, color: colors.text.heading, scale: scale)
            }
        }
        .frame(width: size.width, height: size.height, alignment: .topLeading)
        .clipped()
    }

    private func touchPoint(_ touch: Spec.Touch, color: Color, scale: CGFloat) -> some View {
        let diameter = Spec.touchDiameter * scale
        return ZStack {
            Circle().fill(color.opacity(NusukOpacity.focus))
            Circle().strokeBorder(color.opacity(NusukOpacity.disabled), lineWidth: NusukBorder.medium)
            // Fills round while the finger stays down: the press is a long one.
            Circle()
                .trim(from: 0, to: touch.hold)
                .stroke(color, style: StrokeStyle(lineWidth: NusukBorder.thick, lineCap: .round))
                .rotationEffect(.degrees(-90))
                .padding(-NusukSpace.xxs)
                .opacity(touch.hold > 0 ? 1 : 0)
        }
        .frame(width: diameter, height: diameter)
        .scaleEffect(touch.scale)
        .opacity(touch.opacity)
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
    static let touchDiameter: CGFloat = 48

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
    /// The sheet has gone: it rests on the bookmarked verse. What moves runs from `pressAt` to here,
    /// 4.9 s: motion that starts by itself stops within 5 s (M10, WCAG 2.2.2).
    static let end: Double = closeAt + tapDown + sheetDown

    struct Touch {
        var point: CGPoint
        var opacity: Double
        var scale: Double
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

    static func frame(at t: TimeInterval) -> Frame {
        if t >= end { return .rest }
        let chipDown = chipAt + tapDown
        let closeDown = closeAt + tapDown

        // The sheet rises with the DL ease-in-out and leaves with the DL ease-in.
        let up = bezier(0.4, 0, 0.2, 1, at: ramp(t, sheetUpAt, sheetUp))
        let down = bezier(0.4, 0, 1, 1, at: ramp(t, closeDown, sheetDown))

        let chipSaved = ramp(t, chipDown, 0.25)

        let touch = gesture(t, at: pressAt, hold: pressHold, point: verse)
            ?? gesture(t, at: chipAt, hold: 0, point: chip)
            ?? gesture(t, at: closeAt, hold: 0, point: close)

        // The verse changes under the sheet, with the chip.
        return Frame(saved: chipSaved, sheet: up * (1 - down), chipSaved: chipSaved, touch: touch)
    }

    /// One touch: the point fades in, presses, holds for `hold`, lifts and fades out.
    private static func gesture(_ t: Double, at start: Double, hold: Double, point: CGPoint) -> Touch? {
        let end = start + 0.9 + hold
        guard t >= start, t < end else { return nil }
        let appear = ramp(t, start, 0.25)
        let press = ramp(t, start + 0.35, 0.15)
        let lift = ramp(t, start + tapDown + hold, 0.15)
        let leave = ramp(t, start + 0.65 + hold, 0.25)
        return Touch(
            point: point,
            opacity: appear * (1 - leave),
            scale: 1 - 0.15 * (press - lift),
            hold: hold > 0 ? ramp(t, start + tapDown, hold) * (1 - lift) : 0,
            onPage: hold > 0
        )
    }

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
