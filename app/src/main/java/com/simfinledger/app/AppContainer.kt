package com.simfinledger.app

import android.content.Context
import com.simfinledger.app.data.local.LedgerDatabase
import com.simfinledger.app.data.remote.SimpleFinApiClient
import com.simfinledger.app.data.repository.LedgerRepository
import com.simfinledger.app.data.security.SecureCredentialStore
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {

    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val apiClient: SimpleFinApiClient = SimpleFinApiClient(
        httpClient = httpClient,
        json = json
    )

    private val database: LedgerDatabase = LedgerDatabase.create(context)

    private val credentialStore: SecureCredentialStore = SecureCredentialStore(context)

    val ledgerRepository: LedgerRepository = LedgerRepository(
        apiClient = apiClient,
        ledgerDao = database.ledgerDao(),
        credentialStore = credentialStore
    )
}
