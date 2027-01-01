package org.lerchenflo.schneaggchatv3mp.datasource.database

import androidx.room.TypeConverter
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.lerchenflo.schneaggchatv3mp.chat.domain.MessageFile
import org.lerchenflo.schneaggchatv3mp.chat.domain.PollMessage
import org.lerchenflo.schneaggchatv3mp.chat.domain.Reaction
import org.lerchenflo.schneaggchatv3mp.chat.domain.SystemEventMessage
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionItem
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ChatExtensionType
import org.lerchenflo.schneaggchatv3mp.chatextensions.domain.ExtensionSettings
import org.lerchenflo.schneaggchatv3mp.events.domain.EventParticipation
import org.lerchenflo.schneaggchatv3mp.events.domain.EventVisibility
import org.lerchenflo.schneaggchatv3mp.events.domain.GroupDeleteDelay
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LatLong
import org.lerchenflo.schneaggchatv3mp.schneaggmap.domain.LocationData
import org.lerchenflo.schneaggchatv3mp.tags.domain.UserTag

class RoomTypeConverters {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @TypeConverter
    fun fromPollMessage(pollMessage: PollMessage?): String? {
        return pollMessage?.let { json.encodeToString(PollMessage.serializer(), it) }
    }

    @TypeConverter
    fun toPollMessage(pollMessageString: String?): PollMessage? {
        // Tolerate a stale/malformed column instead of throwing - a poll that fails to decode
        // should render as null, not crash the message list.
        return pollMessageString?.let {
            runCatching { json.decodeFromString(PollMessage.serializer(), it) }.getOrNull()
        }
    }

    @TypeConverter
    fun fromSystemEvent(systemEvent: SystemEventMessage?): String? {
        return systemEvent?.let { json.encodeToString(SystemEventMessage.serializer(), it) }
    }

    @TypeConverter
    fun toSystemEvent(systemEventString: String?): SystemEventMessage? {
        // Same tolerance as toPollMessage - a system message that fails to decode should render
        // as nothing, not crash the message list.
        return systemEventString?.let {
            runCatching { json.decodeFromString(SystemEventMessage.serializer(), it) }.getOrNull()
        }
    }

    /**
     * The file name and size of a message as JSON, null without a file.
     * Keywords: message file, name, size, json, database, convert
     */
    @TypeConverter
    fun fromMessageFile(file: MessageFile?): String? =
        file?.let { json.encodeToString(MessageFile.serializer(), it) }

    /**
     * Null for a column that can't be read, like [toPollMessage].
     * Keywords: message file, name, size, json, database, convert
     */
    @TypeConverter
    fun toMessageFile(value: String?): MessageFile? =
        value?.let { runCatching { json.decodeFromString(MessageFile.serializer(), it) }.getOrNull() }

    @TypeConverter
    fun fromReactionList(reactions: List<Reaction>): String {
        return json.encodeToString(kotlinx.serialization.builtins.ListSerializer(Reaction.serializer()), reactions)
    }

    @TypeConverter
    fun toReactionList(reactionsString: String): List<Reaction> {
        return json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(Reaction.serializer()), reactionsString)
    }


    @TypeConverter
    fun fromEventParticipationList(participations: List<EventParticipation>): String {
        return json.encodeToString(kotlinx.serialization.builtins.ListSerializer(EventParticipation.serializer()), participations)
    }

    @TypeConverter
    fun toEventParticipationList(participationsString: String): List<EventParticipation> {
        // Tolerate a stale/malformed column - an event whose responses fail to decode should render
        // with none, not crash the events list.
        return runCatching {
            json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(EventParticipation.serializer()), participationsString)
        }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromIntList(values: List<Int>): String = values.joinToString(",")

    @TypeConverter
    fun toIntList(value: String): List<Int> = value.split(",").mapNotNull { it.trim().toIntOrNull() }

    @TypeConverter
    fun locationDataToString(data: LocationData): String =
        json.encodeToString(LocationData.serializer(), data)

    @TypeConverter
    fun stringToLocationData(value: String): LocationData =
        json.decodeFromString(LocationData.serializer(), value)

    @TypeConverter
    fun locationDataListToString(data: List<LocationData>): String =
        json.encodeToString(data)

    @TypeConverter
    fun stringToLocationDataList(value: String): List<LocationData> =
        json.decodeFromString(value)

    @TypeConverter
    fun extensionSettingsToString(settings: ExtensionSettings): String =
        json.encodeToString(ExtensionSettings.serializer(), settings)

    @TypeConverter
    fun stringToExtensionSettings(value: String): ExtensionSettings =
        json.decodeFromString(ExtensionSettings.serializer(), value)

    @TypeConverter
    fun extensionItemListToString(items: List<ChatExtensionItem>): String =
        json.encodeToString(ListSerializer(ChatExtensionItem.serializer()), items)

    @TypeConverter
    fun stringToExtensionItemList(value: String): List<ChatExtensionItem> =
        json.decodeFromString(ListSerializer(ChatExtensionItem.serializer()), value)



    @TypeConverter
    fun chatExtensionTypeToString(type: ChatExtensionType): String = type.name

    @TypeConverter
    fun stringToChatExtensionType(value: String): ChatExtensionType = ChatExtensionType.valueOf(value)

    @TypeConverter
    fun latLongToString(latLong: LatLong?): String? =
        latLong?.let { json.encodeToString(LatLong.serializer(), it) }

    @TypeConverter
    fun stringToLatLong(value: String?): LatLong? =
        value?.let { json.decodeFromString(LatLong.serializer(), it) }

    @TypeConverter
    fun eventVisibilityToString(visibility: EventVisibility): String = visibility.name

    @TypeConverter
    fun stringToEventVisibility(value: String): EventVisibility =
        runCatching { EventVisibility.valueOf(value) }.getOrDefault(EventVisibility.FRIENDS_ONLY)

    @TypeConverter
    fun groupDeleteDelayToString(delay: GroupDeleteDelay): String = delay.name

    @TypeConverter
    fun stringToGroupDeleteDelay(value: String): GroupDeleteDelay =
        runCatching { GroupDeleteDelay.valueOf(value) }.getOrDefault(GroupDeleteDelay.ONE_DAY)

    @TypeConverter
    fun fromUserTagList(tags: List<UserTag>): String =
        json.encodeToString(ListSerializer(UserTag.serializer()), tags)

    @TypeConverter
    fun toUserTagList(value: String): List<UserTag> =
        // A column that fails to decode shows no tags instead of breaking the user row
        runCatching { json.decodeFromString(ListSerializer(UserTag.serializer()), value) }.getOrDefault(emptyList())

    @TypeConverter
    fun stringListToString(list: List<String>): String =
        json.encodeToString(list)

    @TypeConverter
    fun stringToStringList(value: String): List<String> =
        runCatching { json.decodeFromString<List<String>>(value) }.getOrDefault(emptyList())
}