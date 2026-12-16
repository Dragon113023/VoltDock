import SwiftUI

struct VoltDockClockFace: View {
    let style: ClockStyle
    let time: ClockTimeSnapshot
    let battery: BatteryTelemetry
    let settings: DockSettings
    let nowPlaying: NowPlayingInfo
    let startDate: Date
    var animate: Bool = true
    var nightRedIntensity: Float = 0.0

    var body: some View {
        clockContent
            .colorEffect(
                ShaderLibrary.nightRedFilter(.float(nightRedIntensity)),
                isEnabled: nightRedIntensity > 0.01
            )
    }

    @ViewBuilder
    private var clockContent: some View {
        switch style {
        case .neonPop:
            NeonPopClockView(time: time, settings: settings, animate: animate)
        case .retroFlip:
            RetroFlipClockView(time: time, settings: settings, animate: animate)
        case .nothingDotMatrix:
            NothingDotMatrixClockView(time: time, battery: battery, settings: settings, animate: animate)
        case .dalaConstellation:
            DalaConstellationClockView(time: time, battery: battery, settings: settings, animate: animate, startDate: startDate)
        case .dalaOrbital:
            DalaOrbitalClockView(time: time, battery: battery, settings: settings, animate: animate, startDate: startDate)
        case .dalaMonolith:
            DalaMonolithClockView(time: time, battery: battery, settings: settings, animate: animate, startDate: startDate)
        case .solstice:
            SolsticeClockView(time: time, battery: battery, settings: settings, nowPlaying: nowPlaying, animate: animate, startDate: startDate)
        case .corona:
            CoronaClockView(time: time, battery: battery, settings: settings, nowPlaying: nowPlaying, animate: animate, startDate: startDate)
        case .obelisk:
            ObeliskClockView(time: time, battery: battery, settings: settings, animate: animate)
        case .meridian:
            MeridianClockView(time: time, battery: battery, settings: settings, nowPlaying: nowPlaying, animate: animate, startDate: startDate)
        case .chroma:
            ChromaClockView(time: time, battery: battery, settings: settings, nowPlaying: nowPlaying, animate: animate, startDate: startDate)
        case .pendulum:
            PendulumClockView(time: time, battery: battery, settings: settings, animate: animate, startDate: startDate)
        case .solari:
            SolariClockView(time: time, battery: battery, settings: settings, animate: animate)
        case .silk:
            SilkClockView(time: time, battery: battery, settings: settings, nowPlaying: nowPlaying, animate: animate, startDate: startDate)
        }
    }
}
