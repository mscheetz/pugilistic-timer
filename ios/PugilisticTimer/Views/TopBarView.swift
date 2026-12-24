import SwiftUI

struct TopBarView: View {
    @EnvironmentObject private var store: TimerStore
    @Environment(\.appTheme) private var theme
    let onAccentTap: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            ZStack {
                RoundedRectangle(cornerRadius: 12, style: .continuous)
                    .fill(Color(argb: theme.colors.primary))
                Image("BoxingGlove")
                    .renderingMode(.template)
                    .resizable()
                    .scaledToFit()
                    .frame(width: 28, height: 28)
                    .foregroundColor(Color(argb: theme.colors.onPrimary))
            }
            .frame(width: 40, height: 40)
            .accessibilityHidden(true)

            VStack(alignment: .leading, spacing: 0) {
                Text("PUGILISTIC")
                    .font(.barlowExtraBold(22))
                    .tracking(1.4)
                    .foregroundColor(Color(argb: theme.colors.onBackground))
                    .lineLimit(1)
                Text("ROUND TIMER")
                    .font(.barlowSemiBold(12))
                    .tracking(2.2)
                    .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
                    .lineLimit(1)
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            Button(action: onAccentTap) {
                circularIcon(
                    systemName: "paintpalette.fill",
                    tint: Color(argb: theme.colors.primary)
                )
            }
            .buttonStyle(.plain)
            .accessibilityLabel(
                Text("Accent color: \(AccentColors.displayName(store.settings.accentColor)). Tap to change.")
            )

            Menu {
                ForEach(ThemeMode.allCases) { mode in
                    Button {
                        store.selectTheme(mode)
                    } label: {
                        Label(
                            themeLabel(mode),
                            systemImage: mode == store.settings.themeMode
                                ? "checkmark"
                                : themeSymbol(mode)
                        )
                    }
                }
            } label: {
                circularIcon(
                    systemName: themeSymbol(store.settings.themeMode),
                    tint: Color(argb: theme.colors.onSurface)
                )
            }
            .accessibilityLabel(
                Text("Theme: \(themeLabel(store.settings.themeMode)). Tap to change.")
            )
        }
    }

    private func circularIcon(systemName: String, tint: Color) -> some View {
        ZStack {
            Circle()
                .fill(Color(argb: theme.colors.surfaceHigh))
            Circle()
                .stroke(Color(argb: theme.colors.outlineVariant).opacity(0.55), lineWidth: 1)
            Image(systemName: systemName)
                .font(.system(size: 18, weight: .semibold))
                .foregroundColor(tint)
        }
        .frame(width: 44, height: 44)
    }

    private func themeLabel(_ mode: ThemeMode) -> String {
        switch mode {
        case .system: return "System default"
        case .light: return "Light"
        case .dark: return "Dark"
        }
    }

    private func themeSymbol(_ mode: ThemeMode) -> String {
        switch mode {
        case .system: return "circle.lefthalf.filled"
        case .light: return "sun.max.fill"
        case .dark: return "moon.fill"
        }
    }
}
