import SwiftUI

struct OrionNebulaBackground: View {
    let startDate: Date
    var isPaused: Bool = false

    var body: some View {
        GeometryReader { geo in
            if isPaused {
                nebulaLayer(size: geo.size, time: 0.0)
            } else {
                TimelineView(.animation(minimumInterval: 1.0 / 60.0)) { timeline in
                    let elapsed = Float(timeline.date.timeIntervalSince(startDate))
                    nebulaLayer(size: geo.size, time: elapsed)
                }
            }
        }
        .ignoresSafeArea()
    }

    @ViewBuilder
    private func nebulaLayer(size: CGSize, time: Float) -> some View {
        let w = max(Float(size.width), 1.0)
        let h = max(Float(size.height), 1.0)
        Image("bg_orion_nebula")
            .resizable()
            .frame(width: size.width, height: size.height)
            .layerEffect(
                ShaderLibrary.orionNebulaFlow(
                    .float2(w, h),
                    .float(time)
                ),
                maxSampleOffset: .zero
            )
    }
}
