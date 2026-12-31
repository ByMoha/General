import SwiftUI

/// The animations catalogue: one row per animation, each opening a review screen.
struct ContentView: View {
    /// Launch with `-startItem signature` to open straight on one animation.
    @State private var path: [CatalogItem] = UserDefaults.standard.string(forKey: "startItem")
        .flatMap(CatalogItem.init(rawValue:)).map { [$0] } ?? []

    var body: some View {
        NavigationStack(path: $path) {
            List(CatalogItem.allCases) { item in
                NavigationLink(value: item) {
                    VStack(alignment: .leading, spacing: NusukSpace.xxs) {
                        Text(item.title)
                        Text(item.summary)
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                    }
                }
            }
            .navigationTitle("Animations")
            .navigationDestination(for: CatalogItem.self) { item in
                AnimationReviewScreen(item: item)
            }
        }
    }
}

enum CatalogItem: String, CaseIterable, Identifiable {
    case kaaba
    case signature
    case bookmark
    case quranSettings

    var id: String { rawValue }

    var title: String {
        switch self {
        case .kaaba: "Kaaba"
        case .signature: "Signature"
        case .bookmark: "Bookmark"
        case .quranSettings: "Quran settings"
        }
    }

    /// The zip built by `make-packages.sh`. Run the script again after changing an animation.
    var codePackage: URL? {
        Bundle.main.url(forResource: "\(title.replacingOccurrences(of: " ", with: "-"))-animation", withExtension: "zip")
    }

    var summary: String {
        switch self {
        case .kaaba: "Rings of names turning around the Kaaba"
        case .signature: "A signature that writes itself, to show where to sign"
        case .bookmark: "How to bookmark a verse: long press, then pick a type"
        case .quranSettings: "What can be adjusted in the Mushaf, one setting at a time"
        }
    }
}

/// Shows one animation with review controls. The controls are for reviewing the motion only;
/// they are not part of the components.
struct AnimationReviewScreen: View {
    let item: CatalogItem

    @Environment(\.colorScheme) private var colorScheme
    @State private var isPlaying = true
    @State private var restartID = 0

    var body: some View {
        let colors = NusukColors.resolve(.gold, dark: colorScheme == .dark)

        ZStack {
            colors.surface.screenBk.ignoresSafeArea()

            switch item {
            case .kaaba:
                KaabaTawafView(isPlaying: isPlaying, restartID: restartID)
            case .signature:
                SignatureDrawView(isPlaying: isPlaying, restartID: restartID)
                    .frame(width: 220)
            case .bookmark:
                // The size of the phone in the empty state it is made for.
                BookmarkHintView(isPlaying: isPlaying, restartID: restartID)
                    .frame(width: 235)
            case .quranSettings:
                // The size of the picture in the "Check out new features" sheet.
                QuranSettingsView(isPlaying: isPlaying, restartID: restartID)
                    .frame(width: 354)
            }
        }
        .navigationTitle(item.title)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            // Shares a zip with this animation's iOS and Android code, tokens and assets.
            if let package = item.codePackage {
                ToolbarItem(placement: .topBarTrailing) {
                    ShareLink(item: package) {
                        Label("Share code", systemImage: "square.and.arrow.up")
                    }
                }
            }
        }
        .safeAreaInset(edge: .bottom) {
            HStack(spacing: NusukSpace.sm) {
                Button {
                    isPlaying.toggle()
                } label: {
                    Label(isPlaying ? "Pause" : "Play", systemImage: isPlaying ? "pause.fill" : "play.fill")
                        .frame(maxWidth: .infinity)
                        .frame(height: NusukButton.heightLr)
                        // Not `button.primaryContent`: it stays white on the white button of dark mode (DL known issue C7).
                        .foregroundStyle(colors.surface.white01)
                        .background(colors.button.primarySurface, in: Capsule())
                }

                Button {
                    restartID += 1
                    isPlaying = true
                } label: {
                    Label("Restart", systemImage: "arrow.counterclockwise")
                        .frame(maxWidth: .infinity)
                        .frame(height: NusukButton.heightLr)
                        .foregroundStyle(colors.button.secondaryContent)
                        .background(colors.button.secondarySurface, in: Capsule())
                }
            }
            .font(.system(size: NusukType.body2Regular.size))
            .padding(.horizontal, NusukSpace.md)
            .padding(.bottom, NusukSpace.sm)
        }
    }
}

#Preview {
    ContentView()
}
