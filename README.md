# Budget Tracker (Android)

A native Android budgeting application built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Room 3.0** for offline-first local storage.

## Features
- Track income and expenses with integer-cent precision (no floating-point rounding errors)
- Real-time net balance, total income, and total expense dashboard
- Per-category monthly budget limits with visual progress bars and over-budget alerts
- Add and delete transactions with instant reactive UI updates

## Option 1: Build APK Automatically on GitHub (No Android Studio Needed)
1. Create a new (private or public) repository on GitHub.
2. Unzip this folder and push all files (including the hidden `.github` folder) to the repository.
3. Open the **Actions** tab on GitHub and wait ~2–3 minutes for **Build Android APK** to finish.
4. Click the completed workflow run and download **BudgetTracker-debug-apk** under **Artifacts**.
5. Unzip it and transfer `app-debug.apk` to your Android phone to install.

## Option 2: Build Locally in Android Studio
1. Open this folder in Android Studio (2025/2026+ with JDK 17+).
2. Let Gradle sync.
3. Select **Build -> Generate App Bundles or APKs -> Generate APKs**.
4. Find your APK at `app/build/outputs/apk/debug/app-debug.apk`.
