# PosPulse 🛒

A modern, offline-first Android Point-of-Sale app built with **Jetpack Compose**, **Room**, and **Hilt**.

---

## ✨ Features

| Feature | Details |
|---|---|
| **Register** | Multi-basket POS, fly-to-cart animation, Dine-In/Takeout, table numbers |
| **Inventory** | Full CRUD, COGS tracking, low-stock alerts with pulsing amber glow |
| **Analytics** | Daily KPIs, revenue calendar heat map, top products chart |
| **Staff PINs** | BCrypt-hashed PINs, session management, multiple cashier profiles |
| **Refunds** | Full/void processing with automatic stock restoration |
| **Settings** | Store config, tax rates, receipt preview, staff management |
| **Offline-First** | 100% local Room database, zero network dependency at runtime |
| **Adaptive Layout** | Phone (compact) and Tablet (split-pane) layouts |
| **Dark Theme** | Deep void-black + electric indigo design system |

---

## 🏗️ Tech Stack

- **Language**: Kotlin 2.0
- **UI**: Jetpack Compose + Material 3
- **Architecture**: MVVM + MVI (Unidirectional Data Flow)
- **DI**: Hilt
- **Database**: Room 2.6 + SQLite
- **Async**: Coroutines + StateFlow
- **Nav**: Navigation Compose
- **Preferences**: DataStore

---

## 🚀 Getting Started

### Prerequisites

- Android Studio Ladybug (2024.2.1) or later
- JDK 17
- Android SDK 35
- A device or emulator running Android 8.0+ (API 26+)

### Build locally

```bash
git clone https://github.com/your-username/PosPulse.git
cd PosPulse
./gradlew assembleDebug
```

The APK will be at:
```
app/build/outputs/apk/debug/app-debug.apk
```

### Install on device

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

### Build via GitHub Actions (no Android Studio needed)

1. Fork this repository
2. Push any commit to `main` or `develop`
3. Go to **Actions** tab → **Build PosPulse APK**
4. Download the APK artifact from the completed workflow run

---

## 🗂️ Project Structure

```
com.pospulse/
├── core/
│   ├── data/
│   │   ├── db/           Room entities, DAOs, database, TypeConverters
│   │   └── repository/   Repository interfaces + implementations
│   ├── di/               Hilt modules + database seeder
│   ├── domain/model/     Pure domain models (Product, Basket, StaffMember…)
│   └── ui/
│       ├── components/   Shared composables (ProductCard, BasketItemRow,
│       │                 glass modifier, confetti, fly animation…)
│       └── theme/        Color palette, typography, spacing tokens
│
├── feature/
│   ├── register/         RegisterScreen + RegisterViewModel (MVI)
│   ├── inventory/        InventoryScreen + InventoryViewModel
│   ├── analytics/        AnalyticsScreen + AnalyticsViewModel
│   ├── staff/            StaffPinScreen
│   ├── refund/           RefundScreen + RefundViewModel
│   └── settings/         SettingsScreen + SettingsViewModel
│
├── app/navigation/       NavGraph (phone bottom-bar + tablet nav-rail)
├── AppAndNav.kt          MainActivity, AppViewModel, AuthState
├── PosPulseApplication   @HiltAndroidApp
└── ...
```

---

## 🔑 Default Login PINs (seed data)

| Staff | Role | PIN |
|---|---|---|
| Alex | Manager | **1234** |
| Jordan | Cashier | **5678** |
| Riley | Cashier | **9012** |

---

## 📱 Screenshots

> _Coming soon — build the APK and run it!_

---

## 🧪 Running Tests

```bash
# Unit tests
./gradlew testDebugUnitTest

# Instrumented tests (requires device/emulator)
./gradlew connectedAndroidTest
```

---

## 🔧 Configuration

### Tax Rate
Go to **Settings → Store** and set your local tax percentage.

### Receipt Footer
Go to **Settings → Receipt** to customise the footer and preview the layout.

### Adding Staff
Go to **Settings → Staff → Add Staff Member**. PINs are BCrypt-hashed before storage.

### Backup & Restore
Future: **Settings → Data → Create Encrypted Backup** exports an AES-256-GCM encrypted `.ppb` file. Import on a new device via **Restore from Backup**.

---

## 📦 APK Size Estimates

| Build | Estimated Size |
|---|---|
| Debug APK | ~18–25 MB |
| Release APK (R8 minified) | ~8–12 MB |

---

## 🗺️ Roadmap

- [ ] Product photo support (Coil)
- [ ] Bluetooth thermal receipt printer (ESC/POS)
- [ ] Barcode scanning (CameraX + ML Kit) — code complete, needs hardware test
- [ ] Encrypted backup/restore UI
- [ ] PDF day report (iText7)
- [ ] Customer-facing display (Presentation API)
- [ ] Kitchen Display System output
- [ ] Multi-location support

---

## 📄 License

MIT License. See `LICENSE` file for details.
