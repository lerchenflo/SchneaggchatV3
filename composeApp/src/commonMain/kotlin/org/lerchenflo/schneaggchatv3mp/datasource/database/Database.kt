package org.lerchenflo.schneaggchatv3mp.datasource.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import org.lerchenflo.schneaggchatv3mp.app.logging.LogEntry
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.ChatEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.ChatHistoryEdgeEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.ChatMemberEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.LookedUpUserEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.MessageEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.MessageReaderEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.SnailTrailPointEntity
import org.lerchenflo.schneaggchatv3mp.chat.data.local.entity.UserEntity
import org.lerchenflo.schneaggchatv3mp.chatextensions.data.local.entity.ChatExtensionEntity
import org.lerchenflo.schneaggchatv3mp.events.data.local.entity.EventEntity
import org.lerchenflo.schneaggchatv3mp.feedback.data.local.entity.FeedbackCommentSeenEntity
import org.lerchenflo.schneaggchatv3mp.feedback.data.local.entity.FeedbackEntryEntity
import org.lerchenflo.schneaggchatv3mp.games.data.local.entity.PlayerEntity
import org.lerchenflo.schneaggchatv3mp.offlinequeue.data.local.entity.QueuedActionEntity
import org.lerchenflo.schneaggchatv3mp.schneaggmap.data.local.entity.MapEntryEntity
import org.lerchenflo.schneaggchatv3mp.tags.data.local.entity.TagEntity


@Database(
    entities = [UserEntity::class, MessageEntity::class, MessageReaderEntity::class, ChatEntity::class, ChatMemberEntity::class, ChatHistoryEdgeEntity::class, LogEntry::class, PlayerEntity::class, MapEntryEntity::class, SnailTrailPointEntity::class, EventEntity::class, ChatExtensionEntity::class, FeedbackEntryEntity::class, FeedbackCommentSeenEntity::class, LookedUpUserEntity::class, TagEntity::class, SyncCursorEntity::class, QueuedActionEntity::class],
    exportSchema = true,
    version = 116, //Always write a migration starting from 115 (CreateDatabase.kt)
)

@ConstructedBy(AppDatabaseConstructor::class)
@TypeConverters(RoomTypeConverters::class)
abstract class AppDatabase: RoomDatabase() {
    abstract fun userDao(): UserDao

    abstract fun messageDao(): MessageDao

    abstract fun messageReaderDao(): MessageReaderDao

    abstract fun chatDao(): ChatDao

    abstract fun logDao(): LogDao

    abstract fun playerDao(): PlayerDao

    abstract fun mapEntryDao(): MapEntryDao

    abstract fun eventDao(): EventDao

    abstract fun snailTrailDao(): SnailTrailDao

    abstract fun chatExtensionDao(): ChatExtensionDao

    abstract fun feedbackEntryDao(): FeedbackEntryDao

    abstract fun lookedUpUserDao(): LookedUpUserDao

    abstract fun tagDao(): TagDao

    abstract fun queuedActionDao(): QueuedActionDao

    abstract fun syncCursorDao(): SyncCursorDao

    abstract fun allDatabaseDao(): AllDatabaseDao


    companion object {
        const val DB_NAME = "database.db"
    }
}


@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase>{
    override fun initialize(): AppDatabase
}