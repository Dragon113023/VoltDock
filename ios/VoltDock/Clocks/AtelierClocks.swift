import SwiftUI

// MARK: - Shared Minimal Music Audio Visualizer Bar (Zero clutter, interactive tap to play/pause)

private struct AtelierAudioPulseView: View {
    let isPlaying: Bool
    let time: Double
    let accent: Color
    let scale: CGFloat

    var body: some View {
        HStack(spacing: max(2, 3 * scale)) {
            ForEach(0..<5, id: \.self) { i in
                let phase = time * 5.2 + Double(i) * 0.95
                let amp: CGFloat = isPlaying ? CGFloat(0.28 + 0.72 * abs(sin(phase))) : 0.25
                Capsule()
                    .fill(accent.opacity(isPlaying ? 0.92 : 0.45))
                    .frame(width: max(2, 2.6 * scale), height: max(4, 14 * scale * amp))
            }
        }
        .frame(height: max(8, 16 * scale))
    }
}

// MARK: - 7. 01 SOLSTICE (Optical Crystal Prism Refraction)

struct SolsticeClockView: View {
    let time: ClockTimeSnapshot
    let battery: BatteryTelemetry
    let settings: DockSettings
    let nowPlaying: NowPlayingInfo
    var animate: Bool = true
    let startDate: Date

    var body: some View {
        TimelineView(.animation(minimumInterval: animate ? (1.0 / 60.0) : 60.0)) { tl in
            let t = animate ? tl.date.timeIntervalSince(startDate) : 2.0
            let pulse = nowPlaying.isPlaying ? Float(0.5 + 0.5 * sin(t * 5.4)) : 0.0
            GeometryReader { geo in
                let s = min(geo.size.width / 360.0, geo.size.height / 180.0)
                ZStack {
                    Rectangle()
                        .fill(Color.black)
                        .colorEffect(
                            ShaderLibrary.solsticePrism(
                                .float2(Float(max(geo.size.width, 1)), Float(max(geo.size.height, 1))),
                                .float(Float(t)),
                                .float(pulse)
                            )
                        )

                    VStack(spacing: 4 * s) {
                        HStack(spacing: 12 * s) {
                            Text(time.formattedHour(use24Hour: settings.use24HourFormat))
                            Text(":")
                                .opacity(0.45)
                            Text(time.formattedMinute)
                        }
                        .font(.system(size: max(34, 96 * s), weight: .ultraLight, design: .default))
                        .monospacedDigit()
                        .tracking(-2 * s)
                        .foregroundStyle(Color.white.opacity(0.96))
                        .shadow(color: Color(red: 0.56, green: 0.80, blue: 1.0).opacity(0.45), radius: 14 * s)

                        HStack(spacing: 14 * s) {
                            if settings.showBatteryPill {
                                Text("\(battery.levelPercent)%")
                                    .font(.system(size: max(8, 11 * s), weight: .medium, design: .monospaced))
                                    .foregroundStyle(Color.white.opacity(0.68))
                            }
                            if settings.showSeconds {
                                Text(time.formattedSecond)
                                    .font(.system(size: max(8, 11 * s), weight: .light, design: .monospaced))
                                    .foregroundStyle(Color(red: 0.72, green: 0.88, blue: 1.0).opacity(0.75))
                            }
                            AtelierAudioPulseView(
                                isPlaying: nowPlaying.isPlaying,
                                time: t,
                                accent: Color(red: 0.78, green: 0.90, blue: 1.0),
                                scale: s
                            )
                        }
                    }
                }
            }
        }
    }
}

// MARK: - 8. 05 CORONA (Volumetric Solar Eclipse)

struct CoronaClockView: View {
    let time: ClockTimeSnapshot
    let battery: BatteryTelemetry
    let settings: DockSettings
    let nowPlaying: NowPlayingInfo
    var animate: Bool = true
    let startDate: Date

    var body: some View {
        TimelineView(.animation(minimumInterval: animate ? (1.0 / 60.0) : 60.0)) { tl in
            let t = animate ? tl.date.timeIntervalSince(startDate) : 3.2
            let pulse = nowPlaying.isPlaying ? Float(0.5 + 0.5 * sin(t * 4.6)) : 0.0
            GeometryReader { geo in
                let s = min(geo.size.width / 360.0, geo.size.height / 180.0)
                ZStack {
                    Rectangle()
                        .fill(Color.black)
                        .colorEffect(
                            ShaderLibrary.coronaEclipse(
                                .float2(Float(max(geo.size.width, 1)), Float(max(geo.size.height, 1))),
                                .float(Float(t)),
                                .float(Float(time.dayProgress)),
                                .float(pulse)
                            )
                        )

                    VStack(spacing: 3 * s) {
                        Text("\(time.formattedHour(use24Hour: settings.use24HourFormat)):\(time.formattedMinute)")
                            .font(.system(size: max(22, 46 * s), weight: .light, design: .default))
                            .monospacedDigit()
                            .tracking(1.5 * s)
                            .foregroundStyle(Color(red: 1.0, green: 0.96, blue: 0.90))
                        if settings.showBatteryPill {
                            Text("\(battery.levelPercent)%")
                                .font(.system(size: max(7, 10 * s), weight: .medium, design: .monospaced))
                                .foregroundStyle(Color(red: 1.0, green: 0.78, blue: 0.45).opacity(0.85))
                        }
                    }
                }
            }
        }
    }
}

// MARK: - 9. 06 OBELISK (Architectural Monoliths + Vertical Battery Light-Slit)

struct ObeliskClockView: View {
    let time: ClockTimeSnapshot
    let battery: BatteryTelemetry
    let settings: DockSettings
    var animate: Bool = true

    var body: some View {
        GeometryReader { geo in
            let s = min(geo.size.width / 360.0, geo.size.height / 180.0)
            let fill = CGFloat(max(0.06, min(1.0, Double(battery.levelPercent) / 100.0)))
            let hh = time.formattedHour(use24Hour: settings.use24HourFormat)
            let mm = time.formattedMinute

            ZStack {
                LinearGradient(
                    colors: [Color(red: 0.04, green: 0.045, blue: 0.055), Color.black],
                    startPoint: .topLeading,
                    endPoint: .bottomTrailing
                )

                HStack(spacing: 22 * s) {
                    Text(hh)
                        .font(.system(size: max(38, 108 * s), weight: .bold, design: .default))
                        .monospacedDigit()
                        .foregroundStyle(
                            LinearGradient(
                                colors: [Color(white: 0.96), Color(white: 0.56)],
                                startPoint: .topLeading,
                                endPoint: .bottomTrailing
                            )
                        )
                        .shadow(color: .black.opacity(0.85), radius: 12 * s, x: 8 * s, y: 10 * s)

                    // Sculpted architectural vertical battery light-slit
                    ZStack(alignment: .bottom) {
                        Capsule()
                            .fill(Color.white.opacity(0.08))
                        Capsule()
                            .fill(
                                LinearGradient(
                                    colors: [Color(red: 1.0, green: 0.86, blue: 0.62), Color(red: 0.98, green: 0.52, blue: 0.22)],
                                    startPoint: .top,
                                    endPoint: .bottom
                                )
                            )
                            .frame(height: 104 * s * fill)
                            .shadow(color: Color(red: 1.0, green: 0.66, blue: 0.28).opacity(0.7), radius: 10 * s)
                    }
                    .frame(width: max(3.5, 5.5 * s), height: 104 * s)

                    Text(mm)
                        .font(.system(size: max(38, 108 * s), weight: .bold, design: .default))
                        .monospacedDigit()
                        .foregroundStyle(
                            LinearGradient(
                                colors: [Color(white: 0.90), Color(white: 0.48)],
                                startPoint: .topLeading,
                                endPoint: .bottomTrailing
                            )
                        )
                        .shadow(color: .black.opacity(0.85), radius: 12 * s, x: 8 * s, y: 10 * s)
                }
            }
        }
    }
}

// MARK: - 10. 07 MERIDIAN (Sunlit Optical Pool Caustics)

struct MeridianClockView: View {
    let time: ClockTimeSnapshot
    let battery: BatteryTelemetry
    let settings: DockSettings
    let nowPlaying: NowPlayingInfo
    var animate: Bool = true
    let startDate: Date

    var body: some View {
        TimelineView(.animation(minimumInterval: animate ? (1.0 / 60.0) : 60.0)) { tl in
            let t = animate ? tl.date.timeIntervalSince(startDate) : 1.8
            let pulse = nowPlaying.isPlaying ? Float(0.5 + 0.5 * sin(t * 4.8)) : 0.0
            GeometryReader { geo in
                let s = min(geo.size.width / 360.0, geo.size.height / 180.0)
                ZStack {
                    Rectangle()
                        .fill(Color.black)
                        .colorEffect(
                            ShaderLibrary.meridianCaustics(
                                .float2(Float(max(geo.size.width, 1)), Float(max(geo.size.height, 1))),
                                .float(Float(t)),
                                .float(pulse)
                            )
                        )

                    VStack(spacing: 4 * s) {
                        Text("\(time.formattedHour(use24Hour: settings.use24HourFormat)) \(time.formattedMinute)")
                            .font(.system(size: max(34, 92 * s), weight: .light, design: .serif))
                            .monospacedDigit()
                            .foregroundStyle(Color.white.opacity(0.95))
                            .shadow(color: Color(red: 0.0, green: 0.20, blue: 0.30).opacity(0.65), radius: 12 * s, y: 4 * s)

                        if settings.showBatteryPill {
                            Text("\(battery.levelPercent)% · \(time.monthShort) \(time.dayOfMonth)")
                                .font(.system(size: max(8, 11 * s), weight: .medium, design: .monospaced))
                                .foregroundStyle(Color(red: 0.84, green: 0.98, blue: 1.0).opacity(0.86))
                        }
                    }
                }
            }
        }
    }
}

// MARK: - 11. 09 CHROMA (Floating Dichroic Thin-Film Glass Panes)

struct ChromaClockView: View {
    let time: ClockTimeSnapshot
    let battery: BatteryTelemetry
    let settings: DockSettings
    let nowPlaying: NowPlayingInfo
    var animate: Bool = true
    let startDate: Date

    var body: some View {
        TimelineView(.animation(minimumInterval: animate ? (1.0 / 60.0) : 60.0)) { tl in
            let t = animate ? tl.date.timeIntervalSince(startDate) : 2.5
            let pulse = nowPlaying.isPlaying ? Float(0.5 + 0.5 * sin(t * 5.0)) : 0.0
            GeometryReader { geo in
                let s = min(geo.size.width / 360.0, geo.size.height / 180.0)
                ZStack {
                    Rectangle()
                        .fill(Color.black)
                        .colorEffect(
                            ShaderLibrary.chromaDichroic(
                                .float2(Float(max(geo.size.width, 1)), Float(max(geo.size.height, 1))),
                                .float(Float(t)),
                                .float(pulse)
                            )
                        )

                    VStack(spacing: 4 * s) {
                        Text("\(time.formattedHour(use24Hour: settings.use24HourFormat)):\(time.formattedMinute)")
                            .font(.system(size: max(34, 92 * s), weight: .semibold, design: .rounded))
                            .monospacedDigit()
                            .foregroundStyle(Color.white.opacity(0.96))
                            .shadow(color: .black.opacity(0.45), radius: 10 * s)

                        HStack(spacing: 10 * s) {
                            if settings.showBatteryPill {
                                Text("\(battery.levelPercent)%")
                                    .font(.system(size: max(8, 11 * s), weight: .semibold, design: .monospaced))
                                    .foregroundStyle(Color.white.opacity(0.78))
                            }
                            AtelierAudioPulseView(isPlaying: nowPlaying.isPlaying, time: t, accent: .white, scale: s)
                        }
                    }
                }
            }
        }
    }
}

// MARK: - 12. 10 PENDULUM (Kinetic Swinging Disc with Optical Inversion)

struct PendulumClockView: View {
    let time: ClockTimeSnapshot
    let battery: BatteryTelemetry
    let settings: DockSettings
    var animate: Bool = true
    let startDate: Date

    var body: some View {
        TimelineView(.animation(minimumInterval: animate ? (1.0 / 60.0) : 60.0)) { tl in
            let t = animate ? tl.date.timeIntervalSince(startDate) : 0.4
            let swing = sin(t * .pi) // 1 Hz full pendulum arc
            GeometryReader { geo in
                let s = min(geo.size.width / 360.0, geo.size.height / 180.0)
                let discR = min(geo.size.width, geo.size.height) * 0.30
                let swingX = CGFloat(swing) * geo.size.width * 0.24
                let swingY = CGFloat(1.0 - cos(swing * 0.55)) * 22.0 * s
                let timeStr = "\(time.formattedHour(use24Hour: settings.use24HourFormat)):\(time.formattedMinute)"

                ZStack {
                    Color.black

                    // Base crisp white typography
                    Text(timeStr)
                        .font(.system(size: max(36, 98 * s), weight: .black, design: .default))
                        .monospacedDigit()
                        .tracking(-2 * s)
                        .foregroundStyle(.white)

                    // Pendulum arm + luminous optical disc inverting typography inside it
                    Path { p in
                        p.move(to: CGPoint(x: geo.size.width * 0.5, y: 0))
                        p.addLine(to: CGPoint(x: geo.size.width * 0.5 + swingX, y: geo.size.height * 0.5 + swingY))
                    }
                    .stroke(Color.white.opacity(0.22), lineWidth: max(1, 1.2 * s))

                    ZStack {
                        Circle()
                            .fill(Color(red: 0.98, green: 0.96, blue: 0.92))
                            .frame(width: discR * 2, height: discR * 2)
                            .offset(x: swingX, y: swingY)

                        Text(timeStr)
                            .font(.system(size: max(36, 98 * s), weight: .black, design: .default))
                            .monospacedDigit()
                            .tracking(-2 * s)
                            .foregroundStyle(.black)
                            .mask {
                                Circle()
                                    .frame(width: discR * 2, height: discR * 2)
                                    .offset(x: swingX, y: swingY)
                            }
                    }

                    if settings.showBatteryPill {
                        VStack {
                            Spacer()
                            Text("\(battery.levelPercent)%")
                                .font(.system(size: max(8, 10 * s), weight: .medium, design: .monospaced))
                                .foregroundStyle(Color.white.opacity(0.55))
                                .padding(.bottom, 10 * s)
                        }
                    }
                }
            }
        }
    }
}

// MARK: - 13. 11 SOLARI (3D Cylindrical Mechanical Roller Drums)

struct SolariClockView: View {
    let time: ClockTimeSnapshot
    let battery: BatteryTelemetry
    let settings: DockSettings
    var animate: Bool = true

    var body: some View {
        GeometryReader { geo in
            let s = min(geo.size.width / 360.0, geo.size.height / 180.0)
            let hVal = settings.use24HourFormat ? time.hour24 : time.hour12
            let digits = [hVal / 10, hVal % 10, time.minute / 10, time.minute % 10]

            ZStack {
                Color(red: 0.04, green: 0.04, blue: 0.045)
                HStack(spacing: 8 * s) {
                    drum(digit: digits[0], scale: s)
                    drum(digit: digits[1], scale: s)
                    Text(":")
                        .font(.system(size: max(20, 44 * s), weight: .bold, design: .monospaced))
                        .foregroundStyle(Color(red: 0.96, green: 0.42, blue: 0.16))
                    drum(digit: digits[2], scale: s)
                    drum(digit: digits[3], scale: s)

                    if settings.showSeconds {
                        secondsRoller(sec: time.second, frac: Double(time.millisecond) / 1000.0, scale: s)
                    }
                }
                .padding(.horizontal, 14 * s)
            }
        }
    }

    @ViewBuilder
    private func drum(digit: Int, scale s: CGFloat) -> some View {
        let prev = (digit + 9) % 10
        let next = (digit + 1) % 10
        ZStack {
            RoundedRectangle(cornerRadius: 12 * s, style: .continuous)
                .fill(
                    LinearGradient(
                        colors: [Color(white: 0.07), Color(white: 0.19), Color(white: 0.14), Color(white: 0.05)],
                        startPoint: .top,
                        endPoint: .bottom
                    )
                )
                .overlay {
                    RoundedRectangle(cornerRadius: 12 * s, style: .continuous)
                        .strokeBorder(Color.white.opacity(0.10), lineWidth: max(0.8, 1.0 * s))
                }

            VStack(spacing: 2 * s) {
                Text("\(prev)")
                    .font(.system(size: max(10, 20 * s), weight: .semibold, design: .monospaced))
                    .foregroundStyle(Color.white.opacity(0.18))
                Text("\(digit)")
                    .font(.system(size: max(24, 56 * s), weight: .bold, design: .monospaced))
                    .foregroundStyle(Color(white: 0.96))
                    .contentTransition(.numericText())
                Text("\(next)")
                    .font(.system(size: max(10, 20 * s), weight: .semibold, design: .monospaced))
                    .foregroundStyle(Color.white.opacity(0.18))
            }
        }
        .frame(width: 58 * s, height: 118 * s)
    }

    @ViewBuilder
    private func secondsRoller(sec: Int, frac: Double, scale s: CGFloat) -> some View {
        let prev = (sec + 59) % 60
        let next = (sec + 1) % 60
        ZStack {
            RoundedRectangle(cornerRadius: 10 * s, style: .continuous)
                .fill(
                    LinearGradient(
                        colors: [Color(red: 0.12, green: 0.04, blue: 0.02), Color(red: 0.24, green: 0.08, blue: 0.04), Color(red: 0.08, green: 0.03, blue: 0.02)],
                        startPoint: .top,
                        endPoint: .bottom
                    )
                )
            VStack(spacing: 4 * s) {
                Text(String(format: "%02d", prev))
                    .font(.system(size: max(8, 13 * s), weight: .medium, design: .monospaced))
                    .foregroundStyle(Color(red: 1.0, green: 0.62, blue: 0.36).opacity(0.28))
                Text(String(format: "%02d", sec))
                    .font(.system(size: max(13, 24 * s), weight: .bold, design: .monospaced))
                    .foregroundStyle(Color(red: 1.0, green: 0.56, blue: 0.24))
                Text(String(format: "%02d", next))
                    .font(.system(size: max(8, 13 * s), weight: .medium, design: .monospaced))
                    .foregroundStyle(Color(red: 1.0, green: 0.62, blue: 0.36).opacity(0.28))
            }
            .offset(y: CGFloat(-frac * 10.0) * s)
        }
        .frame(width: 44 * s, height: 96 * s)
        .clipped()
    }
}

// MARK: - 14. 14 SILK (Billowing 3D Acoustic Silk Drapery)

struct SilkClockView: View {
    let time: ClockTimeSnapshot
    let battery: BatteryTelemetry
    let settings: DockSettings
    let nowPlaying: NowPlayingInfo
    var animate: Bool = true
    let startDate: Date

    var body: some View {
        TimelineView(.animation(minimumInterval: animate ? (1.0 / 60.0) : 60.0)) { tl in
            let t = animate ? tl.date.timeIntervalSince(startDate) : 1.2
            let pulse = nowPlaying.isPlaying ? Float(0.5 + 0.5 * sin(t * 5.6)) : 0.0
            GeometryReader { geo in
                let s = min(geo.size.width / 360.0, geo.size.height / 180.0)
                ZStack {
                    Rectangle()
                        .fill(Color.black)
                        .colorEffect(
                            ShaderLibrary.silkAcoustic(
                                .float2(Float(max(geo.size.width, 1)), Float(max(geo.size.height, 1))),
                                .float(Float(t)),
                                .float(pulse)
                            )
                        )

                    VStack(spacing: 5 * s) {
                        Text("\(time.formattedHour(use24Hour: settings.use24HourFormat)):\(time.formattedMinute)")
                            .font(.system(size: max(36, 94 * s), weight: .thin, design: .serif))
                            .monospacedDigit()
                            .foregroundStyle(Color(red: 1.0, green: 0.96, blue: 0.92))
                            .shadow(color: Color.black.opacity(0.45), radius: 14 * s, y: 4 * s)

                        HStack(spacing: 12 * s) {
                            if settings.showBatteryPill {
                                Text("\(battery.levelPercent)%")
                                    .font(.system(size: max(8, 11 * s), weight: .light, design: .monospaced))
                                    .foregroundStyle(Color(red: 0.96, green: 0.84, blue: 0.76).opacity(0.85))
                            }
                            AtelierAudioPulseView(
                                isPlaying: nowPlaying.isPlaying,
                                time: t,
                                accent: Color(red: 0.98, green: 0.82, blue: 0.68),
                                scale: s
                            )
                        }
                    }
                }
            }
        }
    }
}
