package moe.styx.common.data.gateway

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface GatewayClientMessage {
    @Serializable
    @SerialName(TYPE_IDENTIFY)
    data class Identify(
        val token: String,
        val protocolVersion: Int = GATEWAY_PROTOCOL_VERSION,
        val capabilities: Set<String> = setOf(GatewayCapabilities.PRESENCE),
        val appVersion: String? = null,
        val activity: GatewayActivity? = null
    ) : GatewayClientMessage

    @Serializable
    @SerialName(TYPE_ACTIVITY_CHANGED)
    data class ActivityChanged(
        val activity: GatewayActivity? = null
    ) : GatewayClientMessage

    @Serializable
    @SerialName(TYPE_PLAYBACK_STATE_CHANGED)
    data class PlaybackStateChanged(
        val state: PlaybackState
    ) : GatewayClientMessage

    @Serializable
    @SerialName(TYPE_FOLLOW)
    data class Follow(
        val broadcasterDeviceId: String
    ) : GatewayClientMessage

    @Serializable
    @SerialName(TYPE_UNFOLLOW)
    data object Unfollow : GatewayClientMessage

    @Serializable
    @SerialName(TYPE_CLOCK_SYNC_REQUEST)
    data class ClockSyncRequest(
        val clientTimeMs: Long
    ) : GatewayClientMessage

    companion object {
        const val TYPE_IDENTIFY = "identify"
        const val TYPE_ACTIVITY_CHANGED = "activity_changed"
        const val TYPE_PLAYBACK_STATE_CHANGED = "playback_state_changed"
        const val TYPE_FOLLOW = "follow"
        const val TYPE_UNFOLLOW = "unfollow"
        const val TYPE_CLOCK_SYNC_REQUEST = "clock_sync_request"

        val knownTypes: Set<String> = setOf(
            TYPE_IDENTIFY,
            TYPE_ACTIVITY_CHANGED,
            TYPE_PLAYBACK_STATE_CHANGED,
            TYPE_FOLLOW,
            TYPE_UNFOLLOW,
            TYPE_CLOCK_SYNC_REQUEST
        )
    }
}

@Serializable
sealed interface GatewayServerMessage {
    @Serializable
    @SerialName(TYPE_READY)
    data class Ready(
        val sessionId: String,
        val protocolVersion: Int,
        val userId: String,
        val deviceId: String,
        val serverCapabilities: Set<String> = emptySet()
    ) : GatewayServerMessage

    @Serializable
    @SerialName(TYPE_PRESENCE_SNAPSHOT)
    data class PresenceSnapshot(
        val devices: List<PresenceEntry>
    ) : GatewayServerMessage

    @Serializable
    @SerialName(TYPE_PRESENCE_UPDATED)
    data class PresenceUpdated(
        val device: PresenceEntry
    ) : GatewayServerMessage

    @Serializable
    @SerialName(TYPE_PRESENCE_REMOVED)
    data class PresenceRemoved(
        val deviceId: String
    ) : GatewayServerMessage

    @Serializable
    @SerialName(TYPE_LISTENER_COUNT_CHANGED)
    data class ListenerCountChanged(
        val listenerCount: Int
    ) : GatewayServerMessage

    @Serializable
    @SerialName(TYPE_REQUEST_PLAYBACK_SNAPSHOT)
    data class RequestPlaybackSnapshot(
        val reason: String? = null
    ) : GatewayServerMessage

    @Serializable
    @SerialName(TYPE_FOLLOWING_STARTED)
    data class FollowingStarted(
        val broadcasterDeviceId: String,
        val initialState: PlaybackState? = null
    ) : GatewayServerMessage

    @Serializable
    @SerialName(TYPE_PLAYBACK_STATE_UPDATED)
    data class PlaybackStateUpdated(
        val broadcasterDeviceId: String,
        val state: PlaybackState
    ) : GatewayServerMessage

    @Serializable
    @SerialName(TYPE_FOLLOWING_ENDED)
    data class FollowingEnded(
        val broadcasterDeviceId: String,
        val reason: String
    ) : GatewayServerMessage

    @Serializable
    @SerialName(TYPE_CLOCK_SYNC_RESPONSE)
    data class ClockSyncResponse(
        val clientTimeMs: Long,
        val serverReceiveMs: Long,
        val serverSendMs: Long
    ) : GatewayServerMessage

    @Serializable
    @SerialName(TYPE_ERROR)
    data class GatewayError(
        val code: String,
        val message: String,
        val fatal: Boolean = false
    ) : GatewayServerMessage

    companion object {
        const val TYPE_READY = "ready"
        const val TYPE_PRESENCE_SNAPSHOT = "presence_snapshot"
        const val TYPE_PRESENCE_UPDATED = "presence_updated"
        const val TYPE_PRESENCE_REMOVED = "presence_removed"
        const val TYPE_LISTENER_COUNT_CHANGED = "listener_count_changed"
        const val TYPE_REQUEST_PLAYBACK_SNAPSHOT = "request_playback_snapshot"
        const val TYPE_FOLLOWING_STARTED = "following_started"
        const val TYPE_PLAYBACK_STATE_UPDATED = "playback_state_updated"
        const val TYPE_FOLLOWING_ENDED = "following_ended"
        const val TYPE_CLOCK_SYNC_RESPONSE = "clock_sync_response"
        const val TYPE_ERROR = "error"

        val knownTypes: Set<String> = setOf(
            TYPE_READY,
            TYPE_PRESENCE_SNAPSHOT,
            TYPE_PRESENCE_UPDATED,
            TYPE_PRESENCE_REMOVED,
            TYPE_LISTENER_COUNT_CHANGED,
            TYPE_REQUEST_PLAYBACK_SNAPSHOT,
            TYPE_FOLLOWING_STARTED,
            TYPE_PLAYBACK_STATE_UPDATED,
            TYPE_FOLLOWING_ENDED,
            TYPE_CLOCK_SYNC_RESPONSE,
            TYPE_ERROR
        )
    }
}
