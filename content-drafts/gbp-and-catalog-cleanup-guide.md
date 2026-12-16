# Panduan Pembersihan Google Business Profile, NAP & Katalog Live

**Tanggal:** 16 Desember 2026  
**Berdasarkan Temuan Audit Live:** `https://madinasolution.vercel.app`

---

## 1. Perbaikan Google Business Profile (GBP) & Local SEO
1. **Perbaiki Kategori Utama [PRIORITAS P0]**  
   Metadata tile Google Maps di `/contact` terdeteksi mengandung **`gcid:clothing_store`**. Masuk ke Google Business Profile Manager dan ubah menjadi kategori yang sesuai bisnis aktual:
   - Kategori primer: *Commercial Printer* / *Percetakan* atau *Print Shop*
   - Kategori sekunder (opsional sesuai layanan nyata): *Graphic Designer* / *Sign Shop* / *Invitation Printing Service*
2. **Standarisasi NAP (Name, Address, Phone, Email)**  
   Gunakan **satu penulisan identik** di GBP, footer website, `/contact`, media sosial, dan direktori bisnis:
   - Nama: `Madina Solution`
   - Alamat: sesuai lokasi resmi workshop Kedu, Temanggung, Jawa Tengah
   - Telepon/WA: format konsisten `+62 813-9300-5035`
   - Email: seragamkan huruf kecil (`perc.madina@gmail.com`) — saat ini sebagian halaman menampilkan `Perc.madina@gmail.com`.
3. **Verifikasi Jam Operasional Resmi**  
   Tambahkan jam operasional asli di GBP dan baru setelah terverifikasi tambahkan `openingHoursSpecification` pada `OrganizationSchema` (jangan mengarang jam buka).
4. **Foto Asli Workshop & Ulasan Pelanggan Nyata**  
   Unggah foto asli tampak depan workshop, mesin cetak, sampel stiker/banner/kartu nama, dan kumpulkan ulasan Google **hanya dari pelanggan nyata** tanpa insentif menyesatkan.

---

## 2. Pembersihan Katalog Produk (81 Produk) & Layanan (16 Layanan)
1. **Perbaiki Typo & Judul SEO**
   - Produk `undangan-custom`: perbaiki `<title>` / nama dari **`"Undangan Custome"`** → **`"Undangan Custom"`**.
   - Beranda (Admin Settings → `seo_title`): ubah dari `"Creative Business Platform"` menjadi mis. **`"Madina Solution — Percetakan, Desain Grafis & Branding Temanggung"`**.
   - Harga `Print Consultation`: saat ini tampil `Rp 0` mentah; tampilkan sebagai *"Gratis / Konsultasi Awal"* agar tidak terkesan data harga rusak.
2. **Lengkapi Deskripsi Produk yang Masih Kosong**
   - Saat ini beberapa produk (contoh: `/products/undangan-custom`) menampilkan *"Deskripsi produk belum tersedia."*
   - Prioritaskan 10–15 produk terlaris terlebih dahulu: tulis spesifikasi bahan, ukuran, min. order, estimasi hari kerja asli, opsi finishing, dan panduan kirim file.
3. **Ganti Foto Stok Unsplash Berulang & Duplikat AI**
   - Audit live menunjukkan mayoritas dari 81 produk dan seluruh 16 layanan menggunakan ulang foto stok Unsplash yang sama di kategori berbeda, serta `undangan-custom` menampilkan 2 file AI `ChatGPTImage7Sep2026*.png` yang diduplikasi jadi 4 thumbnail.
   - Ganti bertahap dengan **foto asli workshop** (format WebP/AVIF, rasio konsisten, alt text deskriptif).
   - Evaluasi apakah 70+ slug bernomor (`*-02..10`) benar-benar produk unik atau varian dari 1 produk — konsolidasi produk duplikat untuk mencegah *keyword cannibalization* dan *thin catalog pages*.
4. **Bersihkan Data Palsu / Template di Database `Madina Solution` (BUKAN `neondb`)**
   - Hapus/nonaktifkan testimoni template berulang hasil `seed-rich.ts`.
   - Reset atau hitung ulang kolom `products.rating` / `products.review_count` hanya dari ulasan `reviews` dengan `is_approved = true` *(di kode branch `b83f79c`, kartu produk terkait sudah membaca rating live dari `reviews` sehingga tidak lagi menampilkan angka seeded palsu!)*.
   - Audit 12 item `portfolio` `project-showcase-1..12`: pastikan label *"Studi konsep Madina Solution"* konsisten dan **hapus nama klien fiktif** (`Batik Arunika`, `CV Maju Bersama`, `Batik Kedu`) jika memang bukan klien nyata berizin.
5. **Tandai `noIndex: true` Sementara pada 7 Placeholder Sebelum Rewrite Dipublikasikan**
   - Sambil menunggu review & foto asli untuk `content-drafts/panduan-madina-{1,3,4,5,6,7,8}-*.md`, jangan biarkan placeholder ~20 kata terindeks oleh Googlebot / ditinjau AdSense.
   - Periksa juga kategori artikel pillar `panduan-branding-umkm-identitas-merek-profesional` (pindahkan dari `Printing` ke `Branding`).
