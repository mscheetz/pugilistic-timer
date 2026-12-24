import Foundation

/// UserDefaults-backed persistence for `AppSettings`. Keys mirror the Android
/// DataStore names so both platforms describe the same preferences.
public final class SettingsStore {
    private let defaults: UserDefaults

    public init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
    }

    public func load() -> AppSettings {
        var settings = AppSettings.defaults

        if defaults.object(forKey: Keys.roundSeconds) != nil {
            settings.roundSeconds = defaults.integer(forKey: Keys.roundSeconds)
        }
        if defaults.object(forKey: Keys.warningSeconds) != nil {
            settings.warningSeconds = defaults.integer(forKey: Keys.warningSeconds)
        }
        if defaults.object(forKey: Keys.countdownSeconds) != nil {
            settings.countdownSeconds = defaults.integer(forKey: Keys.countdownSeconds)
        }
        if defaults.object(forKey: Keys.rounds) != nil {
            settings.rounds = defaults.integer(forKey: Keys.rounds)
        }
        if defaults.object(forKey: Keys.breakSeconds) != nil {
            settings.breakSeconds = defaults.integer(forKey: Keys.breakSeconds)
        }
        if let rawTheme = defaults.string(forKey: Keys.themeMode),
           let mode = ThemeMode(rawValue: rawTheme) {
            settings.themeMode = mode
        }
        if let storedAccent = defaults.object(forKey: Keys.accentColor) {
            let raw = defaults.integer(forKey: Keys.accentColor)
            if raw != 0 {
                settings.accentColor = ARGB(truncatingIfNeeded: raw)
            }
        }

        return settings.normalized()
    }

    public func save(_ settings: AppSettings) {
        let clean = settings.normalized()
        defaults.set(clean.roundSeconds, forKey: Keys.roundSeconds)
        defaults.set(clean.warningSeconds, forKey: Keys.warningSeconds)
        defaults.set(clean.countdownSeconds, forKey: Keys.countdownSeconds)
        defaults.set(clean.rounds, forKey: Keys.rounds)
        defaults.set(clean.breakSeconds, forKey: Keys.breakSeconds)
        defaults.set(clean.themeMode.rawValue, forKey: Keys.themeMode)
        defaults.set(Int(clean.accentColor), forKey: Keys.accentColor)
    }

    private enum Keys {
        static let roundSeconds = "round_seconds"
        static let warningSeconds = "warning_seconds"
        static let countdownSeconds = "countdown_seconds"
        static let rounds = "rounds"
        static let breakSeconds = "break_seconds"
        static let themeMode = "theme_mode"
        static let accentColor = "accent_color"
    }
}
