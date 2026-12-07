# Chit Chai — TALK

Official landing website and **100% Native Kotlin** Android application for **Chit Chai**, an upcoming native mobile messaging and community platform — *the GitHub of Social Groups*.

Chit Chai combines private 1-on-1 messaging with location-aware public communities called **Stalls**. Growing groups can branch into focused **Sub-Stalls** so local chapters, specialized threads, and marketplaces thrive without drowning out everyday conversations.

---

## Tech Stack

- **Web Frontend:** React 18 (JavaScript), Vite 6, Tailwind CSS 3, Framer Motion, Lucide React
- **Native Android App (`android/`):** Kotlin 2.2, Jetpack Compose (Material 3), AndroidX Core SplashScreen, Chrome Custom Tabs (`androidx.browser`), Kotlin Coroutines, Gradle Kotlin DSL
- **Waitlist Backend:** Supabase (`early_access` table via `@supabase/supabase-js` on web and native `HttpURLConnection` REST client on Android)
- **CI/CD & Hosting:** Vercel (`https://chitchai.vercel.app`) & GitHub Actions Android APK Releases

---

## Project Structure

```text
chit-chai-landing/
├── .github/workflows/
│   └── android-apk.yml              # Builds pure Kotlin Debug & Release APKs and publishes GitHub Releases
├── android/                         # Pure Native Kotlin + Jetpack Compose Android app (com.chitchai.app)
│   ├── gradle/libs.versions.toml    # Gradle Version Catalog
│   ├── build.gradle.kts
│   ├── settings.gradle.kts
│   └── app/
│       ├── build.gradle.kts
│       └── src/main/
│           ├── AndroidManifest.xml
│           ├── java/com/chitchai/app/
│           │   ├── MainActivity.kt
│           │   ├── data/
│           │   │   ├── ChitChaiData.kt
│           │   │   └── EarlyAccessClient.kt
│           │   └── ui/
│           │       ├── components/ChitChaiComponents.kt
│           │       ├── screens/
│           │       │   ├── AccessScreen.kt
│           │       │   ├── ConceptScreen.kt
│           │       │   ├── DiscoverScreen.kt
│           │       │   └── HomeScreen.kt
│           │       └── theme/Theme.kt
│           └── res/
├── public/
│   ├── favicon.svg
│   └── og-image.svg
├── src/                             # React + Vite web landing page
├── index.html
├── tailwind.config.js
├── vercel.json
└── vite.config.js
```

---

## Web Development

```bash
# Install dependencies
npm install

# Start the development server
npm run dev

# Build for production (outputs to dist/)
npm run build

# Lint source files
npm run lint
```

---

## Native Android App (`android/`)

The Android application is built natively in Kotlin and Jetpack Compose with:

- **No WebView/Capacitor wrapper:** Instant startup, `EdgeToEdge`, Material 3 dark surface palette (`#0D0D0D`, `#1A1A1A`, `#FFCC00`), AndroidX Core `SplashScreen`, and custom Compose `Canvas` brand emblem.
- **Interactive Stalls & Tree Explorer:** Switch Sub-Stalls (`main`, `extreme`, `chandigarh`, `marketplace`), inspect the **Car Guys** hierarchy tree, and explore broad zone community pins with haptic feedback.
- **Native Early Access Integration:** Submits signups natively over HTTPS to Supabase REST (`early_access`), handling validation, duplicate-email detection (`23505`), and offline/error states cleanly.
- **Chrome Custom Tabs & Share Sheet:** Opens `https://chitchai.vercel.app` natively in Custom Tabs or shares via Android's native share sheet.

---

## GitHub Actions APK Releases

`.github/workflows/android-apk.yml` runs on pushes to `main`, `v*` tags, pull requests, and manual workflow dispatches:

1. Lints and builds the React + Vite web bundle.
2. Compiles native Kotlin **Debug** and **Release** (R8-minified & resource-shrunk) APKs via `./gradlew assembleDebug assembleRelease`.
3. Uploads workflow artifacts and attaches `.apk` binaries to **GitHub Releases**.

### Optional Signing Secrets

For consistent release upgrades signed with your own keystore, add these GitHub repository secrets:

- `ANDROID_KEYSTORE_BASE64` — Base64-encoded `.jks` keystore file
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

## Native Android app

The Android app uses a phone-first OTP flow. Returning members verify their number and confirm their saved profile; new members complete only a display name and username. After authentication, the app opens into three core destinations—Chat, Stalls, and Discover—with Profile available from a separate floating button.

## Direct Chat Backend Setup

Apply `supabase/migrations/20261207_direct_chat.sql` in your Supabase SQL Editor once to enable 1-on-1 user search, canonical direct conversations, message storage with RLS, read receipts, and Supabase Realtime updates.
