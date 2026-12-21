import { SiteImage } from "@/components/ui/site-image";
import { MediaPlaceholder } from "@/components/ui/media-placeholder";
import { Metadata } from "next";
import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { Card, CardContent } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { formatCurrency } from "@/lib/utils";
import { db } from "@/db";
import { services } from "@/db/schema";
import { eq, desc } from "drizzle-orm";
import { SERVICE_NAV_GROUPS } from "@/lib/navigation";
import { buildPageMetadata } from "@/lib/seo";

export const metadata: Metadata = buildPageMetadata({ title: "Layanan", description: "Layanan desain grafis, digital printing, advertising, branding, dan paket bisnis untuk kebutuhan visual bisnis Anda.", path: "/services" });

// ISR: page is cached and regenerated in the background at most every 60s,
// instead of re-running the full render + DB queries on every single visit.
// Admin changes (new product, price update, etc.) appear within this window.
export const revalidate = 60;

export default async function ServicesPage() {
  // Fetch services from database
  const serviceList = await db
    .select()
    .from(services)
    .where(eq(services.isActive, true))
    .orderBy(desc(services.isFeatured), desc(services.createdAt));

  // Keep the landing page focused on a small set of featured offers.
  // The full catalogue remains available through the grouped browse links.
  const featuredServices = serviceList.slice(0, 4);
  const groupedServiceSlugs = new Set(
    SERVICE_NAV_GROUPS.flatMap((group) => group.items).flatMap((item) => {
      const match = item.href.match(/^\/services\/([^/?]+)/);
      return match ? [match[1]] : [];
    }),
  );
  const additionalServices = serviceList.slice(4).filter((service) => !groupedServiceSlugs.has(service.slug));

  return (
    <div className="py-12 lg:py-20">
      <div className="mx-auto max-w-7xl px-4 lg:px-6">
        {/* Header */}
        <div className="text-center">
          <span className="text-sm font-semibold uppercase tracking-wider text-primary">
            Layanan Kami
          </span>
          <h1 className="mt-3 text-4xl font-bold text-dark lg:text-5xl">
            Solusi Lengkap untuk Bisnis Anda
          </h1>
          <p className="mx-auto mt-4 max-w-2xl text-lg text-dark-600">
            Dari ide hingga produksi, kami siap membantu mewujudkan kebutuhan
            visual dan promosi bisnis Anda.
          </p>
        </div>

        {/* Featured Services from Database */}
        {featuredServices.length > 0 && (
          <section className="mt-16">
            <h2 className="mb-8 text-2xl font-bold text-dark">
              Layanan Unggulan
            </h2>
            <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
              {featuredServices.map((service) => (
                <Link key={service.id} href={`/services/${service.slug}`}>
                  <Card className="group h-full transition-all hover:border-primary/20 hover:shadow-premium">
                    <CardContent className="p-6">
                      <div className="flex aspect-[3/2] items-center justify-center overflow-hidden rounded-xl bg-primary/10">
                        {service.thumbnail ? <div className="relative h-full w-full"><SiteImage src={service.thumbnail} alt={service.name} fill sizes="(max-width: 1024px) 100vw, 25vw" className="object-cover" /></div> : <MediaPlaceholder />}
                      </div>
                      {service.isFeatured && (
                        <Badge className="mt-3" variant="default">
                          Featured
                        </Badge>
                      )}
                      <h3 className="mt-3 font-semibold text-dark group-hover:text-primary">
                        {service.name}
                      </h3>
                      <p className="mt-2 line-clamp-2 text-sm text-dark-500">
                        {service.shortDescription}
                      </p>
                      {service.startingPrice && (
                        <p className="mt-3 text-sm font-medium text-primary">
                          Mulai dari{" "}
                          {formatCurrency(Number(service.startingPrice))}
                        </p>
                      )}
                      <div className="mt-4 flex items-center text-sm font-medium text-primary">
                        Selengkapnya
                        <ArrowRight className="ml-1 h-4 w-4 transition-transform group-hover:translate-x-1" />
                      </div>
                    </CardContent>
                  </Card>
                </Link>
              ))}
            </div>
          </section>
        )}

        {additionalServices.length > 0 && (
          <details className="mt-6 rounded-2xl border border-dark-100 bg-white p-4 shadow-sm">
            <summary className="flex cursor-pointer list-none items-center justify-between gap-3 font-semibold text-dark">
              <span>Layanan lainnya ({additionalServices.length})</span>
              <ArrowRight className="h-4 w-4 text-primary transition-transform open:rotate-90" />
            </summary>
            <div className="mt-4 grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
              {additionalServices.map((service) => (
                <Link
                  key={service.id}
                  href={`/services/${service.slug}`}
                  className="flex items-center justify-between gap-3 rounded-xl border border-dark-100 bg-dark-50 px-3 py-3 text-sm font-medium text-dark-600 transition hover:border-primary/25 hover:bg-primary/5 hover:text-primary"
                >
                  <span>{service.name}</span>
                  <ArrowRight className="h-4 w-4 shrink-0" />
                </Link>
              ))}
            </div>
          </details>
        )}

        {/* Compact browse-by-need groups; individual links expand on demand. */}
        <section className="mt-12 lg:mt-16">
          <div className="mb-6">
            <span className="text-xs font-bold uppercase tracking-[0.18em] text-primary">Jelajahi berdasarkan kebutuhan</span>
            <h2 className="mt-2 text-2xl font-bold text-dark sm:text-3xl">Temukan solusi yang tepat</h2>
            <p className="mt-2 max-w-2xl text-sm text-dark-500">Buka kategori untuk melihat pilihan layanan dan produk yang terkait.</p>
          </div>
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            {SERVICE_NAV_GROUPS.map((group) => (
              <section key={group.slug} className="rounded-2xl border border-dark-100 bg-white p-4 shadow-sm transition hover:border-primary/20 hover:shadow-premium">
                <h2 className="text-lg font-bold text-dark">{group.category}</h2>
                <p className="mt-1 min-h-10 text-xs leading-5 text-dark-500">{group.description}</p>
                <details className="group mt-3 border-t border-dark-100 pt-3">
                  <summary className="flex cursor-pointer list-none items-center justify-between gap-3 text-sm font-semibold text-primary">
                    <span>Lihat {group.items.length} pilihan</span>
                    <ArrowRight className="h-4 w-4 transition-transform group-open:rotate-90" />
                  </summary>
                  <div className="mt-3 flex flex-wrap gap-2">
                    {group.items.map((item) => (
                      <Link
                        key={`${group.slug}-${item.name}`}
                        href={item.href}
                        className="rounded-lg border border-dark-100 bg-dark-50 px-3 py-2 text-xs font-medium text-dark-600 transition hover:border-primary/25 hover:bg-primary/5 hover:text-primary"
                      >
                        {item.name}
                      </Link>
                    ))}
                  </div>
                </details>
              </section>
            ))}
          </div>
        </section>

        {/* CTA */}
        <div className="mt-20 rounded-3xl bg-primary/5 p-8 text-center lg:p-12">
          <h2 className="text-2xl font-bold text-dark lg:text-3xl">
            Tidak Menemukan Layanan yang Anda Cari?
          </h2>
          <p className="mx-auto mt-4 max-w-xl text-dark-600">
            Hubungi kami untuk konsultasi gratis. Tim kami siap membantu
            menemukan solusi terbaik untuk kebutuhan bisnis Anda.
          </p>
          <Button size="lg" className="mt-6" asChild>
            <Link href="/contact">
              Hubungi Kami
              <ArrowRight className="ml-2 h-5 w-5" />
            </Link>
          </Button>
        </div>
      </div>
    </div>
  );
}
