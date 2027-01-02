import UserNotifications

private let appGroupId = "group.org.lerchenflo.schneaggchatv3mp.SchneaggchatV3mp.SchneaggchatShareExtension"
private let languageKey = "shared_language_iso"
// Must match SharedNotificationDefaults.KEY_PENDING_PUSH_MESSAGES on the Kotlin side.
private let pendingPushMessagesKey = "pending_push_messages"
private let maxPendingPushMessages = 100

class NotificationService: UNNotificationServiceExtension {

    var contentHandler: ((UNNotificationContent) -> Void)?
    var bestAttemptContent: UNMutableNotificationContent?

    override func didReceive(_ request: UNNotificationRequest,
                             withContentHandler contentHandler: @escaping (UNNotificationContent) -> Void) {
        self.contentHandler = contentHandler
        self.bestAttemptContent = (request.content.mutableCopy() as? UNMutableNotificationContent)

        guard let bestAttemptContent = bestAttemptContent else {
            contentHandler(request.content)
            return
        }

        var payload: [String: String] = [:]
        for (key, value) in request.content.userInfo {
            if let k = key as? String {
                payload[k] = "\(value)"
            }
        }

        let defaults = UserDefaults(suiteName: appGroupId)
        let language = defaults?.string(forKey: languageKey)

        // Queue the raw payload for the main app to upsert into Room next time it activates -
        // a background push never reaches Kotlin otherwise, since this extension is a separate
        // process. Queued regardless of decode success below so a future app version that
        // understands more types can still process it.
        if payload["type"] == "message" {
            enqueuePendingPushMessage(payload)
        }

        guard let decoded = NotificationPayloadDecoder.decode(payload) else {
            contentHandler(bestAttemptContent)
            return
        }

        let resolved = resolve(decoded: decoded, language: language)
        if let title = resolved.title { bestAttemptContent.title = title }
        if let body  = resolved.body  { bestAttemptContent.body  = body }
        if let expiry = decoded.expiry(arrival: Date()) {
            ExpiringNotifications.setExpiry(expiry, on: bestAttemptContent)
        }
        ExpiringNotifications.removeExpired {
            contentHandler(bestAttemptContent)
        }
    }

    /// Appends the flattened push payload to the shared App Group queue, capped so a burst of
    /// undelivered pushes can't grow it unboundedly. The `aps` entry is dropped - its stringified
    /// value is a Swift dictionary description, not usable data.
    private func enqueuePendingPushMessage(_ payload: [String: String]) {
        var entry = payload
        entry.removeValue(forKey: "aps")

        let defaults = UserDefaults(suiteName: appGroupId)
        var queue: [[String: String]] = []
        if let raw = defaults?.string(forKey: pendingPushMessagesKey),
           let data = raw.data(using: .utf8),
           let decoded = try? JSONDecoder().decode([[String: String]].self, from: data) {
            queue = decoded
        }

        queue.append(entry)
        if queue.count > maxPendingPushMessages {
            queue.removeFirst(queue.count - maxPendingPushMessages)
        }

        if let data = try? JSONEncoder().encode(queue), let json = String(data: data, encoding: .utf8) {
            defaults?.set(json, forKey: pendingPushMessagesKey)
            defaults?.synchronize()
        }
    }

    override func serviceExtensionTimeWillExpire() {
        if let contentHandler = contentHandler, let bestAttemptContent = bestAttemptContent {
            contentHandler(bestAttemptContent)
        }
    }

    /// The word for a message type, as in "Anna reacted to your picture".
    /// Keywords: message type, word, text, picture, voice, poll, file
    private func typeKey(_ messageType: MessageType) -> NotificationStringKey {
        switch messageType {
        case .TEXT:  return .message
        case .IMAGE: return .image
        case .AUDIO: return .audio
        case .POLL:  return .poll
        case .FILE:  return .file
        }
    }

    /// What the banner says for a view-once message, the same texts as in the app (Message.previewText).
    /// Keywords: view once, text, photo, voice, message type, banner
    private func viewOnceKey(_ messageType: MessageType) -> NotificationStringKey {
        switch messageType {
        case .IMAGE: return .viewOncePhoto
        case .AUDIO: return .viewOnceVoice
        case .FILE: return .viewOnceFile
        case .TEXT, .POLL: return .viewOnceText
        }
    }

    private func resolve(
        decoded: DecodedNotification,
        language: String?
    ) -> (title: String?, body: String?) {
        switch decoded {
        case let .message(_, senderName, chatName, messageType, inGroupChat, content, reaction, viewOnce):
            if reaction {
                let typeWord = NotificationStrings.get(typeKey(messageType), language: language)
                let reactionTitle = NotificationStrings.get(.newMessageReaction, language: language, senderName, typeWord)
                return (reactionTitle, content)
            }

            // WhatsApp style: the sender alone, in groups "Sender @ Group"; the message goes into the body
            let title: String
            if inGroupChat && !chatName.isEmpty {
                title = NotificationStrings.get(.newMessageGroupTitle, language: language, senderName, chatName)
            } else {
                title = senderName
            }
            // The text, caption, poll title or file name, as in the app (Message.previewText); the word for the
            // type only without one. An empty text comes from a server that predates the plaintext `content` field.
            let body: String
            if viewOnce {
                body = NotificationStrings.get(viewOnceKey(messageType), language: language)
            } else if !content.isEmpty {
                body = content
            } else if messageType == .TEXT {
                body = NotificationStrings.get(.youHaveNewMessages, language: language)
            } else {
                body = NotificationStrings.get(typeKey(messageType), language: language)
            }
            return (title, body)

        case let .friendRequest(requesterName, accepted):
            if accepted {
                return (
                    NotificationStrings.get(.newFriendAcceptedTitle, language: language),
                    NotificationStrings.get(.newFriendAcceptedBody, language: language, requesterName)
                )
            }
            return (
                NotificationStrings.get(.newFriendRequestTitle, language: language, requesterName),
                NotificationStrings.get(.newFriendRequestBody, language: language, requesterName)
            )

        case let .system(title, message):
            return (title, message)

        case let .birthday(birthdayUserName, ownBirthday):
            if ownBirthday {
                return (
                    NotificationStrings.get(.ownBirthdayTitle, language: language),
                    NotificationStrings.get(.ownBirthdayBody, language: language)
                )
            }
            return (
                NotificationStrings.get(.friendBirthdayTitle, language: language, birthdayUserName),
                NotificationStrings.get(.friendBirthdayBody, language: language)
            )

        case let .event(eventTitle, creatorName, inviterName):
            // A member's invite names the member, not the creator
            let title = inviterName.isEmpty
                ? NotificationStrings.get(.newEventTitle, language: language, creatorName)
                : NotificationStrings.get(.eventInviteTitle, language: language, inviterName)
            return (title, eventTitle)

        case let .publicEvent(eventTitle, tagNames, areaName):
            let tagName = tagNames?.name(language: language)
            let title: String
            switch (tagName, areaName) {
            case let (tag?, area?): title = NotificationStrings.get(.publicEventHobbyAreaTitle, language: language, tag, area)
            case let (tag?, nil): title = NotificationStrings.get(.publicEventHobbyTitle, language: language, tag)
            case let (nil, area?): title = NotificationStrings.get(.publicEventAreaTitle, language: language, area)
            case (nil, nil): title = NotificationStrings.get(.publicEventNearbyTitle, language: language)
            }
            return (title, eventTitle)

        case let .mapSighting(entryName, sightingType, areaName):
            if let areaName {
                let titleKey: NotificationStringKey = sightingType == .POLICE ? .mapSightingPoliceAreaTitle : .mapSightingRadarAreaTitle
                return (NotificationStrings.get(titleKey, language: language, areaName), entryName)
            }
            let titleKey: NotificationStringKey = sightingType == .POLICE ? .mapSightingPoliceTitle : .mapSightingRadarTitle
            return (NotificationStrings.get(titleKey, language: language), entryName)

        case let .eventReminder(eventTitle, startDate, leadMinutes, signupDeadline):
            // Without a lead time the start is named instead, so the reminder is never empty
            let body: String
            if let signupDeadline {
                body = NotificationStrings.get(.eventSignupReminderBody, language: language, EventTexts.date(signupDeadline))
            } else if leadMinutes > 0 {
                body = NotificationStrings.get(.eventReminderBody, language: language, EventTexts.leadTime(leadMinutes, language: language))
            } else if startDate > 0 {
                body = NotificationStrings.get(.eventReminderBodyAt, language: language, EventTexts.date(startDate))
            } else {
                body = NotificationStrings.get(.youHaveNewMessages, language: language)
            }
            return (NotificationStrings.get(.eventReminderTitle, language: language, eventTitle), body)

        case let .gameInvite(gameId, inviterName, message, _):
            // Same texts as the app (`gameInviteNotificationContent`); a game this version doesn't know has no name
            guard let game = LiveGameTexts.of(gameId) else {
                let title = NotificationStrings.get(.gameInviteUnknownTitle, language: language, inviterName)
                return (title, message.isEmpty ? NotificationStrings.get(.gameInviteUpdateBody, language: language) : message)
            }
            let name = NotificationStrings.get(game.name, language: language)
            let title = NotificationStrings.get(.gameInviteTitle, language: language, inviterName, name)
            return (title, message.isEmpty ? NotificationStrings.get(game.line, language: language) : message)

        case let .eventUpdate(eventTitle, changes, startDate, actorName):
            let start = EventTexts.date(startDate)
            let body: String
            if changes.contains("CANCELLED") {
                body = NotificationStrings.get(.eventCancelledBody, language: language, actorName)
            } else if changes.contains("SIGNED_UP") {
                body = NotificationStrings.get(.eventSignedUpBody, language: language, start)
            } else if changes.contains("NOT_SIGNED_UP") {
                body = NotificationStrings.get(.eventNotSignedUpBody, language: language)
            } else if changes.contains("START") && changes.contains("LOCATION") {
                body = NotificationStrings.get(.eventStartAndLocationBody, language: language, actorName, start)
            } else if changes.contains("START") {
                body = NotificationStrings.get(.eventStartBody, language: language, actorName, start)
            } else if changes.contains("LOCATION") {
                body = NotificationStrings.get(.eventLocationBody, language: language, actorName)
            } else {
                // Unknown or unreadable changes still show the alert
                body = NotificationStrings.get(.eventChangedBody, language: language, actorName)
            }
            return (eventTitle.isEmpty ? "Schneaggchat" : eventTitle, body)
        }
    }
}

private extension DecodedNotification {
    /// When the notification is outdated, nil = never. Same times as the app (`ActiveSighting.kt`):
    /// police after 3 hours, a mobile radar at the end of the day. A game invite brings its own time.
    func expiry(arrival: Date) -> Date? {
        if case let .gameInvite(_, _, _, expiresAt?) = self {
            return Date(timeIntervalSince1970: TimeInterval(expiresAt) / 1000)
        }
        guard case let .mapSighting(_, sightingType, _) = self else { return nil }
        switch sightingType {
        case .POLICE:
            return arrival.addingTimeInterval(3 * 60 * 60)
        case .RADAR:
            let calendar = Calendar.current
            return calendar.date(byAdding: .day, value: 1, to: calendar.startOfDay(for: arrival))
        }
    }
}

/// Name and one line about a live online game, by its name on the wire.
private struct LiveGameTexts {
    let name: NotificationStringKey
    let line: NotificationStringKey

    static func of(_ gameId: String) -> LiveGameTexts? {
        switch gameId {
        case "SCHNEAGGGUESS_LIVE": return LiveGameTexts(name: .liveGameGuessName, line: .liveGameGuessBody)
        case "SCHNEAGG_IO": return LiveGameTexts(name: .liveGameIoName, line: .liveGameIoBody)
        case "JASS_LIVE": return LiveGameTexts(name: .liveGameJassName, line: .liveGameJassBody)
        case "WORDLE_LIVE": return LiveGameTexts(name: .liveGameWordleName, line: .liveGameWordleBody)
        case "BLOCKFALL_LIVE": return LiveGameTexts(name: .liveGameBlockfallName, line: .liveGameBlockfallBody)
        case "TIC_TAC_TOE_LIVE": return LiveGameTexts(name: .liveGameTicTacToeName, line: .liveGameTicTacToeBody)
        case "FOUR_IN_A_ROW_LIVE": return LiveGameTexts(name: .liveGameFourInARowName, line: .liveGameFourInARowBody)
        case "CHESS_LIVE": return LiveGameTexts(name: .liveGameChessName, line: .liveGameChessBody)
        case "ODD_ONE_OUT_LIVE": return LiveGameTexts(name: .liveGameOddOneOutName, line: .liveGameOddOneOutBody)
        case "YATZI_LIVE": return LiveGameTexts(name: .liveGameYatziName, line: .liveGameYatziBody)
        case "UNDERCOVER_LIVE": return LiveGameTexts(name: .liveGameUndercoverName, line: .liveGameUndercoverBody)
        case "BOOM_GRID_LIVE": return LiveGameTexts(name: .liveGameBoomGridName, line: .liveGameBoomGridBody)
        case "TOWER_LIVE": return LiveGameTexts(name: .liveGameTowerName, line: .liveGameTowerBody)
        case "WHO_WROTE_IT_LIVE": return LiveGameTexts(name: .liveGameWhoWroteItName, line: .liveGameWhoWroteItBody)
        case "MAZE_LIVE": return LiveGameTexts(name: .liveGameMazeName, line: .liveGameMazeBody)
        case "SALT_LIVE": return LiveGameTexts(name: .liveGameSaltName, line: .liveGameSaltBody)
        case "TAROCK_LIVE": return LiveGameTexts(name: .liveGameTarockName, line: .liveGameTarockBody)
        case "SWIPE_LIVE": return LiveGameTexts(name: .liveGameSwipeName, line: .liveGameSwipeBody)
        case "SCHNEAGGO_LIVE": return LiveGameTexts(name: .liveGameSchneaggoName, line: .liveGameSchneaggoBody)
        case "BLACKJACK_LIVE": return LiveGameTexts(name: .liveGameBlackjackName, line: .liveGameBlackjackBody)
        case "DRAW_GUESS_LIVE": return LiveGameTexts(name: .liveGameDrawGuessName, line: .liveGameDrawGuessBody)
        case "SCHNEAGG_RODEO_LIVE": return LiveGameTexts(name: .liveGameRodeoName, line: .liveGameRodeoBody)
        case "RUNNER_LIVE": return LiveGameTexts(name: .liveGameRunnerName, line: .liveGameRunnerBody)
        case "ELEMENTS_LIVE": return LiveGameTexts(name: .liveGameElementsName, line: .liveGameElementsBody)
        case "RACER_LIVE": return LiveGameTexts(name: .liveGameRacerName, line: .liveGameRacerBody)
        case "CATEGORIES_LIVE": return LiveGameTexts(name: .liveGameCategoriesName, line: .liveGameCategoriesBody)
        case "PARTY_LIVE": return LiveGameTexts(name: .liveGamePartyName, line: .liveGamePartyBody)
        default: return nil
        }
    }
}

/// Texts shared by the event reminder and change alert.
private enum EventTexts {
    /// "1 day 2 h 30 min"; zero parts are left out.
    static func leadTime(_ totalMinutes: Int, language: String?) -> String {
        let days = totalMinutes / (24 * 60)
        let hours = (totalMinutes % (24 * 60)) / 60
        let minutes = totalMinutes % 60
        var parts: [String] = []
        if days > 0 {
            parts.append(NotificationStrings.get(days == 1 ? .leadDay : .leadDays, language: language, days))
        }
        if hours > 0 { parts.append(NotificationStrings.get(.leadHours, language: language, hours)) }
        if minutes > 0 || parts.isEmpty { parts.append(NotificationStrings.get(.leadMinutes, language: language, minutes)) }
        return parts.joined(separator: " ")
    }

    /// Epoch milliseconds in the device's time zone, like the app's `dd.MM.yyyy HH:mm`.
    static func date(_ epochMillis: Int64) -> String {
        let formatter = DateFormatter()
        formatter.dateFormat = "dd.MM.yyyy HH:mm"
        return formatter.string(from: Date(timeIntervalSince1970: TimeInterval(epochMillis) / 1000))
    }
}
