package moe.styx.common.data.gateway

import kotlinx.serialization.Serializable

const val GATEWAY_PROTOCOL_VERSION: Int = 1

object GatewayCapabilities {
    const val PRESENCE = "presence"
    const val WATCH_TOGETHER_BROADCAST = "wt.broadcast"
    const val WATCH_TOGETHER_FOLLOW = "wt.follow"

    val known: Set<String> = setOf(
        PRESENCE,
        WATCH_TOGETHER_BROADCAST,
        WATCH_TOGETHER_FOLLOW
    )
}

object GatewayErrorCodes {
    const val UNAUTHORIZED = "UNAUTHORIZED"
    const val BANNED = "BANNED"
    const val UNSUPPORTED_VERSION = "UNSUPPORTED_VERSION"
    const val UNSUPPORTED_OPERATION = "UNSUPPORTED_OPERATION"
    const val INVALID_MESSAGE = "INVALID_MESSAGE"
    const val IDENTIFY_TIMEOUT = "IDENTIFY_TIMEOUT"
    const val NOT_IDENTIFIED = "NOT_IDENTIFIED"
    const val TARGET_NOT_FOUND = "TARGET_NOT_FOUND"
    const val FOLLOW_REJECTED = "FOLLOW_REJECTED"
    const val RATE_LIMITED = "RATE_LIMITED"
}

object FollowingEndReasons {
    const val UNFOLLOWED = "UNFOLLOWED"
    const val BROADCASTER_DISCONNECTED = "BROADCASTER_DISCONNECTED"
    const val BROADCASTER_UNAVAILABLE = "BROADCASTER_UNAVAILABLE"
    const val REPLACED = "REPLACED"
    const val SESSION_CLOSED = "SESSION_CLOSED"
}

@Serializable
data class GatewayActivity(
    val mediaEntryId: String,
    val playing: Boolean,
    val positionSeconds: Long? = null
)

fun GatewayActivity?.coarseEquals(other: GatewayActivity?): Boolean {
    if (this == null && other == null) return true
    if (this == null || other == null) return false
    return mediaEntryId.equals(other.mediaEntryId, ignoreCase = true) && playing == other.playing
}

@Serializable
data class PresenceEntry(
    val userId: String,
    val userName: String,
    val deviceId: String,
    val deviceType: String,
    val deviceName: String? = null,
    val activity: GatewayActivity? = null,
    val capabilities: Set<String> = emptySet(),
    val listenerCount: Int = 0,
    val followingDeviceId: String? = null
)

@Serializable
enum class PlaybackStatusKind {
    PLAYING,
    PAUSED,
    BUFFERING,
    LOADING,
    STOPPED
}

@Serializable
data class PlaybackState(
    val mediaEntryId: String,
    val status: PlaybackStatusKind,
    val positionMs: Long,
    val rate: Double = 1.0,
    val observedAtMs: Long,
    val generationId: String,
    val revision: Long,
    val discontinuity: Boolean = false
)
