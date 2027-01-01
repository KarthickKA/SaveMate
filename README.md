<div align="center">

<img src="SAVEMATE2027/branding/savemate-logo-512.png" width="110" alt="SAVEMATE 2027 logo" />

# SAVEMATE 2027

### Plan · Save · Achieve

An offline-first savings-challenge tracker for Android — built with **Kotlin · Jetpack Compose · Glance widgets · SQLite**.
No account. No internet permission. Your data stays on your phone.

[📸 Screenshots](#-screenshots) · [✨ Features](#-features) · [📲 Download](#-download--install) · [🧩 Widget](#-home-screen-widget) · [🛠️ Build](#-build-from-source)

</div>

---

## 📸 Screenshots

### Home · Challenges · History

| Home | Challenges | History |
|:---:|:---:|:---:|
| <img src="screenshots/home.png" width="220" alt="Home screen" /> | <img src="screenshots/challenges.png" width="220" alt="Challenges screen" /> | <img src="screenshots/history.png" width="220" alt="History screen" /> |

### Savings calendar · Add a deposit

| Calendar | Add savings |
|:---:|:---:|
| <img src="screenshots/calendar.png" width="240" alt="Savings calendar" /> | <img src="screenshots/add-savings.png" width="240" alt="Add savings dialog with numeric keypad" /> |

### Dark mode

| Home (dark) | Calendar (dark) |
|:---:|:---:|
| <img src="screenshots/home-dark.png" width="240" alt="Home in dark mode" /> | <img src="screenshots/calendar-dark.png" width="240" alt="Calendar in dark mode" /> |

### Home-screen widget

<img src="screenshots/widget.png" width="320" alt="SAVEMATE 2027 home-screen widget" />

---

## ✨ Features

- **Four savings plans** with clear, achievable targets:

  | Plan | Deposit progression | Total target |
  |---|---|---:|
  | 365-Day Challenge | ₹1 on day 1 … ₹365 on day 365 | ₹66,795 |
  | 52-Week Challenge | ₹10 in week 1 … ₹520 in week 52 | ₹13,780 |
  | 12-Month Challenge | ₹100 in January … ₹1,200 in December | ₹7,800 |
  | Bonus savings | Flexible extra deposits | ₹12,000 |
  | **All enabled** | | **₹1,00,375** |

- **Savings calendar** — a month grid with **completed / missed / upcoming** markers, **All · Daily · Weekly · Monthly** filters, and tap-a-day to inspect or record a deposit.
- **Independent challenge switches** — pause or enable any plan without losing its past deposits; a separate **permanent-delete** action is guarded by a confirmation dialog.
- **Savings history** — every deposit in one list with quick delete; totals and progress update instantly.
- **Dark & light theme** with a coherent green Material 3 design; the choice is remembered.
- **Home-screen widget (Glance)** — total saved, the active target and a progress bar. The target follows the enabled challenges and the widget refreshes **live** after a deposit or toggle; tap it to open the app.
- **100% offline** — all data is stored in a local SQLite database and the app requests **no internet permission**.

---

## 📲 Download & install

### Easiest — use the GitHub Actions APK

1. Open the **Actions** tab → **Build SAVEMATE 2027 APK** → open the latest successful run.
2. Scroll to **Artifacts** and download **`SAVEMATE-2027-APK`**.
3. Unzip the artifact and install **`app-debug.apk`** on your Android phone (allow *Install unknown apps* for your file manager/browser).

> **Updating an existing install?** CI debug APKs are signed with a fresh debug key on every run. If the installer reports a signature conflict (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`), **uninstall the old SAVEMATE app first**, then install the new APK. All savings data is stored only on the device, so uninstalling removes it.

### Signed releases

Maintainers publish signed APKs by pushing a version tag such as `v1.0.0`. The [Release workflow](.github/workflows/release.yml) runs the unit tests, builds `:app:assembleRelease` with the maintainer's keystore (stored in GitHub Secrets — never in the repo), and publishes the APK on the GitHub Release. A signed release can be updated in place without uninstalling, keeping your savings.

### Build it yourself

See [🛠️ Build from source](#-build-from-source).

---

## 🧩 Home-screen widget

Long-press an empty area of the home screen → **Widgets** → **SAVEMATE 2027** → drag the **3 × 2** widget into place.

It shows the total saved, the currently active target and a progress bar, and updates automatically after you record a deposit, delete a record, or toggle a challenge. Tapping the widget opens the app.

---

## 🛠️ Build from source

**Requirements:** JDK 17+ (verified with JDK 21), **Gradle 8.11.1**, Android SDK **Platform 35** and **Build-Tools 35.0.0**.

```bash
cd SAVEMATE2027

# Point the build at your Android SDK (or set the ANDROID_HOME environment variable)
echo "sdk.dir=/path/to/Android/Sdk" > local.properties

gradle :app:assembleDebug
```

The debug APK is generated at:

```text
SAVEMATE2027/app/build/outputs/apk/debug/app-debug.apk
```

The included GitHub Actions workflow builds the same APK in CI with JDK 17, Android SDK 35 and Gradle 8.11.1 — see [`.github/workflows/build-android.yml`](.github/workflows/build-android.yml).

---

## 🧱 Tech stack

- **Kotlin** + **Jetpack Compose** + **Material 3**
- **Glance AppWidget** for the home-screen widget
- **SQLite** via `SQLiteOpenHelper`
- **Kotlin Coroutines**
- **GitHub Actions** for cloud APK builds

---

## 📁 Project structure

```text
.
├── .github/workflows/build-android.yml   # CI: builds the debug APK artifact
├── screenshots/                          # Images used by this README
├── README-FIRST.txt                      # Quick upload/run notes
└── SAVEMATE2027/                         # Android / Gradle project
    ├── build.gradle.kts
    ├── settings.gradle.kts
    ├── gradle.properties
    └── app/
        ├── build.gradle.kts
        └── src/main/
            ├── AndroidManifest.xml
            ├── res/                      # Icons, widget metadata, themes
            └── java/com/savemate2027/
                ├── MainActivity.kt       # Compose UI: Home, Calendar, Challenges, History
                ├── SavingsStore.kt       # SQLite: deposits, totals, challenge settings
                └── SavingsWidget.kt      # Glance widget + live state sync
```

---

## 🔒 Privacy

SAVEMATE 2027 keeps every savings record in a local SQLite database on your device. It has no internet permission, no accounts, no analytics and no data leaves the phone. See [PRIVACY.md](PRIVACY.md) for the full policy.
