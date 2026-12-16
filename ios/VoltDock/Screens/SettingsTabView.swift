import SwiftUI
import UIKit

struct SettingsTabView: View {
    @Bindable var appState: VoltDockAppState
    let viewportSize: CGSize

    var body: some View {
        ScrollView(.vertical, showsIndicators: false) {
            VStack(alignment: .leading, spacing: 18) {
                // Header (clean title only, no subtitle text below title)
                Text("Preferences")
                    .font(.system(size: 30, weight: .semibold))
                    .tracking(-0.8)
                    .foregroundStyle(.white)
                    .shadow(color: .black.opacity(0.55), radius: 8, y: 2)
                    .padding(.top, 6)

                // 1. iOS Charging Automation via Apple Shortcuts
                LiquidGlassCard(
                    startDate: appState.shaderStartDate,
                    viewportSize: viewportSize,
                    cornerRadius: 38
                ) {
                    VStack(alignment: .leading, spacing: 12) {
                        HStack(spacing: 8) {
                            Image(systemName: "bolt.badge.automatic.fill")
                                .font(.system(size: 16, weight: .bold))
                                .foregroundStyle(Color(red: 1.0, green: 0.72, blue: 0.16))
                            Text("Auto-Launch on Charger (iOS)")
                                .font(.system(size: 16, weight: .semibold))
                                .foregroundStyle(.white)
                        }

                        Text("iOS requires a one-time Shortcuts automation: Open Shortcuts → Automation → Charger (Is Connected) → Run Immediately → Launch VoltDock StandBy.")
                            .font(.system(size: 13))
                            .foregroundStyle(Color.white.opacity(0.82))
                            .fixedSize(horizontal: false, vertical: true)

                        HStack(spacing: 10) {
                            Button {
                                if let url = URL(string: "shortcuts://") {
                                    UIApplication.shared.open(url)
                                }
                            } label: {
                                HStack(spacing: 6) {
                                    Image(systemName: "square.stack.3d.up.fill")
                                    Text("Open Shortcuts")
                                }
                                .font(.system(size: 13.5, weight: .semibold))
                                .foregroundStyle(.white)
                                .padding(.horizontal, 16)
                                .padding(.vertical, 10)
                                .background(
                                    Capsule(style: .continuous)
                                        .fill(Color(red: 0.502, green: 0.322, blue: 1.0))
                                )
                            }
                            .buttonStyle(.plain)

                            Button {
                                appState.launchStandBy()
                            } label: {
                                Text("Test StandBy")
                                    .font(.system(size: 13.5, weight: .semibold))
                                    .foregroundStyle(.white)
                                    .padding(.horizontal, 16)
                                    .padding(.vertical, 10)
                                    .background(
                                        Capsule(style: .continuous)
                                            .fill(Color.white.opacity(0.16))
                                    )
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .shadow(color: .black.opacity(0.50), radius: 6, y: 1.5)
                    .padding(20)
                }

                // 2. Display & Trigger Preferences
                sectionLabel("Display & Behavior")
                LiquidGlassCard(
                    startDate: appState.shaderStartDate,
                    viewportSize: viewportSize,
                    cornerRadius: 38
                ) {
                    VStack(spacing: 16) {
                        settingToggle(
                            title: "24-hour clock format",
                            subtitle: "Use 00:00–23:59 instead of AM/PM",
                            isOn: $appState.settings.use24HourFormat
                        )
                        settingToggle(
                            title: "Show seconds",
                            subtitle: "Display seconds where supported by the face",
                            isOn: $appState.settings.showSeconds
                        )
                        settingToggle(
                            title: "Show date & battery",
                            subtitle: "Display date and real-time battery readout",
                            isOn: $appState.settings.showBatteryPill
                        )
                        settingToggle(
                            title: "Lock landscape in StandBy",
                            subtitle: "Rotate automatically into desk-stand widescreen",
                            isOn: $appState.settings.lockStandByLandscape
                        )
                        settingToggle(
                            title: "Exit automatically on unplug",
                            subtitle: "Close StandBy when the charger disconnects",
                            isOn: $appState.settings.autoExitOnUnplug
                        )
                    }
                    .padding(20)
                }

                // 3. OLED Care & Night Red Eye Protection
                sectionLabel("OLED Care & Brightness")
                LiquidGlassCard(
                    startDate: appState.shaderStartDate,
                    viewportSize: viewportSize,
                    cornerRadius: 38
                ) {
                    VStack(spacing: 16) {
                        settingToggle(
                            title: "OLED pixel-shift protection",
                            subtitle: "Subtle per-minute micro-shift prevents burn-in",
                            isOn: $appState.settings.oledBurnInProtection
                        )
                        settingToggle(
                            title: "Night Red eye-care mode",
                            subtitle: "Apply GPU deep-red filter across all clock faces",
                            isOn: $appState.settings.nightRedMode
                        )
                        settingToggle(
                            title: "Auto Night Red (23:00 – 06:00)",
                            subtitle: "Automatically tint faces red overnight",
                            isOn: $appState.settings.autoNightSchedule
                        )
                        settingToggle(
                            title: "Proximity cover blackout",
                            subtitle: "Turn screen pure black when face-down or covered",
                            isOn: $appState.settings.proximityDimEnabled
                        )

                        VStack(alignment: .leading, spacing: 6) {
                            HStack {
                                Text("Night Red Brightness")
                                    .font(.system(size: 14.5, weight: .semibold))
                                    .foregroundStyle(.white)
                                Spacer()
                                Text("\(Int((appState.settings.nightBrightness * 100).rounded()))%")
                                    .font(.system(size: 13, weight: .semibold, design: .monospaced))
                                    .foregroundStyle(Color(red: 1.0, green: 0.72, blue: 0.16))
                            }
                            Slider(value: $appState.settings.nightBrightness, in: 0.04...0.40)
                                .tint(Color(red: 0.502, green: 0.322, blue: 1.0))
                        }
                    }
                    .padding(20)
                }
            }
            .padding(.horizontal, 18)
            .padding(.bottom, 108)
        }
    }

    private func sectionLabel(_ title: String) -> some View {
        Text(title)
            .font(.system(size: 13.5, weight: .semibold))
            .foregroundStyle(Color(red: 1.0, green: 0.72, blue: 0.16))
            .shadow(color: .black.opacity(0.6), radius: 5, y: 1)
            .padding(.leading, 6)
    }

    private func settingToggle(title: String, subtitle: String, isOn: Binding<Bool>) -> some View {
        Toggle(isOn: isOn) {
            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .font(.system(size: 15, weight: .semibold))
                    .foregroundStyle(.white)
                Text(subtitle)
                    .font(.system(size: 12.5))
                    .foregroundStyle(Color.white.opacity(0.72))
            }
            .shadow(color: .black.opacity(0.50), radius: 5, y: 1.5)
        }
        .tint(Color(red: 0.22, green: 0.62, blue: 1.0))
    }
}
