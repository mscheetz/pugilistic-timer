import SwiftUI

// MARK: - Phase badge

struct PhaseBadge: View {
    let text: String
    let accent: Color

    var body: some View {
        HStack(spacing: 8) {
            Circle()
                .fill(accent)
                .frame(width: 7, height: 7)
            Text(text)
                .font(.barlowBold(13))
                .tracking(1.8)
                .lineLimit(1)
                .foregroundColor(accent)
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 7)
        .background(Capsule().fill(accent.opacity(0.14)))
        .overlay(Capsule().stroke(accent.opacity(0.25), lineWidth: 1))
    }
}

// MARK: - Round pips

struct RoundPips: View {
    let state: TimerSnapshot
    let accent: Color
    var trackColor: Color? = nil

    @Environment(\.appTheme) private var theme

    private var completed: Int {
        let total = state.totalRounds
        let value: Int
        switch state.phase {
        case .round: value = state.round - 1
        case .rest: value = state.round
        case .finished: value = total
        default: value = 0
        }
        return min(max(value, 0), total)
    }

    private var current: Int {
        state.phase == .round ? state.round : 0
    }

    var body: some View {
        let total = max(state.totalRounds, 0)
        let track = trackColor ?? Color(argb: theme.timer.ringTrack)
        HStack(spacing: 6) {
            ForEach(Array(0..<total), id: \.self) { index in
                let round = index + 1
                let isDone = round <= completed
                let isCurrent = round == current
                Capsule()
                    .fill((isDone || isCurrent) ? accent : track)
                    .frame(width: isCurrent ? 22 : 8, height: 8)
            }
        }
        .accessibilityHidden(true)
    }
}

// MARK: - Ring

struct TimerRingContent: View {
    let diameter: CGFloat
    let timeText: String
    let caption: String
    let fraction: Double
    let accent: Color
    let trackColor: Color
    let textColor: Color
    let captionColor: Color
    let timerFontSize: CGFloat
    let captionFontSize: CGFloat
    let captionTracking: CGFloat
    let strokeWidth: CGFloat
    let glowExtra: CGFloat
    let description: String

    var body: some View {
        ZStack {
            Circle()
                .stroke(trackColor, style: StrokeStyle(lineWidth: strokeWidth, lineCap: .round))

            if fraction > 0 {
                let clamped = CGFloat(min(max(fraction, 0), 1))
                Circle()
                    .trim(from: 0, to: clamped)
                    .stroke(
                        accent.opacity(0.15),
                        style: StrokeStyle(lineWidth: strokeWidth + glowExtra, lineCap: .round)
                    )
                    .rotationEffect(.degrees(-90))
                Circle()
                    .trim(from: 0, to: clamped)
                    .stroke(accent, style: StrokeStyle(lineWidth: strokeWidth, lineCap: .round))
                    .rotationEffect(.degrees(-90))
            }

            VStack(spacing: 4) {
                Text(timeText)
                    .font(.barlowExtraBold(timerFontSize))
                    .lineLimit(1)
                    .minimumScaleFactor(0.5)
                    .foregroundColor(textColor)
                Text(caption)
                    .font(.barlowBold(captionFontSize))
                    .tracking(captionTracking)
                    .lineLimit(1)
                    .foregroundColor(captionColor)
            }
            .padding(.horizontal, strokeWidth + 10)
        }
        .frame(width: diameter, height: diameter)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(Text(description))
    }
}

// MARK: - Buttons

struct PrimaryActionButton: View {
    let text: String
    let systemImage: String
    var minHeight: CGFloat = 58
    var containerColor: Color? = nil
    var contentColor: Color? = nil
    let action: () -> Void

    @Environment(\.appTheme) private var theme

    var body: some View {
        Button(action: action) {
            HStack(spacing: 10) {
                Image(systemName: systemImage)
                    .font(.system(size: 18, weight: .bold))
                    .accessibilityHidden(true)
                Text(text)
                    .font(.barlowBold(16))
                    .tracking(1.6)
                    .lineLimit(1)
            }
            .foregroundColor(contentColor ?? Color(argb: theme.colors.onPrimary))
            .frame(maxWidth: .infinity, minHeight: minHeight)
            .padding(.horizontal, 20)
            .background(
                RoundedRectangle(cornerRadius: 18, style: .continuous)
                    .fill(containerColor ?? Color(argb: theme.colors.primary))
            )
            .contentShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
        }
        .buttonStyle(.plain)
    }
}

struct OutlinedActionButton: View {
    let text: String
    let systemImage: String
    var minHeight: CGFloat = 58
    var foregroundColor: Color? = nil
    var fillColor: Color? = nil
    var borderColor: Color? = nil
    var horizontalPadding: CGFloat = 18
    var fullWidth: Bool = false
    let action: () -> Void

    @Environment(\.appTheme) private var theme

    private var resolvedForeground: Color {
        foregroundColor ?? Color(argb: theme.colors.onSurface)
    }

    var body: some View {
        Button(action: action) {
            HStack(spacing: 7) {
                Image(systemName: systemImage)
                    .font(.system(size: 16, weight: .bold))
                    .accessibilityHidden(true)
                Text(text)
                    .font(.barlowBold(16))
                    .tracking(1.4)
                    .lineLimit(1)
            }
            .foregroundColor(resolvedForeground)
            .padding(.horizontal, horizontalPadding)
            .frame(maxWidth: fullWidth ? CGFloat.infinity : nil, minHeight: minHeight)
            .background(
                RoundedRectangle(cornerRadius: 18, style: .continuous)
                    .fill(fillColor ?? Color(argb: theme.colors.surfaceHigh).opacity(0.6))
            )
            .overlay(
                RoundedRectangle(cornerRadius: 18, style: .continuous)
                    .stroke(borderColor ?? Color(argb: theme.colors.outlineVariant), lineWidth: 1)
            )
            .contentShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
        }
        .buttonStyle(.plain)
    }
}
