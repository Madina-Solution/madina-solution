import { NextResponse } from "next/server";
import { and, desc, inArray, isNotNull } from "drizzle-orm";

import { db } from "@/db";
import { messages, users } from "@/db/schema";
import { getSession } from "@/lib/auth/session";
import { hasPermission } from "@/lib/auth/permissions";

export const dynamic = "force-dynamic";

export async function GET() {
  try {
    const session = await getSession();
    if (!session || !hasPermission(session.role, "messages.manage")) {
      return NextResponse.json({ success: false, error: { code: "FORBIDDEN", message: "Akses ditolak" } }, { status: 403 });
    }

    const archived = await db
      .select({
        id: messages.id,
        senderId: messages.senderId,
        receiverId: messages.receiverId,
        content: messages.content,
        createdAt: messages.createdAt,
        deletedAt: messages.deletedAt,
        orderId: messages.orderId,
      })
      .from(messages)
      .where(isNotNull(messages.deletedAt))
      .orderBy(desc(messages.deletedAt))
      .limit(100);

    const userIds = [...new Set(archived.flatMap((item) => [item.senderId, item.receiverId]))];
    const people = userIds.length
      ? await db.select({ id: users.id, name: users.name, email: users.email }).from(users).where(inArray(users.id, userIds))
      : [];
    const peopleById = new Map(people.map((person) => [person.id, person]));

    return NextResponse.json({
      success: true,
      items: archived.map((item) => ({
        ...item,
        senderName: peopleById.get(item.senderId)?.name || peopleById.get(item.senderId)?.email || "Pengguna",
        receiverName: peopleById.get(item.receiverId)?.name || peopleById.get(item.receiverId)?.email || "Pengguna",
      })),
      limit: 100,
    });
  } catch {
    return NextResponse.json({ success: false, error: { code: "SERVER_ERROR", message: "Gagal memuat arsip pesan" } }, { status: 500 });
  }
}
