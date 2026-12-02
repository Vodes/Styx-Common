package moe.styx.common.data.gateway

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class GatewayProtocolTest {

    @Test
    fun roundTripsAllClientMessages() {
        val sampleState = PlaybackState(
            mediaEntryId = "ENTRY-1",
            status = PlaybackStatusKind.PLAYING,
            positionMs = 42_500L,
            rate = 1.25,
            observedAtMs = 1_700_000_000_000L,
            generationId = "gen-1",
            revision = 7L,
            discontinuity = true
        )
        val messages: List<GatewayClientMessage> = listOf(
            GatewayClientMessage.Identify(
                token = "secret-token",
                protocolVersion = GATEWAY_PROTOCOL_VERSION,
                capabilities = setOf(
                    GatewayCapabilities.PRESENCE,
                    GatewayCapabilities.WATCH_TOGETHER_BROADCAST
                ),
                appVersion = "2.5.0",
                activity = GatewayActivity("ENTRY-1", playing = true, positionSeconds = 42L)
            ),
            GatewayClientMessage.ActivityChanged(GatewayActivity("ENTRY-2", playing = false)),
            GatewayClientMessage.ActivityChanged(null),
            GatewayClientMessage.PlaybackStateChanged(sampleState),
            GatewayClientMessage.Follow("DEVICE-2"),
            GatewayClientMessage.Unfollow,
            GatewayClientMessage.ClockSyncRequest(1_700_000_000_123L)
        )

        for (message in messages) {
            val encoded = encodeGatewayClientMessage(message)
            val decoded = decodeGatewayClientMessage(encoded)
            val result = assertIs<GatewayDecodeResult.Decoded<GatewayClientMessage>>(decoded)
            assertEquals(message, result.message)
        }
    }

    @Test
    fun roundTripsAllServerMessages() {
        val entry = PresenceEntry(
            userId = "USER-1",
            userName = "Alice",
            deviceId = "DEV-1",
            deviceType = "PC",
            deviceName = "Workstation",
            activity = GatewayActivity("ENTRY-1", playing = true),
            capabilities = setOf(GatewayCapabilities.PRESENCE, "future.cap"),
            listenerCount = 2,
            followingDeviceId = null
        )
        val state = PlaybackState(
            mediaEntryId = "ENTRY-1",
            status = PlaybackStatusKind.PAUSED,
            positionMs = 12_000L,
            observedAtMs = 1_700_000_001_000L,
            generationId = "gen-2",
            revision = 3L
        )
        val messages: List<GatewayServerMessage> = listOf(
            GatewayServerMessage.Ready(
                sessionId = "sess-1",
                protocolVersion = GATEWAY_PROTOCOL_VERSION,
                userId = "USER-1",
                deviceId = "DEV-1",
                serverCapabilities = setOf(GatewayCapabilities.PRESENCE)
            ),
            GatewayServerMessage.PresenceSnapshot(listOf(entry)),
            GatewayServerMessage.PresenceUpdated(entry),
            GatewayServerMessage.PresenceRemoved("DEV-1"),
            GatewayServerMessage.ListenerCountChanged(3),
            GatewayServerMessage.RequestPlaybackSnapshot("listener_joined"),
            GatewayServerMessage.FollowingStarted("DEV-1", state),
            GatewayServerMessage.PlaybackStateUpdated("DEV-1", state),
            GatewayServerMessage.FollowingEnded("DEV-1", FollowingEndReasons.BROADCASTER_DISCONNECTED),
            GatewayServerMessage.ClockSyncResponse(100L, 110L, 112L),
            GatewayServerMessage.GatewayError(GatewayErrorCodes.UNSUPPORTED_OPERATION, "Not enabled", fatal = false)
        )

        for (message in messages) {
            val encoded = encodeGatewayServerMessage(message)
            val decoded = decodeGatewayServerMessage(encoded)
            val result = assertIs<GatewayDecodeResult.Decoded<GatewayServerMessage>>(decoded)
            assertEquals(message, result.message)
        }
    }

    @Test
    fun toleratesUnknownTypesAndUnknownFields() {
        val unknownServer = decodeGatewayServerMessage("""{"type":"future_event","payload":123}""")
        val unknownResult = assertIs<GatewayDecodeResult.UnknownType>(unknownServer)
        assertEquals("future_event", unknownResult.type)

        val unknownClient = decodeGatewayClientMessage("""{"type":"future_cmd","x":true}""")
        val unknownClientResult = assertIs<GatewayDecodeResult.UnknownType>(unknownClient)
        assertEquals("future_cmd", unknownClientResult.type)

        val extraFields = decodeGatewayServerMessage(
            """{"type":"presence_removed","deviceId":"DEV-9","unknownFutureField":{"nested":1}}"""
        )
        val decoded = assertIs<GatewayDecodeResult.Decoded<GatewayServerMessage>>(extraFields)
        assertEquals(GatewayServerMessage.PresenceRemoved("DEV-9"), decoded.message)
    }

    @Test
    fun reportsMalformedFrames() {
        assertIs<GatewayDecodeResult.Malformed>(decodeGatewayClientMessage("not json"))
        assertIs<GatewayDecodeResult.Malformed>(decodeGatewayClientMessage("""{}"""))
        assertIs<GatewayDecodeResult.Malformed>(decodeGatewayClientMessage("""{"type":"follow"}"""))
    }

    @Test
    fun activityCoarseEqualsIgnoresPositionAndCase() {
        val a = GatewayActivity("ENTRY-1", playing = true, positionSeconds = 10L)
        val b = GatewayActivity("entry-1", playing = true, positionSeconds = 99L)
        val c = GatewayActivity("ENTRY-1", playing = false, positionSeconds = 10L)
        val missing: GatewayActivity? = null
        assertTrue(a.coarseEquals(b))
        assertFalse(a.coarseEquals(c))
        assertFalse(a.coarseEquals(null))
        assertFalse(missing.coarseEquals(a))
        assertTrue(missing.coarseEquals(null))
    }
}
