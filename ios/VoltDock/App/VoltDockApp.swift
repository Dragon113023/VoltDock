import SwiftUI
import UIKit

final class VoltDockAppDelegate: NSObject, UIApplicationDelegate {
    static var orientationLock: UIInterfaceOrientationMask = .allButUpsideDown

    func application(
        _ application: UIApplication,
        supportedInterfaceOrientationsFor window: UIWindow?
    ) -> UIInterfaceOrientationMask {
        VoltDockAppDelegate.orientationLock
    }
}

@main
struct VoltDockApp: App {
    @UIApplicationDelegateAdaptor(VoltDockAppDelegate.self) private var appDelegate
    @State private var appState = VoltDockAppState.shared

    var body: some Scene {
        WindowGroup {
            MainShellView(appState: appState)
                .preferredColorScheme(.dark)
        }
    }
}
