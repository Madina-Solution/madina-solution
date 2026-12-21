# Madina Solution — Rebuild Execution Plan

**Status:** Phase 0 baseline and safety gates  
**Repository:** `Madina-Solution/madina-solution`  
**Base branch at audit:** `main`  
**Production app:** `https://madinasolution.vercel.app`  
**Primary database:** Neon project `broad-pine-28910752`, database/branch production only observed  
**Rule:** This document is an execution plan, not a claim that the full rebuild is complete.

> **Current-state precedence — 2026-12-21:** The latest aggregate revalidation in §15 supersedes earlier statements in this document about staging anonymization, staging role scope, and Preview/Development database wiring. The staging branch is only partially sanitized: 3 address rows, 19 orders with guest contact fields, and 35 media rows remain potentially sensitive. No masking write was performed during the latest revalidation. Treat older completion statements in §8.1, §12, and related follow-up sections as historical notes, not current release evidence. Do not connect broad Preview/Development or pull-request CI access to staging until masking is explicitly approved, completed, and re-verified.

## 1. Verified baseline (2026-12-21)

- Repository default branch is `main`; current audited commit was `88b012916aad3226b6e0e5581902c403ab77dd07`.
- GitHub repository reports `protected: false` for `main`; required status checks are not enabled in branch protection.
- Vercel project `madinasolution` uses Next.js and Node.js 24.x. Latest production deployment returned `READY` during this audit.
- Vercel project SSO protection is enabled with deployment type `all_except_custom_domains`; verify the real public/crawler experience separately before changing this policy.
- Neon project is PostgreSQL 18 in Singapore. Only the `production` branch was returned by the branch listing; no isolated staging branch was present in that response.
- Existing code uses Next.js App Router, TypeScript, Tailwind CSS 4, React 19, Drizzle ORM and Neon PostgreSQL. Keep this stack unless a measured technical blocker justifies a change.
- Existing app route groups already separate `(public)`, `(auth)` and `(admin)`. Avoid replacing this working separation with a new routing framework.
- Existing admin layout checks `admin.access` server-side; proxy and API permission validators exist. The admin shell also maintains a second role allow-list, which should be reconciled with centralized permissions.
- Admin navigation currently has five groups (Commerce, Operasional, Pelanggan, Konten, Sistem), plus Dashboard and Control Center. Consolidate labels and entry points without deleting specialist workflows or changing route contracts prematurely.
- Admin dashboard currently displays eight KPI cards, two charts, quick actions, activity, top products and recent orders. Its visual density and height should be reduced around operational priorities, not by removing useful controls blindly.
- Existing release validator runs navigation, integrity, media, social-auth, access, persistence, UI, commerce, i18n, structured data, security/scale, customer context, runtime, database schema, typecheck, lint and build checks.
- Existing GitHub Actions workflows include Android CI/release/security and a staging DB schema audit. Preserve Android workflows.

## 2. Risks and known gaps

### P0 — release and data safety
1. No isolated Neon staging branch was returned. Do not run migrations, seeds, schema sync or write queries against production as a substitute.
2. `main` currently reports no branch protection/required status checks. A protected PR/release process is needed before broad refactoring.
3. Vercel SSO protection can affect public visitor and crawler access depending on domain mapping. Test anonymously and with crawler-like requests before changing settings.
4. Payment, order, refund, settlement, payout, stock reservation, webhooks, identity and audit history must retain their invariants. No destructive schema/data edits in this phase.

### P1 — usability and maintainability
1. Public/auth/admin route groups already exist; simplify navigation and layouts rather than rebuilding route boundaries.
2. Admin navigation mixes English labels and Indonesian labels, and duplicates Control Center entry points. Standardize the information architecture.
3. The admin shell keeps a hard-coded `ADMIN_ROLES` list while centralized permissions are also used. Use one permission source of truth; server-side checks remain authoritative.
4. Dashboard KPI and activity definitions need business-level review before presenting them as financial truth. In particular, distinguish gross order value from settled/paid revenue and show the calculation window/status definition.
5. A dashboard shortcut is only useful if it opens the relevant task with filters/context and if the underlying operation reports success/failure clearly.

### P2 — operations and visibility
1. Vercel Web Analytics was disabled at audit time. Decide on privacy-compliant analytics and error monitoring before enabling any paid/third-party service.
2. Build and database schema verification should run in CI against isolated staging only. Never inject production database credentials into pull-request builds.
3. Verify secret names and presence through deployment settings without exposing secret values. Do not copy secrets into repository files or CI logs.

## 3. Target experience

### Public website
Compact primary navigation: Beranda, Produk, Layanan, Portofolio, Insight, Kontak. Keep existing canonical URLs, metadata, sitemap, structured data and SEO landing pages. Use short page sections, clear calls to action and responsive layouts.

### Customer area
One account workspace with clear entry points: Ringkasan, Pesanan, Favorit, Pesan/Notifikasi, Profil/Alamat. Use tabs, contextual panels and drawers for secondary actions. Preserve deep links and ownership checks.

### Admin workspace
Six understandable workspaces:
1. Ringkasan
2. Penjualan
3. Katalog & Konten
4. Studio & Produksi
5. Keuangan
6. Sistem & Pengaturan

Do not flatten every specialist route into one enormous page. Keep specialist detail screens where needed, but reduce navigation depth with contextual tabs, side panels, filters and task-focused actions.

## 4. Non-negotiable invariants

- Preserve existing auth/session semantics and the seven established roles until a tested migration says otherwise: super_admin, admin, manager, staff, designer, production, customer.
- Centralize permission definitions. Every protected page and API route must enforce server-side authorization. Menu hiding is not authorization.
- Verify record ownership at the data/API boundary.
- Keep order state transitions constrained to the current business state machine; no arbitrary status edits.
- Preserve idempotent payment/webhook processing, refunds, financial ledger history, reconciliation, settlements, payouts, inventory/BOM reservations, outbox processing and audit trails.
- CRUD means create/read/update plus safe archive/delete/restore where semantically valid. Use soft-delete/archive for referenced business content. Hard-delete only unreferenced data after dependency checks and explicit permission.
- Never hard-delete financial or legal transaction history to make a screen look clean. Use cancel, void, reversal or correction events with an audit trail.
- Keep all mutations observable: clear pending state, success/failure feedback, validation errors, confirmation for destructive actions, and a visible audit/event record.
- Do not invent testimonials, portfolio projects, sales figures, customers, performance results or AdSense approval.

## 5. Delivery sequence

### Phase 0 — Safety baseline (current branch)
- Add web quality CI without changing production configuration.
- Document verified baseline, unknowns, migration gates and release criteria.
- Keep Android workflows untouched.
- Open a draft PR; do not merge or deploy production.

### Phase 1 — Staging and release controls
- A child Neon staging branch exists, but aggregate revalidation found residual address, guest-contact and media references that may contain personal data. No masking write was performed in the latest revalidation. Do not connect Vercel Preview/Development or broad CI access until staging-only masking is explicitly approved, reviewed, executed and verified; see `docs/rebuild/PHASE_0_BASELINE.md`.
- `madina_staging_app` is a database application write role (SELECT/INSERT/UPDATE/DELETE on core tables), not a least-privilege read-only CI role. Do not provide it to untrusted pull-request jobs. Payment and email providers must remain in non-production safe modes and inherited provider credentials must be reviewed/rotated before preview use.
- Neon branch protection is unavailable on the current subscription (`protected=false`). Treat this as an open access-control risk; do not broaden access or restore raw production data.
- Add protected GitHub environments and required reviewers for staging/production operations.
- Protect `main`; require CI checks and review before merge.
- Configure Vercel preview access for reviewers without making private/admin paths public.
- Test public home, SEO pages, robots, sitemap, ads.txt and account/admin access from an unauthenticated browser.

### Phase 2 — UX foundation
- Create a small design-token/component system aligned with existing brand colors: `#E8590C`, `#1A1A1A`, `#FFF7ED`.
- Consolidate admin navigation into six workspaces, driven by the centralized permission map.
- Consolidate customer navigation into one account center.
- Shorten dashboard to action-first KPIs, exceptions requiring attention, current work queue and recent activity. Provide drill-down filters rather than long page stacks.
- Preserve existing route URLs or add redirects/aliases with regression tests.

### Phase 3 — high-value workflows
- Review order intake → quote/confirmation → design proof → approval → production → QC → delivery → completion.
- Review payment confirmation, refund, settlement, payout and reconciliation separately.
- Review catalogue/content CRUD and media lifecycle.
- Implement changes one workflow at a time, each with tests and rollback notes.

### Phase 4 — quality, performance and rollout
- Add unit/integration/E2E coverage for auth, role boundaries, ownership, checkout, payment callbacks, order transitions and destructive actions.
- Run existing release validator plus accessibility, responsive, performance and SEO checks.
- Test staging deployment and staging database migration with a backup/restore rehearsal.
- Promote only the exact reviewed build/commit that passed checks. Do not push directly to production from this branch.
- Observe errors and key conversion/operation events after release; rollback on data integrity, auth, checkout or payment regression.

## 6. Definition of done

- Main branch requires successful web CI and review.
- Staging database is isolated and verified by identity/host/database name before any migration.
- No production DB writes are used by PR CI.
- Public pages remain indexable and private routes remain non-indexable and access-controlled.
- Each role sees only permitted workspaces; direct URL/API attempts are denied server-side.
- Customer data is scoped to the authenticated owner.
- Core commerce and finance state transitions are tested, including idempotent duplicate webhook delivery.
- CRUD actions have complete lifecycle behavior and safe deletion semantics.
- Navigation and page height are measurably reduced without losing route/function coverage.
- Typecheck, lint, validators, build and E2E tests pass.
- Preview is reviewed before any production promotion.

## 7. Not done / requires follow-up evidence

- No production code or database schema was changed by this phase.
- No production deployment or Vercel configuration was changed.
- No database migration, seed, write query, deletion or restore was executed against production.
- A staging-only additive migration created `messages.deleted_at` and its index on the sanitized Neon child branch. A two-message synthetic archive/restore cycle passed there and left zero fixture records.
- No complete browser-based visual audit, penetration test, load test, payment-provider sandbox test or backup restore test was completed.
- A staging branch, protected environment credentials, and public crawler access still require verification.


## 8.1. Staging and preview isolation — completed in Phase 0 follow-up

- A dedicated Neon staging branch `staging-rebuild-2026-12` (`br-calm-firefly-az20ekss`) was created from the production branch.
- Staging personal data and business contact details were masked before any Preview/Development environment was directed to it. Password hashes, external identity mappings and reset tokens were removed; media URLs were replaced with a placeholder; payment accounts and live payment methods were disabled; AdSense and real-world site contacts were disabled/replaced.
- A least-privilege `madina_staging_app` role is scoped to the `Madina Solution` database and `public` schema. Vercel `DATABASE_URL` target split is now Production-only for the live database and Preview/Development for the staging connection.
- Preview/Development use a separate session secret, manual payment mode and console email mode. Preview's canonical host is the stable Git branch alias. A subsequent code change adds global `noindex` response headers and `robots.txt` exclusion for Preview.
- Neon protection is not available on the current subscription; the staging branch reports `protected=false`. This is an outstanding plan/access-control limitation, not a completed security control.
- The branch currently contains an anonymized snapshot, not synthetic fixtures only. Do not restore its parent snapshot or use real production credentials in preview.


## 8.2. First admin UX slice

- Admin sidebar navigation is localized and grouped into outcome-oriented workspaces. The old duplicate client-side role allow-list has been removed in favor of the central `admin.access` permission.
- The admin landing page now focuses on four operational queues, an order pipeline, and six recent orders instead of the former revenue dashboard, eight KPI cards, multiple chart panels, best-seller lists and stacked activity sections.
- Gross order value is intentionally not labelled as recognized revenue. Build a trustworthy finance KPI only after documenting the definition and reconciling payments, refunds, payouts and settlement records.
- Preview noindex and private admin routing have passed an HTTP smoke check on the deployed revision. The latest health-label correction is committed but its own deployment still needs verification.


## 8.3. CRUD lifecycle policy

The current entity-by-entity lifecycle and deletion matrix is maintained in [docs/rebuild/ENTITY_LIFECYCLE_MATRIX.md](./ENTITY_LIFECYCLE_MATRIX.md). It distinguishes reversible deactivation/unpublishing, order cancellation, finance void/reversal, archived messages, and irreversible storage deletion. The admin archive interface now groups archived messages by customer thread and restores the thread in one action. The remaining gap is authenticated browser-based staging verification; the static CRUD contract and staging database lifecycle test have passed.


### Media-reference masking follow-up

After reviewing all media-like columns in the staging schema, the following inherited production references were also neutralized on staging:

- Product thumbnails and galleries (81 product rows).
- Service thumbnails and galleries (16 service rows).
- Category images (8 category rows).
- Article thumbnails and per-article canonical URL overrides (13 article rows).
- Portfolio thumbnails and image arrays (18 portfolio rows).
- Payment-method logos, design revision file/preview URLs, review image arrays, message attachments and order-item design file arrays.

Post-update verification returned zero unredacted external thumbnails/image arrays in those content tables, zero remaining article canonical overrides, zero payment-method logos, zero design file URLs, zero review/message attachments and zero order-item design files. These updates were applied only to the staging child branch. The public brand logo in site settings remains, since it is a public brand asset rather than customer media.


## 8.4. Archived conversation recovery

- The admin message workspace now includes an **Arsip pesan** panel. The archive listing and restore action are restricted to roles with `messages.manage`.
- Archived rows are grouped by customer thread. Restore clears `messages.deleted_at` for that customer's archived conversation and records `MESSAGE_THREAD_RESTORED` in the audit log.
- The archive query currently scans up to 500 latest archived messages. Add paging/cursor support if real usage exceeds this bound. Staging verification created two synthetic support messages, archived both, restored them together through the customer-thread update semantics, and confirmed no fixture rows remained.
- CI's CRUD contract validates the endpoint permission, audit event and UI control. Authenticated staging browser verification remains before calling the complete archive/restore workflow release-ready.


### Staging database verification of message archive/restore

A reversible SQL-level probe was executed only against Neon staging using the least-privilege `madina_staging_app` role:

1. Inserted one synthetic message between the sanitized staging customer and manager accounts.
2. Set `deleted_at` and verified it appeared in the archived customer-thread query (`archived_for_customer = 1`).
3. Cleared `deleted_at` for the archived customer thread and verified the message returned to the active query (`active_after_restore = 1`).
4. Deleted the synthetic probe row at the end of the test.

The staging table returned to zero rows after cleanup. This verifies the database state transition only; it does not replace authenticated browser/API E2E testing of the admin archive UI and audit event.


## 8.5. Public browsing density follow-up

- Product list initially reveals 12 cards and adds 12 more on the same page. Search/filter/sort URLs are preserved and changing query parameters remounts the reveal component to return to its first batch.
- Services landing now features four lead services and compact browse-by-need disclosure panels, instead of a full repeated image-card grid for each static navigation item.
- Homepage cards are capped at 3 services, 4 products, 3 testimonials and 4 FAQs. Duplicate headline statistics were removed from the final CTA; all full listings remain accessible from their dedicated routes.
- UI contract coverage checks these limits. Latest CI/build/preview verification remains required before this slice is marked release-ready.


## 8.6. Admin overview consolidation

- Primary sidebar now contains only `Ringkasan` as the main overview destination. The second dashboard-style item was removed from primary navigation.
- `/admin/control-center` remains as a contextual monitoring workspace accessible from the Ringkasan header. It covers payment verification, completed-but-unpaid orders, active work, activity feed and role-aware shortcuts.
- The existing URL and permission checks are preserved. This reduces navigation choices without deleting capability or breaking existing links.


### Customer account server boundary

- The customer account route layout is now a server component that calls getSession() before rendering any account page. Anonymous sessions are redirected to /login; non-customer roles are redirected to /admin.
- Client-side navigation/auth state remains in the extracted account-shell.tsx, preserving the compact five-destination navigation, grouped secondary settings and notification bell.
- A UI contract asserts that the account route layout is not a client component and requires the server-side customer role check.
- This closes the earlier gap where the account page's first response could return an unauthenticated app shell before client redirect. Account APIs already require a session and scope records to session.userId.


## 9. Revalidation update — 2026-12-21

This section supersedes earlier Phase 0 statements where the connected services now show newer facts.

### Neon staging branch

- Neon branch `staging-rebuild-2026-12` (`br-calm-firefly-az20ekss`) exists, is READY, and is a child of the production branch. The `Madina Solution` database contains 51 public tables.
- The branch is **not protected**. Attempting to enable Neon branch protection returned a plan-entitlement error. Do not describe this control as enabled.
- A follow-up pattern-based aggregate review refined the earlier count-only concern. The 3 address rows have generic test/staging markers in recipient and location fields; all 3 address phone values match the configured public site contact. The 19 orders have generic markers in guest names/emails and shipping-address snapshots; all 19 guest phone/WhatsApp fields match the configured public site contact. These results suggest synthetic/demo placeholders rather than distinct customer contact records. No raw values were selected or printed.
- All 35 media rows currently have `storage_provider=local`, `purpose=staging_asset`, `visibility=private`, and `status=uploaded`. Aggregate checks show placeholder/staging markers in their URLs, staging markers in storage keys, generic prefixes in original filenames, empty metadata, no absolute HTTP URLs, and no references to a user, order or design revision. These look like staging fixtures, not inherited customer uploads. The local backing files themselves were not inspected.
- Therefore, populated columns alone must not be treated as proof that raw personal data remains. The audited address/order/media fields now look masked by marker-based aggregate checks, but this is not a complete audit of every PII-bearing table or provider credential.
- Checks also confirm zero non-null password hashes, zero external auth identity rows, zero password reset tokens, zero active payment methods and zero active newsletter subscribers.
- The `madina_staging_app` role exists but has SELECT, INSERT, UPDATE and DELETE on core tables such as users and orders. It is an application write role, not a read-only CI role. Do not give it to untrusted PR jobs or broad collaborators.
- No staging writes or masking operations were performed during this revalidation. The branch was inspected with aggregate/read-only queries only.
- Before connecting broad Vercel Preview or CI access to this branch, complete a whole-branch PII review beyond the audited address/order/media columns, inspect local media backing files or confirm they are generated placeholders, review/rotate inherited provider credentials, and verify the exact staging connection. Do not run blanket masking against fields already carrying staging markers, and do not restore the parent snapshot.
- Neon branch protection is unavailable on the current plan. Compensating controls must include restricted Neon project membership, restricted Vercel environment access, no production credentials in preview, and short-lived least-privilege credentials.

### GitHub and CI

- Repository visibility is currently **public**. This is a repository-level exposure decision; the connected checks do not establish that the entire commit history is free of credentials. Run a history-aware secret scan and review environment examples before publishing additional sensitive implementation details. Do not commit secrets.
- Pull request #5 remains open and draft. Current head commit at this revalidation: `49d721a60c1b5e0bd2bdba81a800a044a7c5ab96`.
- For that commit, Web CI, Android CI and Android/repository security all completed successfully. Android unit tests, lint, debug build, dependency audit, static checks and CodeQL Android analysis completed successfully.
- Passing CI validates compilation/static contracts/build, not end-to-end behavior, payment provider behavior, production safety, or Play Store readiness.

### Dashboard and Android scope

- The current admin dashboard is now operational-queue-first: four action queues, an order pipeline, quick actions and six recent orders. The earlier revenue-card finding is historical and has been addressed by removing the unverified revenue headline; it must not be reported as a current visible defect.
- The current native Android application is a Kotlin/Jetpack Compose catalogue MVP with search, product/service filters, item detail sheet, progressive catalogue loading and WhatsApp support entry. It is not yet a complete authenticated commerce app: customer login, cart/checkout, order tracking, payment, notifications and account management still need implementation and API contract tests.
- Android CI success means the current Android source builds/tests/lints. It does not mean the app is complete or ready for Play Store release.

### Release decision

Keep PR #5 in draft. Do not merge, promote production, or open broad preview access until staging data sanitization is completed and verified, repository secret-history review is complete, and authenticated browser tests pass.

#### Aggregate-only privacy verification addendum — 2026-12-21

A second pass checked schema-aware, aggregate-only indicators on the staging branch. No raw names, email addresses, phone numbers, street addresses, file paths, or message contents were selected or printed.

- **Users:** 4 rows; names and emails match generic test/demo markers; phone fields are empty; password hashes are empty. Earlier checks also found no external auth identities or password-reset tokens.
- **Addresses and orders:** 3 address rows have generic markers across recipient/location fields. Their phone values match the staging site's public contact setting. 19 orders have generic guest-name/email/shipping-snapshot markers; guest phone and WhatsApp values match the same public contact setting. Customer notes, admin notes and payment-proof references are empty.
- **Media and design files:** 35 media rows use the local provider and `staging_asset` purpose, with private visibility, staging/placeholder URL markers, staging storage-key markers, generic original-filename prefixes, empty metadata and no user/order/revision links. URLs are not absolute HTTP(S) URLs. The local backing files were not inspected. `design_revisions` is empty; all 19 order items have empty design-file arrays, notes and configuration.
- **Messages and reviews:** messages, reviews, article feedback, sales leads and quotations are empty. Seven notifications have generic markers in both title and message fields and are linked only to fixture user/order IDs.
- **Shipping and finance metadata:** 19 shipment rows have no tracking number, tracking URL or notes. 19 invoices have no notes or metadata. Nine payment rows have no provider payment ID or metadata; two carry successful status, so financial records must not be deleted merely to simplify staging. Two finance transaction rows have descriptions and no notes.
- **Subscribers and settings:** 3 subscriber rows have generic email markers and are all inactive. Staging contact settings for site email, address, phone and WhatsApp all match generic test/staging markers.
- **Testimonials:** 77 rows have generic name and content markers, no avatars, and one repeated company/role/name identity across the set. The company label itself does not match the generic marker patterns or site name; its actual value was not inspected, so it remains an explicit review item before public preview access.

**Conclusion:** The previously flagged non-empty address/order/media columns are not, by themselves, evidence of residual customer PII. Aggregate indicators now strongly suggest those audited fields are synthetic/staging placeholders. This is not a guarantee that every staging table, the repeated testimonial company label, local backing files, object-store credentials, or inherited provider credentials are safe. Continue to restrict Preview/Development access until those remaining items are reviewed. No data masking/update/delete was performed in this addendum.

### Customer address API hardening — 2026-12-21

- Code review found that `PATCH /api/account/addresses/{id}` previously spread the raw request body into the Drizzle update. That could allow fields outside the intended address form (including ownership-related fields) to be submitted.
- The handler now uses a strict Zod whitelist for address fields, rejects empty/unknown payloads, writes only parsed values, and retains the authenticated-owner predicate in the SQL update.
- Added `scripts/validate-api-security-contracts.mjs` and the `validate:api-security` npm script; Web CI runs this contract on pull requests.
- This is a source-level regression guard, not a substitute for authenticated integration tests against an isolated staging instance.

### Android backend integration review — 2026-12-21

- Added `docs/rebuild/ANDROID_BACKEND_API_GAPS.md`, based on a route-by-route review of the current branch.
- Confirmed mobile blockers include cookie-only web sessions with no Android CookieJar, no native social sign-in/session lifecycle, Firebase Console GitHub OAuth configuration and real sign-in tests still unverified, product-only legacy cart validation and missing shared product/service quote. Web social auth now targets Google/GitHub with server-side provider-ID matching and direct provider email verification. Public checkout options, transactional coupon validation, required order idempotency and decimal-string order-create amounts have been added to the branch; Android Retrofit contracts and serialization tests now cover checkout options and order creation.
- These are implementation gates, not claims that Android currently supports checkout or account management.

### Order idempotency and native order API — 2026-12-21

- Added migration `drizzle/0013_order_idempotency/migration.sql` and matching Drizzle/schema-sync declarations for four nullable historical-safe columns on `orders`, plus a unique index on the hashed idempotency key.
- `POST /api/orders` now requires a bounded `Idempotency-Key`. It stores SHA-256/HMAC hashes, scopes the key to the authenticated user or guest contact pair, fingerprints the validated payload, and stores the first response in the same transaction as the order/payment/items/history. Exact retries replay the original response; key reuse with another payload/scope returns 409.
- Web checkout persists the UUID key in `sessionStorage` for ambiguous network/5xx retries and clears it after a definitive response. It now includes the entered coupon code in the authoritative order request.
- Checkout-options and order-create endpoints return shipping/total amounts as decimal strings. The web UI converts only the displayed total; Android DTOs preserve decimal strings.
- Added Android `OrdersApi`, Hilt provider, request/response DTOs, UUID key generator and serialization tests. No Android checkout UI or native persistent retry state exists yet.
- Added static commerce contract checks and database-schema validation for the new idempotency fields. No database migration was executed in Neon; the SQL exists only in the PR branch.
