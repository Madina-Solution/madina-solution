# Android security review — initial increment

Date: 2026-12-16. This is a source-level review, not a penetration test, production audit, or Play security approval.

## Implemented controls

- Android app has only the Internet permission, disallows cleartext traffic and disables Android backup.
- Network base URL defaults to HTTPS; OkHttp uses platform certificate validation, finite timeouts and no permissive trust manager.
- Catalog is public and read-only; server query restricts to active catalog rows and bounded input/page size. Errors do not return SQL/database details.
- Android source contains no Neon connection string, private payment credential, session signing secret or Firebase service account.
- Checkout/payment/customer flows are not represented as complete, avoiding false local success states.
- Release signing configuration reads only environment-supplied secrets; release workflow stops if any are absent, verifies signature and records artifact checksums.
- CI workflows use least-privilege `contents: read` except release, which needs `contents: write` for GitHub Release creation. Release workflow runs in protected `google-play-release` environment.

## Open risks / owner actions

- Current website session contract is cookie-based HS256 JWT for seven days. No mobile token rotation/revocation contract is present. Do not persist session cookies in app preferences, log tokens, or put a signing key in Android. Mobile authentication remains blocked pending backend contract and security tests.
- App link association cannot be secured until package ID and Play App Signing fingerprint are final. No Android verified App Link intent filter is added yet.
- The mobile catalog route should receive endpoint integration tests, rate-limit review and query performance review before large-scale traffic. It is read-only and public; CDN caching is five minutes maximum stale window.
- Dependency versions require vulnerability review/regular updates. Weekly workflow resolves the Gradle graph, runs Android lint and CodeQL for Java/Kotlin; PRs also run GitHub dependency review. Web npm audit is included. The lightweight credential-pattern scan is not a substitute for GitHub secret scanning or third-party mobile penetration testing.
- No Firebase Android config, FCM device-registration endpoint, analytics consent, account deletion flow or production privacy/data-safety assessment has been completed.
- Website auth/payment/session security needs environment-backed production verification; this Android change did not run against production or access secrets.

## Release blocking criteria

Before any production release, run a signed build in GitHub, test against staging/prod-like backend, audit dependencies, review privacy/data collection and permissions, perform auth/IDOR/expiry/deep-link/upload/payment tests, verify APK/AAB signatures and App Links, and obtain owner/Play Console approval.
