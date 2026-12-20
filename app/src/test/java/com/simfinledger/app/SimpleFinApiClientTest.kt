package com.simfinledger.app

import com.simfinledger.app.data.remote.AuthenticationFailedException
import com.simfinledger.app.data.remote.PaymentRequiredException
import com.simfinledger.app.data.remote.SimpleFinApiClient
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Base64

class SimpleFinApiClientTest {

    private lateinit var server: MockWebServer
    private lateinit var client: SimpleFinApiClient

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        client = SimpleFinApiClient(
            httpClient = OkHttpClient(),
            json = Json {
                ignoreUnknownKeys = true
                isLenient = true
                coerceInputValues = true
            },
            allowHttpForTesting = true
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun claimSetupToken_sendsEmptyPostWithZeroContentLength() = runTest {
        val expectedAccessUrl = "http://alice:secret@127.0.0.1:${server.port}/simplefin"
        server.enqueue(MockResponse().setResponseCode(200).setBody(expectedAccessUrl))

        val claimUrl = server.url("/simplefin/claim/token123").toString()
        val token = Base64.getEncoder().encodeToString(claimUrl.toByteArray(Charsets.UTF_8))

        val result = client.claimSetupToken(token)
        assertTrue(result.isSuccess)
        assertEquals(expectedAccessUrl, result.getOrThrow())

        val recorded = server.takeRequest()
        assertEquals("POST", recorded.method)
        assertEquals("/simplefin/claim/token123", recorded.path)
        assertEquals(0L, recorded.bodySize)
        assertEquals("0", recorded.getHeader("Content-Length"))
    }

    @Test
    fun fetchAccountSet_sendsBasicAuthAndParsesV1Payload() = runTest {
        val v1Json = """
            {
              "errors": ["Please re-link Example Bank"],
              "accounts": [
                {
                  "org": { "domain": "examplebank.com", "name": "Example Bank", "sfin-url": "https://examplebank.com/sfin" },
                  "id": "ACT-1",
                  "name": "Checking",
                  "currency": "USD",
                  "balance": "1234.56",
                  "available-balance": "1200.00",
                  "balance-date": 1710000000,
                  "transactions": [
                    {
                      "id": "TX-1",
                      "posted": 0,
                      "transacted_at": 1709990000,
                      "amount": "-42.10",
                      "description": "COFFEE SHOP #12",
                      "payee": "Coffee Shop",
                      "memo": "Latte",
                      "pending": true
                    }
                  ]
                }
              ]
            }
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(200).setBody(v1Json))

        val accessUrl = "http://alice:p%40ss@127.0.0.1:${server.port}/simplefin/"
        val result = client.fetchAccountSet(
            accessUrl = accessUrl,
            startDateEpochSeconds = 1709000000L,
            includePending = true
        )

        assertTrue(result.isSuccess)
        val payload = result.getOrThrow()
        assertEquals(1, payload.errors.size)
        assertEquals(1, payload.accounts.size)
        assertEquals("Example Bank", payload.accounts[0].org?.name)
        assertEquals("1200.00", payload.accounts[0].availableBalance)
        assertEquals(true, payload.accounts[0].transactions[0].pending)
        assertEquals("Coffee Shop", payload.accounts[0].transactions[0].payee)

        val recorded = server.takeRequest()
        assertEquals("GET", recorded.method)
        assertEquals("/simplefin/accounts?start-date=1709000000&pending=1", recorded.path)
        assertEquals(
            Credentials.basic("alice", "p@ss", Charsets.UTF_8),
            recorded.getHeader("Authorization")
        )
    }

    @Test
    fun fetchAccountSet_parsesV2ConnectionsAndErrlist() = runTest {
        val v2Json = """
            {
              "errlist": [
                { "code": "con.auth", "msg": "MFA required", "conn_id": "CONN-9" }
              ],
              "connections": [
                { "conn_id": "CONN-9", "org_name": "Metro Union", "domain": "metro.example" }
              ],
              "accounts": [
                {
                  "id": "ACT-2",
                  "conn_id": "CONN-9",
                  "name": "Savings",
                  "currency": "USD",
                  "balance": "5000.00",
                  "balance-date": 1710000000,
                  "transactions": []
                }
              ]
            }
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(200).setBody(v2Json))

        val accessUrl = "http://user:pass@127.0.0.1:${server.port}/simplefin"
        val result = client.fetchAccountSet(accessUrl)
        assertTrue(result.isSuccess)
        val payload = result.getOrThrow()
        assertEquals("con.auth", payload.errlist.first().code)
        assertEquals("Metro Union", payload.connections.first().orgName)
        assertEquals("CONN-9", payload.accounts.first().connId)
    }

    @Test
    fun fetchAccountSet_maps402And403ToTypedExceptions() = runTest {
        val accessUrl = "http://user:pass@127.0.0.1:${server.port}/simplefin"

        server.enqueue(MockResponse().setResponseCode(402))
        val paymentResult = client.fetchAccountSet(accessUrl)
        assertTrue(paymentResult.exceptionOrNull() is PaymentRequiredException)

        server.enqueue(MockResponse().setResponseCode(403))
        val authResult = client.fetchAccountSet(accessUrl)
        assertTrue(authResult.exceptionOrNull() is AuthenticationFailedException)
    }
}
