
import type { MetadataRoute } from "next";
import { getSiteUrl } from "@/lib/seo";

export default function robots(): MetadataRoute.Robots {
  if (process.env.VERCEL_ENV === "preview") {
    return { rules: [{ userAgent: "*", disallow: "/" }] };
  }

  const base = getSiteUrl();
  return {
    rules: [{
      userAgent: "*",
      allow: "/",
      disallow: ["/admin", "/account", "/api/", "/checkout", "/cart", "/login", "/register", "/forgot-password", "/reset-password"],
    }],
    sitemap: `${base}/sitemap.xml`,
    host: base,
  };
}
