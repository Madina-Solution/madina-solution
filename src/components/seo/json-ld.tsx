
import { BRAND } from "@/lib/constants";
import { getPublicSiteConfig } from "@/lib/site-config";

type Props = { data: Record<string, unknown> };

function safeJson(data: Record<string, unknown>) {
  return JSON.stringify(data).replace(/</g, "\u003c").replace(/>/g, "\u003e").replace(/&/g, "\u0026");
}

export function JsonLd({ data }: Props) {
  return <script type="application/ld+json" dangerouslySetInnerHTML={{ __html: safeJson(data) }} />;
}

function normalizePhoneE164(phone?: string | null): string | undefined {
  if (!phone) return undefined;
  const digits = phone.replace(/\D/g, "");
  if (!digits) return undefined;
  if (digits.startsWith("62")) return `+${digits}`;
  if (digits.startsWith("0")) return `+62${digits.slice(1)}`;
  return `+${digits}`;
}

export async function OrganizationSchema() {
  const site = await getPublicSiteConfig();
  return <JsonLd data={{
    "@context": "https://schema.org",
    "@type": ["Organization", "LocalBusiness"],
    name: site.siteName,
    description: site.seoDescription || BRAND.description,
    url: site.siteUrl,
    logo: site.siteLogo || undefined,
    image: site.seoOgImage || `${site.siteUrl}/opengraph-image`,
    telephone: normalizePhoneE164(site.sitePhone),
    email: site.siteEmail || undefined,
    address: {
      "@type": "PostalAddress",
      streetAddress: site.siteAddress,
      addressLocality: "Kedu",
      addressRegion: "Jawa Tengah",
      addressCountry: "ID",
    },
    areaServed: { "@type": "Country", name: "Indonesia" },
    priceRange: "$$",
  }} />;
}

export async function WebSiteSchema({ inLanguage = "id-ID" }: { inLanguage?: string } = {}) {
  const site = await getPublicSiteConfig();
  return <JsonLd data={{
    "@context": "https://schema.org",
    "@type": "WebSite",
    name: site.siteName,
    url: site.siteUrl,
    inLanguage,
    potentialAction: {
      "@type": "SearchAction",
      target: { "@type": "EntryPoint", urlTemplate: `${site.siteUrl}/products?q={search_term_string}` },
      "query-input": "required name=search_term_string",
    },
  }} />;
}

export function WebPageSchema({ name, description, url, inLanguage = "id-ID" }: { name: string; description: string; url: string; inLanguage?: string }) {
  return <JsonLd data={{ "@context": "https://schema.org", "@type": "WebPage", name, description, url, inLanguage }} />;
}

export function ProductSchema({ name, description, price, currency = "IDR", availability = "InStock", url, image, sku, mpn, gtin, brandName, condition, rating, reviewCount, inLanguage }: {
  name: string; description: string; price: number; currency?: string; availability?: string; url: string; image?: string; sku?: string; mpn?: string; gtin?: string; brandName?: string; condition?: "new" | "used" | "refurbished"; rating?: number; reviewCount?: number; inLanguage?: string;
}) {
  const data: Record<string, unknown> = {
    "@context": "https://schema.org", "@type": "Product", name, description, url, ...(inLanguage ? { inLanguage } : {}),
    brand: { "@type": "Brand", name: brandName || BRAND.name },
    offers: { "@type": "Offer", price, priceCurrency: currency, availability: `https://schema.org/${availability}`, url },
  };
  if (image) data.image = image;
  if (sku) data.sku = sku;
  if (mpn) data.mpn = mpn;
  if (gtin) {
    const digits = gtin.trim();
    const specific = digits.match(/^(\d{8}|\d{12}|\d{13}|\d{14})$/);
    data[specific ? `gtin${specific[1].length}` : "gtin"] = specific ? specific[1] : digits;
  }
  if (condition) {
    data.offers = { ...(data.offers as Record<string, unknown>), itemCondition: `https://schema.org/${condition === "new" ? "NewCondition" : condition === "used" ? "UsedCondition" : "RefurbishedCondition"}` };
  }
  if (rating && reviewCount && reviewCount > 0) data.aggregateRating = { "@type": "AggregateRating", ratingValue: rating, reviewCount };
  return <JsonLd data={data} />;
}

export function BreadcrumbSchema({ items }: { items: { name: string; url: string }[] }) {
  return <JsonLd data={{ "@context": "https://schema.org", "@type": "BreadcrumbList", itemListElement: items.map((item, index) => ({ "@type": "ListItem", position: index + 1, name: item.name, item: item.url })) }} />;
}

export function ArticleSchema({ name, description, url, image, publishedAt, updatedAt, authorName, authorIsOrganization = false, publisherLogo, inLanguage }: { name: string; description: string; url: string; image?: string; publishedAt?: string; updatedAt?: string; authorName?: string; authorIsOrganization?: boolean; publisherLogo?: string; inLanguage?: string }) {
  const resolvedAuthor = authorName || BRAND.name;
  const isOrg = authorIsOrganization || resolvedAuthor === BRAND.name;
  return <JsonLd data={{
    "@context": "https://schema.org",
    "@type": "Article",
    headline: name,
    description,
    url,
    ...(image ? { image: [image] } : {}),
    ...(publishedAt ? { datePublished: publishedAt } : {}),
    ...(updatedAt ? { dateModified: updatedAt } : {}),
    author: { "@type": isOrg ? "Organization" : "Person", name: resolvedAuthor },
    publisher: {
      "@type": "Organization",
      name: BRAND.name,
      ...(publisherLogo ? { logo: { "@type": "ImageObject", url: publisherLogo } } : {}),
    },
    mainEntityOfPage: { "@type": "WebPage", "@id": url },
    inLanguage: inLanguage || "id-ID",
  }} />;
}

export function ServiceSchema({ name, description, url, image, price, currency = "IDR", providerName, areaServed = "Indonesia", inLanguage = "id-ID" }: {
  name: string; description: string; url: string; image?: string; price?: number; currency?: string; providerName?: string; areaServed?: string; inLanguage?: string;
}) {
  return <JsonLd data={{
    "@context": "https://schema.org",
    "@type": "Service",
    name,
    description,
    url,
    ...(image ? { image: [image] } : {}),
    provider: { "@type": "Organization", name: providerName || BRAND.name },
    areaServed: { "@type": "Country", name: areaServed },
    ...(price && price > 0 ? { offers: { "@type": "Offer", price, priceCurrency: currency, url } } : {}),
    inLanguage,
  }} />;
}

export function FAQPageSchema({ items }: { items: { question: string; answer: string }[] }) {
  return <JsonLd data={{
    "@context": "https://schema.org",
    "@type": "FAQPage",
    mainEntity: items.map((item) => ({
      "@type": "Question",
      name: item.question,
      acceptedAnswer: { "@type": "Answer", text: item.answer },
    })),
  }} />;
}

export function CreativeWorkSchema({ name, description, url, image, client }: { name: string; description: string; url: string; image?: string; client?: string }) {
  return <JsonLd data={{
    "@context": "https://schema.org",
    "@type": "CreativeWork",
    name, description, url,
    ...(image ? { image: [image] } : {}),
    ...(client ? { about: { "@type": "Organization", name: client } } : {}),
    creator: { "@type": "Organization", name: BRAND.name },
    inLanguage: "id-ID",
  }} />;
}
