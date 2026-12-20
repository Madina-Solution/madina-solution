import { NextRequest, NextResponse } from "next/server";
import { and, asc, eq, ilike, or, type SQL } from "drizzle-orm";
import { db } from "@/db";
import { products, services } from "@/db/schema";
import { checkRateLimit, RATE_LIMITS, rateLimitHeaders } from "@/lib/security/rate-limit";
import { getPublicSiteConfig } from "@/lib/site-config";

export const dynamic = "force-dynamic";

const MAX_PAGE_SIZE = 40;

/**
 * Read-only, public mobile catalog. Both entity types are read from the same
 * tables used by the website; prices are display-only and must be revalidated
 * by POST /api/orders before an order is created.
 */
export async function GET(request: NextRequest) {
  const ip = (request.headers.get("x-real-ip")?.trim() || request.headers.get("x-forwarded-for")?.split(",").at(-1)?.trim() || "unknown").slice(0, 100);
  const rateLimit = await checkRateLimit(`mobile-catalog:${ip}`, RATE_LIMITS.search);
  if (!rateLimit.allowed) {
    const headers = rateLimitHeaders(rateLimit);
    headers.set("Retry-After", String(Math.max(1, Math.ceil((rateLimit.resetAt - Date.now()) / 1000))));
    headers.set("Cache-Control", "no-store");
    return NextResponse.json({ success: false, error: { code: "RATE_LIMITED", message: "Please retry shortly" } }, { status: 429, headers });
  }

  const params = request.nextUrl.searchParams;
  const kind = params.get("kind") ?? "all";
  const query = params.get("q")?.trim().slice(0, 100);
  const page = Math.min(10_000, Math.max(1, Number.parseInt(params.get("page") ?? "1", 10) || 1));
  const pageSize = Math.min(MAX_PAGE_SIZE, Math.max(1, Number.parseInt(params.get("pageSize") ?? "20", 10) || 20));

  if (!["all", "products", "services"].includes(kind)) {
    return NextResponse.json({ success: false, error: { code: "INVALID_KIND", message: "kind must be all, products, or services" } }, { status: 400 });
  }

  try {
    const pattern = query ? `%${query.replace(/[\\%_]/g, "\\$&")}%` : null;
    const productFilter: SQL[] = [eq(products.isActive, true)];
    const serviceFilter: SQL[] = [eq(services.isActive, true)];
    if (pattern) {
      productFilter.push(or(ilike(products.name, pattern), ilike(products.shortDescription, pattern))!);
      serviceFilter.push(or(ilike(services.name, pattern), ilike(services.shortDescription, pattern))!);
    }

    const offset = (page - 1) * pageSize;
    const [productRows, serviceRows, siteConfig] = await Promise.all([
      kind === "services" ? Promise.resolve([]) : db.select({
        id: products.id, name: products.name, slug: products.slug,
        description: products.shortDescription, imageUrl: products.thumbnail, price: products.basePrice,
        unit: products.unit, minOrder: products.minOrder, featured: products.isFeatured,
      }).from(products).where(and(...productFilter)).orderBy(asc(products.name)).limit(pageSize + 1).offset(offset),
      kind === "products" ? Promise.resolve([]) : db.select({
        id: services.id, name: services.name, slug: services.slug, description: services.shortDescription,
        imageUrl: services.thumbnail, price: services.startingPrice, featured: services.isFeatured,
      }).from(services).where(and(...serviceFilter)).orderBy(asc(services.name)).limit(pageSize + 1).offset(offset),
      getPublicSiteConfig(),
    ]);
    const hasMore = (kind !== "services" && productRows.length > pageSize) || (kind !== "products" && serviceRows.length > pageSize);
    const items = [
      ...productRows.slice(0, pageSize).map((item) => ({ ...item, kind: "product" as const, price: item.price === null ? null : Number(item.price) })),
      ...serviceRows.slice(0, pageSize).map((item) => ({ ...item, kind: "service" as const, price: item.price === null ? null : Number(item.price), unit: null, minOrder: null })),
    ].sort((a, b) => Number(Boolean(b.featured)) - Number(Boolean(a.featured)) || a.name.localeCompare(b.name));

    return NextResponse.json({
      success: true,
      items,
      page,
      pageSize,
      hasMore,
      supportWhatsApp: siteConfig.siteWhatsapp.replace(/\\D/g, ""),
    }, {
      headers: { "Cache-Control": "public, s-maxage=60, stale-while-revalidate=300" },
    });
  } catch (error) {
    console.error("Mobile catalog API error:", error);
    return NextResponse.json({ success: false, error: { code: "SERVER_ERROR", message: "Catalog is temporarily unavailable" } }, { status: 500 });
  }
}
