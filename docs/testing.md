# Test guide

## Android JVM tests

Run `./gradlew :app:testDebugUnitTest :app:assembleDebug` (Windows: `.\gradlew.bat`). The HTML report opens at `app/build/reports/tests/testDebugUnitTest/index.html`.

- [ReadingTest](../app/src/test/java/ru/home/air/ReadingTest.kt) checks formatting, missing measurements, boundary values, offline status, timestamp units, clock skew and upload intervals.
- [QingpingClientTest](../app/src/test/java/ru/home/air/QingpingClientTest.kt) uses the app's client and an injected fake transport. It checks request headers, request shape, token reuse and renewal, failed authentication, empty device lists and rate limiting. It does not open a socket.

## Python API checks

From the repository root with Python 3.12:

```sh
python -m venv .venv
# macOS / Linux
source .venv/bin/activate
# Windows PowerShell instead: .\.venv\Scripts\Activate.ps1
python -m pip install -r qa/requirements.txt
python -m pytest -q qa --alluredir=allure-results
```

These checks validate synthetic payloads against a separate compatibility predicate. They do not execute Android code. A full record must expose temperature, humidity, CO₂ and a timestamp. The Android UI can also show partial data. GitHub Actions saves JUnit XML and raw Allure results. With Allure CLI installed, run `allure serve allure-results` locally to view them.

### Optional real-device check

In a private interactive terminal, run **one** of the commands below. The test prompts for both keys without echo. It obtains a token and reads the first page of devices. Do not record the session or use Pytest local-variable dumps.

```sh
QINGPING_LIVE=1 python -m pytest -qs qa/test_contract.py::test_live_sensor
```

```powershell
$env:QINGPING_LIVE = "1"
try { python -m pytest -qs qa/test_contract.py::test_live_sensor }
finally { Remove-Item Env:QINGPING_LIVE }
```

The live check is skipped by default and in CI. It verifies API compatibility, not the freshness of the measurement or the selected device on the phone.

## Manual acceptance checks

| Scenario | Expected result |
| --- | --- |
| First launch, invalid credentials | Clear error, no saved connection. |
| Multiple devices | Selection uses the same device after refresh and restart. |
| Home screen, 4 × 2 | Localized Russian or English labels, no timestamp on the card, battery at right. Tap the card for measurement time. |
| Day/night, wallpaper and widget resize | Colors follow the system. The shortest layout hides icons. Check for clipped text. |
| Manual sync | The refresh arrow requests cloud data. Compare the reading time with Qingping IoT. |
| Airplane mode and recovery | Last values stay visible with a grey indicator after a failed request. A successful refresh clears the error. |
| Phone reboot | With a widget installed and the phone unlocked, verify a later background update. Android may defer jobs. |
| Clear data | The widget returns to setup. Qingping IoT still lists the device. |

Record device, OS, launcher, app version and outcome. These are instructions for a tester, not a claim that the checks have passed.

## Locale switch on device

On a phone with English (US) as the system language, check the launcher label AirTile, connection form, error prompts, preview, live widget and detail screen. With a 23.4 °C sample, expect "Home climate" and "23.4°". Switch to Russian with the widget in place. Expect "Микроклимат дома" and "23,4°" without re-entering credentials. Check both day and night themes, missing readings, and an offline refresh. User-defined sensor names stay unchanged.
