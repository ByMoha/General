import SwiftUI

/// Shows what people can adjust in the Mushaf, one setting at a time: reading mode, colour,
/// line height, word size and ornament, starting from the settings tab.
///
/// Storyboard: Figma 📜 Quran › section "Animation 02" (1772:26183). It takes the place of the gray
/// rectangle in the "Check out new features" sheet (1757:54259). Its shape is 354 × 320, it scales with
/// its width, and its background is clear.
///
/// The Quran text is never typed or redrawn: whole words are cut from the Figma Mushaf artwork
/// (Ad-Duha, 1629:85668) and only moved and scaled. Words, labels and headers are in one image,
/// `QuranSettingsArt`; cards, slider and touches are drawn here. It shows the light theme in Arabic.
///
/// It plays once and rests on the last setting. Change `restartID` to play it again, or give a
/// `replayLabel` to show a replay button under the picture. It is longer than 5 s, so a tap on the
/// picture pauses and resumes it (WCAG 2.2.2). With Reduce Motion it shows the last frame, still.
/// The touch points are not DL components (Proposed): they are drawn with DL colours and opacities.
struct QuranSettingsView: View {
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
    /// Paused by a tap on the picture.
    @State private var tapPaused = false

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
        // The artwork is light, so what is drawn around it uses the light palette in both modes.
        let colors = NusukColors.resolve(theme, dark: false)
        let running = isPlaying && !tapPaused && !reduceMotion && !finished
        let still = reduceMotion

        return Color.clear
            .aspectRatio(Spec.canvas, contentMode: .fit)
            .overlay {
                TimelineView(.animation(paused: !running)) { context in
                    let time = still ? Spec.end : elapsed(at: context.date)
                    Canvas { canvas, size in
                        canvas.scaleBy(x: size.width / Spec.canvas.width, y: size.width / Spec.canvas.width)
                        Painter(colors: colors).draw(at: time, paused: tapPaused, in: canvas)
                    }
                }
            }
            // A picture of the screen: it never mirrors.
            .environment(\.layoutDirection, .leftToRight)
            .contentShape(Rectangle())
            .onTapGesture {
                if !finished && !reduceMotion && isPlaying { tapPaused.toggle() }
            }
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
        tapPaused = false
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
}

// MARK: - Drawing

/// Draws one moment of the animation, in the 354 × 320 units of the Figma frames.
private struct Painter {
    let colors: NusukColors

    func draw(at time: TimeInterval, paused: Bool, in canvas: GraphicsContext) {
        for (index, scene) in Spec.scenes.enumerated() {
            let t = time - scene.start
            let isLast = index == Spec.scenes.count - 1
            // Arrives with ease-out over the DL `page` token; leaves with ease-in, faster. One is gone
            // before the next arrives, so nothing ever shows through the Quran text.
            let arrive = index == 0 ? 1 : Spec.easeOut(Spec.ramp(t, 0, 0.4))
            let leave = isLast ? 0 : Spec.easeIn(Spec.ramp(t, scene.duration - 0.2, 0.2))
            let opacity = arrive * (1 - leave)
            guard opacity > 0 else { continue }

            var layer = canvas
            layer.opacity = opacity
            layer.translateBy(x: 0, y: 8 * (1 - arrive))
            layer.drawLayer { context in
                switch scene.kind {
                case .tabs: tabs(t, context)
                case .mode: mode(t, context)
                case .colour: colour(t, context)
                case .lineHeight: lineHeight(t, context)
                case .wordSize: wordSize(t, context)
                case .ornament: ornament(t, context)
                }
            }
        }
        if paused { pausedBadge(canvas) }
    }

    // MARK: Scenes

    private func tabs(_ t: Double, _ c: GraphicsContext) {
        let bar = CGRect(x: 23.5, y: 130, width: 247, height: 51)
        let home = CGRect(x: 279.6, y: 130, width: 51, height: 51)
        for box in [bar, home] {
            let shape = Path(roundedRect: box, cornerRadius: box.height / 2)
            c.fill(shape, with: .linearGradient(
                Gradient(colors: [colors.surface.ivory02, colors.surface.white01]),
                startPoint: CGPoint(x: 0, y: box.minY), endPoint: CGPoint(x: 0, y: box.minY + 18)))
            c.stroke(shape, with: .color(colors.surface.ivory02), lineWidth: Spec.hairline)
        }
        let tap = Spec.tap(t, at: Spec.tabTap, point: CGPoint(x: 59.8, y: 155.5))
        let pressed = Spec.ramp(t, Spec.tabTap + Spec.tapDown - 0.1, 0.1)
        c.fill(Path(roundedRect: CGRect(x: 28.5, y: 134.5, width: 62.5, height: 42), cornerRadius: 21),
               with: .color(colors.surface.pearl03.opacity(0.7 * pressed)))
        for sprite in [Art.tabSettings, Art.tabBookmarks, Art.tabIndex, Art.tabSearch, Art.tabNusuk] {
            draw(sprite, c)
        }
        c.fill(Path(roundedRect: CGRect(x: 117.7, y: 188.4, width: 118.2, height: 4.1), cornerRadius: 2.05),
               with: .color(colors.surface.ink10))
        touch(tap, c)
    }

    private func mode(_ t: Double, _ c: GraphicsContext) {
        let selected = Spec.easeOut(Spec.ramp(t, Spec.modeTap + Spec.tapDown, 0.15))
        let field = Spec.easeOut(Spec.ramp(t, Spec.modeTap + Spec.tapDown + 0.15, 0.4))
        // Centred while the language field is not there; moves up to make room for it.
        var c = c
        c.translateBy(x: 0, y: 29 * (1 - field))

        draw(Art.titleMode, c)
        let translation = CGRect(x: 18.6, y: 105.4, width: 156.4, height: 84.5)
        let mushaf = CGRect(x: 181.5, y: 105.4, width: 156.4, height: 84.5)
        choice(translation, selected: selected, c)
        choice(mushaf, selected: 1 - selected, c)
        draw(Art.modeTranslation, c)
        draw(Art.modeMushaf, c)

        if field > 0 {
            var f = c
            f.opacity = field
            f.translateBy(x: 0, y: -10 * (1 - field))
            card(CGRect(x: 18.6, y: 196.5, width: 319.3, height: 50.9), radius: 14.8, f)
            draw(Art.language, f)
        }
        touch(Spec.tap(t, at: Spec.modeTap, point: CGPoint(x: translation.midX, y: 158)), c)
    }

    private func colour(_ t: Double, _ c: GraphicsContext) {
        draw(Art.titleColour, c)
        let toGreen = Spec.ramp(t, Spec.greenTap + Spec.tapDown, 0.15)
        let toBlue = Spec.ramp(t, Spec.blueTap + Spec.tapDown, 0.15)
        let swatches: [(CGFloat, Color, Color, Sprite, Double)] = [
            (263.2, colors.quran.background, Spec.goldMark, Art.colourGold, 1 - toGreen),
            (184.4, colors.quran.emeraldShade.opacity(0.25), colors.quran.emerald, Art.colourGreen, toGreen - toBlue),
            (105.6, Spec.blueShade.opacity(0.15), Spec.blueMark, Art.colourBlue, toBlue),
            (26.8, colors.surface.ivory02.opacity(0.5), colors.surface.ivory02, Art.colourGrey, 0),
            (-52, Spec.purple.opacity(0.07), colors.surface.ivory02, Art.colourPurple, 0),
        ]
        // The row goes on to the left: it fades at the edge of the picture.
        c.drawLayer { row in
            for (x, fill, mark, sprite, selected) in swatches {
                let box = CGRect(x: x, y: 148, width: 72.2, height: 82.1)
                let shape = Path(roundedRect: box, cornerRadius: Spec.cardRadius, style: .continuous)
                row.fill(shape, with: .color(colors.surface.white01))
                row.fill(shape, with: .color(fill))
                row.stroke(shape, with: .color(colors.surface.ivory02), lineWidth: Spec.hairline)
                row.stroke(shape, with: .color(mark.opacity(selected)), lineWidth: Spec.hairline)
                draw(sprite, row)
            }
            row.blendMode = .destinationIn
            row.fill(Path(CGRect(x: -60, y: 0, width: 414, height: 320)), with: .linearGradient(
                Gradient(colors: [.clear, .black]), startPoint: .zero, endPoint: CGPoint(x: 22, y: 0)))
        }
        touch(Spec.tap(t, at: Spec.greenTap, point: CGPoint(x: 220.5, y: 189)), c)
        touch(Spec.tap(t, at: Spec.blueTap, point: CGPoint(x: 141.7, y: 189)), c)
    }

    private func lineHeight(_ t: Double, _ c: GraphicsContext) {
        draw(Art.titleLine, c)
        // 0…3: the slider's four stops.
        let position = Spec.lineSteps.reduce(0) { $0 + Spec.easeInOut(Spec.ramp(t, $1, 0.3)) }

        let box = CGRect(x: 21, y: 125.2, width: 312, height: 129.7)
        c.fill(Path(roundedRect: box, cornerRadius: Spec.cardRadius, style: .continuous),
               with: .color(colors.surface.ivory02))
        card(CGRect(x: 21, y: 125.2, width: 312, height: 95.3), radius: Spec.cardRadius, c)

        // The two lines, and the space between them that the setting changes.
        let middle: CGFloat = 172.9
        let gap = Spec.interpolate([6.6, 9.9, 14.8, 19.7], position)
        let left: CGFloat = 67.8, width: CGFloat = 218.4
        let band = CGRect(x: left, y: middle - gap / 2, width: width, height: gap)
        c.fill(Path(band), with: .color(colors.surface.shade5))
        for y in [band.minY, band.maxY] {
            c.fill(Path(CGRect(x: left, y: y - 0.4, width: width, height: 0.8)), with: .color(colors.surface.longing))
        }
        let scale = width / Spec.pageWidth
        for word in Art.words where word.line < 2 {
            let y = middle + (word.line == 0 ? -1 : 1) * (gap / 2 + 12.5)
            draw(word, left: left + word.left * scale, centre: y, scale: scale, c)
        }

        // The slider: four bars that thicken, gold up to the thumb.
        let bars: [(CGFloat, CGFloat, CGFloat, CGFloat)] = [
            (29.2, 94.1, 3.2, 4.9), (104, 170.5, 4.4, 6.9), (178.7, 246.7, 5.9, 8.3), (253.3, 323.1, 7.2, 9.9),
        ]
        let y: CGFloat = 237.7
        let thumb = Spec.interpolate(bars.map { $0.1 - 12 }, position)
        for bar in bars {
            let shape = taper(bar, y: y)
            c.fill(shape, with: .color(colors.surface.slate07))
            var gold = c
            gold.clip(to: Path(CGRect(x: 0, y: 0, width: thumb, height: 320)))
            gold.fill(shape, with: .color(colors.surface.longing))
        }
        let pill = Path(roundedRect: CGRect(x: thumb - 12.6, y: y - 7.4, width: 25.2, height: 14.8), cornerRadius: 7.4)
        c.fill(pill, with: .color(colors.surface.longing))
        c.stroke(pill, with: .color(colors.surface.illumination), lineWidth: 1)

        touch(Spec.press(t, from: Spec.lineTouch, to: Spec.lineSteps.last! + 0.35, point: CGPoint(x: thumb, y: y)), c)
    }

    private func wordSize(_ t: Double, _ c: GraphicsContext) {
        draw(Art.titleSize, c)
        let box = CGRect(x: 18.6, y: 85, width: 319.3, height: 170)
        let shape = Path(roundedRect: box, cornerRadius: Spec.cardRadius, style: .continuous)
        c.fill(shape, with: .color(colors.quran.background))

        // A step at a time, like the Quran view: the lines rewrap at once, then the page grows from
        // the size it had to the new one. Every word keeps its place, so none ever crosses another.
        let step = Spec.sizeSteps.lastIndex { t >= $0 } ?? -1
        let progress = step < 0 ? 1 : Spec.easeOut(Spec.ramp(t, Spec.sizeSteps[step], 0.25))
        let before = Spec.sizes[max(step, 0)], size = Spec.sizes[step + 1]
        let grow = (before + (size - before) * progress) / size
        var page = c
        page.clip(to: shape)
        var text = page
        text.translateBy(x: Spec.canvas.width / 2, y: Spec.pageTop)
        text.scaleBy(x: grow, y: grow)
        text.translateBy(x: -Spec.canvas.width / 2, y: -Spec.pageTop)
        for (word, place) in zip(Art.words, Spec.pages[step + 1]) {
            draw(word, left: place.left, centre: place.centre, scale: size, text)
        }
        // The page goes on below.
        page.fill(Path(CGRect(x: box.minX, y: 228, width: box.width, height: 28)), with: .linearGradient(
            Gradient(colors: [colors.quran.background.opacity(0), colors.quran.background]),
            startPoint: CGPoint(x: 0, y: 228), endPoint: CGPoint(x: 0, y: 252)))
        c.stroke(shape, with: .color(colors.surface.ivory02), lineWidth: Spec.hairline)

        // Two fingers moving apart.
        let first = Spec.sizeSteps.first!, last = Spec.sizeSteps.last!
        let spread = Spec.easeInOut(Spec.ramp(t, first - 0.1, last - first + 0.3))
        for side in [-1.0, 1.0] {
            let point = CGPoint(x: box.midX + side * (26 + 62 * spread), y: box.midY - side * (18 + 34 * spread))
            touch(Spec.press(t, from: Spec.sizeTouch, to: last + 0.35, point: point), c)
        }
    }

    private func ornament(_ t: Double, _ c: GraphicsContext) {
        let toothed = Spec.easeOut(Spec.ramp(t, Spec.ornamentTap + Spec.tapDown, 0.25))
        draw(Art.titleOrnament, c)
        card(CGRect(x: 18.6, y: 139, width: 319.3, height: 64), radius: Spec.cardRadius, c)
        draw(Art.ornamentCurved, opacity: 1 - toothed, c)
        draw(Art.ornamentToothed, opacity: toothed, c)

        let buttons: [(CGFloat, Sprite, Sprite, Double)] = [
            (18.6, Art.buttonRectangle, Art.buttonRectangleOn, 0),
            (127.2, Art.buttonToothed, Art.buttonToothedOn, toothed),
            (235.8, Art.buttonCurved, Art.buttonCurvedOn, 1 - toothed),
        ]
        for (x, label, labelOn, on) in buttons {
            let shape = Path(roundedRect: CGRect(x: x, y: 209.6, width: 102, height: 31), cornerRadius: 15.5)
            c.fill(shape, with: .color(colors.button.secondarySurface))
            c.fill(shape, with: .color(colors.button.primarySurface.opacity(on)))
            draw(label, opacity: 1 - on, c)
            draw(labelOn, opacity: on, c)
        }
        touch(Spec.tap(t, at: Spec.ornamentTap, point: CGPoint(x: 178.2, y: 225.1)), c)
    }

    // MARK: Parts

    private func card(_ box: CGRect, radius: CGFloat, _ c: GraphicsContext) {
        let shape = Path(roundedRect: box, cornerRadius: radius, style: .continuous)
        c.fill(shape, with: .color(colors.surface.white01))
        c.stroke(shape, with: .color(colors.surface.ivory02), lineWidth: Spec.hairline)
    }

    private func choice(_ box: CGRect, selected: Double, _ c: GraphicsContext) {
        card(box, radius: Spec.cardRadius, c)
        let shape = Path(roundedRect: box, cornerRadius: Spec.cardRadius, style: .continuous)
        c.fill(shape, with: .color(colors.surface.shade5.opacity(selected)))
        c.stroke(shape, with: .color(colors.surface.illumination.opacity(selected)), lineWidth: Spec.hairline)
    }

    /// A bar from `x0` to `x1` whose rounded ends are `h0` and `h1` high.
    private func taper(_ bar: (x0: CGFloat, x1: CGFloat, h0: CGFloat, h1: CGFloat), y: CGFloat) -> Path {
        let r0 = bar.h0 / 2, r1 = bar.h1 / 2
        return Path { p in
            p.addArc(center: CGPoint(x: bar.x0 + r0, y: y), radius: r0,
                     startAngle: .degrees(90), endAngle: .degrees(270), clockwise: false)
            p.addArc(center: CGPoint(x: bar.x1 - r1, y: y), radius: r1,
                     startAngle: .degrees(-90), endAngle: .degrees(90), clockwise: false)
            p.closeSubpath()
        }
    }

    private func draw(_ sprite: Sprite, opacity: Double = 1, _ c: GraphicsContext) {
        guard opacity > 0 else { return }
        var c = c
        c.opacity *= opacity
        c.draw(Art.image(sprite), in: CGRect(x: sprite.x, y: sprite.y, width: sprite.width, height: sprite.height))
    }

    /// A word of the Mushaf with its left edge at `left` and its line's centre at `centre`.
    private func draw(_ word: Word, left: CGFloat, centre: CGFloat, scale: CGFloat, _ c: GraphicsContext) {
        let s = word.sprite
        c.draw(Art.image(s), in: CGRect(
            x: left + (s.x - word.left) * scale, y: centre + s.y * scale,
            width: s.width * scale, height: s.height * scale))
    }

    private func touch(_ touch: Spec.Touch?, _ c: GraphicsContext) {
        guard let touch else { return }
        var c = c
        c.opacity *= touch.opacity
        let r = Spec.touchDiameter / 2 * touch.scale
        let box = CGRect(x: touch.point.x - r, y: touch.point.y - r, width: r * 2, height: r * 2)
        c.fill(Path(ellipseIn: box), with: .color(colors.text.heading.opacity(NusukOpacity.focus)))
        c.stroke(Path(ellipseIn: box.insetBy(dx: 0.75, dy: 0.75)),
                 with: .color(colors.text.heading.opacity(NusukOpacity.disabled)), lineWidth: NusukBorder.medium)
    }

    /// Says that a tap will play it again.
    private func pausedBadge(_ c: GraphicsContext) {
        let centre = CGPoint(x: Spec.canvas.width / 2, y: Spec.canvas.height / 2)
        c.fill(Path(ellipseIn: CGRect(x: centre.x - 24, y: centre.y - 24, width: 48, height: 48)),
               with: .color(colors.surface.ink10.opacity(NusukOpacity.strong)))
        c.fill(Path { p in
            p.move(to: CGPoint(x: centre.x - 6, y: centre.y - 9))
            p.addLine(to: CGPoint(x: centre.x + 10, y: centre.y))
            p.addLine(to: CGPoint(x: centre.x - 6, y: centre.y + 9))
            p.closeSubpath()
        }, with: .color(colors.surface.white01))
    }
}

// MARK: - Spec

private enum Spec {
    /// The gray rectangle this takes the place of.
    static let canvas = CGSize(width: 354, height: 320)
    static let cardRadius: CGFloat = 11.5
    static let hairline: CGFloat = 0.82
    static let touchDiameter: CGFloat = 40
    /// Width of a line in the Mushaf artwork.
    static let pageWidth: CGFloat = 386

    // Colours of the Mushaf themes in Figma that have no DL token.
    static let goldMark = Color(.sRGB, red: 161 / 255, green: 107 / 255, blue: 51 / 255)
    static let blueMark = Color(.sRGB, red: 6 / 255, green: 96 / 255, blue: 114 / 255)
    static let blueShade = Color(.sRGB, red: 192 / 255, green: 239 / 255, blue: 248 / 255)
    static let purple = Color(.sRGB, red: 91 / 255, green: 51 / 255, blue: 161 / 255)

    // MARK: Timeline, in seconds

    enum Kind { case tabs, mode, colour, lineHeight, wordSize, ornament }

    struct Scene {
        var kind: Kind
        var start: Double
        var duration: Double
    }

    static let scenes: [Scene] = {
        let lengths: [(Kind, Double)] = [
            (.tabs, 1.6), (.mode, 2.6), (.colour, 2.7), (.lineHeight, 2.8), (.wordSize, 3.3), (.ornament, 1.9),
        ]
        var start = 0.0
        return lengths.map { kind, duration in
            defer { start += duration }
            return Scene(kind: kind, start: start, duration: duration)
        }
    }()
    /// It rests on the last setting.
    static let end = scenes.last!.start + scenes.last!.duration

    // Inside each scene, from its start.
    static let tabTap = 0.4
    static let modeTap = 0.5
    static let greenTap = 0.4
    static let blueTap = 1.2
    static let lineTouch = 0.4
    static let lineSteps = [0.85, 1.25, 1.65]
    static let sizeTouch = 0.4
    static let sizeSteps = [0.95, 1.45, 1.95]
    static let ornamentTap = 0.5
    /// From a touch appearing to the finger being down.
    static let tapDown = 0.5

    struct Touch {
        var point: CGPoint
        var opacity: Double
        var scale: Double
    }

    /// A tap: the point fades in, presses, lifts and fades out.
    static func tap(_ t: Double, at start: Double, point: CGPoint) -> Touch? {
        press(t, from: start, to: start + tapDown, point: point)
    }

    /// A finger that appears at `start`, stays down and lifts at `end`.
    static func press(_ t: Double, from start: Double, to end: Double, point: CGPoint) -> Touch? {
        guard t >= start, t < end + 0.4 else { return nil }
        let press = ramp(t, start + 0.35, 0.15), lift = ramp(t, end, 0.15)
        return Touch(point: point, opacity: ramp(t, start, 0.25) * (1 - ramp(t, end + 0.15, 0.25)),
                     scale: 1 - 0.15 * (press - lift))
    }

    // MARK: Word size

    struct Place {
        var left: CGFloat
        var centre: CGFloat
    }

    /// The four sizes, and where every word is at each. The first is the Mushaf page as it is.
    static let sizes: [CGFloat] = [0.75, 0.9, 1.08, 1.28]
    static let pages: [[Place]] = sizes.map(page)
    /// Where the text starts, inside the card.
    static let pageTop: CGFloat = 94

    /// Fills lines from the right in reading order. A verse mark never starts a line.
    private static func page(scale: CGFloat) -> [Place] {
        let words = Art.words
        let available = 291 / scale
        // The space the artwork has between two neighbours; a plain space where a line ended.
        func gap(before i: Int) -> CGFloat {
            words[i].line == words[i - 1].line ? words[i - 1].left - words[i].right : 3
        }
        var lines: [[Int]] = [[]]
        var used: CGFloat = 0
        var i = 0
        while i < words.count {
            var group = [i]
            if i + 1 < words.count, words[i + 1].isMark { group.append(i + 1) }
            let width = group.reduce(0) { $0 + words[$1].width } + (group.count > 1 ? gap(before: i + 1) : 0)
            let space = lines[lines.count - 1].isEmpty ? 0 : gap(before: i)
            if !lines[lines.count - 1].isEmpty, used + space + width > available {
                lines.append(group)
                used = width
            } else {
                lines[lines.count - 1] += group
                used += space + width
            }
            i += group.count
        }

        var places: [Place] = []
        for (row, line) in lines.enumerated() {
            let total = line.enumerated().reduce(0) { sum, item in
                sum + words[item.element].width + (item.offset > 0 ? gap(before: item.element) : 0)
            }
            var right = canvas.width / 2 + total * scale / 2
            for (n, index) in line.enumerated() {
                if n > 0 { right -= gap(before: index) * scale }
                let left = right - words[index].width * scale
                places.append(Place(left: left, centre: pageTop + (24 + 47 * CGFloat(row)) * scale))
                right = left
            }
        }
        return places
    }

    // MARK: Curves

    /// 0 before `start`, 1 after `start + duration`, linear between.
    static func ramp(_ t: Double, _ start: Double, _ duration: Double) -> Double {
        min(1, max(0, (t - start) / duration))
    }

    /// The value at `position` between the entries of `stops`.
    static func interpolate(_ stops: [CGFloat], _ position: Double) -> CGFloat {
        let i = min(stops.count - 2, max(0, Int(position)))
        return stops[i] + (stops[i + 1] - stops[i]) * (position - Double(i))
    }

    // The DL easings.
    static func easeOut(_ x: Double) -> Double { bezier(0, 0, 0.2, 1, at: x) }
    static func easeIn(_ x: Double) -> Double { bezier(0.4, 0, 1, 1, at: x) }
    static func easeInOut(_ x: Double) -> Double { bezier(0.4, 0, 0.2, 1, at: x) }

    /// y of cubic-bezier(x1, y1, x2, y2) at x, by bisection on the curve parameter.
    private static func bezier(_ x1: Double, _ y1: Double, _ x2: Double, _ y2: Double, at x: Double) -> Double {
        if x <= 0 { return 0 }
        if x >= 1 { return 1 }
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

// MARK: - Artwork

/// A piece of `QuranSettingsArt`: its pixels in the image, and where its top left corner goes.
private struct Sprite {
    var pixels: CGRect
    var x: CGFloat
    var y: CGFloat
    var width: CGFloat { pixels.width / Art.pixelsPerUnit }
    var height: CGFloat { pixels.height / Art.pixelsPerUnit }

    init(_ px: CGFloat, _ py: CGFloat, _ w: CGFloat, _ h: CGFloat, at x: CGFloat, _ y: CGFloat) {
        pixels = CGRect(x: px, y: py, width: w, height: h)
        self.x = x
        self.y = y
    }
}

/// A word or a verse mark, in reading order. `left` and `right` are its edges on its line of the
/// Mushaf artwork; the sprite's y is from the centre of that line.
private struct Word {
    var sprite: Sprite
    var left: CGFloat
    var right: CGFloat
    var line: Int
    var isMark = false
    var width: CGFloat { right - left }

    init(_ sprite: Sprite, left: CGFloat, right: CGFloat, line: Int, isMark: Bool = false) {
        self.sprite = sprite
        self.left = left
        self.right = right
        self.line = line
        self.isMark = isMark
    }
}

/// Generated from the Figma vectors, with the image. The rectangles and the image go together.
@MainActor
private enum Art {
    nonisolated static let pixelsPerUnit: CGFloat = 4

    private static let sheet = UIImage(named: "QuranSettingsArt")?.cgImage
    private static var cut: [String: Image] = [:]

    /// Cuts a piece once and keeps it.
    static func image(_ sprite: Sprite) -> Image {
        let key = "\(sprite.pixels.minX),\(sprite.pixels.minY)"
        if let image = cut[key] { return image }
        guard let piece = sheet?.cropping(to: sprite.pixels) else { return Image(decorative: "QuranSettingsArt") }
        let image = Image(decorative: piece, scale: 1).interpolation(.high)
        cut[key] = image
        return image
    }

    static let tabSettings = Sprite(791, 551, 143, 134, at: 41.75, 139.75)
    static let tabBookmarks = Sprite(1571, 693, 128, 123, at: 101.5, 140.25)
    static let tabIndex = Sprite(1145, 693, 117, 124, at: 160.75, 142.25)
    static let tabSearch = Sprite(1194, 551, 98, 132, at: 221, 139.75)
    static let tabNusuk = Sprite(787, 943, 75, 73, at: 295.75, 146.5)
    static let titleMode = Sprite(1171, 943, 266, 71, at: 261.25, 73.5)
    static let modeTranslation = Sprite(609, 2, 364, 224, at: 51.25, 120.25)
    static let modeMushaf = Sprite(243, 2, 364, 226, at: 214.25, 120.25)
    static let language = Sprite(2, 693, 1141, 125, at: 36.5, 207.25)
    static let titleColour = Sprite(2, 1051, 273, 67, at: 259, 116.25)
    static let colourPurple = Sprite(277, 1051, 168, 67, at: -37, 201.5)
    static let colourGrey = Sprite(2, 2, 119, 232, at: 48, 160.25)
    static let colourBlue = Sprite(975, 2, 118, 221, at: 127, 160.25)
    static let colourGreen = Sprite(1095, 2, 118, 221, at: 205.75, 160.25)
    static let colourGold = Sprite(123, 2, 118, 232, at: 284.5, 160.25)
    static let titleLine = Sprite(1439, 943, 281, 70, at: 257, 92.75)
    static let titleSize = Sprite(864, 943, 305, 72, at: 251.5, 52.75)
    static let titleOrnament = Sprite(1722, 943, 269, 69, at: 260.5, 106.75)
    static let ornamentCurved = Sprite(2, 395, 1113, 154, at: 39.25, 151.5)
    static let ornamentToothed = Sprite(2, 236, 1157, 157, at: 33.5, 151.5)
    static let buttonRectangle = Sprite(447, 1051, 179, 61, at: 47.25, 218.5)
    static let buttonRectangleOn = Sprite(628, 1051, 179, 61, at: 47.25, 218.5)
    static let buttonToothed = Sprite(1085, 1051, 124, 51, at: 162.75, 221)
    static let buttonToothedOn = Sprite(1211, 1051, 124, 51, at: 162.75, 221)
    static let buttonCurved = Sprite(809, 1051, 136, 59, at: 269.75, 219)
    static let buttonCurvedOn = Sprite(947, 1051, 136, 59, at: 269.75, 219)

    /// Ad-Duha, verses 1 to 9.
    static let words: [Word] = [
        Word(Sprite(1372, 395, 272, 144, at: 317.75, -19.15), left: 318.89, right: 384.69, line: 0),
        Word(Sprite(1620, 820, 101, 106, at: 295, -13.4), left: 296, right: 319.1, line: 0, isMark: true),  // 1
        Word(Sprite(1416, 2, 165, 166, at: 253, -23.65), left: 254.13, right: 293.07, line: 0),
        Word(Sprite(1400, 551, 88, 128, at: 232.75, -15.4), left: 233.88, right: 253.71, line: 0),
        Word(Sprite(979, 820, 167, 115, at: 190.5, -10.4), left: 191.58, right: 231.02, line: 0),
        Word(Sprite(1723, 820, 101, 106, at: 167, -13.4), left: 168, right: 191.1, line: 0, isMark: true),  // 2
        Word(Sprite(719, 943, 66, 90, at: 149.75, -14.4), left: 150.85, right: 165.01, line: 0),
        Word(Sprite(782, 820, 195, 116, at: 101.75, -15.9), left: 102.81, right: 149.46, line: 0),
        Word(Sprite(1903, 693, 141, 122, at: 68.25, -18.65), left: 69.4, right: 102.48, line: 0),
        Word(Sprite(1517, 820, 101, 108, at: 46.5, -13.9), left: 47.68, right: 70.6, line: 0),
        Word(Sprite(1117, 395, 94, 145, at: 23.25, -18.4), left: 24.35, right: 45.62, line: 0),
        Word(Sprite(1826, 820, 101, 106, at: -1, -13.4), left: 0, right: 23.1, line: 0, isMark: true),  // 3
        Word(Sprite(936, 551, 256, 132, at: 322, -16.15), left: 323.23, right: 384.85, line: 1),
        Word(Sprite(1148, 820, 148, 111, at: 286.5, -12.15), left: 287.67, right: 322.38, line: 1),
        Word(Sprite(1294, 551, 104, 131, at: 263, -19.9), left: 264.17, right: 287.77, line: 1),
        Word(Sprite(619, 943, 98, 94, at: 242.5, -5.4), left: 243.73, right: 265.81, line: 1),
        Word(Sprite(1215, 2, 199, 168, at: 191.75, -22.65), left: 192.79, right: 240.43, line: 1),
        Word(Sprite(1929, 820, 101, 106, at: 169, -13.4), left: 170, right: 193.1, line: 1, isMark: true),  // 4
        Word(Sprite(357, 551, 253, 138, at: 106.25, -16.4), left: 107.44, right: 168.48, line: 1),
        Word(Sprite(195, 820, 298, 120, at: 36.75, -12.9), left: 37.88, right: 110.14, line: 1),
        Word(Sprite(1490, 551, 152, 127, at: -2.25, -15.9), left: -1.22, right: 34.55, line: 1),
        Word(Sprite(2, 820, 191, 121, at: 338.5, -12.9), left: 339.59, right: 385.14, line: 2),
        Word(Sprite(2, 943, 101, 106, at: 317, -13.4), left: 318, right: 341.1, line: 2, isMark: true),  // 5
        Word(Sprite(1161, 236, 92, 157, at: 294.5, -21.4), left: 295.73, right: 316.4, line: 2),
        Word(Sprite(2, 551, 178, 140, at: 255.25, -14.4), left: 256.27, right: 298.58, line: 2),
        Word(Sprite(1264, 693, 149, 124, at: 218.75, -11.9), left: 219.92, right: 254.81, line: 2),
        Word(Sprite(612, 551, 177, 137, at: 175.5, -13.4), left: 176.74, right: 218.67, line: 2),
        Word(Sprite(105, 943, 101, 106, at: 154, -13.4), left: 155, right: 178.1, line: 2, isMark: true),  // 6
        Word(Sprite(1298, 820, 217, 110, at: 102.5, -11.15), left: 103.53, right: 155.64, line: 2),
        Word(Sprite(1213, 395, 157, 144, at: 65.25, -21.9), left: 66.32, right: 103.48, line: 2),
        Word(Sprite(1644, 551, 181, 126, at: 24, -12.65), left: 25.01, right: 68, line: 2),
        Word(Sprite(208, 943, 101, 106, at: -1, -13.4), left: 0, right: 23.1, line: 2, isMark: true),  // 7
        Word(Sprite(495, 820, 285, 117, at: 315.75, -14.9), left: 316.91, right: 385.87, line: 3),
        Word(Sprite(182, 551, 173, 138, at: 270.5, -16.4), left: 271.55, right: 312.69, line: 3),
        Word(Sprite(1583, 2, 217, 164, at: 214.75, -20.15), left: 215.97, right: 267.98, line: 3),
        Word(Sprite(311, 943, 101, 106, at: 193, -13.4), left: 194, right: 217.1, line: 3, isMark: true),  // 8
        Word(Sprite(1415, 693, 154, 125, at: 153.75, -21.15), left: 154.85, right: 191.03, line: 3),
        Word(Sprite(1646, 395, 240, 142, at: 94.5, -19.15), left: 95.57, right: 153.4, line: 3),
        Word(Sprite(517, 943, 100, 105, at: 71.5, -16.4), left: 72.73, right: 95.4, line: 3),
        Word(Sprite(1701, 693, 200, 122, at: 21, -14.65), left: 22.01, right: 69.93, line: 3),
        Word(Sprite(414, 943, 101, 106, at: -1, -13.4), left: 0, right: 23.1, line: 3, isMark: true),  // 9
    ]
}

#Preview {
    QuranSettingsView(replayLabel: "Replay")
}
