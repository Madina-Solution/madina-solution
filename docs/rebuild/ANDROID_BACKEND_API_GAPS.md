# Android Backend Integration — Verified API Matrix

**Review snapshot:** branch `rebuild/phase-0-quality-gates`  
**Review date:** 2026-12-21  
**Purpose:** prevent the Android application from implementing flows that the backend does not yet support safely.

This is a source-code review of the current rebuild branch. It is not a live API contract test against a deployed environment. Endpoints below are derived from the route handlers and session implementation in this repository.

## 1. Existing customer-facing API surface

| Capability | Current endpoint | Current behavior | Android readiness |
|---|---|---|---|
| Public catalogue | `GET /api/v1/catalog` | Read-only product/service list, query, kind, page and page size | Used by current Android MVP |
| Catalogue detail | `GET /api/v1/catalog/{kind}/{slug}` | Read-only product/service detail | Used by current Android MVP |
| Login | `POST /api/auth/login` | Email/password; creates `madina_session` cookie | Backend exists; native cookie persistence missing |
| Registration | `POST /api/auth/register` | Creates customer and session cookie | Backend exists; native cookie persistence missing |
| Current identity | `GET /api/auth/me` | Reads current session cookie; returns user or null | Backend exists; native cookie persistence missing |
| Logout | `POST /api/auth/logout` | Deletes browser session cookie | Backend exists; native cookie persistence missing |
| Social auth exchange | `POST /api/auth/firebase` | Verifies Firebase ID token and signed provider identity; also verifies Google email through OIDC UserInfo or GitHub email through `/user/emails`; creates session cookie | Web UI/client and server route now target Google + GitHub; Firebase Console provider credentials and real sign-in smoke tests remain unverified |
| Customer profile | `GET/PATCH /api/account/profile` | Session-scoped profile read/update | Existing; cookie auth required |
| Customer addresses | `GET/POST /api/account/addresses` | Session-scoped list/create | Existing; cookie auth required |
| Address update/delete | `PATCH/DELETE /api/account/addresses/{id}` | Owner-scoped update/delete | PATCH field whitelist has now been added and is CI-guarded |
| Customer order list | `GET /api/account/orders` | Session-scoped order list and summary items | Existing; cookie auth required |
| Customer order detail | `GET /api/account/orders/{id}` | Owner check, items, status history, revisions, and eligible downloadable files | Existing; cookie auth required |
| Order creation | `POST /api/orders` | Server calculates product/service prices and creates order/payment/items atomically; requires `Idempotency-Key`, stores hashed key/scope/payload and replay response | Idempotency and coupon reservation are implemented on this branch; native Retrofit contract exists, UI and deployed smoke test remain pending |
| Payment information/initiation | `GET/POST /api/orders/{id}/payment` | Reads customer payment rows or starts a payment through PaymentService; verifies order ownership | Backend exists; cookie auth required |
| Manual payment proof | `PATCH /api/orders/{id}/payment-proof` | Attaches a previously uploaded customer-owned proof URL | Backend exists; account upload required |
| Public checkout options | `GET /api/v1/checkout/options` | Read-only list of active payment and shipping methods; rate limited; shipping costs are decimal strings | Added on this branch; needs current-head CI and deployed smoke verification |
| Public navigation | `GET /api/navigation` | Public navigation data | Optional for Android; native app may use a smaller native navigation model |

## 2. Verified integration blockers

### A. Native session handling is not implemented

The backend `createSession()` signs a seven-day HS256 JWT and sets it as the HttpOnly `madina_session` cookie. The current Android OkHttp client is created without an explicit `CookieJar`, so it uses the default no-cookie behavior. Login/register/Firebase exchange may succeed at HTTP level, but the Android client will not automatically retain the returned session cookie for subsequent account and checkout requests.

**Required decision before account implementation:**

Preferred long-term design is a dedicated mobile session contract:
- Short-lived access token, explicit audience and issuer, customer-only scope, and a clear expiry.
- Opaque refresh token stored hashed on the server, tied to a device/session record, rotated on use, and revocable on logout or account security events.
- Rate-limited refresh and login endpoints; no long-lived access token in logs or crash reports.
- Android stores refresh credentials using Android Keystore-backed encrypted storage; access tokens remain in memory where practical.
- Backend authorization accepts mobile bearer access tokens without weakening existing web cookie checks.

A transitional alternative is a persistent encrypted OkHttp CookieJar that stores only the allow-listed `madina_session` cookie. This reuses the current seven-day stateless session and offers weaker revocation semantics. Do not implement a plain-text SharedPreferences cookie store.

Do not add checkout or customer account UI until one of these session strategies is implemented and verified through process death, app relaunch, expiry and logout tests.

### B. Google/GitHub social auth is implemented in source; provider configuration still needs verification

The current web social-auth UI and Firebase exchange now target Google and GitHub. The Firebase client uses `GoogleAuthProvider` and `GithubAuthProvider`; GitHub requests `user:email` and sends the short-lived OAuth access token to the server for one-time verification. The server verifies the Firebase ID token signature, issuer, audience, authentication time and signed `firebase.sign_in_provider` claim. It then calls Google OIDC UserInfo or GitHub `/user` + `/user/emails`, checks a verified email, and matches the provider account ID against Firebase's signed `firebase.identities` claim. A client-supplied provider label alone is not trusted. Provider access tokens are not stored.

Operational configuration is not verified by source changes:
- Enable GitHub as a Firebase Authentication provider and configure its OAuth Client ID/Secret.
- Copy the exact callback URL shown by Firebase Console into the GitHub OAuth App. Do not guess the callback URL.
- Confirm the GitHub OAuth App grants `user:email`; the backend verifies a primary/verified or otherwise matching verified email directly with GitHub's Emails API.
- The Firebase `email_verified` claim is not required for GitHub because Firebase treats GitHub as an untrusted email provider; the server performs its own GitHub email verification.
- Confirm the Firebase authorized domains and Vercel environment variables.
- Run real Google and GitHub sign-in tests against a non-production environment.

Before native social sign-in:
- Implement a native-compatible session contract (the current exchange sets a web HttpOnly cookie).
- Test account-link conflict, revoked provider, changed email, unverified email and provider-unavailable cases.
- Link identities only after the user proves control of the existing account.

Android should not advertise native social sign-in until its session lifecycle and provider redirect/deep-link flow have been implemented and verified.

### C. Checkout discovery endpoints are missing

The admin list routes remain restricted:
- `GET /api/admin/payment-methods` requires `settings.read`.
- `GET /api/admin/shipping-methods` requires `settings.read`.

A separate public `GET /api/v1/checkout/options` endpoint has now been added on this branch. It returns only active payment/shipping methods, whitelists customer-facing fields, applies a rate limit and serializes shipping cost as a decimal string. Android now has a Retrofit `CheckoutApi`, DTOs and serialization tests for this response. The endpoint still requires current-head CI and a deployed smoke test before native checkout can rely on it. Bank account name/number/instructions are returned only because these fields are configured as customer-facing transfer instructions. Provider secrets, disabled methods and internal reconciliation fields are not selected.

### D. Cart and coupon contracts need correction

- `POST /api/cart/validate` still accepts product IDs only. It does not accept service IDs, although `POST /api/orders` supports both products and services.
- `POST /api/cart/coupon` receives a client-supplied subtotal. Its response is a UI estimate, never an authoritative discount.
- The order handler now independently enforces coupon active state, start/end dates, minimum purchase and usage limit. It locks the coupon row and increments usage inside the same transaction as order creation, so an order rollback also rolls back coupon consumption.
- Static commerce contracts were extended to guard the transaction lock, server-side validity checks and public checkout options.

**Still required before production checkout:** a shared server-side cart/quote calculator that supports both products and services, and order idempotency for safe mobile retries.

### E. Order idempotency is implemented; native retry lifecycle remains to be wired

`POST /api/orders` now requires a bounded `Idempotency-Key`. The server stores only SHA-256/HMAC hashes for the key, request and owner scope, plus the first response, on the order row. The transaction first takes a PostgreSQL advisory lock derived from the key hash, then checks for a committed order before validating/reserving a coupon. The unique index remains the final guard. Creation of the order, payment, items, status history and replay response is one database transaction. An exact retry replays the original response. Reusing the same key with another owner or payload returns HTTP 409.

The web checkout generates a UUID, keeps it through ambiguous network/5xx failures in `sessionStorage`, sends it on every retry and clears it after a definitive response. The Android `OrdersApi` now accepts this header, exposes a UUID key generator, DTOs and serialisation tests.

**Still required before native checkout:** the Android ViewModel/use case must create one key per checkout attempt, retain it across app/process/network retries and clear it only after a definitive response. Add authenticated integration tests for concurrent duplicate requests with a single-use coupon, exact replay and key/payload mismatch.

### F. Money values are being moved to decimal-string contracts

The public checkout-options endpoint returns shipping costs as decimal strings. `POST /api/orders` now returns order total and shipping cost as decimal strings; Android order DTOs keep those values as strings. The web UI converts only the displayed total to a JavaScript number.

Some legacy account/order and finance endpoints still return JavaScript `Number`. Do not use those values for authoritative payment arithmetic in Android. Before full native finance/order detail work, standardize remaining money endpoints on decimal strings (or integer rupiah minor units if the business formally adopts that invariant). The server remains the pricing authority.

## 3. Recommended implementation order

1. **Session contract:** decide cookie-jar transition vs mobile access/refresh tokens; implement the server contract and Android secure storage; verify relaunch, expiry and logout.
2. **Identity provider alignment:** verify Firebase Console GitHub configuration and web sign-in; then implement native Google/GitHub redirect and session lifecycle for Android.
3. **Public checkout options:** verify the new Retrofit contract through CI and the endpoint through deployed smoke tests; then build the customer UI.
4. **Server cart/quote:** unify products and services, options, coupons and amount representation.
5. **Order idempotency:** wire the native retry lifecycle and verify concurrent request/replay behavior in isolated staging.
6. **Android account:** profile, addresses, order list and order detail.
7. **Android checkout:** cart, quote, shipping, payment handoff and payment status.
8. **Notifications and post-order:** order timeline, revisions, approved downloads and push notifications after their server contracts are verified.

## 4. Security and test requirements

- Every account/order/file endpoint must check session identity and resource ownership server-side.
- Never trust a client-supplied user ID, role, product price, service price, shipping cost, discount, payment status or order status.
- Upload references must belong to the current customer and permitted purpose.
- Payment secrets and webhook credentials remain server-side.
- Add contract tests for 401/403/404, expired sessions, revoked sessions, repeated request, mismatched idempotency payload, invalid option IDs, disabled methods, expired coupons, usage exhaustion and price changes between quote and order submission.
- Use isolated staging only for authenticated end-to-end tests. No production credentials in PR CI.

## 5. Release boundary

Passing current Android CI verifies the catalogue MVP build, tests and lint; it does not mean the account/checkout features are complete. The app remains a public catalogue/contact MVP until the above gates are implemented and tested. Do not promote this build as a full e-commerce Android app or publish it to Google Play as a completed shopping application.
