import XCTest
@testable import PugilisticTimerCore

final class AccentColorsTests: XCTestCase {

    private let customColors: [ARGB] = [
        0xFF123456,
        0xFF7F1D1D,
        0xFFFDE047,
        0xFF8B5CF6,
        0xFF94A3B8,
    ]

    func testDefaultIsRedAndFirstPreset() {
        XCTAssertEqual(AccentColors.defaultARGB, 0xFFD7263D)
        XCTAssertEqual(AccentColors.presets.first, AccentPreset(name: "Red", argb: AccentColors.defaultARGB))
        XCTAssertTrue(AccentColors.isDefault(AccentColors.defaultARGB))
        XCTAssertTrue(AccentColors.isDefault(0x00D7263D))
        XCTAssertFalse(AccentColors.isDefault(0xFF2563EB))
        XCTAssertEqual(AccentColors.presets.count, 8)
        XCTAssertEqual(
            AccentColors.presets.map(\.name),
            ["Red", "Orange", "Amber", "Green", "Teal", "Blue", "Purple", "Pink"]
        )
    }

    func testLabelsAndHexNormalizeAlphaAndNameKnownPresets() {
        XCTAssertEqual(AccentColors.displayName(AccentColors.defaultARGB), "Red")
        XCTAssertEqual(AccentColors.displayName(0xFF2563EB), "Blue")
        XCTAssertEqual(AccentColors.displayName(0xFF123456), "Custom")
        XCTAssertEqual(AccentColors.hex(AccentColors.defaultARGB), "#D7263D")
        XCTAssertEqual(AccentColors.hex(0x002563EB), "#2563EB")
        XCTAssertEqual(AccentColors.normalize(0x002563EB), 0xFF2563EB)
    }

    func testHSVConversionMatchesKnownColorsAndRoundTrips() {
        let red = AccentColors.toHSV(0xFFFF0000)
        XCTAssertEqual(red.hue, 0, accuracy: 0.01)
        XCTAssertEqual(red.saturation, 1, accuracy: 0.001)
        XCTAssertEqual(red.value, 1, accuracy: 0.001)

        let green = AccentColors.toHSV(0xFF00FF00)
        XCTAssertEqual(green.hue, 120, accuracy: 0.01)

        let blue = AccentColors.toHSV(0xFF0000FF)
        XCTAssertEqual(blue.hue, 240, accuracy: 0.01)

        let gray = AccentColors.toHSV(0xFF808080)
        XCTAssertEqual(gray.saturation, 0, accuracy: 0.001)
        XCTAssertEqual(gray.value, 128.0 / 255.0, accuracy: 0.001)

        XCTAssertEqual(AccentColors.hsvToARGB(hue: 120, saturation: 1, value: 1), 0xFF00FF00)
        XCTAssertEqual(AccentColors.hsvToARGB(hue: 240, saturation: 1, value: 1), 0xFF0000FF)
        XCTAssertEqual(AccentColors.hsvToARGB(hue: 360, saturation: 1, value: 1), 0xFFFF0000)
        XCTAssertEqual(AccentColors.hsvToARGB(hue: -120, saturation: 1, value: 1), 0xFF0000FF)
        XCTAssertEqual(AccentColors.hsvToARGB(hue: 45, saturation: 0, value: 1), 0xFFFFFFFF)
        XCTAssertEqual(AccentColors.hsvToARGB(hue: 45, saturation: 1, value: 0), 0xFF000000)

        for argb in AccentColors.presets.map(\.argb) + customColors {
            let hsv = AccentColors.toHSV(argb)
            let roundTripped = AccentColors.hsvToARGB(
                hue: hsv.hue,
                saturation: hsv.saturation,
                value: hsv.value
            )
            assertChannelClose(argb, roundTripped)
        }
    }

    func testContrastMathMatchesWCAGReferenceValues() {
        XCTAssertEqual(AccentColors.relativeLuminance(0xFF000000), 0.0, accuracy: 0.0001)
        XCTAssertEqual(AccentColors.relativeLuminance(0xFFFFFFFF), 1.0, accuracy: 0.0001)
        XCTAssertEqual(AccentColors.contrastRatio(0xFF000000, 0xFFFFFFFF), 21.0, accuracy: 0.01)
        XCTAssertEqual(AccentColors.contrastRatio(0xFF2563EB, 0xFF2563EB), 1.0, accuracy: 0.0001)
    }

    func testBestOnColorPicksReadableTextForBackground() {
        XCTAssertEqual(AccentColors.bestOn(0xFFFFEB3B), AccentColors.lightOnAccentARGB)
        XCTAssertEqual(AccentColors.bestOn(0xFF1E3A8A), AccentColors.whiteARGB)
        XCTAssertEqual(
            AccentColors.bestOn(0xFFFF5A63, darkOption: AccentColors.darkOnAccentARGB),
            AccentColors.darkOnAccentARGB
        )
        XCTAssertEqual(
            AccentColors.bestOn(0xFF0B1F5B, darkOption: AccentColors.darkOnAccentARGB),
            AccentColors.whiteARGB
        )

        for background in AccentColors.presets.map(\.argb) + customColors {
            let text = AccentColors.bestOn(background, darkOption: AccentColors.darkOnAccentARGB)
            XCTAssertGreaterThanOrEqual(AccentColors.contrastRatio(text, background), 4.5)
        }
    }

    func testReadableOnLightBackgroundDarkensUntilReadableWhileKeepingHue() {
        for argb in AccentColors.presets.map(\.argb) + customColors {
            let result = AccentColors.readableOn(argb, backgroundArgb: AccentColors.lightSurfaceARGB)
            XCTAssertGreaterThanOrEqual(
                AccentColors.contrastRatio(result, AccentColors.lightSurfaceARGB),
                AccentColors.minAccentContrast - 0.001,
                "Expected readable accent for \(AccentColors.hex(argb))"
            )
            assertHueClose(argb, result)
        }
    }

    func testReadableOnDarkBackgroundBrightensOrDesaturatesUntilReadable() {
        let veryDarkSaturated: [ARGB] = [
            0xFF0000FF,
            0xFF220044,
            0xFF3B1E08,
            0xFF333333,
        ]
        for argb in AccentColors.presets.map(\.argb) + customColors + veryDarkSaturated {
            let result = AccentColors.readableOn(argb, backgroundArgb: AccentColors.darkSurfaceARGB)
            XCTAssertGreaterThanOrEqual(
                AccentColors.contrastRatio(result, AccentColors.darkSurfaceARGB),
                AccentColors.minAccentContrast - 0.001,
                "Expected readable accent for \(AccentColors.hex(argb))"
            )
            XCTAssertGreaterThan(
                AccentColors.relativeLuminance(result),
                AccentColors.relativeLuminance(AccentColors.darkSurfaceARGB)
            )
        }
    }

    func testReadableOnLeavesAlreadyReadableColoursUntouched() {
        XCTAssertEqual(
            AccentColors.readableOn(0xFF000000, backgroundArgb: AccentColors.lightSurfaceARGB),
            0xFF000000
        )
        let alreadyBright = AccentColors.readableOn(
            AccentColors.defaultARGB,
            backgroundArgb: AccentColors.darkSurfaceARGB
        )
        XCTAssertEqual(
            AccentColors.readableOn(alreadyBright, backgroundArgb: AccentColors.darkSurfaceARGB),
            alreadyBright
        )
        XCTAssertEqual(
            AccentColors.readableOn(0xFFFFFFFF, backgroundArgb: AccentColors.darkSurfaceARGB),
            0xFFFFFFFF
        )
    }

    func testBlendMixesChannelsAndKeepsOpaqueAlpha() {
        XCTAssertEqual(AccentColors.blend(0xFF000000, 0xFFFFFFFF, fraction: 0.5), 0xFF808080)
        XCTAssertEqual(AccentColors.blend(0xFF000000, 0xFFFFFFFF, fraction: 0), 0xFF000000)
        XCTAssertEqual(AccentColors.blend(0xFF000000, 0xFFFFFFFF, fraction: 1), 0xFFFFFFFF)
    }

    private func assertChannelClose(
        _ expected: ARGB,
        _ actual: ARGB,
        tolerance: Int = 2,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        for shift in [UInt32(16), UInt32(8), UInt32(0)] {
            let e = Int((expected >> shift) & 0xFF)
            let a = Int((actual >> shift) & 0xFF)
            XCTAssertLessThanOrEqual(
                abs(e - a),
                tolerance,
                "Channel \(shift) differs: expected \(AccentColors.hex(expected)), got \(AccentColors.hex(actual))",
                file: file,
                line: line
            )
        }
    }

    private func assertHueClose(
        _ original: ARGB,
        _ adjusted: ARGB,
        file: StaticString = #filePath,
        line: UInt = #line
    ) {
        let a = AccentColors.toHSV(original)
        let b = AccentColors.toHSV(adjusted)
        if a.saturation < 0.05 { return }
        let rawDifference = abs(a.hue - b.hue)
        let difference = min(rawDifference, 360 - rawDifference)
        XCTAssertLessThanOrEqual(
            difference,
            2,
            "Hue drifted from \(a.hue) to \(b.hue) for \(AccentColors.hex(original))",
            file: file,
            line: line
        )
    }
}
