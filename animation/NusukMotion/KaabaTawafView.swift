import SwiftUI

/// The animated Kabaa component: seven rings of pilgrims' names turning around the Kaaba.
///
/// Artwork: Figma ⚡️ Animation › `Kabaa` (component set 71426:43). It starts on variant 1.
/// Motion: an endless loop of three steps, timed like the Figma prototype
/// (Smart Animate, ease out, 8 s per step), with one change agreed for Nusuk:
/// every ring turns counter-clockwise only, the direction of tawaf.
/// Each ring travels the size of Figma's own step, so the loop never rewinds.
/// With Reduce Motion nothing moves: the component rests on variant 1.
/// Geometry in `Spec` is read from Figma; colours come from `NusukTokens.swift`.
struct KaabaTawafView: View {
    var theme: NusukBrandTheme = .gold
    /// Pauses and resumes the loop where it is.
    var isPlaying: Bool = true
    /// Change this value to start again from variant 1.
    var restartID: Int = 0
    /// Seconds per step. Figma: 8.
    var stepDuration: Double = Spec.stepDuration

    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    /// Time already played before the last pause, and when the current run began.
    @State private var banked: TimeInterval = 0
    @State private var resumedAt: Date?

    var body: some View {
        let colors = NusukColors.resolve(theme, dark: colorScheme == .dark)
        let running = isPlaying && !reduceMotion

        Color.clear
            .aspectRatio(Spec.size, contentMode: .fit)
            .overlay {
                GeometryReader { proxy in
                    TimelineView(.animation(paused: !running)) { context in
                        artwork(colors, elapsed: reduceMotion ? 0 : elapsed(at: context.date))
                            .frame(width: Spec.size.width, height: Spec.size.height)
                            .scaleEffect(proxy.size.width / Spec.size.width, anchor: .topLeading)
                    }
                }
            }
            // The artwork is a picture, not a layout: it never mirrors in Arabic.
            .environment(\.layoutDirection, .leftToRight)
            .accessibilityHidden(true)
            .onAppear { if running { resumedAt = .now } }
            .onChange(of: running) { _, now in
                if now {
                    resumedAt = .now
                } else {
                    banked = elapsed(at: .now)
                    resumedAt = nil
                }
            }
            .onChange(of: restartID) {
                banked = 0
                resumedAt = running ? .now : nil
            }
    }

    private func elapsed(at date: Date) -> TimeInterval {
        banked + (resumedAt.map { max(0, date.timeIntervalSince($0)) } ?? 0)
    }

    // MARK: Layers (Figma order: seven mask groups, then Kabaa on top)

    private func artwork(_ colors: NusukColors, elapsed: TimeInterval) -> some View {
        ZStack {
            // "Fade": one radial gradient, surface-10-ink → surface-03-pearl,
            // revealed only through the names (the names are the mask in Figma).
            RadialGradient(
                colors: [colors.surface.ink10, colors.surface.pearl03],
                center: Spec.fadeCenterUnit,
                startRadius: 0,
                endRadius: Spec.fadeRadius
            )
            .frame(width: Spec.fadeCanvas, height: Spec.fadeCanvas)
            .mask { rings(elapsed: elapsed) }
            .position(Spec.center)

            kaaba.position(Spec.kaabaCenter)
        }
    }

    /// `Kabaa` group, drawn in its own unrotated space and then turned as a whole.
    private var kaaba: some View {
        ZStack {
            // "Shade": a blurred wedge behind the cube, 60 %.
            Path { path in
                path.move(to: CGPoint(x: 67.689, y: 118.968))
                path.addLine(to: CGPoint(x: 167.862, y: 67.689))
                path.addLine(to: CGPoint(x: 167.862, y: 163.39))
                path.addLine(to: CGPoint(x: 67.689, y: 169.033))
                path.closeSubpath()
            }
            .fill(
                LinearGradient(
                    colors: [Spec.shadeColor.opacity(0), Spec.shadeColor],
                    startPoint: UnitPoint(x: 105.254 / Spec.kaabaCanvas.width, y: 131.49 / Spec.kaabaCanvas.height),
                    endPoint: UnitPoint(x: 165.775 / Spec.kaabaCanvas.width, y: 118.67 / Spec.kaabaCanvas.height)
                )
            )
            .blur(radius: Spec.shadeBlur)
            .opacity(Spec.shadeOpacity)

            Image("Kaaba").resizable()
        }
        .frame(width: Spec.kaabaCanvas.width, height: Spec.kaabaCanvas.height)
        .rotationEffect(.degrees(Spec.kaabaDegrees))
    }

    private func rings(elapsed: TimeInterval) -> some View {
        let progress = elapsed / max(stepDuration, 0.01)
        return ZStack {
            ForEach(Spec.rings) { ring in
                Image(ring.asset)
                    .resizable()
                    .frame(width: ring.side, height: ring.side)
                    .rotationEffect(.degrees(ring.degrees(progress: progress)))
                    .position(
                        x: ring.center.x - Spec.center.x + Spec.fadeCanvas / 2,
                        y: ring.center.y - Spec.center.y + Spec.fadeCanvas / 2
                    )
            }
        }
        .frame(width: Spec.fadeCanvas, height: Spec.fadeCanvas)
    }
}

// MARK: - Spec (Figma values, 1 px = 1 pt)

private enum Spec {
    /// Variant frame, `Property 1=1` (71426:44).
    static let size = CGSize(width: 523.386, height: 528)
    static let center = CGPoint(x: size.width / 2, y: size.height / 2)

    /// Figma prototype: Smart Animate, 8000 ms per step, "Ease out" = cubic-bezier(0, 0, 0.58, 1).
    static let stepDuration: Double = 8
    static func easeOut(_ x: Double) -> Double {
        // cubic-bezier(0, 0, 0.58, 1): solve x(t) = 1.74t² − 0.74t³ for t, then y(t) = 3t² − 2t³.
        var t = x
        for _ in 0..<6 {
            let f = 1.74 * t * t - 0.74 * t * t * t - x
            let d = 3.48 * t - 2.22 * t * t
            if abs(d) < 1e-6 { break }
            t = min(1, max(0, t - f / d))
        }
        return 3 * t * t - 2 * t * t * t
    }

    /// "Fade" ellipse (522 × 527 at 1, 1): radial gradient handles resolved from its gradientTransform.
    static let fadeCanvas: CGFloat = 600
    static let fadeRadius: CGFloat = 127
    static let fadeCenter = CGPoint(x: 345.26, y: 216.33)
    static let fadeCenterUnit = UnitPoint(
        x: (fadeCenter.x - center.x + fadeCanvas / 2) / fadeCanvas,
        y: (fadeCenter.y - center.y + fadeCanvas / 2) / fadeCanvas
    )

    /// `Kabaa` group (71859:2404): its unrotated canvas, its centre in the variant frame,
    /// and its rotation (Figma −89.4°, clockwise on screen).
    static let kaabaCanvas = CGSize(width: 235.551, height: 236.722)
    static let kaabaCenter = CGPoint(x: 257.16, y: 215.60)
    static let kaabaDegrees: Double = 89.4
    /// "Shade": layer blur 67.69 (standard deviation 33.84), opacity 60 %, ink.
    static let shadeBlur: CGFloat = 33.84
    static let shadeOpacity: Double = 0.6
    static let shadeColor = NusukColors.goldLight.neutral.ink10

    struct Ring: Identifiable {
        let id: Int
        /// Square canvas of the exported ring, centred on its pivot.
        let side: CGFloat
        /// Pivot inside the variant frame.
        let center: CGPoint
        /// Starting rotation: Figma variant 1, in Figma degrees (counter-clockwise positive).
        let rest: Double
        /// Size of Figma's three steps (1 → 2, 2 → 3, 3 → 1), each applied counter-clockwise.
        let steps: [Double]

        var asset: String { "TawafNames\(id)" }

        /// `progress` counts steps played: 2.5 is halfway through the third step.
        /// SwiftUI rotates clockwise for positive angles, so Figma degrees are negated.
        func degrees(progress: Double) -> Double {
            let whole = Int(progress.rounded(.down))
            let lap = steps.reduce(0, +)
            var turned = Double(whole / steps.count) * lap
            turned += steps.prefix(whole % steps.count).reduce(0, +)
            turned += steps[whole % steps.count] * Spec.easeOut(progress - Double(whole))
            return -(rest + turned)
        }
    }

    /// `_Tawaf Names` Status=01 (innermost) … Status=07 (outermost).
    static let rings: [Ring] = [
        Ring(id: 1, side: 224, center: CGPoint(x: 261.88, y: 265.05), rest: 82.83, steps: [75, 23.15, 51.85]),
        Ring(id: 2, side: 284, center: CGPoint(x: 261.72, y: 265.20), rest: -37.17, steps: [45, 36.85, 8.15]),
        Ring(id: 3, side: 326, center: CGPoint(x: 261.20, y: 264.36), rest: 67.83, steps: [60, 143.15, 83.15]),
        Ring(id: 4, side: 384, center: CGPoint(x: 259.98, y: 264.58), rest: -67.17, steps: [75, 81.85, 6.85]),
        Ring(id: 5, side: 432, center: CGPoint(x: 261.56, y: 264.61), rest: -52.17, steps: [60, 23.15, 83.15]),
        Ring(id: 6, side: 484, center: CGPoint(x: 262.24, y: 265.80), rest: 97.83, steps: [90, 83.15, 6.85]),
        Ring(id: 7, side: 538, center: CGPoint(x: 262.21, y: 264.31), rest: -97.17, steps: [105, 51.85, 53.15]),
    ]
}

#Preview {
    KaabaTawafView()
        .padding(NusukSpace.md)
}
