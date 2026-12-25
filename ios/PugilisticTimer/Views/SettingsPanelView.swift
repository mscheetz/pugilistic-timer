import SwiftUI

/// Settings card shown while no workout is active. Each control applies
/// immediately; TimerStore clamps values and persists them.
struct SettingsPanelView: View {
    @EnvironmentObject private var store: TimerStore
    @Environment(\.appTheme) private var theme

    var body: some View {
        VStack(spacing: 0) {
            header
            settingsDivider
            roundSetting
            settingsDivider
            roundsSetting
            settingsDivider
            restSetting
            settingsDivider
            warningSetting
            settingsDivider
            countdownSetting
            settingsDivider
            soundSetting
            settingsDivider
            vibrationSetting
        }
        .padding(.horizontal, 20)
        .padding(.vertical, 18)
        .background(
            RoundedRectangle(cornerRadius: 28, style: .continuous)
                .fill(Color(argb: theme.colors.surfaceLow))
        )
        .overlay(
            RoundedRectangle(cornerRadius: 28, style: .continuous)
                .stroke(Color(argb: theme.colors.outlineVariant).opacity(0.55), lineWidth: 1)
        )
    }

    // MARK: - Header

    private var header: some View {
        HStack(alignment: .center) {
            VStack(alignment: .leading, spacing: 2) {
                Text("WORKOUT SETTINGS")
                    .font(.barlowSemiBold(13))
                    .tracking(1.8)
                    .foregroundColor(Color(argb: theme.colors.primary))
                Text("Dial in your session")
                    .font(.barlowBold(22))
                    .foregroundColor(Color(argb: theme.colors.onSurface))
            }
            Spacer(minLength: 8)
            Button(action: { store.resetDefaults() }) {
                HStack(spacing: 5) {
                    Image(systemName: "arrow.clockwise")
                        .font(.system(size: 14, weight: .bold))
                        .accessibilityHidden(true)
                    Text("RESET")
                        .font(.barlowBold(13))
                        .tracking(1.2)
                }
                .foregroundColor(Color(argb: theme.colors.primary))
                .padding(.horizontal, 10)
                .padding(.vertical, 8)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(Text("Reset workout settings to defaults"))
        }
    }

    private var settingsDivider: some View {
        Rectangle()
            .fill(Color(argb: theme.colors.outlineVariant).opacity(0.5))
            .frame(height: 1)
            .padding(.vertical, 15)
    }

    // MARK: - Settings rows

    private var roundSetting: some View {
        VStack(alignment: .leading, spacing: 12) {
            settingHeader(
                icon: "stopwatch",
                title: "Round timer",
                subtitle: "Length of each round",
                value: formatDuration(seconds: store.settings.roundSeconds)
            )
            ViewThatFits(in: .horizontal) {
                HStack(spacing: 8) {
                    roundPresetChips
                    Spacer(minLength: 8)
                    roundSteppers
                }
                VStack(alignment: .leading, spacing: 8) {
                    HStack(spacing: 8) {
                        roundPresetChips
                        Spacer(minLength: 0)
                    }
                    HStack(spacing: 6) {
                        Spacer(minLength: 0)
                        roundSteppers
                    }
                }
            }
        }
    }

    private var roundPresetChips: some View {
        ForEach(AppSettings.roundPresets, id: \.self) { preset in
            choiceChip(
                label: formatDuration(seconds: preset),
                selected: store.settings.roundSeconds == preset,
                action: { store.selectRoundPreset(preset) }
            )
        }
    }

    private var roundSteppers: some View {
        HStack(spacing: 6) {
            stepButton(
                label: "-15",
                description: "Decrease round timer by 15 seconds",
                enabled: store.settings.roundSeconds > WorkoutConfig.minRoundSeconds,
                action: { store.adjustRound(-AppSettings.roundStepSeconds) }
            )
            stepButton(
                label: "+15",
                description: "Increase round timer by 15 seconds",
                enabled: store.settings.roundSeconds < WorkoutConfig.maxRoundSeconds,
                action: { store.adjustRound(AppSettings.roundStepSeconds) }
            )
        }
    }

    private var roundsSetting: some View {
        VStack(alignment: .leading, spacing: 12) {
            settingHeader(
                icon: "repeat",
                title: "Rounds",
                subtitle: "Rounds in the workout",
                value: "\(store.settings.rounds)"
            )
            HStack(spacing: 8) {
                Text("1 to \(WorkoutConfig.maxRounds) rounds")
                    .font(.system(size: 12))
                    .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
                Spacer(minLength: 8)
                stepButton(
                    label: "-1",
                    description: "Decrease rounds by one",
                    enabled: store.settings.rounds > 1,
                    action: { store.adjustRounds(-1) }
                )
                stepButton(
                    label: "+1",
                    description: "Increase rounds by one",
                    enabled: store.settings.rounds < WorkoutConfig.maxRounds,
                    action: { store.adjustRounds(1) }
                )
            }
        }
    }

    private var restSetting: some View {
        let breakSeconds = store.settings.breakSeconds
        let hint = breakSeconds == 0
            ? "Back-to-back rounds"
            : "Up to \(formatDuration(seconds: WorkoutConfig.maxBreakSeconds))"
        return VStack(alignment: .leading, spacing: 12) {
            settingHeader(
                icon: "moon.fill",
                title: "Rest between rounds",
                subtitle: "Recovery time after each round",
                value: formatDuration(seconds: breakSeconds)
            )
            HStack(spacing: 8) {
                Text(hint)
                    .font(.system(size: 12))
                    .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
                Spacer(minLength: 8)
                stepButton(
                    label: "-15",
                    description: "Decrease rest between rounds by 15 seconds",
                    enabled: breakSeconds > 0,
                    action: { store.adjustBreak(-AppSettings.breakStepSeconds) }
                )
                stepButton(
                    label: "+15",
                    description: "Increase rest between rounds by 15 seconds",
                    enabled: breakSeconds < WorkoutConfig.maxBreakSeconds,
                    action: { store.adjustBreak(AppSettings.breakStepSeconds) }
                )
            }
        }
    }

    private var warningSetting: some View {
        let roundSeconds = store.settings.roundSeconds
        let maxWarning = max(roundSeconds - WorkoutConfig.minWarningGapSeconds, 0)
        return VStack(alignment: .leading, spacing: 12) {
            settingHeader(
                icon: "bell.fill",
                title: "Warning backoff",
                subtitle: "Clapper sounds before the round ends",
                value: "\(store.settings.warningSeconds)s"
            )
            ViewThatFits(in: .horizontal) {
                HStack(spacing: 6) {
                    ForEach(AppSettings.warningPresets, id: \.self) { seconds in
                        warningChip(seconds: seconds, maxWarning: maxWarning)
                    }
                }
                VStack(alignment: .leading, spacing: 8) {
                    HStack(spacing: 6) {
                        ForEach(Array(AppSettings.warningPresets.dropLast()), id: \.self) { seconds in
                            warningChip(seconds: seconds, maxWarning: maxWarning)
                        }
                    }
                    if let last = AppSettings.warningPresets.last {
                        warningChip(seconds: last, maxWarning: maxWarning)
                    }
                }
            }
        }
    }

    private var countdownSetting: some View {
        let countdownSeconds = store.settings.countdownSeconds
        let hint = countdownSeconds == 0
            ? "Starts immediately"
            : "Up to \(formatDuration(seconds: WorkoutConfig.maxCountdownSeconds))"
        return VStack(alignment: .leading, spacing: 12) {
            settingHeader(
                icon: "hourglass",
                title: "Start countdown",
                subtitle: "Lead-in before the first bell",
                value: formatDuration(seconds: countdownSeconds)
            )
            HStack(spacing: 8) {
                Text(hint)
                    .font(.system(size: 12))
                    .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
                Spacer(minLength: 8)
                stepButton(
                    label: "-5",
                    description: "Decrease start countdown by 5 seconds",
                    enabled: countdownSeconds > 0,
                    action: { store.adjustCountdown(-AppSettings.countdownStepSeconds) }
                )
                stepButton(
                    label: "+5",
                    description: "Increase start countdown by 5 seconds",
                    enabled: countdownSeconds < WorkoutConfig.maxCountdownSeconds,
                    action: { store.adjustCountdown(AppSettings.countdownStepSeconds) }
                )
            }
        }
    }

    private var soundSetting: some View {
        toggleSetting(
            icon: "speaker.wave.2.fill",
            title: "Sounds",
            subtitle: "Play bell and clapper cues",
            isOn: Binding(
                get: { store.settings.soundEnabled },
                set: { store.setSoundsEnabled($0) }
            ),
            description: "Sound cues"
        )
    }

    private var vibrationSetting: some View {
        toggleSetting(
            icon: "iphone.radiowaves.left.and.right",
            title: "Vibration",
            subtitle: "Vibrate on sound cues",
            isOn: Binding(
                get: { store.settings.vibrationEnabled },
                set: { store.setVibrationEnabled($0) }
            ),
            description: "Vibration"
        )
    }

    // MARK: - Shared controls

    private func toggleSetting(
        icon: String,
        title: String,
        subtitle: String,
        isOn: Binding<Bool>,
        description: String
    ) -> some View {
        HStack(spacing: 12) {
            ZStack {
                RoundedRectangle(cornerRadius: 12, style: .continuous)
                    .fill(Color(argb: theme.colors.surfaceHigh))
                Image(systemName: icon)
                    .font(.system(size: 17, weight: .semibold))
                    .foregroundColor(Color(argb: theme.colors.primary))
            }
            .frame(width: 38, height: 38)
            .accessibilityHidden(true)

            VStack(alignment: .leading, spacing: 1) {
                Text(title)
                    .font(.barlowSemiBold(19))
                    .foregroundColor(Color(argb: theme.colors.onSurface))
                Text(subtitle)
                    .font(.system(size: 12))
                    .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
                    .fixedSize(horizontal: false, vertical: true)
            }

            Spacer(minLength: 8)

            Toggle("", isOn: isOn)
                .labelsHidden()
                .tint(Color(argb: theme.colors.primary))
                .accessibilityLabel(Text(description))
        }
    }

    private func settingHeader(
        icon: String,
        title: String,
        subtitle: String,
        value: String
    ) -> some View {
        HStack(spacing: 12) {
            ZStack {
                RoundedRectangle(cornerRadius: 12, style: .continuous)
                    .fill(Color(argb: theme.colors.surfaceHigh))
                Image(systemName: icon)
                    .font(.system(size: 17, weight: .semibold))
                    .foregroundColor(Color(argb: theme.colors.primary))
            }
            .frame(width: 38, height: 38)
            .accessibilityHidden(true)

            VStack(alignment: .leading, spacing: 1) {
                Text(title)
                    .font(.barlowSemiBold(19))
                    .foregroundColor(Color(argb: theme.colors.onSurface))
                Text(subtitle)
                    .font(.system(size: 12))
                    .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
                    .fixedSize(horizontal: false, vertical: true)
            }

            Spacer(minLength: 8)

            Text(value)
                .font(.barlowBold(28))
                .foregroundColor(Color(argb: theme.colors.onSurface))
                .lineLimit(1)
                .fixedSize(horizontal: true, vertical: false)
        }
    }

    private func warningChip(seconds: Int, maxWarning: Int) -> some View {
        choiceChip(
            label: "\(seconds)s",
            selected: store.settings.warningSeconds == seconds,
            enabled: seconds <= maxWarning,
            action: { store.selectWarning(seconds) }
        )
    }

    private func choiceChip(
        label: String,
        selected: Bool,
        enabled: Bool = true,
        action: @escaping () -> Void
    ) -> some View {
        let container: Color = selected && enabled
            ? Color(argb: theme.colors.primary)
            : Color(argb: theme.colors.surfaceHigh).opacity(enabled ? 1 : 0.45)
        let content: Color
        if !enabled {
            content = Color(argb: theme.colors.onSurface).opacity(0.35)
        } else if selected {
            content = Color(argb: theme.colors.onPrimary)
        } else {
            content = Color(argb: theme.colors.onSurface)
        }
        let border: Color = (!selected && enabled)
            ? Color(argb: theme.colors.outlineVariant).opacity(0.65)
            : Color.clear
        let shape = RoundedRectangle(cornerRadius: 12, style: .continuous)

        return Button(action: action) {
            Text(label)
                .font(.barlowBold(16))
                .tracking(0.3)
                .lineLimit(1)
                .foregroundColor(content)
                .padding(.horizontal, 10)
                .padding(.vertical, 8)
                .frame(minWidth: 48, minHeight: 48)
                .background(shape.fill(container))
                .overlay(shape.stroke(border, lineWidth: 1))
                .contentShape(shape)
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
    }

    private func stepButton(
        label: String,
        description: String,
        enabled: Bool,
        action: @escaping () -> Void
    ) -> some View {
        let container = Color(argb: theme.colors.surfaceHigh).opacity(enabled ? 1 : 0.45)
        let content = Color(argb: theme.colors.onSurface).opacity(enabled ? 1 : 0.35)
        let border = enabled
            ? Color(argb: theme.colors.outlineVariant).opacity(0.65)
            : Color.clear
        let shape = RoundedRectangle(cornerRadius: 12, style: .continuous)

        return Button(action: action) {
            Text(label)
                .font(.barlowBold(16))
                .tracking(0.2)
                .lineLimit(1)
                .foregroundColor(content)
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .frame(minWidth: 52, minHeight: 48)
                .background(shape.fill(container))
                .overlay(shape.stroke(border, lineWidth: 1))
                .contentShape(shape)
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .accessibilityLabel(Text(description))
    }
}
