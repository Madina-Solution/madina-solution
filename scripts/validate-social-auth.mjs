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
for (const marker of ["GoogleAuthProvider", "GithubAuthProvider", 'providerName: "google" | "github"', "/api/auth/firebase"]) {
  if (!client.includes(marker)) errors.push(`firebase-client.ts: missing ${marker}`);
}
const server = fs.readFileSync(path.join(root, "src/app/api/auth/firebase/route.ts"), "utf8");
const verifier = fs.readFileSync(path.join(root, "src/lib/auth/firebase-server.ts"), "utf8");
if (!server.includes('body?.provider === "github"')) errors.push("firebase auth route: GitHub provider is not accepted");
if (!verifier.includes('provider !== "github.com"') || !verifier.includes("payload.email_verified !== true")) {
  errors.push("firebase-server.ts: verified GitHub provider and verified email checks are missing");
}
for (const marker of ["verifyFirebaseIdToken", "firebaseUid", "createSession", "identity.provider !== expectedProvider"]) {
  if (!server.includes(marker)) errors.push(`firebase auth route: missing ${marker}`);
}
if (errors.length) {
  console.error("Social auth validation failed:");
  errors.forEach((e) => console.error(`- ${e}`));
  process.exit(1);
}
console.log("Social auth validation passed: Google/GitHub client providers, verified Firebase identity and server session bridge are present.");
