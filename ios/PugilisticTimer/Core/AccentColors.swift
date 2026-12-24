import Foundation

/// Opaque ARGB colour value (0xAARRGGBB), matching the Android implementation.
public typealias ARGB = UInt32

public struct AccentPreset: Equatable, Identifiable, Sendable {
    public let name: String
    public let argb: ARGB
    public var id: ARGB { argb }

    public init(name: String, argb: ARGB) {
        self.name = name
        self.argb = argb
    }
}

public struct HSVColor: Equatable, Sendable {
    public var hue: Double        // 0..<360
    public var saturation: Double // 0...1
    public var value: Double      // 0...1

    public init(hue: Double, saturation: Double, value: Double) {
        self.hue = hue
        self.saturation = saturation
        self.value = value
    }
}

/// Pure-Swift port of the Android `AccentColors` utilities: presets, HSV
/// conversion for the picker, and contrast-aware light/dark variants.
public enum AccentColors {

    /// Canonical "Pugilistic red" used by the picker and stored as the default.
    /// When selected, the theme keeps the original hand-tuned red palette.
    public static let defaultARGB: ARGB = 0xFFD7263D

    public static let lightSurfaceARGB: ARGB = 0xFFF6F2EA
    public static let darkSurfaceARGB: ARGB = 0xFF0E0E10
    public static let whiteARGB: ARGB = 0xFFFFFFFF
    public static let blackARGB: ARGB = 0xFF000000
    public static let lightOnAccentARGB: ARGB = 0xFF1D1B18
    public static let darkOnAccentARGB: ARGB = 0xFF17090B
    public static let minAccentContrast: Double = 4.5

    public static let presets: [AccentPreset] = [
        AccentPreset(name: "Red", argb: defaultARGB),
        AccentPreset(name: "Orange", argb: 0xFFEA580C),
        AccentPreset(name: "Amber", argb: 0xFFD97706),
        AccentPreset(name: "Green", argb: 0xFF16A34A),
        AccentPreset(name: "Teal", argb: 0xFF0D9488),
        AccentPreset(name: "Blue", argb: 0xFF2563EB),
        AccentPreset(name: "Purple", argb: 0xFF7C3AED),
        AccentPreset(name: "Pink", argb: 0xFFDB2777),
    ]

    public static func normalize(_ argb: ARGB) -> ARGB {
        argb | 0xFF000000
    }

    public static func isDefault(_ argb: ARGB) -> Bool {
        normalize(argb) == defaultARGB
    }

    public static func displayName(_ argb: ARGB) -> String {
        let normalized = normalize(argb)
        return presets.first(where: { $0.argb == normalized })?.name ?? "Custom"
    }

    public static func hex(_ argb: ARGB) -> String {
        String(format: "#%06X", normalize(argb) & 0xFFFFFF)
    }

    public static func toHSV(_ argb: ARGB) -> HSVColor {
        let r = Double((argb >> 16) & 0xFF) / 255.0
        let g = Double((argb >> 8) & 0xFF) / 255.0
        let b = Double(argb & 0xFF) / 255.0

        let maximum = max(r, max(g, b))
        let minimum = min(r, min(g, b))
        let delta = maximum - minimum

        var hue: Double
        if delta == 0 {
            hue = 0
        } else if maximum == r {
            hue = 60.0 * (((g - b) / delta).truncatingRemainder(dividingBy: 6.0))
        } else if maximum == g {
            hue = 60.0 * (((b - r) / delta) + 2.0)
        } else {
            hue = 60.0 * (((r - g) / delta) + 4.0)
        }
        if hue < 0 { hue += 360.0 }

        let saturation = maximum == 0 ? 0 : delta / maximum
        return HSVColor(hue: hue, saturation: saturation, value: maximum)
    }

    public static func hsvToARGB(hue: Double, saturation: Double, value: Double) -> ARGB {
        let h = ((hue.truncatingRemainder(dividingBy: 360.0)) + 360.0)
            .truncatingRemainder(dividingBy: 360.0)
        let s = min(max(saturation, 0), 1)
        let v = min(max(value, 0), 1)

        let chroma = v * s
        let section = h / 60.0
        let x = chroma * (1.0 - abs(section.truncatingRemainder(dividingBy: 2.0) - 1.0))
        let m = v - chroma

        let r1: Double
        let g1: Double
        let b1: Double
        switch Int(section) {
        case 0: (r1, g1, b1) = (chroma, x, 0)
        case 1: (r1, g1, b1) = (x, chroma, 0)
        case 2: (r1, g1, b1) = (0, chroma, x)
        case 3: (r1, g1, b1) = (0, x, chroma)
        case 4: (r1, g1, b1) = (x, 0, chroma)
        default: (r1, g1, b1) = (chroma, 0, x)
        }

        let r = ARGB(min(max(((r1 + m) * 255.0).rounded(), 0), 255))
        let g = ARGB(min(max(((g1 + m) * 255.0).rounded(), 0), 255))
        let b = ARGB(min(max(((b1 + m) * 255.0).rounded(), 0), 255))
        return (ARGB(0xFF) << 24) | (r << 16) | (g << 8) | b
    }

    /// WCAG relative luminance for an opaque ARGB colour.
    public static func relativeLuminance(_ argb: ARGB) -> Double {
        func linear(_ channel: ARGB) -> Double {
            let c = Double(channel) / 255.0
            return c <= 0.04045 ? c / 12.92 : pow((c + 0.055) / 1.055, 2.4)
        }
        let r = (argb >> 16) & 0xFF
        let g = (argb >> 8) & 0xFF
        let b = argb & 0xFF
        return 0.2126 * linear(r) + 0.7152 * linear(g) + 0.0722 * linear(b)
    }

    public static func contrastRatio(_ argb1: ARGB, _ argb2: ARGB) -> Double {
        let l1 = relativeLuminance(argb1)
        let l2 = relativeLuminance(argb2)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    /// Picks whichever of white / [darkOption] reads better on [backgroundArgb].
    public static func bestOn(
        _ backgroundArgb: ARGB,
        darkOption: ARGB = lightOnAccentARGB
    ) -> ARGB {
        let lightContrast = contrastRatio(whiteARGB, backgroundArgb)
        let darkContrast = contrastRatio(darkOption, backgroundArgb)
        return lightContrast >= darkContrast ? whiteARGB : darkOption
    }

    /// Returns [argb] unchanged when it is readable on [backgroundArgb];
    /// otherwise adjusts HSV value (and, on dark backgrounds, saturation as a
    /// last resort) just enough to reach [minContrast]. Hue is preserved so the
    /// picked colour stays recognisable in both themes.
    public static func readableOn(
        _ argb: ARGB,
        backgroundArgb: ARGB,
        minContrast: Double = minAccentContrast
    ) -> ARGB {
        let base = normalize(argb)
        if contrastRatio(base, backgroundArgb) >= minContrast { return base }

        let hsv = toHSV(base)
        let darkBackground = relativeLuminance(backgroundArgb) < 0.5

        if darkBackground {
            let brightest = hsvToARGB(hue: hsv.hue, saturation: hsv.saturation, value: 1)
            if contrastRatio(brightest, backgroundArgb) >= minContrast {
                var low = hsv.value
                var high = 1.0
                var best = brightest
                for _ in 0..<24 {
                    let mid = (low + high) / 2
                    let candidate = hsvToARGB(hue: hsv.hue, saturation: hsv.saturation, value: mid)
                    if contrastRatio(candidate, backgroundArgb) >= minContrast {
                        best = candidate
                        high = mid
                    } else {
                        low = mid
                    }
                }
                return best
            }

            var low = 0.0
            var high = hsv.saturation
            var best = whiteARGB
            for _ in 0..<24 {
                let mid = (low + high) / 2
                let candidate = hsvToARGB(hue: hsv.hue, saturation: mid, value: 1)
                if contrastRatio(candidate, backgroundArgb) >= minContrast {
                    best = candidate
                    low = mid
                } else {
                    high = mid
                }
            }
            return best
        }

        var low = 0.0
        var high = hsv.value
        var best = blackARGB
        for _ in 0..<24 {
            let mid = (low + high) / 2
            let candidate = hsvToARGB(hue: hsv.hue, saturation: hsv.saturation, value: mid)
            if contrastRatio(candidate, backgroundArgb) >= minContrast {
                best = candidate
                low = mid
            } else {
                high = mid
            }
        }
        return best
    }

    /// Mixes two opaque ARGB colours; [fraction] is the share of [to].
    public static func blend(_ from: ARGB, _ to: ARGB, fraction: Double) -> ARGB {
        func channel(_ shift: UInt32) -> ARGB {
            let a = Double((from >> shift) & 0xFF)
            let b = Double((to >> shift) & 0xFF)
            return ARGB(min(max((a * (1 - fraction) + b * fraction).rounded(), 0), 255))
        }
        return (ARGB(0xFF) << 24) | (channel(16) << 16) | (channel(8) << 8) | channel(0)
    }
}
