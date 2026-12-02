# Choghadiya – Analytics, Attribution & Ad Monetization

Version 1.1.0 (13) adds Firebase (Google Analytics 4, Crashlytics, Performance Monitoring),
Google AdMob with Google's consent tool (UMP), and AppsFlyer attribution.
This guide lists what is already in the app, the account steps that still have to be done in
each console, and where to find every metric.

---

## 1. What is in the app

| Area | Implementation |
|---|---|
| Analytics (GA4) | Firebase Analytics 24 (BoM 35.2.0). Screen views are logged manually per Compose screen (`home`, `city_search`, `city_details`, `settings`, `language`, `understand_choghadiya`, `about`, `onboarding_1..3`). Custom events and user properties are listed in section 3. |
| Crashes | Firebase Crashlytics. On in release builds and off in debug builds. R8 mapping files are uploaded automatically on release builds. Custom keys: current screen and settings. |
| Performance | Firebase Performance Monitoring, covering app start, screen rendering and network automatically, plus a custom trace `india_places_load`. |
| Ads | AdMob (play-services-ads 25.5). One **large anchored adaptive banner** at the bottom of Home, placement `home_banner`. It takes no space until an ad loads, so nothing is shown when the phone is offline or there is no fill. Touching the ad never changes the date. |
| Consent | Google UMP 4.0 (IAB TCF v2.2 certified CMP). It runs on every launch. EEA/UK users see the consent form, and the **Settings → Privacy choices** entry appears only for them. The user's TCF choices drive Google consent mode v2 (Firebase) and the AppsFlyer consent data. Ads are only requested when UMP allows. |
| Attribution | AppsFlyer SDK 7.0.4 with Google Play Install Referrer 2.2. The first session is sent only once the SDK is ready **and** consent is resolved. TCF data collection is enabled. Conversion data (organic / non-organic, media source, campaign) is written to GA4 user properties. Impression-level AdMob revenue is sent with `logAdRevenue`. FCM silent push is used for uninstall measurement. |
| Install referrer | Google Play Install Referrer, read by both Firebase (Google Ads attribution) and AppsFlyer. |
| Backup | AppsFlyer state is excluded from Android backup, so a restored phone is not counted as a new install. Everything else is backed up as before. |

All code is in `app/src/main/java/com/example/choghadiya/tracking/` (`Tracker`, `Attribution`,
`ConsentManager`, `UninstallTrackingService`) and `ads/HomeBannerAd.kt`. `Tracker` is the
single place where events are defined.

### IDs and keys

Add these lines to `local.properties` in the project root. The file is never shared, so keys stay private.

```
admob.appId=ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY
admob.bannerHome=ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ
appsflyer.devKey=XXXXXXXXXXXXXXXXXXXXXX
```

Until they are set:

- Builds use Google's official **test** ad IDs, so test ads are labelled "Test Ad".
- AppsFlyer and FCM stay **off**.
- `BuildConfig.USES_TEST_ADS` tells you which mode a build is in.

**Never publish to Google Play with the test IDs.**

---

## 2. Console setup checklist (one-time)

### A. Firebase / Google Analytics, project `choghadiyaname`

1. **Project settings → Integrations → Google Analytics → Enable.** Create or choose a GA4 property.
   - The SDK currently logs "measurement config not found", so **events are uploaded but not yet shown** until this is done.
2. GA4 → **Admin → Data settings → Data retention → 14 months.**
3. GA4 → **Admin → Data collection → Google signals → On.** This gives age, gender and interest demographics.
4. GA4 → **Admin → Custom definitions.** Register these so they appear in reports.

   Event-scoped:

   | Parameter | Events |
   |---|---|
   | `method` | date_change, select_city, share |
   | `days_from_today` | date_change |
   | `city_name` | select_city |
   | `time_zone` | select_city |
   | `setting` | setting_change |
   | `value` | setting_change |
   | `language` | language_change |
   | `ad_placement` | ad_load_failed |
   | `ad_format` | ad_load_failed |
   | `error_code` | ad_load_failed |

   User-scoped:

   | Property | Contents |
   |---|---|
   | `acq_status` | organic / non_organic |
   | `acq_source` | AppsFlyer media source |
   | `acq_campaign` | Campaign name |
   | `af_id` | AppsFlyer ID |
   | `app_language`, `set_theme`, `set_clock`, `set_icon`, `set_sunrise`, `set_rahu` | User settings |
5. Firebase → **Integrations → BigQuery → Link**, with daily export of Analytics and Crashlytics. This is optional but recommended for LTV, ROAS and cohort SQL.
   - The `af_id` user property and AppsFlyer's `firebase_app_instance_id` let you join GA4 rows with AppsFlyer raw data.
6. Mark **`first_open`** and **`tutorial_complete`** as key events (conversions).

### B. Google AdMob

1. Create the AdMob account and **add the app** (Android). Choose "not listed yet" if it isn't on Play.
2. Create a **Banner** ad unit named "Home banner" and put both IDs in `local.properties`.
3. **App settings → Link to Firebase** (project `choghadiyaname`). This is what makes GA4 receive `ad_impression` with **revenue**, and it drives the GA4 ARPU, LTV and ad revenue reports.
   - The app deliberately does not log revenue to Firebase itself, so nothing is double counted.
4. **Settings → Impression-level ad revenue → On.** This feeds the app's revenue callback, which goes on to AppsFlyer.
5. **Privacy & messaging → European regulations (GDPR) → Create message** for this app. Without it the EEA/UK consent form cannot be shown.
6. Publish `app-ads.txt` on the developer website listed on Google Play.
7. Later, if you want higher eCPM, add mediation networks such as Meta Audience Network, AppLovin or Unity in the AdMob UI. The tracking code does not change.

### C. AppsFlyer

1. Create the account, add the app (`com.marutiinfosoft.choghadiya`), copy the **Dev Key** into `local.properties`, then rebuild.
2. **Integrated partners:**
   - **Google Ads** (`googleadwords_int`): link the Google Ads account and enable install and in-app event postbacks.
   - **Meta ads**: add the Facebook App ID and the **Install Referrer decryption key**, then enable install and in-app postbacks. This gives campaign, ad set and ad-level attribution.
3. **Cost:** enable cost ingestion for Google Ads and Meta. This provides **CPI / eCPI** and ad-spend data.
4. **Ad revenue:** the SDK already sends AdMob impression revenue (`af_ad_revenue`). Optionally also connect the AdMob API integration for reconciliation.
5. **Uninstall measurement → Android → FCM.** Upload the Firebase service-account JSON for project `choghadiyaname`.
6. Use the **ROI360 / Cohort** dashboards for ROAS, LTV and revenue by media source, campaign and country.
7. **SDK integration test** in the AppsFlyer dashboard: run it with a test device before the first campaign.

### D. Google Ads (App campaigns)

1. Link Google Ads with Firebase/GA4 and import `first_open`, plus `tutorial_complete` if you want it, as conversions.
2. For value-based bidding (**tROAS**), GA4 must have AdMob revenue (step B3) so that `ad_impression` values flow to Google Ads.

### E. Google Play Console

- **Contains ads: Yes.**
- **Advertising ID declaration:** the app uses `AD_ID` for Analytics, Advertising/marketing and Fraud prevention.
- **Privacy policy URL:** host `docs/privacy-policy.html` and paste its URL.
- **Target audience:** 13+ (not directed at children).
- **Data safety**, based on the data the SDKs send:

  | Data type | Collected | Shared | Purposes |
  |---|---|---|---|
  | Approximate location | yes | yes | Analytics, Advertising |
  | App interactions | yes | yes | Analytics, Advertising |
  | Crash logs | yes | no | App functionality |
  | Diagnostics (performance) | yes | no | Analytics |
  | Device or other IDs | yes | yes | Analytics, Advertising, Fraud prevention |

  - All data is encrypted in transit, nothing is optional for core use, and users can request deletion.
  - Precise location is **not** collected: GPS stays on the device.
- **Release signing:** replace the debug signing key with the Play upload key before publishing.

---

## 3. Event map

| GA4 event | Params | AppsFlyer event | Fired when |
|---|---|---|---|
| `screen_view` | screen_name | – | Every screen, including each onboarding step |
| `tutorial_begin` | – | – | Onboarding starts |
| `tutorial_complete` | – | `af_tutorial_completion` | Onboarding finished |
| `select_city` | method, city_name, time_zone | `city_selected` | City chosen (see methods below) |
| `custom_city_delete` | – | – | Custom city removed |
| `date_change` | method, days_from_today | – | Day changed (see methods below) |
| `language_change` | language | – | Language changed |
| `setting_change` | setting (theme, clock, icon, sunrise, rahu), value | – | A setting changed |
| `share` | method, content_type | `af_share` | Share app |
| `rate_app` | – | `af_rate` | Rate / Like → Play Store |
| `more_apps`, `feedback` | – | – | About links |
| `privacy_options_open` | – | – | Settings → Privacy choices |
| `ad_load_failed` | ad_placement, ad_format, error_code | – | Banner did not fill |
| *(revenue)* | AdMob → GA4 `ad_impression` (automatic) | `af_ad_revenue` via `logAdRevenue` | Every paid impression |

`select_city` methods: `onboarding`, `search`, `manual_details`, `manual_edited`, `gps`, `custom_add`.

`date_change` methods: `swipe_next`, `swipe_prev`, `arrow_next`, `arrow_prev`, `weekday_tab`, `date_picker`, `today_menu`, `today_drawer`.

GA4 also collects these automatically:

- **Lifecycle:** `first_open`, `session_start`, `user_engagement` (session length), `app_remove` (uninstalls), `app_update`, `os_update`, `app_exception`.
- **Ads:** `ad_query`, `ad_impression`, `ad_exposure` and `ad_click`.

---

## 4. Where each metric lives

### User acquisition

| Metric | Where |
|---|---|
| Installs & sources (Google Ads, Meta, organic) | AppsFlyer Overview. GA4: User acquisition (first user source). |
| Campaign, ad set and creative attribution | AppsFlyer, for partners with integrated postbacks. |
| CPI and acquisition cost | AppsFlyer, with cost ingestion on. Also Google Ads and Meta Ads Manager. |
| Paid vs organic performance | AppsFlyer. In GA4, compare by user property `acq_status` or `acq_source`. |

### Engagement

| Metric | Where |
|---|---|
| DAU, MAU, stickiness | GA4 → Engagement overview (DAU/MAU). |
| Retention D1, D3, D7, D15, D30 | GA4 → Retention, or Explore → Cohort exploration (daily). Also AppsFlyer Retention. |
| Session duration & frequency | GA4 Engagement: average engagement time, sessions per user. |
| Screens & navigation flow | GA4 Pages and screens, and Explore → Path exploration. |
| Feature usage | GA4 Events, broken down by `method` or `setting`. |
| Drop-offs | GA4 Funnel exploration, e.g. `tutorial_begin` → `tutorial_complete` → `select_city` → `date_change`. |
| Uninstalls | GA4 `app_remove`. AppsFlyer uninstall measurement. |
| Location, demographics, devices | GA4 Demographics (Google signals) and Tech details. |

### Monetization

| Metric | Where |
|---|---|
| Impressions, clicks, eCPM, fill rate (match rate), show rate | AdMob Reports, by ad unit. |
| Impression-level revenue | GA4 `ad_impression`. AppsFlyer ad revenue. BigQuery. |
| Revenue by country, campaign, source | AppsFlyer ROI360 / Cohort. GA4 Monetization, broken down by country or `acq_source`. |
| ARPU, ARPDAU | GA4 Monetization overview. AppsFlyer. |
| LTV | GA4 → User acquisition (LTV) and Explore → User lifetime. AppsFlyer cohorts. |
| ROAS | AppsFlyer (cost + ad revenue). Google Ads tROAS. |
| Format & placement performance | AdMob ad unit reports, one unit per placement. AppsFlyer `af_ad_revenue` with placement `home_banner`. |
| Paid vs organic revenue | AppsFlyer ROI360. GA4 Monetization, compared by `acq_status`. |

### Technical

| Metric | Where |
|---|---|
| Crashes, ANRs | Firebase Crashlytics. Play Console Android vitals. |
| Performance | Firebase Performance: app start, slow/frozen frames, `india_places_load`, network requests. |

---

## 5. Testing and verification

**GA4 DebugView**

1. `adb shell setprop debug.firebase.analytics.app com.marutiinfosoft.choghadiya`
2. Open Firebase → Analytics → DebugView.
3. When you're done, turn it off with `adb shell setprop debug.firebase.analytics.app .none.`

**Verbose logs**

```
adb shell setprop log.tag.FA VERBOSE
adb shell setprop log.tag.FA-SVC VERBOSE
adb logcat -s FA FA-SVC
```

**Ads**

- Test builds show "Test Ad" banners. Never click your own live ads.
- To test on a real phone with live IDs, add it as a test device in AdMob.

**EEA consent form**

1. The form needs the AdMob GDPR message from step B5.
2. Then add `ConsentDebugSettings` with `DEBUG_GEOGRAPHY_EEA` and your test-device hash, temporarily, in `ConsentManager`.
3. The hash is printed in logcat by `UserMessagingPlatform`.

**AppsFlyer**

- Use the dashboard's SDK integration test.
- `setDebugLog` is on in debug builds.

**Crashlytics**

- A release build reports crashes within minutes, under the version shown.

### Verified on the emulator (1.1.0)

- GA4 uploads succeed (HTTP 204).
- Automatic events logged: `first_open`, `session_start`, `screen_view`.
- Custom events logged: `date_change` (swipe, arrow, tab, today), `setting_change`, `select_city`, `share`, `language_change`.
- AdMob test banner loads, and `ad_query`, `ad_impression` and `ad_exposure` are logged automatically.
- Consent resolves outside the EEA as granted, and `non_personalized_ads` = 0.
- Google Play Install Referrer service connected.
- Crashlytics recorded a release crash during development, since fixed.
- 4,000-event stress test with no crash or ANR.
- 64 unit tests pass.
