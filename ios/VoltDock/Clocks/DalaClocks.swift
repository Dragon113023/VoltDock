import SwiftUI

// MARK: - Shared 3D Wireframe Square-Pyramid Renderer (Dala Constellation Engine)

private struct DalaPyramid {
    let x: Double
    let y: Double
    let z: Double
    let size: Double
    let phase: Double
    let speed: Double
    let color: Color
}

private enum DalaRenderer {
    static let palette: [Color] = [
        Color(red: 0.502, green: 0.322, blue: 1.0),   // Electric Iris #8052FF
        Color(red: 1.0, green: 0.722, blue: 0.161),   // Saffron Spark #FFB829
        Color(red: 0.290, green: 0.855, blue: 1.0),   // Cyan
        Color(red: 0.980, green: 0.420, blue: 0.740)  // Magenta
    ]

    static func drawPyramid(
        in ctx: inout GraphicsContext,
        center: CGPoint,
        size: CGFloat,
        rx: Double,
        ry: Double,
        color: Color,
        lineWidth: CGFloat = 1.15
    ) {
        let baseVerts: [(Double, Double, Double)] = [
            (-1, 0.65, -1), (1, 0.65, -1), (1, 0.65, 1), (-1, 0.65, 1), (0, -1.05, 0)
        ]
        let cx = cos(rx), sx = sin(rx)
        let cy = cos(ry), sy = sin(ry)

        let projected: [CGPoint] = baseVerts.map { v in
            let x1 = v.0 * cy + v.2 * sy
            let z1 = -v.0 * sy + v.2 * cy
            let y2 = v.1 * cx - z1 * sx
            let z2 = v.1 * sx + z1 * cx
            let persp = 3.2 / max(1.2, 3.2 + z2 * 0.45)
            return CGPoint(
                x: center.x + CGFloat(x1 * persp) * size,
                y: center.y + CGFloat(y2 * persp) * size
            )
        }

        let edges = [(0, 1), (1, 2), (2, 3), (3, 0), (0, 4), (1, 4), (2, 4), (3, 4)]
        var path = Path()
        for (a, b) in edges {
            path.move(to: projected[a])
            path.addLine(to: projected[b])
        }
        ctx.stroke(path, with: .color(color), lineWidth: lineWidth)
    }
}

// MARK: - 4. Dala Constellation

struct DalaConstellationClockView: View {
    let time: ClockTimeSnapshot
    let battery: BatteryTelemetry
    let settings: DockSettings
    var animate: Bool = true
    let startDate: Date

    var body: some View {
        TimelineView(.animation(minimumInterval: animate ? (1.0 / 30.0) : 60.0)) { tl in
            let t = animate ? tl.date.timeIntervalSince(startDate) : 1.5
            ZStack {
                Color.black
                Canvas { ctx, size in
                    let count = 24
                    for i in 0..<count {
                        let fi = Double(i)
                        let nx = fmod(sin(fi * 12.9898 + 1.1) * 43758.5453, 1.0)
                        let ny = fmod(sin(fi * 78.233 + 2.3) * 23421.631, 1.0)
                        let fx = abs(nx)
                        let fy = abs(ny)
                        let driftX = sin(t * (0.28 + 0.04 * fmod(fi, 5)) + fi) * 14.0
                        let driftY = cos(t * (0.22 + 0.03 * fmod(fi, 4)) + fi * 1.4) * 10.0
                        let pt = CGPoint(x: size.width * fx + driftX, y: size.height * fy + driftY)
                        let sz = CGFloat(6.0 + fmod(fi * 3.7, 9.0)) * min(size.width / 380.0, size.height / 190.0)
                        let col = DalaRenderer.palette[i % DalaRenderer.palette.count].opacity(0.62)
                        DalaRenderer.drawPyramid(
                            in: &ctx,
                            center: pt,
                            size: max(4, sz),
                            rx: t * 0.55 + fi,
                            ry: t * 0.72 + fi * 0.6,
                            color: col
                        )
                    }
                }

                GeometryReader { geo in
                    let s = min(geo.size.width / 360.0, geo.size.height / 180.0)
                    VStack(spacing: 4 * s) {
                        if settings.showDate {
                            Text("\(time.weekdayShort) · \(time.monthShort) \(time.dayOfMonth)")
                                .font(.system(size: max(8, 11 * s), weight: .semibold))
                                .tracking(3.2 * s)
                                .foregroundStyle(Color(red: 1.0, green: 0.722, blue: 0.161))
                        }
                        Text("\(time.formattedHour(use24Hour: settings.use24HourFormat)):\(time.formattedMinute)")
                            .font(.system(size: max(36, 94 * s), weight: .regular, design: .default))
                            .monospacedDigit()
                            .tracking(-2.5 * s)
                            .foregroundStyle(.white)
                            .shadow(color: Color(red: 0.502, green: 0.322, blue: 1.0).opacity(0.45), radius: 18 * s)
                        if settings.showBatteryPill {
                            Text("\(battery.levelPercent)%")
                                .font(.system(size: max(8, 11 * s), weight: .light, design: .monospaced))
                                .foregroundStyle(Color.white.opacity(0.62))
                        }
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            }
        }
    }
}

// MARK: - 5. Dala Orbital

struct DalaOrbitalClockView: View {
    let time: ClockTimeSnapshot
    let battery: BatteryTelemetry
    let settings: DockSettings
    var animate: Bool = true
    let startDate: Date

    var body: some View {
        TimelineView(.animation(minimumInterval: animate ? (1.0 / 30.0) : 60.0)) { tl in
            let t = animate ? tl.date.timeIntervalSince(startDate) : 2.0
            ZStack {
                Color.black
                Canvas { ctx, size in
                    let center = CGPoint(x: size.width * 0.5, y: size.height * 0.5)
                    let radius = min(size.width, size.height) * 0.40
                    let sec = Double(time.second) + Double(time.millisecond) / 1000.0

                    for i in 0..<60 {
                        let ang = (Double(i) / 60.0) * .pi * 2.0 - .pi * 0.5
                        let pt = CGPoint(
                            x: center.x + CGFloat(cos(ang)) * radius,
                            y: center.y + CGFloat(sin(ang)) * radius
                        )
                        let isHead = i == time.second
                        let dist = min(abs(Double(i) - sec), 60.0 - abs(Double(i) - sec))
                        let glow = max(0.18, 1.0 - dist / 14.0)
                        let col = isHead
                            ? Color(red: 1.0, green: 0.722, blue: 0.161)
                            : DalaRenderer.palette[i % DalaRenderer.palette.count].opacity(glow * 0.85)
                        let pySize = (isHead ? 7.5 : (i % 5 == 0 ? 5.2 : 3.4)) * (radius / 85.0)
                        DalaRenderer.drawPyramid(
                            in: &ctx,
                            center: pt,
                            size: max(2.2, pySize),
                            rx: t * 0.8 + Double(i) * 0.2,
                            ry: t * 0.6 + Double(i) * 0.3,
                            color: col,
                            lineWidth: isHead ? 1.5 : 0.95
                        )
                    }
                }

                GeometryReader { geo in
                    let s = min(geo.size.width / 360.0, geo.size.height / 180.0)
                    VStack(spacing: 2 * s) {
                        Text("\(time.formattedHour(use24Hour: settings.use24HourFormat)):\(time.formattedMinute)")
                            .font(.system(size: max(22, 46 * s), weight: .regular))
                            .monospacedDigit()
                            .foregroundStyle(.white)
                        if settings.showBatteryPill {
                            Text("\(battery.levelPercent)%")
                                .font(.system(size: max(8, 10 * s), weight: .medium, design: .monospaced))
                                .foregroundStyle(Color(red: 0.502, green: 0.322, blue: 1.0))
                        }
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            }
        }
    }
}

// MARK: - 6. Dala Monolith

struct DalaMonolithClockView: View {
    let time: ClockTimeSnapshot
    let battery: BatteryTelemetry
    let settings: DockSettings
    var animate: Bool = true
    let startDate: Date

    var body: some View {
        TimelineView(.animation(minimumInterval: animate ? (1.0 / 30.0) : 60.0)) { tl in
            let t = animate ? tl.date.timeIntervalSince(startDate) : 1.0
            GeometryReader { geo in
                let s = min(geo.size.width / 360.0, geo.size.height / 180.0)
                ZStack {
                    Color.black
                    Canvas { ctx, size in
                        let riverCount = 16
                        for i in 0..<riverCount {
                            let frac = Double(i) / Double(riverCount - 1)
                            let x = size.width * (0.12 + 0.76 * frac)
                            let y = size.height * 0.5 + CGFloat(sin(frac * 6.283 + t * 1.1) * 18.0) * s
                            let col = DalaRenderer.palette[i % DalaRenderer.palette.count].opacity(0.68)
                            DalaRenderer.drawPyramid(
                                in: &ctx,
                                center: CGPoint(x: x, y: y),
                                size: max(4, 7.5 * s),
                                rx: t * 0.7 + frac * 3.0,
                                ry: t * 0.9 + frac * 4.0,
                                color: col
                            )
                        }
                    }

                    HStack {
                        Text(time.formattedHour(use24Hour: settings.use24HourFormat))
                            .font(.system(size: max(36, 98 * s), weight: .regular))
                            .monospacedDigit()
                            .foregroundStyle(.white)
                            .offset(y: -14 * s)
                        Spacer()
                        Text(time.formattedMinute)
                            .font(.system(size: max(36, 98 * s), weight: .ultraLight))
                            .monospacedDigit()
                            .foregroundStyle(Color.white.opacity(0.92))
                            .offset(y: 14 * s)
                    }
                    .padding(.horizontal, 32 * s)
                }
            }
        }
    }
}
