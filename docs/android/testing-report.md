# Verification report — Android catalog and web release increment

Evidence-scoped report. PR #1 has merged; production and follow-up status below reflects direct GitHub/Vercel checks and anonymous fetches.

## Merged commit and CI

- PR #1 head `1c97c1f5fbbc3d3c12edf1bbc2ad9a027dc117fa` merged to `main` as `8b299284a0f4976e8d4faddfc4c28aee523d724e`.
- PR checks passed, including Build/test/lint, Android static checks, CodeQL Android, CodeQL, web lockfile audit, and Vercel preview checks.
- Post-merge Android CI passed dependency resolution, `testDebugUnitTest`, `lintDebug`, `assembleDebug`, and artifact upload.
- Post-merge Android/repository security passed Android static lint, credential-pattern scan, CodeQL Android analysis, and `npm audit --omit=dev --audit-level=high`.
- The uploaded APK is a debug CI artifact, not a signed release. Node.js 20 deprecation warnings were emitted for GitHub Actions dependencies; jobs still passed.

## Production deployment and smoke tests

- Vercel deployment `dpl_87DqGhQjRSvPCMFUvfPabDYmqZdH` is built from exact merge SHA `8b299284a0f4976e8d4faddfc4c28aee523d724e`, `READY` / `PROMOTED`, and assigned alias `madinasolution.vercel.app`.
- Anonymous fetch of the homepage returned expected public homepage content.
- Anonymous request to `/api/v1/catalog?kind=services&page=1&pageSize=1` returned a successful read-only service catalog response.
- `/robots.txt` and `/sitemap.xml` returned content but both expose the per-deployment Vercel hostname as canonical host. This is a confirmed SEO defect: `VERCEL_URL` is a deployment hostname, not the stable production domain.
- Follow-up PR #2 (`3190f5bfe7bbfa6622569c1a0addc299fc97456b`) changes canonical URL selection to `NEXT_PUBLIC_SITE_URL` when explicitly configured, otherwise the stable public default; it no longer uses `VERCEL_URL`. `scripts/validate-seo.mjs` guards against reintroducing the deployment-host fallback. The Vercel preview build is READY/STAGED but login-protected. The patch is not merged/deployed, so production robots/sitemap remain uncorrected.
- PR #2 Android CI, Android static checks, and production audit passed. Android CodeQL analysis failed twice during database finalization with "could not process any code written in Java/Kotlin" despite successful Gradle builds. The follow-up also forces a clean, no-build-cache Gradle compilation before CodeQL capture to avoid an incremental/cache-only build; this workflow change needs CI verification.
- Current production deployment serves the homepage and read-only catalog response; it remains the traffic-serving deployment while the SEO correction is reviewed. No database/payment data was altered.

## Android scope and test limits

- Android is a native Kotlin/Compose read-only catalog client of the shared versioned API; server/database remains authoritative. It has no direct database connection or embedded production credentials.
- Android unit tests, lint and debug APK assembly passed in GitHub Actions.
- Not run: Compose instrumentation (`connectedAndroidTest`), emulator/real-device install, accessibility/scaling tests, signed APK/AAB validation, Play Console submission, FCM, or App Links.
- No Android account/auth, cart/checkout, order, payment, or offline features are claimed. Catalog prices are display-only and must be revalidated by the backend before an order.

## Web checks and security caveats

- Earlier local `npm run typecheck`, `npm run lint`, `npm run build`, and SEO/structured-data/navigation/integrity/access/persistence/UI/commerce-media/i18n/security-scale/customer-context/runtime validators passed.
- Production-only npm audit passed. Full `npm audit` retains four moderate development-only findings in Drizzle Kit's legacy esbuild loader.
- The updated SEO regression validator and source correction are still pending local execution, CI, review and production deployment.
- No live production database query/schema inspection, staging isolation test, order/payment mutation, checkout, or webhook test was performed.
