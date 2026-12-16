import SwiftUI

struct PlayBlocksBrandLogo: View {
    var size: CGFloat = 44

    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: size * 0.32, style: .continuous)
                .fill(
                    LinearGradient(
                        colors: [Color(red: 0.97, green: 0.98, blue: 1.0), Color(red: 0.92, green: 0.94, blue: 0.98)],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                )

            HStack(spacing: size * 0.08) {
                RoundedRectangle(cornerRadius: size * 0.11, style: .continuous)
                    .fill(Color(red: 0.07, green: 0.09, blue: 0.14))
                    .frame(width: size * 0.29, height: size * 0.62)
                    .overlay {
                        Capsule()
                            .fill(Color.white)
                            .frame(width: size * 0.06, height: size * 0.30)
                    }

                VStack(spacing: size * 0.08) {
                    RoundedRectangle(cornerRadius: size * 0.10, style: .continuous)
                        .fill(Color(red: 0.72, green: 0.95, blue: 0.88))
                        .frame(width: size * 0.29, height: size * 0.27)
                        .overlay {
                            Image(systemName: "bolt.fill")
                                .font(.system(size: size * 0.15, weight: .bold))
                                .foregroundStyle(Color(red: 0.07, green: 0.09, blue: 0.14))
                        }

                    RoundedRectangle(cornerRadius: size * 0.10, style: .continuous)
                        .fill(Color(red: 0.98, green: 0.88, blue: 0.85))
                        .frame(width: size * 0.29, height: size * 0.27)
                        .overlay {
                            Capsule()
                                .fill(Color(red: 0.92, green: 0.36, blue: 0.26))
                                .frame(width: size * 0.14, height: size * 0.06)
                        }
                }
            }
        }
        .frame(width: size, height: size)
        .shadow(color: .black.opacity(0.25), radius: 8, y: 3)
    }
}

struct ChromeActionPill: View {
    let onLaunchNow: () -> Void
    let onOpenSettings: () -> Void

    var body: some View {
        HStack(spacing: 0) {
            Button(action: onLaunchNow) {
                Image(systemName: "bolt.fill")
                    .font(.system(size: 16, weight: .bold))
                    .foregroundStyle(Color(red: 0.09, green: 0.12, blue: 0.20))
                    .frame(width: 48, height: 42)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)

            Rectangle()
                .fill(Color(red: 0.09, green: 0.12, blue: 0.20).opacity(0.16))
                .frame(width: 1, height: 20)

            Button(action: onOpenSettings) {
                Image(systemName: "sparkles")
                    .font(.system(size: 15, weight: .bold))
                    .foregroundStyle(Color(red: 0.09, green: 0.12, blue: 0.20))
                    .frame(width: 48, height: 42)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
        }
        .background {
            Capsule(style: .continuous)
                .fill(
                    LinearGradient(
                        colors: [
                            Color.white.opacity(0.96),
                            Color(red: 0.90, green: 0.94, blue: 1.0).opacity(0.94),
                            Color(red: 0.99, green: 0.93, blue: 0.90).opacity(0.95)
                        ],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                )
        }
        .overlay {
            Capsule(style: .continuous)
                .strokeBorder(
                    LinearGradient(
                        colors: [Color.white, Color(red: 0.56, green: 0.42, blue: 1.0).opacity(0.55), Color(red: 1.0, green: 0.74, blue: 0.28).opacity(0.65)],
                        startPoint: .leading,
                        endPoint: .trailing
                    ),
                    lineWidth: 1.4
                )
        }
        .shadow(color: .black.opacity(0.28), radius: 10, y: 4)
    }
}
