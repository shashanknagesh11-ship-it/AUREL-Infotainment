AUREL 0.2.0 – Minimal automotive dashboard

WHAT CHANGED
- Minimal matte-black / champagne-gold interface.
- Landscape dashboard uses a 60% left Maps panel and 40% right media panel.
- Maps panel loads Google Maps web view (internet required); Open navigation launches the installed Google Maps app.
- Native Android media-session metadata and transport controls (previous/play/pause/next) using Notification Listener access.
- Live clock/date and GPS speed when the head unit provides GPS and permission is granted.
- Responsive portrait layout as a fallback.

IMPORTANT LIMITATIONS
- The embedded Maps panel is Google Maps web, not the full native Google Maps app. For turn-by-turn navigation, use Open navigation. Embedding the native Google Maps application inside another app is not a normal Android API capability.
- The TS7 firmware may or may not support native Android split-screen. AUREL does not force hidden system split-screen modes.
- Android media controls work only with music apps that publish an active MediaSession. Some apps may not expose metadata or transport controls.
- Android notification access is required to discover active media sessions. AUREL does not read or display message notifications.
- Weather is not yet connected to a live weather service; the header currently shows a placeholder. No weather values are fabricated.
- GPS speed depends on the device's GPS provider and granted location permission.
- This source project has not been built or tested on the TS7 hardware in this environment.

DEVICE TARGET
- minSdk 26 (Android 8.0+)
- targetSdk 32 (Android 12L-era target; intended to run on the photographed Android 12 TS7)
- compileSdk 34
- Java, Android Gradle Plugin 8.2.2, JDK 17

BUILD LOCALLY WITH ANDROID STUDIO
1. Extract AUREL_Android_Project.zip.
2. Open the AUREL_Android_Project folder in Android Studio.
3. Install Android SDK Platform 34 if prompted; use JDK 17.
4. Allow Gradle sync to finish.
5. Select Build > Build Bundle(s) / APK(s) > Build APK(s).
6. The debug APK is app/build/outputs/apk/debug/app-debug.apk.
7. Copy that APK to USB and install it on the head unit. Allow installation from the file manager if Android asks.
8. Open AUREL and grant location permission if you want GPS speed.
9. Start playback in your preferred music app. Open Android Settings > Apps/Notifications > Special app access > Notification access (wording varies), enable AUREL media access, then return to AUREL.
10. Test while parked. Keep your original launcher installed until AUREL is proven stable.

BUILD FROM GITHUB (NO LOCAL ANDROID SDK NEEDED)
1. Create a new empty GitHub repository.
2. Upload the contents of this project folder (the root must contain build.gradle, settings.gradle and app/).
3. Add the workflow file at .github/workflows/build-apk.yml (included in this ZIP).
4. Open the repository's Actions tab and run “Build AUREL APK”.
5. When the workflow completes, open the run and download the artifact named AUREL-debug-apk.
6. Extract app-debug.apk from the downloaded artifact and install it on the TS7.

KNOWN BUILD NOTE
The ZIP does not include a Gradle wrapper. Android Studio can sync using its configured Gradle installation. The included GitHub Actions workflow uses gradle/actions/setup-gradle and Gradle 8.2.1.
