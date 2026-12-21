import { NextRequest, NextResponse } from "next/server";
import { and, desc, inArray, isNotNull, or } from "drizzle-orm";

import { db } from "@/db";
import { auditLogs, messages, users } from "@/db/schema";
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
      })
      .from(messages)
      .where(isNotNull(messages.deletedAt))
      .orderBy(desc(messages.deletedAt), desc(messages.createdAt))
      .limit(500);

    const userIds = [...new Set(archived.flatMap((item) => [item.senderId, item.receiverId]))];
    const people = userIds.length
      ? await db.select({ id: users.id, name: users.name, email: users.email, role: users.role }).from(users).where(inArray(users.id, userIds))
      : [];
    const peopleById = new Map(people.map((person) => [person.id, person]));
    const threads = new Map<string, {
      customerId: string;
      customerName: string;
      customerEmail: string;
      messageCount: number;
      lastMessage: string;
      senderName: string;
      receiverName: string;
      latestMessageAt: Date;
      archivedAt: Date | null;
    }>();

    // Group archived items into one recoverable customer thread. The first
    // message is the newest one because the query is ordered descending.
    for (const item of archived) {
      const sender = peopleById.get(item.senderId);
      const receiver = peopleById.get(item.receiverId);
      const customer = sender?.role === "customer"
        ? sender
        : receiver?.role === "customer"
          ? receiver
          : null;
      if (!customer) continue;

      const existing = threads.get(customer.id);
      if (existing) {
        existing.messageCount += 1;
        continue;
      }

      threads.set(customer.id, {
        customerId: customer.id,
        customerName: customer.name || customer.email || "Pelanggan",
        customerEmail: customer.email || "",
        messageCount: 1,
        lastMessage: item.content,
        senderName: sender?.name || sender?.email || "Pengguna",
        receiverName: receiver?.name || receiver?.email || "Pengguna",
        latestMessageAt: item.createdAt,
        archivedAt: item.deletedAt,
      });
    }

    return NextResponse.json({
      success: true,
      threads: [...threads.values()],
      scannedMessages: archived.length,
      limit: 500,
    });
  } catch {
    return NextResponse.json({ success: false, error: { code: "SERVER_ERROR", message: "Gagal memuat arsip pesan" } }, { status: 500 });
  }
}

export async function PATCH(request: NextRequest) {
  try {
    const session = await getSession();
    if (!session || !hasPermission(session.role, "messages.manage")) {
      return NextResponse.json({ success: false, error: { code: "FORBIDDEN", message: "Akses ditolak" } }, { status: 403 });
    }

    const body = await request.json().catch(() => ({}));
    const customerId = typeof body.customerId === "string" ? body.customerId : "";
    if (!customerId) {
      return NextResponse.json({ success: false, error: { code: "VALIDATION_ERROR", message: "customerId wajib diisi" } }, { status: 400 });
    }

    const [customer] = await db.select({ id: users.id, role: users.role }).from(users).where(and(inArray(users.role, ["customer"]), inArray(users.id, [customerId]))).limit(1);
    if (!customer) {
      return NextResponse.json({ success: false, error: { code: "CUSTOMER_INVALID", message: "Akun pelanggan tidak ditemukan" } }, { status: 404 });
    }

    const restored = await db.update(messages)
      .set({ deletedAt: null })
      .where(and(
        or(eq(messages.senderId, customerId), eq(messages.receiverId, customerId)),
        isNotNull(messages.deletedAt),
      ))
      .returning({ id: messages.id });

    if (restored.length === 0) {
      return NextResponse.json({ success: false, error: { code: "NOT_FOUND", message: "Tidak ada pesan arsip untuk percakapan ini" } }, { status: 404 });
    }

    await db.insert(auditLogs).values({
      userId: session.userId,
      action: "MESSAGE_THREAD_RESTORED",
      resource: "messages",
      resourceId: customerId,
      metadata: { restoredCount: restored.length },
    });

    return NextResponse.json({ success: true, restoredCount: restored.length });
  } catch {
    return NextResponse.json({ success: false, error: { code: "SERVER_ERROR", message: "Gagal memulihkan percakapan" } }, { status: 500 });
  }
}
