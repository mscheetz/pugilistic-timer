import Combine
import Foundation
import SwiftUI

/// Process-wide owner of settings, the active workout, the 50 ms display
/// ticker, audio session keep-alive, and completion notifications. All calls
/// happen on the main thread.
final class TimerStore: ObservableObject {
    @Published private(set) var settings: AppSettings
    @Published private(set) var savedConfigs: [SavedTimerConfig]
    @Published private(set) var snapshot: TimerSnapshot

    private let settingsStore: SettingsStore
    private let audio: AudioController
    private let notifications: NotificationController
    private let timer: WorkoutTimer

    private var ticker: Timer?
    private var backgroundAudioActive = false

    init(
        settingsStore: SettingsStore = SettingsStore(),
        audio: AudioController = AudioController(),
        notifications: NotificationController = NotificationController()
    ) {
        self.settingsStore = settingsStore
        self.audio = audio
        self.notifications = notifications

        let loaded = settingsStore.load()
        self.settings = loaded
        self.savedConfigs = settingsStore.loadSavedConfigs()
        audio.soundEnabled = loaded.soundEnabled
        audio.vibrationEnabled = loaded.vibrationEnabled

        let engine = WorkoutTimer(
            initialConfig: loaded.toConfig(),
            onCue: { [weak audio] cue in
                guard let audio else { return }
                switch cue {
                case .bell(let strikes):
                    audio.playBell(strikes: strikes)
                case .clapper(let strikes):
                    audio.playClapper(strikes: strikes)
                case .silence:
                    audio.silence()
                }
            }
        )
        self.timer = engine
        self.snapshot = engine.snapshot
    }

    deinit {
        ticker?.invalidate()
    }

    // MARK: - Workout actions

    func startWorkout() {
        notifications.requestAuthorizationIfNeeded()
        audio.silence()
        timer.start(config: settings.toConfig(), now: nowMillis())
        publish()
    }

    func pauseWorkout() {
        guard timer.snapshot.isRunning else { return }
        timer.pause(now: nowMillis())
        publish()
    }

    func resumeWorkout() {
        guard timer.snapshot.isActive, timer.snapshot.isPaused else { return }
        timer.resume(now: nowMillis())
        publish()
    }

    func endWorkout() {
        timer.reset()
        publish()
    }

    func skipRest() {
        guard timer.snapshot.phase == .rest else { return }
        timer.skipRest(now: nowMillis())
        publish()
    }

    func startNow() {
        guard timer.snapshot.phase == .countdown else { return }
        timer.startNow(now: nowMillis())
        publish()
    }

    func oneMoreRound() {
        guard timer.snapshot.phase == .finished else { return }
        audio.silence()
        timer.oneMoreRound(now: nowMillis())
        publish()
    }

    func togglePause() {
        if snapshot.isPaused {
            resumeWorkout()
        } else {
            pauseWorkout()
        }
    }

    // MARK: - Settings actions

    func selectRoundPreset(_ seconds: Int) {
        updateSettings { $0.roundSeconds = seconds }
    }

    func adjustRound(_ deltaSeconds: Int) {
        updateSettings { $0.roundSeconds += deltaSeconds }
    }

    func adjustWarning(_ deltaSeconds: Int) {
        updateSettings { $0.warningSeconds += deltaSeconds }
    }

    func adjustCountdown(_ deltaSeconds: Int) {
        updateSettings { $0.countdownSeconds += deltaSeconds }
    }

    func adjustRounds(_ delta: Int) {
        updateSettings { $0.rounds += delta }
    }

    func adjustBreak(_ deltaSeconds: Int) {
        updateSettings { $0.breakSeconds += deltaSeconds }
    }

    func selectTheme(_ mode: ThemeMode) {
        updateSettings { $0.themeMode = mode }
    }

    func selectAccentColor(_ argb: ARGB) {
        updateSettings { $0.accentColor = argb }
    }

    func setSoundsEnabled(_ enabled: Bool) {
        updateSettings { $0.soundEnabled = enabled }
    }

    func setVibrationEnabled(_ enabled: Bool) {
        updateSettings { $0.vibrationEnabled = enabled }
    }

    func setSkipRest(_ enabled: Bool) {
        updateSettings { $0.skipRest = enabled }
    }

    func selectWarningMode(_ mode: WarningMode) {
        updateSettings { $0.warningMode = mode }
    }

    func setAdvancedSettingsEnabled(_ enabled: Bool) {
        updateSettings { $0.advancedSettingsEnabled = enabled }
    }

    func resetDefaults() {
        updateSettings { current in
            var next = AppSettings.defaults
            next.themeMode = current.themeMode
            next.accentColor = current.accentColor
            next.advancedSettingsEnabled = current.advancedSettingsEnabled
            return next
        }
    }

    // MARK: - Saved timer configurations

    func saveCurrentConfig(named rawName: String) {
        let name = rawName.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !name.isEmpty else { return }

        let existing = savedConfigs.first { $0.name.caseInsensitiveCompare(name) == .orderedSame }
        let saved = SavedTimerConfig.from(
            settings: settings,
            name: name,
            id: existing?.id ?? UUID().uuidString
        )
        var updated = savedConfigs
        if let existing, let index = updated.firstIndex(where: { $0.id == existing.id }) {
            updated[index] = saved
        } else {
            updated.append(saved)
        }
        persistSavedConfigs(updated)
    }

    func applySavedConfig(_ id: String) {
        guard let config = savedConfigs.first(where: { $0.id == id }) else { return }
        updateSettings { config.applying(to: $0) }
    }

    func deleteSavedConfig(_ id: String) {
        let updated = savedConfigs.filter { $0.id != id }
        guard updated.count != savedConfigs.count else { return }
        persistSavedConfigs(updated)
    }

    private func persistSavedConfigs(_ configs: [SavedTimerConfig]) {
        savedConfigs = configs
        settingsStore.saveSavedConfigs(configs)
    }

    private func updateSettings(_ transform: (AppSettings) -> AppSettings) {
        let current = settings
        let updated = transform(current).normalized()
        guard updated != current else { return }

        settings = updated
        audio.soundEnabled = updated.soundEnabled
        audio.vibrationEnabled = updated.vibrationEnabled
        if timer.snapshot.phase == .idle {
            timer.updateIdleConfig(updated.toConfig())
            snapshot = timer.snapshot
        }
        settingsStore.save(updated)
    }

    // MARK: - Lifecycle

    func handleScenePhase(_ phase: ScenePhase) {
        guard phase == .active else { return }
        let current = timer.snapshot
        guard current.isRunning else { return }
        timer.tick(now: nowMillis())
        publish()
    }

    // MARK: - Ticker and runtime state

    private func nowMillis() -> Int64 {
        Int64(ProcessInfo.processInfo.systemUptime * 1000.0)
    }

    private func startTicker() {
        guard ticker == nil else { return }
        let newTicker = Timer(timeInterval: 0.05, repeats: true) { [weak self] _ in
            self?.onTick()
        }
        RunLoop.main.add(newTicker, forMode: .common)
        ticker = newTicker
    }

    private func stopTicker() {
        ticker?.invalidate()
        ticker = nil
    }

    private func onTick() {
        timer.tick(now: nowMillis())
        publish()
    }

    private func publish() {
        let previous = snapshot
        let current = timer.snapshot

        if current != snapshot {
            snapshot = current
        }

        let shouldKeepAudioAlive = current.isRunning
        if shouldKeepAudioAlive != backgroundAudioActive {
            backgroundAudioActive = shouldKeepAudioAlive
            audio.setBackgroundKeepAlive(shouldKeepAudioAlive)
        }

        if current.isRunning {
            startTicker()
        } else if ticker != nil {
            stopTicker()
        }

        if current.phase == .finished && previous.phase != .finished {
            notifications.postWorkoutComplete(rounds: current.round)
        }
    }
}
