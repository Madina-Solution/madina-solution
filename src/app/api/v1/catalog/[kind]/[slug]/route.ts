import { and, eq } from "drizzle-orm";
import { NextRequest, NextResponse } from "next/server";
import { db } from "@/db";
import { products, services } from "@/db/schema";
import { checkRateLimit, RATE_LIMITS, rateLimitHeaders } from "@/lib/security/rate-limit";
import { getPublicSiteConfig } from "@/lib/site-config";

export const dynamic = "force-dynamic";

export async function GET(
  request: NextRequest,
  context: { params: Promise<{ kind: string; slug: string }> },
) {
  const ip = (request.headers.get("x-real-ip")?.trim() || request.headers.get("x-forwarded-for")?.split(",").at(-1)?.trim() || "unknown").slice(0, 100);
  const rateLimit = await checkRateLimit(`mobile-catalog-detail:${ip}`, RATE_LIMITS.search);
  if (!rateLimit.allowed) {
    const headers = rateLimitHeaders(rateLimit);
    headers.set("Retry-After", String(Math.max(1, Math.ceil((rateLimit.resetAt - Date.now()) / 1000))));
    headers.set("Cache-Control", "no-store");
    return NextResponse.json({ success: false, error: { code: "RATE_LIMITED", message: "Please retry shortly" } }, { status: 429, headers });
  }

  const { kind, slug } = await context.params;
  if (!(["product", "service"].includes(kind)) || !/^[a-z0-9][a-z0-9-]{0,254}$/.test(slug)) {
    return NextResponse.json({ success: false, error: { code: "NOT_FOUND", message: "Catalog item not found" } }, { status: 404 });
  }

  try {
    const [siteConfig, detail] = await Promise.all([
      getPublicSiteConfig(),
      kind === "product"
        ? db.select({
            id: products.id,
            fulfillmentType: products.fulfillmentType,
            name: products.name,
            slug: products.slug,
            description: products.description,
            shortDescription: products.shortDescription,
            imageUrl: products.thumbnail,
            images: products.gallery,
            price: products.basePrice,
            unit: products.unit,
            minOrder: products.minOrder,
            specifications: products.specifications,
            options: products.options,
            productionDays: products.productionDays,
            rating: products.rating,
            reviewCount: products.reviewCount,
            featured: products.isFeatured,
          }).from(products).where(and(eq(products.isActive, true), eq(products.slug, slug))).limit(1)
        : db.select({
            id: services.id,
            fulfillmentType: services.fulfillmentType,
            name: services.name,
            slug: services.slug,
            description: services.description,
            shortDescription: services.shortDescription,
            imageUrl: services.thumbnail,
            images: services.gallery,
            price: services.startingPrice,
            options: services.options,
            features: services.features,
            deliverables: services.deliverables,
            processSteps: services.processSteps,
            estimatedDays: services.estimatedDays,
            featured: services.isFeatured,
          }).from(services).where(and(eq(services.isActive, true), eq(services.slug, slug))).limit(1),
    ]);

    const item = detail[0];
    if (!item) return NextResponse.json({ success: false, error: { code: "NOT_FOUND", message: "Catalog item not found" } }, { status: 404 });

    return NextResponse.json({
      success: true,
      type: kind,
      item: { ...item, price: item.price === null ? null : Number(item.price) },
      supportWhatsApp: siteConfig.siteWhatsapp.replace(/\D/g, ""),
    }, { headers: { "Cache-Control": "public, s-maxage=60, stale-while-revalidate=300" } });
  } catch (error) {
    console.error("Mobile catalog detail API error:", error);
    return NextResponse.json({ success: false, error: { code: "SERVER_ERROR", message: "Catalog item is temporarily unavailable" } }, { status: 500 });
  }
}
