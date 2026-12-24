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
            countdownSeconds: 15,
            rounds: 8,
            breakSeconds: 45,
            themeMode: .dark,
            accentColor: 0xFF2563EB
        )

        store.save(custom)
        XCTAssertEqual(store.load(), custom)

        custom.themeMode = .light
        custom.rounds = 3
        custom.accentColor = 0xFFDB2777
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
        XCTAssertEqual(loaded.countdownSeconds, 60)
        XCTAssertEqual(loaded.rounds, 30)
        XCTAssertEqual(loaded.breakSeconds, 600)
    }

    func testInvalidStoredThemeFallsBackToSystem() {
        defaults.set("neon", forKey: "theme_mode")
        let store = SettingsStore(defaults: defaults)
        XCTAssertEqual(store.load().themeMode, .system)
    }
}
