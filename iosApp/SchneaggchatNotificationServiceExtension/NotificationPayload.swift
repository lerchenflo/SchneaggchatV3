import Foundation

enum DecodedNotification {
    /// chatName: the group's name, "" for a DIRECT chat; viewOnce: only its type may show, never its content
    case message(msgId: String, senderName: String, chatName: String, messageType: MessageType, inGroupChat: Bool, content: String, reaction: Bool, viewOnce: Bool)
    case friendRequest(requesterName: String, accepted: Bool)
    case system(title: String, message: String)
    case birthday(birthdayUserName: String, ownBirthday: Bool)
    /// inviterName: the group member who invited the user, "" for a normal new-event push
    case event(eventTitle: String, creatorName: String, inviterName: String)
    /// areaName: the named notification area it was seen in, nil when none
    case mapSighting(entryName: String, sightingType: MapSightingType, areaName: String?)
    /// With `signupDeadline` it reminds someone without a final answer that sign-up ends then
    case eventReminder(eventTitle: String, startDate: Int64, leadMinutes: Int, signupDeadline: Int64?)
    /// A new public event; tagNames when it fits an own hobby, areaName when it lies in a named area
    case publicEvent(eventTitle: String, tagNames: TagNames?, areaName: String?)
    /// A friend invites to a live online game; gameId: its name on the wire, message: the friend's own words, "" for none
    case gameInvite(gameId: String, inviterName: String, message: String, expiresAt: Int64?)
    /// `changes`: START, LOCATION, CANCELLED, SIGNED_UP, NOT_SIGNED_UP (unknown names are ignored by the text builder)
    case eventUpdate(eventTitle: String, changes: [String], startDate: Int64, actorName: String)
}

/// A hobby's name in each language the push carries; only English is always set.
struct TagNames {
    let english: String
    let german: String?
    let italian: String?
    let austrian: String?

    /// Same fallbacks as the app: Austrian to German to English, German and Italian to English.
    func name(language: String?) -> String {
        let parts = (language ?? "").lowercased().replacingOccurrences(of: "_", with: "-").split(separator: "-").map(String.init)
        switch parts.first {
        case "de":
            let austrian = parts.count > 1 && (parts[1] == "at" || parts[1] == "rat")
            return (austrian ? self.austrian : nil) ?? german ?? english
        case "it":
            return italian ?? english
        default:
            return english
        }
    }
}

/// Raw values are wire names and must match the server.
enum MapSightingType: String {
    case POLICE
    case RADAR
}

enum MessageType: String {
    case TEXT
    case IMAGE
    case AUDIO
    case POLL
    case FILE

    static func parse(_ raw: String?) -> MessageType {
        guard let raw, let value = MessageType(rawValue: raw) else { return .TEXT }
        return value
    }
}

enum NotificationPayloadDecoder {
    static func decode(_ payload: [String: String]) -> DecodedNotification? {
        switch payload["type"] {
        case "message":
            guard let msgId = payload["msgId"] else { return nil }
            let chatName = payload["chatName"] ?? ""
            // An unreadable chat type: only a GROUP chat has a name
            let inGroupChat: Bool
            switch payload["chatType"] {
            case "GROUP": inGroupChat = true
            case "DIRECT": inGroupChat = false
            default: inGroupChat = !chatName.isEmpty
            }
            return .message(
                msgId: msgId,
                senderName: payload["senderName"] ?? "",
                chatName: chatName,
                messageType: MessageType.parse(payload["messageType"]),
                inGroupChat: inGroupChat,
                content: payload["content"] ?? "",
                reaction: parseBool(payload["reaction"]),
                viewOnce: parseBool(payload["viewOnce"])
            )
        case "friend_request":
            return .friendRequest(
                requesterName: payload["requesterName"] ?? "",
                accepted: parseBool(payload["accepted"])
            )
        case "system":
            return .system(
                title: payload["title"] ?? "Schneaggchat",
                message: payload["message"] ?? ""
            )
        case "birthday":
            return .birthday(
                birthdayUserName: payload["birthdayUserName"] ?? "",
                ownBirthday: parseBool(payload["ownBirthday"])
            )
        case "event":
            return .event(
                eventTitle: payload["eventTitle"] ?? "",
                creatorName: payload["creatorName"] ?? "",
                inviterName: payload["inviterName"] ?? ""
            )
        case "public_event":
            let english = payload["tagNameEn"] ?? ""
            return .publicEvent(
                eventTitle: payload["eventTitle"] ?? "",
                tagNames: english.isEmpty ? nil : TagNames(
                    english: english,
                    german: payload["tagNameDe"],
                    italian: payload["tagNameIt"],
                    austrian: payload["tagNameDeAt"]
                ),
                areaName: (payload["areaName"] ?? "").isEmpty ? nil : payload["areaName"]
            )
        case "map_sighting":
            guard let sightingType = MapSightingType(rawValue: payload["sightingType"] ?? "") else { return nil }
            return .mapSighting(
                entryName: payload["entryName"] ?? "",
                sightingType: sightingType,
                areaName: (payload["areaName"] ?? "").isEmpty ? nil : payload["areaName"]
            )
        case "event_reminder":
            return .eventReminder(
                eventTitle: payload["eventTitle"] ?? "",
                startDate: Int64(payload["startDate"] ?? "") ?? 0,
                leadMinutes: Int(payload["leadMinutes"] ?? "") ?? 0,
                signupDeadline: Int64(payload["signupDeadline"] ?? "")
            )
        case "event_update":
            // `changes` arrives as a JSON array string, e.g. ["START","LOCATION"]
            let rawChanges = payload["changes"] ?? ""
            let changes = (try? JSONSerialization.jsonObject(with: Data(rawChanges.utf8))) as? [String] ?? []
            return .eventUpdate(
                eventTitle: payload["eventTitle"] ?? "",
                changes: changes,
                startDate: Int64(payload["startDate"] ?? "") ?? 0,
                actorName: payload["actorName"] ?? ""
            )
        case "game_invite":
            return .gameInvite(
                gameId: payload["gameId"] ?? "",
                inviterName: payload["inviterName"] ?? "",
                message: payload["message"] ?? "",
                expiresAt: Int64(payload["expiresAt"] ?? "")
            )
        default:
            return nil
        }
    }

    private static func parseBool(_ raw: String?) -> Bool {
        guard let raw else { return false }
        return raw.lowercased() == "true" || raw == "1"
    }
}
