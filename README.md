# FinSnap — Full-Stack Smart Expense Tracker (Android Kotlin + Node/SQLite API)

**FinSnap** is a full-stack personal finance app engineered as a portfolio project for an **Android Developer (Fresher)** role. It pairs a native **Kotlin + Jetpack Compose + Material 3** Android client (with **offline-first Room DB**, **WorkManager sync**, **ML Kit receipt OCR**, **Biometric Lock**, and **CSV export**) with a **real REST API + SQLite backend** (`backend/`).

> Designed with an intentional **"Calm Editorial Ledger"** design system ([DESIGN.md](DESIGN.md)) and anti-AI-slop UI quality rules (`.agents/skills/`).

---

## Architecture Overview

```text
[ Android App (Kotlin / Compose / MVVM / Hilt) ]
   ├── UI Layer: Dashboard, Activity, Add/OCR, Budget/FX, Settings
   ├── Domain Layer: Pure Kotlin Models, Repository Contracts, UseCases
   ├── Local DB: Room (transactions + pendingSync queue, exchange_rates) + DataStore
   ├── Workers: ExchangeRateSyncWorker (daily) + TransactionSyncWorker (15m)
   ├── On-Device ML: Google ML Kit Text Recognition + ReceiptParser
   └── Network: Retrofit 2 + OkHttp
          ├── https://open.er-api.com/v6/latest/USD   (Public FX API)
          └── http://10.0.2.2:8080/api/v1/            (FinSnap Backend API)
                       │
                       ▼
[ FinSnap Backend (Node.js 22+ / node:sqlite / JWT / scrypt) ]
   ├── Auth: Register, Login, Bearer JWT (/api/v1/auth/*)
   ├── Transactions: CRUD + Incremental Batch Sync (/api/v1/transactions/sync)
   ├── Settings & FX Cache: /api/v1/settings, /api/v1/rates
   └── Database: SQLite (data/finsnap.db) + Dockerfile ready for cloud deploy
```

## Repository Structure
- `app/` — Native Android app (Kotlin, Jetpack Compose, Material 3, Clean Architecture + MVVM, Hilt, Room, Retrofit, WorkManager, ML Kit OCR, BiometricPrompt).
- `backend/` — Zero-dependency REST API & SQLite database (`src/server.js`, `src/db.js`, `src/jwt.js`, `tests/api.test.js`, `Dockerfile`).
- `web-preview/index.html` — Standalone interactive browser UI preview matching `DESIGN.md` 1-to-1.
- `.agents/skills/` & `DESIGN.md` — Anti-AI-slop and Material 3 design rules.
- `.github/workflows/android.yml` — CI running **backend integration tests**, **Android unit tests**, and uploading the **debug `.apk` artifact**.

---

## Backend REST API Endpoints (`backend/src/server.js`)
| Method | Endpoint | Auth | Purpose |
|---|---|---|---|
| `GET` | `/api/v1/health` | Public | Health check & record counts |
| `GET` | `/api/v1/rates` | Public | Cached FX rates (`?refresh=true` updates from ExchangeRate-API) |
| `POST` | `/api/v1/auth/register` | Public | Create account (scrypt password hash + JWT) |
| `POST` | `/api/v1/auth/login` | Public | Sign in and receive Bearer JWT |
| `GET` | `/api/v1/auth/me` | JWT | Fetch authenticated user profile |
| `GET` | `/api/v1/transactions` | JWT | List active transactions (`?since=<ms>` incremental pull) |
| `POST` | `/api/v1/transactions` | JWT | Create/upsert transaction by `clientId` |
| `PUT` | `/api/v1/transactions/:id` | JWT | Update transaction |
| `DELETE` | `/api/v1/transactions/:id` | JWT | Soft-delete transaction for sync consistency |
| `POST` | `/api/v1/transactions/sync` | JWT | Offline-first batch push + incremental pull |
| `GET` / `PUT` | `/api/v1/settings` | JWT | Read/update currency & monthly budget |

### Run & Test the Backend Locally
```bash
cd backend
npm test     # Runs end-to-end API + SQLite integration tests
npm start    # Starts API on http://localhost:8080 (Emulator: http://10.0.2.2:8080/api/v1/)
```

---

## Build the Android APK (With or Without Android Studio)
1. **Without Android Studio (Recommended):** Push this repo to GitHub. GitHub Actions ([android.yml](.github/workflows/android.yml)) automatically runs backend tests, Android unit tests, builds `app-debug.apk`, and uploads it under **Actions → Artifacts**. Install it on your Android phone or upload to **Appetize.io** to share a live browser demo link in your CV.
2. **With Android Studio:** Open the root folder `LTAndroid` (JDK 17 + Android SDK 35), wait for Gradle Sync, and click **Run**.

---

## Sample CV Bullet Points
> **FinSnap — Offline-First Smart Expense Tracker** | *Kotlin, Jetpack Compose, Material 3, Hilt, Room, Retrofit, WorkManager, ML Kit, Node.js/SQLite*
> - Architected a native Android expense tracker using **Clean Architecture + MVVM** with **Jetpack Compose** and **Material 3** (Light/Dark theme, custom `Canvas` charts, tabular numeral alignment).
> - Implemented an **offline-first sync engine** using **Room** (`pendingSync` queue + soft deletes) and **WorkManager** pushing/pulling batches via **Retrofit** to a custom **JWT-authenticated REST API** backed by **SQLite**.
> - Integrated on-device **Google ML Kit OCR** with a unit-tested regex parser (`ReceiptParser`) to extract merchant, total amount, currency, and category from Vietnamese/USD receipts.
> - Added **BiometricPrompt** app lock, debounced **Kotlin Flow** search, live FX conversion (`open.er-api.com`), CSV export (`FileProvider`), and **GitHub Actions CI** running backend & Android tests and building APKs automatically.

## Attribution
Exchange rate data provided by [ExchangeRate-API](https://www.exchangerate-api.com).
