import fs from "node:fs";
import path from "node:path";

const root = process.cwd();
const read = (rel) => fs.readFileSync(path.join(root, rel), "utf8");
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
  "Normal message queries exclude archived records",
  read("src/app/api/account/messages/route.ts").includes("isNull(messages.deletedAt)") &&
  read("src/app/api/admin/messages/route.ts").includes("isNull(messages.deletedAt)") &&
  read("src/app/(admin)/admin/layout.tsx").includes("isNull(messages.deletedAt)"),
);
assert(
  "Message archive schema is present in Drizzle and additive schema sync",
  read("src/db/schema.ts").includes('deletedAt: timestamp("deleted_at")') &&
  read("scripts/ensure-db-schema.mjs").includes('table: "messages", column: "deleted_at"') &&
  read("scripts/validate-db-schema.mjs").includes('["messages", "deleted_at"]'),
);
assert(
  "Finance and order records do not expose admin hard-delete handlers",
  !/export\\s+async\\s+function\\s+DELETE\\b/.test(read("src/app/api/admin/finance/[id]/route.ts")) &&
  !/export\\s+async\\s+function\\s+DELETE\\b/.test(read("src/app/api/admin/users/[id]/route.ts")) &&
  !/db\\.delete\\(orders\\)/.test(read("src/app/api/admin/orders/[id]/status/route.ts")),
);
assert(
  "Admin UI describes content and method deletion as archive/deactivation",
  read("src/app/(admin)/admin/articles/page.tsx").includes("Artikel diarsipkan") &&
  read("src/app/(admin)/admin/payment-methods/page.tsx").includes("Metode pembayaran dinonaktifkan") &&
  read("src/app/(admin)/admin/shipping-methods/page.tsx").includes("Metode pengiriman dinonaktifkan") &&
  read("src/app/(admin)/admin/messages/page.tsx").includes("Percakapan diarsipkan"),
);

const failed = checks.filter(([, ok]) => !ok);
for (const [label, ok] of checks) console.log(`${ok ? "PASS" : "FAIL"} ${label}`);
console.log(`\\nCRUD safety contract: ${checks.length - failed.length}/${checks.length} passed`);
if (failed.length) process.exit(1);
