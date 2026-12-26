package ru.home.air

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class QingpingClientTest {
    private val now = 1_750_000_000_000L
    private val auth = JSONObject().put("key", "demo").put("secret", "test")
    private val response = JSONObject("""{"devices":[{"info":{"mac":"DEMO"}}]}""")
    private val calls = mutableListOf<String>()
    private val replies = ArrayDeque<() -> JSONObject>()
    private val client = QingpingClient({ url, header, form ->
        if (form == null) {
            assertEquals("https://apis.cleargrass.com/v1/apis/devices?limit=50&timestamp=$now", url)
        } else {
            assertEquals("https://oauth.cleargrass.com/oauth2/token", url)
            assertEquals("grant_type=client_credentials&scope=device_full_access", form)
            assertEquals("Basic ZGVtbzp0ZXN0", header)
        }
        calls.add(header)
        replies.removeFirst()()
    }, { now })

    private fun cached() {
        auth.put("token", "cached").put("expiry", now + 60_000)
    }

    private fun issue() {
        replies.add { JSONObject("""{"access_token":"issued","expires_in":7200}""") }
    }

    @Test fun tokenIsCachedWithTwoMinuteMargin() {
        issue()
        repeat(2) {
            replies.add { response }
            assertEquals("DEMO", client.fetch(auth).single().id)
        }
        assertEquals(now + 7_080_000, auth.getLong("expiry"))
        assertEquals(listOf("Basic ZGVtbzp0ZXN0", "Bearer issued", "Bearer issued"), calls)
    }

    @Test fun expiryBoundaryRequiresNewToken() {
        cached()
        auth.put("expiry", now)
        issue()
        replies.add { response }
        client.fetch(auth)
        assertEquals("Bearer issued", calls.last())
    }

    @Test fun unauthorizedCachedTokenRenewsOnce() {
        cached()
        replies.add { throw Problem(R.string.access, 401) }
        issue()
        replies.add { response }
        client.fetch(auth)
        assertEquals(listOf("Bearer cached", "Basic ZGVtbzp0ZXN0", "Bearer issued"), calls)
    }

    @Test fun noRetryLoopAfterInvalidNewToken() {
        issue()
        replies.add { throw Problem(R.string.access, 401) }
        assertEquals(401, assertThrows(Problem::class.java) { client.fetch(auth) }.code)
        assertEquals(2, calls.size)
    }

    @Test fun rateLimitDoesNotTriggerMoreRequests() {
        cached()
        replies.add { throw Problem(R.string.limit, 429) }
        assertEquals(429, assertThrows(Problem::class.java) { client.fetch(auth) }.code)
        assertEquals(1, calls.size)
    }

    @Test fun noUsableDevices() {
        cached()
        replies.add { JSONObject("""{"devices":[{"info":{}}]}""") }
        assertThrows(Problem::class.java) { client.fetch(auth) }
    }

    @Test fun blankTokenDoesNotReachDeviceEndpoint() {
        replies.add { JSONObject().put("access_token", " ") }
        assertThrows(Problem::class.java) { client.fetch(auth) }
        assertEquals(1, calls.size)
    }
}
