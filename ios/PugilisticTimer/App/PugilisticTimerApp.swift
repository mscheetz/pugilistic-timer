import SwiftUI

@main
struct PugilisticTimerApp: App {
    @StateObject private var store = TimerStore()

    var body: some Scene {
        WindowGroup {
            RootView()
                .environmentObject(store)
        }
    }
}
