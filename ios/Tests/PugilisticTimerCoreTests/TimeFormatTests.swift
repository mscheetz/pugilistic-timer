import XCTest
@testable import PugilisticTimerCore

final class TimeFormatTests: XCTestCase {

    func testFormatRemainingRoundsPartialSecondsUp() {
        XCTAssertEqual(formatRemaining(millis: 180_000), "3:00")
        XCTAssertEqual(formatRemaining(millis: 179_001), "3:00")
        XCTAssertEqual(formatRemaining(millis: 179_000), "2:59")
        XCTAssertEqual(formatRemaining(millis: 60_000), "1:00")
        XCTAssertEqual(formatRemaining(millis: 59_001), "1:00")
        XCTAssertEqual(formatRemaining(millis: 59_000), "0:59")
        XCTAssertEqual(formatRemaining(millis: 1), "0:01")
        XCTAssertEqual(formatRemaining(millis: 0), "0:00")
    }

    func testFormatRemainingHandlesNegativeValuesAsZero() {
        XCTAssertEqual(formatRemaining(millis: -1), "0:00")
        XCTAssertEqual(formatRemaining(millis: -250_000), "0:00")
    }

    func testFormatDurationUsesExactSeconds() {
        XCTAssertEqual(formatDuration(seconds: 0), "0:00")
        XCTAssertEqual(formatDuration(seconds: 10), "0:10")
        XCTAssertEqual(formatDuration(seconds: 60), "1:00")
        XCTAssertEqual(formatDuration(seconds: 180), "3:00")
        XCTAssertEqual(formatDuration(seconds: 300), "5:00")
        XCTAssertEqual(formatDuration(seconds: 600), "10:00")
        XCTAssertEqual(formatDuration(seconds: 1_800), "30:00")
        XCTAssertEqual(formatDuration(seconds: -5), "0:00")
    }

    func testFormatDurationAddsHoursOnlyWhenNeeded() {
        XCTAssertEqual(formatDuration(seconds: 3_599), "59:59")
        XCTAssertEqual(formatDuration(seconds: 3_600), "1:00:00")
        XCTAssertEqual(formatDuration(seconds: 3_723), "1:02:03")
        XCTAssertEqual(formatRemaining(millis: 3_600_000), "1:00:00")
        XCTAssertEqual(formatRemaining(millis: 3_599_001), "1:00:00")
        XCTAssertEqual(formatRemaining(millis: 3_599_000), "59:59")
    }
}
