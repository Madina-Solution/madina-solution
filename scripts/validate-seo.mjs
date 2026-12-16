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
if (!fs.existsSync(path.join(APP, "icon.svg")) && !fs.existsSync(path.join(APP, "icon.png"))) {
  failures.push("Missing src/app/icon.svg or src/app/icon.png");
}
if (!fs.existsSync(path.join(APP, "apple-icon.svg")) && !fs.existsSync(path.join(APP, "apple-icon.png"))) {
  failures.push("Missing src/app/apple-icon.svg or src/app/apple-icon.png");
}
const rootLayout = fs.readFileSync(path.join(APP, "layout.tsx"), "utf8");
for (const token of ["metadataBase", "openGraph", "twitter", "manifest", "getSiteUrl"]) {
  if (!rootLayout.includes(token)) failures.push(`Root metadata missing ${token}`);
}
const proxy = fs.readFileSync(path.join(APP, "../proxy.ts"), "utf8");
if (!proxy.includes("X-Robots-Tag")) failures.push("Private-route X-Robots-Tag missing");
const settingsApi = fs.readFileSync(path.join(APP, "api/admin/settings/route.ts"), "utf8");
for (const key of ["seo_title", "seo_description", "seo_keywords", "seo_og_image"]) {
  if (!settingsApi.includes(key)) failures.push(`Admin SEO key missing ${key}`);
}
if (failures.length) {
  console.error("SEO validation failed:\n- " + failures.join("\n- "));
  process.exit(1);
}
console.log("SEO validation passed: metadata, canonical infrastructure, robots, sitemap, manifest, social images, private-route controls, and admin SEO settings are present.");
