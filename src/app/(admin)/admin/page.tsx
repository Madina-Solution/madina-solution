import Link from "next/link";
import {
  ArrowRight,
  Clock3,
  FileText,
  MessageSquare,
  Package,
  Palette,
  PackageCheck,
  ShieldCheck,
  ShoppingCart,
} from "lucide-react";
import { count, desc, eq } from "drizzle-orm";

import { db } from "@/db";
import { orders } from "@/db/schema";
import { getSession } from "@/lib/auth/session";
import { hasPermission } from "@/lib/auth/permissions";
import { formatCurrency, formatDate } from "@/lib/utils";
import { PipelineChart } from "./pipeline-chart";

export const dynamic = "force-dynamic";

const STATUS_LABELS: Record<string, string> = {
  draft: "Draft",
  pending: "Menunggu",
  confirmed: "Dikonfirmasi",
  design_review: "Review desain",
  design_approved: "Desain disetujui",
  production: "Produksi",
  quality_control: "Quality control",
  ready: "Siap dikirim",
  shipping: "Dikirim",
  completed: "Selesai",
  cancelled: "Dibatalkan",
};

const PAYMENT_LABELS: Record<string, string> = {
  unpaid: "Belum dibayar",
  pending: "Menunggu pembayaran",
  paid: "Lunas",
  partial: "Dibayar sebagian",
  refunded: "Dikembalikan",
};

const PIPELINE_GROUPS = [
  { stage: "Menunggu", statuses: ["draft", "pending"] },
  { stage: "Konfirmasi", statuses: ["confirmed"] },
  { stage: "Desain", statuses: ["design_review", "design_approved"] },
  { stage: "Produksi", statuses: ["production", "quality_control", "ready"] },
  { stage: "Pengiriman", statuses: ["shipping"] },
  { stage: "Selesai", statuses: ["completed"] },
];

export default async function AdminDashboardPage() {
  const now = new Date();
  const session = await getSession();

  const [
    pendingOrders,
    designReviewOrders,
    qualityControlOrders,
    readyOrders,
    statusBreakdownRows,
    recentOrders,
  ] = await Promise.all([
    db.select({ value: count() }).from(orders).where(eq(orders.status, "pending")),
    db.select({ value: count() }).from(orders).where(eq(orders.status, "design_review")),
    db.select({ value: count() }).from(orders).where(eq(orders.status, "quality_control")),
    db.select({ value: count() }).from(orders).where(eq(orders.status, "ready")),
    db.select({ status: orders.status, value: count() }).from(orders).groupBy(orders.status),
    db.select({
      id: orders.id,
      orderNumber: orders.orderNumber,
      guestName: orders.guestName,
      guestEmail: orders.guestEmail,
      status: orders.status,
      paymentStatus: orders.paymentStatus,
      total: orders.total,
      createdAt: orders.createdAt,
    }).from(orders).orderBy(desc(orders.createdAt)).limit(6),
  ]);

  const statusCounts = new Map<string, number>(
    statusBreakdownRows.map((row) => [row.status, row.value]),
  );
  const pipelineChartData = PIPELINE_GROUPS.map((group) => ({
    stage: group.stage,
    count: group.statuses.reduce((total, status) => total + (statusCounts.get(status) ?? 0), 0),
  }));

  const queue = [
    {
      label: "Konfirmasi pesanan",
      description: "Pesanan baru yang perlu diperiksa",
      count: pendingOrders[0]?.value ?? 0,
      href: "/admin/orders?status=pending",
      icon: Clock3,
      tone: "bg-amber-50 text-amber-700 dark:bg-amber-950/40 dark:text-amber-300",
    },
    {
      label: "Review desain",
      description: "Menunggu pemeriksaan desain",
      count: designReviewOrders[0]?.value ?? 0,
      href: "/admin/design",
      icon: Palette,
      tone: "bg-violet-50 text-violet-700 dark:bg-violet-950/40 dark:text-violet-300",
    },
    {
      label: "Quality control",
      description: "Perlu pemeriksaan hasil produksi",
      count: qualityControlOrders[0]?.value ?? 0,
      href: "/admin/production",
      icon: ShieldCheck,
      tone: "bg-cyan-50 text-cyan-700 dark:bg-cyan-950/40 dark:text-cyan-300",
    },
    {
      label: "Siap dikirim",
      description: "Pekerjaan selesai dan menunggu pengiriman",
      count: readyOrders[0]?.value ?? 0,
      href: "/admin/orders?status=ready",
      icon: PackageCheck,
      tone: "bg-emerald-50 text-emerald-700 dark:bg-emerald-950/40 dark:text-emerald-300",
    },
  ];

  const quickActions = [
    {
      label: "Kelola produk",
      href: "/admin/products",
      icon: Package,
      permission: "products.create" as const,
    },
    {
      label: "Tulis artikel",
      href: "/admin/articles",
      icon: FileText,
      permission: "content.create" as const,
    },
    {
      label: "Buka pesan",
      href: "/admin/messages",
      icon: MessageSquare,
      permission: "messages.read" as const,
    },
  ].filter((action) => hasPermission(session?.role ?? "", action.permission));

  return (
    <div className="mx-auto w-full max-w-[1440px] space-y-5">
      <header className="flex flex-col justify-between gap-3 sm:flex-row sm:items-end">
        <div>
          <p className="text-[11px] font-extrabold uppercase tracking-[0.18em] text-primary">
            Madina Solution · Workspace Admin
          </p>
          <h1 className="mt-1 text-2xl font-black tracking-tight text-dark-900 dark:text-white sm:text-3xl">
            Ringkasan operasional
          </h1>
          <p className="mt-1 text-sm text-dark-500 dark:text-slate-400">
            Prioritaskan pekerjaan yang membutuhkan tindakan. Diperbarui {formatDate(now)}.
          </p>
        </div>
        <Link
          href="/admin/orders"
          className="inline-flex h-10 items-center justify-center gap-2 rounded-xl bg-primary px-4 text-sm font-bold text-white shadow-sm transition hover:bg-primary-dark focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2"
        >
          <ShoppingCart className="h-4 w-4" />
          Buka pesanan
        </Link>
        <Link
          href="/admin/control-center"
          className="inline-flex h-10 items-center justify-center gap-2 rounded-xl border border-dark-200 bg-white px-4 text-sm font-bold text-dark-700 transition hover:border-primary/30 hover:text-primary dark:border-slate-700 dark:bg-slate-950 dark:text-slate-200"
        >
          Aktivitas & pemantauan
          <ArrowRight className="h-4 w-4" />
        </Link>
      </header>

      <section aria-label="Antrean pekerjaan" className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
        {queue.map((item) => {
          const Icon = item.icon;
          return (
            <Link
              key={item.label}
              href={item.href}
              className="group rounded-2xl border border-dark-100 bg-white p-4 shadow-sm transition hover:-translate-y-0.5 hover:border-primary/25 hover:shadow-md focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary dark:border-slate-800 dark:bg-slate-950"
            >
              <div className="flex items-start justify-between gap-3">
                <span className={`flex h-10 w-10 items-center justify-center rounded-xl ${item.tone}`}>
                  <Icon className="h-5 w-5" />
                </span>
                <ArrowRight className="h-4 w-4 text-dark-300 transition group-hover:translate-x-0.5 group-hover:text-primary dark:text-slate-600" />
              </div>
              <p className="mt-4 text-sm font-bold text-dark-700 dark:text-slate-200">{item.label}</p>
              <p className="mt-1 text-xs text-dark-400 dark:text-slate-500">{item.description}</p>
              <p className="mt-2 text-3xl font-black tabular-nums tracking-tight text-dark-900 dark:text-white">
                {item.count.toLocaleString("id-ID")}
              </p>
            </Link>
          );
        })}
      </section>

      <section className="grid gap-4 xl:grid-cols-[minmax(0,1.35fr)_minmax(280px,0.65fr)]">
        <article className="min-w-0 rounded-2xl border border-dark-100 bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-950 sm:p-5">
          <div className="flex items-start justify-between gap-3">
            <div>
              <h2 className="text-base font-extrabold text-dark-900 dark:text-white">Alur pesanan</h2>
              <p className="mt-1 text-xs text-dark-400 dark:text-slate-500">
                Distribusi pesanan menurut status saat ini.
              </p>
            </div>
            <Link href="/admin/orders" className="shrink-0 text-xs font-bold text-primary hover:underline">
              Lihat semua
            </Link>
          </div>
          <div className="mt-3">
            <PipelineChart data={pipelineChartData} />
          </div>
        </article>

        <article className="rounded-2xl border border-dark-100 bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-950 sm:p-5">
          <h2 className="text-base font-extrabold text-dark-900 dark:text-white">Akses cepat</h2>
          <p className="mt-1 text-xs text-dark-400 dark:text-slate-500">
            Tindakan yang tersedia sesuai hak akses akun.
          </p>
          <div className="mt-3 space-y-2">
            {quickActions.length ? quickActions.map((action) => {
              const Icon = action.icon;
              return (
                <Link
                  key={action.href}
                  href={action.href}
                  className="flex items-center gap-3 rounded-xl border border-dark-100 px-3 py-3 text-sm font-semibold text-dark-700 transition hover:border-primary/25 hover:bg-primary/[0.03] dark:border-slate-800 dark:text-slate-200"
                >
                  <Icon className="h-4 w-4 text-primary" />
                  <span className="min-w-0 flex-1">{action.label}</span>
                  <ArrowRight className="h-4 w-4 text-dark-300" />
                </Link>
              );
            }) : (
              <p className="rounded-xl bg-dark-50 p-3 text-xs text-dark-500 dark:bg-slate-900 dark:text-slate-400">
                Tidak ada akses cepat yang tersedia untuk peran ini.
              </p>
            )}
          </div>
          <p className="mt-4 rounded-xl bg-dark-50 p-3 text-xs leading-5 text-dark-500 dark:bg-slate-900 dark:text-slate-400">
            Nilai pesanan dan status pembayaran tersedia pada detail pesanan. Angka order tidak otomatis berarti dana telah diterima.
          </p>
        </article>
      </section>

      <section className="overflow-hidden rounded-2xl border border-dark-100 bg-white shadow-sm dark:border-slate-800 dark:bg-slate-950">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-dark-100 px-4 py-4 dark:border-slate-800 sm:px-5">
          <div>
            <h2 className="text-base font-extrabold text-dark-900 dark:text-white">Pesanan terbaru</h2>
            <p className="mt-1 text-xs text-dark-400 dark:text-slate-500">Enam pesanan terakhir yang masuk.</p>
          </div>
          <Link href="/admin/orders" className="inline-flex items-center gap-1 text-xs font-bold text-primary hover:underline">
            Semua pesanan <ArrowRight className="h-3.5 w-3.5" />
          </Link>
        </div>
        {recentOrders.length ? (
          <div className="divide-y divide-dark-100 dark:divide-slate-800">
            {recentOrders.map((order) => (
              <Link
                key={order.id}
                href={`/admin/orders/${order.id}`}
                className="flex flex-col gap-2 px-4 py-3 transition hover:bg-dark-50/70 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-primary dark:hover:bg-slate-900/60 sm:flex-row sm:items-center sm:px-5"
              >
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm font-bold text-dark-800 dark:text-slate-100">{order.orderNumber}</p>
                  <p className="mt-0.5 truncate text-xs text-dark-400 dark:text-slate-500">
                    {order.guestName || order.guestEmail || "Pelanggan"} · {formatDate(order.createdAt)}
                  </p>
                </div>
                <div className="flex flex-wrap items-center gap-2 sm:justify-end">
                  <span className="rounded-full bg-dark-100 px-2.5 py-1 text-[10px] font-bold text-dark-600 dark:bg-slate-800 dark:text-slate-300">
                    {STATUS_LABELS[order.status] || order.status}
                  </span>
                  <span className={`rounded-full px-2.5 py-1 text-[10px] font-bold ${order.paymentStatus === "paid" ? "bg-emerald-50 text-emerald-700 dark:bg-emerald-950/40 dark:text-emerald-300" : "bg-amber-50 text-amber-700 dark:bg-amber-950/40 dark:text-amber-300"}`}>
                    {PAYMENT_LABELS[order.paymentStatus] || order.paymentStatus}
                  </span>
                  <span className="min-w-28 text-right text-sm font-extrabold tabular-nums text-dark-900 dark:text-white">
                    {formatCurrency(Number(order.total))}
                  </span>
                </div>
              </Link>
            ))}
          </div>
        ) : (
          <div className="px-5 py-12 text-center text-sm text-dark-400">Belum ada pesanan.</div>
        )}
      </section>
    </div>
  );
}
