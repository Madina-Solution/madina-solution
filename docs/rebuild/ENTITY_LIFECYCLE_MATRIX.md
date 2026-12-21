# Madina Solution — Entity Lifecycle and Deletion Policy

**Scope:** Current application lifecycle review for the rebuild branch  
**Purpose:** Make every destructive action understandable, recoverable where feasible, and safe for orders, finance and historical references.

## Principles

1. CRUD buttons must perform real server-side operations and show their results.
2. "Delete" is not a single business operation. Use archive/deactivate for referenced content, cancellation for orders, void/reversal for financial entries, and permanent deletion only for data that is genuinely disposable.
3. A record being hidden from public pages is not the same as erasing it.
4. All privileged actions require server-side permissions and must be auditable.
5. If binary media is permanently removed from its storage provider, the UI must say so clearly before the operation.

## Lifecycle matrix

| Entity | Create / Read / Update | Current removal action | Restore path | Hard delete |
|---|---|---|---|---|
| Products | Admin CRUD and API permission checks | `isActive=false` | Edit/toggle `isActive=true` | Not appropriate where order items reference product data |
| Services | Admin CRUD and API permission checks | `isActive=false` | Edit/toggle `isActive=true` | Not appropriate where service orders/history exist |
| Categories | Admin CRUD | `isActive=false` | Existing active toggle | Avoid while products reference category |
| Portfolio | Admin CRUD | `isActive=false` | Edit `isActive=true` | Avoid after public links/SEO records exist |
| Articles | Admin CRUD, publish workflow | `isPublished=false`, clear `publishedAt` | PATCH `isPublished=true` and publish timestamp | Avoid; preserve article identity/SEO history |
| FAQs | Admin CRUD | `isActive=false` | Edit form status `Aktif di website` | Avoid where used by public content and schema |
| Testimonials | Admin CRUD | `isActive=false` | Edit form status `Aktif di website` | Avoid; retain evidence/history and editorial decisions |
| Reviews | Admin moderation | `isApproved=false` | Existing moderation action `isApproved=true` | Avoid; preserve review/moderation history |
| Navigation items | Admin CRUD | `isActive=false` | Existing active toggle | Avoid unless unreferenced and history no longer matters |
| Coupons | Admin CRUD | `isActive=false` | Existing active toggle | Avoid where applied to prior orders |
| Payment methods | Admin settings | `isActive=false` | Edit `isActive=true` | Do not remove while referenced by orders/payments |
| Shipping methods | Admin settings | `isActive=false` | Edit `isActive=true` | Do not remove while referenced by orders/shipments |
| Users / staff | Admin user management | `isActive=false` | Existing activation toggle | Do not erase identity tied to orders/audit events |
| Messages | Customer/admin inbox | Set `deleted_at` timestamp | Admin **Arsip pesan** panel groups the 500 most recently scanned archived messages by customer; **Pulihkan percakapan** restores the archived customer thread. Requires `messages.manage`; restore is audited. | Not during normal operations; subject to retention/legal policy |
| Media objects | Media Manager | Storage object is permanently deleted, then DB row is tombstoned with `deletedAt` | No application restore. Requires an independent storage backup/version if available. | **Irreversible at storage level.** Keep explicit confirmation and warning |
| Orders | Status workflow, details, assignment and design revisions | Transition to `cancelled` only through valid state machine | Reopen only through a specifically designed transition, not direct status editing | Never hard-delete in ordinary admin workflow |
| Payments / refunds / settlement / payouts | Provider workflows and reconciliation | Provider-specific failure, refund, reversal or correction | Follow corresponding provider/reconciliation process | Never hard-delete financial evidence |
| Finance transactions | Ledger create/read; status correction | Reasoned `void` with audit record | No direct unvoid; use a new correcting entry if required | Never hard-delete posted ledger history |
| Audit logs | Append-only history | No delete endpoint | Not applicable | Never hard-delete |

## Confirmed implementation details

- Admin API handlers for articles, FAQs, testimonials, reviews, navigation items, payment methods and shipping methods now update publication/active flags instead of deleting their rows.
- Customer and admin message DELETE operations now set `messages.deleted_at`; normal inbox and unread counts exclude archived messages.
- The additive message archive migration is `drizzle/0012_message_archive/migration.sql`. The branch's schema synchronizer and schema validator also require the new column and index.
- Staging database `Madina Solution` already has `messages.deleted_at` and `messages_deleted_at_idx`; the least-privilege staging DB role can select/update the table.
- FAQ and testimonial forms include active status controls so an editor can reactivate those records without creating duplicates.
- Finance entries can only be voided with a reason, and automatic payment ledger entries are explicitly blocked from manual voiding. Orders update through `isValidTransition` and append an `orderStatusHistory` record.
- Media deletion is intentionally different: the binary is removed from the storage provider first. It cannot be restored from the database tombstone alone.

## Gaps to close before calling lifecycle management complete

1. The admin archived-message view and conversation restore action are implemented. Verify the workflow with an authenticated `messages.manage` account in staging, including restoring one thread and confirming the messages reappear in the active inbox. The archive view scans a maximum of 500 latest archived message rows per request; older archives may need pagination if volume grows.
2. Decide a formal retention schedule for messages, media metadata, audit history and customer data. Legal erasure requests should be a separate controlled workflow, not a generic Delete button.
3. Add dependency-aware UI explanations before deactivation or deletion, including linked orders, usage counts and public visibility.
4. Add an explicit media backup/version policy before promising restoration of deleted uploads.
5. Verify every module's create, read, update, archive, restore and confirmation behavior in browser-based E2E tests under each permitted role.

## Release rule

No bulk purge, schema destructive change, financial history deletion or production migration is included in this lifecycle slice. Run new schema and E2E checks only against the isolated sanitized staging branch, and promote only after review.


### Staging database verification of message archive/restore

A reversible SQL-level probe was executed only against Neon staging using the least-privilege `madina_staging_app` role:

1. Inserted one synthetic message between the sanitized staging customer and manager accounts.
2. Set `deleted_at` and verified it appeared in the archived customer-thread query (`archived_for_customer = 1`).
3. Cleared `deleted_at` for the archived customer thread and verified the message returned to the active query (`active_after_restore = 1`).
4. Deleted the synthetic probe row at the end of the test.

The staging table returned to zero rows after cleanup. This verifies the database state transition only; it does not replace authenticated browser/API E2E testing of the admin archive UI and audit event.
