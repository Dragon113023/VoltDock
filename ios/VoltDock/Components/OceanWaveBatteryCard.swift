import SwiftUI

struct OceanWaveBatteryCard: View {
    let battery: BatteryTelemetry
    let gravity: CGVector
    let sloshEnergy: Double
    let startDate: Date
    var cornerRadius: CGFloat = 34.0

    var body: some View {
        ZStack(alignment: .topLeading) {
            GeometryReader { geo in
                TimelineView(.animation(minimumInterval: 1.0 / 60.0)) { timeline in
                    let elapsed = Float(timeline.date.timeIntervalSince(startDate))
                    let fill = Float(max(0.05, min(1.0, Double(battery.levelPercent) / 100.0)))
                    Rectangle()
                        .fill(Color.white)
                        .colorEffect(
                            ShaderLibrary.oceanWaveBattery(
                                .float2(Float(max(geo.size.width, 1)), Float(max(geo.size.height, 1))),
                                .float(elapsed),
                                .float(fill),
                                .float(Float(cornerRadius)),
                                .float2(Float(gravity.dx), Float(gravity.dy)),
                                .float(Float(sloshEnergy))
                            )
                        )
                }
            }

            VStack(alignment: .leading, spacing: 6) {
                HStack(spacing: 5) {
                    Image(systemName: battery.isCharging ? "bolt.fill" : "bolt")
                        .font(.system(size: 12, weight: .bold))
                        .foregroundStyle(Color(red: 0.05, green: 0.14, blue: 0.24))
                    Text("Battery & Power")
                        .font(.system(size: 12.5, weight: .semibold))
                        .foregroundStyle(Color(red: 0.06, green: 0.14, blue: 0.24))
                        .lineLimit(1)
                }

                Spacer(minLength: 4)

                Text("\(battery.levelPercent)%")
                    .font(.system(size: 32, weight: .semibold, design: .rounded))
                    .monospacedDigit()
                    .tracking(-1.2)
                    .foregroundStyle(Color(red: 0.04, green: 0.09, blue: 0.16))

                Text(battery.statusLabel)
                    .font(.system(size: 12, weight: .medium))
                    .foregroundStyle(Color(red: 0.06, green: 0.15, blue: 0.24).opacity(0.85))
            }
            .padding(18)
        }
        .frame(height: 156)
        .clipShape(RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
    }
}
