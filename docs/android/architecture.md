# Android architecture (increment 0.1.0)

## Current module map

```text
android/
  app/                 Compose application, app navigation shell, UI state/ViewModel, Hilt composition root
  core/network/        Retrofit API interface, JSON DTOs and shared transport dependencies
```

The structure is deliberately small; modules will be split only when a stable product boundary exists. The current data flow is:

`Compose screen → CatalogViewModel (StateFlow) → CatalogRepository → Retrofit CatalogApi → Next.js /api/v1/catalog → shared Drizzle products/services tables`

Catalog state is immutable (`Loading`, `Ready`, `Failed`). Prices are display-only. No local order/payment success state exists. Search is debounced; Coil handles remote image loading/caching. Network calls use HTTPS-only base URL, finite connect/read/call timeouts and OkHttp's default certificate validation. No certificate pinning is added because it would make certificate rotation and disaster recovery fragile without a managed pinning policy.

## Brand/UI tokens

Initial Compose palette follows the current repository brand tokens in `src/lib/constants.ts`: orange `#E8590C`, dark ink `#1A1A1A`, warm accent/canvas `#FFF7ED`, supporting gold `#C89B52`, and white surfaces. Confirm current live site settings with the brand owner before final sign-off. Native screen uses Material 3, rounded cards, clear type hierarchy, touch-sized controls, system light/dark palettes and a 720 dp centered content width on larger displays. Reduced-motion preference handling, dynamic color, TalkBack verification and full accessibility audit remain open. See [`ui-ux.md`](ui-ux.md) for the interaction inventory and gaps.

## Security boundaries

- No Neon, payment, Firebase service-account, or session-signing credential is embedded.
- API base URL is non-secret configuration, supplied via Gradle property `API_BASE_URL`.
- Internet permission is the only runtime/network permission in the initial manifest; cleartext HTTP is disabled and app backup is disabled.
- No authentication or personal data is stored in the app yet.
- Release signing is configured only through environment variables supplied by protected GitHub Environment secrets.

## Next architecture slices

1. Agree the mobile auth contract, then add token rotation/revocation and Keystore-protected storage.
2. Add Room/DataStore for safe browse cache and preferences; keep purchases online-authoritative.
3. Add feature modules for account, cart/checkout, quotation and order tracking only after corresponding backend contracts exist.
4. Add FCM registration after Firebase Android app setup, user consent, server registration/revocation and privacy review.
5. Add verified App Links once final application ID and Play signing certificate fingerprint are known.
