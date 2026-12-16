import SwiftUI
import UIKit

struct ThemesTabView: View {
    @Bindable var appState: VoltDockAppState
    let viewportSize: CGSize

    var body: some View {
        ScrollView(.vertical, showsIndicators: false) {
            VStack(alignment: .leading, spacing: 16) {
                // Header (clean title only, no subtitle text below title)
                HStack {
                    Text("Clock Themes")
                        .font(.system(size: 30, weight: .semibold))
                        .tracking(-0.8)
                        .foregroundStyle(.white)
                        .shadow(color: .black.opacity(0.55), radius: 8, y: 2)
                    Spacer()
                }
                .padding(.top, 6)

                TimelineView(.periodic(from: .now, by: 1.0)) { tl in
                    let snap = ClockTimeSnapshot.now(tl.date)
                    LazyVStack(spacing: 16) {
                        ForEach(ClockStyle.allCases) { style in
                            let isActive = appState.settings.selectedClock == style
                            LiquidGlassCard(
                                startDate: appState.shaderStartDate,
                                viewportSize: viewportSize,
                                cornerRadius: 38
                            ) {
                                VStack(alignment: .leading, spacing: 14) {
                                    VoltDockClockFace(
                                        style: style,
                                        time: snap,
                                        battery: appState.battery,
                                        settings: appState.settings,
                                        nowPlaying: appState.nowPlaying,
                                        startDate: appState.shaderStartDate,
                                        animate: isActive
                                    )
                                    .aspectRatio(2.0, contentMode: .fit)
                                    .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
                                    .overlay {
                                        RoundedRectangle(cornerRadius: 22, style: .continuous)
                                            .strokeBorder(Color.white.opacity(0.10), lineWidth: 1)
                                    }

                                    HStack(alignment: .center, spacing: 10) {
                                        VStack(alignment: .leading, spacing: 2) {
                                            Text(style.displayName)
                                                .font(.system(size: 19, weight: .semibold))
                                                .foregroundStyle(.white)
                                            Text(style.subtitle)
                                                .font(.system(size: 12.5, weight: .regular))
                                                .foregroundStyle(Color.white.opacity(0.78))
                                                .lineLimit(1)
                                        }
                                        .shadow(color: .black.opacity(0.55), radius: 6, y: 2)

                                        Spacer(minLength: 8)

                                        Button {
                                            UIImpactFeedbackGenerator(style: .light).impactOccurred()
                                            appState.settings.selectedClock = style
                                            appState.launchStandBy()
                                        } label: {
                                            Image(systemName: "play.fill")
                                                .font(.system(size: 13, weight: .bold))
                                                .foregroundStyle(.white)
                                                .frame(width: 38, height: 38)
                                                .background(Circle().fill(Color.white.opacity(0.18)))
                                        }
                                        .buttonStyle(.plain)

                                        Button {
                                            UIImpactFeedbackGenerator(style: .medium).impactOccurred()
                                            appState.settings.selectedClock = style
                                        } label: {
                                            HStack(spacing: 4) {
                                                if isActive {
                                                    Image(systemName: "checkmark")
                                                        .font(.system(size: 12, weight: .bold))
                                                }
                                                Text(isActive ? "Active" : "Apply")
                                                    .font(.system(size: 13.5, weight: .semibold))
                                            }
                                            .foregroundStyle(.white)
                                            .padding(.horizontal, 16)
                                            .frame(height: 38)
                                            .background(
                                                Capsule(style: .continuous)
                                                    .fill(
                                                        isActive
                                                            ? Color(red: 0.24, green: 0.36, blue: 0.30).opacity(0.85)
                                                            : Color(red: 0.502, green: 0.322, blue: 1.0)
                                                    )
                                            )
                                        }
                                        .buttonStyle(.plain)
                                    }
                                }
                                .padding(18)
                            }
                        }
                    }
                }
            }
            .padding(.horizontal, 18)
            .padding(.bottom, 108)
        }
    }
}
