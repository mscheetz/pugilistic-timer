import XCTest
@testable import PugilisticTimerCore

final class AppSettingsTests: XCTestCase {

    func testDefaultsMatchTheProductSpec() {
        let defaults = AppSettings.defaults
        XCTAssertEqual(defaults.roundSeconds, 180)
        XCTAssertEqual(defaults.warningSeconds, 10)
        XCTAssertEqual(defaults.countdownSeconds, 10)
        XCTAssertEqual(defaults.rounds, 5)
        XCTAssertEqual(defaults.breakSeconds, 60)
        XCTAssertEqual(defaults.themeMode, .system)
        XCTAssertEqual(defaults.accentColor, AccentColors.defaultARGB)
        XCTAssertEqual(AccentColors.displayName(defaults.accentColor), "Red")
        XCTAssertTrue(defaults.soundEnabled)
        XCTAssertFalse(defaults.vibrationEnabled)
        XCTAssertFalse(defaults.skipRest)
        XCTAssertEqual(defaults.warningMode, .endOfRound)
        XCTAssertFalse(defaults.advancedSettingsEnabled)
    }

    func testAccentColorIsForcedOpaqueWhenNormalized() {
        let normalized = AppSettings(accentColor: 0x002563EB).normalized()
        XCTAssertEqual(normalized.accentColor, 0xFF2563EB)
        XCTAssertEqual(AccentColors.displayName(normalized.accentColor), "Blue")
    }

    func testRoundPresetsIncludeThreeAndFiveMinutes() {
        XCTAssertEqual(AppSettings.roundPresets, [180, 300])
        XCTAssertEqual(AppSettings.roundStepSeconds, 15)
        XCTAssertEqual(AppSettings.warningStepSeconds, 5)
        XCTAssertEqual(AppSettings.countdownStepSeconds, 5)
        XCTAssertEqual(AppSettings.breakStepSeconds, 15)
    }

    func testToConfigMatchesSettingsAndIsSanitized() {
        let settings = AppSettings(
            roundSeconds: 300,
            warningSeconds: 15,
            warningMode: .interval,
            countdownSeconds: 20,
            rounds: 8,
            breakSeconds: 45,
            advancedSettingsEnabled: true
        )
        XCTAssertEqual(
            settings.toConfig(),
            WorkoutConfig(
                roundSeconds: 300,
                warningSeconds: 15,
                warningMode: .interval,
                countdownSeconds: 20,
                rounds: 8,
                breakSeconds: 45
            )
        )

        let wild = AppSettings(
            roundSeconds: 5,
            warningSeconds: 120,
            countdownSeconds: 500,
            rounds: 99,
            breakSeconds: 9_999
        ).normalized()

        XCTAssertEqual(wild.roundSeconds, 15)
        XCTAssertEqual(wild.warningSeconds, 10)
        XCTAssertEqual(wild.countdownSeconds, 500)
        XCTAssertEqual(wild.rounds, 99)
        XCTAssertEqual(wild.breakSeconds, 9_999)
        XCTAssertEqual(wild.themeMode, .system)
    }

    func testShrinkingRoundClampsWarningToKeepGapBeforeBell() {
        let settings = AppSettings(roundSeconds: 15, warningSeconds: 30).normalized()
        XCTAssertEqual(settings.roundSeconds, 15)
        XCTAssertEqual(settings.warningSeconds, 10)
    }

    func testNormalizingValidSettingsIsIdentity() {
        let settings = AppSettings(
            roundSeconds: 180,
            warningSeconds: 10,
            countdownSeconds: 10,
            rounds: 5,
            breakSeconds: 60,
            themeMode: .dark,
            accentColor: 0xFF2563EB
        )
        XCTAssertEqual(settings.normalized(), settings)
    }

    func testThemeModeStorageKeysRoundTrip() {
        for mode in ThemeMode.allCases {
            XCTAssertEqual(ThemeMode(rawValue: mode.rawValue), mode)
        }
        XCTAssertEqual(ThemeMode(rawValue: "system"), .system)
        XCTAssertEqual(ThemeMode(rawValue: "light"), .light)
        XCTAssertEqual(ThemeMode(rawValue: "dark"), .dark)
        XCTAssertNil(ThemeMode(rawValue: "neon"))
        XCTAssertEqual(ThemeMode.allCases.map(\.rawValue), ["system", "light", "dark"])
    }

    func testWarningModeStorageKeysRoundTrip() {
        for mode in WarningMode.allCases {
            XCTAssertEqual(WarningMode(rawValue: mode.rawValue), mode)
            XCTAssertEqual(WarningMode.fromStorage(mode.rawValue), mode)
        }
        XCTAssertEqual(WarningMode.fromStorage(nil), .endOfRound)
        XCTAssertEqual(WarningMode.fromStorage("unknown"), .endOfRound)
        XCTAssertEqual(WarningMode.allCases.map(\.rawValue), ["end_of_round", "interval"])
    }
}
