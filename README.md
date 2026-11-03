# SmartKrushi Android

SmartKrushi is a Kotlin and Jetpack Compose app for managing farms, crops, Batai agreements, expenses, irrigation, inventory, labour, harvests, sales, and financial reports.

## Build with Android Studio

1. Install Android Studio with the Android SDK Platform 36.
2. Open this project folder in Android Studio.
3. In **Settings → Build, Execution, Deployment → Build Tools → Gradle**, select the JDK bundled with Android Studio (JBR 25).
4. Let Android Studio sync the project.
5. Select **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

The project includes the Gradle 9.3.1 wrapper. From PowerShell, you can also build and run the unit tests with:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

The debug APK is written to `app\build\outputs\apk\debug\app-debug.apk`.

## Firebase setup

The project includes `app\google-services.json`, registered for application ID `com.aistudio.krishimitra.farmapp`, and the matching named Firestore database ID is set in `app\src\main\res\values\firebase_applet_config.xml`. Firebase sign-in and cloud data require that this Firebase project remains active and has the app's authentication method and Firestore database configured.

If you replace the Firebase project, use a `google-services.json` registered for the same application ID and update the Firestore database ID resource. The app does not substitute placeholder Firebase credentials when configuration is missing.

## Project details

- Minimum Android version: Android 8.0 (API 26)
- Compile/target SDK: API 36
- Debug package ID: `com.aistudio.krishimitra.farmapp`
- Unit tests: `:app:testDebugUnitTest`

