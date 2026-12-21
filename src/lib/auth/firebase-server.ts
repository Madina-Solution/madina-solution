import { decodeProtectedHeader, jwtVerify, createRemoteJWKSet } from "jose";

const GOOGLE_JWKS = createRemoteJWKSet(
  new URL("https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com")
);

export type SocialProvider = "google" | "github";

export type FirebaseIdentity = {
  uid: string;
  email: string;
  name: string;
  picture: string | null;
  provider: "google.com" | "github.com";
};

type ProviderProfile = {
  id: string;
  email: string;
  name: string;
  picture: string | null;
  verifiedEmails: string[];
};

async function fetchProviderJson<T>(url: string, accessToken: string, provider: SocialProvider): Promise<T> {
  const headers: Record<string, string> = {
    Authorization: `Bearer ${accessToken}`,
    Accept: provider === "github" ? "application/vnd.github+json" : "application/json",
  };
  if (provider === "github") headers["X-GitHub-Api-Version"] = "2022-11-28";

  const response = await fetch(url, {
    method: "GET",
    headers,
    cache: "no-store",
    signal: AbortSignal.timeout(5_000),
  });
  if (!response.ok) {
    // Never include provider tokens or raw provider response bodies in errors.
    throw new Error(`${provider} account verification failed (${response.status})`);
  }
  return response.json() as Promise<T>;
}

async function verifyProviderAccessToken(provider: SocialProvider, accessToken: string): Promise<ProviderProfile> {
  if (!accessToken || accessToken.length > 8_192) {
    throw new Error("Provider access token is missing or invalid");
  }

  if (provider === "google") {
    const profile = await fetchProviderJson<{
      sub?: unknown;
      email?: unknown;
      email_verified?: unknown;
      name?: unknown;
      picture?: unknown;
    }>("https://openidconnect.googleapis.com/v1/userinfo", accessToken, provider);

    if (
      typeof profile.sub !== "string" ||
      typeof profile.email !== "string" ||
      profile.email_verified !== true
    ) {
      throw new Error("Google account email is not verified");
    }

    return {
      id: profile.sub,
      email: profile.email.toLowerCase(),
      name: typeof profile.name === "string" && profile.name.trim() ? profile.name : profile.email.split("@")[0],
      picture: typeof profile.picture === "string" ? profile.picture : null,
      verifiedEmails: [profile.email.toLowerCase()],
    };
  }

  const [profile, emails] = await Promise.all([
    fetchProviderJson<{
      id?: unknown;
      login?: unknown;
      name?: unknown;
      avatar_url?: unknown;
    }>("https://api.github.com/user", accessToken, provider),
    fetchProviderJson<Array<{
      email?: unknown;
      primary?: unknown;
      verified?: unknown;
    }>>("https://api.github.com/user/emails", accessToken, provider),
  ]);

  if (typeof profile.id !== "number" || !Array.isArray(emails)) {
    throw new Error("GitHub account could not be verified");
  }

  const verifiedEmails = emails
    .filter((entry) => entry.verified === true && typeof entry.email === "string")
    .map((entry) => (entry.email as string).toLowerCase());

  const primaryVerified = emails.find(
    (entry) => entry.primary === true && entry.verified === true && typeof entry.email === "string",
  );
  const selectedEmail = typeof primaryVerified?.email === "string"
    ? primaryVerified.email.toLowerCase()
    : verifiedEmails[0];

  if (!selectedEmail) {
    throw new Error("GitHub account has no verified email address");
  }

  return {
    id: String(profile.id),
    email: selectedEmail,
    name: typeof profile.name === "string" && profile.name.trim()
      ? profile.name
      : typeof profile.login === "string" ? profile.login : selectedEmail.split("@")[0],
    picture: typeof profile.avatar_url === "string" ? profile.avatar_url : null,
    verifiedEmails,
  };
}

export async function verifyFirebaseIdToken(
  idToken: string,
  provider: SocialProvider,
  providerAccessToken: string,
): Promise<FirebaseIdentity> {
  const projectId = process.env.FIREBASE_PROJECT_ID || process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID;
  if (!projectId) throw new Error("Firebase project ID belum dikonfigurasi");

  const header = decodeProtectedHeader(idToken);
  if (header.alg !== "RS256") throw new Error("Firebase token algorithm tidak valid");

  const { payload } = await jwtVerify(idToken, GOOGLE_JWKS, {
    algorithms: ["RS256"],
    issuer: `https://securetoken.google.com/${projectId}`,
    audience: projectId,
  });

  if (!payload.sub || typeof payload.sub !== "string") throw new Error("Firebase UID tidak valid");
  const authTime = typeof payload.auth_time === "number" ? payload.auth_time : 0;
  if (!authTime) throw new Error("Firebase auth_time tidak valid");

  const firebaseClaims = payload.firebase as {
    sign_in_provider?: unknown;
    identities?: Record<string, unknown>;
  } | undefined;
  const expectedProvider = provider === "google" ? "google.com" : "github.com";
  if (firebaseClaims?.sign_in_provider !== expectedProvider) {
    throw new Error("Firebase provider tidak sesuai");
  }

  const providerProfile = await verifyProviderAccessToken(provider, providerAccessToken);
  const identityIds = firebaseClaims.identities?.[expectedProvider];
  if (!Array.isArray(identityIds) || !identityIds.map(String).includes(providerProfile.id)) {
    throw new Error("Firebase and identity-provider account IDs do not match");
  }

  const tokenEmail = typeof payload.email === "string" ? payload.email.toLowerCase() : "";
  if (provider === "google" && tokenEmail !== providerProfile.email) {
    throw new Error("Google token email does not match the verified provider profile");
  }
  const verifiedEmail = provider === "github" && tokenEmail && providerProfile.verifiedEmails.includes(tokenEmail)
    ? tokenEmail
    : providerProfile.email;

  return {
    uid: payload.sub,
    email: verifiedEmail,
    name: providerProfile.name,
    picture: providerProfile.picture,
    provider: expectedProvider,
  };
}
