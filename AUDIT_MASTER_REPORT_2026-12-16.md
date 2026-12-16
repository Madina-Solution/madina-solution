# Madina Solution — Master Audit, Engineering Remediation & Growth Blueprint

**Tanggal Audit:** 16 Desember 2026 (UTC)  
**Repository:** `Madina-Solution/madina-solution`  
**Branch Kerja:** `arena/665b8927-madina-solution` (branched dari `main` commit `dc591842a951840a13ece2cc14286a8defffdefb`, 2026-09-23)  
**Live Production URL:** `https://madinasolution.vercel.app` (Vercel project `madinasolution`, team `Madina Solution` — plan `hobby`)  
**Neon Target Database:** Project `Madina Solution` (`broad-pine-28910752`), branch `production`, **database `Madina Solution` (BUKAN `neondb`)** — akses konektor Neon tidak tersedia (`unsupported`), sehingga kondisi live database berstatus **`NOT VERIFIED`**.

> **Catatan Metodologi & Transparansi Data**  
> Seluruh temuan dibedakan secara tegas menjadi: **[TERVERIFIKASI]** (bukti langsung dari repository, Vercel API, fetch live, hasil command, atau dokumentasi resmi), **[ASUMSI]** (input pemodelan yang dapat diubah), **[HIPOTESIS]** (dugaan yang memerlukan validasi GSC/GA4/database/runtime), dan **`NOT VERIFIED`** (tidak dapat diperiksa karena kredensial, akses jaringan, atau konektor eksternal tidak tersedia). Laporan ini **tidak menjamin** persetujuan Google AdSense, peringkat #1 Google, atau nominal pendapatan tertentu. Tidak ada secret/token/password yang dicantumkan.

---

## 1. Executive Summary

### Status Keseluruhan Platform: **BELUM SIAP UNTUK SCALING KOMERSIAL & BELUM SIAP MENGAJUKAN ADSENSE**

Madina Solution memiliki fondasi teknis aplikasi yang ambisius dan relatif matang di level arsitektur Next.js 16 + Drizzle ORM + RBAC terpusat (141 route, 78 API route, i18n `next-intl`, admin panel lengkap, kontrak validasi internal yang kuat). **Namun**, audit lintas GitHub, Vercel, dan halaman live menemukan **4 risiko P0 yang menghentikan rilis dan pengajuan AdSense**:

1. **Drift Kode Sumber Parah & Kebocoran `src/.env` di Bundle CLI Vercel [TERVERIFIKASI]**:  
   GitHub `main` berhenti di `dc59184` (`2026-09-23`), sedangkan deployment produksi aktif (`dpl_HnfRZk11qPgks7EzhML3JeG13BB9`, sekitar `2026-10-06`) di-deploy langsung via Vercel CLI tanpa tautan Git, membawa fitur v1.11–1.23.2 (termasuk `/tools`, `/editorial-policy`, `/feed.xml`, 2 cron jobs, rute PayPal/shipping/quote) **serta file `src/.env` ikut terbundel di artifact deployment** (UID `8d84314f06b543ebea23bba55582964e907fd15b`). **JANGAN deploy ulang dari `main` sebelum sinkronisasi sumber.** Rotasi seluruh secret yang pernah berada di `src/.env` wajib dilakukan segera.
2. **Kerentanan Auth & RBAC P0 di Baseline `dc59184` [TERVERIFIKASI — SUDAH DIPERBAIKI DI BRANCH INI]**:  
   - `src/lib/auth/firebase-server.ts` sebelumnya tidak memverifikasi `email_verified === true` (potensi pengambilalihan akun via pencocokan email Firebase).  
   - `src/app/api/admin/users/[id]/route.ts` sebelumnya tidak memeriksa role target maupun validitas UUID (admin berpotensi mengubah/menonaktifkan akun `super_admin` atau peer `admin`).
3. **Blocker Google AdSense & Kualitas Konten/Kepercayaan [TERVERIFIKASI]**:  
   - **7 dari 12 artikel `panduan-madina-*`** (`1, 3, 4, 5, 6, 7, 8`) hanya berisi ~20 kata placeholder dengan judul H1, `<title>`, dan tag saling bertabrakan.  
   - **Belum memiliki custom domain** (masih `madinasolution.vercel.app`, subdomain PSL berisiko penolakan tinggi & mengunci persetujuan ke `.vercel.app`).  
   - **Banner cookie biner** tidak memenuhi Google-certified CMP & **IAB TCF v2.3** (wajib sejak **1 Maret 2026** untuk traffic EEA/UK/CH).  
   - **Kontradiksi kepercayaan**: `/editorial-policy` menyatakan *"Tidak membuat bukti palsu"*, namun halaman live menampilkan testimoni template berulang, rating seeded `4.7–4.9` pada related products (`0 ulasan`), dan nama klien fiktif (`Batik Arunika`, `CV Maju Bersama`, `Batik Kedu`) pada detail studi konsep.  
   - `/ads.txt` dan `/api/health` gagal diverifikasi via non-API fetch HTML (`NOT VERIFIED`).
4. **Konflik Vercel Hobby Terms of Service [TERVERIFIKASI]**:  
   Tim `Madina Solution` berada pada plan `hobby`. Section 4 Vercel ToS (diperbarui `2026-10-19`) membatasi Hobby untuk penggunaan personal/non-komersial; platform e-commerce, pembayaran, dan AdSense melanggar ketentuan dan berisiko suspend (`503 DEPLOYMENT_PAUSED`). Upgrade ke **Vercel Pro (`$20/bulan`)** sangat direkomendasikan sebelum monetisasi penuh.

### Perbaikan Aman yang Sudah Diterapkan di Branch `arena/665b8927-madina-solution`
Tanpa migrasi database, tanpa push ke `main`, dan tanpa deploy produksi, **39 file tracked yang dimodifikasi + 3 file kode/konfigurasi baru (`.vercelignore`, `src/app/api/blog/[slug]/view/route.ts`, `src/components/blog/article-view-beacon.tsx`)** telah diselesaikan, ditambah **blueprint SQL non-destruktif** (`docs/db/recommended-indexes-and-fks.sql`) dan **7/7 draf artikel rewrite P0 lengkap** (`content-drafts/panduan-madina-{1,3,4,5,6,7,8}-*.md`). Seluruh **`typecheck`**, **`lint`**, dan **14/14 script validator statis** lulus (`exit 0`).

---

## 2. Technical Audit Report

| Komponen | Kondisi Saat Ini | Temuan | Risiko | Prioritas | Rekomendasi | Status |
|---|---|---|---|---|---|---|
| **Deployment Provenance & Env Hygiene** | Vercel `dpl_HnfRZk11qPgks7EzhML3JeG13BB9` CLI deploy (`READY`/`PROMOTED`); GitHub `main` tertinggal di `dc59184`; 2 deploy Git `BLOCKED` (`TEAM_ACCESS_REQUIRED`) | `src/.env` ikut terbundel di deployment CLI; tidak ada `.vercelignore`; git history & grep kode lokal bersih dari secret hardcoded | **Kritis** — kebocoran kredensial, kehilangan kode v1.11–1.23.2 jika deploy `main` | **P0** | (1) Tambah `.vercelignore` (selesai di branch). (2) Ekspor/rekonsiliasi source v1.23.2 ke branch Git. (3) Rotasi semua secret yang pernah ada di `.env` lokal. (4) Perbaiki GitHub–Vercel team access & matikan CLI deploy tanpa review | **MITIGATED (`.vercelignore` dibuat; sinkronisasi & rotasi menunggu owner)** |
| **Vercel Plan & Config** | Plan `hobby`, region `sin1`, Node `24.x`, `fluid: true`, max `300s`, 2/2 cron slots di prod, `ssoProtection: all_except_custom_domains` | Vercel ToS Section 4 melarang penggunaan komersial pada Hobby; env vars Vercel hanya `DATABASE_URL` (all) dan `SESSION_SECRET` (prod) | **Kritis/Tinggi** — risiko `503 DEPLOYMENT_PAUSED`, kehilangan email/payment/upload durability/rate-limit terdistribusi | **P0** | Upgrade ke Pro (`$20/bln`), hubungkan custom domain, lengkapi env vars (`NEXT_PUBLIC_SITE_URL`, Cloudinary, Resend, Midtrans/Xendit, Upstash, Firebase, AdSense, GA4) | **OPEN (Owner Action)** |
| **Firebase Social Auth (`src/lib/auth/firebase-server.ts`)** | Memverifikasi ID token lalu mencocokkan akun lokal via email | Sebelumnya tidak mengecek `payload.email_verified === true` | **Kritis** — account takeover akun `admin`/`super_admin` via provider tanpa verifikasi email | **P0** | Wajibkan `email_verified === true` sebelum link/login akun | **FIXED di branch** |
| **Admin User RBAC (`src/app/api/admin/users/[id]/route.ts`)** | PATCH profil/role user admin | Sebelumnya tidak cek UUID, tidak cek role target, mengizinkan self-deactivation | **Kritis** — eskalasi/sabotase `admin` terhadap `super_admin` atau peer `admin`; error 500 pada UUID invalid | **P0** | Validasi UUID, cek `canAssignRole(session.role, targetUser.role)`, blokir self-demotion & self-deactivation | **FIXED di branch** |
| **Payment: Midtrans (`src/lib/payment/midtrans-provider.ts`)** | Integrasi Snap + Core API `/v2/*` | Sebelumnya hardcode `https://app.midtrans.com` untuk semua endpoint & tanpa switch sandbox | **Tinggi** — status/cancel/refund gagal di production (wajib `api.midtrans.com`) & tak bisa uji sandbox | **P1** | Pisahkan `snapBase` (`app.*`) dan `apiBase` (`api.*`) berbasis `MIDTRANS_IS_PRODUCTION` | **FIXED di branch** |
| **Payment: Xendit (`src/lib/payment/xendit-provider.ts`)** | Verifikasi webhook `x-callback-token` | Sebelumnya pakai `!==` terhadap `XENDIT_SECRET_KEY` (bukan webhook token khusus & rentan timing attack) | **Tinggi** — melanggar dokumen keamanan Xendit, risiko gagal verifikasi atau kebocoran key | **P1** | Wajibkan `XENDIT_WEBHOOK_VERIFICATION_TOKEN` + `crypto.timingSafeEqual` | **FIXED di branch** |
| **Payment Service (`src/lib/payment/service.ts`)** | Factory provider + ledger | Di `dc59184`: sebelumnya throw saat `PAYMENT_PROVIDER=manual` dan tanpa atomic lock di `confirmManual`; dukungan refund reversal ledger & DP 50% (disebut `/faq`) masih perlu diverifikasi terhadap v1.23.2 | **Tinggi** — inkonsistensi FAQ vs checkout, race condition konfirmasi manual | **P1** | Tambah `ManualPaymentModeError` + atomic conditional update di `confirmManual()` (selesai); selaraskan refund reversal & DP 50% setelah sinkronisasi v1.23.2 | **PARTIAL (Manual mode & atomic lock FIXED; refund reversal/DP 50% OPEN)** |
| **Checkout & Coupon (`src/app/api/orders/route.ts`)** | Transaksi order + kupon + lampiran | Sebelumnya bypass `startDate`/`endDate`/`minPurchase`/`usageLimit`, increment di luar tx, tanpa rate limit, guest dapat menyertakan `designFiles`, audit email memakai input form | **Tinggi** — penyalahgunaan kupon, race condition limit, spam order, bypass ownership lampiran | **P1** | Tambah rate limit `10/menit/IP`, wajib login untuk `designFiles`, validasi penuh kupon + atomic conditional increment di `db.transaction` | **FIXED di branch** |
| **Remaining Checkout/Order Bugs** | `order-number.ts`, `cart/validate`, `validations/checkout`, `payment-proof`, `account/orders/[id]/files/[mediaId]` | `COUNT(*)` race nomor order; unbounded `quantity`; `pickup` wajib alamat; `proofUrl` tanpa validasi & ambil payment tertua; redirect 302 ke raw permanent URL (catatan: jangan proxy file > 4.5 MB lewat Vercel Function karena limit payload) | **Tinggi/Sedang** — duplikasi nomor order, kebocoran file digital, error UX pickup | **P1** | `MS-YYYY-XXXXXXXX` random hex, batas kuantitas & pickup optional address, `cart/validate` dukung layanan, `payment-proof` HTTPS + latest payment + rate limit (selesai); gunakan **Cloudinary signed expiring URL** untuk download privat di vNext | **PARTIAL (4/5 FIXED di branch; signed URL download OPEN)** |
| **Media Upload (`src/app/api/media/upload/route.ts`)** | Upload file customer/order/admin | Sebelumnya tanpa rate limit, menerima `visibility=public` dari klien untuk file order, cek ownership `revisionId` dilewati jika `orderId` kosong, serta SVG diizinkan untuk semua role | **Tinggi** — eksposur file privat pelanggan, penyalahgunaan kuota, risiko XSS via SVG | **P1** | Tambah `RATE_LIMITS.upload`, paksa `visibility="private"` untuk `PRIVATE_ONLY_PURPOSES`, cek ownership order dari `revisionId`, batasi `image/svg+xml` hanya untuk admin/konten (`settings.update`/`media.upload`) | **FIXED di branch** |
| **Forgot Password & Login (`src/app/api/auth/*`)** | Reset link & rate-limit IP | `forgot-password` fallback ke `http://localhost:3000`; `login` memakai raw `x-forwarded-for` (bisa mengandung rantai IP) | **Sedang** — link reset rusak jika env URL kosong; spoofing key rate limit | **P1** | Pakai `getSiteUrl()` di `forgot-password`; parse IP pertama `.split(",")[0].trim()` di `login` | **FIXED di branch** |
| **Rate Limiting (`src/lib/security/rate-limit.ts`)** | Upstash Redis + fallback memory | Env Upstash kosong di Vercel sehingga produksi memakai instance-local Map; `search`/`webhook` sebelumnya tanpa limiter; `contact`/`newsletter`/`login` sebelumnya raw XFF | **Sedang** — proteksi brute force/DoS lemah di serverless | **P1** | Limiter ditambahkan pada `search` & `webhook`, IP XFF dirapikan di `login`/`contact`/`newsletter` (selesai); provision Upstash Redis & pasang env vars di Vercel | **PARTIAL (Rute & XFF FIXED; Upstash env OPEN)** |
| **HTML Sanitizer (`src/lib/sanitize-rich-html.ts`)** | Regex allowlist sanitizer | Sebelumnya hanya cek prefix mentah `javascript:` (bisa dilewati via HTML entity/whitespace/newline) & satu pass regex untuk tag berbahaya | **Tinggi** — potensi stored XSS dari konten admin/rich-text | **P1** | Tambah entity decoding + control-char stripping + scheme allowlist (`http/https/mailto/tel`, data image terbatas), loop fixed-point tag stripping incl. `<style>`. Rekomendasi jangka panjang: ganti dengan `DOMPurify` / `sanitize-html` | **FIXED (hardened di branch; library replacement direkomendasikan di vNext)** |
| **Security Headers & CSP (`src/proxy.ts`)** | CSP prod, HSTS, X-Frame-Options, X-Robots-Tag | CSP belum mencantumkan `fundingchoicesmessages.google.com`, `ep1/ep2.adtrafficquality.google`, `*.googlesyndication.com`, `*.doubleclick.net`, `*.analytics.google.com`; `/api/` belum berheader `X-Robots-Tag` | **Sedang** — script AdSense/CMP terblokir CSP di produksi; endpoint API berpotensi ter-crawl | **P1** | Perluas host allowlist AdSense/CMP/GA4 dan tambah `X-Robots-Tag: noindex, nofollow, noarchive` pada `/api/*` | **FIXED di branch** |
| **Database Schema (`src/db/schema.ts`)** | 709 baris PostgreSQL Drizzle, migrations `0001`–`0011` (`db:migrate` menutupi error dengan `\|\| true`) | Banyak FK & kolom query tanpa index (`products`, `services`, `orders`, `orderItems`, `orderStatusHistory`, `payments.providerPaymentId`, `reviews`, `favorites` tanpa unique `(userId, productId/serviceId)`, `addresses`, `designRevisions`, `notifications`, `messages`, `articles`, `auditLogs`, `media`); missing FK `orders.couponId`, `categories.parentId` | **Tinggi** — sequential scan lambat saat data tumbuh, duplikat favorites, inkonsistensi relasi | **P1** | Sinkronkan schema v1.23.2 dulu, hapus `\|\| true` dari `db:migrate`, buat migrasi index non-destruktif (`CREATE INDEX CONCURRENTLY` bila tabel besar) | **OPEN (Jangan migrasi prod sebelum sinkronisasi)** |
| **Env Hygiene (`.env.example`)** | Template env lokal | Sebelumnya mencantumkan `EMAIL_PROVIDER=gmail`/`GMAIL_*` yang bertentangan dengan `src/lib/env.ts` (`resend` wajib di prod); kurang variabel Upstash, Midtrans flag, Xendit webhook token, GA4, monitoring | **Sedang** — kebingungan operasional & kegagalan konfigurasi prod | **P2** | Selaraskan `.env.example` dengan kode aktual | **FIXED di branch** |
| **Firebase Config (`.firebaserc`)** | `"default": "madinasollution"` | Kemungkinan typo `"madinasollution"` (double `l`), belum terverifikasi terhadap Firebase Console | **Rendah** — risiko deploy Firebase/DataConnect salah project | **P2** | Verifikasi Project ID asli di Firebase Console sebelum mengubah | **OPEN (`NOT VERIFIED`)** |
| **Frontend Accessibility (`<main>` nesting)** | `(public)/layout.tsx` sudah membungkus `{children}` dalam `<main>` | 5 halaman (`page.tsx`, `blog/page.tsx`, `blog/[slug]/page.tsx`, `portfolio/[slug]/page.tsx`, `products/[slug]/page.tsx`) menaruh `<main>` bersarang | **Sedang** — melanggar WCAG 2.2 landmark uniqueness (screen reader confusion) | **P2** | Ganti `<main>` dalam 5 halaman menjadi `<div>` | **FIXED di branch** |
| **Blog Rendering & Data Purity (`blog/[slug]/page.tsx`, `products/[slug]/page.tsx`)** | ISR 60s + view beacon API + live ratings | Sebelumnya: bug `midpoint` memakai jumlah paragraf sebagai offset karakter, `viewCount + 1` saat ISR render (rentan hitungan bot), `products/[slug]` fallback ke `madinasolution.web.app` & tampilkan `products.rating` stale | **Sedang** — penempatan CTA/iklan salah, data rating menyesatkan, canonical legacy, viewCount bias bot | **P1/P2** | Perbaiki `midpoint` via `matchAll(/<\/p>/gi)`; ganti fallback URL ke `getSiteUrl()`; hitung rating live dari `reviews` (`isApproved=true`) & sembunyikan bintang jika `reviewCount === 0`; pindahkan `viewCount` ke beacon `POST /api/blog/[slug]/view` dengan filter bot & rate limit | **FIXED di branch** |
| **Observability & Error Monitoring** | `src/instrumentation.ts` mendukung `ERROR_MONITORING_WEBHOOK_URL`; `scripts/validate-release.mjs` kini sudah menyertakan `validate:seo` | Tidak ada Vercel Analytics/Speed Insights aktif; `/api/health` gagal diverifikasi via HTML fetcher; `uev_qQ9jl99iTdlcAiVd8r4DxRdR` AI Gateway key unlimited (`Agen Arena`) | **Sedang** — blind spot uptime/error/CWV & risiko biaya API tak terbatas | **P2** | Pasang webhook monitoring (Sentry/Slack), aktifkan Speed Insights, tetapkan spend limit pada AI Gateway key | **PARTIAL (`validate:seo` di `validate:release` FIXED; webhook/Speed Insights/limit OPEN)** |
| **Template Data & UX Hygiene** | `/`, `/products`, `/services`, `/portfolio`, `/about` | Typo `"Undangan Custome"`; 81 produk memakai foto Unsplash berulang (`photo-1561070791...` dll) & `ChatGPTImage7Sep2026*.png` duplikat; 16 layanan semua Unsplash stok; `/contact` Maps tile `gcid:clothing_store`; jargon dev (`database`, `dashboard`) di copy publik; `seed-rich.ts` mengisi testimoni/rating palsu | **Tinggi** — menurunkan kepercayaan pembeli, melanggar `/editorial-policy`, berisiko "Low value content" AdSense | **P0/P1** | Ganti dengan foto proyek asli, bersihkan typo/jargon, hapus/koreksi testimoni template & rating seeded, selaraskan kategori GBP | **OPEN (Data DB + aset foto pemilik)** |

---

## 3. SEO Audit Report, Technical SEO, Local SEO & Keyword Map

### 3.1 Temuan Technical SEO [TERVERIFIKASI]
- **Homepage `<title>`**: Live production menampilkan `"Creative Business Platform"` (override dari DB `seo_title`, menghilangkan nama brand & keyword utama `Percetakan, Desain & Branding`). Harus diubah menjadi mis. `Madina Solution — Percetakan, Desain Grafis & Branding UMKM`.
- **Canonical & `getSiteUrl()`**: Sebelumnya jatuh ke `VERCEL_URL` (host preview sementara) atau hardcoded `madinasolution.web.app` di `products/[slug]/page.tsx` dan `src/lib/constants.ts`. **Sudah diperbaiki** di branch agar memprioritaskan `NEXT_PUBLIC_SITE_URL`, lalu `VERCEL_PROJECT_PRODUCTION_URL`, lalu `DEFAULT_SITE_URL`, dan `BRAND.website` diselaraskan ke `madinasolution.vercel.app` (hingga custom domain aktif).
- **Sitemap (`/sitemap.xml`)**: Sebelumnya **tidak menyertakan seluruh 16 URL `/services/[slug]`** — **sudah diperbaiki** di `src/app/sitemap.ts`. Periksa juga `/tools` dan `/editorial-policy` setelah sinkronisasi kode v1.23.2.
- **Robots & Crawl Control**: `/robots.txt` publik dan memblokir rute privat/API/checkout; `src/proxy.ts` kini juga menambahkan `X-Robots-Tag: noindex, nofollow, noarchive` pada `/api/*`.
- **Structured Data (JSON-LD)**:
  - `OrganizationSchema`: Bug telepon `08...` menjadi `+08...` **sudah diperbaiki** ke format E.164 `+628...`; `sameAs: []` kosong dihapus hingga profil sosial terverifikasi diisi.
  - `ArticleSchema`: Sebelumnya menandai organisasi sebagai `@type: "Person"` dan tanpa `publisher.logo` — **sudah diperbaiki** agar memakai `"Organization"` jika tidak ada penulis manusia bernama + menyertakan `publisher.logo`.
  - `ServiceSchema`: Halaman `/services/[slug]` sebelumnya memakai `CreativeWorkSchema` — **sudah diganti** ke `@type: "Service"` dengan harga penawaran jika `> 0`.
  - `ProductSchema`: **Belum memenuhi Merchant Listing lengkap** (shipping details, return policy) — tambahkan setelah kebijakan ongkir/retur terkonfirmasi pasti di database.
- **Metadata `isActive` Guard**: `generateMetadata` pada `/products/[slug]` dan `/services/[slug]` sebelumnya tidak memfilter `isActive: true` — **sudah diperbaiki** di branch.
- **Custom Domain & Migrasi**: `madinasolution.vercel.app` tidak ideal untuk brand equity jangka panjang dan membuat persetujuan AdSense terkunci ke subdomain gratis. Amankan `madinasolution.co.id` atau `madinasolution.id` / `.com`, pasang redirect 301 dari domain lama bila diperlukan, lalu daftarkan Domain Property di Google Search Console.
- **GSC / Indexing / Traffic Status**: **`NOT VERIFIED`** (tidak ada akses Google Search Console & GA4; file verifikasi `public/google10fc1601f9145adc.html` ada di repo).

### 3.2 Local SEO Audit [TERVERIFIKASI + NOT VERIFIED]
- Alamat tercantum di Kedu, Temanggung, Jawa Tengah (`addressLocality: "Kedu"`, `addressRegion: "Jawa Tengah"`, `addressCountry: "ID"`).
- **Bug Kategori Maps [TERVERIFIKASI]**: Metadata tile Google Maps pada `/contact` menampilkan `gcid:clothing_store` (tidak sesuai bisnis percetakan & desain). Verifikasi & perbaiki **Google Business Profile (GBP)** menjadi kategori primer *Commercial Printer* / *Print Shop* atau *Graphic Designer* + kategori sekunder relevan.
- **Konsistensi NAP (Name, Address, Phone, Email)**: Variasi huruf email (`Perc.madina@gmail.com` vs lowercase) dan konsistensi format nomor telepon perlu distandardisasi di footer, `/contact`, GBP, dan media sosial.
- **Peringatan Doorway Pages**: Jangan membuat halaman lokasi massal tipis (mis. `/percetakan-semarang`, `/percetakan-magelang`, dst. tanpa workshop/studi kasus nyata). Fokus pada 1 halaman lokal kuat + konten proyek asli di area Temanggung, Magelang, Wonosobo, Semarang.
- Status GBP reviews, local pack rankings, & citation consistency: **`NOT VERIFIED`**.

### 3.3 Audit Kualitas 12 Artikel Live (`panduan-madina-*`) + 1 Pillar [TERVERIFIKASI]
*(Diperiksa langsung via live fetch `/feed.xml` dan `/blog/[slug]`; seluruh 12 `panduan-madina-*` diterbitkan serentak pada `2026-10-06T05:29:02Z`.)*

| Slug | Status Live | Estimasi Kata | Isu Kritis | Keputusan Editorial |
|---|---|---|---|---|
| `panduan-branding-umkm-identitas-merek-profesional` | Live (`2026-09-15`) | Substantif (pillar) | Kategori kurang pas (`Printing`), belum ada penulis manusia bernama | **Pertahankan & Perkuat** (pindah kategori ke `Branding`, tambah studi kasus & penulis nyata) |
| `panduan-madina-1` (Bahan Banner) | Live (`2026-10-06`) | **~20 kata (placeholder)** | H1 / `<title>` / tag tidak selaras (Material Cetak vs Banner) | **Tulis Ulang Total (1.200–1.800 kata)** atau `noindex`/draft sampai selesai |
| `panduan-madina-2` (Checklist File Siap Cetak) | Live (`2026-10-06`) | ~350 kata | Tidak ada gambar; kurang contoh teknis CMYK/bleed/resolusi | **Perluas** jadi panduan lengkap + tabel checklist PDF unduhan |
| `panduan-madina-3` (Kartu Nama) | Live (`2026-10-06`) | **~20 kata (placeholder)** | H1/title mismatch (Checklist File vs Kartu Nama) | **Tulis Ulang Total** atau `noindex` sementara |
| `panduan-madina-4` (Branding UMKM Logo ke Kemasan) | Live (`2026-10-06`) | **~20 kata (placeholder)** | H1/title mismatch (Konten Visual vs Branding UMKM) + kanibalisasi pillar | **Konsolidasi** / tulis ulang fokus arsitektur kemasan (bedakan intent dari pillar!) |
| `panduan-madina-5` (Stiker Produk) | Live (`2026-10-06`) | **~20 kata (placeholder)** | H1/title mismatch (Finishing Premium vs Stiker) | **Tulis Ulang Total** (vinyl vs bontax vs transparan + matriks ketahanan air/lem) |
| `panduan-madina-6` (Signage Bisnis) | Live (`2026-10-06`) | **~20 kata (placeholder)** | Placeholder tipis | **Tulis Ulang Total** (jarak baca, bahan akrilik/ACP/neon box, izin pasang) |
| `panduan-madina-7` (Poster Event) | Live (`2026-10-06`) | **~20 kata (placeholder)** | H1/title mismatch (Kemasan vs Poster Event) | **Tulis Ulang Total** (hierarki visual, ukuran A3/A2/A1, finishing) |
| `panduan-madina-8` (Company Profile) | Live (`2026-10-06`) | **~20 kata (placeholder)** | H1/title mismatch (Event Branding vs Company Profile) | **Tulis Ulang Total** (struktur 8–16 halaman + contoh PDF B2B) |
| `panduan-madina-9` (Undangan) | Live (`2026-10-06`) | ~220 kata | Label `5 menit baca` tidak akurat; tipis | **Perluas** (timeline H-90 ke cetak, pilihan kertas, kalkulasi jumlah + cadangan) |
| `panduan-madina-10` (Digital vs Large Format) | Live (`2026-10-06`) | ~250 kata | Terlalu singkat; tanpa tabel perbandingan | **Perluas** (DPI, mesin, biaya per m², kapan memilih offset vs digital vs outdoor) |
| `panduan-madina-11` (Finishing Cetak) | Live (`2026-10-06`) | ~230 kata | Terlalu singkat; tanpa foto perbandingan asli | **Perluas** (laminasi doff/glossy, spot UV, hotprint foil, emboss, die-cut) |
| `panduan-madina-12` (Brief Desain) | Live (`2026-10-06`) | ~260 kata | Tidak ada gambar; bisa jadi lead magnet template | **Perluas** + sematkan template brief unduhan & link ke `/order` |

> **Peringatan Indexing:** Jangan langsung menghapus URL yang sudah terindeks tanpa mengecek traffic/backlink di GSC terlebih dahulu. Prioritas teraman: **set `noIndex: true` di metadata admin** untuk 7 placeholder `panduan-madina-1,3,4,5,6,7,8` sampai naskah orisinal selesai ditulis, agar kualitas situs tidak merusak crawl budget maupun review AdSense.

### 3.4 Keyword Map Awal (Clustered — *Volume & KD: `NOT VERIFIED` tanpa GSC/Keyword Planner*)

| Klaster | Primary Keyword (ID) | Intent | Target URL | Prioritas | Catatan |
|---|---|---|---|---|---|
| Brand & Lokal | `percetakan temanggung`, `digital printing kedu`, `jasa desain grafis temanggung` | Navigational / Local Commercial | `/` & `/contact` | P0 | Perbaiki `<title>` beranda & kategori GBP |
| Produk — Stiker | `cetak stiker label kemasan`, `perbedaan stiker vinyl dan bontax` | Commercial / Informational | `/products/category/stiker` & `/blog/panduan-madina-5` | P1 | Tinggi potensi repeat order UMKM F&B |
| Produk — Undangan | `undangan custom temanggung`, `jenis kertas undangan pernikahan` | Commercial / Informational | `/products/undangan-custom` & `/blog/panduan-madina-9` | P1 | Perbaiki typo `"Undangan Custome"` & foto asli |
| Produk — Banner & Signage | `bahan banner flexi`, `cetak papan nama akrilik custom` | Commercial / Informational | `/products/category/signage` & `/blog/panduan-madina-1`, `-6` | P1 | Pisahkan intent indoor vs outdoor |
| Produk — Kemasan & Kartu | `cetak kartu nama`, `desain kemasan umkm`, `cetak company profile` | Commercial | `/services/packaging-design`, `/blog/panduan-madina-3`, `-8` | P1 | Dorong ke bundle desain + cetak (AOV tinggi) |
| Edukasi Pra-Cetak | `cara menyiapkan file siap cetak cmyk`, `bleed cetak artinya`, `finishing laminasi doff vs glossy` | Informational (E-E-A-T & AdSense) | `/blog/panduan-madina-2`, `-10`, `-11`, `-12` | P0 | Tinggi nilai guna, rendah kompetisi komersial langsung |
| Layanan Branding | `jasa branding umkm`, `paket desain logo perusahaan` | Commercial Investigation | `/services/umkm-starter-branding`, `/services/brand-identity` | P1 | Hubungkan dari pillar article |
| Tool Gratis | `kalkulator ukuran banner`, `kalkulator bleed cetak` | Utility / Link Magnet | `/tools` (di v1.23.2 prod) | P2 | Verifikasi fungsi & sinkronisasi ke Git |

---

## 4. Google AdSense Readiness Report

> **Standar Resmi Diverifikasi:** Google AdSense Program Policies, *Minimum Content Requirements*, `vercel.app` PSL status, Google-certified CMP + **IAB TCF v2.3 (wajib sejak 1 Maret 2026)** untuk EEA/UK/CH. Status di bawah berdasarkan bukti aktual per 16 Desember 2026. **DILARANG mengajukan AdSense sebelum seluruh blocker `FAIL` menjadi `PASS`.**

| Requirement | Current Status | Evidence | Risk | Required Fix | Priority |
|---|---|---|---|---|---|
| **Domain kepemilikan sendiri (bukan free subdomain)** | **FAIL** | Menggunakan `madinasolution.vercel.app`. Meski `vercel.app` ada di Public Suffix List (secara teknis dapat didaftarkan sejak 2023), subdomain gratis memiliki tingkat penolakan tinggi & mengunci persetujuan ke `.vercel.app` | Penolakan review / harus daftar ulang saat pindah domain | Beli & hubungkan custom domain (`madinasolution.id` / `.co.id` / `.com`) sebelum mengajukan | **P0** |
| **Konten orisinal, bernilai & tidak tipis (*Low Value Content*)** | **FAIL** | 7 dari 12 artikel `panduan-madina-*` hanya ~20 kata placeholder dengan judul/tag tidak sinkron; banyak produk berkata *"Deskripsi produk belum tersedia."* | Penolakan hampir pasti karena *Valuable Inventory: Scraped/Thin Content* | Tulis ulang 7 placeholder + perluas 5 artikel pendek (min. 1.000–1.500 kata orisinal bergambar asli) dan lengkapi deskripsi produk inti | **P0** |
| **Kepercayaan & E-E-A-T (tanpa bukti palsu)** | **FAIL** | `/editorial-policy` menolak bukti palsu, namun live UI memuat testimoni template, rating seeded `4.7–4.9` (`0 ulasan`), foto stok/AI berulang, dan nama klien fiktif pada konsep | Pelanggaran trust/deceptive content & risiko reputasi | Hapus testimoni/rating palsu di DB; gunakan foto asli proses cetak; tampilkan nama penulis manusia nyata + kredensial; labeli *concept study* secara konsisten | **P0** |
| **Google-certified CMP & IAB TCF v2.3 (EEA/UK/CH)** | **FAIL** | `src/components/consent/cookie-consent.tsx` adalah banner biner custom (tanpa Google-certified CMP, tanpa TCF v2.3 string, tanpa Consent Mode v2 granular, tanpa teardown saat revoke) | Pelanggaran kebijakan EU User Consent sejak 16 Jan 2024 (CH: 31 Jul 2024) & TCF v2.3 sejak **1 Mar 2026** → *Limited Ads* / suspend | Aktifkan Google Privacy & Messaging CMP (terintegrasi TCF v2.3) di dashboard AdSense, atau CMP tersertifikasi Google, & sinkronkan Consent Mode v2 | **P0** |
| **Aksesibilitas publik & bebas login/protection** | **PARTIAL** | Semua halaman publik utama mengembalikan 200; `ssoProtection: all_except_custom_domains` (preview non-custom berpotensi terblokir, custom domain bebas) | Crawler preview terblokir jika diuji di URL preview | Pastikan domain produksi final tidak memakai Vercel Deployment Protection; uji dengan *URL Inspection* GSC | **P1** |
| **`/ads.txt` tervalidasi** | **NOT VERIFIED** | `fetch_page` pada `/ads.txt` gagal (error fetcher HTML); kode `src/app/ads.txt/route.ts` ada, tetapi Publisher ID belum dikonfigurasi di env Vercel | Pendapatan tidak terverifikasi / *Earnings at risk* | Set `NEXT_PUBLIC_ADSENSE_PUBLISHER_ID` di Vercel setelah akun disetujui, lalu uji `curl -i https://<domain>/ads.txt` (HTTP 200 `text/plain`) | **P1** |
| **CSP Header mendukung AdSense & CMP** | **PARTIAL (FIXED di branch)** | Sebelumnya `src/proxy.ts` memblokir `fundingchoicesmessages.google.com` & `adtrafficquality.google`; sudah ditambahkan di branch, belum ter-deploy ke prod | Iklan & CMP tidak muncul di produksi | Deploy perubahan `proxy.ts` setelah sinkronisasi v1.23.2 | **P1** |
| **Kebijakan Privasi, Cookie, Tentang, Kontak, Editorial** | **PASS (Substansi ada; perlu pembaruan teknis)** | `/privacy`, `/cookies`, `/about`, `/contact`, `/terms`, `/refund-policy`, `/shipping-policy`, `/editorial-policy` live HTTP 200 | Perlu menyebut Google AdSense, DoubleClick cookie, Personalized Ads opt-out, & CMP TCF v2.3 secara eksplisit setelah aktif | Perbarui teks `/privacy` dan `/cookies` ketika AdSense/GA4/CMP diaktifkan; perbaiki `gcid:clothing_store` di GBP | **P1** |
| **Pemisahan iklan dari UX inti & Checkout/Auth** | **PASS (dengan catatan CLS)** | `(public)/layout.tsx` tidak memuat slot pada `/checkout`, `/login`, `/account`, `/admin`; **namun** `adsSlots.top` di atas `<main>` berisiko CLS jika tanpa reserved min-height | Gangguan UX / *accidental clicks* / CLS > 0.1 | Jangan tempatkan iklan di atas hero/di dekat tombol CTA checkout; selalu berikan `min-h` reservasi pada container iklan | **P1** |
| **Kepatuhan ToS Hosting (Komersial & Iklan)** | **FAIL** | Tim Vercel masih `hobby` (dilarang untuk penggunaan komersial per Vercel ToS Section 4) | `503 DEPLOYMENT_PAUSED` saat trafik atau monetisasi aktif | Upgrade ke Vercel Pro (`$20/bln`) | **P0** |

**Kesimpulan Readiness AdSense:** **~2/10 `PASS`, 2 `PARTIAL`, 5 `FAIL`, 1 `NOT VERIFIED` → JANGAN AJUKAN DULU.** Target realistis kesiapan pengajuan: **Hari ke-45–60** setelah custom domain, upgrade Vercel Pro, sinkronisasi Git/v1.23.2, pembersihan data/testimoni palsu, publikasi minimal 15–20 artikel orisinal bergambar asli, dan integrasi Google Privacy & Messaging CMP.

---

## 5. UI/UX, Accessibility (WCAG 2.2 AA) & Performance / CWV

### Ambang Resmi Core Web Vitals (75th percentile, data lapangan CrUX 28 hari)
- **LCP (Largest Contentful Paint):** Good `≤ 2.5s` | Needs Improvement `2.5–4.0s` | Poor `> 4.0s`
- **INP (Interaction to Next Paint):** Good `≤ 200ms` | Needs Improvement `200–500ms` | Poor `> 500ms`
- **CLS (Cumulative Layout Shift):** Good `≤ 0.1` | Needs Improvement `0.1–0.25` | Poor `> 0.25`
- **Field & Lab Measurements (Lighthouse/CrUX/PSI):** **`NOT VERIFIED`** (akses egress & browser lab eksternal tidak aktif di sandbox; aktifkan **Vercel Speed Insights** + pantau laporan CWV di GSC pasca-rilis).

### Temuan UI/UX & A11y [TERVERIFIKASI]
1. **5 Nested `<main>` Landmark** — **FIXED di branch** (`page.tsx`, `blog/page.tsx`, `blog/[slug]/page.tsx`, `portfolio/[slug]/page.tsx`, `products/[slug]/page.tsx`).
2. **Hero Image (`hero.tsx`)**: Sudah memakai `priority` + `quality={75}` (bagus untuk LCP), tetapi menggunakan gambar AI Cloudinary besar — kompres ke AVIF/WebP ≤ 150 KB & hindari animasi blocking pada elemen LCP.
3. **Ad Slot di Atas `<main>`**: `src/app/(public)/layout.tsx` dapat merender `AdSenseUnit` sebelum konten utama — pindahkan atau reservasi tinggi eksplisit agar CLS ≤ 0.1.
4. **Pagination `/products`**: Halaman menampilkan 12 dari 81 produk pada render awal; verifikasi navigasi paginasi & filter URL crawlable pada runtime QA.
5. **Inkonsistensi Copy & Bukti Sosial**: Hapus jargon developer (`database`, `dashboard`, `viewCount`) dari komponen publik; perbaiki typo `"Undangan Custome"`; pastikan harga `Print Consultation Rp 0` ditampilkan sebagai *"Gratis / Konsultasi Awal"* bukan harga nol mentah.
6. **Build Font Self-Hosting (Opsional)**: `src/app/layout.tsx` menggunakan `next/font/google` (`Inter`) yang memicu ketergantungan jaringan eksternal saat build (terbukti gagal di sandbox terisolasi). Mempertimbangkan `next/font/local` dapat membuat build CI/CD lebih deterministik.
7. **Target Aksesibilitas Berikutnya (Fase 3)**: Audit kontras teks `dark-400` di atas putih (`#fff`), focus-visible ring pada semua carousel/filter, `aria-current="page"` pada breadcrumb, label form checkout, dan uji navigasi keyboard penuh (`NOT VERIFIED` tanpa browser runtime).

---

## 6. Business Growth Strategy & Revenue Model

### 6.1 Posisi Strategis (3 Mesin Pertumbuhan)
Jangan menjadikan Google AdSense sebagai sumber pendapatan utama. Untuk percetakan & agensi desain seperti Madina Solution, **unit economics layanan & produk cetak jauh mengungguli RPM iklan display Indonesia**:
1. **Mesin Utama (70–80% target revenue): Direct Commerce & B2B Print/Branding** — Stiker label UMKM (repeat order bulanan), kemasan, company profile, signage toko, paket UMKM Starter Branding (`Rp 1,75 jt`), Brand Identity (`Rp 2,5 jt`), Corporate Branding (`Rp 3,5 jt`), dan Content Design Subscription (`Rp 1,2 jt/bln`).
2. **Mesin Sekunder (15–25%): High-AOV Lead Gen & Retainer** — Brief form/WA terstruktur untuk order proyek event, sekolah/instansi, hotel/F&B Temanggung–Magelang–Semarang–Wonosobo.
3. **Mesin Tambahan (3–10%): Content Monetization (AdSense + Lead Magnet)** — **Hanya** dipasang di artikel blog edukasi & `/tools` (JANGAN di halaman produk/checkout/beranda agar tidak menurunkan konversi e-commerce!).

### 6.2 Model Skenario Pendapatan Bulanan (12 Bulan Pasca-Relaunch)
> **DISLAIMER TEGAS:** Semua angka di bawah adalah **`[ASUMSI / SIMULASI PERENCANAAN]`**, **bukan data historis aktual** dan **bukan jaminan hasil**. Data penjualan, trafik organik, konversi, dan biaya pokok produksi (HPP) aktual saat ini berstatus **`NOT VERIFIED`**. Harga referensi diambil dari katalog live (`Rp 1,2 jt` subscription, `Rp 1,75 jt` branding UMKM, AOV cetak UMKM `[ASUMSI]`).

| Metrik (per bulan) | Conservative | Moderate | Growth | Aggressive |
|---|---:|---:|---:|---:|
| Pengunjung Organik / Bulan `[ASUMSI]` | 3.000 | 10.000 | 25.000 | 60.000 |
| **Pageviews Blog/Tools (AdSense-eligible)** `[ASUMSI]` | 2.000 | 8.000 | 22.000 | 60.000 |
| Asumsi RPM AdSense Indonesia (IDR / 1.000 PV) `[ASUMSI]` | Rp 12.000 | Rp 18.000 | Rp 22.000 | Rp 28.000 |
| **Estimasi Revenue AdSense** | **Rp 24.000** | **Rp 144.000** | **Rp 484.000** | **Rp 1.680.000** |
| Lead WA/Checkout dari Website (CR `0.8%–1.8%`) | 24 | 110 | 350 | 1.080 |
| Order Cetak & Desain Closing (Close rate `25%–35%`) | 6 | 30 | 105 | 350 |
| Rata-rata Nilai Order (AOV) `[ASUMSI]` | Rp 350.000 | Rp 500.000 | Rp 650.000 | Rp 800.000 |
| **Estimasi Revenue Cetak/Desain** | **Rp 2.100.000** | **Rp 15.000.000** | **Rp 68.250.000** | **Rp 280.000.000** |
| Retainer Desain (`Rp 1,2 jt/bln`) | 0 | 2 klien (`Rp 2,4 jt`) | 6 klien (`Rp 7,2 jt`) | 15 klien (`Rp 18 jt`) |
| **TOTAL OMZET KOTOR / BULAN** | **Rp 2.124.000** | **Rp 17.544.000** | **Rp 75.934.000** | **Rp 299.680.000** |
| *Biaya Infrastruktur Tetap Minimal (Estimasi)* | Vercel Pro `$20` (~Rp 320 rb) + domain (~Rp 20–30 rb/bln amortisasi) + Resend/Cloudinary/Upstash free–starter | ~Rp 500–800 rb/bln | ~Rp 1,5–2,5 jt/bln | Skala tim & mesin produksi |

**Insight Bisnis Utama:** Bahkan pada skenario *Growth* (60.000 total PV/bln), AdSense hanya menyumbang **< 1%** total omzet kotor, sementara **3 klien retainer desain** atau **2 paket Corporate Branding** sudah melampaui pendapatan AdSense bulanan. Prioritaskan **SEO konversi produk/layanan + repeat order stiker/kemasan**, dan gunakan AdSense sebagai pelengkap bersih di artikel edukasi.

---

## 7. Kalender Editorial 90 Hari (Prioritas Kualitas & E-E-A-T)

*(Fokus 2 artikel berkualitas tinggi per minggu = 24 artikel / 3 bulan: 7 rewrite placeholder + 5 ekspansi artikel tipis + 12 artikel cluster komersial/edukasi baru. Setiap artikel wajib: penulis manusia bernama, min. 1.000–1.500 kata, foto/diagram asli produksi Madina Solution, tabel spesifikasi, FAQ asli, tautan internal ke `/products` & `/services` relevan.)*

| Minggu | Konten | Tipe | Target Klaster |
|---|---|---|---|
| **Minggu 1–2** | `panduan-madina-1` (Bahan Banner Flexi China/Korea/Jerman) & `panduan-madina-5` (Stiker Vinyl vs Bontax vs Transparan) | Rewrite P0 | Banner & Stiker Label |
| **Minggu 3–4** | `panduan-madina-3` (Kartu Nama + Finishing) & `panduan-madina-6` (Signage Akrilik/ACP/Neon Box) | Rewrite P0 | Kartu Nama & Signage |
| **Minggu 5–6** | `panduan-madina-7` (Poster Event) & `panduan-madina-8` (Company Profile B2B) + `panduan-madina-4` (Arsitektur Kemasan UMKM) | Rewrite P0 | Poster, Compro, Kemasan |
| **Minggu 7–8** | Ekspansi `panduan-madina-2` (+ checklist PDF), `-9` (Undangan), `-10` (Digital vs Large Format), `-11` (Finishing), `-12` (+ template Brief) | Ekspansi P1 | Pra-Cetak & Workflow |
| **Minggu 9–12** | 8 artikel baru: Ukuran Kertas Seri A/B/F4, Cara Hitung Bleed & Margin Potong, Panduan Stiker Tahan Air untuk Frozen Food, Checklist Branding Kedai Kopi Lokal, Offset vs Digital Printing untuk 500–5.000 pcs, Studi Kasus Asli Klien (jika diizinkan), Panduan Spanduk Toko & Jarak Baca, Cara Pilih Kertas Brosur Art Paper vs Matte | Artikel Baru P1 | Top-to-Mid Funnel |

---

## 8. Prioritized Roadmap (7 Hari → 12 Bulan)

| Horizon | Fase & Tujuan | Prioritas | Estimasi Impact | Effort | Dependency | Acceptance Criteria | Status |
|---|---|---|---|---|---|---|---|
| **Hari 1–7** | **Stabilisasi & Keamanan P0**: `.vercelignore`, sinkronisasi kode prod v1.23.2 ke GitHub branch, rotasi seluruh secret di `src/.env`, perbaiki GitHub–Vercel team access, fix P0 auth/RBAC/payments | **P0** | Eliminasi risiko kebocoran & kehilangan fitur | Sedang | Akses pemilik ke mesin lokal v1.23.2, Vercel, Neon | Source prod tersinkron di Git; 0 `.env` di bundle Vercel; secret dirotasi; P0 fixes ter-merge | **PARTIAL (Kode P0 & `.vercelignore` siap di branch; sync/rotasi menunggu owner)** |
| **Hari 7–14** | **Infrastruktur Komersial**: Upgrade Vercel Hobby → Pro (`$20/bln`), beli & hubungkan custom domain, lengkapi env vars (Cloudinary, Resend, Upstash, Midtrans/Xendit, GA4, monitoring webhook), audit database `Madina Solution` (Neon) & jalankan `validate:db-schema` | **P0** | Compliance ToS Vercel, durable upload/email/rate-limit, domain resmi | Sedang | Persetujuan anggaran `$20/bln` + akun vendor | Build sukses, `validate:release` + `validate:seo` hijau, `/api/health` 200 JSON, `NEXT_PUBLIC_SITE_URL` aktif | **OPEN** |
| **Hari 15–30** | **Data Purity, DB Indexing & Bug P1**: Hapus testimoni template & rating seeded palsu; harmonisasi `/faq` vs `PAYMENT_PROVIDER=manual`/DP 50%; fix `order-number.ts` race, `payment-proof`, signed file download; migrasi index DB non-destruktif; perbaiki `<title>` homepage, kategori GBP (`gcid`), dan `noindex` sementara 7 artikel placeholder | **P0/P1** | Kepercayaan brand pulih, DB cepat, checkout aman | Tinggi | Sinkronisasi schema v1.23.2 selesai | 0 rating/testimoni palsu; 0 error index FK utama; GSC Domain Property aktif & sitemap mencakup `/services/*` | **OPEN** |
| **Hari 31–60** | **Konten Orisinal, CMP TCF v2.3 & Kesiapan AdSense**: Ganti foto Unsplash/AI produk inti dengan foto workshop asli; tulis ulang 7 placeholder + perluas 5 artikel; pasang Google Privacy & Messaging CMP (TCF v2.3); uji `/ads.txt`; tambah `validate:seo` ke `validate:release`; ajukan AdSense **hanya setelah** semua item `PASS` | **P1** | Kelayakan review AdSense & lonjakan trafik organik awal | Tinggi | Konten/foto asli dari pemilik + custom domain | Min. 15–20 artikel orisinal ≥ 1.000 kata berpenulis nyata; CMP aktif; `/ads.txt` HTTP 200; semua cek `PASS` | **OPEN** |
| **Hari 61–90** | **UI/UX, CRO & Local SEO**: Perbaiki paginasi `/products`, tampilan harga `Print Consultation`, reservasi CLS iklan, audit kontras WCAG 2.2 AA & keyboard test, optimasi halaman layanan bundle (UMKM Starter / Retainer), kampanye review asli Google Business Profile | **P1/P2** | Kenaikan CR WA/checkout & peringkat lokal Temanggung | Sedang | Data GA4/GSC 30 hari pertama | LCP ≤ 2.5s, INP ≤ 200ms, CLS ≤ 0.1 (CrUX/PSI); tracking event `generate_lead`, `begin_checkout`, `purchase` aktif | **OPEN** |
| **Bulan 4–6** | **Skala Konten & Retensi B2B**: Lanjut 2 artikel/minggu, kalkulator cetak interaktif di `/tools` (verifikasi & tautkan), program repeat order stiker/kemasan via email Resend & WhatsApp CRM, Merchant Listing JSON-LD lengkap (`shippingDetails`, `hasMerchantReturnPolicy`) | **P2** | Repeat revenue & link equity organik | Sedang–Tinggi | Kestabilan trafik & SOP produksi | Repeat order rate terukur; retainer klien desain aktif; 40+ artikel terindeks tanpa *Crawled - currently not indexed* masif | **OPEN** |
| **Bulan 7–12** | **Optimasi Berkelanjutan & Ekspansi**: A/B testing CTA paket bundling, upgrade `sanitizeRichHtml` ke `DOMPurify`/`sanitize-html`, pertimbangkan self-host font `next/font/local`, evaluasi ekspansi layanan B2B Jawa Tengah & studi kasus nyata berizin | **P3** | Pertumbuhan omzet berkelanjutan & efisiensi margin | Sedang | Data 6 bulan penuh | Review KPI kuartalan (CAC, AOV, Repeat Rate, Organik Non-Brand, CWV, RPM) | **OPEN** |

---

## 9. Database Index & FK Recommendations (TIDAK DIEKSEKUSI)

> **PERINGATAN:** JANGAN jalankan DDL apa pun ke database produksi `Madina Solution` sebelum sinkronisasi schema v1.23.2 dan backup/branching Neon selesai diverifikasi! Daftar berikut diidentifikasi dari pembacaan penuh `src/db/schema.ts` (709 baris di `dc59184`).

- **Unique Constraints yang hilang**:
  - `favorites`: unique `(userId, productId)` (partial `WHERE product_id IS NOT NULL`) dan `(userId, serviceId)` (partial `WHERE service_id IS NOT NULL`) — mencegah duplikat wishlist.
- **Foreign Keys yang hilang**:
  - `orders.couponId` → `coupons.id` (`ON DELETE SET NULL`)
  - `categories.parentId` → `categories.id` (`ON DELETE SET NULL`)
- **Indexes yang direkomendasikan (FK & query hotspots)**:
  - `products`: `(categoryId, isActive)`, `(isFeatured, isActive)`
  - `services`: `(categoryId, isActive)`, `(isFeatured, isActive)`
  - `orders`: `(userId, createdAt DESC)`, `(status, createdAt DESC)`, `(assignedDesigner)`, `(assignedProduction)`, `(couponId)`
  - `orderItems`: `(orderId)`, `(productId)`, `(serviceId)`
  - `orderStatusHistory`: `(orderId, createdAt DESC)`
  - `payments`: `(orderId)`, `(providerPaymentId)`, `(status)`
  - `reviews`: `(productId, isApproved, createdAt DESC)`, `(userId)`
  - `addresses`: `(userId)`
  - `designRevisions`: `(orderId)`, `(designerId)`
  - `notifications`: `(user_id, read_at, created_at DESC)`
  - `messages`: `(order_id, created_at)`, `(sender_id)`, `(receiver_id)`
  - `articles`: `(is_published, published_at DESC)`, `(category, is_published)`, `(author_id)`
  - `auditLogs`: `(created_at DESC)`, `(user_id)`, `(resource, resource_id)`
  - `media`: `(order_id)`, `(user_id, purpose)`, `(revision_id)`
- **Blueprint SQL Siap Tinjau (belum dieksekusi)**: Lihat **`docs/db/recommended-indexes-and-fks.sql`** (`CREATE INDEX CONCURRENTLY IF NOT EXISTS`, partial unique index `favorites`, query cek orphan/duplikat read-only, serta contoh FK `NOT VALID` + `VALIDATE CONSTRAINT`).
- **Perbaikan script migrasi**: Hapus `|| true` pada `package.json` script `"db:migrate": "(drizzle-kit migrate || true) && node scripts/ensure-db-schema.mjs"` agar kegagalan migrasi tidak tersembunyi diam-diam.

---

## 10. Engineering Release Report (Branch `arena/665b8927-madina-solution`)

### 10.1 File yang Dibuat / Diubah (39 file tracked + 3 file kode/konfig baru + laporan + blueprint SQL + 7 draf artikel; **0 migrasi DB dieksekusi; 0 dependensi baru**)
- **Keamanan Deployment & Env Hygiene**:
  - `.vercelignore` *(baru)* — mengecualikan `.env*` (kecuali `.env.example`), `.git`, `node_modules`, `.next`, `public/uploads`, `*.pem`, `*.key`, `service-account*.json`, `.firebase`, `dataconnect/.dataconnect`.
  - `.env.example` — diselaraskan ke `EMAIL_PROVIDER=resend` + menambah `UPSTASH_REDIS_REST_*`, `ERROR_MONITORING_WEBHOOK_URL`, `MIDTRANS_IS_PRODUCTION`, `XENDIT_WEBHOOK_VERIFICATION_TOKEN`, `NEXT_PUBLIC_GA_MEASUREMENT_ID`.
- **Auth, RBAC & Keamanan API**:
  - `src/lib/auth/firebase-server.ts` — mewajibkan `payload.email_verified === true`.
  - `src/app/api/admin/users/[id]/route.ts` — validasi UUID, cek role target terhadap caller (`canAssignRole`), blokir self-demotion & self-deactivation.
  - `src/app/api/admin/settings/route.ts` — validasi URL (`https/http/` atau relative `/`) pada `site_url`/`site_logo`/`site_icon`/`seo_og_image`/`hero_image` serta format `adsense_client` (`ca-pub-...`) dan `adsense_publisher_id`.
  - `src/app/api/auth/login/route.ts`, `src/app/api/contact/route.ts`, `src/app/api/newsletter/route.ts` — parsing IP pertama dari `x-forwarded-for`.
  - `src/app/api/auth/forgot-password/route.ts` — mengganti fallback `http://localhost:3000` dengan `getSiteUrl()`.
  - `src/app/api/search/route.ts` — menambah `RATE_LIMITS.search` dan membatasi panjang query max 100 karakter.
  - `src/app/api/media/upload/route.ts` — rate limiting `RATE_LIMITS.upload`, memaksa `visibility="private"` untuk `PRIVATE_ONLY_PURPOSES`, cek ownership order pada upload `revisionId` tanpa `orderId`.
  - `src/lib/sanitize-rich-html.ts` — decoding HTML entity + stripping karakter kontrol sebelum allowlist protokol URL, loop fixed-point penghapusan tag berbahaya incl. `<style>`.
  - `src/proxy.ts` — memperluas CSP untuk AdSense/Google Privacy & Messaging/GA4 & menambah `X-Robots-Tag: noindex, nofollow, noarchive` untuk `/api/*`.
- **Pembayaran, Checkout & Order Integrity**:
  - `src/lib/order-number.ts` — mengganti `COUNT(*)` race dengan format collision-resistant `MS-YYYY-XXXXXXXX` (`crypto.randomBytes(4)`).
  - `src/lib/validations/checkout.ts` — mengizinkan `pickup` tanpa wajib `address`, membatasi `quantity` (`1..100000`) dan `items` (`1..50`).
  - `src/app/api/cart/validate/route.ts` — mendukung `serviceId` selain `productId`, membatasi `quantity` (`1..100000`) dan `items` (`1..50`).
  - `src/lib/payment/midtrans-provider.ts` — pemisahan `snapBase` (`app.*`) vs `apiBase` (`api.*`) berbasis `MIDTRANS_IS_PRODUCTION`.
  - `src/lib/payment/xendit-provider.ts` — verifikasi `x-callback-token` dengan `XENDIT_WEBHOOK_VERIFICATION_TOKEN` + `crypto.timingSafeEqual`.
  - `src/lib/payment/service.ts` — menangani `PAYMENT_PROVIDER=manual` (`ManualPaymentModeError`) dan atomic conditional status update di `confirmManual()` untuk mencegah double-confirmation/duplikasi ledger.
  - `src/app/api/orders/[id]/payment/route.ts` — validasi UUID `orderId` + mengembalikan HTTP 400 (bukan 500) saat mode manual aktif.
  - `src/app/api/orders/[id]/payment-proof/route.ts` — validasi UUID `orderId`, rate limit `RATE_LIMITS.upload`, validasi URL (`https://` atau `/uploads/`), memilih payment manual terbaru (`desc(payments.createdAt)`).
  - `src/app/api/payments/webhook/route.ts` — menambah `RATE_LIMITS.webhook`.
  - `src/app/api/orders/route.ts` — rate limit `10/menit/IP`, wajib login untuk `designFiles`, validasi penuh kupon (`startDate`, `endDate`, `minPurchase`, `usageLimit`), increment kupon atomik di dalam `db.transaction`, audit email dari sesi bila login.
- **SEO, Structured Data, Keaslian Data, UI/CLS & Aksesibilitas**:
  - `src/lib/seo.ts` — prioritas `NEXT_PUBLIC_SITE_URL` → `VERCEL_PROJECT_PRODUCTION_URL` → `DEFAULT_SITE_URL` (mencegah preview `VERCEL_URL` menjadi canonical).
  - `src/lib/constants.ts` — menyelaraskan `BRAND.website` ke `madinasolution.vercel.app` (menggantikan legacy `madinasolution.web.app`).
  - `src/app/sitemap.ts` — menyertakan rute aktif `/services/[slug]`.
  - `src/components/seo/json-ld.tsx` — normalisasi telepon E.164 (`08...` → `+628...`), hapus `sameAs: []` kosong, tambah `ServiceSchema`, perbaiki `ArticleSchema` (`Organization` saat tanpa penulis manusia + `publisher.logo`), parameter `inLanguage`.
  - `src/components/ads/adsense.tsx` — reservasi container `min-h-[112px]` untuk menekan CLS.
  - `src/components/home/services.tsx`, `src/components/home/testimonials.tsx`, `src/app/(public)/about/page.tsx` — menghapus jargon developer (`database`, `dashboard`) dari copy publik.
  - `src/app/(public)/blog/[slug]/page.tsx` — perbaiki bug `midpoint` (split berbasis batas `</p>`), hapus nested `<main>`, pass `authorIsOrganization` & `publisherLogo`.
  - `src/app/(public)/page.tsx`, `src/app/(public)/blog/page.tsx`, `src/app/(public)/portfolio/[slug]/page.tsx` — hapus nested `<main>`.
  - `src/app/(public)/products/[slug]/page.tsx` — ganti hardcoded `madinasolution.web.app` dengan `getSiteUrl()`, tambah `isActive: true` di `generateMetadata`, hitung live rating `relatedProducts` dari tabel `reviews`, hapus nested `<main>`.
  - `src/app/(public)/products/[slug]/related-products.tsx` — sembunyikan bintang rating jika `reviewCount === 0`.
  - `src/app/(public)/services/[slug]/page.tsx` — tambah `isActive: true` di `generateMetadata`, gunakan `ServiceSchema`.
  - `scripts/validate-seo.mjs` — menerima `icon.png` / `icon.svg` dan `apple-icon.png` / `apple-icon.svg`.
  - `scripts/validate-release.mjs` — menyertakan `validate:seo` di dalam pipeline release check.
- **Draf Konten Rewrite P0 *(7/7 lengkap — belum dipublikasikan ke DB; wajib review foto & penulis asli)***:
  - `content-drafts/panduan-madina-1-bahan-banner.md`
  - `content-drafts/panduan-madina-3-kartu-nama.md`
  - `content-drafts/panduan-madina-4-kemasan-umkm.md`
  - `content-drafts/panduan-madina-5-stiker-produk.md`
  - `content-drafts/panduan-madina-6-signage-bisnis.md`
  - `content-drafts/panduan-madina-7-poster-event.md`
  - `content-drafts/panduan-madina-8-company-profile.md`
- **Hardening View Beacon & SVG Upload**:
  - `src/app/api/blog/[slug]/view/route.ts` *(baru)* & `src/components/blog/article-view-beacon.tsx` *(baru)* — memindahkan hitungan `viewCount` keluar dari ISR render dengan filter bot & rate limit (routes total kini **142**).
  - `src/app/api/media/upload/route.ts` — membatasi upload `image/svg+xml` hanya untuk role admin/konten (`settings.update` / `media.upload`).
- **Blueprint SQL Non-Destruktif *(belum dieksekusi)***:
  - `docs/db/recommended-indexes-and-fks.sql` *(baru)* — `CREATE INDEX CONCURRENTLY IF NOT EXISTS`, partial unique index `favorites`, query cek duplikat/orphan read-only, dan contoh FK opsional.

### 10.2 Hasil Validasi & Build (Diverifikasi Pasca-Edit)
| Check / Script | Hasil | Catatan |
|---|---|---|
| `npm ci --no-audit --no-fund` | **PASS** | 617 packages terpasang (peringatan deprecated `@esbuild-kit/*`, `eslint@9.39.4`) |
| `npm run typecheck` | **PASS** (exit 0) | 0 error TypeScript |
| `npm run lint` | **PASS** (exit 0) | 0 error ESLint |
| `npm run validate:navigation` | **PASS** | 142 routes, 57 literal links |
| `npm run validate:integrity` | **PASS** | 0 marker placeholder/dead-route/security |
| `npm run validate:seo` | **PASS** *(sebelumnya FAIL)* | Diperbaiki agar menerima icon PNG (`src/app/icon.png`, `apple-icon.png`) |
| `npm run validate:structured-data` | **PASS** | Kontrak Product JSON-LD terjaga |
| `npm run validate:security-scale` | **PASS** | Limiter, CSP, observability, revalidation |
| `npm run validate:media` | **PASS** | Kontrak uploader & carousel |
| `npm run validate:social-auth` | **PASS** | Kontrak Firebase auth bridge |
| `npm run validate:access` | **PASS** | RBAC terpusat |
| `npm run validate:persistence` | **PASS** | Kontrak upload/update/delete |
| `npm run validate:ui` | **PASS** (10/10) | Shell, branding, admin proxy |
| `npm run validate:commerce` | **PASS** (12/12) | Services, checkout, deliverable ownership |
| `npm run validate:i18n` | **PASS** | `next-intl` contracts |
| `npm run validate:customer-context` | **PASS** | Role scope & finance context |
| `npm run validate:runtime` | **PASS** | Runtime & icon contracts |
| `npm run validate:db-schema` | **NOT VERIFIED** (exit 1) | `DATABASE_URL` tidak tersedia di sandbox |
| `npm run build` | **NOT VERIFIED** (exit 1) | Sandbox memblokir outbound ke `fonts.googleapis.com` (`next/font/google` `Inter`). Bukan disebabkan error kode TypeScript/React |
| `npm run validate:release` | **NOT VERIFIED** | Bergantung pada `validate:db-schema` dan `build` (`validate:seo` kini sudah dimasukkan ke `scripts/validate-release.mjs`) |
| Live HTTP `/ads.txt` & `/api/health` | **NOT VERIFIED** | HTML `fetch_page` tidak mendukung validasi response non-HTML/status mentah |
| Live Neon DB, GSC, GA4, GBP, AdSense, CWV | **NOT VERIFIED** | Konektor/kredensial tidak tersedia di sandbox |

### 10.3 Status Deployment & Rollback Plan
- **Deployment Status:** **BELUM DI-DEPLOY KE PRODUKSI.** Seluruh perubahan hanya berada di branch `arena/665b8927-madina-solution` (belum di-push ke `main`).
- **Rollback Plan:**
  - Kode di branch: `git checkout main` atau `git revert <commit-sha>`. Tidak ada perubahan skema database maupun dependensi sehingga rollback 100% aman dan instan.
  - **PENTING:** Jangan merge/deploy branch ini ke produksi sebelum kode v1.23.2 dari deployment CLI aktif direkonsiliasi terlebih dahulu, agar fitur live (`/tools`, `/editorial-policy`, `/feed.xml`, 2 cron jobs, rute PayPal/shipping/quote) tidak hilang!

---

## 11. Checklist Tindakan Wajib Pemilik (Owner Action Plan)

1. **[HARI INI — P0]** Cari salinan source lokal yang terakhir dipakai untuk Vercel CLI deploy `dpl_HnfRZk11qPgks7EzhML3JeG13BB9` (versi ~v1.23.2). Buat branch rekonsiliasi di `Madina-Solution/madina-solution`, gabungkan perubahan v1.23.2 + cherry-pick patch P0/P1 dari branch `arena/665b8927-madina-solution`.
2. **[HARI INI — P0]** **Rotasi semua secret** yang pernah berada di `src/.env` lokal (khususnya `DATABASE_URL` password di Neon, `SESSION_SECRET`, API keys Cloudinary/Resend/Midtrans/Xendit/Firebase). Review juga batas pemakaian AI Gateway key `uev_qQ9jl99iTdlcAiVd8r4DxRdR` (`Agen Arena`, unlimited).
3. **[MINGGU 1 — P0]** Perbaiki integrasi GitHub ↔ Vercel team access (penyebab 2 deploy Git `BLOCKED` `TEAM_ACCESS_REQUIRED`) agar semua rilis berikutnya berasal dari Git commit ter-review, bukan CLI manual.
4. **[MINGGU 1 — P0]** Upgrade tim Vercel dari **`hobby` → `pro` (`$20/bulan`)** sebelum menerima transaksi/iklan komersial penuh.
5. **[MINGGU 1–2 — P0]** Beli dan hubungkan **custom domain** (mis. `madinasolution.id` / `.co.id`), lalu daftarkan `NEXT_PUBLIC_SITE_URL`, Cloudinary, Resend, Upstash Redis, Midtrans (`MIDTRANS_IS_PRODUCTION`) atau Xendit (`XENDIT_WEBHOOK_VERIFICATION_TOKEN`), Firebase, `ERROR_MONITORING_WEBHOOK_URL`, dan GA4 di Vercel Environment Variables.
6. **[MINGGU 2 — P1]** Verifikasi **Neon database `Madina Solution`** (`broad-pine-28910752`, branch `production`, **bukan `neondb`**), jalankan `npm run validate:db-schema`, bersihkan testimoni template & rating seeded palsu, perbaiki typo `"Undangan Custome"`, dan ubah `seo_title` homepage di Admin Settings.
7. **[MINGGU 2–4 — P1]** Perbaiki kategori **Google Business Profile** (ubah dari `clothing_store` ke percetakan/desain grafis), seragamkan NAP/email, verifikasi **Google Search Console** Domain Property, serta periksa status `/ads.txt` dan `/api/health` via `curl -i`.
8. **[MINGGU 4–8 — P1]** Siapkan foto asli workshop/produk, tulis ulang 7 artikel placeholder (`panduan-madina-1,3,4,5,6,7,8`), aktifkan **Google Privacy & Messaging CMP (TCF v2.3)**, dan pastikan **seluruh item Section 4 berstatus `PASS`** sebelum mengajukan AdSense.
9. **[VERIFIKASI OPSIONAL]** Pastikan Project ID di `.firebaserc` (`madinasollution`) memang sesuai dengan Firebase Console Anda.
