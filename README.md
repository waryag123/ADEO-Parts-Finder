# ADEO Parts Finder — Android MVP 0.1

Native Android app built with Kotlin and Jetpack Compose.

## Current functionality
- VIN input (17 characters) and basic decoding through the public NHTSA vPIC API.
- Manual vehicle, part-name and OEM fields.
- Launch Google or Yandex search for the combined query.
- GitHub Actions workflow builds a debug APK and publishes it as an artifact.

## Important limitations of MVP 0.1
- Search results are opened in Google/Yandex; the app does not yet scrape or aggregate search results.
- NHTSA VIN decoding is a basic/free decoder and may not provide complete European vehicle configuration.
- Exact parts fitment requires licensed or otherwise authorized OEM/catalogue data.
- Price, stock and delivery comparison requires integrations with shop/search APIs.

## Build
Open in Android Studio or push to GitHub. GitHub Actions runs `gradle assembleDebug`.
Artifact: `ADEO-Parts-Finder-debug`.

Package: `ru.adeo.partsfinder`
