import SwiftUI

enum LiquidGlassPillMode: Float {
    case slider = 0.0
    case tabDock = 1.0
    case tabPill = 2.0
}

/// Pure crystal liquid-glass card matching the user-tuned Glass Border Studio recipe:
/// cornerRadius = 38pt, bevel = 16pt, refract = 2.0, chromaSplit = 0.25, sat = 1.22,
/// zero blur, zero veil, zero wire stroke, zero shadow.
struct LiquidGlassCard<Content: View>: View {
    let startDate: Date
    let viewportSize: CGSize
    var cornerRadius: CGFloat = 38.0
    var isPaused: Bool = false
    @ViewBuilder let content: () -> Content

    var body: some View {
        content()
            .background {
                GeometryReader { geo in
                    let frame = geo.frame(in: .named("VoltDockRoot"))
                    let resW = max(Float(geo.size.width), 1.0)
                    let resH = max(Float(geo.size.height), 1.0)
                    let vpW = max(Float(viewportSize.width), resW)
                    let vpH = max(Float(viewportSize.height), resH)

                    if isPaused {
                        glassCardLayer(
                            size: geo.size,
                            res: CGSize(width: CGFloat(resW), height: CGFloat(resH)),
                            vp: CGSize(width: CGFloat(vpW), height: CGFloat(vpH)),
                            origin: frame.origin,
                            time: 0.0
                        )
                    } else {
                        TimelineView(.animation(minimumInterval: 1.0 / 60.0)) { timeline in
                            let elapsed = Float(timeline.date.timeIntervalSince(startDate))
                            glassCardLayer(
                                size: geo.size,
                                res: CGSize(width: CGFloat(resW), height: CGFloat(resH)),
                                vp: CGSize(width: CGFloat(vpW), height: CGFloat(vpH)),
                                origin: frame.origin,
                                time: elapsed
                            )
                        }
                    }
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
    }

    @ViewBuilder
    private func glassCardLayer(
        size: CGSize,
        res: CGSize,
        vp: CGSize,
        origin: CGPoint,
        time: Float
    ) -> some View {
        Image("bg_orion_nebula")
            .resizable()
            .frame(width: size.width, height: size.height)
            .layerEffect(
                ShaderLibrary.liquidGlassCard(
                    .float2(Float(res.width), Float(res.height)),
                    .float2(Float(vp.width), Float(vp.height)),
                    .float2(Float(origin.x), Float(origin.y)),
                    .float(Float(cornerRadius)),
                    .float(time)
                ),
                maxSampleOffset: .zero
            )
    }
}

/// Pure optical crystal pill surface for Slider (mode 0), TabDock (mode 1), and Active TabPill (mode 2).
struct LiquidGlassPillBackground: View {
    let startDate: Date
    let viewportSize: CGSize
    let mode: LiquidGlassPillMode
    var isPaused: Bool = false

    var body: some View {
        GeometryReader { geo in
            let frame = geo.frame(in: .named("VoltDockRoot"))
            let resW = max(Float(geo.size.width), 1.0)
            let resH = max(Float(geo.size.height), 1.0)
            let vpW = max(Float(viewportSize.width), resW)
            let vpH = max(Float(viewportSize.height), resH)

            if isPaused {
                pillLayer(size: geo.size, resW: resW, resH: resH, vpW: vpW, vpH: vpH, origin: frame.origin, time: 0.0)
            } else {
                TimelineView(.animation(minimumInterval: 1.0 / 60.0)) { timeline in
                    let elapsed = Float(timeline.date.timeIntervalSince(startDate))
                    pillLayer(size: geo.size, resW: resW, resH: resH, vpW: vpW, vpH: vpH, origin: frame.origin, time: elapsed)
                }
            }
        }
        .clipShape(Capsule(style: .continuous))
    }

    @ViewBuilder
    private func pillLayer(
        size: CGSize,
        resW: Float,
        resH: Float,
        vpW: Float,
        vpH: Float,
        origin: CGPoint,
        time: Float
    ) -> some View {
        Image("bg_orion_nebula")
            .resizable()
            .frame(width: size.width, height: size.height)
            .layerEffect(
                ShaderLibrary.liquidGlassPill(
                    .float2(resW, resH),
                    .float2(vpW, vpH),
                    .float2(Float(origin.x), Float(origin.y)),
                    .float(mode.rawValue),
                    .float(time)
                ),
                maxSampleOffset: .zero
            )
    }
}
