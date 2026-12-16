import SwiftUI

struct MainShellView: View {
    @Bindable var appState: VoltDockAppState

    var body: some View {
        GeometryReader { rootGeo in
            let viewportSize = CGSize(
                width: rootGeo.size.width + rootGeo.safeAreaInsets.leading + rootGeo.safeAreaInsets.trailing,
                height: rootGeo.size.height + rootGeo.safeAreaInsets.top + rootGeo.safeAreaInsets.bottom
            )

            ZStack(alignment: .bottom) {
                OrionNebulaBackground(
                    startDate: appState.shaderStartDate,
                    isPaused: appState.isStandByPresented
                )

                Group {
                    switch appState.selectedTab {
                    case .home:
                        HomeTabView(appState: appState, viewportSize: viewportSize)
                    case .themes:
                        ThemesTabView(appState: appState, viewportSize: viewportSize)
                    case .settings:
                        SettingsTabView(appState: appState, viewportSize: viewportSize)
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)

                LiquidGlassTabsDock(
                    selectedTab: $appState.selectedTab,
                    startDate: appState.shaderStartDate,
                    viewportSize: viewportSize
                )
                .padding(.horizontal, 18)
                .padding(.bottom, 12)
            }
            .coordinateSpace(name: "VoltDockRoot")
        }
        .fullScreenCover(isPresented: $appState.isStandByPresented) {
            StandByView(appState: appState)
        }
    }
}
