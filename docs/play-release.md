# Google Play release notes for maintainers

Draft answers for Play Console. Check them against the form's current wording before you submit.

## Store listing

- Title, short and full descriptions: `fastlane/metadata/android/en-US`
- Icon and feature graphic: `fastlane/metadata/android/en-US/images`
- Category: Tools
- Privacy policy: https://github.com/morhimi/WiFiAnalyzer/blob/main/PRIVACY.md
- Screenshots: use made-up network names. Real SSIDs and BSSIDs can reveal a location.

## Precise location declaration

**Core feature:** WaveNook is a Wi-Fi analyzer. It repeatedly scans for nearby access points and shows their signal strength, channel and security, as lists and live graphs.

**Why precise location is needed:** Android returns Wi-Fi scan results only to apps that hold `ACCESS_FINE_LOCATION`. Without it, the app has nothing to show.

**Why coarse location is not enough:** with only coarse location, Android does not return scan results.

**Why the location button is not enough:** it is meant for one-time or infrequent requests. WaveNook scans every few seconds while it is open, so that graphs follow the signal as the user walks around.

**What the app does not do:** it does not read GPS coordinates, request background location, or send scan results off the device. It has no internet permission.

## Data safety

- Data collected: none
- Data shared: none. Exports happen only when the user chooses a destination.

## Release checklist

1. Put the upload key outside the repository, and back it up.
2. Create `app/androidkeystore.properties` with `key_alias`, `key_password`, `store_filename` and `store_password`. Git ignores this file.
3. Increase `version_store` in `app/build.properties` for every upload.
4. Run `./gradlew bundleRelease`. The bundle is in `app/build/outputs/bundle/release`.
