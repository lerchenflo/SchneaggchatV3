import ComposeApp
import Foundation
import SwiftUI
import UIKit

public class AppUpdateChecker {
    public static func checkForUpdate() {
        guard let info = Bundle.main.infoDictionary,
              let currentVersion = info["CFBundleShortVersionString"] as? String,
              let bundleId = Bundle.main.bundleIdentifier else { return }
        
        let urlString = "https://itunes.apple.com/lookup?bundleId=\(bundleId)&t=\(Int(Date().timeIntervalSince1970))"
        guard let url = URL(string: urlString) else { return }
        
        URLSession.shared.dataTask(with: url) { data, response, error in
            if error != nil {
                return
            }
            
            guard let httpResponse = response as? HTTPURLResponse,
                  httpResponse.statusCode == 200,
                  let data = data else { return }
            
            guard let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
                  let results = json["results"] as? [[String: Any]],
                  results.count > 0 else { return }
            
            let firstResult = results[0]
            
            guard let latestVersion = firstResult["version"] as? String,
                  let appStoreURL = firstResult["trackViewUrl"] as? String else { return }
            
            let comparisonResult = latestVersion.compare(currentVersion, options: .numeric)
            print("🔍 [AppUpdateChecker] Version comparison - Latest: '\(latestVersion)' vs Current: '\(currentVersion)' - Result: \(comparisonResult)")
            
            if comparisonResult == .orderedDescending {
                showUpdateSuggestionPopUp(appStoreURL: appStoreURL)
            }
        }.resume()
    }

    /// The user's choice is not stored, so the popup comes back on every app start.
    private static func showUpdateSuggestionPopUp(appStoreURL: String) {
        Task { @MainActor in
            guard let texts = try? await UpdatePopupTextsKt.loadUpdatePopupTexts(),
                  let scene = UIApplication.shared.connectedScenes
                .first(where: { $0.activationState == .foregroundActive }) as? UIWindowScene,
                  let rootVC = scene.windows.first(where: { $0.isKeyWindow })?.rootViewController else { return }

            let popup = UIHostingController(rootView: UpdateRequiredPopup(
                texts: texts,
                onCloseApp: closeApp,
                onUpdate: { rootVC.dismiss(animated: true) { openAppStore(appStoreURL: appStoreURL) } },
                onSkip: { rootVC.dismiss(animated: true) }
            ))
            popup.view.backgroundColor = .clear
            popup.modalPresentationStyle = .overFullScreen
            popup.modalTransitionStyle = .crossDissolve
            rootVC.present(popup, animated: true)
        }
    }

    private static func closeApp() {
        UIApplication.shared.perform(#selector(NSXPCConnection.suspend))
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.5) {
            exit(0)
        }
    }

    private static func openAppStore(appStoreURL: String) {
        if let url = URL(string: appStoreURL) {
            UIApplication.shared.open(url)
        }
    }
}