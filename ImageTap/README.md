# ImageTap

ImageTap records a sequence of screen regions and taps them in order. It targets Android 11 and later (API 30+).

## Build the APK

Open this directory in Android Studio, install Android SDK Platform 35 if prompted, then select **Build > Build APK(s)**. The debug APK is created at `app/build/outputs/apk/debug/app-debug.apk`.

## Use

1. Install the APK. Open ImageTap and enable its Accessibility service and floating-window permission.
2. Open the app where you want to automate taps. Tap the floating button, then **CHỤP BƯỚC MỚI**.
3. Drag a box around the image/button to recognize, then save. Repeat in the order you want the steps to run.
4. Tap the floating button and choose **CHẠY**. Tap the floating button again to stop.

Each step matches the selected screen crop and taps its center. The app polls in order and waits for the next step's image to appear. Capture and matching run locally on the device. Some secure screens prevent screenshots; similar repeated images can be ambiguous. Keep the target app's screen size and layout unchanged between capture and use.
