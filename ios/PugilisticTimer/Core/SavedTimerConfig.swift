import Foundation

/// A named, reusable snapshot of the workout configuration. Appearance-only
/// preferences (the light/dark theme mode) are intentionally not part of a
/// saved timer; the accent colour is included because it is one of the saved
/// fields.
public struct SavedTimerConfig: Codable, Equatable, Identifiable, Sendable {
    public let id: String
    public let name: String
    public let roundSeconds: Int
    public let warningSeconds: Int
    public let warningMode: WarningMode
    public let countdownSeconds: Int
    public let rounds: Int
    public let breakSeconds: Int
    public let accentColor: ARGB
    public let soundEnabled: Bool
    public let vibrationEnabled: Bool
    public let skipRest: Bool

    public init(
        id: String = UUID().uuidString,
        name: String,
        roundSeconds: Int = AppSettings.defaults.roundSeconds,
        warningSeconds: Int = AppSettings.defaults.warningSeconds,
        warningMode: WarningMode = AppSettings.defaults.warningMode,
        countdownSeconds: Int = AppSettings.defaults.countdownSeconds,
        rounds: Int = AppSettings.defaults.rounds,
        breakSeconds: Int = AppSettings.defaults.breakSeconds,
        accentColor: ARGB = AppSettings.defaults.accentColor,
        soundEnabled: Bool = AppSettings.defaults.soundEnabled,
        vibrationEnabled: Bool = AppSettings.defaults.vibrationEnabled,
        skipRest: Bool = AppSettings.defaults.skipRest
    ) {
        self.id = id
        self.name = name
        self.roundSeconds = roundSeconds
        self.warningSeconds = warningSeconds
        self.warningMode = warningMode
        self.countdownSeconds = countdownSeconds
        self.rounds = rounds
        self.breakSeconds = breakSeconds
        self.accentColor = accentColor
        self.soundEnabled = soundEnabled
        self.vibrationEnabled = vibrationEnabled
        self.skipRest = skipRest
    }

    private enum CodingKeys: String, CodingKey {
        case id, name, roundSeconds, warningSeconds, warningMode, countdownSeconds
        case rounds, breakSeconds, accentColor, soundEnabled, vibrationEnabled, skipRest
    }

    public init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decode(String.self, forKey: .id)
        name = try container.decode(String.self, forKey: .name)
        roundSeconds = try container.decode(Int.self, forKey: .roundSeconds)
        warningSeconds = try container.decode(Int.self, forKey: .warningSeconds)
        if let rawMode = try container.decodeIfPresent(String.self, forKey: .warningMode) {
            warningMode = WarningMode.fromStorage(rawMode)
        } else {
            warningMode = .endOfRound
        }
        countdownSeconds = try container.decode(Int.self, forKey: .countdownSeconds)
        rounds = try container.decode(Int.self, forKey: .rounds)
        breakSeconds = try container.decode(Int.self, forKey: .breakSeconds)
        accentColor = try container.decode(ARGB.self, forKey: .accentColor)
        soundEnabled = try container.decodeIfPresent(Bool.self, forKey: .soundEnabled) ?? true
        vibrationEnabled = try container.decodeIfPresent(Bool.self, forKey: .vibrationEnabled) ?? false
        skipRest = try container.decodeIfPresent(Bool.self, forKey: .skipRest) ?? false
    }

    public func normalized() -> SavedTimerConfig {
        let clean = AppSettings(
            roundSeconds: roundSeconds,
            warningSeconds: warningSeconds,
            warningMode: warningMode,
            countdownSeconds: countdownSeconds,
            rounds: rounds,
            breakSeconds: breakSeconds,
            accentColor: accentColor,
            soundEnabled: soundEnabled,
            vibrationEnabled: vibrationEnabled,
            skipRest: skipRest
        ).normalized()
        return SavedTimerConfig(
            id: id,
            name: name.trimmingCharacters(in: .whitespacesAndNewlines),
            roundSeconds: clean.roundSeconds,
            warningSeconds: clean.warningSeconds,
            warningMode: clean.warningMode,
            countdownSeconds: clean.countdownSeconds,
            rounds: clean.rounds,
            breakSeconds: clean.breakSeconds,
            accentColor: clean.accentColor,
            soundEnabled: clean.soundEnabled,
            vibrationEnabled: clean.vibrationEnabled,
            skipRest: false
        )
    }

    /// Applies the saved workout values while retaining the current theme mode.
    public func applying(to current: AppSettings) -> AppSettings {
        AppSettings(
            roundSeconds: roundSeconds,
            warningSeconds: warningSeconds,
            warningMode: warningMode,
            countdownSeconds: countdownSeconds,
            rounds: rounds,
            breakSeconds: breakSeconds,
            themeMode: current.themeMode,
            accentColor: accentColor,
            soundEnabled: soundEnabled,
            vibrationEnabled: vibrationEnabled,
            skipRest: skipRest,
            advancedSettingsEnabled: current.advancedSettingsEnabled
        ).normalized()
    }

    public static func from(
        settings: AppSettings,
        name: String,
        id: String = UUID().uuidString
    ) -> SavedTimerConfig {
        SavedTimerConfig(
            id: id,
            name: name.trimmingCharacters(in: .whitespacesAndNewlines),
            roundSeconds: settings.roundSeconds,
            warningSeconds: settings.warningSeconds,
            warningMode: settings.warningMode,
            countdownSeconds: settings.countdownSeconds,
            rounds: settings.rounds,
            breakSeconds: settings.breakSeconds,
            accentColor: settings.accentColor,
            soundEnabled: settings.soundEnabled,
            vibrationEnabled: settings.vibrationEnabled,
            skipRest: settings.skipRest
        ).normalized()
    }
}
