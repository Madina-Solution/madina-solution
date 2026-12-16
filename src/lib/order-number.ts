import crypto from "node:crypto";

/**
 * Generate a collision-resistant, human-readable order number.
 * Format: MS-YYYY-XXXXXXXX (e.g. MS-2026-A1B2C3D4)
 * Avoids the COUNT(*) race condition under concurrent checkouts.
 */
export async function generateOrderNumber(): Promise<string> {
  const year = new Date().getFullYear();
  const suffix = crypto.randomBytes(4).toString("hex").toUpperCase();
  return `MS-${year}-${suffix}`;
}
