import Foundation

enum NotificationStringKey: String {
    case image
    case audio
    case poll
    case file
    case viewOncePhoto
    case viewOnceVoice
    case viewOnceText
    case viewOnceFile
    case message
    case youHaveNewMessages
    case newMessageGroupTitle
    case newMessageReaction
    case newFriendRequestTitle
    case newFriendRequestBody
    case newFriendAcceptedTitle
    case newFriendAcceptedBody
    case ownBirthdayTitle
    case ownBirthdayBody
    case friendBirthdayTitle
    case friendBirthdayBody
    case newEventTitle
    case eventInviteTitle
    case publicEventHobbyTitle
    case publicEventHobbyAreaTitle
    case publicEventNearbyTitle
    case publicEventAreaTitle
    case gameInviteTitle
    case gameInviteUnknownTitle
    case gameInviteUpdateBody
    case liveGameGuessName
    case liveGameGuessBody
    case liveGameIoName
    case liveGameIoBody
    case liveGameJassName
    case liveGameJassBody
    case liveGameWordleName
    case liveGameWordleBody
    case liveGameBlockfallName
    case liveGameBlockfallBody
    case liveGameTicTacToeName
    case liveGameTicTacToeBody
    case liveGameFourInARowName
    case liveGameFourInARowBody
    case liveGameChessName
    case liveGameChessBody
    case liveGameOddOneOutName
    case liveGameOddOneOutBody
    case liveGameYatziName
    case liveGameYatziBody
    case liveGameUndercoverName
    case liveGameUndercoverBody
    case liveGameBoomGridName
    case liveGameBoomGridBody
    case liveGameTowerName
    case liveGameTowerBody
    case liveGameWhoWroteItName
    case liveGameWhoWroteItBody
    case liveGameMazeName
    case liveGameMazeBody
    case liveGameSaltName
    case liveGameSaltBody
    case liveGameTarockName
    case liveGameTarockBody
    case liveGameSwipeName
    case liveGameSwipeBody
    case liveGameSchneaggoName
    case liveGameSchneaggoBody
    case liveGameBlackjackName
    case liveGameBlackjackBody
    case liveGameDrawGuessName
    case liveGameDrawGuessBody
    case liveGameRodeoName
    case liveGameRodeoBody
    case liveGameRunnerName
    case liveGameRunnerBody
    case liveGameElementsName
    case liveGameElementsBody
    case liveGameRacerName
    case liveGameRacerBody
    case liveGameCategoriesName
    case liveGameCategoriesBody
    case liveGamePartyName
    case liveGamePartyBody
    case mapSightingPoliceTitle
    case mapSightingRadarTitle
    case mapSightingPoliceAreaTitle
    case mapSightingRadarAreaTitle
    case eventReminderTitle
    case eventReminderBody
    case eventReminderBodyAt
    case eventSignupReminderBody
    case eventSignedUpBody
    case eventNotSignedUpBody
    case leadDay
    case leadDays
    case leadHours
    case leadMinutes
    case eventCancelledBody
    case eventStartAndLocationBody
    case eventStartBody
    case eventLocationBody
    case eventChangedBody
}

enum NotificationStrings {

    static func get(_ key: NotificationStringKey, language: String?, _ args: CVarArg...) -> String {
        let template = buckets(for: language).lazy.compactMap { $0[key] }.first ?? key.rawValue
        return args.isEmpty ? template : String(format: template, arguments: args)
    }

    /// The tables to look a key up in, in order. A key missing in Austrian German falls back to
    /// German like in the app, every language ends with English.
    private static func buckets(for language: String?) -> [[NotificationStringKey: String]] {
        guard let raw = language?.lowercased() else { return [englishStrings] }
        let parts = raw.replacingOccurrences(of: "_", with: "-").split(separator: "-").map(String.init)
        switch parts.first {
        case "de":
            if parts.count > 1, parts[1] == "at" || parts[1] == "rat" {
                return [austrianGermanStrings, germanStrings, englishStrings]
            }
            return [germanStrings, englishStrings]
        case "it":
            return [italianStrings, englishStrings]
        default:
            return [englishStrings]
        }
    }

    private static let englishStrings: [NotificationStringKey: String] = [
        .image: "image",
        .audio: "audio",
        .poll: "poll",
        .file: "file",
        .viewOncePhoto: "Photo, view once",
        .viewOnceVoice: "Voice message, view once",
        .viewOnceText: "Message, view once",
        .viewOnceFile: "File, view once",
        .message: "message",
        .youHaveNewMessages: "You have new messages",
        .newMessageGroupTitle: "%1$@ @ %2$@",
        .newMessageReaction: "%1$@ reacted to your %2$@",
        .newFriendRequestTitle: "Friend request from %1$@",
        .newFriendRequestBody: "%1$@ wants to be your friend",
        .newFriendAcceptedTitle: "Friend request accepted",
        .newFriendAcceptedBody: "%1$@ is now your friend",
        .ownBirthdayTitle: "Happy Birthday! 🎂",
        .ownBirthdayBody: "Wishing you a wonderful day!",
        .friendBirthdayTitle: "%1$@ has birthday today! 🎂",
        .friendBirthdayBody: "Don't forget to congratulate them!",
        .newEventTitle: "%1$@ created a new event",
        .eventInviteTitle: "%1$@ invited you to an event",
        .gameInviteTitle: "%1$@ invites you to %2$@",
        .gameInviteUnknownTitle: "%1$@ invites you to a game",
        .gameInviteUpdateBody: "Please update the app to play this",
        .liveGameGuessName: "Schneaggguess",
        .liveGameGuessBody: "Everyone sees the same street photo: who guesses the closest spot?",
        .liveGameIoName: "Schneagg.io",
        .liveGameIoBody: "Steer your snail, circle land and cut the trails of the others",
        .liveGameJassName: "Jass",
        .liveGameJassBody: "With 36 cards: two against two, or Steigern. The computer takes the empty seats",
        .liveGameWordleName: "Word Guess",
        .liveGameWordleBody: "Everyone looks for the same word at the same time",
        .liveGameBlockfallName: "Blockfall",
        .liveGameBlockfallBody: "Same pieces for everyone, full rows bother the others, the last one in wins",
        .liveGameTicTacToeName: "Tic Tac Toe",
        .liveGameTicTacToeBody: "Three in a row for two, with twists if you like",
        .liveGameFourInARowName: "Four in a Row",
        .liveGameFourInARowBody: "Four in a row for two, with power discs and twists if you like",
        .liveGameChessName: "Chess",
        .liveGameChessBody: "The classic for two, with a chess clock",
        .liveGameOddOneOutName: "Odd One Out",
        .liveGameOddOneOutBody: "One tile is different: who finds it first?",
        .liveGameYatziName: "Dice Poker",
        .liveGameYatziBody: "Five dice, three rolls, 15 categories to fill",
        .liveGameUndercoverName: "Undercover",
        .liveGameUndercoverBody: "Unmask the impostor by describing your secret word",
        .liveGameBoomGridName: "Boom Grid",
        .liveGameBoomGridBody: "Pick a step and a bomb in secret, then everything goes off at once. Last one standing wins",
        .liveGameTowerName: "Stack Tower",
        .liveGameTowerBody: "One tower for everybody, one block each in turn. Whoever knocks it over gets the blame",
        .liveGameWhoWroteItName: "Who wrote it?",
        .liveGameWhoWroteItBody: "Everybody writes a text about themselves. Then find out whose text is whose",
        .liveGameMazeName: "Schneaggman",
        .liveGameMazeBody: "Some run through the maze and eat every dot, the others are ghosts and hunt them",
        .liveGameSaltName: "Salt!",
        .liveGameSaltBody: "Do strange tasks on the farm. One of you is the impostor and salts the snails",
        .liveGameTarockName: "Tarock",
        .liveGameTarockBody: "Königrufen for four: bid for a game, call a king and catch the most points. The computer takes the empty seats",
        .liveGameSwipeName: "Swipe",
        .liveGameSwipeBody: "Everybody sees the same arrow: swipe along or against it, wrong or too late is out",
        .liveGameSchneaggoName: "Schneaggo",
        .liveGameSchneaggoBody: "Match color or sign and get rid of all cards first. For 2 to 50 players, the computer plays too",
        .liveGameBlackjackName: "Blackjack",
        .liveGameBlackjackBody: "Closer to 21 than the bank, without going over. For 1 to 7 players with play chips, the computer plays too",
        .liveGameDrawGuessName: "Draw & Guess",
        .liveGameDrawGuessBody: "One draws, all the others guess what it is. For 2 to 12 players",
        .liveGameRodeoName: "Schneagg Rodeo",
        .liveGameRodeoBody: "Everybody rides at the same time and sends ravens to the others. For 2 to 8 players, the computer plays too",
        .liveGameRunnerName: "Snail Rush",
        .liveGameRunnerBody: "Race on skateboards through Vorarlberg, dodge what is in your way and push the others off the track. 1 to 8 players",
        .liveGameElementsName: "Fire & Water",
        .liveGameElementsBody: "Through the temple together: everybody is an element, and only yours lets you pass. For 2 to 4 players, or two teams in a race",
        .liveGameRacerName: "Brennerautobahn",
        .liveGameRacerBody: "Race through dense traffic in the mountains, slip past the others and ram them aside. 1 to 8 drivers",
        .liveGameCategoriesName: "Categories",
        .liveGameCategoriesBody: "One letter, many categories: find a word for each of them before the time is up",
        .liveGamePartyName: "Party",
        .liveGamePartyBody: "5 random games in a row, the most wins win",
        .mapSightingPoliceTitle: "Police seen",
        .mapSightingRadarTitle: "Mobile radar seen",
        .mapSightingPoliceAreaTitle: "Police seen in %1$@",
        .mapSightingRadarAreaTitle: "Mobile radar seen in %1$@",
        .publicEventHobbyTitle: "New event for your hobby %1$@",
        .publicEventHobbyAreaTitle: "New event for your hobby %1$@ in %2$@",
        .publicEventNearbyTitle: "New event near you",
        .publicEventAreaTitle: "New event in %1$@",
        .eventReminderTitle: "Reminder: %1$@",
        .eventReminderBody: "Starts in %1$@",
        .eventReminderBodyAt: "Starts at %1$@",
        .eventSignupReminderBody: "Sign-up ends on %1$@. Are you coming?",
        .eventSignedUpBody: "You got a place, you're going! Starts on %1$@",
        .eventNotSignedUpBody: "Sign-up is closed and the event is full, you didn't get a place",
        .leadDay: "%1$ld day",
        .leadDays: "%1$ld days",
        .leadHours: "%1$ld h",
        .leadMinutes: "%1$ld min",
        .eventCancelledBody: "%1$@ cancelled the event",
        .eventStartAndLocationBody: "%1$@ moved the start to %2$@ and changed the location",
        .eventStartBody: "%1$@ moved the start to %2$@",
        .eventLocationBody: "%1$@ changed the location",
        .eventChangedBody: "%1$@ updated the event",
    ]

    private static let germanStrings: [NotificationStringKey: String] = [
        .image: "Bild",
        .audio: "Audio",
        .poll: "Umfrage",
        .file: "Datei",
        .viewOncePhoto: "Foto, einmal ansehen",
        .viewOnceVoice: "Sprachnachricht, einmal anhören",
        .viewOnceText: "Nachricht, einmal ansehen",
        .viewOnceFile: "Datei, einmal herunterladen",
        .message: "Nachricht",
        .youHaveNewMessages: "Du hast neue Nachrichten",
        .newMessageGroupTitle: "%1$@ @ %2$@",
        .newMessageReaction: "%1$@ hat auf deine %2$@ reagiert",
        .newFriendRequestTitle: "Freundschaftsanfrage von %1$@",
        .newFriendRequestBody: "%1$@ will dein Freund sein",
        .newFriendAcceptedTitle: "Freundschaftsanfrage akzeptiert",
        .newFriendAcceptedBody: "%1$@ ist jetzt dein Freund",
        .ownBirthdayTitle: "Alles Gute zum Geburtstag! 🎂",
        .ownBirthdayBody: "Alles Liebe und einen schönen Tag!",
        .friendBirthdayTitle: "%1$@ hat heute Geburtstag! 🎂",
        .friendBirthdayBody: "Vergiss nicht zu gratulieren!",
        .newEventTitle: "%1$@ hat ein neues Event erstellt",
        .eventInviteTitle: "%1$@ hat dich zu einem Event eingeladen",
        .gameInviteTitle: "%1$@ lädt dich zu %2$@ ein",
        .gameInviteUnknownTitle: "%1$@ lädt dich zu einem Spiel ein",
        .gameInviteUpdateBody: "Bitte aktualisiere die App, um das zu spielen",
        .liveGameGuessName: "Schneaggguess",
        .liveGameGuessBody: "Alle sehen dasselbe Straßenfoto: Wer tippt am nächsten?",
        .liveGameIoName: "Schneagg.io",
        .liveGameIoBody: "Steuere deine Schnecke, umkreise Land und durchtrenne die Spuren der anderen",
        .liveGameJassName: "Jass",
        .liveGameJassBody: "Mit 36 Karten: zwei gegen zwei oder Steigern. Freie Plätze übernimmt der Computer",
        .liveGameWordleName: "Wörter raten",
        .liveGameWordleBody: "Alle suchen gleichzeitig dasselbe Wort",
        .liveGameBlockfallName: "Blockfall",
        .liveGameBlockfallBody: "Gleiche Steine für alle, volle Reihen ärgern die anderen, wer übrig bleibt gewinnt",
        .liveGameTicTacToeName: "Tic Tac Toe",
        .liveGameTicTacToeBody: "Drei in einer Reihe zu zweit, auf Wunsch mit Extras",
        .liveGameFourInARowName: "Vier in einer Reihe",
        .liveGameFourInARowBody: "Vier in einer Reihe zu zweit, auf Wunsch mit Spezialsteinen und Extras",
        .liveGameChessName: "Schach",
        .liveGameChessBody: "Der Klassiker zu zweit, mit Schachuhr",
        .liveGameOddOneOutName: "Odd One Out",
        .liveGameOddOneOutBody: "Eine Kachel ist anders: Wer findet sie zuerst?",
        .liveGameYatziName: "Würfelpoker",
        .liveGameYatziBody: "Fünf Würfel, drei Würfe, 15 Felder zum Füllen",
        .liveGameUndercoverName: "Undercover",
        .liveGameUndercoverBody: "Den Undercover-Spieler durch Umschreibungen entlarven",
        .liveGameBoomGridName: "Boom Grid",
        .liveGameBoomGridBody: "Wähl geheim einen Schritt und eine Bombe, dann geht alles auf einmal los. Wer übrig bleibt, gewinnt",
        .liveGameTowerName: "Stack Tower",
        .liveGameTowerBody: "Ein Turm für alle, reihum legt jeder einen Block. Wer ihn umwirft, ist schuld",
        .liveGameWhoWroteItName: "Wer hat’s geschrieben?",
        .liveGameWhoWroteItBody: "Alle schreiben einen Text über sich. Dann findet heraus, welcher Text von wem ist",
        .liveGameMazeName: "Schneaggman",
        .liveGameMazeBody: "Die einen laufen durchs Labyrinth und fressen alle Punkte, die anderen jagen sie als Geister",
        .liveGameSaltName: "Salz!",
        .liveGameSaltBody: "Macht seltsame Aufgaben auf dem Hof. Einer von euch ist der Verräter und salzt die Schnecken",
        .liveGameTarockName: "Tarock",
        .liveGameTarockBody: "Königrufen zu viert: Spiel ersteigern, König rufen und die meisten Punkte stechen. Freie Plätze übernimmt der Computer",
        .liveGameSwipeName: "Swipe",
        .liveGameSwipeBody: "Alle sehen denselben Pfeil: Wisch mit oder gegen ihn, wer falsch oder zu spät ist, fliegt raus",
        .liveGameSchneaggoName: "Schneaggo",
        .liveGameSchneaggoBody: "Farbe oder Zeichen treffen und als Erster alle Karten loswerden. Für 2 bis 50 Spieler, der Computer spielt auch mit",
        .liveGameBlackjackName: "Blackjack",
        .liveGameBlackjackBody: "Näher an 21 als die Bank, aber nicht drüber. Für 1 bis 7 Spieler mit Spielchips, der Computer spielt auch mit",
        .liveGameDrawGuessName: "Malen & Raten",
        .liveGameDrawGuessBody: "Einer malt, alle anderen raten, was es ist. Für 2 bis 12 Spieler",
        .liveGameRodeoName: "Schneagg Rodeo",
        .liveGameRodeoBody: "Alle reiten gleichzeitig und schicken den anderen Raben. Für 2 bis 8 Spieler, der Computer spielt auch mit",
        .liveGameRunnerName: "Schneagga-Rennen",
        .liveGameRunnerBody: "Mit Skateboards durch Vorarlberg: weich allem aus und schubs die anderen von der Strecke. 1 bis 8 Spieler",
        .liveGameElementsName: "Feuer & Wasser",
        .liveGameElementsBody: "Gemeinsam durch den Tempel: jeder ist ein Element, und nur das eigene lässt dich durch. Für 2 bis 4 Spieler, oder zwei Teams im Rennen",
        .liveGameRacerName: "Brennerautobahn",
        .liveGameRacerBody: "Durch dichten Verkehr in den Bergen: überhole knapp und ramm die anderen zur Seite. 1 bis 8 Fahrer",
        .liveGameCategoriesName: "Stadt-Land-Fluss",
        .liveGameCategoriesBody: "Ein Buchstabe, viele Kategorien: finde für jede ein Wort, bevor die Zeit um ist",
        .liveGamePartyName: "Party",
        .liveGamePartyBody: "5 zufällige Spiele hintereinander, wer am häufigsten gewinnt, gewinnt die Party",
        .mapSightingPoliceTitle: "Polizei gesichtet",
        .mapSightingRadarTitle: "Mobiles Radar gesichtet",
        .mapSightingPoliceAreaTitle: "Polizei in %1$@ gesichtet",
        .mapSightingRadarAreaTitle: "Mobiles Radar in %1$@ gesichtet",
        .publicEventHobbyTitle: "Neues Event zu deinem Hobby %1$@",
        .publicEventHobbyAreaTitle: "Neues Event zu deinem Hobby %1$@ in %2$@",
        .publicEventNearbyTitle: "Neues Event in deiner Nähe",
        .publicEventAreaTitle: "Neues Event in %1$@",
        .eventReminderTitle: "Erinnerung: %1$@",
        .eventReminderBody: "Beginnt in %1$@",
        .eventReminderBodyAt: "Beginnt am %1$@",
        .eventSignupReminderBody: "Die Anmeldung endet am %1$@. Bist du dabei?",
        .eventSignedUpBody: "Du hast einen Platz, du bist dabei! Beginnt am %1$@",
        .eventNotSignedUpBody: "Die Anmeldung ist zu und das Event ist voll, du hast keinen Platz bekommen",
        .leadDay: "%1$ld Tag",
        .leadDays: "%1$ld Tage",
        .leadHours: "%1$ld Std.",
        .leadMinutes: "%1$ld Min.",
        .eventCancelledBody: "%1$@ hat das Event abgesagt",
        .eventStartAndLocationBody: "%1$@ hat den Start auf %2$@ verschoben und den Ort geändert",
        .eventStartBody: "%1$@ hat den Start auf %2$@ verschoben",
        .eventLocationBody: "%1$@ hat den Ort geändert",
        .eventChangedBody: "%1$@ hat das Event aktualisiert",
    ]

    private static let austrianGermanStrings: [NotificationStringKey: String] = [
        .image: "Bild",
        .audio: "Audio",
        .poll: "Umfrog",
        .message: "Nochricht",
        .youHaveNewMessages: "Du hosch neue Nachrichta",
        .newMessageGroupTitle: "%1$@ @ %2$@",
        .newMessageReaction: "%1$@ hot uf dine %2$@ reagiert",
        .newFriendRequestTitle: "Freundschaftsanfrog von %1$@",
        .newFriendRequestBody: "%1$@ will din Freund sei",
        .newFriendAcceptedTitle: "Freundschaftafrog agno",
        .newFriendAcceptedBody: "%1$@ isch jetzt din Freund",
        .ownBirthdayTitle: "Alles Gute zum Geburtstag! 🎂",
        .ownBirthdayBody: "Viel Spaß und an schöna Tag!",
        .friendBirthdayTitle: "%1$@ hot hüt Geburtstag! 🎂",
        .friendBirthdayBody: "Vergiss ned zum gratuliera!",
        .newEventTitle: "%1$@ hot a neus Event erstellt",
        .eventInviteTitle: "%1$@ hot di zu nam Event iglada",
        .mapSightingPoliceTitle: "Polizei gseaha",
        .mapSightingRadarTitle: "Mobiles Radar gseaha",
        .mapSightingPoliceAreaTitle: "Polizei in %1$@ gseaha",
        .mapSightingRadarAreaTitle: "Mobiles Radar in %1$@ gseaha",
        .publicEventHobbyTitle: "Neus Event zu dinam Hobby %1$@",
        .publicEventHobbyAreaTitle: "Neus Event zu dinam Hobby %1$@ in %2$@",
        .publicEventNearbyTitle: "Neus Event bei dir in da Nähe",
        .publicEventAreaTitle: "Neus Event in %1$@",
        .eventReminderTitle: "Erinnerung: %1$@",
        .eventReminderBody: "Startet in %1$@",
        .eventReminderBodyAt: "Startet am %1$@",
        .leadDay: "%1$ld Tag",
        .leadDays: "%1$ld Täg",
        .leadHours: "%1$ld Std.",
        .leadMinutes: "%1$ld Min.",
        .eventCancelledBody: "%1$@ hot s Event abgseit",
        .eventStartAndLocationBody: "%1$@ hot da Start uf %2$@ verschoba und da Ort gändert",
        .eventStartBody: "%1$@ hot da Start uf %2$@ verschoba",
        .eventLocationBody: "%1$@ hot da Ort gändert",
        .eventChangedBody: "%1$@ hot s Event aktualisiert",
        .eventSignupReminderBody: "D Anmeldung endet am %1$@. Bisch dabei?",
        .eventSignedUpBody: "Du hosch an Platz, du bisch dabei! Startet am %1$@",
        .eventNotSignedUpBody: "D Anmeldung isch zua und s Event isch voll, du hosch kuan Platz kriagt",
        .gameInviteTitle: "%1$@ ladet di zu %2$@ i",
        .gameInviteUnknownTitle: "%1$@ ladet di zu nam Spiel i",
        .gameInviteUpdateBody: "Bitte aktualisier d App, zum des spiela",
        .liveGameGuessName: "Schneaggguess",
        .liveGameGuessBody: "Alle seahand s gliche Stroßafoto: Wer tippt am nöchsta?",
        .liveGameIoName: "Schneagg.io",
        .liveGameIoBody: "Lenk din Schneagg, fahr um a Land umme und schnied d Spura vo da andra durch",
        .liveGameJassName: "Jass",
        .liveGameJassBody: "Mit 36 Karta: zwoa gega zwoa oda Steigera. Freie Plätz übernimmt da Computer",
        .liveGameWordleName: "Wörter rota",
        .liveGameWordleBody: "Alle suachand zur glicha Zit s gliche Wort",
        .liveGameBlockfallName: "Blockfall",
        .liveGameBlockfallBody: "Gliche Stüa für alle, volle Reiha ärgrand die andra, wer übrig bliebt gwinnt",
        .liveGameTicTacToeName: "Tic Tac Toe",
        .liveGameTicTacToeBody: "Drü in na Reihe z zwoat, wenn ihr wennd mit Extras",
        .liveGameFourInARowName: "Vier in a Reihe",
        .liveGameFourInARowBody: "Vier in na Reihe z zwoat, wenn ihr wennd mit Spezialstüa und Extras",
        .liveGameChessName: "Schach",
        .liveGameChessBody: "Da Klassiker z zwoat, mit Schachuhr",
        .liveGameOddOneOutName: "Odd One Out",
        .liveGameOddOneOutBody: "Ua Kachel isch andersch: Wer findet se zerscht?",
        .liveGameYatziName: "Würfelpoker",
        .liveGameYatziBody: "Füf Würfel, drü Würf, 15 Fealder zum Fülla",
        .liveGameUndercoverName: "Undercover",
        .liveGameUndercoverBody: "Da Undercover entlarva, indeam du din geheims Wort umschriebsch",
        .liveGameBoomGridName: "Boom Grid",
        .liveGameBoomGridBody: "Wähl gheim an Schritt und a Bombe, denn goht alles uf uamol los. Wer übrig bliebt, gwinnt",
        .liveGameTowerName: "Turm",
        .liveGameTowerBody: "Uan Turm für alle, reihum legt jeder an Block. Wer ean umwirft, isch schuld",
        .liveGameWhoWroteItName: "Wer hot's gschrieba?",
        .liveGameWhoWroteItBody: "Alle schrieband an Text über sich. Denn findand usse, welcha Text vo weam isch",
        .liveGameMazeName: "Schneaggman",
        .liveGameMazeBody: "Die uana loufand durchs Labyrinth und freassand alle Punkte, die andra jagand se als Geister",
        .liveGameSaltName: "Salz!",
        .liveGameSaltBody: "Machand komische Ufgaba ufam Hof. Uana vo euch isch da Verräter und salzt d Schneagga",
        .liveGameTarockName: "Tarock",
        .liveGameTarockBody: "Königrüafa zu viert: Spiel ersteigera, König rüafa und die meista Punkte steacha. Freie Plätz übernimmt da Computer",
        .liveGameSwipeName: "Swipe",
        .liveGameSwipeBody: "Alle seahand da gliche Pfeil: Wüsch mit eam oda gega ean, wer falsch oda z spät isch, flügt usse",
    ]

    private static let italianStrings: [NotificationStringKey: String] = [
        .image: "immagine",
        .audio: "audio",
        .poll: "sondaggio",
        .file: "file",
        .viewOncePhoto: "Foto, visualizza una volta",
        .viewOnceVoice: "Messaggio vocale, ascolta una volta",
        .viewOnceText: "Messaggio, visualizza una volta",
        .viewOnceFile: "File, scarica una volta",
        .message: "messaggio",
        .youHaveNewMessages: "Hai nuovi messaggi",
        .newMessageGroupTitle: "%1$@ @ %2$@",
        .newMessageReaction: "%1$@ ha reagito al tuo %2$@",
        .newFriendRequestTitle: "Richiesta di amicizia da %1$@",
        .newFriendRequestBody: "%1$@ vuole essere tuo amico",
        .newFriendAcceptedTitle: "Richiesta di amicizia accettata",
        .newFriendAcceptedBody: "%1$@ è ora tuo amico",
        .ownBirthdayTitle: "Buon compleanno! 🎂",
        .ownBirthdayBody: "Ti auguriamo una giornata meravigliosa!",
        .friendBirthdayTitle: "%1$@ oggi compie gli anni! 🎂",
        .friendBirthdayBody: "Non dimenticare di fargli gli auguri!",
        .newEventTitle: "%1$@ ha creato un nuovo evento",
        .eventInviteTitle: "%1$@ ti ha invitato a un evento",
        .gameInviteTitle: "%1$@ ti invita a %2$@",
        .gameInviteUnknownTitle: "%1$@ ti invita a una partita",
        .gameInviteUpdateBody: "Aggiorna l'app per giocare",
        .liveGameGuessName: "Schneaggguess",
        .liveGameGuessBody: "Tutti vedono la stessa foto: chi si avvicina di più?",
        .liveGameIoName: "Schneagg.io",
        .liveGameIoBody: "Guida la tua lumaca, circonda terreni e taglia le scie degli altri",
        .liveGameJassName: "Jass",
        .liveGameJassBody: "Con 36 carte: due contro due o Steigern. Il computer occupa i posti liberi",
        .liveGameWordleName: "Indovina la parola",
        .liveGameWordleBody: "Tutti cercano la stessa parola nello stesso momento",
        .liveGameBlockfallName: "Blockfall",
        .liveGameBlockfallBody: "Stessi pezzi per tutti, le righe piene disturbano gli altri, vince chi resta",
        .liveGameTicTacToeName: "Tris",
        .liveGameTicTacToeBody: "Tre in fila in due, con varianti se vuoi",
        .liveGameFourInARowName: "Quattro in fila",
        .liveGameFourInARowBody: "Quattro in fila in due, con dischi speciali e varianti se vuoi",
        .liveGameChessName: "Scacchi",
        .liveGameChessBody: "Il classico per due, con orologio da scacchi",
        .liveGameOddOneOutName: "Odd One Out",
        .liveGameOddOneOutBody: "Una tessera è diversa: chi la trova per primo?",
        .liveGameYatziName: "Poker di dadi",
        .liveGameYatziBody: "Cinque dadi, tre lanci, 15 caselle da riempire",
        .liveGameUndercoverName: "Undercover",
        .liveGameUndercoverBody: "Smascherare l'infiltrato descrivendo la parola segreta",
        .liveGameBoomGridName: "Boom Grid",
        .liveGameBoomGridBody: "Scegli in segreto un passo e una bomba, poi esplode tutto insieme. Vince chi resta",
        .liveGameTowerName: "Stack Tower",
        .liveGameTowerBody: "Una torre per tutti, a turno un blocco a testa. Chi la fa cadere ha la colpa",
        .liveGameWhoWroteItName: "Chi l’ha scritto?",
        .liveGameWhoWroteItBody: "Ognuno scrive un testo su di sé. Poi scoprite di chi è ogni testo",
        .liveGameMazeName: "Schneaggman",
        .liveGameMazeBody: "Alcuni corrono nel labirinto e mangiano tutti i punti, gli altri sono fantasmi e li inseguono",
        .liveGameSaltName: "Sale!",
        .liveGameSaltBody: "Fate compiti strani nella fattoria. Uno di voi è l’impostore e sala le lumache",
        .liveGameTarockName: "Tarock",
        .liveGameTarockBody: "Königrufen in quattro: vinci l’asta, chiama un re e prendi più punti. Il computer occupa i posti liberi",
        .liveGameSwipeName: "Swipe",
        .liveGameSwipeBody: "Tutti vedono la stessa freccia: scorri nel suo verso o contro, chi sbaglia o è lento è fuori",
        .liveGameSchneaggoName: "Schneaggo",
        .liveGameSchneaggoBody: "Abbina colore o simbolo e resta per primo senza carte. Da 2 a 50 giocatori, gioca anche il computer",
        .liveGameBlackjackName: "Blackjack",
        .liveGameBlackjackBody: "Più vicino a 21 del banco, senza superarlo. Da 1 a 7 giocatori con fiches di gioco, gioca anche il computer",
        .liveGameDrawGuessName: "Disegna e indovina",
        .liveGameDrawGuessBody: "Uno disegna, tutti gli altri indovinano. Da 2 a 12 giocatori",
        .liveGameRodeoName: "Schneagg Rodeo",
        .liveGameRodeoBody: "Si cavalca tutti insieme e si mandano corvi agli altri. Da 2 a 8 giocatori, gioca anche il computer",
        .liveGameRunnerName: "Corsa lumaca",
        .liveGameRunnerBody: "In skateboard attraverso il Vorarlberg: schiva gli ostacoli e spingi gli altri fuori pista. Da 1 a 8 giocatori",
        .liveGameElementsName: "Fuoco e acqua",
        .liveGameElementsBody: "Insieme attraverso il tempio: ognuno è un elemento, e solo il proprio lascia passare. Da 2 a 4 giocatori, o due squadre in gara",
        .liveGameRacerName: "Brennerautobahn",
        .liveGameRacerBody: "Nel traffico tra le montagne: sorpassa per un pelo e sperona gli altri. Da 1 a 8 piloti",
        .liveGameCategoriesName: "Nomi, cose, città",
        .liveGameCategoriesBody: "Una lettera, tante categorie: trova una parola per ognuna prima che scada il tempo",
        .liveGamePartyName: "Party",
        .liveGamePartyBody: "5 giochi a caso di fila, vince chi ne vince di più",
        .mapSightingPoliceTitle: "Polizia avvistata",
        .mapSightingRadarTitle: "Autovelox mobile avvistato",
        .mapSightingPoliceAreaTitle: "Polizia avvistata in %1$@",
        .mapSightingRadarAreaTitle: "Autovelox mobile avvistato in %1$@",
        .publicEventHobbyTitle: "Nuovo evento per il tuo hobby %1$@",
        .publicEventHobbyAreaTitle: "Nuovo evento per il tuo hobby %1$@ in %2$@",
        .publicEventNearbyTitle: "Nuovo evento vicino a te",
        .publicEventAreaTitle: "Nuovo evento in %1$@",
        .eventReminderTitle: "Promemoria: %1$@",
        .eventReminderBody: "Inizia tra %1$@",
        .eventReminderBodyAt: "Inizia il %1$@",
        .eventSignupReminderBody: "Le iscrizioni chiudono il %1$@. Partecipi?",
        .eventSignedUpBody: "Hai un posto, partecipi! Inizia il %1$@",
        .eventNotSignedUpBody: "Le iscrizioni sono chiuse e l'evento è al completo, non hai ottenuto un posto",
        .leadDay: "%1$ld giorno",
        .leadDays: "%1$ld giorni",
        .leadHours: "%1$ld h",
        .leadMinutes: "%1$ld min",
        .eventCancelledBody: "%1$@ ha annullato l'evento",
        .eventStartAndLocationBody: "%1$@ ha spostato l'inizio a %2$@ e cambiato il luogo",
        .eventStartBody: "%1$@ ha spostato l'inizio a %2$@",
        .eventLocationBody: "%1$@ ha cambiato il luogo",
        .eventChangedBody: "%1$@ ha aggiornato l'evento",
    ]
}
