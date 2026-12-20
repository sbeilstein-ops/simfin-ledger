package com.simfinledger.app.data.remote

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.ByteArrayOutputStream
import java.util.Base64

data class ParsedAccessUrl(
    val baseUrl: HttpUrl,
    val username: String,
    val password: String,
    val displayHost: String
)

object SimpleFinUrlParser {

    fun looksLikeAccessUrl(input: String): Boolean {
        val trimmed = input.trim()
        return trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
    }

    fun decodeSetupToken(
        setupToken: String,
        allowHttpForTesting: Boolean = false
    ): Result<HttpUrl> {
        val cleaned = setupToken.trim().replace(Regex("\\s+"), "")
        if (cleaned.isEmpty()) {
            return Result.failure(InvalidTokenException("Please enter a SimpleFIN setup token."))
        }

        val decodedBytes = try {
            Base64.getDecoder().decode(cleaned)
        } catch (_: IllegalArgumentException) {
            try {
                Base64.getUrlDecoder().decode(cleaned)
            } catch (_: IllegalArgumentException) {
                return Result.failure(
                    InvalidTokenException("That setup token is not valid Base64. Copy the full token from SimpleFIN Bridge.")
                )
            }
        }

        val claimUrlString = decodedBytes.toString(Charsets.UTF_8).trim()
        val claimUrl = claimUrlString.toHttpUrlOrNull()
            ?: return Result.failure(
                InvalidTokenException("The decoded setup token does not contain a valid URL.")
            )

        if (!claimUrl.isHttps && !allowHttpForTesting) {
            return Result.failure(
                InvalidTokenException("SimpleFIN claim URLs must use HTTPS for security.")
            )
        }

        return Result.success(claimUrl)
    }

    fun parseAccessUrl(
        rawUrl: String,
        allowHttpForTesting: Boolean = false
    ): Result<ParsedAccessUrl> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(InvalidTokenException("Access URL is empty."))
        }

        val parsed = trimmed.toHttpUrlOrNull()
            ?: return Result.failure(
                InvalidTokenException("The SimpleFIN access URL is malformed.")
            )

        if (!parsed.isHttps && !allowHttpForTesting) {
            return Result.failure(
                InvalidTokenException("SimpleFIN access URLs must use HTTPS for security.")
            )
        }

        val rawUsername = parsed.encodedUsername
        val rawPassword = parsed.encodedPassword
        if (rawUsername.isEmpty() && rawPassword.isEmpty()) {
            return Result.failure(
                InvalidTokenException("The SimpleFIN access URL is missing embedded credentials.")
            )
        }

        val username = percentDecodeUtf8(rawUsername)
        val password = percentDecodeUtf8(rawPassword)
        val strippedUrl = parsed.newBuilder()
            .username("")
            .password("")
            .build()

        return Result.success(
            ParsedAccessUrl(
                baseUrl = strippedUrl,
                username = username,
                password = password,
                displayHost = strippedUrl.host
            )
        )
    }

    fun buildAccountsUrl(
        baseUrl: HttpUrl,
        startDateEpochSeconds: Long? = null,
        endDateEpochSeconds: Long? = null,
        includePending: Boolean = true,
        balancesOnly: Boolean = false
    ): HttpUrl {
        val builder = baseUrl.newBuilder()
            .username("")
            .password("")

        // Remove trailing empty path segment so ".../simplefin/" becomes ".../simplefin/accounts"
        val segments = baseUrl.pathSegments
        if (segments.isNotEmpty() && segments.last().isEmpty()) {
            builder.removePathSegment(segments.lastIndex)
        }

        builder.addPathSegment("accounts")

        if (startDateEpochSeconds != null) {
            builder.addQueryParameter("start-date", startDateEpochSeconds.toString())
        }
        if (endDateEpochSeconds != null) {
            builder.addQueryParameter("end-date", endDateEpochSeconds.toString())
        }
        if (includePending) {
            builder.addQueryParameter("pending", "1")
        }
        if (balancesOnly) {
            builder.addQueryParameter("balances-only", "1")
        }

        return builder.build()
    }

    fun redact(url: String): String {
        val trimmed = url.trim()
        val parsed = trimmed.toHttpUrlOrNull()
        if (parsed != null) {
            return parsed.newBuilder()
                .username("")
                .password("")
                .build()
                .toString()
        }
        return trimmed.replace(Regex("(https?://)[^/@\\s]+@"), "$1***@")
    }

    private fun percentDecodeUtf8(input: String): String {
        if (!input.contains('%')) return input
        val output = ByteArrayOutputStream(input.length)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (ch == '%' && i + 2 < input.length) {
                val hi = input[i + 1].digitToIntOrNull(16)
                val lo = input[i + 2].digitToIntOrNull(16)
                if (hi != null && lo != null) {
                    output.write((hi shl 4) or lo)
                    i += 3
                    continue
                }
            }
            val charBytes = ch.toString().toByteArray(Charsets.UTF_8)
            output.write(charBytes)
            i++
        }
        return output.toByteArray().toString(Charsets.UTF_8)
    }
}
