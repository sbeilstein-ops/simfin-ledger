package com.simfinledger.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class SimpleFinApiClient(
    private val httpClient: OkHttpClient,
    private val json: Json,
    private val allowHttpForTesting: Boolean = false
) {

    suspend fun claimSetupToken(setupToken: String): Result<String> = withContext(Dispatchers.IO) {
        val claimUrl = SimpleFinUrlParser.decodeSetupToken(setupToken, allowHttpForTesting)
            .getOrElse { return@withContext Result.failure(it) }

        val request = Request.Builder()
            .url(claimUrl)
            .post(ByteArray(0).toRequestBody(contentType = null, offset = 0, byteCount = 0))
            .header("Accept", "text/plain")
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                when (response.code) {
                    in 200..299 -> {
                        val accessUrl = response.body?.string()?.trim().orEmpty()
                        SimpleFinUrlParser.parseAccessUrl(accessUrl, allowHttpForTesting)
                            .getOrElse {
                                return@withContext Result.failure(
                                    ParseException("SimpleFIN returned an invalid access URL when claiming the token.")
                                )
                            }
                        Result.success(accessUrl)
                    }
                    403 -> Result.failure(
                        AuthenticationFailedException(
                            "This setup token has already been claimed or revoked. Generate a new token in SimpleFIN Bridge."
                        )
                    )
                    402 -> Result.failure(
                        PaymentRequiredException(
                            "Your SimpleFIN Bridge subscription requires payment before claiming tokens."
                        )
                    )
                    429 -> Result.failure(
                        RateLimitedException(
                            "SimpleFIN rate limit reached. Please wait before trying again."
                        )
                    )
                    else -> Result.failure(
                        NetworkException("Unable to claim setup token (HTTP ${response.code}).")
                    )
                }
            }
        } catch (e: IOException) {
            Result.failure(
                NetworkException("Could not reach SimpleFIN Bridge. Check your internet connection.", e)
            )
        }
    }

    suspend fun fetchAccountSet(
        accessUrl: String,
        startDateEpochSeconds: Long? = null,
        endDateEpochSeconds: Long? = null,
        includePending: Boolean = true,
        balancesOnly: Boolean = false
    ): Result<SimpleFinAccountSetDto> = withContext(Dispatchers.IO) {
        val parsed = SimpleFinUrlParser.parseAccessUrl(accessUrl, allowHttpForTesting)
            .getOrElse { return@withContext Result.failure(it) }

        val accountsUrl = SimpleFinUrlParser.buildAccountsUrl(
            baseUrl = parsed.baseUrl,
            startDateEpochSeconds = startDateEpochSeconds,
            endDateEpochSeconds = endDateEpochSeconds,
            includePending = includePending,
            balancesOnly = balancesOnly
        )

        val request = Request.Builder()
            .url(accountsUrl)
            .get()
            .header("Authorization", Credentials.basic(parsed.username, parsed.password, Charsets.UTF_8))
            .header("Accept", "application/json")
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                when (response.code) {
                    in 200..299 -> {
                        val body = response.body?.string().orEmpty()
                        if (body.isBlank()) {
                            return@withContext Result.failure(
                                ParseException("SimpleFIN returned an empty response.")
                            )
                        }
                        try {
                            val accountSet = json.decodeFromString<SimpleFinAccountSetDto>(body)
                            Result.success(accountSet)
                        } catch (e: SerializationException) {
                            Result.failure(
                                ParseException("Could not parse the SimpleFIN response format.", e)
                            )
                        }
                    }
                    402 -> Result.failure(
                        PaymentRequiredException(
                            "Payment is required on your SimpleFIN Bridge account to refresh data."
                        )
                    )
                    403 -> Result.failure(
                        AuthenticationFailedException(
                            "SimpleFIN rejected your access credentials. Access may have been revoked — reconnect with a new setup token."
                        )
                    )
                    429 -> Result.failure(
                        RateLimitedException(
                            "SimpleFIN rate limit reached (recommended max: 24 refreshes/day). Try again later."
                        )
                    )
                    else -> Result.failure(
                        NetworkException("SimpleFIN refresh failed (HTTP ${response.code}).")
                    )
                }
            }
        } catch (e: IOException) {
            Result.failure(
                NetworkException("Could not reach ${parsed.displayHost}. Check your internet connection.", e)
            )
        }
    }
}
