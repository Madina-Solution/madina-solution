# Panduan Rekonsiliasi v1.23.2 & Cherry-Pick Patch Aman

**Tanggal:** 16 Desember 2026  
**Target Produksi:** `https://madinasolution.vercel.app` (Vercel project `madinasolution`, team `Madina Solution`, `prj_IbliARa8Ww4gyBIXru6mqQetNbmS`)  
**Produksi Aktif Saat Ini:** `dpl_HnfRZk11qPgks7EzhML3JeG13BB9` (CLI deploy, ~v1.23.2, dibuat 6 Oktober 2026)  
**Basis GitHub `main` Saat Ini:** `dc591842a951840a13ece2cc14286a8defffdefb` (23 September 2026)  
**Branch Patch Ini:** `arena/665b8927-madina-solution`

> **PENTING:** Jangan merge atau deploy `main` / branch `arena/665b8927-madina-solution` langsung ke produksi sebelum source v1.23.2 direkonsiliasi ke GitHub! Melakukan deploy dari basis `dc59184` akan menghapus fitur produksi aktif (`/tools`, `/editorial-policy`, `/feed.xml`, 2 cron jobs `/api/cron/inventory-reservations` & `/api/cron/outbox-retry`, serta rute PayPal/shipping/quote).

---

## Langkah 1 — Rotasi Secret & Bersihkan `.env` Lokal *(P0 — Sebelum Commit Apa Pun)*

Deployment CLI aktif (`dpl_HnfRZk11qPgks7EzhML3JeG13BB9`) diketahui mengandung file **`src/.env`** (UID `8d84314f06b543ebea23bba55582964e907fd15b`).

1. **Rotasi** kredensial berikut bila pernah tersimpan di `src/.env` atau `.env*` lokal:
   - Password koneksi Neon **`DATABASE_URL`** (pastikan mengarah ke database **`Madina Solution`**, bukan `neondb`).
   - **`SESSION_SECRET`** (generate random 32+ bytes baru; seluruh sesi login lama akan logout otomatis).
   - API keys & webhook token: `CLOUDINARY_API_SECRET`, `RESEND_API_KEY`, `MIDTRANS_SERVER_KEY`, `XENDIT_SECRET_KEY`, `XENDIT_WEBHOOK_VERIFICATION_TOKEN`, `FIREBASE_PRIVATE_KEY`, `UPSTASH_REDIS_REST_TOKEN`.
   - Tetapkan batas spend / evaluasi ulang Vercel AI Gateway key `uev_qQ9jl99iTdlcAiVd8r4DxRdR` (`Agen Arena`, saat ini tanpa limit).
2. Hapus `src/.env` dari folder source lokal atau pindahkan ke `.env.local` (pastikan `.gitignore` **dan** `.vercelignore` selalu aktif).
3. Update nilai secret baru **hanya** di Vercel Project Settings → Environment Variables.

---

## Langkah 2 — Perbaiki Akses GitHub ↔ Vercel & Paket Hosting *(P0)*

Dua deployment Git sebelumnya gagal dengan `BLOCKED` (`TEAM_ACCESS_REQUIRED`) karena author email commit `mwc.nukedu.online@gmail.comm` (typo `.comm`) tidak memiliki akses tim di Vercel.

1. Pastikan email Git lokal cocok dengan akun Vercel/GitHub yang menjadi member tim `Madina Solution` (saat ini pemilik Vercel: `perc.madina@gmail.com`).
2. Upgrade tim Vercel **`hobby` → `pro` (`$20/bln`)** sebelum menjalankan transaksi & iklan komersial penuh (Vercel ToS Section 4 melarang penggunaan komersial di paket Hobby).

---

## Langkah 3 — Dorong Source Produksi (~v1.23.2) ke Branch Rekonsiliasi GitHub

Di mesin lokal yang menyimpan source terakhir dipakai untuk `vercel --prod` (6 Okt 2026):

```bash
# 1. Pastikan TIDAK ada file .env yang ikut ter-stage
git status
ls -la .env* src/.env* 2>/dev/null || true

# 2. Buat branch rekonsiliasi baru dari main, lalu masukkan perubahan v1.23.2
git checkout -b reconcile/prod-v1.23.2

# 3. Pastikan .vercelignore terpasang lebih dulu
# (Ambil langsung dari commit di branch arena/665b8927-madina-solution)

# 4. Periksa diff sebelum commit (pastikan 0 secret/API key!)
git add -A
git diff --cached --stat
git commit -m "chore: reconcile live production v1.23.2 source (exclude env files)"
git push origin reconcile/prod-v1.23.2
```

---

## Langkah 4 — Cherry-Pick / Terapkan Patch P0 & P1 dari Branch Ini

Setelah branch `reconcile/prod-v1.23.2` ada di GitHub, terapkan commit patch dari `arena/665b8927-madina-solution` menggunakan `git cherry-pick <COMMIT_SHA>` (atau diff per file):

### A. Aman Diterapkan Langsung *(Low Conflict Risk)*
- `.vercelignore` — blokir upload `.env*` di deploy CLI masa depan.
- `.env.example` — template environment yang selaras dengan `resend` + Upstash + Midtrans/Xendit.
- `src/lib/auth/firebase-server.ts` — wajibkan `email_verified === true` *(P0)*.
- `src/app/api/admin/users/[id]/route.ts` — validasi UUID + `canAssignRole` target + blokir self-demotion/deactivation *(P0)*.
- `src/lib/payment/midtrans-provider.ts` — pemisahan `snapBase` vs `apiBase` + `MIDTRANS_IS_PRODUCTION`.
- `src/lib/payment/xendit-provider.ts` — `XENDIT_WEBHOOK_VERIFICATION_TOKEN` + `crypto.timingSafeEqual`.
- `src/lib/order-number.ts` — `MS-YYYY-XXXXXXXX` bebas `COUNT(*)` race.
- `src/lib/sanitize-rich-html.ts` — hardening entity decode & fixed-point tag stripping.
- `src/app/api/auth/login/route.ts`, `src/app/api/auth/forgot-password/route.ts`, `src/app/api/contact/route.ts`, `src/app/api/newsletter/route.ts`, `src/app/api/search/route.ts` — IP parsing & rate limit.
- `src/app/api/blog/[slug]/view/route.ts` & `src/components/blog/article-view-beacon.tsx` — view beacon non-bot.
- `src/components/ads/adsense.tsx` — reservasi `min-h-[112px]` CLS.
- `src/components/home/services.tsx`, `src/components/home/testimonials.tsx`, `src/app/(public)/about/page.tsx` — bersihkan jargon `database`/`dashboard`.
- `src/app/(public)/page.tsx`, `blog/page.tsx`, `portfolio/[slug]/page.tsx`, `products/[slug]/related-products.tsx` — hapus nested `<main>` & sembunyikan bintang rating kosong.
- `scripts/validate-seo.mjs` — terima `icon.png` / `apple-icon.png`.
- `docs/db/recommended-indexes-and-fks.sql` — blueprint SQL *(jangan dieksekusi sebelum cek duplikat/orphan)*.
- `content-drafts/panduan-madina-{1,3,4,5,6,7,8}-*.md` — 7 draf rewrite artikel *(review foto & penulis asli dulu)*.

### B. Wajib Review 3-Way Merge *(Mungkin Sudah Berubah di v1.23.2!)*
Periksa setiap perubahan v1.23.2 di file berikut agar fitur baru (PayPal, shipping, quote, `/tools`, `/editorial-policy`, `/feed.xml`, cron jobs) **tidak tertimpa**:
- `src/app/sitemap.ts` — pastikan tetap menyertakan `/services/[slug]`, `/tools`, dan `/editorial-policy`.
- `src/proxy.ts` — pastikan allowlist CSP AdSense/CMP tetap ada **dan** tidak memblokir host baru (mis. PayPal jika dipakai).
- `src/lib/seo.ts` & `src/components/seo/json-ld.tsx` — pastikan `NEXT_PUBLIC_SITE_URL` / `VERCEL_PROJECT_PRODUCTION_URL` & E.164 phone tetap dipakai.
- `src/lib/payment/service.ts` & `src/app/api/orders/[id]/payment/route.ts` — pertahankan `ManualPaymentModeError` & atomic update `confirmManual()` tanpa menghapus PayPal/shipping logic v1.23.2.
- `src/app/api/orders/route.ts`, `src/app/api/orders/[id]/payment-proof/route.ts`, `src/app/api/cart/validate/route.ts`, `src/lib/validations/checkout.ts` — pertahankan kupon atomik, `designFiles` auth, batas kuantitas, dan pickup tanpa wajib alamat tanpa merusak kalkulasi ongkir/quote baru.
- `src/app/api/media/upload/route.ts` — pertahankan rate limit, forced-private, revision ownership, & pembatasan SVG admin.
- `src/app/api/admin/settings/route.ts` — pertahankan validasi URL/AdSense ID **plus** key settings baru dari v1.23.2 (jika ada).
- `src/app/(public)/blog/[slug]/page.tsx`, `src/app/(public)/products/[slug]/page.tsx`, `src/app/(public)/services/[slug]/page.tsx` — pastikan fitur v1.23.2 tetap utuh.
- `src/lib/constants.ts` — sesuaikan `BRAND.website` ke custom domain setelah aktif.
- `scripts/validate-release.mjs` — pastikan `validate:seo` tetap ada di daftar check.

---

## Langkah 5 — Gate Validasi Wajib Sebelum Deploy Produksi

Jalankan **seluruh** perintah ini di branch rekonsiliasi (dengan env Neon database **`Madina Solution`**, bukan `neondb`):

```bash
npm ci
npm run validate:db-schema
npm run validate:release   # mencakup seluruh validator + validate:seo + typecheck + lint + build
```

Setelah deploy ke **Preview** terlebih dahulu, uji manual:
1. `curl -i https://<preview-or-prod>/api/health` → HTTP `200` JSON sehat.
2. `curl -i https://<preview-or-prod>/ads.txt` → cek HTTP `200` `text/plain` (setelah `NEXT_PUBLIC_ADSENSE_PUBLISHER_ID` diisi).
3. Verifikasi `/tools`, `/editorial-policy`, `/feed.xml`, `/services/logo-design`, `/products/undangan-custom`, `/blog`, dan `/sitemap.xml` (memuat `/services/*`).
4. Verifikasi cron jobs tetap terdaftar di Vercel & tidak ada `.env` di *Deployment Source Files*.
5. Pastikan login sosial Firebase dengan email tak terverifikasi ditolak, checkout `pickup` berhasil tanpa alamat, dan kupon kadaluarsa ditolak.

---

## Langkah 6 — Rencana Rollback Produksi

Jika terjadi kendala setelah rilis baru, gunakan *Instant Rollback* di Vercel ke kandidat rollback yang saat ini aktif:
- Kandidat utama: **`dpl_HnfRZk11qPgks7EzhML3JeG13BB9`** (`READY`, `PROMOTED`, 6 Okt 2026) — *catatan: setelah rotasi secret, pastikan env baru kompatibel.*
- Kandidat cadangan: **`dpl_8Wgu2KnDihyqUaWwjv98EruW2esj`** (`READY`, `PROMOTED`).
