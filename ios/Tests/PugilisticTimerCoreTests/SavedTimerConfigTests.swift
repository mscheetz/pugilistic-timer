import XCTest
@testable import PugilisticTimerCore

final class SavedTimerConfigTests: XCTestCase {

    func testFromSettingsCapturesAllSavedFields() {
        let settings = AppSettings(
            roundSeconds: 300,
            warningSeconds: 15,
            warningMode: .interval,
            countdownSeconds: 20,
            rounds: 8,
            breakSeconds: 45,
            themeMode: .dark,
            accentColor: 0xFF2563EB,
            soundEnabled: false,
            vibrationEnabled: true
        )
        let config = SavedTimerConfig.from(settings: settings, name: "  Sparring  ")

        XCTAssertEqual(config.name, "Sparring")
        XCTAssertEqual(config.roundSeconds, 300)
        XCTAssertEqual(config.warningSeconds, 15)
        XCTAssertEqual(config.warningMode, .interval)
        XCTAssertEqual(config.countdownSeconds, 20)
        XCTAssertEqual(config.rounds, 8)
        XCTAssertEqual(config.breakSeconds, 45)
        XCTAssertEqual(config.accentColor, 0xFF2563EB)
        XCTAssertFalse(config.soundEnabled)
        XCTAssertTrue(config.vibrationEnabled)
    }

    func testApplyingConfigRestoresWorkoutAndColorButKeepsTheme() {
        let saved = SavedTimerConfig(
            id: "config-1",
            name: "Conditioning",
            roundSeconds: 60,
            warningSeconds: 5,
            warningMode: .interval,
            countdownSeconds: 0,
            rounds: 12,
            breakSeconds: 15,
            accentColor: 0xFF16A34A,
            soundEnabled: false,
            vibrationEnabled: true
        )
        let current = AppSettings(
            roundSeconds: 180,
            warningSeconds: 10,
            countdownSeconds: 10,
            rounds: 5,
            breakSeconds: 60,
            themeMode: .dark,
            accentColor: 0xFFD7263D,
            soundEnabled: true,
            vibrationEnabled: false
        )

        let applied = saved.applying(to: current)

        XCTAssertEqual(applied.roundSeconds, 60)
        XCTAssertEqual(applied.warningSeconds, 5)
        XCTAssertEqual(applied.warningMode, .interval)
        XCTAssertEqual(applied.countdownSeconds, 0)
        XCTAssertEqual(applied.rounds, 12)
        XCTAssertEqual(applied.breakSeconds, 15)
        XCTAssertEqual(applied.accentColor, 0xFF16A34A)
        XCTAssertEqual(applied.themeMode, .dark)
        XCTAssertFalse(applied.soundEnabled)
        XCTAssertTrue(applied.vibrationEnabled)
    }

    func testNormalizedClampsValuesAndMakesColorOpaque() {
        let wild = SavedTimerConfig(
            id: "wild",
            name: "  Wild  ",
            roundSeconds: 5,
            warningSeconds: 300,
            countdownSeconds: 999,
            rounds: 99,
            breakSeconds: 9_999,
            accentColor: 0x002563EB
        ).normalized()

        XCTAssertEqual(wild.name, "Wild")
        XCTAssertEqual(wild.roundSeconds, 15)
        XCTAssertEqual(wild.warningSeconds, 10)
        XCTAssertEqual(wild.countdownSeconds, 999)
        XCTAssertEqual(wild.rounds, 99)
        XCTAssertEqual(wild.breakSeconds, 9_999)
        XCTAssertEqual(wild.accentColor, 0xFF2563EB)
    }

    func testCodableRoundTrip() throws {
        let config = SavedTimerConfig(
            id: "config-1",
            name: "Sparring",
            roundSeconds: 300,
            warningSeconds: 15,
            countdownSeconds: 20,
            rounds: 8,
            breakSeconds: 45,
            accentColor: 0xFF2563EB,
            soundEnabled: false,
            vibrationEnabled: true
        )
        let data = try JSONEncoder().encode([config])
        let decoded = try JSONDecoder().decode([SavedTimerConfig].self, from: data)
        XCTAssertEqual(decoded, [config])
    }
}
