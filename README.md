# AirTile · Qingping Android Widget

[Русский](README.ru.md) · [Testing](docs/testing.md) · [Privacy](PRIVACY.md) · [Changelog](CHANGELOG.md)

Check **CO₂, temperature, humidity and battery level** from your Android home screen. Tap the refresh arrow for the latest cloud reading, or the card to see when the sensor took it.

**Русский**

![Russian widget in light and dark themes](docs/images/themes.png)

**English**

![English widget in light and dark themes](docs/images/themes-en.png)

*Illustrations with sample readings. AirTile follows the system language and theme. English is the fallback language.*

**Android 12+** · Kotlin · RemoteViews · Material You · Qingping Open API

## Getting started

This unofficial app targets the **Qingping CO₂ & Temp & RH Monitor**. You need a device already reporting to your Qingping IoT account, an internet connection and your own API credentials. Other devices may expose different measurements.

1. [Build the app](#build-from-source) and install it. Open **AirTile**.
2. Sign in to the [Qingping Developer Platform](https://developer.qingping.co/) with the same account. Open the profile menu → **Permission Management** and obtain an App Key and App Secret.
3. Enter them on your phone. Tap **Connect sensor** and select a device if prompted.
4. Tap **Add widget**, or long-press the home screen → Widgets → **AirTile**. Allow **4 × 2** cells.

The app reads the first 50 devices in the account. All widget instances follow the same selected sensor. To switch, choose **Change connection** and enter the credentials again.

## Reading the widget

| Dot | CO₂ reading or status |
| --- | --- |
| 🟢 | Below 800 ppm |
| 🟡 | 800–1,199 ppm |
| 🔴 | 1,200 ppm or higher |
| ⚪ | Updating, missing CO₂, stale data, offline sensor or sync error |

The dot reflects CO₂ only. These thresholds are display conventions. A dash means that the value is unavailable.

Android schedules a refresh approximately every 15 minutes while a widget is installed. Power saving can delay it. Manual refresh reads the cloud and does not trigger a new measurement. The last values stay visible after a network error. On refresh the widget marks data as stale after 45 minutes or twice the reported upload interval, whichever is longer.

## Build from source

Use JDK 17, Android SDK Platform 35 and Build Tools 34.0.0. Open the repository root in Android Studio or set `ANDROID_HOME` and run the wrapper from that directory.

| Platform | Command |
| --- | --- |
| Windows PowerShell | `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug` |
| macOS / Linux | `./gradlew :app:testDebugUnitTest :app:assembleDebug` |

Install `app/build/outputs/apk/debug/app-debug.apk` on your own test device. Switching signing keys requires uninstalling the previous build and reconnecting your account. No Qingping secrets are needed for the build or the automated offline checks.

## Troubleshooting

- **Login fails** — verify the developer account, both keys and automatic phone time. Do not send keys in an issue.
- **No new values** — compare the measurement time in the app with Qingping IoT. Check the sensor’s connection and upload interval.
- **Refresh fails** — tap the card to read the error, restore connectivity, then try the arrow again.
- **Icons disappear** — increase the widget height. The shortest layout keeps only the values and labels.

## Development

[CI](.github/workflows/ci.yml) builds a debug APK, runs JVM tests with a simulated API transport, and checks example payloads with Pytest. [Testing](docs/testing.md) covers reports, an optional live check and the device checklist.

The phone talks directly to Qingping through [OAuth](https://developer.qingping.co/cloud-to-cloud/oauth) and the [device list API](https://developer.qingping.co/cloud-to-cloud/open-apis). The requested scope is `device_full_access`. The app uses it only to read devices. Review [data handling](PRIVACY.md) before connecting.

[Release guide](docs/release.md) · [Contributing](CONTRIBUTING.md) · [Security](SECURITY.md) · [MIT license](LICENSE)

Independent project. No affiliation with or endorsement by Qingping.
