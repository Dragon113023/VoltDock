import SwiftUI
import UIKit

struct StandByView: View {
    @Bindable var appState: VoltDockAppState

    @State private var showHud: Bool = false
    @State private var hudHideTask: Task<Void, Never>?
    @State private var savedBrightness: CGFloat?

    var body: some View {
        ZStack {
            Color.black.ignoresSafeArea()

            TimelineView(.periodic(from: .now, by: 1.0)) { tl in
                let snap = ClockTimeSnapshot.now(tl.date)
                let shift = oledShiftOffset(minute: snap.minute)

                TabView(selection: $appState.settings.selectedClock) {
                    ForEach(ClockStyle.allCases) { style in
                        VoltDockClockFace(
                            style: style,
                            time: snap,
                            battery: appState.battery,
                            settings: appState.settings,
                            nowPlaying: appState.nowPlaying,
                            startDate: appState.shaderStartDate,
                            animate: style == appState.settings.selectedClock,
                            nightRedIntensity: appState.isNightRedActive ? 1.0 : 0.0
                        )
                        .offset(x: shift.width, y: shift.height)
                        .ignoresSafeArea()
                        .tag(style)
                    }
                }
                .tabViewStyle(.page(indexDisplayMode: .never))
                .ignoresSafeArea()
            }
            .contentShape(Rectangle())
            .onTapGesture {
                toggleHud()
            }

            // Auto-hiding minimal control HUD
            if showHud {
                VStack {
                    HStack {
                        HStack(spacing: 8) {
                            Text(appState.settings.selectedClock.displayName)
                                .font(.system(size: 14, weight: .semibold))
                                .foregroundStyle(.white)
                            Text("· \(appState.battery.levelPercent)%")
                                .font(.system(size: 13, weight: .medium, design: .monospaced))
                                .foregroundStyle(Color.white.opacity(0.72))
                        }
                        .padding(.horizontal, 14)
                        .padding(.vertical, 8)
                        .background(Capsule().fill(Color.black.opacity(0.62)))
                        .overlay(Capsule().strokeBorder(Color.white.opacity(0.18), lineWidth: 1))

                        Spacer()

                        HStack(spacing: 10) {
                            Button {
                                appState.toggleMusicPlayback()
                                scheduleHudHide()
                            } label: {
                                Image(systemName: appState.nowPlaying.isPlaying ? "pause.fill" : "play.fill")
                                    .font(.system(size: 14, weight: .bold))
                                    .foregroundStyle(.white)
                                    .frame(width: 38, height: 38)
                                    .background(Circle().fill(Color.black.opacity(0.62)))
                                    .overlay(Circle().strokeBorder(Color.white.opacity(0.18), lineWidth: 1))
                            }
                            .buttonStyle(.plain)

                            Button {
                                appState.settings.nightRedMode.toggle()
                                applyStandByBrightness()
                                scheduleHudHide()
                            } label: {
                                Image(systemName: appState.isNightRedActive ? "moon.fill" : "moon")
                                    .font(.system(size: 14, weight: .bold))
                                    .foregroundStyle(appState.isNightRedActive ? Color(red: 1.0, green: 0.35, blue: 0.25) : .white)
                                    .frame(width: 38, height: 38)
                                    .background(Circle().fill(Color.black.opacity(0.62)))
                                    .overlay(Circle().strokeBorder(Color.white.opacity(0.18), lineWidth: 1))
                            }
                            .buttonStyle(.plain)

                            Button {
                                appState.dismissStandBy()
                            } label: {
                                Image(systemName: "xmark")
                                    .font(.system(size: 14, weight: .bold))
                                    .foregroundStyle(.white)
                                    .frame(width: 38, height: 38)
                                    .background(Circle().fill(Color.white.opacity(0.18)))
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .padding(.horizontal, 24)
                    .padding(.top, 18)

                    Spacer()
                }
                .transition(.opacity)
            }

            // Proximity blackout overlay
            if appState.settings.proximityDimEnabled && appState.isProximityCovered {
                Color.black
                    .ignoresSafeArea()
                    .allowsHitTesting(true)
            }
        }
        .statusBarHidden(true)
        .persistentSystemOverlays(.hidden)
        .onAppear {
            UIApplication.shared.isIdleTimerDisabled = true
            savedBrightness = UIScreen.main.brightness
            applyStandByBrightness()
            appState.setProximityMonitoring(enabled: true)
            if appState.settings.lockStandByLandscape {
                requestOrientation(.landscape)
            }
        }
        .onDisappear {
            hudHideTask?.cancel()
            UIApplication.shared.isIdleTimerDisabled = false
            appState.setProximityMonitoring(enabled: false)
            if let prev = savedBrightness {
                UIScreen.main.brightness = prev
            }
            requestOrientation(.allButUpsideDown)
        }
    }

    private func oledShiftOffset(minute: Int) -> CGSize {
        guard appState.settings.oledBurnInProtection else { return .zero }
        let angle = Double(minute) * 0.6283185
        return CGSize(width: cos(angle) * 4.5, height: sin(angle) * 3.5)
    }

    private func toggleHud() {
        withAnimation(.easeInOut(duration: 0.22)) {
            showHud.toggle()
        }
        if showHud {
            scheduleHudHide()
        }
    }

    private func scheduleHudHide() {
        hudHideTask?.cancel()
        hudHideTask = Task {
            try? await Task.sleep(nanoseconds: 4_000_000_000)
            guard !Task.isCancelled else { return }
            await MainActor.run {
                withAnimation(.easeInOut(duration: 0.25)) {
                    showHud = false
                }
            }
        }
    }

    private func applyStandByBrightness() {
        if appState.isNightRedActive {
            UIScreen.main.brightness = CGFloat(max(0.03, min(0.40, appState.settings.nightBrightness)))
        } else if appState.settings.standbyBrightness > 0 {
            UIScreen.main.brightness = CGFloat(max(0.05, min(1.0, appState.settings.standbyBrightness)))
        }
    }

    private func requestOrientation(_ mask: UIInterfaceOrientationMask) {
        VoltDockAppDelegate.orientationLock = mask
        guard let scene = UIApplication.shared.connectedScenes.first as? UIWindowScene else { return }
        let prefs = UIWindowScene.GeometryPreferences.iOS(interfaceOrientations: mask)
        scene.requestGeometryUpdate(prefs) { _ in }
    }
}
