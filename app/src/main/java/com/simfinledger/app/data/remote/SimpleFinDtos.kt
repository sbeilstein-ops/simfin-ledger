package com.simfinledger.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Supports both SimpleFIN Protocol v1 (nested `org`, string `errors`)
 * and v2 (top-level `connections`, structured `errlist`).
 */
@Serializable
data class SimpleFinAccountSetDto(
    val errors: List<String> = emptyList(),
    val errlist: List<SimpleFinErrorItemDto> = emptyList(),
    val connections: List<SimpleFinConnectionDto> = emptyList(),
    val accounts: List<SimpleFinAccountDto> = emptyList()
)

@Serializable
data class SimpleFinErrorItemDto(
    val code: String? = null,
    val msg: String? = null,
    @SerialName("conn_id") val connId: String? = null,
    @SerialName("account_id") val accountId: String? = null
)

@Serializable
data class SimpleFinConnectionDto(
    @SerialName("conn_id") val connId: String = "",
    val name: String? = null,
    @SerialName("org_id") val orgId: String? = null,
    @SerialName("org_name") val orgName: String? = null,
    val domain: String? = null
)

@Serializable
data class SimpleFinOrgDto(
    val domain: String? = null,
    val name: String? = null,
    val id: String? = null,
    val url: String? = null,
    @SerialName("sfin-url") val sfinUrl: String? = null
)

@Serializable
data class SimpleFinAccountDto(
    val id: String = "",
    val name: String = "",
    val currency: String = "USD",
    val balance: String = "0.00",
    @SerialName("available-balance") val availableBalance: String? = null,
    @SerialName("balance-date") val balanceDate: Long = 0L,
    @SerialName("balance-as-of") val balanceAsOf: Long? = null,
    @SerialName("conn_id") val connId: String? = null,
    val org: SimpleFinOrgDto? = null,
    val transactions: List<SimpleFinTransactionDto> = emptyList()
)

@Serializable
data class SimpleFinTransactionDto(
    val id: String = "",
    val posted: Long = 0L,
    val amount: String = "0.00",
    val description: String = "",
    val payee: String? = null,
    val memo: String? = null,
    @SerialName("transacted_at") val transactedAt: Long? = null,
    val pending: Boolean = false
)
