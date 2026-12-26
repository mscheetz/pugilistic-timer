import XCTest
@testable import PugilisticTimerCore

final class SettingsStoreTests: XCTestCase {

    private var suiteName: String!
    private var defaults: UserDefaults!

    override func setUp() {
        super.setUp()
        suiteName = "SettingsStoreTests-\(UUID().uuidString)"
        defaults = UserDefaults(suiteName: suiteName)
        defaults.removePersistentDomain(forName: suiteName)
    }

    override func tearDown() {
        defaults.removePersistentDomain(forName: suiteName)
        defaults = nil
        suiteName = nil
        super.tearDown()
    }

    func testEmptyStoreReturnsSpecDefaults() {
        let store = SettingsStore(defaults: defaults)
        XCTAssertEqual(store.load(), AppSettings.defaults)
        XCTAssertEqual(store.load().themeMode, .system)
    }

    func testSaveRoundTripsEveryFieldIncludingThemeAndAccent() {
        let store = SettingsStore(defaults: defaults)
        var custom = AppSettings(
            roundSeconds: 300,
            warningSeconds: 20,
            warningMode: .interval,
            countdownSeconds: 15,
            rounds: 8,
            breakSeconds: 45,
            themeMode: .dark,
            accentColor: 0xFF2563EB,
            soundEnabled: false,
            vibrationEnabled: true,
            advancedSettingsEnabled: true
        )

        store.save(custom)
        XCTAssertEqual(store.load(), custom)

        custom.themeMode = .light
        custom.rounds = 3
        custom.accentColor = 0xFFDB2777
        custom.soundEnabled = true
        custom.vibrationEnabled = false
        store.save(custom)
        XCTAssertEqual(store.load(), custom)
    }

    func testSaveNormalizesValuesBeforePersisting() {
        let store = SettingsStore(defaults: defaults)
        store.save(
            AppSettings(
                roundSeconds: 5,
                warningSeconds: 300,
                countdownSeconds: 999,
                rounds: 99,
                breakSeconds: 9_999
            )
        )

        let loaded = store.load()
        XCTAssertEqual(loaded.roundSeconds, 15)
        XCTAssertEqual(loaded.warningSeconds, 10)
        XCTAssertEqual(loaded.countdownSeconds, 999)
        XCTAssertEqual(loaded.rounds, 99)
        XCTAssertEqual(loaded.breakSeconds, 9_999)
    }

    func testInvalidStoredThemeFallsBackToSystem() {
        defaults.set("neon", forKey: "theme_mode")
        let store = SettingsStore(defaults: defaults)
        XCTAssertEqual(store.load().themeMode, .system)
    }

    func testInvalidStoredWarningModeFallsBackToEndOfRound() {
        defaults.set("unknown", forKey: "warning_mode")
        let store = SettingsStore(defaults: defaults)
        XCTAssertEqual(store.load().warningMode, .endOfRound)
    }

    func testSavedConfigsRoundTripAndDelete() {
        let store = SettingsStore(defaults: defaults)
        XCTAssertEqual(store.loadSavedConfigs(), [])

        let first = SavedTimerConfig(
            id: "config-1",
            name: "Sparring",
            roundSeconds: 300,
            warningSeconds: 15,
            countdownSeconds: 20,
            rounds: 8,
            breakSeconds: 45,
            accentColor: 0xFF2563EB
        )
        let second = SavedTimerConfig(
            id: "config-2",
            name: "Conditioning",
            roundSeconds: 60,
            warningSeconds: 5,
            countdownSeconds: 0,
            rounds: 12,
            breakSeconds: 15,
            accentColor: 0xFF16A34A
        )

        store.saveSavedConfigs([first, second])
        XCTAssertEqual(store.loadSavedConfigs(), [first, second])

        store.saveSavedConfigs([second])
        XCTAssertEqual(store.loadSavedConfigs(), [second])
    }

    func testSavedConfigsNormalizeValuesAndRecoverFromMalformedData() {
        let store = SettingsStore(defaults: defaults)
        let wild = SavedTimerConfig(
            id: "wild",
            name: "  Wild  ",
            roundSeconds: 5,
            warningSeconds: 300,
            countdownSeconds: 999,
            rounds: 99,
            breakSeconds: 9_999,
            accentColor: 0x002563EB
        )
        store.saveSavedConfigs([wild])

        let loaded = store.loadSavedConfigs()
        XCTAssertEqual(loaded.count, 1)
        XCTAssertEqual(loaded[0].name, "Wild")
        XCTAssertEqual(loaded[0].roundSeconds, 15)
        XCTAssertEqual(loaded[0].warningSeconds, 10)
        XCTAssertEqual(loaded[0].countdownSeconds, 999)
        XCTAssertEqual(loaded[0].rounds, 99)
        XCTAssertEqual(loaded[0].breakSeconds, 9_999)
        XCTAssertEqual(loaded[0].accentColor, 0xFF2563EB)

        defaults.set(Data("not json".utf8), forKey: "saved_timer_configs")
        XCTAssertEqual(store.loadSavedConfigs(), [])
    }
}
