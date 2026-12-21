# Madina Solution — Rebuild Program

**Status:** Phase 0 baseline and quality gates  
**Baseline branch:** `main`  
**Baseline commit:** `88b012916aad3226b6e0e5581902c403ab77dd07`  
**Work branch:** `rebuild/phase-0-quality-gates`  
**Production URL:** https://madinasolution.vercel.app

## 1. Objective

Reduce the effort required to complete common customer and operator tasks without removing business capability. The rebuild is an incremental modular-monolith refactor, not a rewrite of the database, authentication system, payment integrations, or framework.

The target experience has three clearly separated surfaces:

- **Public:** discovery, trust, content, product/service selection, contact and checkout entry.
- **Customer workspace:** one activity center for orders, quotes, files, messages, addresses and account settings.
- **Admin workspace:** operational work organized around outcomes, not around a long list of technical modules.

The public site should remain SEO-indexable. Customer and admin routes must remain private, permission-checked and excluded from indexing.

## 2. Verified baseline facts

Facts below were checked against the current GitHub default branch and connected platform metadata on 2026-12-21.

- Repository: `Madina-Solution/madina-solution`; default branch: `main`.
- Application: Next.js App Router, TypeScript, React, Tailwind CSS 4, Drizzle ORM and Neon PostgreSQL.
- Package scripts already include typecheck, lint and static contract validators for navigation, integrity, media, social auth, access, persistence, UI, commerce, i18n, structured data, security/scale, customer context, SEO and runtime.
- The current app already separates route groups into `(public)`, `(auth)` and `(admin)`.
- Admin access is checked in the server layout using `admin.access`; route permissions are also mapped centrally and checked in the proxy. The client admin shell separately maintains an `ADMIN_ROLES` allow-list. This duplication must be removed only after a regression-tested single-source-of-truth change.
- The admin sidebar currently exposes Dashboard and Control Center plus five navigation groups: Commerce, Operasional, Pelanggan, Konten and Sistem. The information architecture is capable but still asks operators to scan many destinations.
- The admin dashboard's revenue card currently sums `orders.total` for all orders created in the month without filtering payment state, refunds, voids or settlement state. It is therefore an **order-value proxy**, not verified recognized revenue. Do not use this card as an accounting number until its definition is corrected and reconciled.
- Existing workflow files include Android CI, Android release, Android security and a manually triggered staging DB schema audit. This change must not replace or weaken Android workflows.
- Neon currently reports a single `production` branch for the Madina Solution project. No isolated staging branch was returned. The production branch is currently reported as unprotected.
- Vercel project `madinasolution` has a READY production deployment and SSO protection configured with `all_except_custom_domains`. The configured site host `madinasolution.vercel.app` is a Vercel-provided domain, not evidence of a customer-owned custom domain. Do not assume the public host is exempt from SSO: verify anonymous browser access and crawler access separately before changing protection.
- GitHub reports the `main` branch as unprotected with required status checks disabled.
- No production database mutation, deployment, environment-variable read, credential access or destructive operation was performed during Phase 0.

## 3. Critical risks and constraints

### P0 — release and data safety

1. There is no verified isolated Neon staging branch in the current project metadata. Do not run migrations, seeds, destructive tests or schema-changing commands against production.
2. The default branch has no required status checks. A direct push can bypass review and CI.
3. The current revenue metric can overstate collected revenue because it aggregates order totals without payment/refund/settlement semantics.
4. The admin client role allow-list duplicates the central permission system. UI visibility must never be treated as authorization; server/API ownership and permission checks remain authoritative.
5. Payment callbacks, idempotency, order state transitions, refunds, payouts, settlements, inventory reservations, audit logs and customer-owned media are business-critical. Preserve their invariants and history.

### P1 — task and navigation friction

1. Keep one obvious route to complete a task. Prefer inline actions, tabs, drawers and contextual detail panels over unnecessary page hops.
2. Do not compress unrelated operations into a giant page. Use progressive disclosure and keep distinct work domains understandable.
3. Simplify labels and navigation, but preserve stable route URLs and provide redirects/aliases when moving pages.
4. Dashboard cards must lead to a filtered work queue or a detail view that explains the number. A card with no actionable destination is not a useful control.

### P2 — observability and maintenance

1. Establish build, lint, typecheck, contract tests and preview verification as required release gates.
2. Add error, latency, failed-payment, webhook-retry, failed-job and database-pool monitoring before claiming production readiness.
3. Do not drop indexes based only on "unused" counters; validate query plans and workload first.

## 4. Target information architecture

### Public navigation

Keep the primary navigation compact:

- Beranda
- Produk
- Layanan
- Portofolio
- Insight
- Kontak

Account and cart actions are utilities, not extra top-level content categories.

### Customer workspace

Use one account/activity center with five destinations:

1. Ringkasan
2. Pesanan
3. Favorit
4. Pesan & Notifikasi
5. Profil & Alamat

Order detail should hold the timeline, payment, design approval, production, delivery, files and support context. Do not force users to jump between unrelated account pages to understand one order.

### Admin workspace

Use six outcome-oriented workspaces:

1. Ringkasan
2. Penjualan — orders, quotations, leads and customers
3. Katalog & Konten — products, services, categories, portfolio, articles and media
4. Studio & Produksi — design queue, approvals, work orders, production, quality control and shipping handoff
5. Keuangan — payments, refunds, settlements, payouts and reconciliation
6. Sistem & Pengaturan — users, roles, settings, audit and integrations

This is a navigation grouping proposal, not permission consolidation. Every item remains visible only when the user's central permission map allows it.

## 5. Core task flows

### Customer purchase

Public product/service → configure options → upload artwork (ownership checked) → quote/cart → checkout → payment → one order activity timeline → approval/production/delivery → completion.

Keep validation and errors at the point of action. Do not make the customer re-enter data already captured.

### Operator order handling

Action queue → order detail side panel/page → verify brief/payment → request or approve design → production stages → quality check → dispatch → completion.

Status transitions must follow the existing state machine. Never allow arbitrary status edits from a generic CRUD form.

### Content management

List/search/filter → create or edit in a focused form → preview → publish/unpublish → archive/restore. Use a consistent action pattern across modules.

## 6. CRUD and deletion policy

Every manageable entity should provide a complete and consistent create/read/update/delete-or-archive lifecycle, but "everything can be hard-deleted" is not a safe requirement.

- Use archive/soft-delete plus restore for products, services, categories, content, media references and other entities with downstream references.
- Permit hard deletion only for unreferenced, non-financial records after dependency checks and explicit confirmation.
- Never erase financial ledgers, payment attempts, settled transactions, invoices, refunds, payout records, webhook event history or audit history to make a screen look clean. Use void, reversal, correction or cancellation records with actor, timestamp and reason.
- Show why deletion is blocked and what dependencies must be resolved.
- A successful mutation must update the visible list/detail state and provide a clear result; no fake buttons or silent no-op actions.

## 7. Architecture decisions

- Retain Next.js App Router, TypeScript, React, Tailwind 4, Drizzle and Neon unless a measured technical constraint justifies a change.
- Prefer a modular monolith with domain boundaries over microservices.
- Maintain one canonical permission map, one canonical order-state transition service and explicit ownership checks.
- Keep business logic out of UI components and route handlers where it can be tested independently.
- Preserve existing public URLs, canonical URLs, metadata, sitemap and structured data.
- Use server components for data-heavy pages by default; add client state only for real interactions.
- Do not add new dependencies without explaining why an existing primitive is insufficient.

## 8. Delivery phases

### Phase 0 — baseline and safety gates (this change)

- Record the verified baseline and critical risks.
- Add web-specific GitHub Actions static quality gates.
- Keep Android CI/release/security workflows intact.
- Do not touch production data or production deployment.

### Phase 1 — workflow and data contract audit

- Map every public, customer and admin route to an owner, permission, purpose and primary action.
- Trace each core flow through UI → API → service → Drizzle query → table → external provider.
- Reconcile revenue, payment and refund definitions with actual ledger/settlement data.
- Identify duplicate authorization logic, dead links, no-op controls, repeated forms and orphan pages.
- Produce an entity lifecycle matrix: create, read, update, archive, restore, hard-delete eligibility, audit event and dependency constraints.

### Phase 2 — isolated staging and test harness

- Provision an isolated Neon staging branch through an approved, documented process. Do not copy production personal data into staging without masking/minimization.
- Configure Vercel Preview and GitHub Actions to use staging-only credentials.
- Add database migration dry-run, migration forward test, rollback/recovery rehearsal and seeded synthetic fixtures.
- Add Playwright end-to-end coverage for login, permissions, customer order, payment test mode, admin processing and CRUD lifecycles.

### Phase 3 — navigation and application shell

- Implement the public/customer/admin shell separation.
- Reduce top-level destinations while preserving existing deep links.
- Add breadcrumbs or contextual back links only where hierarchy is genuinely needed.
- Ensure search controls actually search and keyboard shortcuts have a visible, accessible result.
- Verify responsive behavior at mobile, tablet and desktop breakpoints.

### Phase 4 — vertical feature slices

Refactor one complete business workflow at a time. Start with order handling, then catalog/content, customer workspace, production, and finance. Each slice includes UI, API authorization, validation, persistence, audit trail, tests and documentation.

### Phase 5 — release hardening

- Run static contracts, unit/integration tests, E2E, accessibility, security checks and production build.
- Validate preview against synthetic fixtures and a read-only production smoke test.
- Promote only the exact tested commit/build after explicit release approval.
- Verify runtime errors, payment/webhook health, DB connections, critical pages and rollback readiness.

## 9. GitHub and Vercel release rules

- Use pull requests; do not push directly to `main`.
- Require CI checks before merge. Branch-protection settings are an owner-level decision and must be enabled after confirming the maintainers and emergency recovery path.
- Use preview deployments for PRs. Preview environment variables must point only to staging/test services.
- Keep production secrets in protected environments. Never print secret values or upload `.env`, credentials, auth state or database dumps as artifacts.
- Pin GitHub Actions to reviewed commit SHAs.
- A production release requires a separately approved release step. CI success alone is not permission to deploy.
- Keep the existing Android pipelines unchanged.

## 10. Definition of done

A change is complete only when:

- The customer or operator can finish the intended task with fewer steps and without losing context.
- The UI action has a real backend effect and a clear success/failure state.
- Server-side permission and ownership checks are enforced.
- Data integrity, audit history and existing state machines remain valid.
- Public SEO routes and canonical URLs remain correct.
- Mobile and desktop layouts are usable and accessible by keyboard.
- Typecheck, lint, static contract tests, integration tests, E2E and production build pass.
- The PR includes changed routes, migrations, risks, test evidence and rollback notes.
- No unapproved production migration, data deletion or deployment occurred.

## 11. Immediate next work

1. Run the new web CI on this branch and resolve any pre-existing failures without masking them.
2. Create a complete route/permission/action inventory.
3. Verify a staging Neon branch and staging Vercel environment before touching application behavior.
4. Correct the revenue metric only after the accounting definition is agreed and reconciled to payment/refund records.
5. Begin with one narrow, testable order-workflow slice rather than changing every page at once.


## 12. Staging and preview safety work completed (2026-12-21)

The following setup was completed after the initial baseline audit. Production was not modified.

- Neon child branch `staging-rebuild-2026-12` (`br-calm-firefly-az20ekss`) was created from production at a point-in-time snapshot.
- The child branch was checked against the real database name `Madina Solution` and PostgreSQL 18 schema. It contains the same 51 public tables as the production snapshot.
- Staging user identities were anonymized, password hashes and external identity mappings removed, customer addresses and order recipient details replaced with synthetic values, newsletter addresses masked, messages/notifications/reviews/leads/quotations and other personal text replaced, and media URLs replaced with a neutral placeholder. Payment method bank details and provider references were removed; live payment methods were disabled; outbox events were marked processed; AdSense was disabled and site contact/location settings replaced with test values.
- Post-mask verification confirmed: 4/4 users masked and disabled; 3/3 addresses sanitized; 19/19 orders sanitized; 35/35 media references redacted; 77/77 testimonials anonymized; 5/5 payment methods disabled and bank fields removed; no password reset tokens or OAuth identity mappings remain; no unprocessed outbox events remain.
- Neon role `madina_staging_app` was created with read/write privileges limited to the `Madina Solution` database and `public` schema. Vercel Preview/Development `DATABASE_URL` points to this role on the staging branch.
- Vercel environment targets were separated: production `DATABASE_URL` is Production-only; the sanitized staging connection is used by Preview and Development. Non-production environments use a separate `SESSION_SECRET`, `PAYMENT_PROVIDER=manual`, and `EMAIL_PROVIDER=console`. Preview also uses the branch alias as `NEXT_PUBLIC_SITE_URL`.
- Neon branch protection was attempted but the current account plan does not support protected branches. The staging branch is therefore **separate but not Neon-protected**. Do not treat it as access-controlled by Neon branch protection. Restrict console/project access and keep production release approval separate.
- A dedicated static placeholder `public/staging-placeholder.svg` was added so redacted media does not refer to live customer files.

### Remaining staging caveats

1. Neon branch protection is unavailable on the current plan. Upgrade or an alternative access-control policy is needed before granting broad team access to this staging branch.
2. Branch data initially inherited from production; masking was run before Vercel Preview/Development was pointed at it. Treat this branch as test-only and do not restore the raw parent snapshot into it.
3. This is a cloned dataset with anonymization, not a fully synthetic seed dataset. New test fixtures must use synthetic identities and files only.
4. Vercel's env variables are encrypted and their values were not printed. Their target scopes and keys were verified without decrypting secrets.
5. Production DB and production environment variable values were not changed. No migrations, seeds or tests wrote to production.


## 13. First UX vertical slice and preview verification

The initial admin shell and dashboard refactor is now included in this branch:

- Admin sidebar destinations use Indonesian labels: Ringkasan, Pusat Kendali, Penjualan, Katalog & Konten, Studio & Produksi, Keuangan, and Sistem & Pengaturan.
- The duplicate client-side `ADMIN_ROLES` allow-list was removed from the admin shell. The shell now checks the centralized `admin.access` permission; server layout, proxy route permission map, and API permission checks remain in place.
- The admin landing dashboard was reduced to four actionable operational queues: pending confirmation, design review, quality control and ready-to-ship. It retains an order pipeline and the six newest orders, with shortcut visibility based on role permissions.
- The dashboard no longer presents gross order value as a headline revenue KPI. An order amount is not proof of collected or settled revenue; accounting metrics remain a separate follow-up requiring reconciliation against payment, refund and settlement records.
- The preview deployment was checked over HTTP: public home, `/robots.txt`, `/admin` and `/api/health` returned HTTP 200 after same-origin redirects where applicable. At the tested deployed revision, public home and admin/login responses included `X-Robots-Tag: noindex, nofollow, noarchive`; preview `robots.txt` returned `User-Agent: * / Disallow: /`. An unauthenticated request to `/admin` resolved to the login page.
- The tested preview's health endpoint correctly showed DB connected and safe payment/email modes, but still reported `NODE_ENV=production` as its environment label. A subsequent branch commit changes health reporting to prefer `VERCEL_ENV`; that change requires its own completed deployment verification before it can be called verified.


## 14. CRUD lifecycle policy

The entity lifecycle matrix is recorded in [ENTITY_LIFECYCLE_MATRIX.md](ENTITY_LIFECYCLE_MATRIX.md). Content/configuration and messages use archive/deactivation; orders and financial ledgers retain explicit state/void/reversal rules; media deletion is irreversible at the storage provider and is presented with a permanent-deletion warning. The admin inbox now includes a permission-guarded archive panel grouped by customer thread, with a single action to restore all archived messages in that thread. The remaining release gate is an authenticated staging browser test.


### Media-reference masking follow-up

After reviewing all media-like columns in the staging schema, the following inherited production references were also neutralized on staging:

- Product thumbnails and galleries (81 product rows).
- Service thumbnails and galleries (16 service rows).
- Category images (8 category rows).
- Article thumbnails and per-article canonical URL overrides (13 article rows).
- Portfolio thumbnails and image arrays (18 portfolio rows).
- Payment-method logos, design revision file/preview URLs, review image arrays, message attachments and order-item design file arrays.

Post-update verification returned zero unredacted external thumbnails/image arrays in those content tables, zero remaining article canonical overrides, zero payment-method logos, zero design file URLs, zero review/message attachments and zero order-item design files. These updates were applied only to the staging child branch. The public brand logo in site settings remains, since it is a public brand asset rather than customer media.


### Archived conversation recovery

- The admin inbox now exposes an **Arsip pesan** panel, protected by the `messages.manage` permission at the API boundary.
- Archived records are grouped by customer thread. The view scans up to 500 latest archived message rows per request; older history may require pagination if message volume grows.
- **Pulihkan percakapan** clears `deleted_at` on all archived messages between that customer and the other participant, and writes a `MESSAGE_THREAD_RESTORED` audit event with the restored count.
- The static CRUD contract now checks the protected archive listing, audit-backed restore endpoint, and admin archive-panel action. A real authenticated staging browser test is still required to verify the complete interaction end to end.


### Staging archive lifecycle verification

- The `messages.deleted_at` column and `messages_deleted_at_idx` index were applied only on Neon child branch `br-calm-firefly-az20ekss`.
- A staging-only synthetic fixture test inserted two support messages, archived both, restored the full customer thread, verified both messages were active again, then removed the synthetic fixture rows. The final fixture count was zero.
- No production database, production environment variable, or production deployment was modified by this test.
- The admin archive UI lists grouped customer threads and restores all archived messages for the selected customer in one action. The API requires `messages.manage` and records `MESSAGE_THREAD_RESTORED` with the number of restored messages.
- The listing scans a maximum of 500 recent archived messages per request. Add cursor pagination if archived message volume grows beyond this operational bound.
- Authenticated end-to-end browser verification with a staging role that has `messages.manage` remains a release gate.


### Staging database verification of message archive/restore

A reversible SQL-level probe was executed only against Neon staging using the least-privilege `madina_staging_app` role:

1. Inserted one synthetic message between staging fixture customer and manager accounts.
2. Set `deleted_at` and verified it appeared in the archived customer-thread query (`archived_for_customer = 1`).
3. Cleared `deleted_at` for the archived customer thread and verified the message returned to the active query (`active_after_restore = 1`).
4. Deleted the synthetic probe row at the end of the test.

The staging table returned to zero rows after cleanup. This verifies the database state transition only; it does not replace authenticated browser/API E2E testing of the admin archive UI and audit event.


### Public page density follow-up

- Product catalogue first render now shows 12 cards, with a same-page **Tampilkan produk lainnya** action revealing another 12 at a time. Filters, search and sorting retain their URL contract; the grid component is keyed by the validated query parameters so changing filters/sort resets the reveal count without an effect-driven state update.
- Services landing now presents four featured services and four compact browse-by-need panels (Design, Digital Printing, Advertising, Paket Bisnis). Individual route links remain available inside native disclosure panels rather than repeating full image cards below the featured list.
- Homepage highlight counts have been reduced to 3 services, 4 products, 3 testimonials and 4 FAQs. The lower CTA no longer repeats the public statistics already shown in the Why Us section. Full catalogue/detail pages remain unchanged.
- These UI changes are committed on the rebuild branch and guarded by the UI contract. Deployment/browser smoke verification is pending the latest successful Web CI and Vercel preview.


### Admin overview navigation simplification

- The sidebar now exposes one primary overview destination: `Ringkasan`. The previous second top-level dashboard item (`Pusat Kendali`) was removed from the sidebar to avoid two competing dashboard entries.
- The cross-functional monitoring page remains available at the existing `/admin/control-center` URL and is reached from a contextual `Aktivitas & pemantauan` action on the Ringkasan header. No existing URL was removed.
- Its role-aware content remains distinct: manual payment verification queue, completed-but-unpaid order count, active work count, recent order/payment activity, and shortcuts to customer service, user roles and ledger. The page title/copy now clearly describes monitoring rather than a second general overview.
- Existing `dashboard.view` route permission and page-level admin access checks remain unchanged; the UI contract guards the single-sidebar-entry pattern.


### Customer account server boundary

- The customer account route layout is now a server component that calls getSession() before rendering any account page. Anonymous sessions are redirected to /login; non-customer roles are redirected to /admin.
- Client-side navigation/auth state remains in the extracted account-shell.tsx, preserving the compact five-destination navigation, grouped secondary settings and notification bell.
- A UI contract asserts that the account route layout is not a client component and requires the server-side customer role check.
- This closes the earlier gap where the account page's first response could return an unauthenticated app shell before client redirect. Account APIs already require a session and scope records to session.userId.


## 15. Revalidation update — 2026-12-21

This section supersedes earlier baseline statements where newer platform evidence is available.

- Neon staging child branch `staging-rebuild-2026-12` exists and is READY with 51 public tables. It is not protected because the current Neon plan does not include protected branches.
- Follow-up pattern-based aggregate checks refine the earlier count-only warning: all 3 address rows have generic test/staging markers in recipient/location fields and their phone values match the configured public site contact; all 19 orders have generic markers in guest name/email/shipping snapshot fields and guest phone/WhatsApp values matching the public site contact. All 35 media rows are local `staging_asset` fixtures with URL placeholder/staging markers, staging storage keys, generic original-filename prefixes, empty metadata, no absolute HTTP URLs and no user/order/revision links. These audited fields appear masked; raw values were not selected or printed. Local backing files and other PII-bearing tables still require review.
- Zero password hashes, external identity rows, reset tokens, active payment methods and active newsletter subscribers were found.
- The `madina_staging_app` role has SELECT/INSERT/UPDATE/DELETE privileges on core tables; it is not appropriate as a general CI read-only credential.
- No masking write was run in this revalidation. Only aggregate read-only queries were used. Do not connect broad Preview/Development access to this database until masking is complete.
- Repository visibility is public. A successful workflow secret scan of current files is not a substitute for a history-aware secret review.
- At the time of this revalidation, PR #5 head was `6c3ea045ee86386403d37fc164777b22305fe235`. Web CI, Android CI and Android/repository security checks passed for this head. Recheck these statuses after any subsequent commit.
- Current Android implementation is a public catalogue MVP, not a full commerce/account application. Authentication, checkout, payment, order tracking, notification and account workflows remain future work.
- The admin overview no longer displays a gross-order-value revenue KPI. It is focused on four actionable operational queues, an order pipeline and six recent orders.

### Follow-up aggregate privacy review — 2026-12-21

The newer, schema-aware aggregate review found:
- 4 users with generic names/emails, no phone numbers and no password hashes.
- 3 address rows and 19 guest-order snapshots with generic test/staging markers; their contact phone fields match the staging public-site contact setting.
- 35 local `staging_asset` media rows with placeholder/staging URL and storage markers, generic original-filename prefixes, empty metadata and no user/order/revision references. The local backing files were not inspected.
- Empty messages, reviews, design revisions, article feedback, sales leads and quotations. Seven notifications contain generic title/message markers; 3 newsletter subscribers have generic email markers and are inactive.
- 19 shipments have no tracking identifiers/URLs or notes; 19 invoices have no notes/metadata; 9 payment rows have no provider IDs/metadata. Do not delete financial records; two payment rows have successful status.
- 77 testimonials have generic names/content and no avatars, but one repeated company label does not match known generic markers. Confirm that label is a staging fixture before public preview access.

The previous warning based only on non-empty columns was too broad. These aggregate markers suggest the audited contact and media references are staging fixtures, not raw customer contact data. This remains an aggregate review, not proof that every table or local backing file is sanitized. No staging data was updated or deleted.
