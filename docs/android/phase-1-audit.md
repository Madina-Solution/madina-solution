# Madina Solution Android — Phase 1 audit (2026-12-16)

## Scope and evidence

This is a source-code audit of the checked-out repository. No production Neon connection, Vercel deployment, Play Console, or Firebase project credentials are available in this workspace. Therefore live record counts, production configuration, and end-to-end behavior are **not independently verified**. Counts quoted by the project brief (81 products, 16 services, 18 portfolio entries, 13 articles, 77 testimonials, 6 FAQs) remain unverified; this change does not query or mutate production data.

The repository is an existing Next.js 16 / TypeScript site with Drizzle/PostgreSQL. The Android client must use this website backend and its existing database tables. The mobile app does not contain database access credentials and never connects directly to Neon.

## Compatibility matrix

| Area | Existing implementation found | Android compatibility / gap |
|---|---|---|
| Data store | `src/db/index.ts` creates a server-side PostgreSQL/Drizzle connection from `DATABASE_URL`; shared schema is in `src/db/schema.ts`. | Compatible as shared source of truth. Direct DB connections from Android are prohibited. |
| Products/services | `products`, `services`, `categories` tables; enabled entries are database-backed. Existing website pages and `/api/search` read these tables. | Added public `GET /api/v1/catalog` and `GET /api/v1/catalog/{kind}/{slug}`; both read active products/services from those same tables, return display-only prices, bounded search/pagination or public detail fields, and the configured support WhatsApp number. |
| Media | Product/service thumbnail and gallery references exist in schema; upload handling is server-side in `/api/media/upload`. | Catalog transmits thumbnail URL only. Image authorization/private-media behavior needs review before exposing customer/order media to mobile. |
| Authentication | Email/password routes `/api/auth/{login,register,me,logout,forgot-password,reset-password}`. Session is an HS256 JWT in an HttpOnly `madina_session` cookie, currently seven days. Firebase login verifies an ID token and then issues the same cookie. | Existing contract is browser-cookie-centric. There is no mobile access/refresh-token contract, token rotation/revocation lifecycle, OAuth Authorization Code + PKCE contract, or documented device session management. Do not send/store the cookie as a bearer token or embed `SESSION_SECRET` in Android. Mobile sign-in is intentionally not implemented. |
| Roles | `src/lib/auth/` and permission checks implement role-based access for customer and operational/admin APIs. | Keep authorization entirely server-side; mobile must not receive operational/admin endpoints. |
| Cart | Browser cart is client-side; `/api/cart/validate` and `/api/cart/coupon` validate cart/coupon inputs. | No shared server cart endpoint found. A local Android cart can be a draft only and must not indicate a confirmed order. |
| Checkout/orders | `POST /api/orders` accepts product/service items and validates active records, product/service options, server-side prices, ownership of saved addresses and uploaded-media references. Existing account APIs include orders, order detail, addresses, favorites, profile and notifications. | Guest/account website checkout exists, but mobile authentication and CSRF/session semantics are not specified. No native checkout/order calls are enabled in this first increment. Pricing must always be recalculated by backend. |
| Payments | Provider abstraction exists in `src/lib/payment/`; Midtrans/Xendit adapters and payment webhook/confirmation routes are present. Production setup docs indicate providers require environment configuration. | No payment flow is represented as complete in Android. Payment provider readiness is deployment-dependent; use backend only and never mark paid from client signals. |
| Quotations | Existing checkout schema and order/service configuration support custom options; customer media upload exists. No standalone `/api/v1/quotations` contract found. | Dedicated quotation upload/submission API, file policy, idempotency and progress tracking remain backend work. |
| Customer profile | `/api/account/profile`, address, favorites, orders, messages, finance and notifications endpoints exist and require website session cookies. | Requires the mobile token contract before integration. Ownership checks must remain backend-enforced. |
| Editorial/portfolio/FAQ | Tables exist for portfolio, articles, testimonials and FAQs. Public pages render website content; no stable versioned mobile read API found in the audited routes. | Use App Links to canonical web pages meanwhile. Add mobile endpoint contracts before native implementation. |
| Notifications | Authenticated notification read/list routes exist. Project has Firebase configuration support for web/social authentication. | No verified FCM device-token registration, topic consent, notification delivery pipeline or Android Firebase app configuration was found. Push is not enabled. |
| Deep links | Website has canonical public product/article/service pages and PWA icons. | `assetlinks.json` cannot be correct until the final application ID and Play App Signing SHA-256 are confirmed. Not shipped as verified links yet. |

## Findings and sequencing

1. Existing website and database are retained unchanged except for the new, read-only catalog route. No schema migration or production data mutation is included.
2. A versioned mobile catalog route is the first integration slice. Public output contains active catalog entries only. It excludes database IDs beyond public catalog IDs, payment secrets, user records and admin-only fields. Returned prices are indicative; existing checkout remains authoritative.
3. Authentication is the principal blocker to useful customer-specific features. Agree a mobile contract with backend owners before building login, account checkout, order tracking, profile, or payment UI. Recommended contract: short-lived access token, rotating refresh token with server-side revocation, OAuth PKCE where applicable, rate limits, refresh reuse detection, device/session management and explicit logout/revocation. Use Android Keystore-backed encrypted storage.
4. Public live inventory numbers and production domain should be checked by an operator against the production database/hosting before release. No production credentials were accessed by this audit.
5. The current Android implementation is an initial native catalog slice, not the complete product vision and not Play Store-ready. UI can browse data only when the configured site/API is live and the endpoint has deployed.

## Existing route inventory (sampled)

- Authentication: `/api/auth/*`
- Search/navigation: `/api/search`, `/api/navigation`
- Cart validation/coupons: `/api/cart/validate`, `/api/cart/coupon`
- Orders/payments: `/api/orders`, `/api/orders/[id]/payment`, `/api/payments/*`
- Customer account: `/api/account/*`
- Customer notifications: `/api/notifications/*`
- Upload: `/api/media/upload`
- Health: `/api/health`
- Newly added mobile read APIs: `/api/v1/catalog`, `/api/v1/catalog/{kind}/{slug}`

All existing account/checkout route behavior must be confirmed with contract and integration tests before native client adoption.
