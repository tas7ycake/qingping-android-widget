# AirTile for Qingping

[Русская версия](README.ru.md) · [Download the APK](https://github.com/tas7ycake/qingping-android-widget/releases/latest) · Android 12+

I wanted to see the CO₂ level at home without opening Qingping IoT every time. AirTile puts it on the Android home screen alongside temperature, humidity and the sensor’s battery level.

I built it for the **Qingping CO₂ & Temp & RH Monitor**. It reads from the Qingping cloud, so you’ll need internet access and your own Qingping API keys.

![AirTile in Russian, light and dark themes](docs/images/themes.png)

![AirTile in English, light and dark themes](docs/images/themes-en.png)

*Previews with sample readings. AirTile follows the system theme and uses Russian if your phone is set to Russian, English otherwise.*

## Set up the widget

1. Check that you can see recent readings in **Qingping IoT**.
2. Sign in to [Qingping Developer](https://developer.qingping.co/) with the same account. Open **Permission Management** in the profile menu to get your **App Key** and **App Secret**.
3. Install the APK and open AirTile. Enter both keys, tap **Connect sensor** and choose your device if prompted.
4. Tap **Add widget** or long-press the home screen and choose **Widgets → AirTile**. The full layout takes **4 × 2** cells.

AirTile loads the first 50 devices. All copies of the widget show the same sensor. To switch sensors, tap **Change connection** and enter your keys again.

## Why hasn’t the reading changed?

The **arrow** fetches the latest reading from Qingping. It can’t trigger a new measurement. If the sensor uploads every 10 minutes and last sent data at 10:00, a refresh at 10:05 will show the same numbers. Tap the **card** to check the measurement time or see a sync error.

With a widget on the home screen, AirTile requests updates about every 15 minutes. Android can delay them to save power. If a request fails, the last values stay on screen.

## What the dot means

The colour depends only on CO₂.

| Green | Yellow | Red |
| --- | --- | --- |
| Below 800 ppm | 800–1,199 ppm | 1,200 ppm or more |

A grey dot means a refresh is in progress or there’s no current CO₂ reading. On refresh, AirTile treats a reading as stale after 45 minutes or two sensor upload intervals, whichever is longer.

## API access

AirTile requests `device_full_access` but only reads the device list and readings. The phone contacts Qingping directly. [How AirTile stores keys and readings](PRIVACY.md)

<details>
<summary>Build and test locally</summary>

Use JDK 17, Android SDK Platform 35 and Build Tools 34.0.0. Set `ANDROID_HOME` and run the command from the repository root. Offline tests need no Qingping credentials.

- Windows PowerShell — `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug`
- macOS / Linux — `./gradlew :app:testDebugUnitTest :app:assembleDebug`

Output — `app/build/outputs/apk/debug/app-debug.apk`. The debug and release builds use different signing keys. Switching between them requires uninstalling the app and connecting the sensor again.

[Tests and device checklist](docs/testing.md) · [CI workflow](.github/workflows/ci.yml) · [Release guide](docs/release.md) · [Contributing](CONTRIBUTING.md)

</details>

[Changelog](CHANGELOG.md) · [Security](SECURITY.md) · [MIT license](LICENSE)

AirTile is an independent project, unaffiliated with Qingping.
