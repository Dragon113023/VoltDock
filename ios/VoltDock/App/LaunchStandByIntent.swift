import AppIntents

/// Exposes "Launch VoltDock StandBy" to the iOS Shortcuts app so users can create a personal
/// automation: "When iPhone Is Connected to Power -> Launch VoltDock StandBy" (zero Mac needed).
struct LaunchVoltDockStandByIntent: AppIntent {
    static var title: LocalizedStringResource = "Launch VoltDock StandBy"
    static var description = IntentDescription("Opens VoltDock directly into full-screen charging StandBy clock mode.")
    static var openAppWhenRun: Bool = true

    @MainActor
    func perform() async throws -> some IntentResult {
        VoltDockAppState.shared.launchStandBy()
        return .result()
    }
}

struct VoltDockShortcuts: AppShortcutsProvider {
    static var appShortcuts: [AppShortcut] {
        AppShortcut(
            intent: LaunchVoltDockStandByIntent(),
            phrases: [
                "Launch \(.applicationName) StandBy",
                "Open \(.applicationName) clock"
            ],
            shortTitle: "Launch StandBy",
            systemImageName: "bolt.circle.fill"
        )
    }
}
