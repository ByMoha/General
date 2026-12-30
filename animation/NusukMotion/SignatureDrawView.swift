import SwiftUI

/// A signature that writes itself, as a hint for where to sign.
///
/// Artwork: Figma 🎨 Icons › `signature`, Style=Stroke, Type=Standard (64404:19657).
/// The icon is an outlined shape 1.5 wide. To allow a lighter line, the view draws the icon's
/// centre line instead (`Spec.strokes`, traced by hand over the icon) as a stroke of
/// `lineWidth`, trimmed from 0 to 1 as the pen moves.
///
/// It plays once: write → hold → fade out. Change `restartID` to play it again.
/// With Reduce Motion nothing is drawn: the whole signature is shown, still.
/// The ink colour is `surface-04-mist` from `NusukTokens.swift`, so it follows dark mode.
struct SignatureDrawView: View {
    var theme: NusukBrandTheme = .gold
    /// Pauses and resumes it where it is.
    var isPlaying: Bool = true
    /// Change this value to start again from an empty line.
    var restartID: Int = 0
    /// Thickness of the line, in the icon's 24 × 24 units. The Figma icon is 1.5.
    var lineWidth: CGFloat = Spec.lineWidth
    /// How strong the ink is, 0…1.
    var inkOpacity: Double = Spec.inkOpacity

    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    /// Time already played before the last pause, and when the current run began.
    @State private var banked: TimeInterval = 0
    @State private var resumedAt: Date?
    /// True once it has played: the timeline stops asking for frames.
    @State private var finished = false

    var body: some View {
        let colors = NusukColors.resolve(theme, dark: colorScheme == .dark)
        let running = isPlaying && !reduceMotion && !finished

        Color.clear
            .aspectRatio(Spec.size, contentMode: .fit)
            .overlay {
                GeometryReader { proxy in
                    TimelineView(.animation(paused: !running)) { context in
                        let frame = reduceMotion ? Spec.Frame.complete : Spec.frame(at: elapsed(at: context.date))
                        ink(colors.surface.mist04, frame: frame, scale: proxy.size.width / Spec.size.width)
                    }
                }
            }
            // A signature is a picture: it never mirrors in Arabic.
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

    /// The pen line, up to where the pen has reached.
    private func ink(_ color: Color, frame: Spec.Frame, scale: CGFloat) -> some View {
        Spec.penPath(scale: scale)
            .trim(from: 0, to: frame.drawn)
            .stroke(color, style: StrokeStyle(lineWidth: lineWidth * scale, lineCap: .round, lineJoin: .round))
            .opacity(frame.opacity * inkOpacity)
    }
}

// MARK: - Spec

private enum Spec {
    /// The icon's 24 × 24 frame; the pen path is traced in the same units.
    static let size = CGSize(width: 24, height: 24)

    /// Lighter than the Figma icon, which is 1.5.
    static let lineWidth: CGFloat = 0.6
    /// Full strength: the mist colour is already quiet.
    static let inkOpacity: Double = 1

    /// The order the hand moves: the signature in one line from its lower left end, then the underline.
    /// The first list is a smooth curve through hand-placed points, sampled.
    static let strokes: [[CGPoint]] = [
        [
            p(2.000, 22.000), p(2.260, 21.670), p(2.550, 21.310), p(2.860, 20.920), p(3.160, 20.520),
            p(3.450, 20.130), p(3.710, 19.750), p(3.960, 19.370), p(4.200, 18.990), p(4.430, 18.610),
            p(4.660, 18.230), p(4.870, 17.870), p(5.050, 17.550), p(5.200, 17.270), p(5.330, 17.040),
            p(5.440, 16.810), p(5.560, 16.570), p(5.680, 16.300), p(5.810, 16.010), p(5.940, 15.710),
            p(6.070, 15.400), p(6.200, 15.100), p(6.340, 14.800), p(6.470, 14.500), p(6.600, 14.200),
            p(6.730, 13.890), p(6.870, 13.590), p(6.990, 13.300), p(7.110, 13.030), p(7.210, 12.770),
            p(7.300, 12.530), p(7.400, 12.260), p(7.510, 11.930), p(7.640, 11.510), p(7.790, 11.040),
            p(7.940, 10.530), p(8.090, 10.010), p(8.220, 9.500), p(8.340, 9.000), p(8.440, 8.500),
            p(8.530, 7.990), p(8.600, 7.490), p(8.650, 6.980), p(8.690, 6.490), p(8.700, 6.030),
            p(8.700, 5.600), p(8.680, 5.210), p(8.640, 4.850), p(8.580, 4.530), p(8.510, 4.230),
            p(8.410, 3.960), p(8.280, 3.700), p(8.100, 3.420), p(7.860, 3.120), p(7.560, 2.820),
            p(7.240, 2.540), p(6.890, 2.310), p(6.540, 2.150), p(6.180, 2.070), p(5.810, 2.040),
            p(5.440, 2.080), p(5.070, 2.170), p(4.700, 2.330), p(4.350, 2.530), p(4.030, 2.780),
            p(3.750, 3.060), p(3.510, 3.380), p(3.300, 3.740), p(3.120, 4.130), p(2.960, 4.560),
            p(2.820, 5.020), p(2.720, 5.510), p(2.650, 6.000), p(2.620, 6.500), p(2.620, 7.000),
            p(2.650, 7.500), p(2.710, 8.000), p(2.790, 8.500), p(2.900, 9.000), p(3.030, 9.500),
            p(3.200, 10.010), p(3.390, 10.530), p(3.600, 11.040), p(3.810, 11.510), p(4.010, 11.920),
            p(4.170, 12.250), p(4.320, 12.520), p(4.470, 12.770), p(4.650, 13.060), p(4.870, 13.400),
            p(5.130, 13.780), p(5.390, 14.180), p(5.660, 14.550), p(5.910, 14.900), p(6.150, 15.220),
            p(6.370, 15.490), p(6.580, 15.700), p(6.770, 15.860), p(6.950, 15.960), p(7.130, 15.980),
            p(7.320, 15.930), p(7.520, 15.780), p(7.740, 15.560), p(7.970, 15.290), p(8.200, 14.980),
            p(8.440, 14.650), p(8.690, 14.310), p(8.950, 13.960), p(9.220, 13.610), p(9.510, 13.270),
            p(9.810, 12.960), p(10.100, 12.680), p(10.370, 12.460), p(10.620, 12.300), p(10.840, 12.200),
            p(11.050, 12.160), p(11.250, 12.160), p(11.470, 12.190), p(11.680, 12.270), p(11.890, 12.380),
            p(12.100, 12.530), p(12.310, 12.720), p(12.510, 12.960), p(12.710, 13.230), p(12.890, 13.530),
            p(13.070, 13.870), p(13.230, 14.240), p(13.370, 14.620), p(13.460, 14.980), p(13.490, 15.330),
            p(13.490, 15.650), p(13.450, 15.920), p(13.390, 16.150), p(13.310, 16.310), p(13.220, 16.410),
            p(13.110, 16.460), p(12.990, 16.470), p(12.870, 16.430), p(12.740, 16.350), p(12.620, 16.230),
            p(12.530, 16.080), p(12.460, 15.900), p(12.430, 15.690), p(12.420, 15.450), p(12.440, 15.160),
            p(12.490, 14.840), p(12.570, 14.470), p(12.680, 14.090), p(12.830, 13.700), p(13.020, 13.320),
            p(13.250, 12.940), p(13.530, 12.570), p(13.840, 12.200), p(14.190, 11.850), p(14.570, 11.530),
            p(14.950, 11.260), p(15.310, 11.100), p(15.620, 11.060), p(15.900, 11.120), p(16.150, 11.250),
            p(16.400, 11.430), p(16.650, 11.640), p(16.900, 11.880), p(17.150, 12.140), p(17.400, 12.380),
            p(17.650, 12.610), p(17.890, 12.820), p(18.150, 13.010), p(18.410, 13.190), p(18.680, 13.360),
            p(18.960, 13.500), p(19.260, 13.600), p(19.580, 13.630), p(19.930, 13.600), p(20.290, 13.500),
            p(20.640, 13.350), p(20.980, 13.190), p(21.280, 13.010), p(21.560, 12.830), p(21.790, 12.660),
            p(22.000, 12.500),
        ],
        [p(9, 21), p(19, 21)],
    ]

    static func penPath(scale: CGFloat) -> Path {
        var path = Path()
        for stroke in strokes {
            path.addLines(stroke.map { CGPoint(x: $0.x * scale, y: $0.y * scale) })
        }
        return path
    }

    // Timeline, in seconds. It plays once.
    /// Writing time, at a steady pen speed.
    static let draw: Double = 0.9
    static let hold: Double = 1.2
    /// DL `page` token (400 ms) for the exit.
    static let fade: Double = 0.4
    static let end: Double = draw + hold + fade

    struct Frame {
        /// How much of the pen path is drawn, 0…1.
        var drawn: CGFloat
        var opacity: Double

        static let complete = Frame(drawn: 1, opacity: 1)
    }

    static func frame(at elapsed: TimeInterval) -> Frame {
        if elapsed < draw {
            return Frame(drawn: elapsed / draw, opacity: 1)
        }
        let leaving = (elapsed - draw - hold) / fade
        if leaving <= 0 { return .complete }
        if leaving >= 1 { return Frame(drawn: 1, opacity: 0) }
        // DL ease-in for an exit: cubic-bezier(0.4, 0, 1, 1).
        return Frame(drawn: 1, opacity: 1 - bezier(0.4, 0, 1, 1, at: leaving))
    }

    /// y of cubic-bezier(x1, y1, x2, y2) at x, by bisection on the curve parameter.
    static func bezier(_ x1: Double, _ y1: Double, _ x2: Double, _ y2: Double, at x: Double) -> Double {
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

    private static func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: x, y: y) }
}

#Preview {
    SignatureDrawView()
        .frame(width: 220)
        .padding(NusukSpace.md)
}
