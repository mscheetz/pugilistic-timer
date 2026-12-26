import Foundation
import SwiftUI
import UIKit

struct RootView: View {
    @EnvironmentObject private var store: TimerStore
    @Environment(\.colorScheme) private var systemColorScheme
    @Environment(\.scenePhase) private var scenePhase

    @State private var showEndDialog = false
    @State private var showAccentPicker = false
    @State private var fullscreenRequested = false
    @State private var editingTimeField: TimeEditorField?

    private var isFullscreen: Bool {
        fullscreenRequested && store.snapshot.isActive
    }

    private var isDark: Bool {
        switch store.settings.themeMode {
        case .system: return systemColorScheme == .dark
        case .light: return false
        case .dark: return true
        }
    }

    private var preferredScheme: ColorScheme? {
        switch store.settings.themeMode {
        case .system: return nil
        case .light: return .light
        case .dark: return .dark
        }
    }

    private var theme: AppTheme {
        AppTheme(isDark: isDark, accentColor: store.settings.accentColor)
    }

    var body: some View {
        ZStack {
            Color(argb: theme.colors.background)
                .ignoresSafeArea()

            if isFullscreen {
                FullscreenTimerView(
                    onRequestEnd: { showEndDialog = true },
                    onRestore: { fullscreenRequested = false }
                )
            } else {
                regularContent
            }

            if showAccentPicker {
                AccentColorOverlay(
                    currentColor: store.settings.accentColor,
                    onCancel: { showAccentPicker = false },
                    onConfirm: { color in
                        showAccentPicker = false
                        store.selectAccentColor(color)
                    }
                )
                .zIndex(10)
            }
        }
        .environment(\.appTheme, theme)
        .preferredColorScheme(preferredScheme)
        .statusBarHidden(isFullscreen)
        .persistentSystemOverlays(isFullscreen ? .hidden : .automatic)
        .alert("End this workout?", isPresented: $showEndDialog) {
            Button("End Workout", role: .destructive) {
                store.endWorkout()
            }
            Button("Keep Going", role: .cancel) {}
        } message: {
            Text("The timer will stop and your round settings will be available again.")
        }
        .sheet(item: $editingTimeField) { field in
            TimeEditorSheet(
                field: field,
                settings: store.settings,
                onCancel: { editingTimeField = nil },
                onConfirm: { seconds in
                    applyTime(field, seconds: seconds)
                    editingTimeField = nil
                }
            )
        }
        .onChange(of: store.snapshot.isActive) { isActive in
            if !isActive {
                fullscreenRequested = false
            }
        }
        .onChange(of: isFullscreen) { fullscreen in
            UIApplication.shared.isIdleTimerDisabled = fullscreen
        }
        .onChange(of: scenePhase) { phase in
            store.handleScenePhase(phase)
        }
        .onAppear {
            UIApplication.shared.isIdleTimerDisabled = isFullscreen
            store.handleScenePhase(scenePhase)
        }
        .onDisappear {
            UIApplication.shared.isIdleTimerDisabled = false
        }
    }

    private var regularContent: some View {
        VStack(spacing: 0) {
            TopBarView(onAccentTap: { showAccentPicker = true })
                .padding(.horizontal, 20)
                .padding(.vertical, 10)
                .frame(maxWidth: 600)
                .frame(maxWidth: .infinity)

            ScrollView {
                VStack(spacing: 18) {
                    TimerHeroView(
                        onRequestEnd: { showEndDialog = true },
                        onEnterFullscreen: { fullscreenRequested = true },
                        onEditRoundTime: { editingTimeField = .round }
                    )

                    if store.snapshot.phase == .idle {
                        SettingsPanelView(onEditTime: { editingTimeField = $0 })
                        SavedConfigsView()
                        versionLabel
                    }
                }
                .padding(.horizontal, 20)
                .padding(.top, 6)
                .padding(.bottom, 28)
                .frame(maxWidth: 560)
                .frame(maxWidth: .infinity)
            }
        }
    }

    private var versionLabel: some View {
        let version = (Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String)
            .flatMap { $0.isEmpty ? nil : $0 } ?? "1.0.0"
        return Text("Version \(version)")
            .font(.barlowSemiBold(11))
            .tracking(1.0)
            .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
            .frame(maxWidth: .infinity)
            .padding(.vertical, 2)
            .accessibilityLabel(Text("Version \(version)"))
    }

    private func applyTime(_ field: TimeEditorField, seconds: Int) {
        let current = field.currentSeconds(store.settings)
        let delta = seconds - current
        switch field {
        case .round:
            store.adjustRound(delta)
        case .warning:
            store.adjustWarning(delta)
        case .countdown:
            store.adjustCountdown(delta)
        case .rest:
            store.adjustBreak(delta)
        }
    }
}
