import Foundation

public enum ThemeMode: String, CaseIterable, Identifiable, Sendable {
    case system
    case light
    case dark

    public var id: String { rawValue }

    public var label: String {
        switch self {
        case .system: return "System"
        case .light: return "Light"
        case .dark: return "Dark"
        }
    }
}

/// User preferences persisted across launches. Defaults match the original spec.
public struct AppSettings: Equatable, Sendable {
    public var roundSeconds: Int
    public var warningSeconds: Int
    public var warningMode: WarningMode
    public var countdownSeconds: Int
    public var rounds: Int
    public var breakSeconds: Int
    public var themeMode: ThemeMode
    /// User-selectable in-app accent colour; red by default.
    public var accentColor: ARGB
    /// Whether bell/clapper sound cues play; on by default.
    public var soundEnabled: Bool
    /// Whether the device vibrates on sound cues; off by default.
    public var vibrationEnabled: Bool
    /// Skip rest between rounds entirely; off by default.
    public var skipRest: Bool
    /// Reveals granular time pickers and interval-backoff controls.
    public var advancedSettingsEnabled: Bool

    public init(
        roundSeconds: Int = AppSettings.defaults.roundSeconds,
        warningSeconds: Int = AppSettings.defaults.warningSeconds,
        warningMode: WarningMode = AppSettings.defaults.warningMode,
        countdownSeconds: Int = AppSettings.defaults.countdownSeconds,
        rounds: Int = AppSettings.defaults.rounds,
        breakSeconds: Int = AppSettings.defaults.breakSeconds,
        themeMode: ThemeMode = AppSettings.defaults.themeMode,
        accentColor: ARGB = AppSettings.defaults.accentColor,
        soundEnabled: Bool = AppSettings.defaults.soundEnabled,
        vibrationEnabled: Bool = AppSettings.defaults.vibrationEnabled,
        skipRest: Bool = AppSettings.defaults.skipRest,
        advancedSettingsEnabled: Bool = AppSettings.defaults.advancedSettingsEnabled
    ) {
        self.roundSeconds = roundSeconds
        self.warningSeconds = warningSeconds
        self.warningMode = warningMode
        self.countdownSeconds = countdownSeconds
        self.rounds = rounds
        self.breakSeconds = breakSeconds
        self.themeMode = themeMode
        self.accentColor = accentColor
        self.soundEnabled = soundEnabled
        self.vibrationEnabled = vibrationEnabled
        self.skipRest = skipRest
        self.advancedSettingsEnabled = advancedSettingsEnabled
    }

    public static let defaults = AppSettings(
        roundSeconds: WorkoutConfig.defaultRoundSeconds,
        warningSeconds: WorkoutConfig.defaultWarningSeconds,
        warningMode: .endOfRound,
        countdownSeconds: WorkoutConfig.defaultCountdownSeconds,
        rounds: WorkoutConfig.defaultRounds,
        breakSeconds: WorkoutConfig.defaultBreakSeconds,
        themeMode: .system,
        accentColor: AccentColors.defaultARGB,
        soundEnabled: true,
        vibrationEnabled: false,
        skipRest: false,
        advancedSettingsEnabled: false
    )

    public static let roundPresets: [Int] = [180, 300]
    public static let roundStepSeconds = 15
    public static let warningStepSeconds = 5
    public static let countdownStepSeconds = 5
    public static let breakStepSeconds = 15

    public func toConfig() -> WorkoutConfig {
        WorkoutConfig(
            roundSeconds: roundSeconds,
            warningSeconds: warningSeconds,
            warningMode: warningMode,
            countdownSeconds: countdownSeconds,
            rounds: rounds,
            breakSeconds: breakSeconds,
            soundEnabled: soundEnabled,
            vibrationEnabled: vibrationEnabled,
            skipRest: skipRest
        ).sanitized()
    }

    /// Clamps values and re-applies dependent limits (e.g. warning < round).
    public func normalized() -> AppSettings {
        let config = toConfig()
        return AppSettings(
            roundSeconds: config.roundSeconds,
            warningSeconds: config.warningSeconds,
            warningMode: config.warningMode,
            countdownSeconds: config.countdownSeconds,
            rounds: config.rounds,
            breakSeconds: config.breakSeconds,
            themeMode: themeMode,
            accentColor: AccentColors.normalize(accentColor),
            soundEnabled: config.soundEnabled,
            vibrationEnabled: config.vibrationEnabled,
            skipRest: false,
            advancedSettingsEnabled: advancedSettingsEnabled
        )
    }
}
