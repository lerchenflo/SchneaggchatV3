import Foundation
import UserNotifications

/// Notifications that get outdated. iOS has no timeout for delivered notifications, so they carry
/// their expiry date and are removed the next time our code runs: in the notification extension on
/// every push, and in the app when it becomes active. Member of both targets.
enum ExpiringNotifications {
    private static let expiresAtKey = "expiresAt"

    static func setExpiry(_ date: Date, on content: UNMutableNotificationContent) {
        content.userInfo[expiresAtKey] = date.timeIntervalSince1970
    }

    /// `completion` runs once the outdated notifications are gone, on a background queue.
    static func removeExpired(completion: @escaping () -> Void = {}) {
        let center = UNUserNotificationCenter.current()
        center.getDeliveredNotifications { delivered in
            let now = Date().timeIntervalSince1970
            let expiredIds = delivered
                .map(\.request)
                .filter { request in
                    guard let expiresAt = request.content.userInfo[expiresAtKey] as? TimeInterval else { return false }
                    return expiresAt <= now
                }
                .map(\.identifier)

            guard !expiredIds.isEmpty else {
                completion()
                return
            }
            center.removeDeliveredNotifications(withIdentifiers: expiredIds)
            // Removing has no callback and the extension may be suspended right after its push is
            // shown, so wait for one more answer from the notification center.
            center.getDeliveredNotifications { _ in completion() }
        }
    }
}
