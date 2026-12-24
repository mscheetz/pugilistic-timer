import SwiftUI

/// Accent colour picker overlay: preset swatches plus an HSV panel (tap or
/// drag) and hue slider for custom shades. Changes preview locally and are
/// committed with Done.
struct AccentColorOverlay: View {
    @Environment(\.appTheme) private var theme

    let onCancel: () -> Void
    let onConfirm: (ARGB) -> Void

    @State private var draftColor: ARGB
    @State private var hsv: HSVColor

    init(
        currentColor: ARGB,
        onCancel: @escaping () -> Void,
        onConfirm: @escaping (ARGB) -> Void
    ) {
        let initial = AccentColors.normalize(currentColor)
        self.onCancel = onCancel
        self.onConfirm = onConfirm
        _draftColor = State(initialValue: initial)
        _hsv = State(initialValue: AccentColors.toHSV(initial))
    }

    var body: some View {
        GeometryReader { proxy in
            ZStack {
                Color.black.opacity(0.45)
                    .ignoresSafeArea()

                ScrollView {
                    VStack(alignment: .leading, spacing: 14) {
                        Text("Accent color")
                            .font(.barlowBold(24))
                            .foregroundColor(Color(argb: theme.colors.onSurface))

                        previewRow

                        sectionLabel("PRESETS")
                        presetsGrid

                        sectionLabel("CUSTOM")
                        saturationValuePanel
                        hueSlider

                        footerButtons
                    }
                    .padding(20)
                    .background(
                        RoundedRectangle(cornerRadius: 28, style: .continuous)
                            .fill(Color(argb: theme.colors.surfaceHigh))
                    )
                    .overlay(
                        RoundedRectangle(cornerRadius: 28, style: .continuous)
                            .stroke(Color(argb: theme.colors.outlineVariant).opacity(0.6), lineWidth: 1)
                    )
                    .padding(.horizontal, 16)
                    .padding(.vertical, 24)
                    .frame(maxWidth: 440)
                    .frame(maxWidth: .infinity, minHeight: proxy.size.height, alignment: .center)
                }
                .scrollIndicators(.hidden)
            }
        }
    }

    // MARK: - Preview + header

    private var previewRow: some View {
        HStack(spacing: 12) {
            Circle()
                .fill(Color(argb: draftColor))
                .frame(width: 46, height: 46)
                .overlay(Circle().stroke(Color(argb: theme.colors.outlineVariant), lineWidth: 1))

            VStack(alignment: .leading, spacing: 1) {
                Text(AccentColors.displayName(draftColor))
                    .font(.barlowSemiBold(19))
                    .foregroundColor(Color(argb: theme.colors.onSurface))
                Text(AccentColors.hex(draftColor))
                    .font(.system(size: 12))
                    .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
            }

            Spacer(minLength: 8)

            if !AccentColors.isDefault(draftColor) {
                Button(action: { choose(AccentColors.defaultARGB) }) {
                    Text("RESET TO RED")
                        .font(.barlowBold(13))
                        .tracking(1.2)
                        .foregroundColor(Color(argb: theme.colors.primary))
                        .padding(.horizontal, 10)
                        .padding(.vertical, 8)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
        }
    }

    private func sectionLabel(_ text: String) -> some View {
        Text(text)
            .font(.barlowSemiBold(12))
            .tracking(1.8)
            .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
    }

    // MARK: - Presets

    private var presetsGrid: some View {
        LazyVGrid(
            columns: Array(repeating: GridItem(.flexible(), spacing: 12), count: 4),
            spacing: 12
        ) {
            ForEach(AccentColors.presets) { preset in
                presetSwatch(preset)
            }
        }
    }

    private func presetSwatch(_ preset: AccentPreset) -> some View {
        let selected = draftColor == preset.argb
        let checkColor = Color(
            argb: AccentColors.bestOn(preset.argb, darkOption: AccentColors.lightOnAccentARGB)
        )
        return Button(action: { choose(preset.argb) }) {
            ZStack {
                Circle()
                    .fill(Color(argb: preset.argb))
                Circle()
                    .stroke(
                        selected
                            ? Color(argb: theme.colors.onSurface)
                            : Color(argb: theme.colors.outlineVariant),
                        lineWidth: selected ? 3 : 1
                    )
                if selected {
                    Image(systemName: "checkmark")
                        .font(.system(size: 16, weight: .bold))
                        .foregroundColor(checkColor)
                }
            }
            .frame(width: 44, height: 44)
            .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(Text("\(preset.name) accent"))
    }

    // MARK: - Custom HSV picker

    private var saturationValuePanel: some View {
        let hueColor = Color(
            argb: AccentColors.hsvToARGB(hue: hsv.hue, saturation: 1, value: 1)
        )
        let shape = RoundedRectangle(cornerRadius: 16, style: .continuous)

        return GeometryReader { geo in
            ZStack {
                LinearGradient(
                    colors: [Color.white, hueColor],
                    startPoint: .leading,
                    endPoint: .trailing
                )
                LinearGradient(
                    colors: [Color.clear, Color.black],
                    startPoint: .top,
                    endPoint: .bottom
                )
                ZStack {
                    Circle()
                        .stroke(Color.black.opacity(0.4), lineWidth: 4)
                        .frame(width: 22, height: 22)
                    Circle()
                        .stroke(Color.white, lineWidth: 2)
                        .frame(width: 22, height: 22)
                }
                .position(
                    x: CGFloat(min(max(hsv.saturation, 0), 1)) * geo.size.width,
                    y: CGFloat(1 - min(max(hsv.value, 0), 1)) * geo.size.height
                )
            }
            .clipShape(shape)
            .contentShape(shape)
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { value in
                        updateSaturationValue(location: value.location, size: geo.size)
                    }
            )
            .accessibilityLabel(Text("Saturation and brightness"))
        }
        .frame(height: 132)
    }

    private var hueSlider: some View {
        GeometryReader { geo in
            let inset: CGFloat = 12
            let width = geo.size.width
            let height = geo.size.height
            let trackWidth = max(width - 2 * inset, 1)
            let normalizedHue = ((hsv.hue.truncatingRemainder(dividingBy: 360)) + 360)
                .truncatingRemainder(dividingBy: 360)
            let thumbX = inset + CGFloat(normalizedHue / 360.0) * trackWidth

            ZStack {
                LinearGradient(
                    colors: [
                        Color.red,
                        Color.yellow,
                        Color.green,
                        Color.cyan,
                        Color.blue,
                        Color(red: 1, green: 0, blue: 1),
                        Color.red,
                    ],
                    startPoint: .leading,
                    endPoint: .trailing
                )
                .frame(width: trackWidth, height: 14)
                .clipShape(Capsule())
                .position(x: width / 2, y: height / 2)

                ZStack {
                    Circle()
                        .fill(Color.white)
                        .frame(width: 24, height: 24)
                    Circle()
                        .fill(
                            Color(
                                argb: AccentColors.hsvToARGB(
                                    hue: normalizedHue,
                                    saturation: 1,
                                    value: 1
                                )
                            )
                        )
                        .frame(width: 18, height: 18)
                }
                .position(x: thumbX, y: height / 2)
            }
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { value in
                        updateHue(locationX: value.location.x, width: width)
                    }
            )
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(Text("Hue"))
            .accessibilityValue(Text("\(Int(normalizedHue.rounded())) degrees"))
            .accessibilityAdjustableAction { direction in
                let step = 10.0
                let next: Double
                switch direction {
                case .increment:
                    next = hsv.hue + step
                case .decrement:
                    next = hsv.hue - step
                @unknown default:
                    next = hsv.hue
                }
                let hue = ((next.truncatingRemainder(dividingBy: 360)) + 360)
                    .truncatingRemainder(dividingBy: 360)
                hsv = HSVColor(hue: hue, saturation: hsv.saturation, value: hsv.value)
                draftColor = AccentColors.hsvToARGB(
                    hue: hue,
                    saturation: hsv.saturation,
                    value: hsv.value
                )
            }
        }
        .frame(height: 36)
    }

    private var footerButtons: some View {
        HStack(spacing: 8) {
            Spacer(minLength: 0)
            Button(action: onCancel) {
                Text("CANCEL")
                    .font(.barlowBold(16))
                    .tracking(1.2)
                    .foregroundColor(Color(argb: theme.colors.primary))
                    .padding(.horizontal, 14)
                    .frame(minHeight: 48)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)

            Button(action: { onConfirm(AccentColors.normalize(draftColor)) }) {
                Text("DONE")
                    .font(.barlowBold(16))
                    .tracking(1.2)
                    .foregroundColor(Color(argb: theme.colors.onPrimary))
                    .padding(.horizontal, 22)
                    .frame(minHeight: 48)
                    .background(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(Color(argb: theme.colors.primary))
                    )
                    .contentShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
            }
            .buttonStyle(.plain)
        }
        .padding(.top, 4)
    }

    // MARK: - State updates

    private func choose(_ argb: ARGB) {
        let normalized = AccentColors.normalize(argb)
        draftColor = normalized
        hsv = AccentColors.toHSV(normalized)
    }

    private func updateSaturationValue(location: CGPoint, size: CGSize) {
        guard size.width > 0, size.height > 0 else { return }
        let saturation = Double(min(max(location.x / size.width, 0), 1))
        let value = Double(min(max(1 - location.y / size.height, 0), 1))
        hsv = HSVColor(hue: hsv.hue, saturation: saturation, value: value)
        draftColor = AccentColors.hsvToARGB(
            hue: hsv.hue,
            saturation: saturation,
            value: value
        )
    }

    private func updateHue(locationX: CGFloat, width: CGFloat) {
        let inset: CGFloat = 12
        let usableWidth = max(width - 2 * inset, 1)
        let fraction = Double(min(max((locationX - inset) / usableWidth, 0), 1))
        let hue = fraction * 360.0
        hsv = HSVColor(hue: hue, saturation: hsv.saturation, value: hsv.value)
        draftColor = AccentColors.hsvToARGB(
            hue: hue,
            saturation: hsv.saturation,
            value: hsv.value
        )
    }
}
