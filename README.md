# BeTrains for Android

> [!IMPORTANT]
> **This repository is archived.** Active development has moved to the new **Flutter** version of BeTrains: **[ChristopheVersieux/betrains-flutter](https://github.com/ChristopheVersieux/betrains-flutter)**. This repository remains available for reference as the final native Android (Java) release (`v5.0.01`).

BeTrains is an open-source Android application for Belgian rail travellers (SNCB / NMBS), powered by the [iRail API](https://api.irail.be).

Designed as a lightweight, fast, and user-friendly alternative to the official rail app, BeTrains 5.0 features a modern **Material 3** interface with dynamic theming, live route planning, train compositions, platform & delay info, and real-time traffic disruptions.

## Screenshots

<p align="center">
  <img src="screenshots/screen_planner.png" width="220" alt="Route Planner" />
  <img src="screenshots/screen_route_detail.png" width="220" alt="Route Details & Train Composition" />
  <img src="screenshots/screen_train_detail.png" width="220" alt="Train Detail & Live Map" />
  <img src="screenshots/screen_station_detail.png" width="220" alt="Station Liveboard" />
  <img src="screenshots/screen_traffic.png" width="220" alt="Traffic Issues" />
</p>

## Features

- **Route Planner**: Search train connections between any Belgian stations with live delays, platforms, occupancy, and train composition.
- **Traffic Issues**: Real-time SNCB/NMBS disruptions and planned works.
- **Closest Stations & Liveboard**: Find nearby stations and view upcoming departures/arrivals.
- **Favorites & Notifications**: Save frequent routes and stations, and receive delay notifications.
- **Chat & Compensation**: Community chat per train and delay compensation tracking.

## How to Build

1. Clone the repository:
   ```bash
   git clone https://github.com/iRail/BeTrains-for-Android.git
   ```
2. Open the project in **Android Studio**, or build from the command line:
   ```bash
   ./gradlew assembleDebug
   ```
   *(Requires JDK 17, Android SDK 36, and `minSdk 29`.)*

## Open Source Libraries

- **AndroidX** (`appcompat`, `recyclerview`, `constraintlayout`, `work-runtime`, `preference`, `activity`)
- **Material Components for Android** (`com.google.android.material:material`)
- **Google Play Services** (Maps, Location, Auth) & **Firebase** (Realtime Database, Auth, Crashlytics, Analytics)
- **Glide**, **Picasso**, **Gson**, **Ion**, **CircleImageView**

## License

See [LICENSE.txt](LICENSE.txt).
