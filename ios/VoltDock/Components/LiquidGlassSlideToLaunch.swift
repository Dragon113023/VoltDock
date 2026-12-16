import SwiftUI
import UIKit

struct LiquidGlassSlideToLaunch: View {
    let startDate: Date
    let viewportSize: CGSize
    let onConfirmed: () -> Void

    @State private var dragOffset: CGFloat = 0
    @State private var isDragging: Bool = false
    @State private var confirmed: Bool = false

    private let trackHeight: CGFloat = 68
    private let thumbSize: CGFloat = 58
    private let inset: CGFloat = 5

    var body: some View {
        GeometryReader { geo in
            let maxDrag = max(geo.size.width - thumbSize - inset * 2, 1)
            let progress = min(max(dragOffset / maxDrag, 0), 1)

            ZStack(alignment: .leading) {
                LiquidGlassPillBackground(
                    startDate: startDate,
                    viewportSize: viewportSize,
                    mode: .slider
                )

                // Shimmering prompt label
                HStack {
                    Spacer()
                    Text(confirmed ? "Launching StandBy..." : "Slide to launch")
                        .font(.system(size: 16, weight: .medium))
                        .foregroundStyle(Color.white.opacity(Double(max(0.0, 1.0 - progress * 1.45))))
                        .shadow(color: .black.opacity(0.45), radius: 6, y: 2)
                    Spacer()
                }
                .padding(.leading, 32)
                .allowsHitTesting(false)

                // Crisp circular tactile thumb
                Circle()
                    .fill(
                        LinearGradient(
                            colors: [Color.white, Color(white: 0.93)],
                            startPoint: .top,
                            endPoint: .bottom
                        )
                    )
                    .frame(width: thumbSize, height: thumbSize)
                    .overlay {
                        Image(systemName: confirmed ? "checkmark" : "chevron.right")
                            .font(.system(size: 19, weight: .bold))
                            .foregroundStyle(Color(red: 0.08, green: 0.09, blue: 0.14))
                    }
                    .shadow(color: .black.opacity(0.22), radius: 8, y: 3)
                    .scaleEffect(isDragging ? 1.04 : 1.0)
                    .offset(x: inset + dragOffset)
                    .gesture(
                        DragGesture(minimumDistance: 0)
                            .onChanged { value in
                                guard !confirmed else { return }
                                if !isDragging {
                                    isDragging = true
                                    UIImpactFeedbackGenerator(style: .light).impactOccurred()
                                }
                                dragOffset = min(max(0, value.translation.width), maxDrag)
                            }
                            .onEnded { _ in
                                guard !confirmed else { return }
                                isDragging = false
                                if dragOffset >= maxDrag * 0.78 {
                                    confirmed = true
                                    UINotificationFeedbackGenerator().notificationOccurred(.success)
                                    withAnimation(.spring(response: 0.28, dampingFraction: 0.8)) {
                                        dragOffset = maxDrag
                                    }
                                    DispatchQueue.main.asyncAfter(deadline: .now() + 0.16) {
                                        onConfirmed()
                                        DispatchQueue.main.asyncAfter(deadline: .now() + 0.35) {
                                            confirmed = false
                                            dragOffset = 0
                                        }
                                    }
                                } else {
                                    withAnimation(.spring(response: 0.38, dampingFraction: 0.72)) {
                                        dragOffset = 0
                                    }
                                }
                            }
                    )
            }
        }
        .frame(height: trackHeight)
    }
}
