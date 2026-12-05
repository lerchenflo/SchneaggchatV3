import Foundation

enum DecodedNotification {
    /// chatName: the group's name, "" for a DIRECT chat
    case message(msgId: String, senderName: String, chatName: String, messageType: MessageType, inGroupChat: Bool, content: String, reaction: Bool)
    case friendRequest(requesterName: String, accepted: Bool)
    case system(title: String, message: String)
    case birthday(birthdayUserName: String, ownBirthday: Bool)
    /// inviterName: the group member who invited the user, "" for a normal new-event push
    case event(eventTitle: String, creatorName: String, inviterName: String)
    case mapSighting(entryName: String, sightingType: MapSightingType)
    case eventReminder(eventTitle: String, startDate: Int64, leadMinutes: Int)
    /// A new public event fits one of the user's tags
    case tagEvent(eventTitle: String, creatorName: String)
    /// `changes`: START, LOCATION, CANCELLED (unknown names are ignored by the text builder)
    case eventUpdate(eventTitle: String, changes: [String], startDate: Int64, actorName: String)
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
                reaction: parseBool(payload["reaction"])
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
        case "tag_event":
            return .tagEvent(
                eventTitle: payload["eventTitle"] ?? "",
                creatorName: payload["creatorName"] ?? ""
            )
        case "map_sighting":
            guard let sightingType = MapSightingType(rawValue: payload["sightingType"] ?? "") else { return nil }
            return .mapSighting(
                entryName: payload["entryName"] ?? "",
                sightingType: sightingType
            )
        case "event_reminder":
            return .eventReminder(
                eventTitle: payload["eventTitle"] ?? "",
                startDate: Int64(payload["startDate"] ?? "") ?? 0,
                leadMinutes: Int(payload["leadMinutes"] ?? "") ?? 0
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
        default:
            return nil
        }
    }

    private static func parseBool(_ raw: String?) -> Bool {
        guard let raw else { return false }
        return raw.lowercased() == "true" || raw == "1"
    }
}
