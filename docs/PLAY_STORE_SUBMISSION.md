# Google Play Submission Guide — SimFin Ledger

**Developer / Studio:** Beilstein Brewing Company  
**App Name:** SimFin Ledger  
**Package ID (`applicationId`):** `com.simfinledger.app`  
**Target SDK:** Android 16 (API level 36)  
**Min SDK:** Android 8.0 (API level 26)  
**Signed Release Bundle:** `app/build/outputs/bundle/release/app-release.aab`

---

## 1. Host Your Privacy Policy on GitHub Pages

1. Support email inside [docs/privacy-policy.html](privacy-policy.html) is set to `sbeilstein@beilsteinbrewingcompany.com`.
2. Push this repository to GitHub (make sure `upload-keystore.jks` and `keystore.properties` are **never** committed — both are listed in `.gitignore`).
3. In your GitHub repository, go to **Settings → Pages**:
   - **Source:** Deploy from a branch
   - **Branch:** `main` (or your default branch)
   - **Folder:** `/docs`
   - Click **Save**.
4. Wait ~1–2 minutes; your live URL will be:
   ```text
   https://<your-github-username>.github.io/<your-repo-name>/privacy-policy.html
   ```
5. Update `privacy_policy_url` in `app/src/main/res/values/strings.xml` with that exact live HTTPS URL and rebuild `app-release.aab`:
   ```powershell
   .\gradlew.bat bundleRelease
   ```
   *(Until you replace the placeholder URL, tapping **Privacy Policy** inside the app safely opens an in-app summary dialog instead of a broken link.)*

---

## 2. Back Up Your Upload Keystore Immediately

Your upload key was generated at:
- `upload-keystore.jks` (PKCS12, RSA 2048-bit, 10,000-day validity, alias `upload`, `CN=Beilstein Brewing Company`)
- `keystore.properties` (contains the randomly generated store/key password)

**Action required:** Store encrypted backups of **both** files outside this machine (e.g., in a password manager). When uploading to Google Play, keep **Play App Signing** enabled (Google's default) so Google manages the final distribution key and can reset your upload key if it is ever lost.

---

## 3. Store Listing Copy (Ready to Paste)

- **App Name (≤ 30 chars):** `SimFin Ledger`
- **Short Description (≤ 80 chars):** `Read-only personal finance viewer for SimpleFIN accounts and transactions.`
- **Category:** Finance
- **Tags:** Personal finance, Budgeting
- **Full Description:**
  > SimFin Ledger is a clean, private, read-only Android viewer for financial accounts and transactions synced through SimpleFIN Bridge.
  >
  > Features:
  > • Connect directly with a one-time SimpleFIN Setup Token or HTTPS Access URL
  > • View balances grouped by financial institution and currency
  > • Browse date-grouped transactions with pending status and cash-flow summaries
  > • Search and filter by merchant, memo, account, status, or spending/income
  > • Pull to refresh with built-in daily refresh tracking (respecting SimpleFIN's 24/day guidance)
  > • Offline local caching with Android Keystore AES-256-GCM credential encryption
  > • Built-in Demo Mode so you can try every feature without linking a bank account
  >
  > Privacy first: SimFin Ledger has no developer servers, no ads, no analytics, and never asks for your bank login credentials. All data stays encrypted and local to your device, and you can wipe it anytime in Settings.

---

## 4. Play Console App Content Declarations

### App Access (For Google Play Reviewers)
Choose **"All or some functionality is restricted"** and provide:
- **Instructions:**
  > No login is required to explore the app. On the welcome screen, tap **"Explore with Demo Data"** to load realistic sample financial accounts, balances, pending/posted transactions, search, filters, transaction detail sheets, pull-to-refresh, and settings. Connecting live bank data requires a user-supplied SimpleFIN Bridge setup token from https://beta-bridge.simplefin.org/.

### Data Safety Form
- **Does your app collect or share any of the required user data types?** → **No**
  *(Data fetched from the user's own SimpleFIN endpoint is processed and stored exclusively on the user's device; Beilstein Brewing Company does not receive, collect, store, or share any data.)*
- **Is all of the user data collected by your app encrypted in transit?** → **Yes** (HTTPS-only enforced via `network_security_config.xml`)
- **Do you provide a way for users to request data deletion?** → **Yes** (in-app **Settings → Disconnect & Wipe Data** deletes all credentials and cached data immediately)

### Financial Features Declaration
- **What financial features does your app provide?** → Select **Personal finance management / budgeting** (or **My app doesn't provide any financial features** only if none apply — for personal finance viewers, declaring **Personal finance / transaction viewing** is most accurate; it does **not** offer banking, loans, credit, crypto, investing/trading, or payment processing).

### Ads, Content Rating & Target Audience
- **Contains ads:** No
- **Target audience:** **18 and over** (not directed at children)
- **Content rating (IARC):** Complete questionnaire — no violence, gambling, user-generated content, or location sharing (expected rating: **Everyone** / **PEGI 3**).

---

## 5. Closed Testing Requirement (New Personal Developer Accounts)
If **Beilstein Brewing Company** is registered as a *personal* Google Play developer account created after November 2023, Google Play requires a **closed test with at least 12 testers opted in for 14 consecutive days** before applying for Production access.
