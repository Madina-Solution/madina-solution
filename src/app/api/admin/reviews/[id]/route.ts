import { NextRequest, NextResponse } from "next/server";
import { db } from "@/db";
import { reviews, auditLogs } from "@/db/schema";
import { eq } from "drizzle-orm";
import { getSession } from "@/lib/auth/session";
import { hasPermission } from "@/lib/auth/permissions";
import { z } from "zod";

const reviewModerationSchema = z.object({ isApproved: z.boolean() }).strict();
type Ctx = { params: Promise<{ id: string }> };

export const dynamic = "force-dynamic";
export async function PATCH(request: NextRequest, context: Ctx) {
  try {
    const session = await getSession();
    if (!session || !hasPermission(session.role, "content.update")) return NextResponse.json({ success: false, error: { code: "FORBIDDEN", message: "Akses ditolak" } }, { status: 403 });
    const { id } = await context.params;
    const body = await request.json();
    const parsed = reviewModerationSchema.safeParse(body);
    if (!parsed.success) return NextResponse.json({ success: false, error: { code: "VALIDATION_ERROR", message: "Status moderasi tidak valid" } }, { status: 400 });
    const [updated] = await db.update(reviews).set({ isApproved: parsed.data.isApproved, updatedAt: new Date() }).where(eq(reviews.id, id)).returning();
    if (!updated) return NextResponse.json({ success: false, error: { code: "NOT_FOUND", message: "Tidak ditemukan" } }, { status: 404 });
    await db.insert(auditLogs).values({ userId: session.userId, action: parsed.data.isApproved ? "REVIEW_APPROVED" : "REVIEW_REJECTED", resource: "reviews", resourceId: id, metadata: parsed.data });
    return NextResponse.json({ success: true, review: updated });
  } catch { return NextResponse.json({ success: false, error: { code: "SERVER_ERROR", message: "Gagal" } }, { status: 500 }); }
}

export async function DELETE(request: NextRequest, context: Ctx) {
  try {
    const session = await getSession();
    if (!session || !hasPermission(session.role, "content.delete")) return NextResponse.json({ success: false, error: { code: "FORBIDDEN", message: "Akses ditolak" } }, { status: 403 });
    const { id } = await context.params;
    const [archived] = await db.update(reviews).set({ isApproved: false, updatedAt: new Date() }).where(eq(reviews.id, id)).returning({ id: reviews.id });
    if (!archived) return NextResponse.json({ success: false, error: { code: "NOT_FOUND", message: "Ulasan tidak ditemukan" } }, { status: 404 });
    await db.insert(auditLogs).values({ userId: session.userId, action: "REVIEW_UNPUBLISHED", resource: "reviews", resourceId: id });
    return NextResponse.json({ success: true, archived: true });
  } catch { return NextResponse.json({ success: false, error: { code: "SERVER_ERROR", message: "Gagal menarik ulasan" } }, { status: 500 }); }
}
