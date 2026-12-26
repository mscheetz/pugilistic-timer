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
        if let rawWarningMode = defaults.string(forKey: Keys.warningMode) {
            settings.warningMode = WarningMode.fromStorage(rawWarningMode)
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
        if defaults.object(forKey: Keys.soundEnabled) != nil {
            settings.soundEnabled = defaults.bool(forKey: Keys.soundEnabled)
        }
        if defaults.object(forKey: Keys.vibrationEnabled) != nil {
            settings.vibrationEnabled = defaults.bool(forKey: Keys.vibrationEnabled)
        }
        if defaults.object(forKey: Keys.skipRest) != nil {
            settings.skipRest = defaults.bool(forKey: Keys.skipRest)
        }
        if defaults.object(forKey: Keys.advancedSettingsEnabled) != nil {
            settings.advancedSettingsEnabled = defaults.bool(forKey: Keys.advancedSettingsEnabled)
        }

        return settings.normalized()
    }

    public func save(_ settings: AppSettings) {
        let clean = settings.normalized()
        defaults.set(clean.roundSeconds, forKey: Keys.roundSeconds)
        defaults.set(clean.warningSeconds, forKey: Keys.warningSeconds)
        defaults.set(clean.warningMode.rawValue, forKey: Keys.warningMode)
        defaults.set(clean.countdownSeconds, forKey: Keys.countdownSeconds)
        defaults.set(clean.rounds, forKey: Keys.rounds)
        defaults.set(clean.breakSeconds, forKey: Keys.breakSeconds)
        defaults.set(clean.themeMode.rawValue, forKey: Keys.themeMode)
        defaults.set(Int(clean.accentColor), forKey: Keys.accentColor)
        defaults.set(clean.soundEnabled, forKey: Keys.soundEnabled)
        defaults.set(clean.vibrationEnabled, forKey: Keys.vibrationEnabled)
        defaults.set(clean.skipRest, forKey: Keys.skipRest)
        defaults.set(clean.advancedSettingsEnabled, forKey: Keys.advancedSettingsEnabled)
    }

    public func loadSavedConfigs() -> [SavedTimerConfig] {
        guard let data = defaults.data(forKey: Keys.savedConfigs) else { return [] }
        return (try? JSONDecoder().decode([SavedTimerConfig].self, from: data)) ?? []
    }

    public func saveSavedConfigs(_ configs: [SavedTimerConfig]) {
        let clean = configs.map { $0.normalized() }
        guard let data = try? JSONEncoder().encode(clean) else { return }
        defaults.set(data, forKey: Keys.savedConfigs)
    }

    private enum Keys {
        static let roundSeconds = "round_seconds"
        static let warningSeconds = "warning_seconds"
        static let warningMode = "warning_mode"
        static let countdownSeconds = "countdown_seconds"
        static let rounds = "rounds"
        static let breakSeconds = "break_seconds"
        static let themeMode = "theme_mode"
        static let accentColor = "accent_color"
        static let soundEnabled = "sound_enabled"
        static let vibrationEnabled = "vibration_enabled"
        static let skipRest = "skip_rest"
        static let advancedSettingsEnabled = "advanced_settings_enabled"
        static let savedConfigs = "saved_timer_configs"
    }
}
