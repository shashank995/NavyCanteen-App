# Navy Canteen App

Android app for managing Navy canteen operations with Jetpack Compose, Room, DataStore, navigation, and Bluetooth sync support.

## Overview

This project provides a role-based canteen management workflow for administrators and diners. It includes modules for user management, food menu maintenance, scheduled menu uploads, slot settings, diner feedback, analytics, and Bluetooth-based sync.

## Features

- Role-based entry flow for system administrators, kitchen administrators, and diners
- User management with add, edit, and list screens
- Food menu master data management
- Food menu schedule upload and schedule maintenance
- Diner review and feedback collection
- Analytics dashboard for feedback insights
- Slot settings configuration
- Bluetooth sync support for data exchange
- Local persistence with Room
- User context storage with DataStore
- Excel file reading support with Apache POI

## Tech Stack

- Kotlin
- Jetpack Compose
- AndroidX Navigation Compose
- Room
- DataStore Preferences
- Gson
- Coil
- Apache POI

## Requirements

- Android Studio Iguana or newer recommended
- JDK 11
- Android SDK with compile SDK 36
- A device or emulator with Bluetooth support if you want to use sync features

## Setup

1. Clone the repository.
2. Open the project in Android Studio.
3. Let Gradle sync finish.
4. Run the app on an emulator or physical device.

If you prefer the command line, you can build with:

```bash
./gradlew assembleDebug
```

## Default Accounts

The app seeds two system users on first launch:

- System Administrator
  - Login ID: `admin`
  - Password: `admin`
- Kitchen Administrator
  - Login ID: `kitchen`
  - Password: `kitchen`

## Permissions

The app requests Bluetooth-related permissions and storage access for supported Android versions. Bluetooth hardware is required on the device.

## Project Structure

- `app/src/main/java/com/navy/canteen/` - application code
- `app/src/main/java/com/navy/canteen/ui/` - Compose UI screens and view models
- `app/src/main/java/com/navy/canteen/data/` - local database, entities, DAOs, and repositories
- `app/src/main/java/com/navy/canteen/bluetoothsync/` - Bluetooth sync screens and logic
- `app/src/main/res/` - app resources

## Notes

The app is configured to use a local Room database named `navy-canteen-db` and starts at a splash screen before routing users based on their stored role.
