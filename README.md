# SimFin Ledger

A native Android app (Kotlin, Jetpack Compose, Material 3, Room) that connects directly to [SimpleFIN Bridge](https://beta-bridge.simplefin.org/) to view, search, filter, and refresh your financial accounts and transactions on-device.

## Features

- **SimpleFIN Setup Token & Access URL Support**: Paste a one-time Base64 Setup Token (automatically claimed via `POST` with `Content-Length: 0`) or an existing HTTPS Access URL.
- **Demo Mode**: Explore realistic sample accounts and transactions right away without connecting a bank account.
- **Protocol v1 & v2 Compatible**: Supports both v1 (`account.org`, `errors`) and v2 (`connections`, `errlist`) payloads, plus `pending` transactions and `transacted_at` timestamps.
- **Transactions View**:
  - Pull-to-refresh and top-bar refresh button
  - Date-grouped feed (`Pending`, `Today`, `Yesterday`, formatted dates)
  - Period inflow/spending summary card
  - Live search across merchant/payee, description, memo, account, and institution
  - Filter chips for Account, Pending/Posted, and Spending/Income
  - Tap any transaction for a detailed bottom sheet
- **Accounts View**:
  - Currency-grouped total balance card
  - Accounts grouped by financial institution with balance, available balance, and balance-as-of date
  - Tap an account to jump straight to its transactions
- **Local Caching & Security**:
  - Credentials encrypted with **Android Keystore (`AES/GCM/NoPadding`, 256-bit)**
  - HTTPS-only network security config (`cleartextTrafficPermitted="false"`)
  - `android:allowBackup="false"` so sensitive tokens and ledger data are not backed up automatically
  - Accounts and transactions cached locally in Room so your ledger loads instantly offline
- **Rate-Limit Awareness**:
  - Configurable sync window (`14`, `30`, `60`, or `90` days — SimpleFIN's max per request)
  - Tracks today's refreshes against SimpleFIN's recommended **24 refreshes/day** limit
  - Surfaces `errors` / `errlist` notices directly in the UI

## How to Open & Build

1. Install **Android Studio** (with JDK 17 and Android SDK 35).
2. Open the folder `SimFin Ledger` in Android Studio.
3. Let Gradle sync (Android Studio will use `gradle/wrapper/gradle-wrapper.properties` for Gradle 8.9).
4. Run the app on an Android emulator or device (`minSdk 26`, Android 8.0+).

### Running Unit Tests

From Android Studio, right-click `app/src/test` and choose **Run 'All Tests'**, or from a terminal with Gradle configured:

```bash
gradle testDebugUnitTest
```

If you want the `gradlew` wrapper scripts generated locally after installing Gradle:

```bash
gradle wrapper
```

## Publishing to Google Play

1. **Choose your unique package ID**: Update `applicationId` (and optionally `namespace`) in `app/build.gradle.kts` from `com.simfinledger.app` to your own reverse-domain ID before your first upload.
2. **Create an upload keystore** (keep it safe and never commit it):
   ```bash
   keytool -genkeypair -v -keystore upload-keystore.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
3. **Create `keystore.properties` in the project root** (already git-ignored):
   ```properties
   storeFile=upload-keystore.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=upload
   keyPassword=YOUR_KEY_PASSWORD
   ```
4. **Build the signed, minified release App Bundle (`.aab`)**:
   ```bash
   ./gradlew.bat bundleRelease
   ```
   Output: `app/build/outputs/bundle/release/app-release.aab`
5. **Host & link a Privacy Policy**: Replace the placeholder URL in `app/src/main/res/values/strings.xml` (`privacy_policy_url`) and enter the live URL in Google Play Console.
6. **Complete Play Console declarations**:
   - **Target API**: Configured for Android 16 (`compileSdk = 36`, `targetSdk = 36`).
   - **Data Safety**: Read-only personal finance viewer; SimpleFIN credentials are encrypted locally via Android Keystore (`AES/GCM/NoPadding`), no ads, no analytics, and no developer servers.
   - **Financial Features**: Declare as a read-only personal finance/budgeting viewer connecting via user-supplied SimpleFIN tokens.
   - **Closed Testing**: New personal Google Play developer accounts must complete a closed test with at least 12 testers opted in for 14 consecutive days before production access.

## Connecting Your SimpleFIN Bridge Account

1. Sign in at `https://beta-bridge.simplefin.org/simplefin/create` and connect your institutions.
2. Create a **Setup Token** (note: SimpleFIN Setup Tokens can only be claimed once).
3. Open **SimFin Ledger**, tap **Paste**, and tap **Claim Token & Connect**.

## Architecture

- `data/remote/`: `SimpleFinUrlParser`, `SimpleFinDtos`, `SimpleFinApiClient` (OkHttp + kotlinx.serialization), `SimpleFinException`
- `data/security/`: `CryptoManager` (Android Keystore AES-GCM), `SecureCredentialStore`
- `data/local/`: Room `LedgerDatabase`, `LedgerDao`, `AccountEntity`, `TransactionEntity`, `SyncWarningEntity`, `MoneyUtils`
- `data/repository/`: `LedgerRepository`, `DemoDataGenerator`
- `ui/`: `LedgerViewModel`, `FormatUtils`, `theme/`, `screens/` (`SetupScreen`, `LedgerScreen`, `SettingsSheet`), `components/` (`TransactionDetailSheet`)
