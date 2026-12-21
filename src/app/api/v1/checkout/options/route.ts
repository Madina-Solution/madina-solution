import { NextRequest, NextResponse } from "next/server";
import { and, asc, eq } from "drizzle-orm";
import { db } from "@/db";
import { paymentMethods, shippingMethods } from "@/db/schema";
import { checkRateLimit, RATE_LIMITS, rateLimitHeaders } from "@/lib/security/rate-limit";

export const dynamic = "force-dynamic";

/**
 * Public, read-only checkout options for web and native clients.
 * Only active customer-facing fields are returned. Costs are serialized as
 * decimal strings so clients do not need floating-point arithmetic.
 */
export async function GET(request: NextRequest) {
  const ip = (
    request.headers.get("x-real-ip")?.trim() ||
    request.headers.get("x-forwarded-for")?.split(",").at(-1)?.trim() ||
    "unknown"
  ).slice(0, 100);

  const rateLimit = await checkRateLimit(`checkout-options:${ip}`, RATE_LIMITS.search);
  if (!rateLimit.allowed) {
    const headers = rateLimitHeaders(rateLimit);
    headers.set("Retry-After", String(Math.max(1, Math.ceil((rateLimit.resetAt - Date.now()) / 1000))));
    headers.set("Cache-Control", "no-store");
    return NextResponse.json(
      { success: false, error: { code: "RATE_LIMITED", message: "Please retry shortly" } },
      { status: 429, headers },
    );
  }

  try {
    const [activePaymentMethods, activeShippingMethods] = await Promise.all([
      db.select({
        id: paymentMethods.id,
        type: paymentMethods.type,
        name: paymentMethods.name,
        bankName: paymentMethods.bankName,
        accountNumber: paymentMethods.accountNumber,
        accountHolder: paymentMethods.accountHolder,
        logo: paymentMethods.logo,
        instructions: paymentMethods.instructions,
      })
        .from(paymentMethods)
        .where(eq(paymentMethods.isActive, true))
        .orderBy(asc(paymentMethods.sortOrder), asc(paymentMethods.createdAt)),
      db.select({
        id: shippingMethods.id,
        name: shippingMethods.name,
        courier: shippingMethods.courier,
        cost: shippingMethods.cost,
        estimatedDaysMin: shippingMethods.estimatedDaysMin,
        estimatedDaysMax: shippingMethods.estimatedDaysMax,
      })
        .from(shippingMethods)
        .where(eq(shippingMethods.isActive, true))
        .orderBy(asc(shippingMethods.sortOrder), asc(shippingMethods.createdAt)),
    ]);

    return NextResponse.json({
      success: true,
      currency: "IDR",
      paymentMethods: activePaymentMethods,
      shippingMethods: activeShippingMethods.map((method) => ({
        ...method,
        cost: String(method.cost),
      })),
    }, {
      headers: { "Cache-Control": "public, s-maxage=30, stale-while-revalidate=60" },
    });
  } catch (error) {
    console.error("Public checkout options error:", error);
    return NextResponse.json(
      { success: false, error: { code: "SERVER_ERROR", message: "Checkout options are temporarily unavailable" } },
      { status: 500, headers: { "Cache-Control": "no-store" } },
    );
  }
}
