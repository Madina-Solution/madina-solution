import fs from "node:fs";
import path from "node:path";

const root = process.cwd();
const read = (rel) => fs.readFileSync(path.join(root, rel), "utf8");
const hasDeleteHandler = (source) => /export\s+async\s+function\s+DELETE\b/.test(source);
const checks = [];
const assert = (label, condition) => checks.push([label, Boolean(condition)]);

const archiveRules = [
  ["Articles are unpublished, not hard-deleted", "src/app/api/admin/articles/[id]/route.ts", ["db.update(articles)", "isPublished: false", "ARTICLE_UNPUBLISHED"], "db.delete(articles)"],
  ["FAQs are deactivated, not hard-deleted", "src/app/api/admin/faqs/[id]/route.ts", ["db.update(faqs)", "isActive: false", "FAQ_DEACTIVATED"], "db.delete(faqs)"],
  ["Testimonials are deactivated, not hard-deleted", "src/app/api/admin/testimonials/[id]/route.ts", ["db.update(testimonials)", "isActive: false", "TESTIMONIAL_DEACTIVATED"], "db.delete(testimonials)"],
  ["Reviews are unpublished, not hard-deleted", "src/app/api/admin/reviews/[id]/route.ts", ["db.update(reviews)", "isApproved: false", "REVIEW_UNPUBLISHED"], "db.delete(reviews)"],
  ["Navigation items are deactivated, not hard-deleted", "src/app/api/admin/navigation/[id]/route.ts", ["db.update(navigationItems)", "isActive: false", "NAVIGATION_ITEM_DEACTIVATED"], "db.delete(navigationItems)"],
  ["Payment methods are deactivated to preserve order references", "src/app/api/admin/payment-methods/[id]/route.ts", ["db.update(paymentMethods)", "isActive: false", "PAYMENT_METHOD_DEACTIVATED"], "db.delete(paymentMethods)"],
  ["Shipping methods are deactivated to preserve order references", "src/app/api/admin/shipping-methods/[id]/route.ts", ["db.update(shippingMethods)", "isActive: false", "SHIPPING_METHOD_DEACTIVATED"], "db.delete(shippingMethods)"],
];

for (const [label, rel, required, forbidden] of archiveRules) {
  const source = read(rel);
  assert(label, required.every((token) => source.includes(token)) && !source.includes(forbidden));
}

const messageFiles = [
  "src/app/api/account/messages/route.ts",
  "src/app/api/account/messages/[id]/route.ts",
  "src/app/api/admin/messages/route.ts",
  "src/app/api/admin/messages/[id]/route.ts",
];
assert(
  "Customer and admin message DELETE endpoints use deleted_at soft archive",
  messageFiles.every((rel) => {
    const source = read(rel);
    return source.includes("deletedAt") && !source.includes("db.delete(messages)");
  }),
);
assert(
  "Archived-message thread listing and restore require messages.manage and write audit history",
  read("src/app/api/admin/messages/archived/route.ts").includes('hasPermission(session.role, "messages.manage")') &&
  read("src/app/api/admin/messages/archived/route.ts").includes("isNotNull(messages.deletedAt)") &&
  read("src/app/api/admin/messages/archived/route.ts").includes("limit(500)") &&
  read("src/app/api/admin/messages/archived/route.ts").includes("MESSAGE_THREAD_RESTORED"),
);
assert(
  "Admin inbox exposes a grouped archive panel and conversation restore",
  read("src/app/(admin)/admin/messages/page.tsx").includes("Arsip pesan") &&
  read("src/app/(admin)/admin/messages/page.tsx").includes("handleRestoreArchived") &&
  read("src/app/(admin)/admin/messages/page.tsx").includes("Pulihkan percakapan"),
);
assert(
  "Normal message queries and unread badge exclude archived records",
  read("src/app/api/account/messages/route.ts").includes("isNull(messages.deletedAt)") &&
  read("src/app/api/admin/messages/route.ts").includes("isNull(messages.deletedAt)") &&
  read("src/app/(admin)/admin/layout.tsx").includes("isNull(messages.deletedAt)"),
);
assert(
  "Message archive schema and additive sync/index are declared",
  read("src/db/schema.ts").includes('deletedAt: timestamp("deleted_at")') &&
  read("scripts/ensure-db-schema.mjs").includes('table: "messages", column: "deleted_at"') &&
  read("scripts/ensure-db-schema.mjs").includes("messages_deleted_at_idx") &&
  read("scripts/validate-db-schema.mjs").includes('["messages", "deleted_at"]'),
);

assert(
  "Message archive list is restricted to message managers and groups by customer",
  read("src/app/api/admin/messages/archived/route.ts").includes('hasPermission(session.role, "messages.manage")') &&
  read("src/app/api/admin/messages/archived/route.ts").includes('sender?.role === "customer"') &&
  read("src/app/api/admin/messages/archived/route.ts").includes("threads: [...threads.values()]"),
);
assert(
  "Whole archived conversation restore is permission-guarded and audited",
  read("src/app/api/admin/messages/archived/route.ts").includes("export async function PATCH(request: NextRequest)") &&
  read("src/app/api/admin/messages/archived/route.ts").includes('hasPermission(session.role, "messages.manage")') &&
  read("src/app/api/admin/messages/archived/route.ts").includes("deletedAt: null") &&
  read("src/app/api/admin/messages/archived/route.ts").includes('action: "MESSAGE_THREAD_RESTORED"') &&
  read("src/app/(admin)/admin/messages/page.tsx").includes("Pulihkan percakapan"),
);
// Archive/restore controls must be reachable from the admin editing workflow.
assert(
  "FAQs can be reactivated from the existing edit form",
  read("src/app/api/admin/faqs/[id]/route.ts").includes("isActive: z.boolean().optional()") &&
  read("src/app/(admin)/admin/faqs/page.tsx").includes("isActive: faq.isActive") &&
  read("src/app/(admin)/admin/faqs/page.tsx").includes("checked={form.isActive}") &&
  read("src/app/(admin)/admin/faqs/page.tsx").includes("Diarsipkan"),
);
assert(
  "Testimonials can be reactivated from the existing edit form",
  read("src/app/api/admin/testimonials/[id]/route.ts").includes("isActive: z.boolean().optional()") &&
  read("src/app/(admin)/admin/testimonials/page.tsx").includes("isActive: t.isActive") &&
  read("src/app/(admin)/admin/testimonials/page.tsx").includes("checked={form.isActive}") &&
  read("src/app/(admin)/admin/testimonials/page.tsx").includes("Diarsipkan"),
);
assert(
assert(
  "Review moderation API accepts only a validated approval flag",
  read("src/app/api/admin/reviews/[id]/route.ts").includes("reviewModerationSchema.safeParse(body)") &&
  read("src/app/api/admin/reviews/[id]/route.ts").includes(".strict()") &&
  read("src/app/api/admin/reviews/[id]/route.ts").includes("isApproved: parsed.data.isApproved") &&
  !read("src/app/api/admin/reviews/[id]/route.ts").includes("set({ ...body"),
);
  "Review moderation supports re-approval after unpublishing",
  read("src/app/api/admin/reviews/[id]/route.ts").includes("isApproved") &&
  read("src/app/(admin)/admin/reviews/page.tsx").includes("handleModerate(r.id, true)"),
);
assert(
  "Catalog, navigation and checkout methods expose activation controls",
  read("src/app/(admin)/admin/products/page.tsx").includes("handleToggle(p.id,\"isActive\"") &&
  read("src/app/(admin)/admin/services/page.tsx").includes("handleToggle(s.id") && read("src/app/(admin)/admin/services/page.tsx").includes("isActive") &&
  read("src/app/(admin)/admin/categories/page.tsx").includes("handleToggleActive(cat.id, cat.isActive)") &&
  read("src/app/(admin)/admin/navigation/page.tsx").includes("handleToggleActive(item)") &&
  read("src/app/(admin)/admin/payment-methods/page.tsx").includes("form.isActive") &&
  read("src/app/(admin)/admin/shipping-methods/page.tsx").includes("form.isActive"),
);
assert(
  "User deactivation is reversible through isActive, not hard delete",
  read("src/app/api/admin/users/[id]/route.ts").includes("typeof body.isActive === \"boolean\"") &&
  !hasDeleteHandler(read("src/app/api/admin/users/[id]/route.ts")),
);

// Monetary history is voided/reversed, not erased. Automatic payment ledger entries
// are blocked from manual void so that payment correction follows the payment flow.
const finance = read("src/app/api/admin/finance/[id]/route.ts");
assert(
  "Finance transaction correction uses reasoned void and audit trail",
  finance.includes('z.literal("void")') &&
  finance.includes("FINANCE_TRANSACTION_VOIDED") &&
  finance.includes("SYSTEM_LEDGER") &&
  !hasDeleteHandler(finance),
);
assert(
  "Order updates use validated state transitions and append status history",
  read("src/app/api/admin/orders/[id]/status/route.ts").includes("isValidTransition") &&
  read("src/app/api/admin/orders/[id]/status/route.ts").includes("orderStatusHistory") &&
  !hasDeleteHandler(read("src/app/api/admin/orders/[id]/status/route.ts")),
);

// Media is intentionally a different lifecycle: the API deletes the binary
// from its storage provider before retaining a tombstone row. It is irreversible
// without an external storage backup, so the UI must say so explicitly.
assert(
  "Media removal explicitly deletes storage and warns that it cannot be undone",
  read("src/app/api/admin/media/[id]/route.ts").includes("storage.delete(item.storageKey)") &&
  read("src/app/api/admin/media/[id]/route.ts").includes("deletedAt: new Date()") &&
  read("src/app/(admin)/admin/media/page.tsx").includes("Tindakan ini tidak dapat dibatalkan."),
);
assert(
  "Admin UI labels content and checkout actions as archive/deactivation",
  read("src/app/(admin)/admin/articles/page.tsx").includes("Artikel diarsipkan") &&
  read("src/app/(admin)/admin/faqs/page.tsx").includes("FAQ dinonaktifkan") &&
  read("src/app/(admin)/admin/testimonials/page.tsx").includes("Testimoni dinonaktifkan") &&
  read("src/app/(admin)/admin/payment-methods/page.tsx").includes("Metode pembayaran dinonaktifkan") &&
  read("src/app/(admin)/admin/shipping-methods/page.tsx").includes("Metode pengiriman dinonaktifkan") &&
  read("src/app/(admin)/admin/messages/page.tsx").includes("Percakapan diarsipkan"),
);

const failed = checks.filter(([, ok]) => !ok);
for (const [label, ok] of checks) console.log(`${ok ? "PASS" : "FAIL"} ${label}`);
console.log(`\nCRUD safety contract: ${checks.length - failed.length}/${checks.length} passed`);
if (failed.length) process.exit(1);
