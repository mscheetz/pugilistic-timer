import Foundation
import SwiftUI

/// Card that lists saved timer configurations and lets the user save/load/delete them.
struct SavedConfigsView: View {
    @EnvironmentObject private var store: TimerStore
    @Environment(\.appTheme) private var theme

    @State private var showSaveDialog = false
    @State private var draftName = ""
    @State private var confirmAction: ConfirmAction?

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            header

            if store.savedConfigs.isEmpty {
                Text("Save your current setup to reuse it later.")
                    .font(.system(size: 12))
                    .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
                    .padding(.top, 12)
            } else {
                ForEach(Array(store.savedConfigs.enumerated()), id: \.element.id) { index, config in
                    if index > 0 {
                        settingsDivider
                    } else {
                        Spacer().frame(height: 6)
                    }
                    configRow(config)
                }
            }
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
        .alert("Save timer configuration", isPresented: $showSaveDialog) {
            TextField("Configuration name", text: $draftName)
            Button("Cancel", role: .cancel) {
                draftName = ""
            }
            Button("Save") {
                let trimmed = draftName.trimmingCharacters(in: .whitespacesAndNewlines)
                let duplicate = store.savedConfigs.contains {
                    $0.name.caseInsensitiveCompare(trimmed) == .orderedSame
                }
                if duplicate {
                    draftName = ""
                    DispatchQueue.main.async {
                        confirmAction = .overwrite(trimmed)
                    }
                } else {
                    store.saveCurrentConfig(named: trimmed)
                    draftName = ""
                }
            }
            .disabled(draftName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
        } message: {
            Text("Name this round setup so you can load it again.")
        }
    }

    // MARK: - Header

    private var header: some View {
        HStack(alignment: .center) {
            VStack(alignment: .leading, spacing: 2) {
                Text("SAVED TIMERS")
                    .font(.barlowSemiBold(13))
                    .tracking(1.8)
                    .foregroundColor(Color(argb: theme.colors.primary))
                Text("Your configurations")
                    .font(.barlowBold(22))
                    .foregroundColor(Color(argb: theme.colors.onSurface))
            }
            Spacer(minLength: 8)
            Button(action: {
                draftName = ""
                showSaveDialog = true
            }) {
                HStack(spacing: 5) {
                    Image(systemName: "square.and.arrow.down")
                        .font(.system(size: 14, weight: .bold))
                        .accessibilityHidden(true)
                    Text("SAVE")
                        .font(.barlowBold(13))
                        .tracking(1.2)
                }
                .foregroundColor(Color(argb: theme.colors.primary))
                .padding(.horizontal, 10)
                .padding(.vertical, 8)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(Text("Save current timer configuration"))
        }
        .alert(item: $confirmAction) { action in
            switch action {
            case .delete(let config):
                return Alert(
                    title: Text("Delete saved timer?"),
                    message: Text("Delete \"\(config.name)\"? This can't be undone."),
                    primaryButton: .destructive(Text("Delete")) {
                        store.deleteSavedConfig(config.id)
                    },
                    secondaryButton: .cancel(Text("Cancel"))
                )
            case .overwrite(let name):
                return Alert(
                    title: Text("Overwrite saved timer?"),
                    message: Text("A saved timer named \"\(name)\" already exists. Replace it with the current setup?"),
                    primaryButton: .destructive(Text("Overwrite")) {
                        store.saveCurrentConfig(named: name)
                    },
                    secondaryButton: .cancel(Text("Cancel"))
                )
            }
        }
    }

    private var settingsDivider: some View {
        Rectangle()
            .fill(Color(argb: theme.colors.outlineVariant).opacity(0.5))
            .frame(height: 1)
            .padding(.vertical, 2)
    }

    // MARK: - Rows

    private func configRow(_ config: SavedTimerConfig) -> some View {
        HStack(spacing: 12) {
            Circle()
                .fill(Color(argb: config.accentColor))
                .frame(width: 22, height: 22)
                .overlay(
                    Circle()
                        .stroke(Color(argb: theme.colors.outlineVariant).opacity(0.6), lineWidth: 1)
                )
                .accessibilityHidden(true)

            Button(action: { store.applySavedConfig(config.id) }) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(config.name)
                        .font(.barlowSemiBold(19))
                        .foregroundColor(Color(argb: theme.colors.onSurface))
                        .lineLimit(1)
                    Text(configSummary(config))
                        .font(.system(size: 12))
                        .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
                        .lineLimit(2)
                        .multilineTextAlignment(.leading)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.vertical, 8)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(Text("Load \(config.name)"))

            Button(action: { confirmAction = .delete(config) }) {
                Image(systemName: "trash")
                    .font(.system(size: 16, weight: .medium))
                    .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
                    .frame(width: 44, height: 44)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(Text("Delete \(config.name)"))
        }
    }

    private func configSummary(_ config: SavedTimerConfig) -> String {
        let roundsLabel = config.rounds == 1 ? "1 round" : "\(config.rounds) rounds"
        let restLabel = config.skipRest
            ? "rest skipped"
            : "\(formatDuration(seconds: config.breakSeconds)) rest"
        var parts = [
            formatDuration(seconds: config.roundSeconds),
            roundsLabel,
            restLabel,
            config.warningMode == .interval
                ? "\(config.warningSeconds)s interval"
                : "\(config.warningSeconds)s backoff",
            "\(formatDuration(seconds: config.countdownSeconds)) start",
            AccentColors.displayName(config.accentColor),
        ]
        if !config.soundEnabled { parts.append("Sound off") }
        if config.vibrationEnabled { parts.append("Vibration on") }
        return parts.joined(separator: " · ")
    }
}

private enum ConfirmAction: Identifiable {
    case delete(SavedTimerConfig)
    case overwrite(String)

    var id: String {
        switch self {
        case .delete(let config): return "delete-\(config.id)"
        case .overwrite(let name): return "overwrite-\(name)"
        }
    }
}
