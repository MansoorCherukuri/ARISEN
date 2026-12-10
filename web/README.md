# ARISEN Web

A browser-based ARISEN companion built separately from the existing Android application. This keeps the Android Gradle project and APK workflow unchanged.

## Stack

- React + TypeScript + Vite
- Firebase Authentication (email/password and Google popup)
- Cloud Firestore (uses the existing named ARISEN database)
- Firebase AI Logic (Gemini Developer API)
- Firebase App Check (reCAPTCHA v3)

## Local setup

1. In the existing Firebase project, register a **Web app** named `ARISEN Web`.
2. Copy `.env.example` to `.env` and fill in the Web app config values.
3. In Firebase Authentication, enable Email/Password and Google providers. Add `localhost` and the deployed Vercel domain to Authorized domains.
4. Keep the Firestore database ID set to the existing ARISEN database ID in `.env`. Do not create a new default database unless intended.
5. In Firebase AI Logic, enable the Gemini Developer API provider. Configure a Web App Check reCAPTCHA v3 site key and keep App Check enforcement enabled for production.
6. Install and run:

```bash
npm install
npm run dev
```

## Build

```bash
npm run build
```

The production output is `dist/`.

## Vercel

Import the GitHub repository, select the `web-demo` branch, set **Root Directory** to `web`, Framework Preset to **Vite**, Build Command to `npm run build`, and Output Directory to `dist`. Add all `VITE_*` variables from `.env.example` in Vercel Project Settings before deploying.

## Notes

- The Android app is native Kotlin/Jetpack Compose; it cannot be deployed directly as a website. This is a separate browser frontend.
- The first web release includes account sign-in, a learner dashboard, starter lessons with Firestore progress tracking, and a Gemini-powered tutor.
- Android-only features and the complete native academic catalog are not automatically ported by this initial web frontend.
- Never put service-account credentials or private server keys in Vite environment variables. `VITE_*` values are exposed to the browser.
