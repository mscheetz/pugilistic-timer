import SwiftUI

/// Distraction-free timer view shown while a workout is active. Fills the
/// screen with the chosen accent colour, adapts to portrait or landscape, and
/// keeps Pause/Resume, End, and Restore size controls visible at all times.
struct FullscreenTimerView: View {
    @EnvironmentObject private var store: TimerStore
    @Environment(\.appTheme) private var theme

    let onRequestEnd: () -> Void
    let onRestore: () -> Void

    private var state: TimerSnapshot { store.snapshot }
    private var settings: AppSettings { store.settings }
    private var primaryColor: Color { Color(argb: theme.colors.primary) }
    private var foregroundColor: Color { Color(argb: theme.colors.onPrimary) }

    var body: some View {
        GeometryReader { proxy in
            let isLandscape = proxy.size.width > proxy.size.height
            ZStack {
                background.ignoresSafeArea()
                if isLandscape {
                    landscapeContent
                        .frame(maxWidth: 1100, maxHeight: .infinity)
                        .padding(.horizontal, 16)
                        .padding(.vertical, 10)
                } else {
                    portraitContent
                        .frame(maxWidth: 560, maxHeight: .infinity)
                        .padding(.horizontal, 16)
                        .padding(.vertical, 10)
                }
            }
            .frame(width: proxy.size.width, height: proxy.size.height)
        }
    }

    // MARK: - Background

    private var background: some View {
        let primary = theme.colors.primary
        let isDarkBackground = AccentColors.relativeLuminance(primary) < 0.5
        let topFraction = isDarkBackground ? 0.06 : 0.05
        let top = AccentColors.blend(primary, AccentColors.whiteARGB, fraction: topFraction)
        let bottom = AccentColors.blend(primary, AccentColors.blackARGB, fraction: 0.08)
        return LinearGradient(
            colors: [
                Color(argb: top),
                Color(argb: primary),
                Color(argb: bottom),
            ],
            startPoint: .top,
            endPoint: .bottom
        )
    }

    // MARK: - Portrait

    private var portraitContent: some View {
        let foreground = foregroundColor
        return VStack(spacing: 0) {
            topRow(foreground: foreground)

            Spacer().frame(height: 6)

            GeometryReader { ringProxy in
                let width = ringProxy.size.width
                let height = ringProxy.size.height
                let diameter = max(min(min(width, height) - 12, 520), 160)
                fullscreenRing(diameter: diameter, foreground: foreground)
                    .frame(width: width, height: height)
            }

            if state.totalRounds <= 10 {
                Spacer().frame(height: 8)
                RoundPips(
                    state: state,
                    accent: foreground,
                    trackColor: foreground.opacity(0.24)
                )
            }

            Spacer().frame(height: 10)

            Text(statusLine(settings: settings, state: state))
                .font(.system(size: 16))
                .foregroundColor(foreground.opacity(0.86))
                .multilineTextAlignment(.center)
                .padding(.horizontal, 4)

            Spacer().frame(height: 14)

            controls(foreground: foreground, background: primaryColor, minHeight: 62)
        }
    }

    // MARK: - Landscape

    private var landscapeContent: some View {
        let foreground = foregroundColor
        return HStack(spacing: 20) {
            GeometryReader { ringProxy in
                let width = ringProxy.size.width
                let height = ringProxy.size.height
                let diameter = max(min(min(width, height) - 12, 520), 160)
                fullscreenRing(diameter: diameter, foreground: foreground)
                    .frame(width: width, height: height)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)

            VStack(alignment: .leading, spacing: 0) {
                VStack(alignment: .leading, spacing: 12) {
                    topRow(foreground: foreground)
                    if state.totalRounds <= 10 {
                        RoundPips(
                            state: state,
                            accent: foreground,
                            trackColor: foreground.opacity(0.24)
                        )
                    }
                    Text(statusLine(settings: settings, state: state))
                        .font(.system(size: 14))
                        .foregroundColor(foreground.opacity(0.86))
                        .multilineTextAlignment(.leading)
                }

                Spacer(minLength: 8)

                controls(foreground: foreground, background: primaryColor, minHeight: 62)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        }
    }

    // MARK: - Shared pieces

    private func topRow(foreground: Color) -> some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: 10) {
                PhaseBadge(text: phaseBadgeText(for: state), accent: foreground)
                Spacer(minLength: 8)
                restoreButton(foreground: foreground)
            }
            VStack(alignment: .leading, spacing: 8) {
                PhaseBadge(text: phaseBadgeText(for: state), accent: foreground)
                restoreButton(foreground: foreground)
            }
        }
    }

    private func restoreButton(foreground: Color) -> some View {
        Button(action: onRestore) {
            HStack(spacing: 6) {
                Image(systemName: "arrow.down.right.and.arrow.up.left")
                    .font(.system(size: 14, weight: .bold))
                    .accessibilityHidden(true)
                Text("RESTORE SIZE")
                    .font(.barlowBold(13))
                    .tracking(1.3)
                    .lineLimit(1)
            }
            .foregroundColor(foreground)
            .padding(.horizontal, 14)
            .padding(.vertical, 9)
            .background(Capsule().fill(foreground.opacity(0.14)))
            .overlay(Capsule().stroke(foreground.opacity(0.32), lineWidth: 1))
            .contentShape(Capsule())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(Text("Restore timer size"))
    }

    private func fullscreenRing(diameter: CGFloat, foreground: Color) -> some View {
        let timeText = formatRemaining(millis: state.remainingMillis)
        let caption = timerCaption(for: state)
        let description = timerDescription(settings: settings, state: state, timeText: timeText)
        let count = CGFloat(max(timeText.count, 1))
        let baseMax: CGFloat = timeText.count >= 5 ? 86 : 98
        let scaledMax = baseMax * diameter / 296
        let cap: CGFloat = timeText.count >= 5 ? 132 : 150
        let fitted = diameter * 0.70 / (0.47 * count)
        let timerSize = max(28, min(scaledMax, min(cap, fitted)))
        let stroke = min(max(diameter * 0.042, 11), 19)

        return TimerRingContent(
            diameter: diameter,
            timeText: timeText,
            caption: caption,
            fraction: state.remainingFraction,
            accent: foreground,
            trackColor: foreground.opacity(0.22),
            textColor: foreground,
            captionColor: foreground.opacity(0.80),
            timerFontSize: timerSize,
            captionFontSize: 16,
            captionTracking: 2.4,
            strokeWidth: stroke,
            glowExtra: stroke * 0.8,
            description: description
        )
    }

    private func controls(foreground: Color, background: Color, minHeight: CGFloat) -> some View {
        VStack(spacing: 8) {
            HStack(spacing: 12) {
                PrimaryActionButton(
                    text: state.isPaused ? "RESUME" : "PAUSE",
                    systemImage: state.isPaused ? "play.fill" : "pause.fill",
                    minHeight: minHeight,
                    containerColor: foreground,
                    contentColor: background,
                    action: { store.togglePause() }
                )
                .frame(maxWidth: .infinity)

                OutlinedActionButton(
                    text: "END",
                    systemImage: "stop.fill",
                    minHeight: minHeight,
                    foregroundColor: foreground,
                    fillColor: foreground.opacity(0.12),
                    borderColor: foreground.opacity(0.42),
                    horizontalPadding: 20,
                    action: onRequestEnd
                )
            }
            if state.phase == .rest {
                Button(action: { store.skipRest() }) {
                    Text("SKIP REST")
                        .font(.barlowBold(16))
                        .tracking(1.4)
                        .foregroundColor(foreground)
                        .frame(maxWidth: .infinity, minHeight: 48)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            } else if state.phase == .countdown {
                Button(action: { store.startNow() }) {
                    Text("START NOW")
                        .font(.barlowBold(16))
                        .tracking(1.4)
                        .foregroundColor(foreground)
                        .frame(maxWidth: .infinity, minHeight: 48)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
        }
    }
}
