# Verification report — Android catalog and web release increment

Evidence-scoped report. PR #1 and follow-up PR #2 are merged; production and CI status below reflects direct GitHub/Vercel checks and anonymous fetches.

## Merged commits and CI

- PR #1 head `1c97c1f5fbbc3d3c12edf1bbc2ad9a027dc117fa` merged as `8b299284a0f4976e8d4faddfc4c28aee523d724e`.
- PR #2 head `5bbf2a03ee8d7273e820a6ce2b702f9e0708eb08` merged as `a2661ad05b87067cf94446113f4cc36246274bd1`.
- PR #2 required checks passed: Build/test/lint, Android static checks, CodeQL Android, CodeQL, web lockfile audit, and Vercel preview build.
- Post-merge workflows on `a2661ad` passed Android unit tests, lint, debug APK build/upload, Android/repository static and credential-pattern checks, CodeQL Android analysis, and production-only npm audit.
- CodeQL Android required `clean assembleDebug --no-build-cache` to reliably capture Kotlin sources; this adjustment passed PR and post-merge runs.
- The uploaded APK is a debug CI artifact, not a signed release. GitHub Actions emitted Node.js 20 deprecation warnings; affected jobs still passed.

## Production deployment and smoke tests

- Initial PR #1 deployment `dpl_87DqGhQjRSvPCMFUvfPabDYmqZdH` matched merge SHA `8b299284a0f4976e8d4faddfc4c28aee523d724e` and was promoted.
- Latest production deployment `dpl_HGyf8hgqhf4UF8jNvbkYmV4vmV56` matches exact PR #2 merge SHA `a2661ad05b87067cf94446113f4cc36246274bd1`, is `READY` / `PROMOTED`, and has alias `madinasolution.vercel.app` assigned.
- Anonymous fetch of the homepage returned expected public content.
- Anonymous request to `/api/v1/catalog?kind=services&page=1&pageSize=1` returned a successful read-only service catalog response.
- `/robots.txt` now lists `Host: https://madinasolution.vercel.app` and `Sitemap: https://madinasolution.vercel.app/sitemap.xml`.
- `/sitemap.xml` now emits the stable `https://madinasolution.vercel.app` hostname for static and sampled dynamic entries, not Vercel's per-deployment hostname.
- These are targeted anonymous smoke checks only. They do not validate all routes, Googlebot/indexing, checkout, payment, orders, or production database behavior.

## Android scope and test limits

- Android is a native Kotlin/Compose read-only catalog client of the shared versioned API; server/database remains authoritative. It has no direct database connection or embedded production credentials.
- Android unit tests, lint and debug APK assembly passed in GitHub Actions.
- Not run: Compose instrumentation (`connectedAndroidTest`), emulator/real-device install, accessibility/scaling tests, signed APK/AAB validation, Play Console submission, FCM, or App Links.
- No Android account/auth, cart/checkout, order, payment, or offline features are claimed. Catalog prices are display-only and must be revalidated by the backend before an order.

## Web checks and security caveats

- Local `npm run validate:seo`, `npm run typecheck`, and `npm run lint` passed on the follow-up change. Earlier `npm run build` and SEO/structured-data/navigation/integrity/access/persistence/UI/commerce-media/i18n/security-scale/customer-context/runtime validators passed.
- Production-only npm audit passed. Full `npm audit` previously reported four moderate development-only findings in Drizzle Kit's legacy esbuild loader.
- No live production database query/schema inspection, staging isolation test, order/payment mutation, checkout, or webhook test was performed.
