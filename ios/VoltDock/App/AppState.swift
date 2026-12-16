import CoreMotion
import MediaPlayer
import Observation
import SwiftUI
import UIKit

// MARK: - Clock Style Catalog (1:1 parity with Android VoltDock's 14 curated faces)

enum ClockStyle: String, CaseIterable, Identifiable, Codable {
    case neonPop = "neon_pop"
    case retroFlip = "retro_flip"
    case nothingDotMatrix = "nothing_dot_matrix"
    case dalaConstellation = "dala_constellation"
    case dalaOrbital = "dala_orbital"
    case dalaMonolith = "dala_monolith"
    case solstice = "solstice"
    case corona = "corona"
    case obelisk = "obelisk"
    case meridian = "meridian"
    case chroma = "chroma"
    case pendulum = "pendulum"
    case solari = "solari"
    case silk = "silk"

    var id: String { rawValue }

    var displayName: String {
        switch self {
        case .neonPop: return "Neon Pop"
        case .retroFlip: return "Retro Flip"
        case .nothingDotMatrix: return "Nothing Matrix"
        case .dalaConstellation: return "Dala Constellation"
        case .dalaOrbital: return "Dala Orbital"
        case .dalaMonolith: return "Dala Monolith"
        case .solstice: return "Solstice"
        case .corona: return "Corona"
        case .obelisk: return "Obelisk"
        case .meridian: return "Meridian"
        case .chroma: return "Chroma"
        case .pendulum: return "Pendulum"
        case .solari: return "Solari"
        case .silk: return "Silk"
        }
    }

    var subtitle: String {
        switch self {
        case .neonPop: return "Bold vibrant dual-tone numerals"
        case .retroFlip: return "Tactile 3D split-flap mechanical clock"
        case .nothingDotMatrix: return "Industrial circular dot-matrix display"
        case .dalaConstellation: return "3D glowing pyramid nebula on pure black"
        case .dalaOrbital: return "60-pyramid orbital dial"
        case .dalaMonolith: return "Staggered numerals & pyramid energy river"
        case .solstice: return "Optical crystal prism chromatic refraction"
        case .corona: return "Volumetric solar eclipse 24h atmospheric light"
        case .obelisk: return "Architectural monoliths & battery light-slit"
        case .meridian: return "Sunlit optical pool caustics"
        case .chroma: return "Floating dichroic thin-film glass panes"
        case .pendulum: return "Kinetic disc with optical text inversion"
        case .solari: return "3D cylindrical mechanical roller drums"
        case .silk: return "Billowing 3D acoustic silk drapery"
        }
    }
}

// MARK: - Persisted Preferences

struct DockSettings: Codable, Equatable {
    var selectedClock: ClockStyle = .solstice
    var use24HourFormat: Bool = true
    var showSeconds: Bool = true
    var showDate: Bool = true
    var showBatteryPill: Bool = true
    var autoExitOnUnplug: Bool = true
    var oledBurnInProtection: Bool = true
    var nightRedMode: Bool = false
    var autoNightSchedule: Bool = false
    var proximityDimEnabled: Bool = true
    var lockStandByLandscape: Bool = true
    var standbyBrightness: Double = -1.0 // -1 means follow system
    var nightBrightness: Double = 0.10
}

// MARK: - Time, Battery & Media Models

struct ClockTimeSnapshot: Equatable {
    let date: Date
    let hour24: Int
    let hour12: Int
    let minute: Int
    let second: Int
    let millisecond: Int
    let isAm: Bool
    let weekdayShort: String
    let monthShort: String
    let dayOfMonth: Int

    static func now(_ date: Date = Date()) -> ClockTimeSnapshot {
        let cal = Calendar.current
        let comps = cal.dateComponents([.hour, .minute, .second, .nanosecond, .day, .weekday, .month], from: date)
        let h24 = comps.hour ?? 0
        let h12Raw = h24 % 12
        let h12 = h12Raw == 0 ? 12 : h12Raw
        let weekdays = ["SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT"]
        let months = ["JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC"]
        let wdIdx = max(0, min(6, (comps.weekday ?? 1) - 1))
        let mIdx = max(0, min(11, (comps.month ?? 1) - 1))

        return ClockTimeSnapshot(
            date: date,
            hour24: h24,
            hour12: h12,
            minute: comps.minute ?? 0,
            second: comps.second ?? 0,
            millisecond: (comps.nanosecond ?? 0) / 1_000_000,
            isAm: h24 < 12,
            weekdayShort: weekdays[wdIdx],
            monthShort: months[mIdx],
            dayOfMonth: comps.day ?? 1
        )
    }

    func formattedHour(use24Hour: Bool) -> String {
        String(format: "%02d", use24Hour ? hour24 : hour12)
    }

    var formattedMinute: String { String(format: "%02d", minute) }
    var formattedSecond: String { String(format: "%02d", second) }
    var dayProgress: Double {
        (Double(hour24) * 3600.0 + Double(minute) * 60.0 + Double(second)) / 86400.0
    }
}

struct BatteryTelemetry: Equatable {
    var levelPercent: Int = 100
    var isCharging: Bool = false
    var isFull: Bool = false
    var isLowPowerMode: Bool = false

    var statusLabel: String {
        if isFull { return "Fully charged" }
        if isCharging { return "Charging" }
        if isLowPowerMode { return "Low Power" }
        return "On battery"
    }
}

struct NowPlayingInfo: Equatable {
    var isPlaying: Bool = false
    var title: String = ""
    var artist: String = ""
}

enum VoltDockTab: Int, CaseIterable, Identifiable {
    case home = 0
    case themes = 1
    case settings = 2

    var id: Int { rawValue }

    var label: String {
        switch self {
        case .home: return "Home"
        case .themes: return "Themes"
        case .settings: return "Settings"
        }
    }

    var systemImage: String {
        switch self {
        case .home: return "house.fill"
        case .themes: return "paintpalette.fill"
        case .settings: return "slider.horizontal.3"
        }
    }
}

// MARK: - Central Application Store

@Observable
final class VoltDockAppState {
    static let shared = VoltDockAppState()

    var selectedTab: VoltDockTab = .home
    var isStandByPresented: Bool = false
    var settings: DockSettings {
        didSet { saveSettings() }
    }
    var battery: BatteryTelemetry = BatteryTelemetry()
    var gravity: CGVector = CGVector(dx: 0.0, dy: 1.0)
    var sloshEnergy: Double = 0.0
    var isProximityCovered: Bool = false
    var nowPlaying: NowPlayingInfo = NowPlayingInfo()

    /// Reference epoch for phase-locked Orion Nebula + Liquid Glass Metal shaders.
    let shaderStartDate: Date = Date()

    private let settingsKey = "voltdock.ios.settings.v1"
    private let motionManager = CMMotionManager()
    private var previousGravity: CGVector = CGVector(dx: 0.0, dy: 1.0)
    private var observers: [NSObjectProtocol] = []

    init() {
        if let data = UserDefaults.standard.data(forKey: settingsKey),
           let decoded = try? JSONDecoder().decode(DockSettings.self, from: data) {
            self.settings = decoded
        } else {
            self.settings = DockSettings()
        }
        startBatteryMonitoring()
        startGravityMonitoring()
        startNowPlayingMonitoring()
    }

    deinit {
        for token in observers {
            NotificationCenter.default.removeObserver(token)
        }
        motionManager.stopDeviceMotionUpdates()
    }

    var isNightRedActive: Bool {
        if settings.nightRedMode { return true }
        if settings.autoNightSchedule {
            let hour = Calendar.current.component(.hour, from: Date())
            return hour >= 23 || hour < 6
        }
        return false
    }

    func launchStandBy() {
        isStandByPresented = true
    }

    func dismissStandBy() {
        isStandByPresented = false
    }

    func setProximityMonitoring(enabled: Bool) {
        UIDevice.current.isProximityMonitoringEnabled = enabled && settings.proximityDimEnabled
        if !enabled {
            isProximityCovered = false
        }
    }

    func toggleMusicPlayback() {
        let player = MPMusicPlayerController.systemMusicPlayer
        if player.playbackState == .playing {
            player.pause()
        } else {
            player.play()
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.15) { [weak self] in
            self?.refreshNowPlaying()
        }
    }

    func skipToNextTrack() {
        MPMusicPlayerController.systemMusicPlayer.skipToNextItem()
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.2) { [weak self] in
            self?.refreshNowPlaying()
        }
    }

    private func saveSettings() {
        if let data = try? JSONEncoder().encode(settings) {
            UserDefaults.standard.set(data, forKey: settingsKey)
        }
    }

    private func startBatteryMonitoring() {
        let device = UIDevice.current
        device.isBatteryMonitoringEnabled = true
        refreshBattery()

        let nc = NotificationCenter.default
        observers.append(
            nc.addObserver(forName: UIDevice.batteryLevelDidChangeNotification, object: nil, queue: .main) { [weak self] _ in
                self?.refreshBattery()
            }
        )
        observers.append(
            nc.addObserver(forName: UIDevice.batteryStateDidChangeNotification, object: nil, queue: .main) { [weak self] _ in
                guard let self else { return }
                let wasCharging = self.battery.isCharging || self.battery.isFull
                self.refreshBattery()
                let isNowCharging = self.battery.isCharging || self.battery.isFull
                if wasCharging && !isNowCharging && self.settings.autoExitOnUnplug && self.isStandByPresented {
                    self.isStandByPresented = false
                }
            }
        )
        observers.append(
            nc.addObserver(forName: .NSProcessInfoPowerStateDidChange, object: nil, queue: .main) { [weak self] _ in
                self?.refreshBattery()
            }
        )
        observers.append(
            nc.addObserver(forName: UIDevice.proximityStateDidChangeNotification, object: nil, queue: .main) { [weak self] _ in
                self?.isProximityCovered = UIDevice.current.proximityState
            }
        )
    }

    private func refreshBattery() {
        let device = UIDevice.current
        let rawLevel = device.batteryLevel
        // On iOS Simulator batteryLevel is -1.0; show a clean 86% preview value there.
        let pct = rawLevel < 0 ? 86 : Int((rawLevel * 100.0).rounded())
        let state = device.batteryState
        battery = BatteryTelemetry(
            levelPercent: max(0, min(100, pct)),
            isCharging: state == .charging,
            isFull: state == .full,
            isLowPowerMode: ProcessInfo.processInfo.isLowPowerModeEnabled
        )
    }

    private func startGravityMonitoring() {
        guard motionManager.isDeviceMotionAvailable else { return }
        motionManager.deviceMotionUpdateInterval = 1.0 / 60.0
        motionManager.startDeviceMotionUpdates(to: .main) { [weak self] motion, _ in
            guard let self, let g = motion?.gravity else { return }
            // Map CoreMotion gravity (y points up in portrait) to screen-space downward vector (y points down)
            let sx = CGFloat(g.x)
            let sy = CGFloat(-g.y)
            let mag = hypot(sx, sy)
            let target = mag > 0.12 ? CGVector(dx: sx / mag, dy: sy / mag) : CGVector(dx: 0.0, dy: 1.0)
            let delta = hypot(target.dx - self.previousGravity.dx, target.dy - self.previousGravity.dy)
            self.previousGravity = target

            // Low-pass smooth gravity & damped slosh energy
            self.gravity = CGVector(
                dx: self.gravity.dx * 0.84 + target.dx * 0.16,
                dy: self.gravity.dy * 0.84 + target.dy * 0.16
            )
            self.sloshEnergy = min(1.0, max(0.0, self.sloshEnergy * 0.92 + Double(delta) * 2.4))
        }
    }

    private func startNowPlayingMonitoring() {
        refreshNowPlaying()
        let nc = NotificationCenter.default
        observers.append(
            nc.addObserver(forName: .MPMusicPlayerControllerPlaybackStateDidChange, object: nil, queue: .main) { [weak self] _ in
                self?.refreshNowPlaying()
            }
        )
        observers.append(
            nc.addObserver(forName: .MPMusicPlayerControllerNowPlayingItemDidChange, object: nil, queue: .main) { [weak self] _ in
                self?.refreshNowPlaying()
            }
        )
    }

    private func refreshNowPlaying() {
        guard MPMediaLibrary.authorizationStatus() == .authorized else {
            nowPlaying = NowPlayingInfo(isPlaying: false, title: "", artist: "")
            return
        }
        let player = MPMusicPlayerController.systemMusicPlayer
        let item = player.nowPlayingItem
        nowPlaying = NowPlayingInfo(
            isPlaying: player.playbackState == .playing,
            title: item?.title ?? "",
            artist: item?.artist ?? ""
        )
    }
}
