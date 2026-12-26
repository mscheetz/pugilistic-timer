import Foundation
import SwiftUI

/// Settings values that open the scrolling minutes/seconds time editor.
enum TimeEditorField: String, Identifiable {
    case round
    case warning
    case countdown
    case rest

    var id: String { rawValue }

    var title: String {
        switch self {
        case .round: return "Round timer"
        case .warning: return "Warning backoff"
        case .countdown: return "Start countdown"
        case .rest: return "Rest between rounds"
        }
    }

    func currentSeconds(_ settings: AppSettings) -> Int {
        switch self {
        case .round: return settings.roundSeconds
        case .warning: return settings.warningSeconds
        case .countdown: return settings.countdownSeconds
        case .rest: return settings.breakSeconds
        }
    }

    var minSeconds: Int {
        switch self {
        case .round: return WorkoutConfig.minRoundSeconds
        default: return 0
        }
    }

    func maxSeconds(_ settings: AppSettings) -> Int {
        switch self {
        case .round:
            return WorkoutConfig.maxRoundSeconds
        case .warning:
            return min(
                max(settings.roundSeconds - WorkoutConfig.minWarningGapSeconds, 0),
                WorkoutConfig.maxWarningSeconds
            )
        case .countdown:
            return WorkoutConfig.maxCountdownSeconds
        case .rest:
            return WorkoutConfig.maxBreakSeconds
        }
    }

    /// Round/rest/countdown expose 99:59:59 wheels; warning keeps minute/second wheels.
    var usesHoursWheels: Bool { self != .warning }
}

/// Settings card shown while no workout is active. Each control applies
/// immediately; TimerStore clamps values and persists them.
struct SettingsPanelView: View {
    @EnvironmentObject private var store: TimerStore
    @Environment(\.appTheme) private var theme

    @State private var showRoundsEditor = false
    @State private var roundsInput = ""

    let onEditTime: (TimeEditorField) -> Void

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
            settingsDivider
            advancedSetting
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
        .alert("Rounds", isPresented: $showRoundsEditor) {
            TextField("Rounds", text: $roundsInput)
                .keyboardType(.numberPad)
                .onChange(of: roundsInput) { newValue in
                    let digits = String(newValue.filter { $0.isNumber }.prefix(10))
                    if digits != newValue {
                        roundsInput = digits
                    }
                }
            Button("Cancel", role: .cancel) {}
            Button("SET") {
                if let target = parsedRoundsInput {
                    store.adjustRounds(target - store.settings.rounds)
                }
            }
            .disabled(parsedRoundsInput == nil)
        } message: {
            Text("Enter any whole number of rounds.")
        }
    }

    private var parsedRoundsInput: Int? {
        guard let value = Int(roundsInput), value >= 1 else { return nil }
        return min(value, Int(Int32.max))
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

    private func timeEditAction(_ field: TimeEditorField) -> (() -> Void)? {
        guard store.settings.advancedSettingsEnabled else { return nil }
        return { onEditTime(field) }
    }

    private func roundsEditAction() -> (() -> Void)? {
        guard store.settings.advancedSettingsEnabled else { return nil }
        return {
            roundsInput = String(store.settings.rounds)
            showRoundsEditor = true
        }
    }

    private var roundSetting: some View {
        VStack(alignment: .leading, spacing: 12) {
            settingHeader(
                icon: "stopwatch",
                title: "Round timer",
                subtitle: "Length of each round",
                value: formatDuration(seconds: store.settings.roundSeconds),
                valueAction: timeEditAction(.round),
                valueDescription: "Edit round timer"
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
        let advanced = store.settings.advancedSettingsEnabled
        return VStack(alignment: .leading, spacing: 12) {
            settingHeader(
                icon: "repeat",
                title: "Rounds",
                subtitle: "Rounds in the workout",
                value: "\(store.settings.rounds)",
                valueAction: roundsEditAction(),
                valueDescription: "Edit rounds"
            )
            HStack(spacing: 8) {
                Text(advanced ? "Any whole number of rounds" : "Any number of rounds")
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
                    enabled: true,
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
                value: formatDuration(seconds: breakSeconds),
                valueAction: timeEditAction(.rest),
                valueDescription: "Edit rest between rounds"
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
        let maxWarning = min(
            max(roundSeconds - WorkoutConfig.minWarningGapSeconds, 0),
            WorkoutConfig.maxWarningSeconds
        )
        let warningSeconds = store.settings.warningSeconds
        let advanced = store.settings.advancedSettingsEnabled
        let intervalMode = store.settings.warningMode == .interval
        let hint: String
        if warningSeconds == 0 {
            hint = "No warning"
        } else if intervalMode {
            hint = "Every \(warningSeconds)s during the round"
        } else {
            hint = "Up to \(formatDuration(seconds: maxWarning))"
        }
        return VStack(alignment: .leading, spacing: 12) {
            settingHeader(
                icon: "bell.fill",
                title: intervalMode ? "Warning interval" : "Warning backoff",
                subtitle: intervalMode
                    ? "Double clapper every N seconds"
                    : "Wooden clapper before the round ends",
                value: "\(warningSeconds)s",
                valueAction: timeEditAction(.warning),
                valueDescription: "Edit warning backoff"
            )
            if advanced {
                HStack(spacing: 8) {
                    choiceChip(
                        label: "End of round",
                        selected: !intervalMode,
                        action: { store.selectWarningMode(.endOfRound) }
                    )
                    choiceChip(
                        label: "Every N seconds",
                        selected: intervalMode,
                        action: { store.selectWarningMode(.interval) }
                    )
                    Spacer(minLength: 0)
                }
            }
            HStack(spacing: 8) {
                Text(hint)
                    .font(.system(size: 12))
                    .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
                Spacer(minLength: 8)
                stepButton(
                    label: "-5",
                    description: "Decrease warning backoff by 5 seconds",
                    enabled: warningSeconds > 0,
                    action: { store.adjustWarning(-AppSettings.warningStepSeconds) }
                )
                stepButton(
                    label: "+5",
                    description: "Increase warning backoff by 5 seconds",
                    enabled: warningSeconds < maxWarning,
                    action: { store.adjustWarning(AppSettings.warningStepSeconds) }
                )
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
                value: formatDuration(seconds: countdownSeconds),
                valueAction: timeEditAction(.countdown),
                valueDescription: "Edit start countdown"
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

    private var advancedSetting: some View {
        toggleSetting(
            icon: "slider.horizontal.3",
            title: "Advanced settings",
            subtitle: "Granular time pickers and interval backoff",
            isOn: Binding(
                get: { store.settings.advancedSettingsEnabled },
                set: { store.setAdvancedSettingsEnabled($0) }
            ),
            description: "Advanced settings"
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
        value: String,
        valueAction: (() -> Void)? = nil,
        valueDescription: String? = nil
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

            if let valueAction {
                Button(action: valueAction) {
                    Text(value)
                        .font(.barlowBold(22))
                        .foregroundColor(Color(argb: theme.colors.onSurface))
                        .lineLimit(1)
                        .fixedSize(horizontal: true, vertical: false)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 5)
                        .background(
                            RoundedRectangle(cornerRadius: 10, style: .continuous)
                                .fill(Color(argb: theme.colors.surfaceHigh))
                        )
                        .overlay(
                            RoundedRectangle(cornerRadius: 10, style: .continuous)
                                .stroke(
                                    Color(argb: theme.colors.outlineVariant).opacity(0.55),
                                    lineWidth: 1
                                )
                        )
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(Text(valueDescription ?? "Edit \(title)"))
            } else {
                Text(value)
                    .font(.barlowBold(28))
                    .foregroundColor(Color(argb: theme.colors.onSurface))
                    .lineLimit(1)
                    .fixedSize(horizontal: true, vertical: false)
            }
        }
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
        let content = enabled
            ? Color(argb: theme.colors.onSurface)
            : Color(argb: theme.colors.onSurface).opacity(0.35)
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

// MARK: - Time editor sheet

struct TimeEditorSheet: View {
    @Environment(\.appTheme) private var theme

    let field: TimeEditorField
    let settings: AppSettings
    let onCancel: () -> Void
    let onConfirm: (Int) -> Void

    @State private var hours: Int
    @State private var minutes: Int
    @State private var seconds: Int
    @State private var secondsInput: String

    init(
        field: TimeEditorField,
        settings: AppSettings,
        onCancel: @escaping () -> Void,
        onConfirm: @escaping (Int) -> Void
    ) {
        self.field = field
        self.settings = settings
        self.onCancel = onCancel
        self.onConfirm = onConfirm
        let initial = field.currentSeconds(settings)
        let usesHours = field.usesHoursWheels
        _hours = State(initialValue: initial / 3600)
        _minutes = State(initialValue: usesHours ? (initial % 3600) / 60 : initial / 60)
        _seconds = State(initialValue: initial % 60)
        _secondsInput = State(initialValue: String(initial))
    }

    private var usesHours: Bool { field.usesHoursWheels }
    private var minSeconds: Int { field.minSeconds }
    private var maxSeconds: Int { field.maxSeconds(settings) }

    private var maxMinutes: Int {
        usesHours ? 59 : max(0, maxSeconds / 60)
    }

    private func maxSecondPart(for minutes: Int) -> Int {
        if usesHours || minutes < maxMinutes {
            return 59
        }
        return max(0, maxSeconds % 60)
    }

    private var totalSeconds: Int {
        if usesHours {
            return hours * 3600 + minutes * 60 + seconds
        }
        return minutes * 60 + min(seconds, maxSecondPart(for: minutes))
    }

    var body: some View {
        let maxSec = maxSecondPart(for: minutes)
        VStack(spacing: 14) {
            HStack {
                Button("CANCEL", action: onCancel)
                    .font(.barlowBold(14))
                    .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
                Spacer()
                Text(field.title)
                    .font(.barlowBold(20))
                    .foregroundColor(Color(argb: theme.colors.onSurface))
                Spacer()
                Button("SET") {
                    let clamped = min(max(totalSeconds, minSeconds), maxSeconds)
                    onConfirm(clamped)
                }
                .font(.barlowBold(14))
                .foregroundColor(Color(argb: theme.colors.primary))
            }
            .padding(.horizontal, 20)
            .padding(.top, 18)

            Text(usesHours
                ? "Scroll to set hours, minutes, and seconds."
                : "Scroll to set minutes and seconds.")
                .font(.system(size: 13))
                .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))

            if field == .round {
                VStack(alignment: .leading, spacing: 4) {
                    TextField("Total seconds", text: $secondsInput)
                        .keyboardType(.numberPad)
                        .textFieldStyle(.roundedBorder)
                        .onChange(of: secondsInput) { newValue in
                            let digits = String(newValue.filter { $0.isNumber }.prefix(6))
                            if digits != newValue {
                                secondsInput = digits
                                return
                            }
                            if let total = Int(digits) {
                                let clamped = min(max(total, minSeconds), maxSeconds)
                                hours = clamped / 3600
                                minutes = (clamped % 3600) / 60
                                seconds = clamped % 60
                            }
                        }
                    Text("Enter any whole number of seconds.")
                        .font(.system(size: 12))
                        .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
                }
                .padding(.horizontal, 20)
            }

            HStack(spacing: 8) {
                if usesHours {
                    wheelColumn(
                        label: "HRS",
                        accessibilityTitle: "Hours",
                        selection: $hours,
                        values: 0...99
                    )
                }
                wheelColumn(
                    label: "MIN",
                    accessibilityTitle: "Minutes",
                    selection: $minutes,
                    values: 0...maxMinutes
                )
                wheelColumn(
                    label: "SEC",
                    accessibilityTitle: "Seconds",
                    selection: $seconds,
                    values: 0...maxSec
                )
            }
            .padding(.horizontal, 20)

            Text("Selected: \(formatDuration(seconds: min(max(totalSeconds, minSeconds), maxSeconds)))")
                .font(.barlowBold(15))
                .foregroundColor(Color(argb: theme.colors.primary))
                .padding(.bottom, 14)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        .background(Color(argb: theme.colors.background).ignoresSafeArea())
        .onChange(of: minutes) { newMinutes in
            if !usesHours {
                let newMax = maxSecondPart(for: newMinutes)
                if seconds > newMax {
                    seconds = newMax
                }
            }
        }
        .onChange(of: totalSeconds) { newTotal in
            if field == .round, Int(secondsInput) != newTotal {
                secondsInput = String(newTotal)
            }
        }
        .presentationDetents([.medium])
        .presentationDragIndicator(.visible)
    }

    private func wheelColumn(
        label: String,
        accessibilityTitle: String,
        selection: Binding<Int>,
        values: ClosedRange<Int>
    ) -> some View {
        VStack(spacing: 2) {
            Picker(accessibilityTitle, selection: selection) {
                ForEach(values, id: \.self) { value in
                    Text(String(format: "%02d", value)).tag(value)
                }
            }
            .pickerStyle(.wheel)
            .frame(height: 160)
            .clipped()
            Text(label)
                .font(.barlowBold(11))
                .tracking(1.4)
                .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
        }
        .frame(maxWidth: .infinity)
    }
}
