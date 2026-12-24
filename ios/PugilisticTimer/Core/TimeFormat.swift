import Foundation

/// Formats an exact number of seconds as `M:SS` (or `H:MM:SS` past an hour).
public func formatDuration(totalSeconds: Int64) -> String {
    let safeSeconds = max(0, totalSeconds)
    let hours = safeSeconds / 3600
    let minutes = (safeSeconds % 3600) / 60
    let seconds = safeSeconds % 60
    if hours > 0 {
        return String(format: "%d:%02d:%02d", Int(hours), Int(minutes), Int(seconds))
    }
    return String(format: "%d:%02d", Int(minutes), Int(seconds))
}

/// Formats a configured duration given in whole seconds.
public func formatDuration(seconds: Int) -> String {
    formatDuration(totalSeconds: Int64(seconds))
}

/// Formats a countdown. Partial seconds round up, so a timer never displays
/// 0:00 while any time remains and starts at the full configured duration.
public func formatRemaining(millis: Int64) -> String {
    let safeMillis = max(0, millis)
    let totalSeconds = (safeMillis + 999) / 1000
    return formatDuration(totalSeconds: totalSeconds)
}
