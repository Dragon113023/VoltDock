import SwiftUI

// MARK: - 1. Neon Pop

struct NeonPopClockView: View {
    let time: ClockTimeSnapshot
    let settings: DockSettings
    var animate: Bool = true

    var body: some View {
        GeometryReader { geo in
            let s = min(geo.size.width / 360.0, geo.size.height / 180.0)
            let hh = time.formattedHour(use24Hour: settings.use24HourFormat)
            let mm = time.formattedMinute

            ZStack {
                Color.black
                VStack(spacing: 4 * s) {
                    if settings.showDate {
                        Text("\(time.weekdayShort) · \(time.monthShort) \(time.dayOfMonth)")
                            .font(.system(size: max(9, 13 * s), weight: .bold, design: .rounded))
                            .tracking(2.2 * s)
                            .foregroundStyle(Color(red: 1.0, green: 0.72, blue: 0.16))
                    }
                    HStack(spacing: 4 * s) {
                        Text(hh)
                            .font(.system(size: max(36, 108 * s), weight: .black, design: .rounded))
                            .monospacedDigit()
                            .foregroundStyle(
                                LinearGradient(
                                    colors: [Color(red: 1.0, green: 0.36, blue: 0.56), Color(red: 1.0, green: 0.62, blue: 0.24)],
                                    startPoint: .top,
                                    endPoint: .bottom
                                )
                            )
                        Text(":")
                            .font(.system(size: max(30, 88 * s), weight: .black, design: .rounded))
                            .foregroundStyle(Color.white.opacity((animate && time.second % 2 == 1) ? 0.32 : 0.92))
                            .offset(y: -6 * s)
                        Text(mm)
                            .font(.system(size: max(36, 108 * s), weight: .black, design: .rounded))
                            .monospacedDigit()
                            .foregroundStyle(
                                LinearGradient(
                                    colors: [Color(red: 0.36, green: 0.88, blue: 1.0), Color(red: 0.50, green: 0.34, blue: 1.0)],
                                    startPoint: .top,
                                    endPoint: .bottom
                                )
                            )
                    }
                    .minimumScaleFactor(0.4)
                    .lineLimit(1)
                }
                .padding(.horizontal, 12 * s)
            }
        }
    }
}

// MARK: - 2. Retro Flip

struct RetroFlipClockView: View {
    let time: ClockTimeSnapshot
    let settings: DockSettings
    var animate: Bool = true

    var body: some View {
        GeometryReader { geo in
            let s = min(geo.size.width / 360.0, geo.size.height / 180.0)
            let hh = time.formattedHour(use24Hour: settings.use24HourFormat)
            let mm = time.formattedMinute

            ZStack {
                Color(red: 0.03, green: 0.03, blue: 0.04)
                VStack(spacing: 10 * s) {
                    if settings.showDate {
                        Text("\(time.weekdayShort) · \(time.monthShort) \(time.dayOfMonth)")
                            .font(.system(size: max(8, 11 * s), weight: .semibold, design: .monospaced))
                            .tracking(1.6 * s)
                            .foregroundStyle(Color.white.opacity(0.55))
                    }
                    HStack(spacing: 12 * s) {
                        flipCard(text: hh, scale: s, badge: settings.use24HourFormat ? nil : (time.isAm ? "AM" : "PM"))
                        flipCard(text: mm, scale: s, badge: settings.showSeconds ? time.formattedSecond : nil)
                    }
                }
                .padding(12 * s)
            }
        }
    }

    @ViewBuilder
    private func flipCard(text: String, scale s: CGFloat, badge: String?) -> some View {
        ZStack {
            RoundedRectangle(cornerRadius: 18 * s, style: .continuous)
                .fill(
                    LinearGradient(
                        colors: [Color(white: 0.14), Color(white: 0.09)],
                        startPoint: .top,
                        endPoint: .bottom
                    )
                )
                .overlay {
                    RoundedRectangle(cornerRadius: 18 * s, style: .continuous)
                        .strokeBorder(Color.white.opacity(0.10), lineWidth: max(0.8, 1.0 * s))
                }

            Text(text)
                .font(.system(size: max(34, 88 * s), weight: .bold, design: .rounded))
                .monospacedDigit()
                .foregroundStyle(Color(white: 0.94))
                .contentTransition(.numericText())

            // Mechanical split-flap hinge line
            Rectangle()
                .fill(Color.black.opacity(0.85))
                .frame(height: max(1.5, 2.6 * s))

            if let badge {
                VStack {
                    Spacer()
                    HStack {
                        Spacer()
                        Text(badge)
                            .font(.system(size: max(7, 10 * s), weight: .bold, design: .monospaced))
                            .foregroundStyle(Color.white.opacity(0.52))
                            .padding(8 * s)
                    }
                }
            }
        }
        .frame(width: 136 * s, height: 124 * s)
    }
}

// MARK: - 3. Nothing Dot Matrix

struct NothingDotMatrixClockView: View {
    let time: ClockTimeSnapshot
    let battery: BatteryTelemetry
    let settings: DockSettings
    var animate: Bool = true

    private static let digits: [[UInt8]] = [
        [0b01110, 0b10001, 0b10011, 0b10101, 0b11001, 0b10001, 0b01110], // 0
        [0b00100, 0b01100, 0b00100, 0b00100, 0b00100, 0b00100, 0b01110], // 1
        [0b01110, 0b10001, 0b00001, 0b00110, 0b01000, 0b10000, 0b11111], // 2
        [0b01110, 0b10001, 0b00001, 0b00110, 0b00001, 0b10001, 0b01110], // 3
        [0b00010, 0b00110, 0b01010, 0b10010, 0b11111, 0b00010, 0b00010], // 4
        [0b11111, 0b10000, 0b11110, 0b00001, 0b00001, 0b10001, 0b01110], // 5
        [0b00110, 0b01000, 0b10000, 0b11110, 0b10001, 0b10001, 0b01110], // 6
        [0b11111, 0b00001, 0b00010, 0b00100, 0b01000, 0b01000, 0b01000], // 7
        [0b01110, 0b10001, 0b10001, 0b01110, 0b10001, 0b10001, 0b01110], // 8
        [0b01110, 0b10001, 0b10001, 0b01111, 0b00001, 0b00010, 0b01100]  // 9
    ]

    var body: some View {
        Canvas { ctx, size in
            ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .color(.black))

            let hVal = settings.use24HourFormat ? time.hour24 : time.hour12
            let d0 = hVal / 10
            let d1 = hVal % 10
            let d2 = time.minute / 10
            let d3 = time.minute % 10

            let totalCols = 5 + 1 + 5 + 3 + 5 + 1 + 5 // 25 cols
            let totalRows = 7
            let cell = min((size.width * 0.80) / CGFloat(totalCols), (size.height * 0.54) / CGFloat(totalRows))
            let gridW = CGFloat(totalCols) * cell
            let gridH = CGFloat(totalRows) * cell
            let startX = (size.width - gridW) * 0.5
            let startY = (size.height - gridH) * 0.48
            let dotR = cell * 0.36

            let offsets = [0, 6, 14, 20]
            let vals = [d0, d1, d2, d3]
            for (idx, digit) in vals.enumerated() {
                let rows = Self.digits[max(0, min(9, digit))]
                for r in 0..<7 {
                    for c in 0..<5 {
                        let on = ((rows[r] >> (4 - c)) & 1) == 1
                        let cx = startX + (CGFloat(offsets[idx] + c) + 0.5) * cell
                        let cy = startY + (CGFloat(r) + 0.5) * cell
                        let rect = CGRect(x: cx - dotR, y: cy - dotR, width: dotR * 2, height: dotR * 2)
                        ctx.fill(
                            Path(ellipseIn: rect),
                            with: .color(on ? .white : Color.white.opacity(0.08))
                        )
                    }
                }
            }

            // Red Nothing-signature pulsing colon dots
            let colonOn = !animate || (time.second % 2 == 0)
            for row in [2, 4] {
                let cx = startX + 12.5 * cell
                let cy = startY + (CGFloat(row) + 0.5) * cell
                let rect = CGRect(x: cx - dotR, y: cy - dotR, width: dotR * 2, height: dotR * 2)
                ctx.fill(
                    Path(ellipseIn: rect),
                    with: .color(colonOn ? Color(red: 0.94, green: 0.14, blue: 0.16) : Color.white.opacity(0.12))
                )
            }

            // Bottom circular battery dot bar
            if settings.showBatteryPill {
                let barDots = 20
                let lit = Int((Double(battery.levelPercent) / 100.0 * Double(barDots)).rounded())
                let bCell = gridW / CGFloat(barDots)
                let bR = min(dotR * 0.65, bCell * 0.28)
                let by = startY + gridH + cell * 1.45
                for i in 0..<barDots {
                    let cx = startX + (CGFloat(i) + 0.5) * bCell
                    let rect = CGRect(x: cx - bR, y: by - bR, width: bR * 2, height: bR * 2)
                    let col: Color = i < lit
                        ? (battery.isCharging ? Color(red: 0.94, green: 0.14, blue: 0.16) : Color.white.opacity(0.85))
                        : Color.white.opacity(0.12)
                    ctx.fill(Path(ellipseIn: rect), with: .color(col))
                }
            }
        }
    }
}
