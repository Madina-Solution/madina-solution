# Android Backend Integration — Verified API Matrix

**Review snapshot:** branch `rebuild/phase-0-quality-gates`, commit `cd6c3fee89de6ae6851f73275d3b489c4b91dd5a`  
**Review date:** 2026-12-23  
**Purpose:** prevent the Android application from implementing flows that the backend does not yet support safely.

This is a source-code review of the current rebuild branch. It is not a live API contract test against a deployed environment. Endpoints below are derived from the route handlers and session implementation in this repository.

## 1. Existing customer-facing API surface

| Capability | Current endpoint | Current behavior | Android readiness |
|---|---|---|---|
| Public catalogue | `GET /api/v1/catalog` | Read-only product/service list, query, kind, page and page size | Used by current Android MVP |
| Catalogue detail | `GET /api/v1/catalog/{kind}/{slug}` | Read-only product/service detail | Used by current Android MVP |
| Login | `POST /api/auth/login` | Email/password; creates `madina_session` cookie | Android `AuthApi` and encrypted persistent OkHttp CookieJar are now present; login UI/repository not yet built |
| Registration | `POST /api/auth/register` | Creates customer and session cookie | Android `AuthApi` and encrypted persistent OkHttp CookieJar are now present; registration UI not yet built |
| Current identity | `GET /api/auth/me` | Reads current session cookie; returns user or null | Android `AuthApi` contract is present; account-state repository/ViewModel remains to be implemented |
| Logout | `POST /api/auth/logout` | Expires `madina_session` cookie | Android `AuthApi` and CookieJar expiry handling are present; logout UI remains to be built |
| Social auth exchange | `POST /api/auth/firebase` | Verifies Firebase ID token and signed provider identity; also verifies Google email through OIDC UserInfo or GitHub email through `/user/emails`; creates session cookie | Web UI/client and server route now target Google + GitHub; Firebase Console provider credentials and real sign-in smoke tests remain unverified |
| Customer profile | `GET/PATCH /api/account/profile` | Session-scoped profile read/update | Existing; cookie auth required |
| Customer addresses | `GET/POST /api/account/addresses` | Session-scoped list/create | Existing; cookie auth required |
| Address update/delete | `PATCH/DELETE /api/account/addresses/{id}` | Owner-scoped update/delete | PATCH field whitelist has now been added and is CI-guarded |
| Customer order list | `GET /api/account/orders` | Session-scoped order list and summary items | Existing; cookie auth required |
| Customer order detail | `GET /api/account/orders/{id}` | Owner check, items, status history, revisions, and eligible downloadable files | Existing; cookie auth required |
| Order creation | `POST /api/orders` | Server calculates product/service prices and creates order/payment/items atomically; requires `Idempotency-Key`, stores hashed key/scope/payload and replay response | Android form submits bank-transfer orders; exact request and key are encrypted locally and replayed after ambiguous network/process failures; deployed smoke test remains pending |
| Payment information/initiation | `GET/POST /api/orders/{id}/payment` | Reads customer payment rows or starts a payment through PaymentService; verifies order ownership | Backend exists; Android currently uses manual bank-transfer instructions returned from `POST /api/orders`; automatic gateway initiation remains disabled in the native app until mobile-safe payment idempotency is available |
| Manual payment proof | `PATCH /api/orders/{id}/payment-proof` | Attaches a previously uploaded customer-owned proof URL | Backend exists; native multipart upload and proof-submission UI are not implemented |
| Public checkout options | `GET /api/v1/checkout/options` | Read-only list of active payment and shipping methods; rate limited; shipping costs are decimal strings | Android `CheckoutApi` and cart shipping choices are connected; deployed smoke verification remains |
| Checkout quote | `POST /api/v1/checkout/quote` | Shared product/service resolver; server-authoritative options, tier pricing, file ownership, coupon preview and shipping; decimal-string totals; no reservation/price lock | Added on this branch; Android cart refreshes quote on item/shipping/coupon changes; current-head CI and deployed smoke verification remain |
| Public navigation | `GET /api/navigation` | Public navigation data | Optional for Android; native app may use a smaller native navigation model |

## 2. Verified integration blockers

### A. Android session transport is implemented as a transitional encrypted cookie jar

The backend `createSession()` signs a seven-day HS256 JWT and sets it as the HttpOnly `madina_session` cookie. Android now has:
- `AuthApi` for email/password login, registration, `/api/auth/me` and logout.
- A custom OkHttp `CookieJar` that accepts only `madina_session` from the configured HTTPS API origin.
- AES-GCM encryption with a non-exportable Android Keystore key; the ciphertext is stored in private app preferences. Invalidated/corrupt keys clear the stored cookie and require re-login.
- OkHttp registration through the Hilt network module.

This means the Android HTTP client can retain the web session cookie across app restarts, but the UI, repository, ViewModel and process-death/device tests are not yet implemented. The session expires after seven days and there is no refresh endpoint or server-side revocation record. Client logout removes the cookie, but a copied JWT would remain cryptographically valid until expiry. Treat this as a bridge to native accounts, not the final mobile identity architecture.

**Long-term hardening remains:**
- Add opaque per-device sessions and hashed, rotating refresh tokens with server-side revocation.
- Add a native access-token audience/scope contract without weakening existing web cookie checks.
- Test key invalidation, corrupt preference recovery, app reinstall, process death, relaunch, expiry, logout and replay behavior.
- Never put session values in plain SharedPreferences, logs, analytics, crash reports or backups.

The basic email/password account sheet now uses this cookie bridge. Device-level lifecycle tests for process death, expiry, app reinstall, key invalidation and logout remain mandatory before declaring production authentication ready.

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

### Android cart and quote integration

Android now stores cart drafts in an AES-GCM encrypted blob using a distinct Android Keystore key. It restores cart lines, supports product/service configuration and quantity changes, selects pickup or active shipping methods, applies a coupon code and refreshes the server quote. Prices shown in the cart come from `POST /api/v1/checkout/quote`; client-side amounts are not trusted.

Limitations remaining:
- Required file-upload options are blocked in the native configurator because native multipart upload is not implemented. Customers must use the website for those file inputs.
- Native order submission currently supports active bank-transfer methods only. Gateway selection is deliberately disabled until the payment-initiation flow has mobile-safe idempotency and redirect/return handling.
- The order-success UI displays the bank account and instructions returned by the server, but it does not claim payment is confirmed. Native proof-of-payment upload/submission is not implemented.
- The quote is not a reservation or price lock; `POST /api/orders` recalculates again.
- The Android app persists both the `Idempotency-Key` and exact `CreateOrderRequest` encrypted with Android Keystore before network I/O. On ambiguous failure/process restart, it restores the exact payload, locks edits and resubmits with the same key. It clears the attempt only on a definitive 4xx or successful order response.
- Authenticated integration tests are still required for concurrent same-key requests with a single-use coupon, exact replay, payload mismatch, and a response lost after server commit.

### D. Cart and coupon contracts need correction

- `POST /api/cart/validate` still accepts product IDs only. It does not accept service IDs, although `POST /api/orders` supports both products and services.
- `POST /api/cart/coupon` receives a client-supplied subtotal. Its response is a UI estimate, never an authoritative discount.
- The order handler now independently enforces coupon active state, start/end dates, minimum purchase and usage limit. It locks the coupon row and increments usage inside the same transaction as order creation, so an order rollback also rolls back coupon consumption.
- Static commerce contracts were extended to guard the transaction lock, server-side validity checks and public checkout options.

**Still required before production checkout:** a shared server-side cart/quote calculator that supports both products and services, and order idempotency for safe mobile retries.

### E. Order idempotency is implemented in the backend and wired into native checkout

`POST /api/orders` requires a bounded `Idempotency-Key`. The server stores only SHA-256/HMAC hashes for the key, request and owner scope, plus the first response, on the order row. The transaction takes a PostgreSQL advisory lock derived from the key hash, then checks for a committed order before validating/reserving a coupon. The unique index remains the final guard. Creation of the order, payment, items, status history and replay response is one database transaction. An exact retry replays the original response. Reusing the same key with another owner or payload returns HTTP 409.

The web checkout generates a UUID, keeps it through ambiguous network/5xx failures in `sessionStorage`, sends it on every retry and clears it after a definitive response. Android now:
- Creates a UUID key and stores it encrypted with Android Keystore.
- Stores the full `CreateOrderRequest` encrypted next to the key before network I/O.
- Reuses the exact saved request and key after a timeout, 5xx, lost response or process restart.
- Restores contact/address/order details, locks checkout edits while pending, and offers “Kirim ulang pesanan yang sama”.
- Clears the attempt only after a definitive 4xx or successful order response.

**Still required:** authenticated backend integration tests for concurrent same-key requests with a single-use coupon, exact replay, key/payload mismatch, and a response lost after server commit. Device tests must verify process death while the request is in flight and encrypted Keystore recovery.

### F. Money values are being moved to decimal-string contracts

The public checkout-options endpoint returns shipping costs as decimal strings. `POST /api/orders` now returns order total and shipping cost as decimal strings; Android order DTOs keep those values as strings. The web UI converts only the displayed total to a JavaScript number.

Some legacy account/order and finance endpoints still return JavaScript `Number`. Do not use those values for authoritative payment arithmetic in Android. Before full native finance/order detail work, standardize remaining money endpoints on decimal strings (or integer rupiah minor units if the business formally adopts that invariant). The server remains the pricing authority.

## 3. Recommended implementation order

1. **Session contract:** decide cookie-jar transition vs mobile access/refresh tokens; implement the server contract and Android secure storage; verify relaunch, expiry and logout.
2. **Identity provider alignment:** verify Firebase Console GitHub configuration and web sign-in; then implement native Google/GitHub redirect and session lifecycle for Android.
3. **Public checkout options:** verify the Retrofit contract through CI and deployed smoke tests. The native UI now consumes these options for shipping and bank transfer.
4. **Server cart/quote:** unify products and services, options, coupons and amount representation.
5. **Order idempotency:** run authenticated integration tests for native exact retry and concurrent request replay in isolated, masked staging.
6. **Android account:** profile, addresses, order list and order detail.
7. **Android checkout:** finish native file/proof upload, gateway payment handoff, and order/payment status screens.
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
