# Madina Solution Android — Readiness and Delivery Plan

**Status:** Public catalogue MVP; not ready for a transactional production release  
**Repository:** `Madina-Solution/madina-solution`  
**Branch reviewed:** `rebuild/phase-0-quality-gates`  
**Source snapshot reviewed:** `dd2e3b844a3332f79335244b81a8cba83242115c`  
**Application ID:** `com.madinasolution.android`  
**Current Android target SDK:** `36`

This document separates verified implementation from the intended product scope. Passing Android CI is evidence that the current source builds and its current checks pass; it is not evidence that a complete commerce application or a Play Store release is ready.

## 1. Verified implementation

The inspected project currently includes two Gradle modules:

- `:app`: the Android application, Compose UI, ViewModel, repository and dependency-injection setup.
- `:core:network`: the catalogue API interface and serialized response models.

The application uses Kotlin, Jetpack Compose, Material 3, Hilt, Retrofit, OkHttp and Kotlin serialization. The current application screen is concentrated in `MainActivity.kt`. The catalogue repository and ViewModel handle list loading, search, category filtering, progressive pagination and item detail loading.

The current network layer now contains:
- `CatalogApi`: `GET /api/v1/catalog` and `GET /api/v1/catalog/{kind}/{slug}`.
- `CheckoutApi`: `GET /api/v1/checkout/options`, returning active payment/shipping methods and decimal-string shipping costs.
- `OrdersApi`: `POST /api/orders`, requiring `Idempotency-Key`, with request/response DTOs and decimal-string order amounts.
- `CartRepository`/`CartViewModel`: encrypted local cart restore/save, item quantity/remove operations, shipping/pickup selection, coupon preview and debounced `POST /api/v1/checkout/quote`.
- `CartSheetContent` and `NativeConfigurator`: add configured product/service lines, display server quote totals and state that the quote is not price-locked.

All APIs are registered through Hilt. `AuthApi` covers email/password login, registration, current identity and logout. `AccountSheetContent` is connected to `AuthViewModel` and provides a basic sign-in/register/account/logout flow. OkHttp uses a persistent cookie jar that stores only the `madina_session` cookie encrypted with AES-GCM and Android Keystore. Serialization tests cover auth, checkout options, product/service order payloads and decimal-string order responses. Cart and quote UI are now implemented at a basic native level. Remaining work includes file upload, persistent checkout-attempt idempotency in the native flow, customer/address form, payment selection/initiation, order history/tracking and full authenticated device tests.

The user can browse product/service cards, open item details and contact the business through WhatsApp or the website contact page. The app has light/dark theme support. The network client sets connection/read/call timeouts; the application manifest denies cleartext traffic, and the build configuration requires an HTTPS API origin.

## 2. Scope not yet implemented

The following capabilities are not evidenced in the inspected Android source and must not be described as existing features:

- Customer profile, addresses and account settings.
- Session refresh/revocation and native Google/GitHub OAuth. The current email/password cookie bridge is seven-day stateless and has not passed process-death/Keystore instrumentation tests.
- Persistent shopping cart, product option selection and price calculation.
- Quote/checkout submission and customer confirmation.
- Payment initiation, payment status and payment callback handling.
- Order history, order detail, production progress and delivery tracking.
- In-app notifications and push notifications.
- Customer support inbox or authenticated messaging.
- Offline catalogue cache, retry queue and explicit network recovery behavior.
- End-to-end tests for complete customer purchase journeys.

The Android app is therefore a catalogue/contact MVP, not yet a native companion to the full web commerce system.

## 3. CI and release pipeline — observed behavior

### Android CI

The current CI workflow runs on pull requests, pushes to `main` and `arena/**`, and manual dispatch. It validates the Gradle wrapper, resolves dependencies, runs unit tests and Android lint, builds a debug APK, then uploads reports and the APK as a GitHub Actions artifact.

For source snapshot `dd2e3b8`, the observed Android CI run completed successfully. The Android/repository security workflow also completed successfully. These results are tied to that exact commit and do not replace device testing or release review.

### Android Release

The release workflow accepts a semantic version tag (`vMAJOR.MINOR.PATCH`) through a tag push or manual dispatch; the manual input is a tag name, not a commit SHA. It requires upload-keystore secrets, runs tests and lint, builds a signed release APK and AAB, validates signatures/application ID, calculates SHA-256 checksums, and creates a GitHub Release.

**The workflow currently stops at GitHub Releases. It does not upload the AAB to Google Play Console or promote a Play track.** A source guard has been added: the release tag must use the canonical semantic-version format, resolve to a commit, and that commit must already be reachable from `origin/main`. This blocks release tags pointing at unmerged feature-branch commits. The `google-play-release` GitHub Environment name is referenced, but its required reviewers and protection rules have not been verified. Google Play publishing credentials and a Play upload step are not present in the inspected workflow.

## 4. Target architecture

Keep a modular monolith. Do not split into microservices or create many empty Gradle modules before there are real feature boundaries.

A practical target structure as the application grows:

- `:app`: application startup, navigation graph and composition root.
- `:core:network`: Retrofit clients, API error mapping and transport configuration.
- `:core:model`: shared typed domain/API models where duplication becomes material.
- `:core:designsystem`: brand tokens, typography, reusable Compose components and theme.
- `:core:datastore`: non-secret preferences and secure session storage abstraction.
- `:feature:catalog`: catalogue browsing, search, filters and product/service detail.
- `:feature:auth`: login, registration and session lifecycle.
- `:feature:cart`: cart lines, options and server-backed price preview.
- `:feature:checkout`: address selection, quote/order submission and payment handoff.
- `:feature:orders`: order history, status timeline and delivery tracking.
- `:feature:account`: profile, addresses and settings.
- `:feature:notifications`: notification inbox and push-token registration.

Extract each feature when implementation begins. Every feature should own its UI, ViewModel, repository and tests while using shared core contracts. Keep navigation and dependency wiring in the application layer.

## 5. Backend integration rules

1. Treat the web backend as the source of truth for product availability, pricing, discounts, shipping, order status, payment status and permissions.
2. Do not embed Neon credentials, payment-provider secrets, OAuth client secrets or privileged API keys in the Android binary.
3. The mobile client may request a quote or payment session, but payment creation, callback verification, refund and settlement logic must remain server-side.
4. Define and version request/response contracts before implementing checkout. Standardize validation errors, authentication expiry, pagination and retryable server errors.
5. Use server-issued identifiers and idempotency keys for order/payment submission. `POST /api/orders` now requires `Idempotency-Key` and replays an exact prior result; the native feature must persist one key per checkout attempt across timeout/process retries. Payment initiation still needs its own idempotency contract.
6. Use integer/decimal-safe monetary representations. The current catalogue response model uses `Double` for price values; validate and replace this contract with an agreed integer-IDR or decimal-string representation before building cart and checkout totals.
7. Store session credentials through a narrowly scoped secure-storage abstraction backed by Android platform security. Never log access tokens, personal data, payment details or full API payloads containing private data.
8. Keep order-state transitions server-authoritative. The mobile client displays statuses; it must not invent or directly set production, payment or delivery states.

## 6. Delivery sequence and acceptance gates

### A. Foundation and API contracts

- Publish a mobile-facing API contract for auth, catalogue, cart/quote, checkout, orders, profile and notifications.
- Add consistent API error mapping, network-state handling and request correlation without exposing secrets.
- Extract the existing catalogue screen from the single large activity into feature-owned Compose files.
- Add repository and ViewModel tests for success, empty, failure, cancellation, pagination and stale-request cases.

**Gate:** contract tests pass; loading, empty, error and retry states behave deterministically; the existing catalogue routes still work.

### B. Identity and customer account

- Implement login/logout and session expiry/renewal against the existing Madina Solution auth API.
- Confirm Google and GitHub OAuth redirect/deep-link behavior with the backend before wiring native flows.
- Add profile and address management with server-side customer ownership checks.
- Add logout/session-revocation and unauthorized-response tests.

**Gate:** a customer can authenticate, relaunch the app, recover the correct session state and access only their own records.

### C. Cart and checkout

- Add cart line items, configurable product options and server-calculated price previews.
- Add shipping/address selection and quote confirmation.
- Submit orders through an idempotent backend endpoint.
- Hand off to the existing payment flow without placing payment credentials or payment secrets in the app.

**Gate:** duplicate submissions do not create duplicate orders; client and server totals reconcile; payment success/failure/pending states are all handled.

### D. Orders and notifications

- Add order history/detail and a server-driven progress timeline.
- Add delivery tracking where the backend has a real carrier/tracking contract.
- Add notification inbox and push registration only after consent, token lifecycle and server delivery behavior are defined.

**Gate:** status changes are refreshed from the backend; push failures do not corrupt order state; customer data remains scoped to the signed-in account.

### E. Quality and device verification

- Add unit tests for repositories/ViewModels and Compose UI tests for high-value interactions.
- Add API integration tests using isolated, masked staging data only.
- Test small/large screens, current supported Android versions, process death, slow/no network, expired sessions, accessibility and dark mode.
- Verify deep links, OAuth return paths, support links and payment handoff on physical devices.

**Gate:** no critical crash, auth, order, payment, privacy or accessibility defects remain open; the exact release commit passes all CI and staging tests.

### F. Google Play release

- Confirm Play Console ownership, app identity, store listing, content rating, privacy policy and Data safety declarations.
- Review requested permissions and data collection against actual runtime behavior.
- Configure upload signing and Play App Signing. Keep signing credentials in GitHub Environment secrets, never in the repository.
- Add a dedicated Play publishing step that uploads the validated AAB to the **internal testing** track first.
- Require an authorized reviewer before promotion to closed/open testing or production.
- Verify release notes, version code, artifact checksum and rollback/roll-forward process.

**Gate:** internal testing is approved on real devices before any public rollout. The GitHub Release artifact alone is not a Play Store publication.

## 7. Immediate priorities

1. Keep the current catalogue MVP buildable while extracting the screen into maintainable feature files.
2. Continue agreeing and versioning mobile API contracts with the web backend; catalogue, checkout-options and idempotent order-creation interfaces now exist in `:core:network`.
3. Test the new email/password login, registration, current-user and logout flow on devices, including process death, seven-day cookie expiry and Keystore invalidation. Then add product/service quote and cart state before checkout UI.
4. Expand test coverage beyond the current catalogue formatting test source.
5. Add Play publishing only after internal QA and privacy/compliance review.

## 8. Backend integration findings

A route-by-route review is recorded in [ANDROID_BACKEND_API_GAPS.md](./ANDROID_BACKEND_API_GAPS.md). The key blockers are:

- Android networking now exposes catalogue GETs, auth login/register/me/logout, public checkout-options GET and idempotent order-create POST. OkHttp uses an encrypted persistent `CookieJar`; there is no mobile bearer-token/refresh-token flow yet.
- Web sessions are issued as a seven-day HttpOnly `madina_session` cookie. Android now persists this cookie encrypted with Android Keystore through its OkHttp CookieJar, and the account sheet supports email/password login/register/logout. No server-side refresh/revocation record or native social OAuth flow exists yet.
- The web social-auth source now targets Google and GitHub. The server verifies the Firebase ID token and signed provider identity, then independently verifies Google email through OIDC UserInfo or GitHub email through `/user/emails` using the short-lived provider access token. Firebase Console GitHub OAuth credentials/callback and real sign-in tests remain operational verification gates; native Android social sign-in is not implemented. Android now has the cookie-based email/password auth network contract.
- A public active payment/shipping options endpoint and Android Retrofit contract now exist; integration into the customer checkout UI remains future work.
- Cart validation accepts product IDs only even though order creation accepts products and services.
- Server-side coupon active/start/end/minimum/usage checks and atomic usage reservation now run inside the order transaction. Order creation also has a required idempotency key and replay response; the Android checkout feature still needs to preserve the key across retries.
- Checkout-options shipping costs and order-create total/shipping costs are decimal strings in the API and Kotlin DTOs. Some legacy catalog/account/finance endpoints still expose JavaScript numbers; standardize those before native financial comparisons.

An address update hardening change is now included in this branch: `PATCH /api/account/addresses/{id}` validates a strict field whitelist, rejects empty/unknown fields and keeps the owner scope. The new static API-security contract is part of Web CI.

## 9. Explicit non-goals for the current phase

- No production database migration or write.
- No production Vercel configuration change or deployment promotion.
- No Play Store upload or public release.
- No claim that authentication, checkout, payment, order tracking or notifications are complete.
