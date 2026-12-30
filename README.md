# Toronto Traffic Cam

Live traffic cameras and interactive traffic map for Toronto and the Greater Toronto Area (GTA), modernized to Kotlin, Jetpack Compose, Material 3, and Android SDK 36.

## Features
- **336+ Live City of Toronto Cameras** via City of Toronto Open Data (RESCU): Gardiner Expy, Don Valley Pkwy, Lake Shore Blvd, Allen Rd, and major Toronto arterials (Bloor, Eglinton, Sheppard, Finch, Steeles, Dundas, College, Richmond, Adelaide, Front, Yonge, and more).
- **Optional 511 Ontario Provincial Highways** (401, 400, 403, 404, 427, QEW, Hwy 7) when configured with a free 511 Ontario API key.
- **Directional Reference Views** (`Looking North / East / South / West`) alongside live camera snapshots, manual refresh, and 30-second auto-refresh.
- **Interactive Traffic Map** powered by Google Maps Compose with live traffic overlay and camera markers.
- **Search & Favorites** persisted locally with Jetpack DataStore.
- **Modern Google Mobile Ads (AdMob)** using Google test ad units in debug builds and production ad units in release builds.

## Setup
1. Copy `local.properties.example` to `local.properties` (gitignored).
2. Add your keys:
   ```properties
   MAPS_API_KEY=your_google_maps_android_sdk_key
   ONTARIO_511_API_KEY=your_optional_511on_api_key
   ADMOB_APP_ID=ca-app-pub-xxxxxxxxxxxxxxxx~yyyyyyyyyy
   ```
3. Build and run:
   ```bash
   ./gradlew assembleDebug
   ./gradlew testDebugUnitTest
   ```

## Security Note
Before publishing to Google Play, ensure any previously committed Google Maps API key is rotated or restricted in Google Cloud Console to package `com.torontotraffic.app` and your Play App Signing SHA-1 fingerprint.
