import AVFoundation
import Foundation
import UIKit

/// Main-thread audio service for the workout cues and background keep-alive.
///
/// The session uses `.playback` with `.mixWithOthers` and never requests
/// exclusive audio, so music or podcasts keep playing while bells and clappers
/// layer on top. Between cues a looping silent player keeps the app alive in
/// the background under the `audio` background mode.
final class AudioController {
    /// Controlled by TimerStore from persisted settings.
    var soundEnabled = true
    var vibrationEnabled = false

    private let bellGap: TimeInterval = 0.42
    private let clapperGap: TimeInterval = 0.125

    private let bellData: Data?
    private let clapperData: Data?
    private let silenceData: Data?

    private var activePlayers: [AVAudioPlayer] = []
    private var pendingStrikes: [DispatchWorkItem] = []
    private var pendingVibrations: [DispatchWorkItem] = []
    private var silencePlayer: AVAudioPlayer?
    private var isSessionActive = false
    private var keepAliveWanted = false
    private var deactivationWorkItem: DispatchWorkItem?
    private var interruptionObserver: NSObjectProtocol?

    init(bundle: Bundle = .main) {
        bellData = AudioController.loadData(named: "bell", ext: "wav", bundle: bundle)
        clapperData = AudioController.loadData(named: "clapper", ext: "wav", bundle: bundle)
        silenceData = AudioController.loadData(named: "silence", ext: "wav", bundle: bundle)

        interruptionObserver = NotificationCenter.default.addObserver(
            forName: AVAudioSession.interruptionNotification,
            object: AVAudioSession.sharedInstance(),
            queue: .main
        ) { [weak self] notification in
            self?.handleInterruption(notification)
        }
    }

    deinit {
        if let interruptionObserver {
            NotificationCenter.default.removeObserver(interruptionObserver)
        }
    }

    private static func loadData(named name: String, ext: String, bundle: Bundle) -> Data? {
        guard let url = bundle.url(forResource: name, withExtension: ext) else { return nil }
        return try? Data(contentsOf: url)
    }

    // MARK: - Background keep-alive

    /// Keeps the process alive in the background while the timer is running.
    func setBackgroundKeepAlive(_ enabled: Bool) {
        keepAliveWanted = enabled
        if enabled {
            deactivationWorkItem?.cancel()
            deactivationWorkItem = nil
            activateSessionIfNeeded()
            startSilenceLoopIfNeeded()
        } else {
            silencePlayer?.stop()
            silencePlayer = nil
            scheduleSessionDeactivation()
        }
    }

    private func activateSessionIfNeeded() {
        guard !isSessionActive else { return }
        let session = AVAudioSession.sharedInstance()
        do {
            try session.setCategory(.playback, mode: .default, options: [.mixWithOthers])
            try session.setActive(true)
            isSessionActive = true
        } catch {
            isSessionActive = false
        }
    }

    private func startSilenceLoopIfNeeded() {
        guard keepAliveWanted else { return }
        if let silencePlayer, silencePlayer.isPlaying { return }
        guard let silenceData else { return }
        do {
            let player = try AVAudioPlayer(data: silenceData)
            player.numberOfLoops = -1
            // The file itself is silent; a tiny volume avoids any audible click
            // while keeping the audio session running in the background.
            player.volume = 0.01
            player.prepareToPlay()
            player.play()
            silencePlayer = player
        } catch {
            silencePlayer = nil
        }
    }

    private func scheduleSessionDeactivation() {
        deactivationWorkItem?.cancel()
        let work = DispatchWorkItem { [weak self] in
            guard let self else { return }
            guard !self.keepAliveWanted, self.pendingStrikes.isEmpty else { return }
            self.silencePlayer?.stop()
            self.silencePlayer = nil
            if self.isSessionActive {
                try? AVAudioSession.sharedInstance().setActive(
                    false,
                    options: [.notifyOthersOnDeactivation]
                )
                self.isSessionActive = false
            }
        }
        deactivationWorkItem = work
        // Long enough for the final five-bell tail (4 * 420 ms + ring tail).
        DispatchQueue.main.asyncAfter(deadline: .now() + 4.0, execute: work)
    }

    private func handleInterruption(_ notification: Notification) {
        guard let userInfo = notification.userInfo,
              let rawType = userInfo[AVAudioSessionInterruptionTypeKey] as? UInt,
              let type = AVAudioSession.InterruptionType(rawValue: rawType) else {
            return
        }
        switch type {
        case .began:
            isSessionActive = false
            silencePlayer?.stop()
            silencePlayer = nil
        case .ended:
            if keepAliveWanted {
                activateSessionIfNeeded()
                startSilenceLoopIfNeeded()
            }
        @unknown default:
            break
        }
    }

    // MARK: - Cues

    func playBell(strikes: Int) {
        if soundEnabled {
            playSequence(strikes: strikes, gap: bellGap, data: bellData, volume: 1.0)
        }
        if vibrationEnabled {
            vibrateSequence(
                strikes: strikes,
                gap: bellGap,
                style: strikes >= 3 ? .heavy : .medium
            )
        }
    }

    func playClapper(strikes: Int) {
        if soundEnabled {
            playSequence(strikes: strikes, gap: clapperGap, data: clapperData, volume: 0.95)
        }
        if vibrationEnabled {
            vibrateSequence(strikes: strikes, gap: clapperGap, style: .light)
        }
    }

    /// Stops ringing sounds, vibration tails, and strikes that have not played yet.
    func silence() {
        pendingStrikes.forEach { $0.cancel() }
        pendingStrikes.removeAll()
        pendingVibrations.forEach { $0.cancel() }
        pendingVibrations.removeAll()
        activePlayers.forEach { $0.stop() }
        activePlayers.removeAll()
    }

    private func vibrate(style: UIImpactFeedbackGenerator.FeedbackStyle) {
        let generator = UIImpactFeedbackGenerator(style: style)
        generator.prepare()
        generator.impactOccurred()
    }

    private func vibrateSequence(
        strikes: Int,
        gap: TimeInterval,
        style: UIImpactFeedbackGenerator.FeedbackStyle
    ) {
        guard strikes > 0 else { return }
        // Like the audio strikes, overlapping sequences layer instead of
        // cancelling each other; start/end/reset cancel via `silence()`.
        for index in 0..<strikes {
            if index == 0 {
                vibrate(style: style)
            } else {
                var work: DispatchWorkItem? = nil
                let item = DispatchWorkItem { [weak self] in
                    guard let self else { return }
                    if let work {
                        self.pendingVibrations.removeAll { $0 === work }
                    }
                    self.vibrate(style: style)
                }
                work = item
                pendingVibrations.append(item)
                DispatchQueue.main.asyncAfter(deadline: .now() + gap * Double(index), execute: item)
            }
        }
    }

    private func playSequence(strikes: Int, gap: TimeInterval, data: Data?, volume: Float) {
        guard strikes > 0, let data else { return }
        // Deliberately do NOT silence existing sequences here: with zero rest
        // the triple bell and the next round's single bell are requested in the
        // same tick and should layer. Reset/end/start send `silence()` instead.
        cancelDeactivationForCue()
        for index in 0..<strikes {
            if index == 0 {
                playStrike(data: data, volume: volume)
            } else {
                var work: DispatchWorkItem? = nil
                let item = DispatchWorkItem { [weak self] in
                    guard let self else { return }
                    if let work {
                        self.pendingStrikes.removeAll { $0 === work }
                    }
                    self.playStrike(data: data, volume: volume)
                }
                work = item
                pendingStrikes.append(item)
                DispatchQueue.main.asyncAfter(deadline: .now() + gap * Double(index), execute: item)
            }
        }
    }

    private func cancelDeactivationForCue() {
        deactivationWorkItem?.cancel()
        deactivationWorkItem = nil
        activateSessionIfNeeded()
    }

    private func playStrike(data: Data, volume: Float) {
        activePlayers.removeAll { !$0.isPlaying }
        guard let player = try? AVAudioPlayer(data: data) else { return }
        player.volume = volume
        player.prepareToPlay()
        if player.play() {
            activePlayers.append(player)
        }
    }
}
