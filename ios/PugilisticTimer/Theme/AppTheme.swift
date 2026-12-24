import SwiftUI

extension Color {
    /// Creates a SwiftUI colour from an opaque 0xAARRGGBB value.
    init(argb: ARGB) {
        let alpha = Double((argb >> 24) & 0xFF) / 255.0
        let red = Double((argb >> 16) & 0xFF) / 255.0
        let green = Double((argb >> 8) & 0xFF) / 255.0
        let blue = Double(argb & 0xFF) / 255.0
        self.init(.sRGB, red: red, green: green, blue: blue, opacity: alpha)
    }
}

extension Font {
    static func barlowBold(_ size: CGFloat) -> Font {
        .custom("BarlowCondensed-Bold", fixedSize: size)
    }

    static func barlowSemiBold(_ size: CGFloat) -> Font {
        .custom("BarlowCondensed-SemiBold", fixedSize: size)
    }

    static func barlowExtraBold(_ size: CGFloat) -> Font {
        .custom("BarlowCondensed-ExtraBold", fixedSize: size)
    }

    static func barlowMedium(_ size: CGFloat) -> Font {
        .custom("BarlowCondensed-Medium", fixedSize: size)
    }
}

struct AppColors {
    var background: ARGB
    var onBackground: ARGB
    var surfaceLow: ARGB
    var surfaceContainer: ARGB
    var surfaceHigh: ARGB
    var onSurface: ARGB
    var onSurfaceVariant: ARGB
    var outlineVariant: ARGB
    var primary: ARGB
    var onPrimary: ARGB
}

struct TimerPalette {
    var round: ARGB
    var countdown: ARGB
    var rest: ARGB
    var complete: ARGB
    var paused: ARGB
    var ringTrack: ARGB
}

/// Resolved light/dark colours for the current settings and accent colour.
/// Ports the Android `PugilisticTheme` scheme: default red keeps the original
/// hand-tuned palette, while custom accents are tuned for contrast per theme.
struct AppTheme {
    let isDark: Bool
    let colors: AppColors
    let timer: TimerPalette

    init(isDark: Bool, accentColor: ARGB) {
        self.isDark = isDark

        if isDark {
            if AccentColors.isDefault(accentColor) {
                colors = AppTheme.darkColors
                timer = AppTheme.darkTimer
            } else {
                let accent = AccentColors.readableOn(
                    accentColor,
                    backgroundArgb: AccentColors.darkSurfaceARGB
                )
                let onAccent = AccentColors.bestOn(
                    accent,
                    darkOption: AccentColors.darkOnAccentARGB
                )
                var resolvedColors = AppTheme.darkColors
                resolvedColors.primary = accent
                resolvedColors.onPrimary = onAccent
                colors = resolvedColors

                var resolvedTimer = AppTheme.darkTimer
                resolvedTimer.round = accent
                timer = resolvedTimer
            }
        } else {
            if AccentColors.isDefault(accentColor) {
                colors = AppTheme.lightColors
                timer = AppTheme.lightTimer
            } else {
                let accent = AccentColors.readableOn(
                    accentColor,
                    backgroundArgb: AccentColors.lightSurfaceARGB
                )
                let onAccent = AccentColors.bestOn(
                    accent,
                    darkOption: AccentColors.lightOnAccentARGB
                )
                var resolvedColors = AppTheme.lightColors
                resolvedColors.primary = accent
                resolvedColors.onPrimary = onAccent
                colors = resolvedColors

                var resolvedTimer = AppTheme.lightTimer
                resolvedTimer.round = accent
                timer = resolvedTimer
            }
        }
    }

    /// Accent for the regular hero card: idle/round use the chosen accent,
    /// countdown/rest/finished keep phase colours, and paused is grey.
    func phaseAccent(for snapshot: TimerSnapshot) -> Color {
        if snapshot.phase == .finished {
            return Color(argb: timer.complete)
        }
        if snapshot.isPaused {
            return Color(argb: timer.paused)
        }
        switch snapshot.phase {
        case .idle, .round:
            return Color(argb: timer.round)
        case .countdown:
            return Color(argb: timer.countdown)
        case .rest:
            return Color(argb: timer.rest)
        case .finished:
            return Color(argb: timer.complete)
        }
    }

    private static let lightColors = AppColors(
        background: 0xFFF6F2EA,
        onBackground: 0xFF1D1B18,
        surfaceLow: 0xFFFCF8F1,
        surfaceContainer: 0xFFF8F2E8,
        surfaceHigh: 0xFFF2ECE1,
        onSurface: 0xFF1D1B18,
        onSurfaceVariant: 0xFF655F56,
        outlineVariant: 0xFFD2C9BC,
        primary: 0xFFB91C2B,
        onPrimary: 0xFFFFFFFF
    )

    private static let darkColors = AppColors(
        background: 0xFF0E0E10,
        onBackground: 0xFFF5F1EA,
        surfaceLow: 0xFF141417,
        surfaceContainer: 0xFF1A1A1E,
        surfaceHigh: 0xFF222227,
        onSurface: 0xFFF5F1EA,
        onSurfaceVariant: 0xFFC9C3BA,
        outlineVariant: 0xFF3A3A40,
        primary: 0xFFFF5A63,
        onPrimary: 0xFF3B0006
    )

    private static let lightTimer = TimerPalette(
        round: 0xFFC81E2B,
        countdown: 0xFF8A5A00,
        rest: 0xFF006B62,
        complete: 0xFF177245,
        paused: 0xFF6B6257,
        ringTrack: 0xFFE3DACD
    )

    private static let darkTimer = TimerPalette(
        round: 0xFFFF5A63,
        countdown: 0xFFF4B942,
        rest: 0xFF2EC4B6,
        complete: 0xFF4ADE80,
        paused: 0xFFC9C3BA,
        ringTrack: 0xFF303036
    )
}

private struct AppThemeKey: EnvironmentKey {
    static let defaultValue = AppTheme(isDark: false, accentColor: AccentColors.defaultARGB)
}

extension EnvironmentValues {
    var appTheme: AppTheme {
        get { self[AppThemeKey.self] }
        set { self[AppThemeKey.self] = newValue }
    }
}
