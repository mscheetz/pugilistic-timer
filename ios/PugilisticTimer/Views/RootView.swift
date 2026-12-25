import SwiftUI
import UIKit

struct RootView: View {
    @EnvironmentObject private var store: TimerStore
    @Environment(\.colorScheme) private var systemColorScheme
    @Environment(\.scenePhase) private var scenePhase

    @State private var showEndDialog = false
    @State private var showAccentPicker = false
    @State private var fullscreenRequested = false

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
                        onEnterFullscreen: { fullscreenRequested = true }
                    )

                    if store.snapshot.phase == .idle {
                        SettingsPanelView()
                        SavedConfigsView()
                        backgroundAudioNote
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

    private var backgroundAudioNote: some View {
        HStack(alignment: .top, spacing: 10) {
            Image(systemName: "speaker.wave.2.fill")
                .font(.system(size: 13, weight: .medium))
                .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
                .padding(.top, 2)
                .accessibilityHidden(true)
            Text("Audio cues mix with your music, and the timer keeps running in the background with pause and end controls on screen.")
                .font(.system(size: 12))
                .lineSpacing(2)
                .foregroundColor(Color(argb: theme.colors.onSurfaceVariant))
                .fixedSize(horizontal: false, vertical: true)
            Spacer(minLength: 0)
        }
        .padding(.horizontal, 4)
    }
}
