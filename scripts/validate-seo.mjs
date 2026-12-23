import fs from "node:fs";
import path from "node:path";

const ROOT = process.cwd();
const APP = path.join(ROOT, "src", "app");
const required = [
  "src/lib/seo.ts",
  "src/app/robots.ts",
  "src/app/sitemap.ts",
  "src/app/manifest.ts",
  "src/app/viewport.ts",
  "src/app/opengraph-image.tsx",
  "src/app/twitter-image.tsx",
];
const failures = [];
for (const rel of required) if (!fs.existsSync(path.join(ROOT, rel))) failures.push(`Missing ${rel}`);
for (const alternatives of [["src/app/icon.svg", "src/app/icon.png"], ["src/app/apple-icon.svg", "src/app/apple-icon.png"]]) {
  if (!alternatives.some((rel) => fs.existsSync(path.join(ROOT, rel)))) {
    failures.push(`Missing one supported icon asset: ${alternatives.join(" or ")}`);
  }
}
const seo = fs.readFileSync(path.join(ROOT, "src", "lib", "seo.ts"), "utf8");
if (!seo.includes("process.env.NEXT_PUBLIC_SITE_URL || DEFAULT_SITE_URL") || seo.includes("process.env.VERCEL_URL")) {
  failures.push("Canonical site URL must use the stable public domain, not Vercel's per-deployment hostname");
}
const sitemap = fs.readFileSync(path.join(APP, "sitemap.ts"), "utf8");
if (!sitemap.includes("services.slug") || !sitemap.includes("/services/${encodeURIComponent(s.slug)}")) {
  failures.push("Public service detail pages missing from sitemap source");
}
const rootLayout = fs.readFileSync(path.join(APP, "layout.tsx"), "utf8");
for (const token of ["metadataBase", "openGraph", "twitter", "manifest", "getSiteUrl"]) {
  if (!rootLayout.includes(token)) failures.push(`Root metadata missing ${token}`);
}
const proxy = fs.readFileSync(path.join(APP, "../proxy.ts"), "utf8");
if (!proxy.includes("X-Robots-Tag")) failures.push("Private-route X-Robots-Tag missing");
const robots = fs.readFileSync(path.join(APP, "robots.ts"), "utf8");
if (!proxy.includes('process.env.VERCEL_ENV === "preview"') || !proxy.includes('"noindex, nofollow, noarchive"')) {
  failures.push("All preview responses must carry an X-Robots-Tag noindex header");
}
if (!robots.includes('process.env.VERCEL_ENV === "preview"') || !robots.includes('disallow: "/"')) {
  failures.push("Preview robots.txt must disallow the entire site");
}
const settingsApi = fs.readFileSync(path.join(APP, "api/admin/settings/route.ts"), "utf8");
for (const key of ["seo_title", "seo_description", "seo_keywords", "seo_og_image"]) {
  if (!settingsApi.includes(key)) failures.push(`Admin SEO key missing ${key}`);
}
if (failures.length) {
  console.error("SEO validation failed:\n- " + failures.join("\n- "));
  process.exit(1);
}
console.log("SEO validation passed: metadata, canonical infrastructure, robots, sitemap, manifest, social images, private-route controls, and admin SEO settings are present.");
