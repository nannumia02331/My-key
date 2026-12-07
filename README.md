# Bornomala Bangla Keyboard — Android IME Project

This project was exported directly from Bornomala Studio with all of your custom layouts, per-key colors, double/triple tap rules, Avro phonetic mappings, combination rules, and theme dimensions inside `app/src/main/assets/keyboard_config.json`.

## Generate .APK (Direct Mobile Testing) & .AAB (Google Play Console)

### Option A: Android Studio (Recommended on PC)
1. Open this folder in **Android Studio**.
2. Wait for Gradle Sync to finish.
3. For **APK** (install on phone): `Build > Build Bundle(s) / APK(s) > Build APK(s)`
   - Output: `app/build/outputs/apk/debug/app-debug.apk`
4. For **AAB** (Google Play Console mandatory format): `Build > Generate Signed Bundle / APK > Android App Bundle`
   - Output: `app/build/outputs/bundle/release/app-release.aab`

### Option B: GitHub Actions (No PC / Android Studio Needed)
1. Upload/push this extracted folder to a GitHub repository.
2. Open the **Actions** tab and run **Build Android APK & AAB** (runs automatically on push).
3. Download **bornomala-keyboard-apk** (.apk for phone testing) and **bornomala-keyboard-playstore-aab** (.aab for Play Console).
