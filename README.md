# WaveNook <img src="images/icon.png" alt="WaveNook icon" width="45" height="45">

WaveNook is an open-source Wi-Fi analyzer for Android. Give each access point in your home its own name, see how strong it is in every room, and find less crowded channels.

<img src="images/feature-graphic.png" alt="WaveNook feature graphic" height="200">

**WaveNook is a modified version of [WiFiAnalyzer](https://github.com/VREMSoftwareDevelopment/WiFiAnalyzer) by VREM Software Development.** It is not affiliated with or endorsed by VREM Software Development. See [what changed](#changes-from-wifianalyzer).

**WaveNook is not a Wi-Fi password cracking or phishing tool.**

## Features

* Name your access points, so a mesh of identical network names is easy to tell apart
* Identify nearby access points, and group them by network or channel
* Graph signal strength by channel and over time
* Rate channels to find less crowded ones
* 2.4 GHz, 5 GHz and 6 GHz bands, 20 to 320 MHz widths (requires device support)
* Filter by band, signal strength, security and network name
* Estimated distance to access points
* Export access point details
* Vendor lookup
* Optional scan throttling control through Shizuku or Shevery
* No ads, no analytics and no internet permission

The [User Manual](USER_MANUAL.md) describes the features inherited from WiFiAnalyzer in detail.

## How-to

* [How to find the best 5 GHz Wi-Fi channel](https://www.maketecheasier.com/best-wifi-channel-for-5ghz-frequency/)
* [Wi-Fi channels list](https://en.wikipedia.org/wiki/List_of_WLAN_channels)
* [How distance is calculated](https://en.wikipedia.org/wiki/Free-space_path_loss)

## FAQ

**Why does the app need location permission?** Android requires it for Wi-Fi scanning. WaveNook does not read your GPS position.

**Why are results slow to update?** Android limits how often apps can scan. You can turn off Wi-Fi scan throttling in Android's Developer options.

**Does Reset delete my access point names?** No. To remove a name, open the access point and clear it.

## Privacy

WaveNook does not collect your data. Read the [privacy policy](PRIVACY.md).

## Changes from WiFiAnalyzer

Modified in 2026 and 2027:

* Custom names for access points
* Rebuilt interface with Jetpack Compose and Material 3
* New graphs based on Vico
* Scan throttling control through Shizuku or Shevery
* JSON export
* New name, icon and app ID

The Git history has the full list of changes.

## Build

Open the project in Android Studio, or use Gradle:

| Task | Command |
|---|---|
| Check code style | `./gradlew ktlintCheck` |
| Run lint | `./gradlew lintDebug` |
| Run unit tests | `./gradlew testDebugUnitTest` |
| Check coverage | `./gradlew jacocoTestCoverageVerification` |
| Run instrumented tests | `./gradlew connectedDebugAndroidTest` |
| Build the release bundle | `./gradlew bundleRelease` |

Release signing reads `app/androidkeystore.properties`, which must never be committed.

## Feedback

[Open an issue](https://github.com/morhimi/WiFiAnalyzer/issues). Please do not report WaveNook problems to the WiFiAnalyzer project.

## License

WaveNook is licensed under the [GNU General Public License v3.0](LICENSE). Copyright for the original work belongs to VREM Software Development and the WiFiAnalyzer contributors.
