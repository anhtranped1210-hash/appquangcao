# ImageTap

ImageTap records a sequence of screen regions and taps them in order. It targets Android 11 and later (API 30+).

## Build the APK

Open this directory in Android Studio, install Android SDK Platform 35 if prompted, then select **Build > Build APK(s)**. The debug APK is created at `app/build/outputs/apk/debug/app-debug.apk`.

## Use

1. Install the APK. Open ImageTap and enable its Accessibility service and floating-window permission.
2. Select **Chọn nhiều ảnh mẫu** to add several prepared image crops in one pick, in selection order. Each image becomes one step.
3. Or open the target app, tap the floating button, choose **CHỤP BƯỚC MỚI**, drag a box around the image/button, and save. Repeat for more steps.
4. Tap the floating button and choose **CHẠY MỘT LẦN** or **LẶP LIÊN TỤC**. It waits for each step's image in order, confirms the match in two consecutive scans, then taps the center. Tap the floating button while running to stop.

Each step matches the selected screen crop and taps its center. Matching allows modest image-size and color differences, then requires two consecutive matches at nearly the same location before tapping. Capture and matching run locally on the device. Some secure screens prevent screenshots; similar repeated images can be ambiguous. Keep the target app's screen layout unchanged between capture and use.
