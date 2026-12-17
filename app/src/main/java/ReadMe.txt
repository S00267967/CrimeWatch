CrimeWatch

CrimeWatch is an Android app for recording local incidents, such as theft or vandalism, with a photo. Reports are saved on the phone and can be viewed, edited and deleted.

Built with Kotlin, Jetpack Compose and Material 3.

Features
Create, view, edit and delete incident reports (Room database)
Take a photo for a report with the in-app camera (CameraX)
Light sensor turns the camera flash on in low light
Shake the phone to start a new report (accelerometer)
Daily background cleanup of reports older than 30 days (WorkManager)
Light and dark mode
Works in portrait and landscape
How to run
Clone the repository and open it in Android Studio.
Let Gradle sync.
Run the app on an emulator or Android phone (Android 7.0 or newer, with a camera).
Tests
Unit tests: right-click app/src/test/java and choose Run.
Instrumented tests: start an emulator, right-click app/src/androidTest/java and choose Run.