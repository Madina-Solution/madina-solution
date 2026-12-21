import { NextRequest, NextResponse } from "next/server";
import { and, eq } from "drizzle-orm";
import { db } from "@/db";
import { coupons, shippingMethods } from "@/db/schema";
import { getSession } from "@/lib/auth/session";
import { checkRateLimit, RATE_LIMITS, rateLimitHeaders } from "@/lib/security/rate-limit";
import { checkoutQuoteSchema } from "@/lib/validations/checkout";
import {
  calculateCouponDiscountMinor,
  CheckoutResolutionError,
  decimalToMinorUnits,
  minorUnitsToDecimal,
  resolveCheckoutItems,
  sumCheckoutSubtotalMinor,
} from "@/lib/commerce/resolve-checkout-items";

class QuoteRequestError extends Error {
  constructor(
    readonly code: string,
    readonly status: number,
    message: string,
  ) {
    super(message);
    this.name = "QuoteRequestError";
  }
}

export const dynamic = "force-dynamic";

/**
 * Authoritative, non-reserving checkout quote for web and native clients.
 * It resolves live product/service prices and options from PostgreSQL.
 * Order creation re-runs the same resolver and transactionally reserves
 * coupon usage; a quote is an estimate, not a price lock or inventory hold.
 */
export async function POST(request: NextRequest) {
  const ip = (
    request.headers.get("x-real-ip")?.trim() ||
    request.headers.get("x-forwarded-for")?.split(",").at(-1)?.trim() ||
    "unknown"
  ).slice(0, 100);

  const rateLimit = await checkRateLimit(`checkout-quote:${ip}`, RATE_LIMITS.search);
  if (!rateLimit.allowed) {
    const headers = rateLimitHeaders(rateLimit);
    headers.set("Retry-After", String(Math.max(1, Math.ceil((rateLimit.resetAt - Date.now()) / 1000))));
    headers.set("Cache-Control", "no-store");
    return NextResponse.json(
      { success: false, error: { code: "RATE_LIMITED", message: "Silakan coba lagi sebentar." } },
      { status: 429, headers },
    );
  }

  try {
    const body = await request.json();
    const parsed = checkoutQuoteSchema.safeParse(body);
    if (!parsed.success) {
      return NextResponse.json(
        { success: false, error: { code: "VALIDATION_ERROR", message: "Data quote tidak valid.", details: parsed.error.issues } },
        { status: 400 },
      );
    }

    const session = await getSession();
    const items = await resolveCheckoutItems(parsed.data.items, session?.userId || null);
    const subtotalMinor = sumCheckoutSubtotalMinor(items);

    let shippingCostMinor = BigInt(0);
    let selectedShipping = null;
    if (parsed.data.deliveryMethod === "delivery") {
      const [shipping] = await db.select({
        id: shippingMethods.id,
        name: shippingMethods.name,
        courier: shippingMethods.courier,
        cost: shippingMethods.cost,
        estimatedDaysMin: shippingMethods.estimatedDaysMin,
        estimatedDaysMax: shippingMethods.estimatedDaysMax,
      }).from(shippingMethods).where(and(
        eq(shippingMethods.id, parsed.data.shippingMethodId!),
        eq(shippingMethods.isActive, true),
      )).limit(1);

      if (!shipping) {
        throw new QuoteRequestError("SHIPPING_METHOD_INVALID", 400, "Metode pengiriman tidak ditemukan atau tidak aktif.");
      }
      selectedShipping = shipping;
      shippingCostMinor = decimalToMinorUnits(shipping.cost);
    }

    let discountMinor = BigInt(0);
    let appliedCoupon: { code: string; discount: string } | null = null;
    if (parsed.data.couponCode?.trim()) {
      const [coupon] = await db.select().from(coupons).where(and(
        eq(coupons.code, parsed.data.couponCode.trim().toUpperCase()),
        eq(coupons.isActive, true),
      )).limit(1);

      if (!coupon) {
        throw new QuoteRequestError("INVALID_COUPON", 400, "Kupon tidak ditemukan atau tidak aktif.");
      }

      const now = new Date();
      if (coupon.startDate && coupon.startDate > now) {
        throw new QuoteRequestError("COUPON_NOT_STARTED", 400, "Kupon belum mulai berlaku.");
      }
      if (coupon.endDate && coupon.endDate < now) {
        throw new QuoteRequestError("COUPON_EXPIRED", 400, "Kupon sudah kedaluwarsa.");
      }
      if (coupon.usageLimit !== null && (coupon.usageCount ?? 0) >= coupon.usageLimit) {
        throw new QuoteRequestError("COUPON_LIMIT_REACHED", 409, "Kupon sudah mencapai batas penggunaan.");
      }
      if (coupon.minPurchase !== null && subtotalMinor < decimalToMinorUnits(coupon.minPurchase)) {
        throw new QuoteRequestError("COUPON_MIN_PURCHASE", 400, `Minimum pembelian untuk kupon ini adalah ${coupon.minPurchase}.`);
      }

      discountMinor = calculateCouponDiscountMinor(
        subtotalMinor,
        coupon.discountType,
        coupon.discountValue,
        coupon.maxDiscount,
      );
      appliedCoupon = { code: coupon.code, discount: minorUnitsToDecimal(discountMinor) };
    }

    const totalMinor = subtotalMinor - discountMinor + shippingCostMinor;

    return NextResponse.json({
      success: true,
      currency: "IDR",
      priceAuthority: "server",
      isPriceLocked: false,
      items: items.map((item) => ({
        productId: item.productId,
        serviceId: item.serviceId,
        kind: item.kind,
        name: item.name,
        quantity: item.quantity,
        unit: item.unit,
        unitPrice: item.unitPrice,
        subtotal: item.subtotal,
        fulfillmentType: item.fulfillmentType,
      })),
      subtotal: minorUnitsToDecimal(subtotalMinor),
      discount: minorUnitsToDecimal(discountMinor),
      shippingCost: minorUnitsToDecimal(shippingCostMinor),
      total: minorUnitsToDecimal(totalMinor),
      coupon: appliedCoupon,
      shippingMethod: selectedShipping ? {
        ...selectedShipping,
        cost: minorUnitsToDecimal(shippingCostMinor),
      } : null,
    }, {
      headers: { "Cache-Control": "no-store" },
    });
  } catch (error) {
    if (error instanceof CheckoutResolutionError || error instanceof QuoteRequestError) {
      return NextResponse.json(
        { success: false, error: { code: error.code, message: error.message } },
        { status: error.status },
      );
    }
    console.error("Checkout quote error:", error);
    return NextResponse.json(
      { success: false, error: { code: "SERVER_ERROR", message: "Quote checkout sementara tidak tersedia." } },
      { status: 500, headers: { "Cache-Control": "no-store" } },
    );
  }
}
