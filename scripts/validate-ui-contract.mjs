import fs from 'node:fs';

const read = (file) => fs.readFileSync(file, 'utf8');
const checks = [];
const assert = (label, condition) => checks.push([label, Boolean(condition)]);

const home = read('src/app/(public)/page.tsx');
const publicLayout = read('src/app/(public)/layout.tsx');
const adminLayout = read('src/app/(admin)/admin/layout.tsx');
const adminShell = read('src/app/(admin)/admin/admin-shell.tsx');
const proxy = read('src/proxy.ts');
const mega = read('src/components/layout/mega-menu.tsx');
const settingsRoute = read('src/app/api/admin/settings/route.ts');
const env = read('src/lib/env.ts');

assert('Homepage lives inside the shared public layout', !fs.existsSync('src/app/page.tsx') && publicLayout.includes('getPublicSiteConfig'));
assert('Public layout consumes the same site config', publicLayout.includes('getPublicSiteConfig') && publicLayout.includes('siteName={config.siteName}'));
assert('Admin layout requires explicit admin.access', adminLayout.includes('hasAnyPermission(session.role, ["admin.access"])'));
assert('Admin shell uses the centralized admin.access permission instead of a duplicate role allow-list', !adminShell.includes('ADMIN_ROLES') && adminShell.includes('hasPermission(user.role, "admin.access")'));
assert('Admin navigation uses concise Indonesian workspaces', ['Penjualan', 'Katalog & Konten', 'Studio & Produksi', 'Keuangan', 'Sistem & Pengaturan'].every((label) => adminShell.includes(`label: "${label}"`)));
const accountLayout = read("src/app/(public)/account/layout.tsx");
const accountShell = read("src/app/(public)/account/account-shell.tsx");
assert("Customer account routes require a server-side customer session before rendering", accountLayout.includes("getSession()") && accountLayout.includes("redirect(\"/login\")") && accountLayout.includes('session.role !== "customer"') && accountLayout.includes('redirect("/admin")') && !accountLayout.startsWith('"use client"'));
assert("Account navigation remains in a dedicated client shell after server gating", read("src/app/(public)/account/account-shell.tsx").startsWith('"use client"') && read("src/app/(public)/account/account-shell.tsx").includes("Pengaturan lainnya"));
assert("Customer workspace has five primary destinations", ["Ringkasan", "Pesanan", "Favorit", "Pesan", "Profil"].every((label) => accountShell.includes(`label: "${label}"`)));
assert("Secondary account destinations are grouped behind Lainnya", accountShell.includes("Pengaturan lainnya") && ["Alamat", "Keuangan", "Pengaturan"].every((label) => accountShell.includes(`label: "${label}"`)));
assert("Notifications remain reachable from the account header", accountShell.includes("<NotificationBell className=\"shrink-0\" />"));

const servicesPage = read("src/app/(public)/services/page.tsx");
assert("Services landing page keeps four featured offers, non-duplicated remaining services, and compact browse-by-need groups", servicesPage.includes("serviceList.slice(0, 4)") && servicesPage.includes("serviceList.slice(4).filter") && servicesPage.includes("groupedServiceSlugs") && servicesPage.includes("Layanan lainnya") && servicesPage.includes("<details className=\"group mt-3") && servicesPage.includes("Lihat {group.items.length} pilihan"));
const homeServices = read("src/components/home/services.tsx");
const homeProducts = read("src/components/home/featured-products.tsx");
const homeTestimonials = read("src/components/home/testimonials.tsx");
const homeFaq = read("src/components/home/faq.tsx");
const homeCta = read("src/components/home/cta.tsx");
assert("Homepage preview sections use compact item limits", homeServices.includes(".limit(3)") && homeProducts.includes(".limit(4)") && homeTestimonials.includes(".limit(3)") && homeFaq.includes(".limit(4)"));
assert("Homepage CTA does not repeat the public statistics shown in Why Us", !homeCta.includes("getPublicStats") && !homeCta.includes("stats.products"));
assert("Monitoring workspace is distinguished from the main operational queue overview", read("src/app/(admin)/admin/control-center/page.tsx").includes("Aktivitas dan pemantauan operasional"));
const adminDashboard = read("src/app/(admin)/admin/page.tsx");
assert("Admin sidebar exposes one primary overview and keeps monitoring reachable from it", !adminShell.includes("CONTROL_CENTER_ITEM") && adminDashboard.includes('href="/admin/control-center"') && adminDashboard.includes("Aktivitas & pemantauan"));
assert("Admin dashboard is action-first and grouped around operational queues", adminDashboard.includes("Antrean pekerjaan") && adminDashboard.includes("Pesanan terbaru") && adminDashboard.includes("Alur pesanan"));
assert("Admin dashboard does not label gross order value as revenue", !adminDashboard.includes("Pendapatan") && !adminDashboard.includes("RevenueChart"));
const productGrid = read("src/app/(public)/products/product-grid.tsx");
assert("Product catalogue progressively reveals 12 items without route navigation", productGrid.includes("INITIAL_PRODUCT_COUNT = 12") && productGrid.includes("PRODUCT_REVEAL_STEP = 12") && productGrid.includes("visibleProducts.map") && productGrid.includes("Tampilkan produk lainnya"));
assert("Catalog reveal state resets through a route-param keyed component, not a setState effect", read("src/app/(public)/products/page.tsx").includes("key={JSON.stringify(params)}") && !productGrid.includes("React.useEffect"));
assert('Admin shell renders shared branding logo', adminShell.includes('siteLogo') && (adminShell.includes('BrandMark') || adminShell.includes('SiteImage')));
assert('Admin sidebar hides visual scrollbar while retaining overflow', adminShell.includes('overflow-y-auto') && adminShell.includes('scrollbar-hide'));
assert('Proxy enforces route-level admin permissions', proxy.includes('getAdminRoutePermission') && proxy.includes('hasPermission'));
assert('Mega menu uses single navigation source', mega.includes('QUICK_NAV_SERVICES') && mega.includes('QUICK_NAV_PRODUCTS') && mega.includes('QUICK_NAV_EXPLORE') && mega.includes('@/lib/navigation'));
assert('Admin shell uses central route permission map', adminShell.includes('getAdminRoutePermission(href)') && adminShell.includes('getAdminRoutePermission(pathname)'));
assert('Resend status uses actual production provider variables', settingsRoute.includes('EMAIL_PROVIDER === "resend"') && settingsRoute.includes('RESEND_API_KEY') && settingsRoute.includes('EMAIL_FROM'));
assert('Environment accepts deliberate manual payment mode', env.includes('must be manual, midtrans or xendit'));

const failures = checks.filter(([, ok]) => !ok);
for (const [label, ok] of checks) console.log(`${ok ? 'PASS' : 'FAIL'} ${label}`);
console.log(`\nUI/architecture contract: ${checks.length - failures.length}/${checks.length} passed`);
if (failures.length) process.exit(1);
