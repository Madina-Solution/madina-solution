import { NextRequest, NextResponse } from "next/server";
import { db } from "@/db";
import { addresses } from "@/db/schema";
import { eq, and } from "drizzle-orm";
import { getSession } from "@/lib/auth/session";
import { z } from "zod";

export const dynamic = "force-dynamic";
type Ctx = { params: Promise<{ id: string }> };

const addressPatchSchema = z.object({
  label: z.string().max(50).nullable().optional(),
  recipientName: z.string().min(2).max(255).optional(),
  phone: z.string().min(8).max(20).optional(),
  province: z.string().min(2).max(100).optional(),
  city: z.string().min(2).max(100).optional(),
  district: z.string().max(100).nullable().optional(),
  postalCode: z.string().max(10).nullable().optional(),
  address: z.string().min(5).max(500).optional(),
  isDefault: z.boolean().optional(),
}).strict().refine((data) => Object.keys(data).length > 0, {
  message: "Minimal satu kolom alamat harus diubah",
});

export async function PATCH(request: NextRequest, context: Ctx) {
  try {
    const session = await getSession();
    if (!session) return NextResponse.json({ success: false, error: { code: "UNAUTHORIZED", message: "Silakan login" } }, { status: 401 });

    const parsed = addressPatchSchema.safeParse(await request.json());
    if (!parsed.success) {
      return NextResponse.json(
        { success: false, error: { code: "VALIDATION_ERROR", message: "Data alamat tidak valid", details: parsed.error.issues } },
        { status: 400 },
      );
    }

    const { id } = await context.params;
    const [updated] = await db.update(addresses)
      .set({ ...parsed.data, updatedAt: new Date() })
      .where(and(eq(addresses.id, id), eq(addresses.userId, session.userId)))
      .returning();

    if (!updated) return NextResponse.json({ success: false, error: { code: "NOT_FOUND", message: "Alamat tidak ditemukan" } }, { status: 404 });
    return NextResponse.json({ success: true, address: updated });
  } catch {
    return NextResponse.json({ success: false, error: { code: "SERVER_ERROR", message: "Gagal" } }, { status: 500 });
  }
}

export async function DELETE(request: NextRequest, context: Ctx) {
  try {
    const session = await getSession();
    if (!session) return NextResponse.json({ success: false, error: { code: "UNAUTHORIZED", message: "Silakan login" } }, { status: 401 });
    const { id } = await context.params;
    const result = await db.delete(addresses).where(and(eq(addresses.id, id), eq(addresses.userId, session.userId))).returning();
    if (result.length === 0) return NextResponse.json({ success: false, error: { code: "NOT_FOUND", message: "Alamat tidak ditemukan" } }, { status: 404 });
    return NextResponse.json({ success: true });
  } catch { return NextResponse.json({ success: false, error: { code: "SERVER_ERROR", message: "Gagal" } }, { status: 500 }); }
}
