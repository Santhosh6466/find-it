# Find It

Find It is an Android lost-and-found app with a Spring Boot backend. Users can report lost or found items, browse nearby reports, communicate through chat, and coordinate item claims and handovers.

## Features

- Registration, login, OTP verification, and password reset
- Lost and found reports with item details and images
- Location-based discovery and map views
- Real-time messaging over WebSocket/STOMP
- Claim requests and handover workflows
- Profiles, notifications, and administration screens

## Tech stack

| Component | Technology |
| --- | --- |
| Android app | Kotlin, Jetpack Compose, Material 3 |
| API client | Retrofit, OkHttp, Gson |
| Maps and location | osmdroid, Google Play services location |
| Backend | Java 17+, Spring Boot 3.5.7, Spring Security |
| Database | MongoDB |
| Authentication | JWT and email OTP |
| Messaging | WebSocket and STOMP |

## Project layout

```text
frontend/          Android Studio project and Gradle wrapper
backend/backend/   Spring Boot service and Maven wrapper
```

## Requirements

- Android Studio with Android SDK 36
- JDK 21 for the Android Gradle build; the backend targets Java 17
- MongoDB running locally or an accessible MongoDB connection URI
- SMTP credentials for email OTP and password-reset flows

The app supports Android 7.0 (API 24) and newer.

## Run the backend

Open PowerShell in the repository root:

```powershell
cd backend/backend
Copy-Item application-local.properties.example application-local.properties
```

Edit `application-local.properties` with your own mail credentials and a randomly generated JWT secret of at least 64 ASCII characters. This local file is ignored by Git. If you already have a local config, keep it instead of copying over it.

Alternatively, configure `MAIL_USERNAME`, `MAIL_PASSWORD`, and `JWT_SECRET` as environment variables. `MONGODB_URI` defaults to `mongodb://localhost:27017/backend_db`. Spring Boot does not automatically load `.env` files.

Start MongoDB, then start the service from `backend/backend`:

```powershell
.\mvnw.cmd spring-boot:run
```

The backend listens on port `8080`. Check it with:

```powershell
Invoke-RestMethod http://localhost:8080/health
```

The response should contain `service: find-it` and `status: UP`. This endpoint confirms the service is running; it does not test email delivery or database operations.

## Run the Android app

Open `frontend/` in Android Studio, allow Gradle to sync, and run the `app` configuration. Configure your Android SDK through Android Studio; its machine-specific `local.properties` file is ignored.

The build detects the development computer's LAN IPv4 address for physical phones. Android emulators use `http://10.0.2.2:8080/`.

For a phone over Wi-Fi:

1. Connect the phone and development computer to the same Wi-Fi network.
2. Keep the backend running and allow inbound TCP port `8080` on your trusted development network.
3. In the login screen's Server Settings, enter `http://<computer-wifi-ip>:8080/`, test the connection, and save it. Use the computer's address, not the phone's address.

If the computer's IP changes, update Server Settings or rebuild the app and choose **Use Default Address**.

### Phone over USB

Enable USB debugging, connect and authorize the phone, then run this with Android SDK platform-tools on your PATH:

```powershell
adb devices
adb -s <phone-serial> reverse tcp:8080 tcp:8080
```

Set the app's Server Settings address to `http://127.0.0.1:8080/`. Keep the USB connection active. Repeat the reverse command after reconnecting the device. This avoids dependence on the Wi-Fi address.

### Override the build address

```powershell
cd frontend
.\gradlew.bat assembleDebug -PbackendUrl=http://<computer-wifi-ip>:8080/
```

You can also set `FINDIT_SERVER_URL` before building. A saved custom address in Server Settings takes precedence over the physical phone's build default.

## Tests and builds

Backend, from `backend/backend` with MongoDB available and local credentials or environment variables configured:

```powershell
.\mvnw.cmd test
.\mvnw.cmd package
```

Android, from `frontend`:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

The debug APK is generated at `frontend/app/build/outputs/apk/debug/app-debug.apk`.

## Configuration and deployment

Mail credentials, JWT secrets, Android SDK paths, signing keys, caches, and generated builds are excluded from version control. Supply your own credentials when setting up a clone. The Android app currently permits cleartext HTTP for local development; use HTTPS and review deployment settings before exposing the service publicly.
