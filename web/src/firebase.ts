import { initializeApp } from "firebase/app";
import { getAuth, GoogleAuthProvider } from "firebase/auth";
import { getFirestore } from "firebase/firestore";
import { initializeAppCheck, ReCaptchaV3Provider } from "firebase/app-check";
import { getAI, GoogleAIBackend, getGenerativeModel } from "firebase/ai";

const required = [
  "VITE_FIREBASE_API_KEY",
  "VITE_FIREBASE_AUTH_DOMAIN",
  "VITE_FIREBASE_PROJECT_ID",
  "VITE_FIREBASE_APP_ID",
] as const;

const missing = required.filter((key) => !import.meta.env[key]);
export const firebaseConfigured = missing.length === 0;

const config = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY,
  authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN,
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID,
  storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET,
  messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID,
  appId: import.meta.env.VITE_FIREBASE_APP_ID,
};

export const firebaseApp = firebaseConfigured ? initializeApp(config) : null;
export const auth = firebaseApp ? getAuth(firebaseApp) : null;
export const googleProvider = new GoogleAuthProvider();
export const db =
  firebaseApp && import.meta.env.VITE_FIREBASE_DATABASE_ID
    ? getFirestore(firebaseApp, import.meta.env.VITE_FIREBASE_DATABASE_ID)
    : firebaseApp
      ? getFirestore(firebaseApp)
      : null;

let appCheckReady = false;
if (firebaseApp && import.meta.env.VITE_FIREBASE_APPCHECK_SITE_KEY) {
  try {
    initializeAppCheck(firebaseApp, {
      provider: new ReCaptchaV3Provider(import.meta.env.VITE_FIREBASE_APPCHECK_SITE_KEY),
      isTokenAutoRefreshEnabled: true,
    });
    appCheckReady = true;
  } catch (error) {
    console.error("Firebase App Check initialization failed:", error);
  }
}
export { appCheckReady };

export const aiModel =
  firebaseApp && appCheckReady
    ? getGenerativeModel(getAI(firebaseApp, { backend: new GoogleAIBackend() }), {
        model: "gemini-4-hydrogen",
        systemInstruction:
          "You are ARISEN, a patient and encouraging AI learning tutor. Explain concepts clearly, adapt to the learner's level, use examples, and never invent facts. If uncertain, say so.",
      })
    : null;