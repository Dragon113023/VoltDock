import SwiftUI
import UIKit

struct LiquidGlassTabsDock: View {
    @Binding var selectedTab: VoltDockTab
    let startDate: Date
    let viewportSize: CGSize

    @Namespace private var pillNamespace

    var body: some View {
        ZStack {
            // Outer floating tab dock using exact user-tuned `tabDock` optics (styleMode = 1)
            LiquidGlassPillBackground(
                startDate: startDate,
                viewportSize: viewportSize,
                mode: .tabDock
            )

            HStack(spacing: 4) {
                ForEach(VoltDockTab.allCases) { tab in
                    let isSelected = tab == selectedTab
                    Button {
                        if selectedTab != tab {
                            UIImpactFeedbackGenerator(style: .light).impactOccurred()
                            withAnimation(.spring(response: 0.34, dampingFraction: 0.78)) {
                                selectedTab = tab
                            }
                        }
                    } label: {
                        HStack(spacing: 7) {
                            Image(systemName: tab.systemImage)
                                .font(.system(size: 14, weight: .semibold))
                            Text(tab.label)
                                .font(.system(size: 14, weight: .semibold))
                                .lineLimit(1)
                        }
                        .foregroundStyle(isSelected ? Color.white : Color.white.opacity(0.76))
                        .shadow(color: .black.opacity(0.45), radius: 5, y: 1.5)
                        .frame(maxWidth: .infinity)
                        .frame(height: 52)
                        .background {
                            if isSelected {
                                LiquidGlassPillBackground(
                                    startDate: startDate,
                                    viewportSize: viewportSize,
                                    mode: .tabPill
                                )
                                .matchedGeometryEffect(id: "ActiveTabPill", in: pillNamespace)
                            }
                        }
                        .contentShape(Capsule())
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(5)
        }
        .frame(height: 62)
    }
}
