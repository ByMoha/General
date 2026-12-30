import SwiftUI

/// Shows what people can adjust in the Mushaf, on a real Mushaf page: Ad-Duha fills the picture, the
/// settings open under it, and each choice changes the page: reading mode, colour, line height, word
/// size, ornament. It ends on the whole page, as it was set.
///
/// Storyboard: Figma 📜 Quran › section "Animation 02" (1772:26183), second row. It takes the place of
/// the gray rectangle in the "Check out new features" sheet (1757:54259). Its shape is 354 × 406, 86
/// taller than the rectangle. It scales with its width, and its background is clear.
///
/// The Quran text is never typed or redrawn: whole words are cut from the Figma Mushaf artwork
/// (Ad-Duha, 1629:85668 and 1797:29052) and only moved and scaled. Words, labels and headers are in one
/// image, `QuranSettingsArt`; the page, cards, slider and touches are drawn here. Arabic, light theme.
///
/// It plays once. Change `restartID` to play it again, or give a `replayLabel` to show a replay button
/// under the picture. It is longer than 5 s, so a tap on the picture pauses and resumes it (WCAG 2.2.2).
/// With Reduce Motion it shows the last frame, still.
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

/// Draws one moment of the animation, in the 354-wide units of the Figma frames.
///
/// There is one Mushaf page and it never leaves. It is whole while reading, and keeps one shorter size
/// for as long as the settings are open under it. It keeps every change.
private struct Painter {
    let colors: NusukColors

    func draw(at t: TimeInterval, paused: Bool, in c: GraphicsContext) {
        page(t, c)
        panel(t, Spec.modePanel, c, modeControls)
        panel(t, Spec.colourPanel, c, colourControls)
        panel(t, Spec.linePanel, c, lineControls)
        panel(t, Spec.sizePanel, c) { _, p in draw(Art.titleSize, dy: 229.75, p) }
        panel(t, Spec.ornamentPanel, c, ornamentControls)
        touches(t, c)
        if paused { pausedBadge(c) }
    }

    // MARK: The Mushaf page

    private func page(_ t: Double, _ c: GraphicsContext) {
        let settings = Spec.settings(t)
        let blue = Spec.ramp(t, Spec.blueTap + Spec.tapDown, 0.3)
        let green = Spec.ramp(t, Spec.greenTap + Spec.tapDown, 0.3)
        let height = Spec.readingHeight + (Spec.settingsHeight - Spec.readingHeight) * settings
        let shape = Path(roundedRect: CGRect(x: 12, y: 1, width: 330, height: height),
                         cornerRadius: NusukRadius.md, style: .continuous)
        c.fill(shape, with: .color(colors.surface.white01))
        for (paper, opacity) in papers(blue: blue, green: green) {
            c.fill(shape, with: .color(paper.opacity(opacity)))
        }

        var inside = c
        inside.clip(to: shape)
        inside.drawLayer { layer in
            // The page's own top line scrolls away when the settings open.
            var text = layer
            text.translateBy(x: 0, y: Spec.topLine * (1 - settings))
            draw(Art.juz, dy: -59, opacity: 1 - settings, text)
            draw(Art.surah, dx: -42, dy: -59, opacity: 1 - settings, text)
            header(t, blue: blue, green: green, text)
            draw(Art.basmala, dy: -136.5, text)

            // The Mushaf, or its translation. One is gone before the other shows. The Mushaf comes back
            // by itself for the settings that follow.
            let translation = Spec.ramp(t, Spec.translationTap + Spec.tapDown, 0.4) - Spec.ramp(t, Spec.modePanel.out, 0.4)
            text.drawLayer { layer in
                if translation < 0.5 {
                    layer.opacity = 1 - translation * 2
                    let limit = Spec.readingLimit + (Spec.settingsLimit - Spec.readingLimit) * settings
                    verses(t, limit: limit, blue: blue, green: green, layer)
                } else {
                    layer.opacity = translation * 2 - 1
                    translated(layer)
                }
            }
        }
        c.stroke(shape, with: .color(colors.surface.ivory02), lineWidth: Spec.hairline)

        if settings < 1 {
            var bar = c
            bar.clip(to: shape)
            bar.opacity = 1 - settings
            bar.translateBy(x: 0, y: 24 * settings)
            bar.drawLayer { tabBar(t, $0) }
        }
    }

    /// The paper of each Mushaf colour, in the order they are picked.
    private func papers(blue: Double, green: Double) -> [(Color, Double)] {
        [(colors.quran.background, 1),
         (Spec.bluePaper, blue * (1 - green)),
         (Spec.greenPaper, green)]
    }

    private func header(_ t: Double, blue: Double, green: Double, _ c: GraphicsContext) {
        let toothed = Spec.easeOut(Spec.ramp(t, Spec.toothedTap + Spec.tapDown, 0.3))
        let rectangle = Spec.easeOut(Spec.ramp(t, Spec.rectangleTap + Spec.tapDown, 0.3))
        var c = c
        c.translateBy(x: -1.35, y: 35 - 170.8)
        draw(Art.curvedGold, opacity: 1 - blue, c)
        draw(Art.curvedBlue, opacity: blue * (1 - green), c)
        draw(Art.curvedGreen, opacity: green * (1 - toothed), c)
        draw(Art.toothedGreen, opacity: toothed * (1 - rectangle), c)
        draw(Art.rectangleGreen, opacity: rectangle, c)
    }

    private func verses(_ t: Double, limit: CGFloat, blue: Double, green: Double, _ c: GraphicsContext) {
        // The lines rewrap at once, then the words grow into the new size, as in the Quran view.
        // Every word keeps its place on its line, so none ever crosses another.
        let step = Spec.sizeSteps.lastIndex { t >= $0 } ?? -1
        let progress = step < 0 ? 1 : Spec.easeOut(Spec.ramp(t, Spec.sizeSteps[step], 0.3))
        let before = Spec.sizes[max(step, 0)]
        let size = before + (Spec.sizes[step + 1] - before) * progress
        let gap = 3.5 * Spec.lineSteps.reduce(0) { $0 + Spec.move(t, $1, 0.3) }

        // The first line keeps its place: larger spacing moves only the lines under it.
        let pitch = 47 * size + gap
        let first = Spec.firstLine + 26 * (size - Spec.sizes[0])

        for (word, place) in zip(Art.words, Spec.pages[step + 1]) {
            let left = 177 + place.left * size
            let centre = first + CGFloat(place.row) * pitch
            // A line shows whole or not at all: no word is ever cut at the edge of the page.
            let fits = min(1, max(0, 1 - (centre + 23 * size - limit) / 6))
            guard fits > 0 else { continue }
            var c = c
            c.opacity *= fits
            guard word.mark > 0 else {
                draw(word.sprite, of: word, left: left, centre: centre, scale: size, c)
                continue
            }
            for (sprite, opacity) in [(word.sprite, 1 - blue), (Art.marksBlue[word.mark - 1], blue * (1 - green)),
                                      (Art.marksGreen[word.mark - 1], green)] where opacity > 0 {
                var mark = c
                mark.opacity *= opacity
                draw(sprite, of: word, left: left, centre: centre, scale: size, mark)
            }
        }
    }

    /// The first verse as the translation view shows it: Arabic, Franco, then English.
    private func translated(_ c: GraphicsContext) {
        c.fill(Path(ellipseIn: CGRect(x: 27.4, y: 116, width: 24, height: 24)),
               with: .color(colors.surface.pearl03.opacity(0.5)))
        draw(Art.play, dx: -3.5, dy: 128 - 71.7, c)
        draw(Art.more, dx: -44, dy: 128 - 71.7, c)
        let word = Art.words[0], mark = Art.words[1]
        let scale: CGFloat = 0.94
        draw(mark.sprite, of: mark, left: 326.6 - mark.width * 0.775, centre: 128, scale: 0.775, c)
        draw(word.sprite, of: word, left: 326.6 - word.width * scale, centre: 164, scale: scale, c)
        draw(Art.franco, dx: 27.4, dy: 203, c)
        draw(Art.english, dx: 27.4, dy: 225, c)
    }

    private func tabBar(_ t: Double, _ c: GraphicsContext) {
        for box in [CGRect(x: 23.5, y: 337, width: 247, height: 51), CGRect(x: 279.6, y: 337, width: 51, height: 51)] {
            let shape = Path(roundedRect: box, cornerRadius: box.height / 2)
            var shadow = c
            shadow.addFilter(.shadow(color: colors.text.heading.opacity(NusukOpacity.hover), radius: 6, y: 2))
            shadow.fill(shape, with: .color(colors.surface.white01))
            c.stroke(shape, with: .color(colors.surface.ivory02), lineWidth: Spec.hairline)
        }
        let down = Spec.tabTap + Spec.tapDown
        let pressed = Spec.ramp(t, down - 0.1, 0.1) * (1 - Spec.ramp(t, down + 0.7, 0.1))
        c.fill(Path(roundedRect: CGRect(x: 28.5, y: 341.5, width: 62.5, height: 42), cornerRadius: 21),
               with: .color(colors.surface.pearl03.opacity(0.7 * pressed)))
        for sprite in [Art.tabSettings, Art.tabBookmarks, Art.tabIndex, Art.tabSearch, Art.tabNusuk] {
            draw(sprite, dy: 207, c)
        }
        // The home indicator.
        c.fill(Path(roundedRect: CGRect(x: 117.7, y: 395.4, width: 118.2, height: 4.1), cornerRadius: 2.05),
               with: .color(colors.surface.ink10))
    }

    // MARK: The settings under the page

    /// Rises in with ease-out and fades away with ease-in, before the next one arrives.
    private func panel(_ t: Double, _ times: (in: Double, out: Double), _ c: GraphicsContext,
                       _ content: (Double, GraphicsContext) -> Void) {
        let arrive = Spec.easeOut(Spec.ramp(t, times.in, 0.4))
        let opacity = arrive * (1 - Spec.easeIn(Spec.ramp(t, times.out, 0.2)))
        guard opacity > 0 else { return }
        var layer = c
        layer.opacity = opacity
        layer.translateBy(x: 0, y: 8 * (1 - arrive))
        layer.drawLayer { content(t, $0) }
    }

    private func modeControls(_ t: Double, _ c: GraphicsContext) {
        let translation = Spec.ramp(t, Spec.translationTap + Spec.tapDown, 0.15)
        draw(Art.titleMode, dy: 209, c)
        choice(CGRect(x: 18.6, y: 312, width: 156.4, height: 84.5), selected: translation, c)
        choice(CGRect(x: 181.5, y: 312, width: 156.4, height: 84.5), selected: 1 - translation, c)
        draw(Art.modeTranslation, dy: 206.6, c)
        draw(Art.modeMushaf, dy: 206.6, c)
    }

    private func colourControls(_ t: Double, _ c: GraphicsContext) {
        draw(Art.titleColour, dy: 167, c)
        let blue = Spec.ramp(t, Spec.blueTap + Spec.tapDown, 0.15)
        let green = Spec.ramp(t, Spec.greenTap + Spec.tapDown, 0.15)
        let swatches: [(CGFloat, Color, Color, Sprite, Double)] = [
            (263.2, colors.quran.background, Spec.goldMark, Art.colourGold, 1 - blue),
            (184.4, colors.quran.emeraldShade.opacity(0.25), colors.quran.emerald, Art.colourGreen, green),
            (105.6, Spec.blueShade.opacity(0.15), Spec.blueMark, Art.colourBlue, blue - green),
            (26.8, colors.surface.ivory02.opacity(0.5), colors.surface.ivory02, Art.colourGrey, 0),
            (-52, Spec.purple.opacity(0.07), colors.surface.ivory02, Art.colourPurple, 0),
        ]
        // The row goes on to the left: it fades at the edge of the picture.
        c.drawLayer { row in
            for (x, fill, mark, sprite, selected) in swatches {
                let shape = Path(roundedRect: CGRect(x: x, y: 312, width: 72.2, height: 82.1),
                                 cornerRadius: Spec.cardRadius, style: .continuous)
                row.fill(shape, with: .color(colors.surface.white01))
                row.fill(shape, with: .color(fill))
                row.stroke(shape, with: .color(colors.surface.ivory02), lineWidth: Spec.hairline)
                row.stroke(shape, with: .color(mark.opacity(selected)), lineWidth: 1.2)
                draw(sprite, dy: 164, row)
            }
            row.blendMode = .destinationIn
            row.fill(Path(CGRect(x: -60, y: 0, width: 414, height: 426)), with: .linearGradient(
                Gradient(colors: [.clear, .black]), startPoint: .zero, endPoint: CGPoint(x: 22, y: 0)))
        }
    }

    private func lineControls(_ t: Double, _ c: GraphicsContext) {
        draw(Art.titleLine, dy: 189.75, c)
        c.fill(Path(roundedRect: CGRect(x: 18.6, y: 312, width: 319.3, height: 34), cornerRadius: Spec.cardRadius,
                    style: .continuous), with: .color(colors.surface.ivory02))
        // Four bars that thicken, gold up to the thumb.
        let thumb = Spec.thumb(t)
        for bar in Spec.bars {
            let shape = taper(bar, y: Spec.sliderY)
            c.fill(shape, with: .color(colors.surface.slate07))
            var gold = c
            gold.clip(to: Path(CGRect(x: 0, y: 0, width: thumb, height: 426)))
            gold.fill(shape, with: .color(colors.surface.longing))
        }
        let pill = Path(roundedRect: CGRect(x: thumb - 12.6, y: Spec.sliderY - 7.4, width: 25.2, height: 14.8),
                        cornerRadius: 7.4)
        c.fill(pill, with: .color(colors.surface.longing))
        c.stroke(pill, with: .color(colors.surface.illumination), lineWidth: 1)
    }

    private func ornamentControls(_ t: Double, _ c: GraphicsContext) {
        let toothed = Spec.ramp(t, Spec.toothedTap + Spec.tapDown, 0.15)
        let rectangle = Spec.ramp(t, Spec.rectangleTap + Spec.tapDown, 0.15)
        draw(Art.titleOrnament, dy: 175.75, c)
        let buttons: [(CGFloat, Sprite, Sprite, Double)] = [
            (18.6, Art.buttonRectangle, Art.buttonRectangleOn, rectangle),
            (127.2, Art.buttonToothed, Art.buttonToothedOn, toothed - rectangle),
            (235.8, Art.buttonCurved, Art.buttonCurvedOn, 1 - toothed),
        ]
        for (x, label, labelOn, on) in buttons {
            let shape = Path(roundedRect: CGRect(x: x, y: 312, width: 102, height: 31), cornerRadius: 15.5)
            c.fill(shape, with: .color(colors.surface.ivory02))
            c.fill(shape, with: .color(colors.button.primarySurface.opacity(on)))
            draw(label, dy: 102.4, opacity: 1 - on, c)
            draw(labelOn, dy: 102.4, opacity: on, c)
        }
    }

    private func touches(_ t: Double, _ c: GraphicsContext) {
        touch(Spec.tap(t, at: Spec.tabTap, point: CGPoint(x: 59.8, y: 362.5)), c)
        touch(Spec.tap(t, at: Spec.translationTap, point: CGPoint(x: 96.8, y: 362.6)), c)
        touch(Spec.tap(t, at: Spec.blueTap, point: CGPoint(x: 141.7, y: 353)), c)
        touch(Spec.tap(t, at: Spec.greenTap, point: CGPoint(x: 220.5, y: 353)), c)
        touch(Spec.press(t, from: Spec.lineTouch, to: Spec.lineSteps.last! + 0.4,
                         point: CGPoint(x: Spec.thumb(t), y: Spec.sliderY)), c)
        // Two fingers moving apart on the page itself.
        let first = Spec.sizeSteps.first!, last = Spec.sizeSteps.last!
        let spread = Spec.move(t, first - 0.15, last - first + 0.45)
        for side in [-1.0, 1.0] {
            let point = CGPoint(x: 177 + side * (26 + 66 * spread), y: 183 - side * (18 + 38 * spread))
            touch(Spec.press(t, from: Spec.sizeTouch, to: last + 0.4, point: point), c)
        }
        touch(Spec.tap(t, at: Spec.toothedTap, point: CGPoint(x: 178.2, y: 327.5)), c)
        touch(Spec.tap(t, at: Spec.rectangleTap, point: CGPoint(x: 69.6, y: 327.5)), c)
    }

    // MARK: Parts

    private func choice(_ box: CGRect, selected: Double, _ c: GraphicsContext) {
        let shape = Path(roundedRect: box, cornerRadius: Spec.cardRadius, style: .continuous)
        c.fill(shape, with: .color(colors.surface.white01))
        c.stroke(shape, with: .color(colors.surface.ivory02), lineWidth: Spec.hairline)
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

    /// A piece where Figma has it, moved by `dx` and `dy`.
    private func draw(_ sprite: Sprite, dx: CGFloat = 0, dy: CGFloat = 0, opacity: Double = 1, _ c: GraphicsContext) {
        guard opacity > 0 else { return }
        var c = c
        c.opacity *= opacity
        c.draw(Art.image(sprite), in: CGRect(x: sprite.x + dx, y: sprite.y + dy, width: sprite.width, height: sprite.height))
    }

    /// A word of the Mushaf with its left edge at `left` and its line's centre at `centre`.
    private func draw(_ sprite: Sprite, of word: Word, left: CGFloat, centre: CGFloat, scale: CGFloat,
                      _ c: GraphicsContext) {
        c.draw(Art.image(sprite), in: CGRect(
            x: left + (sprite.x - word.left) * scale, y: centre + sprite.y * scale,
            width: sprite.width * scale, height: sprite.height * scale))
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
    /// As wide as the gray rectangle it takes the place of, and 86 taller, so that the page has room.
    static let canvas = CGSize(width: 354, height: 406)
    /// The Mushaf page while reading, and its one size for every setting.
    static let readingHeight: CGFloat = 404
    static let settingsHeight: CGFloat = 262
    /// How far the page's own top line pushes the text down while reading.
    static let topLine: CGFloat = 20
    /// The middle of the first line, at the first word size.
    static let firstLine: CGFloat = 132
    /// The lowest a line may reach: over the tab bar while reading, and over the edge of the page.
    static let readingLimit: CGFloat = 310
    static let settingsLimit: CGFloat = 250
    static let cardRadius: CGFloat = 11.5
    static let hairline: CGFloat = 0.82
    static let touchDiameter: CGFloat = 40

    // Colours of the Mushaf themes in Figma that have no DL token. The papers are the swatches'
    // own colours, a little deeper so that a whole page shows them.
    static let goldMark = Color(.sRGB, red: 161 / 255, green: 107 / 255, blue: 51 / 255)
    static let blueMark = Color(.sRGB, red: 6 / 255, green: 96 / 255, blue: 114 / 255)
    static let blueShade = Color(.sRGB, red: 192 / 255, green: 239 / 255, blue: 248 / 255)
    static let purple = Color(.sRGB, red: 91 / 255, green: 51 / 255, blue: 161 / 255)
    static let bluePaper = Color(.sRGB, red: 236 / 255, green: 250 / 255, blue: 253 / 255)
    static let greenPaper = Color(.sRGB, red: 240 / 255, green: 251 / 255, blue: 243 / 255)

    // MARK: Timeline, in seconds

    /// From a touch appearing to the finger being down.
    static let tapDown = 0.5

    static let tabTap = 0.6
    /// The page gets shorter for the settings, and is whole again when they close.
    static let open = 1.4
    static let close = 17.7
    static func settings(_ t: Double) -> Double { move(t, open, 0.45) - move(t, close, 0.45) }
    static let modePanel = (in: 1.75, out: 4.8)
    static let translationTap = 2.2
    static let colourPanel = (in: 5.05, out: 8.2)
    static let blueTap = 5.45
    static let greenTap = 6.65
    static let linePanel = (in: 8.45, out: 11.1)
    static let lineTouch = 8.8
    static let lineSteps = [9.25, 9.7, 10.15]
    static let sizePanel = (in: 11.35, out: 13.9)
    static let sizeTouch = 11.65
    static let sizeSteps = [12.15, 12.7]
    static let ornamentPanel = (in: 14.15, out: 17.6)
    static let toothedTap = 14.55
    static let rectangleTap = 15.85
    /// It rests on the whole page with every change made.
    static let end = 18.3

    // MARK: Slider

    static let sliderY: CGFloat = 329
    static let bars: [(x0: CGFloat, x1: CGFloat, h0: CGFloat, h1: CGFloat)] = [
        (29.2, 94.1, 3.2, 4.9), (104, 170.5, 4.4, 6.9), (178.7, 246.7, 5.9, 8.3), (253.3, 323.1, 7.2, 9.9),
    ]
    static func thumb(_ t: Double) -> CGFloat {
        let position = lineSteps.reduce(0) { $0 + move(t, $1, 0.3) }
        let i = min(bars.count - 2, Int(position))
        return bars[i].x1 - 12 + (bars[i + 1].x1 - bars[i].x1) * (position - Double(i))
    }

    // MARK: Touches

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

    /// A word's line, and its left edge from the middle of the page, in units of the artwork.
    struct Place {
        var row: Int
        var left: CGFloat
    }

    /// The sizes, and where every word is at each. The first is the Mushaf page as it is.
    static let sizes: [CGFloat] = [0.775, 0.94, 1.12]
    static let pages: [[Place]] = sizes.map(layout)

    /// Fills lines from the right in reading order. A verse mark never starts a line.
    private static func layout(scale: CGFloat) -> [Place] {
        let words = Art.words
        let available = 301 / scale
        // The space the artwork has between two neighbours; a plain space where a line ended.
        func gap(before i: Int) -> CGFloat {
            words[i].line == words[i - 1].line ? words[i - 1].left - words[i].right : 3
        }
        var lines: [[Int]] = [[]]
        var used: CGFloat = 0
        var i = 0
        while i < words.count {
            var group = [i]
            if i + 1 < words.count, words[i + 1].mark > 0 { group.append(i + 1) }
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
            var right = total / 2
            for (n, index) in line.enumerated() {
                if n > 0 { right -= gap(before: index) }
                right -= words[index].width
                places.append(Place(row: row, left: right))
            }
        }
        return places
    }

    // MARK: Curves

    /// 0 before `start`, 1 after `start + duration`, linear between.
    static func ramp(_ t: Double, _ start: Double, _ duration: Double) -> Double {
        min(1, max(0, (t - start) / duration))
    }

    /// The same, with the DL ease-in-out: for what moves on screen.
    static func move(_ t: Double, _ start: Double, _ duration: Double) -> Double {
        bezier(0.4, 0, 0.2, 1, at: ramp(t, start, duration))
    }

    static func easeOut(_ x: Double) -> Double { bezier(0, 0, 0.2, 1, at: x) }
    static func easeIn(_ x: Double) -> Double { bezier(0.4, 0, 1, 1, at: x) }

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
    /// The verse's number for a mark, 0 for a word.
    var mark: Int
    var width: CGFloat { right - left }

    init(_ sprite: Sprite, left: CGFloat, right: CGFloat, line: Int, mark: Int = 0) {
        self.sprite = sprite
        self.left = left
        self.right = right
        self.line = line
        self.mark = mark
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

    static let tabSettings = Sprite(1462, 1035, 143, 134, at: 41.75, 139.75)
    static let tabBookmarks = Sprite(1298, 1179, 128, 123, at: 101.5, 140.25)
    static let tabIndex = Sprite(872, 1179, 117, 124, at: 160.75, 142.25)
    static let tabSearch = Sprite(1865, 1035, 98, 132, at: 221, 139.75)
    static let tabNusuk = Sprite(707, 1650, 75, 73, at: 295.75, 146.5)
    static let titleMode = Sprite(1091, 1650, 266, 71, at: 261.25, 73.5)
    static let modeTranslation = Sprite(609, 2, 364, 224, at: 51.25, 120.25)
    static let modeMushaf = Sprite(243, 2, 364, 226, at: 214.25, 120.25)
    static let titleColour = Sprite(2, 1757, 273, 67, at: 259, 116.25)
    static let colourPurple = Sprite(277, 1757, 168, 67, at: -37, 201.5)
    static let colourGrey = Sprite(2, 2, 119, 232, at: 48, 160.25)
    static let colourBlue = Sprite(975, 2, 118, 221, at: 127, 160.25)
    static let colourGreen = Sprite(1095, 2, 118, 221, at: 205.75, 160.25)
    static let colourGold = Sprite(123, 2, 118, 232, at: 284.5, 160.25)
    static let titleLine = Sprite(1359, 1650, 281, 70, at: 257, 92.75)
    static let titleSize = Sprite(784, 1650, 305, 72, at: 251.5, 52.75)
    static let titleOrnament = Sprite(1642, 1650, 269, 69, at: 260.5, 106.75)
    static let curvedGold = Sprite(2, 567, 1113, 154, at: 39.25, 151.5)
    static let curvedBlue = Sprite(2, 723, 1113, 154, at: 39.25, 151.5)
    static let curvedGreen = Sprite(2, 879, 1113, 154, at: 39.25, 151.5)
    static let toothedGreen = Sprite(2, 408, 1157, 157, at: 33.5, 151.5)
    static let basmala = Sprite(1238, 1542, 730, 106, at: 85.75, 203.5)
    static let juz = Sprite(473, 1650, 232, 77, at: 258.5, 49.5)
    static let surah = Sprite(272, 1650, 199, 77, at: 69, 49.5)
    static let play = Sprite(1866, 1757, 40, 46, at: 38.25, 66)
    static let more = Sprite(238, 1826, 14, 42, at: 105.75, 66.5)
    static let english = Sprite(1085, 1757, 527, 51, at: 0, -9.25)
    static let franco = Sprite(2, 1826, 234, 42, at: -1, -9.25)
    static let rectangleGreen = Sprite(2, 236, 1155, 170, at: 34.25, 149.75)
    static let buttonRectangle = Sprite(447, 1757, 179, 61, at: 47.25, 218.5)
    static let buttonRectangleOn = Sprite(628, 1757, 179, 61, at: 47.25, 218.5)
    static let buttonToothed = Sprite(1614, 1757, 124, 51, at: 162.75, 221)
    static let buttonToothedOn = Sprite(1740, 1757, 124, 51, at: 162.75, 221)
    static let buttonCurved = Sprite(809, 1757, 136, 59, at: 269.75, 219)
    static let buttonCurvedOn = Sprite(947, 1757, 136, 59, at: 269.75, 219)
    static let marksBlue: [Sprite] = [
        Sprite(727, 1434, 101, 106, at: 295, -13.4),
        Sprite(933, 1434, 101, 106, at: 167, -13.4),
        Sprite(1139, 1434, 101, 106, at: -1, -13.4),
        Sprite(1757, 1434, 101, 106, at: 169, -13.4),
        Sprite(2, 1542, 101, 106, at: 317, -13.4),
        Sprite(208, 1542, 101, 106, at: 154, -13.4),
        Sprite(414, 1542, 101, 106, at: -1, -13.4),
        Sprite(826, 1542, 101, 106, at: 193, -13.4),
        Sprite(1032, 1542, 101, 106, at: -1, -13.4),
        Sprite(2, 1434, 102, 106, at: 204, -13.25),
        Sprite(210, 1434, 102, 106, at: -1, -13.25),
    ]
    static let marksGreen: [Sprite] = [
        Sprite(830, 1434, 101, 106, at: 295, -13.4),
        Sprite(1036, 1434, 101, 106, at: 167, -13.4),
        Sprite(1242, 1434, 101, 106, at: -1, -13.4),
        Sprite(1860, 1434, 101, 106, at: 169, -13.4),
        Sprite(105, 1542, 101, 106, at: 317, -13.4),
        Sprite(311, 1542, 101, 106, at: 154, -13.4),
        Sprite(517, 1542, 101, 106, at: -1, -13.4),
        Sprite(929, 1542, 101, 106, at: 193, -13.4),
        Sprite(1135, 1542, 101, 106, at: -1, -13.4),
        Sprite(106, 1434, 102, 106, at: 204, -13.25),
        Sprite(314, 1434, 102, 106, at: -1, -13.25),
    ]

    /// Ad-Duha, verses 1 to 11, in reading order.
    static let words: [Word] = [
        Word(Sprite(1653, 879, 272, 144, at: 317.75, -19.15), left: 318.89, right: 384.69, line: 0),
        Word(Sprite(418, 1434, 101, 106, at: 295, -13.4), left: 296, right: 319.1, line: 0, mark: 1),
        Word(Sprite(1360, 236, 165, 166, at: 253, -23.65), left: 254.13, right: 293.07, line: 0),
        Word(Sprite(108, 1179, 88, 128, at: 232.75, -15.4), left: 233.88, right: 253.71, line: 0),
        Word(Sprite(1015, 1312, 167, 115, at: 190.5, -10.4), left: 191.58, right: 231.02, line: 0),
        Word(Sprite(521, 1434, 101, 106, at: 167, -13.4), left: 168, right: 191.1, line: 0, mark: 2),
        Word(Sprite(204, 1650, 66, 90, at: 149.75, -14.4), left: 150.85, right: 165.01, line: 0),
        Word(Sprite(818, 1312, 195, 116, at: 101.75, -15.9), left: 102.81, right: 149.46, line: 0),
        Word(Sprite(1630, 1179, 141, 122, at: 68.25, -18.65), left: 69.4, right: 102.48, line: 0),
        Word(Sprite(1553, 1312, 101, 108, at: 46.5, -13.9), left: 47.68, right: 70.6, line: 0),
        Word(Sprite(1398, 879, 94, 145, at: 23.25, -18.4), left: 24.35, right: 45.62, line: 0),
        Word(Sprite(624, 1434, 101, 106, at: -1, -13.4), left: 0, right: 23.1, line: 0, mark: 3),
        Word(Sprite(1607, 1035, 256, 132, at: 322, -16.15), left: 323.23, right: 384.85, line: 1),
        Word(Sprite(1184, 1312, 148, 111, at: 286.5, -12.15), left: 287.67, right: 322.38, line: 1),
        Word(Sprite(2, 1179, 104, 131, at: 263, -19.9), left: 264.17, right: 287.77, line: 1),
        Word(Sprite(104, 1650, 98, 94, at: 242.5, -5.4), left: 243.73, right: 265.81, line: 1),
        Word(Sprite(1159, 236, 199, 168, at: 191.75, -22.65), left: 192.79, right: 240.43, line: 1),
        Word(Sprite(1345, 1434, 101, 106, at: 169, -13.4), left: 170, right: 193.1, line: 1, mark: 4),
        Word(Sprite(599, 1035, 253, 138, at: 106.25, -16.4), left: 107.44, right: 168.48, line: 1),
        Word(Sprite(2, 1312, 298, 120, at: 36.75, -12.9), left: 37.88, right: 110.14, line: 1),
        Word(Sprite(348, 1179, 152, 127, at: -2.25, -15.9), left: -1.22, right: 34.55, line: 1),
        Word(Sprite(1773, 1179, 191, 121, at: 338.5, -12.9), left: 339.59, right: 385.14, line: 2),
        Word(Sprite(1448, 1434, 101, 106, at: 317, -13.4), left: 318, right: 341.1, line: 2, mark: 5),
        Word(Sprite(1161, 408, 92, 157, at: 294.5, -21.4), left: 295.73, right: 316.4, line: 2),
        Word(Sprite(244, 1035, 178, 140, at: 255.25, -14.4), left: 256.27, right: 298.58, line: 2),
        Word(Sprite(991, 1179, 149, 124, at: 218.75, -11.9), left: 219.92, right: 254.81, line: 2),
        Word(Sprite(854, 1035, 177, 137, at: 175.5, -13.4), left: 176.74, right: 218.67, line: 2),
        Word(Sprite(1551, 1434, 101, 106, at: 154, -13.4), left: 155, right: 178.1, line: 2, mark: 6),
        Word(Sprite(1334, 1312, 217, 110, at: 102.5, -11.15), left: 103.53, right: 155.64, line: 2),
        Word(Sprite(1494, 879, 157, 144, at: 65.25, -21.9), left: 66.32, right: 103.48, line: 2),
        Word(Sprite(689, 1179, 181, 126, at: 24, -12.65), left: 25.01, right: 68, line: 2),
        Word(Sprite(1654, 1434, 101, 106, at: -1, -13.4), left: 0, right: 23.1, line: 2, mark: 7),
        Word(Sprite(302, 1312, 285, 117, at: 315.75, -14.9), left: 316.91, right: 385.87, line: 3),
        Word(Sprite(424, 1035, 173, 138, at: 270.5, -16.4), left: 271.55, right: 312.69, line: 3),
        Word(Sprite(1527, 236, 217, 164, at: 214.75, -20.15), left: 215.97, right: 267.98, line: 3),
        Word(Sprite(620, 1542, 101, 106, at: 193, -13.4), left: 194, right: 217.1, line: 3, mark: 8),
        Word(Sprite(1142, 1179, 154, 125, at: 153.75, -21.15), left: 154.85, right: 191.03, line: 3),
        Word(Sprite(2, 1035, 240, 142, at: 94.5, -19.15), left: 95.57, right: 153.4, line: 3),
        Word(Sprite(2, 1650, 100, 105, at: 71.5, -16.4), left: 72.73, right: 95.4, line: 3),
        Word(Sprite(1428, 1179, 200, 122, at: 21, -14.65), left: 22.01, right: 69.93, line: 3),
        Word(Sprite(723, 1542, 101, 106, at: -1, -13.4), left: 0, right: 23.1, line: 3, mark: 9),
        Word(Sprite(1117, 879, 140, 153, at: 351.25, -17.25), left: 352.48, right: 385.05, line: 4),
        Word(Sprite(1033, 1035, 225, 135, at: 295.25, -12.75), left: 296.38, right: 350.44, line: 4),
        Word(Sprite(1656, 1312, 105, 106, at: 269.25, -10.75), left: 270.28, right: 294.29, line: 4),
        Word(Sprite(502, 1179, 185, 126, at: 220.75, -10), left: 221.94, right: 265.79, line: 4),
        Word(Sprite(1763, 1312, 102, 106, at: 204, -13.25), left: 205.2, right: 228.3, line: 4, mark: 10),
        Word(Sprite(1259, 879, 137, 150, at: 167.5, -17.25), left: 168.57, right: 200.59, line: 4),
        Word(Sprite(589, 1312, 227, 117, at: 112.75, -7), left: 113.78, right: 168.4, line: 4),
        Word(Sprite(198, 1179, 148, 126, at: 73.75, -8), left: 74.9, right: 109.58, line: 4),
        Word(Sprite(1260, 1035, 200, 134, at: 23.25, -13.25), left: 24.34, right: 72.22, line: 4),
        Word(Sprite(1867, 1312, 102, 106, at: -1, -13.25), left: 0.2, right: 23.3, line: 4, mark: 11),
    ]
}

#Preview {
    QuranSettingsView(replayLabel: "Replay")
}
