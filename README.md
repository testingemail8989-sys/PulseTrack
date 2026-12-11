# PulseTrack

A battery-optimized Android utility app (Kotlin + Jetpack Compose) with dual tracking modules, calm low-glare theme modes, and dedicated home screen widgets.

## Features

1. **Dual-Module Home Hub**
   - Opens directly to two clear cards: **Screen Time & Timeline** and **Network Speed & Data**.
   - Select either card to explore its full analytics.

2. **Screen Time & Daily Activity Timeline**
   - Per-app screen time breakdown with session counts, last-used timestamp, and per-app exact session intervals.
   - **24-Hour Active vs. Idle Breakdown** + explicit **Idle / Unused Periods** (e.g., `11:00 PM – 9:00 AM • Idle 10h 00m`) across Today, Yesterday, and the past 7 days.

3. **Real-Time Network Speed & Data Usage**
   - Live **Download ↓** and **Upload ↑** speed meter for Wi-Fi and Mobile Data with a 32-second sparkline chart.
   - **Per-Network Total Tracking**: Tracks cumulative data used on the specific Wi-Fi SSID or Mobile carrier you are connected to.
   - Today & 30-day Wi-Fi vs. Mobile totals + per-app data consumption.

4. **3 Separate Home Screen Widgets**
   - **Screen Time & Idle Widget**: Today's total screen time, longest idle stretch, and top 3 apps.
   - **Live Speed & Network Widget**: Real-time ↓/↑ speed + active network name + total data used on that network.
   - **Connected Network Data Widget**: Dedicated connected network Rx/Tx/Total + Today's Wi-Fi & Mobile split.
   - Battery optimized: 1-second live widget updates automatically pause when the screen turns off (`ACTION_SCREEN_OFF`).

5. **5 Calm, Non-Harsh Theme Modes**
   - **Soft Daylight**, **Warm Paper (Eye Care)**, **Midnight Calm**, **Sage Forest**, **Ocean Dusk** — synced across the app and widgets.

## Building via GitHub Actions

Push this repository to GitHub (on `main` or `master`, or trigger **Actions -> Build Android APK -> Run workflow**).  
GitHub Actions runs `gradle testDebugUnitTest` and `gradle assembleDebug assembleRelease`, then attaches installable `.apk` files under the **PulseTrack-APKs** artifact.
