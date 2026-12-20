package com.simfinledger.app.data.repository

import com.simfinledger.app.data.local.AccountEntity
import com.simfinledger.app.data.local.MoneyUtils
import com.simfinledger.app.data.local.SyncWarningEntity
import com.simfinledger.app.data.local.TransactionEntity
import java.time.Instant
import java.time.temporal.ChronoUnit

data class DemoSnapshot(
    val accounts: List<AccountEntity>,
    val transactions: List<TransactionEntity>,
    val warnings: List<SyncWarningEntity>
)

object DemoDataGenerator {

    fun generate(
        nowMillis: Long = System.currentTimeMillis(),
        includePending: Boolean = true,
        refreshIteration: Int = 0
    ): DemoSnapshot {
        val nowInstant = Instant.ofEpochMilli(nowMillis)
        val nowSeconds = nowInstant.epochSecond

        fun daysAgo(days: Long, hoursOffset: Long = 0L): Long =
            nowInstant.minus(days, ChronoUnit.DAYS).minus(hoursOffset, ChronoUnit.HOURS).epochSecond

        val accounts = listOf(
            AccountEntity(
                id = "demo-chk-001",
                name = "Everyday Checking ••4821",
                orgName = "Summit Community Bank",
                orgDomain = "summitbank.example",
                currency = "USD",
                balance = "4286.42",
                availableBalance = "4161.17",
                balanceDateEpochSeconds = nowSeconds - 1800,
                lastSyncedEpochMillis = nowMillis
            ),
            AccountEntity(
                id = "demo-sav-002",
                name = "High-Yield Savings ••9014",
                orgName = "Summit Community Bank",
                orgDomain = "summitbank.example",
                currency = "USD",
                balance = "18450.00",
                availableBalance = "18450.00",
                balanceDateEpochSeconds = nowSeconds - 1800,
                lastSyncedEpochMillis = nowMillis
            ),
            AccountEntity(
                id = "demo-cc-003",
                name = "Sapphire Rewards Card ••3309",
                orgName = "Pacific Crest Credit",
                orgDomain = "pacificcrest.example",
                currency = "USD",
                balance = "-642.18",
                availableBalance = "9357.82",
                balanceDateEpochSeconds = nowSeconds - 3600,
                lastSyncedEpochMillis = nowMillis
            )
        )

        fun tx(
            id: String,
            account: AccountEntity,
            amount: String,
            description: String,
            payee: String? = null,
            memo: String? = null,
            postedDaysAgo: Long,
            transactedDaysAgo: Long = postedDaysAgo,
            pending: Boolean = false
        ): TransactionEntity {
            val amountCents = MoneyUtils.parseAmountToCents(amount)
            val posted = if (pending) 0L else daysAgo(postedDaysAgo, 2)
            val transacted = daysAgo(transactedDaysAgo, 4)
            return TransactionEntity(
                id = id,
                accountId = account.id,
                accountName = account.name,
                orgName = account.orgName,
                currency = account.currency,
                amount = amount,
                amountCents = amountCents,
                description = description,
                payee = payee,
                memo = memo,
                postedEpochSeconds = posted,
                transactedAtEpochSeconds = transacted,
                effectiveEpochSeconds = if (posted > 0L) posted else transacted,
                isPending = pending,
                isInflow = amountCents > 0L
            )
        }

        val checking = accounts[0]
        val savings = accounts[1]
        val card = accounts[2]

        val transactions = buildList {
            if (includePending) {
                add(
                    tx(
                        id = "demo-tx-p1",
                        account = checking,
                        amount = "-68.50",
                        description = "TRADER JOES #142 SAN DIEGO CA",
                        payee = "Trader Joe's",
                        memo = "Groceries",
                        postedDaysAgo = 0,
                        transactedDaysAgo = 0,
                        pending = true
                    )
                )
                add(
                    tx(
                        id = "demo-tx-p2",
                        account = card,
                        amount = "-14.75",
                        description = "BLUE BOTTLE COFFEE",
                        payee = "Blue Bottle Coffee",
                        postedDaysAgo = 0,
                        transactedDaysAgo = 0,
                        pending = true
                    )
                )
                if (refreshIteration % 2 == 1) {
                    add(
                        tx(
                            id = "demo-tx-p3",
                            account = card,
                            amount = "-42.00",
                            description = "SHELL OIL 1294827",
                            payee = "Shell Station",
                            memo = "Fuel (newly synced in demo)",
                            postedDaysAgo = 0,
                            transactedDaysAgo = 0,
                            pending = true
                        )
                    )
                }
            }

            add(
                tx(
                    id = "demo-tx-01",
                    account = checking,
                    amount = "3420.00",
                    description = "ACME CORP PAYROLL DIRECT DEP",
                    payee = "Acme Corp Payroll",
                    memo = "Bi-weekly salary",
                    postedDaysAgo = 1
                )
            )
            add(
                tx(
                    id = "demo-tx-02",
                    account = card,
                    amount = "-128.40",
                    description = "WHOLE FOODS MARKET #102",
                    payee = "Whole Foods Market",
                    postedDaysAgo = 2,
                    transactedDaysAgo = 3
                )
            )
            add(
                tx(
                    id = "demo-tx-03",
                    account = checking,
                    amount = "-1850.00",
                    description = "PARKVIEW APARTMENTS ACH",
                    payee = "Parkview Apartments",
                    memo = "Monthly rent",
                    postedDaysAgo = 3
                )
            )
            add(
                tx(
                    id = "demo-tx-04",
                    account = card,
                    amount = "-24.99",
                    description = "SPOTIFY USA SUBSCRIPTION",
                    payee = "Spotify",
                    postedDaysAgo = 4
                )
            )
            add(
                tx(
                    id = "demo-tx-05",
                    account = checking,
                    amount = "-500.00",
                    description = "ONLINE TRANSFER TO SAVINGS 9014",
                    payee = "Transfer to Savings",
                    postedDaysAgo = 5
                )
            )
            add(
                tx(
                    id = "demo-tx-06",
                    account = savings,
                    amount = "500.00",
                    description = "ONLINE TRANSFER FROM CHECKING 4821",
                    payee = "Transfer from Checking",
                    postedDaysAgo = 5
                )
            )
            add(
                tx(
                    id = "demo-tx-07",
                    account = card,
                    amount = "-86.12",
                    description = "RAMEN NARUTO DOWNTOWN",
                    payee = "Ramen Naruto",
                    memo = "Dinner with friends",
                    postedDaysAgo = 7
                )
            )
            add(
                tx(
                    id = "demo-tx-08",
                    account = checking,
                    amount = "-112.48",
                    description = "CITY ELECTRIC & GAS AUTOPAY",
                    payee = "City Electric & Gas",
                    postedDaysAgo = 9
                )
            )
            add(
                tx(
                    id = "demo-tx-09",
                    account = savings,
                    amount = "61.84",
                    description = "INTEREST PAID APY 4.10%",
                    payee = "Summit Bank Interest",
                    postedDaysAgo = 11
                )
            )
            add(
                tx(
                    id = "demo-tx-10",
                    account = card,
                    amount = "-59.95",
                    description = "AMZN MKTP US*2K81L9",
                    payee = "Amazon",
                    memo = "USB-C hub and cables",
                    postedDaysAgo = 13
                )
            )
            add(
                tx(
                    id = "demo-tx-11",
                    account = checking,
                    amount = "3420.00",
                    description = "ACME CORP PAYROLL DIRECT DEP",
                    payee = "Acme Corp Payroll",
                    memo = "Bi-weekly salary",
                    postedDaysAgo = 15
                )
            )
            add(
                tx(
                    id = "demo-tx-12",
                    account = card,
                    amount = "-310.00",
                    description = "DELTA AIR LINES 00629182",
                    payee = "Delta Air Lines",
                    memo = "Weekend flight",
                    postedDaysAgo = 18
                )
            )
            add(
                tx(
                    id = "demo-tx-13",
                    account = checking,
                    amount = "-74.00",
                    description = "FIBERNET HOME INTERNET",
                    payee = "FiberNet",
                    postedDaysAgo = 20
                )
            )
            add(
                tx(
                    id = "demo-tx-14",
                    account = card,
                    amount = "-19.92",
                    description = "APPLE.COM/BILL",
                    payee = "Apple Services",
                    postedDaysAgo = 22
                )
            )
            add(
                tx(
                    id = "demo-tx-15",
                    account = card,
                    amount = "45.00",
                    description = "DELTA AIR LINES REFUND CREDIT",
                    payee = "Delta Air Lines",
                    memo = "Seat upgrade refund",
                    postedDaysAgo = 24
                )
            )
            add(
                tx(
                    id = "demo-tx-16",
                    account = checking,
                    amount = "-142.30",
                    description = "COSTCO WHOLESALE #0411",
                    payee = "Costco Wholesale",
                    postedDaysAgo = 27
                )
            )
        }

        val warnings = listOf(
            SyncWarningEntity(
                code = "demo.info",
                message = "Demo mode is active — showing realistic sample SimpleFIN accounts and transactions.",
                accountId = null
            )
        )

        return DemoSnapshot(
            accounts = accounts,
            transactions = transactions,
            warnings = warnings
        )
    }
}
