import { getApps, initializeApp } from "firebase/app";
import {
  GithubAuthProvider,
  GoogleAuthProvider,
  getAuth,
  signInWithPopup,
} from "firebase/auth";

const projectId = process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID;
const config = {
  apiKey: process.env.NEXT_PUBLIC_FIREBASE_API_KEY,
  authDomain: process.env.NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN || (projectId ? `${projectId}.firebaseapp.com` : undefined),
  projectId: process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID,
  storageBucket: process.env.NEXT_PUBLIC_FIREBASE_STORAGE_BUCKET,
  messagingSenderId: process.env.NEXT_PUBLIC_FIREBASE_MESSAGING_SENDER_ID,
  appId: process.env.NEXT_PUBLIC_FIREBASE_APP_ID,
};

function getFirebaseAuth() {
  const missing = [
    ["NEXT_PUBLIC_FIREBASE_API_KEY", config.apiKey],
    ["NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN", config.authDomain],
    ["NEXT_PUBLIC_FIREBASE_PROJECT_ID", config.projectId],
    ["NEXT_PUBLIC_FIREBASE_APP_ID", config.appId],
  ].filter(([, value]) => !value).map(([key]) => key);
  if (missing.length > 0) {
    throw new Error(`Firebase Authentication belum dikonfigurasi: ${missing.join(", ")}`);
  }

  const app = getApps()[0] ?? initializeApp(config);
  return getAuth(app);
}

export async function signInWithSocialProvider(providerName: "google" | "github") {
  const auth = getFirebaseAuth();
  const provider = providerName === "google" ? new GoogleAuthProvider() : new GithubAuthProvider();

  if (providerName === "google") {
    provider.setCustomParameters({ prompt: "select_account" });
  } else {
    provider.addScope("user:email");
  }

  const result = await signInWithPopup(auth, provider);
  const idToken = await result.user.getIdToken(true);
  const oauthCredential = providerName === "google"
    ? GoogleAuthProvider.credentialFromResult(result)
    : GithubAuthProvider.credentialFromResult(result);
  const providerAccessToken = oauthCredential?.accessToken;
  if (!providerAccessToken) {
    throw new Error("Token OAuth provider tidak tersedia. Silakan ulangi login.");
  }

  const response = await fetch("/api/auth/firebase", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ idToken, provider: providerName, providerAccessToken }),
  });

  const data = await response.json();
  if (!response.ok || !data.success) {
    throw new Error(data.error?.message || "Login sosial gagal");
  }

  return data.user;
}
