import { NextRequest, NextResponse } from "next/server";
import { and, eq, sql } from "drizzle-orm";
import { db } from "@/db";
import { articles } from "@/db/schema";
import { checkRateLimit } from "@/lib/security/rate-limit";

export const dynamic = "force-dynamic";

const BOT_UA_RE = /bot|crawl|spider|slurp|mediapartners|adsbot|bingpreview|lighthouse|pingdom|uptime/i;

type Ctx = { params: Promise<{ slug: string }> };

export async function POST(request: NextRequest, context: Ctx) {
  try {
    const userAgent = request.headers.get("user-agent") || "";
    if (!userAgent || BOT_UA_RE.test(userAgent)) {
      return NextResponse.json({ counted: false });
    }

    const { slug } = await context.params;
    const normalizedSlug = slug.trim().slice(0, 255);
    if (!normalizedSlug || !/^[a-z0-9-]+$/i.test(normalizedSlug)) {
      return NextResponse.json({ counted: false }, { status: 400 });
    }

    const ip = request.headers.get("x-forwarded-for")?.split(",")[0]?.trim() || "unknown";
    const rl = await checkRateLimit(`article-view:${normalizedSlug}:${ip}`, { windowMs: 10 * 60 * 1000, maxRequests: 5 });
    if (!rl.allowed) {
      return NextResponse.json({ counted: false }, { status: 429 });
    }

    const updated = await db
      .update(articles)
      .set({ viewCount: sql`COALESCE(${articles.viewCount}, 0) + 1` })
      .where(and(eq(articles.slug, normalizedSlug), eq(articles.isPublished, true)))
      .returning({ id: articles.id });

    return NextResponse.json({ counted: updated.length > 0 });
  } catch (error) {
    console.error("Article view beacon error:", error);
    return NextResponse.json({ counted: false }, { status: 500 });
  }
}
