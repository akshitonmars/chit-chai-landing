# Chit Chai — TALK

Official landing website and Capacitor Android hybrid application for **Chit Chai**, an upcoming native mobile messaging and community platform — *the GitHub of Social Groups*.

Chit Chai combines private 1-on-1 messaging with location-aware public communities called **Stalls**. Growing groups can branch into focused **Sub-Stalls** so local chapters, specialized threads, and marketplaces thrive without drowning out everyday conversations.

---

## Tech Stack

- **Web Frontend:** React 18 (JavaScript), Vite 6, Tailwind CSS 3, Framer Motion, Lucide React
- **Waitlist Backend:** Supabase (`@supabase/supabase-js`)
- **Hybrid Mobile Runtime:** Capacitor 9 (`@capacitor/core`, `@capacitor/android`, and official `@capacitor/*` plugins)
- **CI/CD & Hosting:** Vercel (`https://chitchai.vercel.app`) & GitHub Actions Android APK Releases

---

## Project Structure

```text
chit-chai-landing/
├── .github/workflows/
│   └── android-apk.yml          # Builds Debug & Release APKs and publishes GitHub Releases
├── android/                     # Native Android project generated with Capacitor
├── public/
│   ├── favicon.svg
│   └── og-image.svg
├── src/
│   ├── components/
│   │   ├── ChitChaiLogo.jsx
│   │   ├── ConceptSection.jsx
│   │   ├── DiscoverSection.jsx
│   │   ├── EarlyAccessSection.jsx
│   │   ├── Footer.jsx
│   │   ├── HeroSection.jsx
│   │   ├── Navbar.jsx
│   │   ├── NotFoundView.jsx
│   │   ├── PrivacySection.jsx
│   │   ├── ProblemSection.jsx
│   │   └── ProductMockup.jsx
│   ├── data/
│   │   └── landingData.js
│   ├── lib/
│   │   ├── capacitor.js         # Native StatusBar, SplashScreen, Back button, Network, Haptics
│   │   └── supabase.js          # Supabase waitlist client
│   ├── App.jsx
│   ├── index.css
│   └── main.jsx
├── capacitor.config.json        # Configured for https://chitchai.vercel.app
├── index.html
├── tailwind.config.js
├── vercel.json
└── vite.config.js
```

---

## Local Development

```bash
# Install dependencies
npm install

# Start the development server
npm run dev

# Build for production (outputs to dist/)
npm run build

# Lint source files
npm run lint

# Build web bundle and sync Android Capacitor project
npm run cap:sync
```

---

## Android Hybrid App (Capacitor)

- **App ID:** `com.chitchai.app`
- **Live Server URL:** Configured in `capacitor.config.json` (`server.url: "https://chitchai.vercel.app"`).
- **Plugins Included:** 32 official `@capacitor/*` plugins (including 31 Android native plugin modules synced via Capacitor: `action-sheet`, `app`, `app-launcher`, `background-runner`, `barcode-scanner`, `browser`, `camera`, `clipboard`, `device`, `dialog`, `file-transfer`, `file-viewer`, `filesystem`, `geolocation`, `google-maps`, `haptics`, `inappbrowser`, `keyboard`, `live-updates`, `local-notifications`, `motion`, `network`, `preferences`, `privacy-screen`, `push-notifications`, `screen-orientation`, `screen-reader`, `share`, `splash-screen`, `status-bar`, `text-zoom`, `toast`).

---

## GitHub Actions APK Releases

`.github/workflows/android-apk.yml` runs on pushes to `main`, `v*` tags, pull requests, and manual workflow dispatches:

1. Lints and builds the Vite web bundle (`npm run lint && npm run build`).
2. Syncs the Android Capacitor project (`npx cap sync android`).
3. Builds both **Debug** and **Release** APKs (`./gradlew assembleDebug assembleRelease`).
4. Uploads workflow artifacts and attaches `.apk` binaries to **GitHub Releases**.

### Optional Signing Secrets

For consistent Play Store / release upgrades signed with your own keystore, add these GitHub repository secrets:

- `ANDROID_KEYSTORE_BASE64` — Base64-encoded `.jks` keystore file
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

When unset, CI generates a transient signing keystore so release APKs remain cleanly signed for testing.
