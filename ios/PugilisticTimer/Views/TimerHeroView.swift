import SwiftUI

/// The centerpiece card: phase badge, circular countdown, round pips, a short
/// coaching line, and the primary action(s) for the current phase. While a
/// workout is active, an expand button offers the distraction-free full screen.
struct TimerHeroView: View {
    @EnvironmentObject private var store: TimerStore
    @Environment(\.appTheme) private var theme

    let onRequestEnd: () -> Void
    let onEnterFullscreen: () -> Void
    let onEditRoundTime: () -> Void

    var body: some View {
        let state = store.snapshot
        let settings = store.settings
        let accent = theme.phaseAccent(for: state)
        let isIdle = state.phase == .idle
        let isFinished = state.phase == .finished
        let isActive = state.isActive
        let timeText = isIdle
            ? formatDuration(seconds: settings.roundSeconds)
            : formatRemaining(millis: state.remainingMillis)
        let fraction = (isIdle || isFinished) ? 1.0 : state.remainingFraction
        let badgeText = phaseBadgeText(for: state)
        let caption = timerCaption(for: state)
        let helperText = statusLine(settings: settings, state: state)
        let description = timerDescription(settings: settings, state: state, timeText: timeText)

        VStack(spacing: 0) {
            if !isIdle {
                ZStack {
                    PhaseBadge(text: badgeText, accent: accent)
                    if isActive {
                        HStack {
                            Spacer()
                            Button(action: onEnterFullscreen) {
                                ZStack {
                                    Circle()
                                        .fill(Color(argb: theme.colors.surfaceHigh))
                                    Circle()
                                        .stroke(
                                            Color(argb: theme.colors.outlineVariant).opacity(0.55),
                                            lineWidth: 1
                                        )
                                    Image(systemName: "arrow.up.left.and.arrow.down.right")
                                        .font(.system(size: 15, weight: .semibold))
                                        .foregroundColor(Color(argb: theme.colors.onSurface))
                                }
                                .frame(width: 40, height: 40)
                            }
                            .buttonStyle(.plain)
                            .accessibilityLabel(Text("Enter full screen"))
                        }
                    }
                }
                .frame(minHeight: 40)

                Spacer().frame(height: 16)
            } else {
                Spacer().frame(height: 6)
            }

            GeometryReader { proxy in
                let diameter = min(max(proxy.size.width - 12, 160), 296)
                let timerSize = regularTimerFontSize(timeText: timeText, diameter: diameter)
                let ring = TimerRingContent(
                    diameter: diameter,
                    timeText: timeText,
                    caption: caption,
                    fraction: fraction,
                    accent: accent,
                    trackColor: Color(argb: theme.timer.ringTrack),
                    textColor: Color(argb: theme.colors.onSurface),
                    captionColor: Color(argb: theme.colors.onSurfaceVariant),
                    timerFontSize: timerSize,
                    captionFontSize: 12,
                    captionTracking: 2.2,
                    strokeWidth: 11,
                    glowExtra: 12,
                    description: description
                )
                Group {
                    if isIdle && store.settings.advancedSettingsEnabled {
                        Button(action: onEditRoundTime) { ring }
                            .buttonStyle(.plain)
                            .accessibilityHint(Text("Tap to edit the round time"))
                    } else {
                        ring
                    }
                }
                .frame(width: proxy.size.width, height: proxy.size.height)
            }
            .frame(height: 300)

            if state.phase != .idle && state.totalRounds <= 10 {
                Spacer().frame(height: 16)
                RoundPips(state: state, accent: accent)
            }

            Spacer().frame(height: 14)

            Text(helperText)
                .font(.system(size: 14))
                .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
                .multilineTextAlignment(.center)
                .padding(.horizontal, 4)

            Spacer().frame(height: 20)

            actions
        }
        .padding(.horizontal, 20)
        .padding(.vertical, 22)
        .background(
            RoundedRectangle(cornerRadius: 32, style: .continuous)
                .fill(
                    LinearGradient(
                        colors: [
                            Color(argb: theme.colors.surfaceLow),
                            Color(argb: theme.colors.surfaceContainer),
                        ],
                        startPoint: .top,
                        endPoint: .bottom
                    )
                )
        )
        .overlay(
            RoundedRectangle(cornerRadius: 32, style: .continuous)
                .stroke(Color(argb: theme.colors.outlineVariant).opacity(0.55), lineWidth: 1)
        )
    }

    @ViewBuilder
    private var actions: some View {
        let state = store.snapshot
        if state.phase == .idle {
            PrimaryActionButton(
                text: "START WORKOUT",
                systemImage: "play.fill",
                action: { store.startWorkout() }
            )
        } else if state.phase == .finished {
            VStack(spacing: 8) {
                PrimaryActionButton(
                    text: "GO AGAIN",
                    systemImage: "arrow.clockwise",
                    action: { store.startWorkout() }
                )
                OutlinedActionButton(
                    text: "ONE MORE ROUND",
                    systemImage: "plus",
                    horizontalPadding: 24,
                    fullWidth: true,
                    action: { store.oneMoreRound() }
                )
                Button(action: { store.endWorkout() }) {
                    Text("ADJUST SETTINGS")
                        .font(.barlowBold(16))
                        .tracking(1.4)
                        .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
                        .frame(maxWidth: .infinity, minHeight: 48)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
        } else {
            VStack(spacing: 8) {
                HStack(spacing: 12) {
                    PrimaryActionButton(
                        text: state.isPaused ? "RESUME" : "PAUSE",
                        systemImage: state.isPaused ? "play.fill" : "pause.fill",
                        action: { store.togglePause() }
                    )
                    .frame(maxWidth: .infinity)
                    OutlinedActionButton(
                        text: "END",
                        systemImage: "stop.fill",
                        action: onRequestEnd
                    )
                }
                if state.phase == .rest {
                    Button(action: { store.skipRest() }) {
                        Text("SKIP REST")
                            .font(.barlowBold(16))
                            .tracking(1.4)
                            .foregroundColor(Color(argb: theme.colors.primary))
                            .frame(maxWidth: .infinity, minHeight: 48)
                            .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                } else if state.phase == .countdown {
                    Button(action: { store.startNow() }) {
                        Text("START NOW")
                            .font(.barlowBold(16))
                            .tracking(1.4)
                            .foregroundColor(Color(argb: theme.colors.primary))
                            .frame(maxWidth: .infinity, minHeight: 48)
                            .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                }
            }
        }
    }

    private func regularTimerFontSize(timeText: String, diameter: CGFloat) -> CGFloat {
        let count = CGFloat(max(timeText.count, 1))
        let maxSize: CGFloat = timeText.count >= 5 ? 78 : 88
        let fitted = diameter * 0.72 / (0.47 * count)
        return max(28, min(maxSize, fitted))
    }
}
