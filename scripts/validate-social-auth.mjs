import fs from "node:fs";
import path from "node:path";

const root = process.cwd();
const required = [
  "src/lib/auth/firebase-client.ts",
  "src/lib/auth/firebase-server.ts",
  "src/app/api/auth/firebase/route.ts",
  "src/components/auth-social-buttons.tsx",
];
const errors = [];
for (const file of required) {
  if (!fs.existsSync(path.join(root, file))) errors.push(`${file}: missing`);
}
const login = fs.readFileSync(path.join(root, "src/app/(auth)/login/login-form.tsx"), "utf8");
if (!login.includes("SocialAuthButtons")) errors.push("login-form.tsx: missing SocialAuthButtons");
const client = fs.readFileSync(path.join(root, "src/lib/auth/firebase-client.ts"), "utf8");
for (const marker of [
  "GoogleAuthProvider",
  "GithubAuthProvider",
  'providerName: "google" | "github"',
  "credentialFromResult(result)",
  "providerAccessToken",
  "/api/auth/firebase",
]) {
  if (!client.includes(marker)) errors.push(`firebase-client.ts: missing ${marker}`);
}
const server = fs.readFileSync(path.join(root, "src/app/api/auth/firebase/route.ts"), "utf8");
const verifier = fs.readFileSync(path.join(root, "src/lib/auth/firebase-server.ts"), "utf8");
if (!server.includes('body?.provider === "github"')) errors.push("firebase auth route: GitHub provider is not accepted");
if (!server.includes("providerAccessToken") || !server.includes("verifyFirebaseIdToken(idToken, provider, providerAccessToken)")) {
  errors.push("firebase auth route: provider access token is not verified");
}
for (const marker of [
  'provider === "google" ? "google.com" : "github.com"',
  "https://api.github.com/user",
  "https://api.github.com/user/emails",
  "verified === true",
  "primary === true",
  "https://openidconnect.googleapis.com/v1/userinfo",
  "profile.email_verified !== true",
  "firebaseClaims.identities",
  "identityIds.map(String).includes(providerProfile.id)",
]) {
  if (!verifier.includes(marker)) errors.push(`firebase-server.ts: missing provider verification rule ${marker}`);
}
for (const marker of ["verifyFirebaseIdToken(idToken, provider, providerAccessToken)", "firebaseUid", "createSession", "identity.uid"]) {
  if (!server.includes(marker)) errors.push(`firebase auth route: missing ${marker}`);
}
if (errors.length) {
  console.error("Social auth validation failed:");
  errors.forEach((e) => console.error(`- ${e}`));
  process.exit(1);
}
console.log("Social auth validation passed: Google/GitHub OAuth tokens, provider email verification, Firebase identity matching and server session bridge are present.");
