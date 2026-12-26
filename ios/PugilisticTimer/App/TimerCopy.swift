import Foundation

// Copy helpers mirroring the Android TimerHero strings so both platforms
// describe phases, warnings, and accessibility labels identically.

func phaseBadgeText(for state: TimerSnapshot) -> String {
    switch state.phase {
    case .idle:
        return ""
    case .countdown:
        return state.isPaused ? "PAUSED" : "GET READY"
    case .round:
        return state.isPaused ? "PAUSED" : "ROUND \(state.round) OF \(state.totalRounds)"
    case .rest:
        return state.isPaused ? "PAUSED" : "REST"
    case .finished:
        return "WORKOUT COMPLETE"
    }
}

func timerCaption(for state: TimerSnapshot) -> String {
    if state.isActive && state.isPaused { return "PAUSED" }
    switch state.phase {
    case .idle: return "ROUND LENGTH"
    case .countdown: return "STARTING IN"
    case .round: return "REMAINING"
    case .rest: return "REST"
    case .finished: return "TIME"
    }
}

func statusLine(settings: AppSettings, state: TimerSnapshot) -> String {
    switch state.phase {
    case .idle:
        return idleSummary(settings)
    case .countdown:
        if state.isPaused {
            return "Countdown paused at \(formatRemaining(millis: state.remainingMillis))"
        }
        return "First round starts at the bell"
    case .round:
        if state.isPaused {
            return "Round \(state.round) of \(state.totalRounds) paused"
        }
        return roundStatus(state)
    case .rest:
        if state.isPaused {
            return "Rest paused · Round \(state.round + 1) of \(state.totalRounds) is next"
        }
        return "Next: Round \(state.round + 1) of \(state.totalRounds)"
    case .finished:
        if state.totalRounds == 1 {
            return "1 round in the books. Nice work."
        }
        return "\(state.totalRounds) rounds in the books. Nice work."
    }
}

private func idleSummary(_ settings: AppSettings) -> String {
    let roundsLabel = settings.rounds == 1 ? "1 round" : "\(settings.rounds) rounds"
    let restLabel: String
    if settings.skipRest {
        restLabel = "rest skipped"
    } else if settings.breakSeconds == 0 {
        restLabel = "no rest"
    } else {
        restLabel = "\(formatDuration(seconds: settings.breakSeconds)) rest"
    }
    let countdownLabel = settings.countdownSeconds == 0
        ? "no countdown"
        : "\(formatDuration(seconds: settings.countdownSeconds)) countdown"
    return "\(roundsLabel) · \(restLabel) · \(countdownLabel)"
}

private func roundStatus(_ state: TimerSnapshot) -> String {
    let warningMillis = Int64(state.config.warningSeconds) * 1000
    let isFinalRound = state.round >= state.totalRounds
    if warningMillis <= 0 {
        return isFinalRound ? "Final round · ends with five bells" : "Round ends at the bell"
    }
    if state.config.warningMode == .interval {
        let elapsed = max(state.phaseDurationMillis - state.remainingMillis, 0)
        let untilNextClapper = warningMillis - (elapsed % warningMillis)
        if untilNextClapper >= state.remainingMillis {
            return isFinalRound ? "Final seconds · finish strong" : "Final seconds · hold your form"
        }
        return "Clapper in \(formatRemaining(millis: untilNextClapper))"
    }
    let untilClapper = state.remainingMillis - warningMillis
    if untilClapper > 0 {
        return "Clapper in \(formatRemaining(millis: untilClapper))"
    }
    return isFinalRound ? "Final seconds · finish strong" : "Final seconds · hold your form"
}

func timerDescription(settings: AppSettings, state: TimerSnapshot, timeText: String) -> String {
    let pausedSuffix = (state.isActive && state.isPaused) ? " Paused." : ""
    switch state.phase {
    case .idle:
        let roundsLabel = settings.rounds == 1 ? "1 round" : "\(settings.rounds) rounds"
        let restLabel: String
        if settings.skipRest {
            restLabel = "rest skipped"
        } else if settings.breakSeconds == 0 {
            restLabel = "no rest"
        } else {
            restLabel = "\(formatDuration(seconds: settings.breakSeconds)) rest"
        }
        return "Round length \(timeText). \(roundsLabel), \(restLabel), \(formatDuration(seconds: settings.countdownSeconds)) countdown."
    case .countdown:
        return "Get ready. \(timeText) until Round 1.\(pausedSuffix)"
    case .round:
        return "Round \(state.round) of \(state.totalRounds). \(timeText) remaining.\(pausedSuffix)"
    case .rest:
        return "Rest. \(timeText) until Round \(state.round + 1) of \(state.totalRounds).\(pausedSuffix)"
    case .finished:
        return "Workout complete. \(state.totalRounds) rounds finished."
    }
}
