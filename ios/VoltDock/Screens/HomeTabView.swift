import SwiftUI

struct HomeTabView: View {
    @Bindable var appState: VoltDockAppState
    let viewportSize: CGSize

    var body: some View {
        ScrollView(.vertical, showsIndicators: false) {
            VStack(spacing: 14) {
                // 1. Top Brand Bar
                HStack {
                    HStack(spacing: 12) {
                        PlayBlocksBrandLogo(size: 44)
                        Text("VoltDock")
                            .font(.system(size: 26, weight: .semibold))
                            .tracking(-0.9)
                            .foregroundStyle(.white)
                            .shadow(color: .black.opacity(0.55), radius: 8, y: 2)
                    }

                    Spacer()

                    ChromeActionPill(
                        onLaunchNow: { appState.launchStandBy() },
                        onOpenSettings: {
                            withAnimation(.spring(response: 0.34, dampingFraction: 0.78)) {
                                appState.selectedTab = .settings
                            }
                        }
                    )
                }

                // 2. Dual Telemetry Row (Ocean-Wave Liquid Battery + Power/StandBy Status)
                HStack(spacing: 12) {
                    OceanWaveBatteryCard(
                        battery: appState.battery,
                        gravity: appState.gravity,
                        sloshEnergy: appState.sloshEnergy,
                        startDate: appState.shaderStartDate,
                        cornerRadius: 34
                    )

                    LiquidGlassCard(
                        startDate: appState.shaderStartDate,
                        viewportSize: viewportSize,
                        cornerRadius: 38
                    ) {
                        VStack(alignment: .leading, spacing: 6) {
                            HStack(spacing: 6) {
                                Image(systemName: "clock.badge.checkmark")
                                    .font(.system(size: 13, weight: .semibold))
                                Text("StandBy Mode")
                                    .font(.system(size: 12.5, weight: .semibold))
                                    .lineLimit(1)
                            }
                            .foregroundStyle(Color.white.opacity(0.88))

                            Spacer(minLength: 4)

                            Text(appState.isNightRedActive ? "Night" : "Ready")
                                .font(.system(size: 30, weight: .medium))
                                .tracking(-1.0)
                                .foregroundStyle(.white)

                            HStack(spacing: 6) {
                                Capsule()
                                    .fill(appState.battery.isCharging ? Color.green : Color(red: 1.0, green: 0.50, blue: 0.24))
                                    .frame(width: 3, height: 12)
                                Text(appState.battery.isCharging ? "Power linked" : "Shortcuts ready")
                                    .font(.system(size: 12, weight: .medium))
                                    .foregroundStyle(Color.white.opacity(0.82))
                                    .lineLimit(1)
                            }
                        }
                        .shadow(color: .black.opacity(0.55), radius: 8, y: 2)
                        .padding(18)
                        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
                    }
                    .frame(height: 156)
                    .onTapGesture {
                        withAnimation(.spring(response: 0.34, dampingFraction: 0.78)) {
                            appState.selectedTab = .settings
                        }
                    }
                }

                // 3. Active Clock Theme Preview Card (r = 38pt, pure crystal liquid glass)
                LiquidGlassCard(
                    startDate: appState.shaderStartDate,
                    viewportSize: viewportSize,
                    cornerRadius: 38
                ) {
                    VStack(alignment: .leading, spacing: 14) {
                        HStack(alignment: .center) {
                            VStack(alignment: .leading, spacing: 2) {
                                Text("ACTIVE CLOCK THEME")
                                    .font(.system(size: 11, weight: .semibold))
                                    .tracking(0.5)
                                    .foregroundStyle(Color(red: 1.0, green: 0.72, blue: 0.16))
                                Text(appState.settings.selectedClock.displayName)
                                    .font(.system(size: 20, weight: .medium))
                                    .tracking(-0.5)
                                    .foregroundStyle(.white)
                            }
                            .shadow(color: .black.opacity(0.55), radius: 8, y: 2)

                            Spacer()

                            Button {
                                withAnimation(.spring(response: 0.34, dampingFraction: 0.78)) {
                                    appState.selectedTab = .themes
                                }
                            } label: {
                                HStack(spacing: 4) {
                                    Text("All Themes")
                                    Image(systemName: "chevron.right")
                                        .font(.system(size: 11, weight: .bold))
                                }
                                .font(.system(size: 13, weight: .semibold))
                                .foregroundStyle(.white)
                                .padding(.horizontal, 14)
                                .padding(.vertical, 8)
                                .background(
                                    Capsule(style: .continuous)
                                        .fill(Color(red: 0.502, green: 0.322, blue: 1.0))
                                )
                            }
                            .buttonStyle(.plain)
                        }

                        TimelineView(.periodic(from: .now, by: 1.0)) { tl in
                            let snap = ClockTimeSnapshot.now(tl.date)
                            VoltDockClockFace(
                                style: appState.settings.selectedClock,
                                time: snap,
                                battery: appState.battery,
                                settings: appState.settings,
                                nowPlaying: appState.nowPlaying,
                                startDate: appState.shaderStartDate,
                                animate: true
                            )
                            .aspectRatio(2.0, contentMode: .fit)
                            .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
                            .overlay {
                                RoundedRectangle(cornerRadius: 22, style: .continuous)
                                    .strokeBorder(Color.white.opacity(0.10), lineWidth: 1)
                            }
                            .onTapGesture {
                                appState.launchStandBy()
                            }
                        }
                    }
                    .padding(18)
                }

                // 4. Liquid Glass Slide-to-Launch
                LiquidGlassSlideToLaunch(
                    startDate: appState.shaderStartDate,
                    viewportSize: viewportSize,
                    onConfirmed: { appState.launchStandBy() }
                )
            }
            .padding(.horizontal, 18)
            .padding(.top, 8)
            .padding(.bottom, 108)
        }
    }
}
