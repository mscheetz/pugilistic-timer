import Foundation
import UserNotifications

/// Local notifications only. Permission is requested once per process on the
/// first Start tap; if denied, the timer and audio cues still work normally.
final class NotificationController {
    private var hasRequestedAuthorization = false

    func requestAuthorizationIfNeeded() {
        guard !hasRequestedAuthorization else { return }
        hasRequestedAuthorization = true
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert]) { _, _ in }
    }

    /// Silent completion notification, matching the Android completion notice.
    func postWorkoutComplete(rounds: Int) {
        let content = UNMutableNotificationContent()
        content.title = "Workout complete"
        content.body = rounds == 1
            ? "1 round complete. Nice work."
            : "\(rounds) rounds complete. Nice work."
        // No sound is set: the bells already signalled the finish.
        let trigger = UNTimeIntervalNotificationTrigger(timeInterval: 0.2, repeats: false)
        let request = UNNotificationRequest(
            identifier: "workout-complete-\(UUID().uuidString)",
            content: content,
            trigger: trigger
        )
        UNUserNotificationCenter.current().add(request, withCompletionHandler: nil)
    }
}
