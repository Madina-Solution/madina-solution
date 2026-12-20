# Verification report — Android catalog and web release increment

Date: 2026-12-16. Record is evidence-scoped; status is not inferred beyond commands and services listed.

## Current head and CI results

Head: `dd69e4b7f77f32a9468254d5952cb27a368439c5` (`fix(android): correct Compose text parameters`).

- GitHub Android CI **passed**: Gradle wrapper/dependency resolution, `testDebugUnitTest`, `lintDebug`, and `assembleDebug`.
- Uploaded artifact `android-ci-dd69e4b7f77f32a9468254d5952cb27a368439c5` (18,273,407 bytes). It is a CI artifact, not a signed release.
- GitHub Android/repository security workflow **passed**: Android dependency resolution and lint, repository credential-pattern check, CodeQL Android analysis, and `npm audit --omit=dev --audit-level=high`.
- GitHub CodeQL Android result **passed** on the current head, using pinned CodeQL Action v4.
- PR #1 required/visible checks are green; PR is OPEN and mergeable.
- Vercel preview deployment `dpl_91wZwyCrPWC7AQh8CEgoZJYQsxEc`, URL `madinasolution-79chjpr5n-madinasolution.vercel.app`, is `READY` / `STAGED` for this head. It is private/protected; anonymous fetching redirects to Vercel login, so route-level preview smoke testing could not be done.

## Android failure diagnosis and verified fixes

- Earlier CI exposed an invalid Compose `ImeAction` import, corrected to `androidx.compose.ui.text.input.ImeAction`.
- Subsequent CI exposed an explicit `androidx.compose.foundation.layout.weight` import that resolved to an internal property, plus `Text.letterSpacing` values typed as `Float` rather than `TextUnit`. Removed the import and changed the values to `.sp`.
- These fixes were followed by the successful unit-test, lint, and APK-build run listed above.
- The Gradle helper preserves selected compiler diagnostics in Checks API annotations and summaries. Raw Actions log archive downloads failed with EOF in this environment.

## Local web checks recorded previously on this branch

- `npm run typecheck`, `npm run lint`, `npm run build` passed.
- SEO and structured-data validators; navigation/integrity, access, persistence, UI (10/10), commerce/media (12/12), i18n, security-scale, customer-context and runtime validators passed.
- `npm audit --omit=dev --audit-level=high` returned zero production advisories (also passed in current GitHub security workflow).
- Full `npm audit` reports four moderate findings in Drizzle Kit's development-time esbuild loader. This remains a dev-tooling risk; no incompatible forced downgrade was applied.

## Production and browser status

- No new production deployment has been made. The existing production baseline is `dpl_HnfRZk11qPgks7EzhML3JeG13BB9` (`READY` / `PROMOTED`, CLI source; commit provenance not recorded in the Vercel deployment metadata).
- Vercel lists `madinasolution.vercel.app` as a verified project domain. An unauthenticated fetch of that production hostname returned the currently served homepage content. This does not prove every route, crawler behavior, checkout, or that this PR is deployed.
- No anonymous browser/API smoke test of the protected preview, production order/payment mutation, or production DB query was run.

## Not run / not verified

- Compose instrumentation tests (`connectedAndroidTest`), emulator/real-device install, accessibility/scaling tests, signed APK/AAB verification, Play Console submission, FCM delivery and App Links.
- Staging DB isolation proof, live backend mutation tests, production database counts/schema verification, customer/order counts, payment webhook tests, or performance profile.
- Production Vercel deployment from this PR, post-deploy commit/alias verification, and post-deploy route smoke tests.
- Android is a read-only catalog client in this increment; no account/auth, cart/checkout, order, payment, or offline features are claimed.

## Test coverage

Kotlin unit tests cover catalog DTO defaults/serialization and formatting; they ran in GitHub CI. Compose instrumentation tests cover empty-search recovery actions but were not executed. More repository/ViewModel fake tests, Compose loading/error/detail screen tests, API pagination/filter route tests and staging contract tests remain recommended.
