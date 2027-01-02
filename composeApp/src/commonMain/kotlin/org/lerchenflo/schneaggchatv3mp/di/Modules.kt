package org.lerchenflo.schneaggchatv3mp.di

import io.github.lerchenflo.voicemessages.VoiceMessageFiles
import kotlinx.io.files.Path
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.binds
import org.koin.dsl.module
import org.lerchenflo.schneaggchatv3mp.VOICEMSG_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.announcement.data.RemoteAnnouncementRepository
import org.lerchenflo.schneaggchatv3mp.announcement.data.remote.AnnouncementRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.announcement.data.remote.KtorAnnouncementRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.announcement.domain.AnnouncementRepository
import org.lerchenflo.schneaggchatv3mp.app.AppLifecycleManager
import org.lerchenflo.schneaggchatv3mp.app.ApplicationScope
import org.lerchenflo.schneaggchatv3mp.app.GlobalViewModel
import org.lerchenflo.schneaggchatv3mp.app.SessionCache
import org.lerchenflo.schneaggchatv3mp.app.data.DefaultActionChannel
import org.lerchenflo.schneaggchatv3mp.app.data.DefaultDataSyncCoordinator
import org.lerchenflo.schneaggchatv3mp.app.data.DefaultErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.data.LocalSessionTerminator
import org.lerchenflo.schneaggchatv3mp.app.data.RemoteAppInfoRepository
import org.lerchenflo.schneaggchatv3mp.app.data.remote.AppInfoRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.app.data.remote.KtorAppInfoRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.app.domain.ActionChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.AppInfoRepository
import org.lerchenflo.schneaggchatv3mp.app.domain.DataSyncCoordinator
import org.lerchenflo.schneaggchatv3mp.app.domain.ErrorChannel
import org.lerchenflo.schneaggchatv3mp.app.domain.Logger
import org.lerchenflo.schneaggchatv3mp.app.domain.SessionTerminator
import org.lerchenflo.schneaggchatv3mp.app.logging.RoomLoggingRepository
import org.lerchenflo.schneaggchatv3mp.app.navigation.Navigator
import org.lerchenflo.schneaggchatv3mp.app.navigation.Route
import org.lerchenflo.schneaggchatv3mp.chat.data.BackgroundSender
import org.lerchenflo.schneaggchatv3mp.chat.data.ChatHistoryLoader
import org.lerchenflo.schneaggchatv3mp.chat.data.ChatPictureDownloader
import org.lerchenflo.schneaggchatv3mp.chat.data.ChatResponseWriter
import org.lerchenflo.schneaggchatv3mp.chat.data.MessageContentCodec
import org.lerchenflo.schneaggchatv3mp.chat.data.MessageHandler
import org.lerchenflo.schneaggchatv3mp.chat.data.OfflineFirstChatListRepository
import org.lerchenflo.schneaggchatv3mp.chat.data.OfflineFirstChatRepository
import org.lerchenflo.schneaggchatv3mp.chat.data.OfflineFirstMessageRepository
import org.lerchenflo.schneaggchatv3mp.chat.data.OfflineFirstUserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.chat.data.OfflineFirstUserRepository
import org.lerchenflo.schneaggchatv3mp.chat.data.PlainMessageContentCodec
import org.lerchenflo.schneaggchatv3mp.chat.data.ReceivedImageGallerySaver
import org.lerchenflo.schneaggchatv3mp.chat.data.UserResponseWriter
import org.lerchenflo.schneaggchatv3mp.chat.data.local.ChatLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.LookedUpUserLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.MessageLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.RoomChatDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.RoomLookedUpUserDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.RoomMessageDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.RoomUserDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.local.UserLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.ChatRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.KtorChatRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.KtorMessageRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.KtorUserRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.MessageRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.chat.data.remote.UserRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatListRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.ChatRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserIdentityRepository
import org.lerchenflo.schneaggchatv3mp.chat.domain.UserRepository
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.ChatViewModel
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chat.MediaDownloadTracker
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chatdetails.ChatDetailsViewModel
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chatdetails.birthdays.BirthdaysViewModel
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chatdetails.sharedcontent.SharedContentTab
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chatdetails.sharedcontent.SharedContentViewModel
import org.lerchenflo.schneaggchatv3mp.chat.presentation.chatselector.ChatSelectorViewModel
import org.lerchenflo.schneaggchatv3mp.chat.presentation.imageviewer.ImageViewerViewModel
import org.lerchenflo.schneaggchatv3mp.chat.presentation.newchat.GroupCreatorViewModel
import org.lerchenflo.schneaggchatv3mp.chat.presentation.newchat.NewChatViewModel
import org.lerchenflo.schneaggchatv3mp.chat.presentation.userpopup.UserPopupViewModel
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.OfflineFirstChatExtensionRepository
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.local.ChatExtensionLocalDataSource
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.local.RoomChatExtensionDataSource
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.remote.ChatExtensionRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.remote.KtorChatExtensionRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionRepository
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.ChatExtensionViewModel
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.gifts.GiftListViewModel
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.quotes.QuotesViewModel
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.route.RouteViewModel
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.sharedtext.SharedTextViewModel
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.split.SplitViewModel
import org.lerchenflo.schneaggchatv3mp.chatextensions.presentation.split.editor.SplitExpenseEditorViewModel
import org.lerchenflo.schneaggchatv3mp.datasource.database.AppDatabase
import org.lerchenflo.schneaggchatv3mp.datasource.database.CreateAppDatabase
import org.lerchenflo.schneaggchatv3mp.datasource.network.auth.AppAuthEventSink
import org.lerchenflo.schneaggchatv3mp.datasource.network.auth.AuthClock
import org.lerchenflo.schneaggchatv3mp.datasource.network.auth.AuthEventSink
import org.lerchenflo.schneaggchatv3mp.datasource.network.auth.AuthLog
import org.lerchenflo.schneaggchatv3mp.datasource.network.auth.AuthRefreshApi
import org.lerchenflo.schneaggchatv3mp.datasource.network.auth.AuthSessionManager
import org.lerchenflo.schneaggchatv3mp.datasource.network.auth.AuthSessionStore
import org.lerchenflo.schneaggchatv3mp.datasource.network.auth.KtorAuthRefreshApi
import org.lerchenflo.schneaggchatv3mp.datasource.network.auth.LoggingAuthLog
import org.lerchenflo.schneaggchatv3mp.datasource.network.auth.PreferenceAuthSessionStore
import org.lerchenflo.schneaggchatv3mp.datasource.network.auth.SystemAuthClock
import org.lerchenflo.schneaggchatv3mp.datasource.network.socket.SocketConnectionManager
import org.lerchenflo.schneaggchatv3mp.datasource.network.util.MediaDownloadThrottle
import org.lerchenflo.schneaggchatv3mp.datasource.preferences.Preferencemanager
import org.lerchenflo.schneaggchatv3mp.events.data.OfflineFirstEventRepository
import org.lerchenflo.schneaggchatv3mp.events.data.local.EventLocalDataSource
import org.lerchenflo.schneaggchatv3mp.events.data.local.RoomEventDataSource
import org.lerchenflo.schneaggchatv3mp.events.data.remote.EventRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.events.data.remote.KtorEventRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.events.domain.Event
import org.lerchenflo.schneaggchatv3mp.events.domain.EventRepository
import org.lerchenflo.schneaggchatv3mp.events.presentation.EventsViewModel
import org.lerchenflo.schneaggchatv3mp.events.presentation.detail.EventDetailViewModel
import org.lerchenflo.schneaggchatv3mp.events.presentation.invites.EventInvitesViewModel
import org.lerchenflo.schneaggchatv3mp.feedback.data.OfflineFirstFeedbackRepository
import org.lerchenflo.schneaggchatv3mp.feedback.data.local.FeedbackLocalDataSource
import org.lerchenflo.schneaggchatv3mp.feedback.data.local.RoomFeedbackDataSource
import org.lerchenflo.schneaggchatv3mp.feedback.data.remote.FeedbackRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.feedback.data.remote.KtorFeedbackRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackRepository
import org.lerchenflo.schneaggchatv3mp.feedback.presentation.FeedbackViewModel
import org.lerchenflo.schneaggchatv3mp.games.data.DataStoreCChallengeStreakRepository
import org.lerchenflo.schneaggchatv3mp.games.data.DataStoreGameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.data.InMemoryGameDifficultyRepository
import org.lerchenflo.schneaggchatv3mp.games.data.music.GameMusicPlayer
import org.lerchenflo.schneaggchatv3mp.games.data.sound.GameSoundPlayer
import org.lerchenflo.schneaggchatv3mp.games.data.LocalPlayerRepository
import org.lerchenflo.schneaggchatv3mp.games.data.RemoteGameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.data.RemoteRecapRepository
import org.lerchenflo.schneaggchatv3mp.games.data.RemoteSchneaggguessRepository
import org.lerchenflo.schneaggchatv3mp.games.data.live.LiveGameSocket
import org.lerchenflo.schneaggchatv3mp.games.data.live.SocketLiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.data.local.PlayerLocalDataSource
import org.lerchenflo.schneaggchatv3mp.games.data.local.RoomPlayerDataSource
import org.lerchenflo.schneaggchatv3mp.games.data.local.SCHNEAGGGUESS_REGION_FILE_NAME
import org.lerchenflo.schneaggchatv3mp.games.data.local.SchneaggguessRegionFile
import org.lerchenflo.schneaggchatv3mp.games.data.remote.GameRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.games.data.remote.KtorGameRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.games.data.remote.KtorSchneaggguessRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.games.data.remote.SchneaggguessRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.games.domain.GameDifficultyRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameHighscoreRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.GameSaveRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.music.GameMusic
import org.lerchenflo.schneaggchatv3mp.games.domain.sound.GameSounds
import org.lerchenflo.schneaggchatv3mp.games.domain.PlayerRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.RecapRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.cchallenge.CChallengeStreakRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.live.LiveGamesRepository
import org.lerchenflo.schneaggchatv3mp.games.domain.schneaggguess.SchneaggguessRepository
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameDifficultyViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.GameSelectorViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.GlobalRankingViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.HighscoresViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.PlayerSelector.PlayerSelectorViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.cchallenge.CChallengeViewmodel
import org.lerchenflo.schneaggchatv3mp.games.presentation.crossword.CrosswordViewmodel
import org.lerchenflo.schneaggchatv3mp.games.presentation.dartcounter.DartCounterViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.featurequiz.FeatureQuizViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.fourinarow.FourInARowViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.game2048.Game2048ViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.gridrush.GridRushViewmodel
import org.lerchenflo.schneaggchatv3mp.games.presentation.honeycomb.HoneycombViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.jasscounter.JassCounterViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.LiveGamesViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.blockfall.BlockfallLiveViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.board.BoardLiveViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.boomgrid.BoomGridViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.chess.ChessLiveViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.jass.JassLiveViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.maze.MazeLiveViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.oddoneout.OddOneOutLiveViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.elements.ElementsViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.racer.RacerLiveViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.runner.RunnerLiveViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.salt.SaltViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggguess.GuessLiveViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggio.IoLiveViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.blackjack.BlackjackViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.schneaggo.SchneaggoViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.swipe.SwipeViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.tarock.TarockViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.tower.TowerLiveViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.undercover.UndercoverLiveViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.drawguess.DrawGuessViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.rodeo.RodeoLiveViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.categories.CategoriesViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.whowroteit.WhoWroteItViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.wordle.WordleRaceViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.live.yatzi.YatziLiveViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.morse.MorseViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.oddoneout.OddOneOutViewmodel
import org.lerchenflo.schneaggchatv3mp.games.presentation.recap.RecapViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggahus.SchneaggaHusViewmodel
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.game.SchneaggguessGameViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggguess.selector.SchneaggguessSelectorViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.schneaggrodeo.SchneaggRodeoViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.snailrush.SnailRushViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.tetris.TetrisViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.tictactoe.TicTacToeViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.towerstack.TowerstackViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.undercover.UndercoverViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.wordle.WordleViewModel
import org.lerchenflo.schneaggchatv3mp.games.presentation.yatzi.YatziViewModel
import org.lerchenflo.schneaggchatv3mp.login.data.RemoteAuthRepository
import org.lerchenflo.schneaggchatv3mp.login.data.remote.AuthRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.login.data.remote.KtorAuthRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.login.domain.AuthRepository
import org.lerchenflo.schneaggchatv3mp.login.presentation.autologincredchecker.AutoLoginCredCheckerViewModel
import org.lerchenflo.schneaggchatv3mp.login.presentation.emailverifiedcheck.EmailVerifiedCheckViewModel
import org.lerchenflo.schneaggchatv3mp.login.presentation.login.LoginViewModel
import org.lerchenflo.schneaggchatv3mp.login.presentation.signup.SignUpViewModel
import org.lerchenflo.schneaggchatv3mp.offlinequeue.data.RoomOfflineQueue
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.OfflineQueue
import org.lerchenflo.schneaggchatv3mp.offlinequeue.domain.QueuedActionSender
import org.lerchenflo.schneaggchatv3mp.schneaggmap.data.OfflineFirstMapRepository
import org.lerchenflo.schneaggchatv3mp.schneaggmap.data.local.MapLocalDataSource
import org.lerchenflo.schneaggchatv3mp.schneaggmap.data.local.RoomMapDataSource
import org.lerchenflo.schneaggchatv3mp.schneaggmap.data.remote.KtorMapRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.schneaggmap.data.remote.MapRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.MapLayersSource
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.MapRepository
import org.lerchenflo.schneaggchatv3mp.schneaggmap.presentation.SchneaggmapViewModel
import org.lerchenflo.schneaggchatv3mp.schneaggmap.presentation.friendcompass.FriendCompassViewModel
import org.lerchenflo.schneaggchatv3mp.settings.data.DataStoreSettingsRepository
import org.lerchenflo.schneaggchatv3mp.settings.data.remote.KtorSettingsRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.settings.data.remote.SettingsRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.settings.domain.SettingsRepository
import org.lerchenflo.schneaggchatv3mp.settings.presentation.SettingsViewModel
import org.lerchenflo.schneaggchatv3mp.settings.presentation.SharedSettingsViewmodel
import org.lerchenflo.schneaggchatv3mp.settings.presentation.appearancesettings.AppearanceSettingsViewModel
import org.lerchenflo.schneaggchatv3mp.settings.presentation.devsettings.DevSettingsViewModel
import org.lerchenflo.schneaggchatv3mp.settings.presentation.devsettings.announcements.AnnouncementAdminViewModel
import org.lerchenflo.schneaggchatv3mp.settings.presentation.loggedindevices.LoggedInDevicesViewModel
import org.lerchenflo.schneaggchatv3mp.settings.presentation.miscSettings.MiscSettingsViewModel
import org.lerchenflo.schneaggchatv3mp.settings.presentation.notificationareas.NotificationAreaEditorViewModel
import org.lerchenflo.schneaggchatv3mp.settings.presentation.notificationareas.NotificationAreasViewModel
import org.lerchenflo.schneaggchatv3mp.settings.presentation.notificationsettings.NotificationSettingsViewModel
import org.lerchenflo.schneaggchatv3mp.settings.presentation.privacyandsecurity.PrivacyAndSecurityViewModel
import org.lerchenflo.schneaggchatv3mp.settings.presentation.privacysetup.PrivacySetupViewModel
import org.lerchenflo.schneaggchatv3mp.settings.presentation.schneaggmapsettings.SchneaggmapSettingsViewModel
import org.lerchenflo.schneaggchatv3mp.settings.presentation.usersettings.UserSettingsViewModel
import org.lerchenflo.schneaggchatv3mp.sharedUi.text.ComboAnnotationNames
import org.lerchenflo.schneaggchatv3mp.tags.data.OfflineFirstTagRepository
import org.lerchenflo.schneaggchatv3mp.tags.data.local.RoomTagDataSource
import org.lerchenflo.schneaggchatv3mp.tags.data.local.TagLocalDataSource
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.KtorTagRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.tags.data.remote.TagRemoteDataSource
import org.lerchenflo.schneaggchatv3mp.tags.domain.TagRepository
import org.lerchenflo.schneaggchatv3mp.tags.presentation.aboutme.AboutMeViewModel
import org.lerchenflo.schneaggchatv3mp.tools.presentation.coinflip.CoinFlipViewModel
import org.lerchenflo.schneaggchatv3mp.tools.presentation.fingerpicker.FingerPickerViewModel
import org.lerchenflo.schneaggchatv3mp.tools.presentation.fuelcalculator.FuelCalculatorViewModel
import org.lerchenflo.schneaggchatv3mp.utilities.device.AppVersion
import org.lerchenflo.schneaggchatv3mp.utilities.device.LanguageService
import org.lerchenflo.schneaggchatv3mp.utilities.media.PictureManager

enum class HTTPCLIENTTYPE {
    AUTHENTICATED,
    NOT_AUTHENTICATED,
    SOCKET
}




val sharedmodule = module{

    //Database
    single <AppDatabase> { CreateAppDatabase(get()).getDatabase() }

    // App-wide error / action events (shown and handled by App.kt)
    singleOf(::DefaultErrorChannel) bind ErrorChannel::class
    singleOf(::DefaultActionChannel) bind ActionChannel::class

    // Session layer Construction order matters and is
    // cycle-free: the refresh API only needs the NOT_AUTHENTICATED client, the AUTHENTICATED
    // client needs the manager, the remote data sources below need the clients. The sink reaches the
    // session terminator lazily: the terminator needs the manager, which needs the sink.
    single<AuthSessionStore> { PreferenceAuthSessionStore(get()) }
    single<AuthRefreshApi> { KtorAuthRefreshApi(get(named(HTTPCLIENTTYPE.NOT_AUTHENTICATED)), get(), get(), get()) }
    single<AuthEventSink> { AppAuthEventSink(get(), get(), inject<SessionTerminator>(), get(), get<ApplicationScope>()) }
    single<AuthClock> { SystemAuthClock }
    single<AuthLog> { LoggingAuthLog(get(), get<ApplicationScope>()) }
    single {
        AuthSessionManager(
            store = get(),
            api = get(),
            sink = get(),
            clock = get(),
            log = get(),
            scope = get<ApplicationScope>(),
            onlineFlow = SessionCache.onlineFlow,
            appResumedEvents = AppLifecycleManager.appResumedEvent,
        )
    }

    // Remote data sources. Explicit lambdas: the HttpClients are only registered by name.
    single<UserRemoteDataSource> { KtorUserRemoteDataSource(get(named(HTTPCLIENTTYPE.AUTHENTICATED)), get(), get()) }
    single<ChatRemoteDataSource> { KtorChatRemoteDataSource(get(named(HTTPCLIENTTYPE.AUTHENTICATED)), get(), get()) }
    single<MessageRemoteDataSource> { KtorMessageRemoteDataSource(get(named(HTTPCLIENTTYPE.AUTHENTICATED)), get(), get()) }
    single<AuthRemoteDataSource> {
        KtorAuthRemoteDataSource(get(named(HTTPCLIENTTYPE.AUTHENTICATED)), get(named(HTTPCLIENTTYPE.NOT_AUTHENTICATED)), get(), get(), get())
    }
    single<AppInfoRemoteDataSource> { KtorAppInfoRemoteDataSource(get(named(HTTPCLIENTTYPE.NOT_AUTHENTICATED)), get()) }
    single<SettingsRemoteDataSource> { KtorSettingsRemoteDataSource(get(named(HTTPCLIENTTYPE.AUTHENTICATED)), get(), get()) }
    single<EventRemoteDataSource> { KtorEventRemoteDataSource(get(named(HTTPCLIENTTYPE.AUTHENTICATED)), get(), get()) }
    single<TagRemoteDataSource> { KtorTagRemoteDataSource(get(named(HTTPCLIENTTYPE.AUTHENTICATED)), get(), get()) }
    single<MapRemoteDataSource> { KtorMapRemoteDataSource(get(named(HTTPCLIENTTYPE.AUTHENTICATED)), get(), get()) }
    single<ChatExtensionRemoteDataSource> { KtorChatExtensionRemoteDataSource(get(named(HTTPCLIENTTYPE.AUTHENTICATED)), get(), get()) }
    single<FeedbackRemoteDataSource> { KtorFeedbackRemoteDataSource(get(named(HTTPCLIENTTYPE.AUTHENTICATED)), get(), get()) }
    single<AnnouncementRemoteDataSource> { KtorAnnouncementRemoteDataSource(get(named(HTTPCLIENTTYPE.AUTHENTICATED)), get(), get()) }
    single<GameRemoteDataSource> { KtorGameRemoteDataSource(get(named(HTTPCLIENTTYPE.AUTHENTICATED)), get(), get()) }
    single<SchneaggguessRemoteDataSource> { KtorSchneaggguessRemoteDataSource(get(named(HTTPCLIENTTYPE.AUTHENTICATED)), get(), get()) }

    // AUTHENTICATED / NOT_AUTHENTICATED / SOCKET HttpClients are platform-specific (they need a
    // concrete HttpClientEngine) - see androidHttpModule, IosHttpModule, desktopHttpModule. Not
    // declared here.

    singleOf(::Navigator)


    //Repository
    single<SettingsRepository> {
        DataStoreSettingsRepository(
            preferencemanager = get(),
            settingsRemoteDataSource = get(),
            languageService = get(),
            externalScope = get<ApplicationScope>(),
        )
    }
    // One shared queue for all picture and voice message downloads, so they stay under the server's rate limit
    single { MediaDownloadThrottle() }
    // Stored voice message files (bare file names, same folders as before the library took them over)
    single { VoiceMessageFiles.appStorage(desktopAppName = "Schneaggchat", fileNameSuffix = VOICEMSG_FILE_NAME) }
    singleOf(::RoomChatDataSource) bind ChatLocalDataSource::class
    singleOf(::ChatPictureDownloader)
    singleOf(::ChatHistoryLoader)
    singleOf(::ChatResponseWriter)
    singleOf(::OfflineFirstChatRepository) bind ChatRepository::class
    singleOf(::RoomUserDataSource) bind UserLocalDataSource::class
    singleOf(::UserResponseWriter)
    singleOf(::OfflineFirstUserRepository) binds arrayOf(UserRepository::class, QueuedActionSender::class)
    singleOf(::RoomLookedUpUserDataSource) bind LookedUpUserLocalDataSource::class
    single<UserIdentityRepository> {
        OfflineFirstUserIdentityRepository(
            userLocalDataSource = get(),
            lookedUpUserLocalDataSource = get(),
            userRemoteDataSource = get(),
            pictureManager = get(),
            externalScope = get<ApplicationScope>(),
            logger = get(),
            mediaDownloadThrottle = get(),
        )
    }
    singleOf(::RoomMessageDataSource) bind MessageLocalDataSource::class
    // Stage 3 (end-to-end encryption) binds the encrypting codec here
    single<MessageContentCodec> { PlainMessageContentCodec() }
    // Lazy chat repository: the chat sync writes history edges through this handler
    single {
        MessageHandler(
            messageLocalDataSource = get(),
            chatLocalDataSource = get(),
            codec = get(),
            pictureManager = get(),
            voiceFiles = get(),
            chatRepository = lazy { get<ChatRepository>() },
        )
    }
    singleOf(::ReceivedImageGallerySaver)
    singleOf(::MediaDownloadTracker)
    // Explicit lambda so the dispatcher keeps its default (Dispatchers.IO); tests pass their own.
    // Sends and mark-read run in the app-wide scope, so they outlive the screen that started them.
    single {
        OfflineFirstMessageRepository(
            database = get(),
            messageLocalDataSource = get(),
            messageRemoteDataSource = get(),
            pictureManager = get(),
            voiceFiles = get(),
            loggingRepository = get(),
            externalScope = get<ApplicationScope>(),
            mediaDownloadThrottle = get(),
            receivedImageGallerySaver = get(),
            messageHandler = get(),
            chatHistoryLoader = get(),
            offlineQueue = get(),
            appVersion = get(),
        )
    } binds arrayOf(MessageRepository::class, QueuedActionSender::class)
    singleOf(::BackgroundSender)
    // Senders are the repositories bound as QueuedActionSender; lazy, since they use the queue themselves
    single<OfflineQueue> { RoomOfflineQueue(database = get(), senders = lazy { getAll() }, logger = get()) }
    // Explicit lambda so the dispatcher keeps its default (Dispatchers.Default); tests pass their own
    single<ChatListRepository> {
        OfflineFirstChatListRepository(
            userLocalDataSource = get(),
            chatLocalDataSource = get(),
            messageLocalDataSource = get(),
            userIdentityRepository = get(),
            settingsRepository = get(),
            settingsRemoteDataSource = get(),
            offlineQueue = get(),
        )
    }
    singleOf(::RoomLoggingRepository) bind Logger::class
    singleOf(::RoomMapDataSource) bind MapLocalDataSource::class
    singleOf(::RoomEventDataSource) bind EventLocalDataSource::class
    singleOf(::OfflineFirstMapRepository) bind MapRepository::class
    // One per map screen, every map shows the same places, friends and events
    factory { MapLayersSource(get(), get(), get(), get(), ownUserIdFlow = SessionCache.ownUserIdFlow) }
    // Also the sender of its queued answers
    singleOf(::OfflineFirstEventRepository) binds arrayOf(EventRepository::class, QueuedActionSender::class)
    singleOf(::RoomTagDataSource) bind TagLocalDataSource::class
    singleOf(::OfflineFirstTagRepository) bind TagRepository::class
    singleOf(::RemoteAppInfoRepository) bind AppInfoRepository::class
    singleOf(::RoomFeedbackDataSource) bind FeedbackLocalDataSource::class
    singleOf(::OfflineFirstFeedbackRepository) bind FeedbackRepository::class
    singleOf(::RemoteAnnouncementRepository) bind AnnouncementRepository::class
    singleOf(::RemoteAuthRepository) bind AuthRepository::class
    single<SessionTerminator> {
        LocalSessionTerminator(
            database = get(),
            preferencemanager = get(),
            authSessionManager = get(),
            authRepository = get(),
            notifier = get(),
            socketConnectionManager = get(),
            loggingRepository = get(),
            pictureManager = get(),
            voiceFiles = get(),
            externalScope = get<ApplicationScope>(),
        )
    }
    // Explicit lambda for the scope: the sync runs in the app-wide scope, so it outlives the
    // screen that started it. Depends on repositories only, never the other way round.
    single<DataSyncCoordinator> {
        DefaultDataSyncCoordinator(
            userRepository = get(),
            chatRepository = get(),
            messageRepository = get(),
            mapRepository = get(),
            eventRepository = get(),
            chatExtensionRepository = get(),
            feedbackRepository = get(),
            tagRepository = get(),
            userIdentityRepository = get(),
            settingsRepository = get(),
            loggingRepository = get(),
            appVersion = get(),
            externalScope = get<ApplicationScope>(),
        )
    }
    singleOf(::RoomChatExtensionDataSource) bind ChatExtensionLocalDataSource::class
    singleOf(::OfflineFirstChatExtensionRepository) bind ChatExtensionRepository::class
    singleOf(::RemoteGameHighscoreRepository) binds arrayOf(GameHighscoreRepository::class, QueuedActionSender::class)
    // Next to the pictures, in the app-private folder
    single { SchneaggguessRegionFile(file = Path(get<PictureManager>().path(SCHNEAGGGUESS_REGION_FILE_NAME)), logger = get()) }
    singleOf(::RemoteSchneaggguessRepository) binds arrayOf(SchneaggguessRepository::class, QueuedActionSender::class)
    singleOf(::RemoteRecapRepository) bind RecapRepository::class
    singleOf(::RoomPlayerDataSource) bind PlayerLocalDataSource::class
    singleOf(::LocalPlayerRepository) bind PlayerRepository::class
    singleOf(::InMemoryGameDifficultyRepository) bind GameDifficultyRepository::class
    singleOf(::DataStoreGameSaveRepository) bind GameSaveRepository::class
    singleOf(::GameMusicPlayer) bind GameMusic::class
    singleOf(::GameSoundPlayer) bind GameSounds::class
    singleOf(::DataStoreCChallengeStreakRepository) bind CChallengeStreakRepository::class
    // External puzzle archive fetch — no app auth, plain client


    // Socket Connection Manager
    single<SocketConnectionManager> {
        SocketConnectionManager(
            httpClient = get(named(HTTPCLIENTTYPE.SOCKET)),
            authSession = get(),
            // Desktop has no push channel: the socket must survive minimize/unfocus there.
            keepAliveInBackground = get<AppVersion>().isDesktop(),
        )
    }

    // Live games: own socket, only open while the user is in the live games area
    single {
        LiveGameSocket(
            httpClient = get(named(HTTPCLIENTTYPE.SOCKET)),
            authSession = get(),
            settingsRepository = get(),
            logger = get(),
            scope = get<ApplicationScope>(),
            keepAliveInBackground = get<AppVersion>().isDesktop(),
        )
    }
    singleOf(::SocketLiveGamesRepository) bind LiveGamesRepository::class


    //Preferences
    single {
        Preferencemanager(get(), get(), get())
    }
    
    //Language
    singleOf(::LanguageService)

    //App-wide coroutine scope for work that must survive screen/ViewModel lifecycles
    singleOf(::ApplicationScope)

    //Names of the inline text annotations, collected once for the whole app
    singleOf(::ComboAnnotationNames)

    //View model
    singleOf(::GlobalViewModel)


    //Alle viewmodels mit factory für desktop

    // Explicit lambda so the dispatcher keeps its default (Dispatchers.Default); tests pass their own
    viewModel {
        ChatSelectorViewModel(
            errorChannel = get(),
            applicationScope = get(),
            appVersion = get(),
            dataSyncCoordinator = get(),
            chatListRepository = get(),
            messageRepository = get(),
            authRepository = get(),
            appInfoRepository = get(),
            navigator = get(),
            loggingRepository = get(),
            permissionManager = get(),
            settingsRepository = get(),
            announcementRepository = get(),
            feedbackRepository = get(),
            notifier = get(),
            userRepository = get(),
            tagRepository = get(),
        )
    }


    viewModelOf(::BirthdaysViewModel)
    viewModelOf(::AboutMeViewModel)
    viewModelOf(::NotificationAreasViewModel)
    viewModelOf(::PrivacySetupViewModel)
    viewModel { (route: Route.NotificationAreaEditor) ->
        NotificationAreaEditorViewModel(
            route = route,
            settingsRepository = get(),
            locationService = get(),
            errorChannel = get(),
            navigator = get(),
        )
    }

    viewModel { (initialSearchText: String) ->
        NewChatViewModel(
            errorChannel = get(),
            appVersion = get(),
            chatListRepository = get(),
            chatRepository = get(),
            userRepository = get(),
            navigator = get(),
            loggingRepository = get(),
            shareUtils = get(),
            settingsRepository = get(),
            notifier = get(),
            applicationScope = get(),
            tagRepository = get(),
            initialSearchText = initialSearchText,
        )
    }

    // Explicit lambda because the nullable forkFromChatId can't be resolved by viewModelOf
    viewModel { (forkFromChatId: String?) ->
        GroupCreatorViewModel(
            errorChannel = get(),
            chatListRepository = get(),
            chatRepository = get(),
            userIdentityRepository = get(),
            pictureManager = get(),
            navigator = get(),
            forkFromChatId = forkFromChatId,
        )
    }

    viewModelOf(::AutoLoginCredCheckerViewModel)

    viewModelOf(::EmailVerifiedCheckViewModel)

    viewModelOf(::LoginViewModel)

    // Explicit lambda: the two login Strings would be mixed up when resolved by type
    viewModel { (loginIdentifier: String, loginPassword: String) ->
        SignUpViewModel(
            errorChannel = get(),
            dataSyncCoordinator = get(),
            authRepository = get(),
            navigator = get(),
            pictureManager = get(),
            loggingRepository = get(),
            languageService = get(),
            settingsRepository = get(),
            loginIdentifier = loginIdentifier,
            loginPassword = loginPassword,
        )
    }

    // Explicit lambda because the nullable initialEntryId can't be resolved by viewModelOf

    viewModel { (chatId: String) ->
        ChatViewModel(
            errorChannel = get(),
            applicationScope = get(),
            messageRepository = get(),
            userRepository = get(),
            userIdentityRepository = get(),
            chatRepository = get(),
            eventRepository = get(),
            settingsRepository = get(),
            navigator = get(),
            loggingRepository = get(),
            pictureManager = get(),
            permissionsManager = get(),
            voiceFiles = get(),
            mediaDownloadTracker = get(),
            shareUtils = get(),
            appVersion = get(),
            chatId = chatId,
        )

    }

    // Explicit lambda because the runtime chatId can't be resolved by viewModelOf
    viewModel { (chatId: String) ->
        ChatDetailsViewModel(
            errorChannel = get(),
            chatRepository = get(),
            navigator = get(),
            userRepository = get(),
            userIdentityRepository = get(),
            pictureManager = get(),
            eventRepository = get(),
            messageRepository = get(),
            chatExtensionRepository = get(),
            settingsRepository = get(),
            tagRepository = get(),
            applicationScope = get(),
            chatId = chatId,
        )
    }

    // Explicit lambda because the runtime route can't be resolved by viewModelOf
    viewModel { (route: Route.UserPopup) ->
        UserPopupViewModel(
            route = route,
            userRepository = get(),
            chatRepository = get(),
            userIdentityRepository = get(),
            tagRepository = get(),
            navigator = get(),
            errorChannel = get(),
            applicationScope = get(),
            shareUtils = get(),
        )
    }

    // Explicit lambda because the runtime extensionId can't be resolved by viewModelOf
    viewModel { (extensionId: String) ->
        ChatExtensionViewModel(
            errorChannel = get(),
            chatExtensionRepository = get(),
            chatRepository = get(),
            navigator = get(),
            extensionId = extensionId
        )
    }

    // Explicit lambda because the runtime extensionId can't be resolved by viewModelOf
    viewModel { (extensionId: String) ->
        GiftListViewModel(
            errorChannel = get(),
            chatExtensionRepository = get(),
            chatRepository = get(),
            userIdentityRepository = get(),
            navigator = get(),
            extensionId = extensionId
        )
    }

    // Explicit lambda because the runtime extensionId can't be resolved by viewModelOf
    viewModel { (extensionId: String) ->
        QuotesViewModel(
            errorChannel = get(),
            chatExtensionRepository = get(),
            chatRepository = get(),
            userIdentityRepository = get(),
            navigator = get(),
            extensionId = extensionId
        )
    }

    // Explicit lambda because the runtime extensionId can't be resolved by viewModelOf
    viewModel { (extensionId: String) ->
        SplitViewModel(
            errorChannel = get(),
            chatExtensionRepository = get(),
            chatRepository = get(),
            userIdentityRepository = get(),
            navigator = get(),
            extensionId = extensionId
        )
    }

    // Explicit lambda because the runtime extensionId can't be resolved by viewModelOf
    viewModel { (extensionId: String) ->
        RouteViewModel(
            errorChannel = get(),
            chatExtensionRepository = get(),
            chatRepository = get(),
            userIdentityRepository = get(),
            mapRepository = get(),
            settingsRepository = get(),
            mapLayersSource = get(),
            locationService = get(),
            applicationScope = get(),
            navigator = get(),
            extensionId = extensionId
        )
    }

    // Explicit lambda because the runtime extensionId can't be resolved by viewModelOf
    viewModel { (extensionId: String) ->
        SharedTextViewModel(
            errorChannel = get(),
            chatExtensionRepository = get(),
            chatRepository = get(),
            userIdentityRepository = get(),
            applicationScope = get(),
            navigator = get(),
            extensionId = extensionId
        )
    }

    // The whole route is passed, its itemId/transfer are nullable
    viewModel { (route: Route.SplitExpenseEditor) ->
        SplitExpenseEditorViewModel(
            errorChannel = get(),
            chatExtensionRepository = get(),
            chatRepository = get(),
            userIdentityRepository = get(),
            navigator = get(),
            route = route
        )
    }

    // Explicit lambda because the runtime chatId can't be resolved by viewModelOf
    viewModel { (chatId: String) ->
        ImageViewerViewModel(
            messageRepository = get(),
            mediaDownloadTracker = get(),
            pictureManager = get(),
            errorChannel = get(),
            chatId = chatId,
        )
    }

    // Explicit lambda because the runtime chatId/initialTab can't be resolved by viewModelOf
    viewModel { (chatId: String, initialTab: SharedContentTab) ->
        SharedContentViewModel(
            messageRepository = get(),
            userIdentityRepository = get(),
            navigator = get(),
            pictureManager = get(),
            mediaDownloadTracker = get(),
            errorChannel = get(),
            chatId = chatId,
            initialTab = initialTab
        )
    }

    viewModel { (initialEntryId: String?, currentlyEditedEvent: Event?, focusArea: List<LatLong>, focusUserId: String?) ->
        SchneaggmapViewModel(
            errorChannel = get(),
            navigator = get(),
            mapRepository = get(),
            dataSyncCoordinator = get(),
            settingsRepository = get(),
            locationService = get(),
            userRepository = get(),
            chatRepository = get(),
            userIdentityRepository = get(),
            mapLayersSource = get(),
            initialEntryId = initialEntryId,
            currentlyEditedEvent = currentlyEditedEvent,
            focusArea = focusArea,
            focusUserId = focusUserId,
        )
    }

    // Explicit lambda because the nullable targetUserId can't be resolved by viewModelOf
    viewModel { (targetUserId: String?) ->
        FriendCompassViewModel(
            targetUserId = targetUserId,
            navigator = get(),
            userRepository = get(),
            locationService = get()
        )
    }

    viewModelOf(::EventInvitesViewModel)

    viewModel { (eventId: String) ->
        EventDetailViewModel(
            eventId = eventId,
            eventRepository = get(),
            userIdentityRepository = get(),
            chatRepository = get(),
            settingsRepository = get(),
            dataSyncCoordinator = get(),
            shareUtils = get(),
            navigator = get(),
            errorChannel = get(),
            tagRepository = get(),
            userRepository = get(),
        )
    }

    viewModel { (initialEntryId: String?, initialEntry: Event?) ->
        EventsViewModel(
            errorChannel = get(),
            navigator = get(),
            dataSyncCoordinator = get(),
            eventRepository = get(),
            userRepository = get(),
            userIdentityRepository = get(),
            chatRepository = get(),
            settingsRepository = get(),
            pictureManager = get(),
            tagRepository = get(),
            initialEntryId = initialEntryId,
            initialEntry = initialEntry
        )
    }





    //Settings
    viewModelOf(::SharedSettingsViewmodel)


    viewModelOf(::SettingsViewModel)


    viewModelOf(::DevSettingsViewModel)
    viewModelOf(::AnnouncementAdminViewModel)
    viewModelOf(::DartCounterViewModel)
    viewModelOf(::JassCounterViewModel)
    viewModelOf(::TowerstackViewModel)
    viewModelOf(::UndercoverViewModel)
    viewModelOf(::TicTacToeViewModel)
    viewModelOf(::FourInARowViewModel)
    viewModelOf(::YatziViewModel)
    viewModelOf(::TetrisViewModel)
    viewModelOf(::MorseViewModel)
    viewModelOf(::CoinFlipViewModel)
    viewModelOf(::FingerPickerViewModel)
    viewModelOf(::FuelCalculatorViewModel)
    viewModelOf(::Game2048ViewModel)
    viewModelOf(::HoneycombViewModel)

    viewModelOf(::SchneaggaHusViewmodel)

    viewModelOf(::GridRushViewmodel)

    viewModelOf(::CChallengeViewmodel)

    viewModelOf(::OddOneOutViewmodel)

    viewModelOf(::SchneaggRodeoViewModel)
    viewModelOf(::SnailRushViewModel)

    viewModelOf(::CrosswordViewmodel)

    viewModelOf(::WordleViewModel)
    viewModelOf(::FeatureQuizViewModel)
    viewModelOf(::SchneaggguessSelectorViewModel)
    viewModel { (regionId: String?) ->
        SchneaggguessGameViewModel(
            regionId = regionId,
            repository = get(),
            gameHighscoreRepository = get(),
            gameSaveRepository = get(),
            settingsRepository = get(),
            userIdentityRepository = get(),
            userRepository = get(),
            applicationScope = get(),
            pictureManager = get(),
            appVersion = get(),
        )
    }

    viewModel { (invitedLobbyId: String?) ->
        LiveGamesViewModel(
            invitedLobbyId = invitedLobbyId,
            repository = get(),
            schneaggguessRepository = get(),
            userRepository = get(),
            userIdentityRepository = get(),
            errorChannel = get(),
            navigator = get(),
        )
    }
    viewModelOf(::GuessLiveViewModel)
    viewModelOf(::IoLiveViewModel)
    viewModelOf(::JassLiveViewModel)
    viewModelOf(::WordleRaceViewModel)
    viewModelOf(::BlockfallLiveViewModel)
    viewModelOf(::BoardLiveViewModel)
    viewModelOf(::ChessLiveViewModel)
    viewModelOf(::UndercoverLiveViewModel)
    viewModelOf(::YatziLiveViewModel)
    viewModelOf(::OddOneOutLiveViewModel)
    viewModelOf(::TarockViewModel)
    viewModelOf(::SchneaggoViewModel)
    viewModelOf(::BlackjackViewModel)
    viewModelOf(::SwipeViewModel)
    viewModelOf(::BoomGridViewModel)
    viewModelOf(::TowerLiveViewModel)
    viewModelOf(::SaltViewModel)
    viewModelOf(::MazeLiveViewModel)
    viewModelOf(::RunnerLiveViewModel)
    viewModelOf(::ElementsViewModel)
    viewModelOf(::RacerLiveViewModel)
    viewModelOf(::CategoriesViewModel)
    viewModelOf(::WhoWroteItViewModel)
    viewModelOf(::DrawGuessViewModel)
    viewModelOf(::RodeoLiveViewModel)

    viewModelOf(::PlayerSelectorViewModel)
    viewModelOf(::HighscoresViewModel)
    viewModelOf(::GameDifficultyViewModel)
    viewModelOf(::GlobalRankingViewModel)
    viewModelOf(::RecapViewModel)
    viewModelOf(::GameSelectorViewModel)


    viewModelOf(::UserSettingsViewModel)

    viewModelOf(::PrivacyAndSecurityViewModel)
    viewModelOf(::LoggedInDevicesViewModel)

    viewModelOf(::NotificationSettingsViewModel)

    viewModelOf(::AppearanceSettingsViewModel)

    viewModelOf(::MiscSettingsViewModel)

    viewModelOf(::SchneaggmapSettingsViewModel)

    viewModel { (openEntryId: String?) ->
        FeedbackViewModel(
            openEntryId = openEntryId,
            feedbackRepository = get(),
            userIdentityRepository = get(),
            navigator = get(),
            applicationScope = get(),
            errorChannel = get(),
        )
    }
}