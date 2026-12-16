# Checklist Pembaruan Halaman Legal & Kepatuhan AdSense/CMP

**Tanggal:** 16 Desember 2026  
**Tujuan:** Menyelaraskan `/privacy`, `/cookies`, `/editorial-policy`, dan `/faq` dengan kondisi teknis aktual, kebijakan **Google AdSense**, **Google Privacy & Messaging CMP**, dan **IAB TCF v2.3 (wajib sejak 1 Maret 2026 untuk traffic EEA/UK/CH)**.

> **Catatan:** Jangan menambahkan teks klaim kepatuhan CMP/AdSense ke halaman publik *sebelum* integrasi CMP & AdSense benar-benar diaktifkan.

---

## 1. `/privacy` (Kebijakan Privasi)
Hal yang perlu diperbarui/ditambahkan saat GA4, AdSense, dan CMP diaktifkan:
- [ ] Perbarui tanggal *"Terakhir diperbarui"* (saat ini masih `Agustus 2026`).
- [ ] Sebutkan **vendor pihak ketiga yang benar-benar aktif** (contoh bila diaktifkan: Google AdSense, Google Analytics 4, Resend email transaksional, Cloudinary penyimpanan media, Firebase Auth, Midtrans/Xendit).
- [ ] Jelaskan penggunaan **cookie periklanan Google** (termasuk cookie untuk menyajikan iklan berdasarkan kunjungan sebelumnya ke situs ini atau situs lain).
- [ ] Sertakan tautan opt-out resmi pengguna untuk iklan yang dipersonalisasi (Google Ads Settings / `adssettings.google.com`) serta tautan mekanisme pengelolaan persetujuan (CMP).
- [ ] Jelaskan kebijakan retensi & penghapusan data pelanggan (akun, file desain pesanan, alamat, bukti transfer) serta jalur permintaan penghapusan data via email resmi yang konsisten.
- [ ] Konsultasikan kesesuaian dengan regulasi **UU Pelindungan Data Pribadi (UU PDP) Indonesia** bila skala transaksi terus meningkat.

## 2. `/cookies` (Kebijakan Cookie)
- [ ] Pisahkan kategori cookie secara akurat: **Esensial/Fungsional** (sesi login, bahasa `next-intl`, keranjang), **Analitik** (GA4 — hanya aktif bila dipakai & disetujui sesuai wilayah), dan **Periklanan** (Google AdSense / DoubleClick — dikelola melalui CMP tersertifikasi).
- [ ] Sediakan tombol/tautan **"Kelola Preferensi Cookie"** yang membuka ulang dialog CMP tersertifikasi (dan mencabut persetujuan secara nyata jika pengguna menolak).
- [ ] Catatan teknis penting: banner biner `src/components/consent/cookie-consent.tsx` **bukan** Google-certified CMP / TCF v2.3. Aktifkan **Google Privacy & Messaging** di dashboard AdSense untuk EEA/UK/CH setelah domain kustom aktif.

## 3. `/editorial-policy` (Kebijakan Editorial)
Saat ini `/editorial-policy` menyatakan *"Tidak membuat bukti palsu"*, namun audit halaman live menemukan **kontradiksi**. Sebelum review AdSense:
- [ ] Pastikan **0 testimoni template** dan **0 rating seeded palsu** tampil di halaman publik.
- [ ] Pastikan setiap artikel yang diterbitkan mencantumkan **nama penulis manusia atau atribusi organisasi yang jujur**, tanggal terbit & tanggal pembaruan yang akurat.
- [ ] Beri label yang konsisten pada proyek non-klien (*"Studi Konsep / Eksplorasi Internal Madina Solution"* — jangan campur dengan nama klien fiktif di kartu terkait).
- [ ] Jelaskan kebijakan penggunaan gambar/ilustrasi (foto asli workshop vs ilustrasi grafis/AI bila suatu saat dipakai untuk visual konseptual).

## 4. `/faq` (Pertanyaan Umum)
Saat ini `/faq` live menyebut: *Transfer Bank (BCA, Mandiri, BRI)*, *E-Wallet (OVO, GoPay, Dana)*, *opsi DP 50%*, dan *ekspedisi JNE/J&T/SiCepat/AnterAja*.
- [ ] **Verifikasi kenyataan operasional vs checkout aktual**:
  - Apakah e-wallet (OVO/GoPay/Dana) sudah aktif melalui payment gateway di checkout, atau hanya via transfer/manual?
  - Apakah fitur **DP 50%** sudah didukung di alur order/admin produksi, atau hanya lewat kesepakatan WhatsApp manual?
  - Apakah pilihan kurir & ongkir otomatis sudah sesuai dengan metode pengiriman aktif di database `Madina Solution`?
- [ ] Sesuaikan teks `/faq` agar **100% jujur dan cocok dengan alur checkout nyata** — hindari menjanjikan metode pembayaran yang belum aktif saat pelanggan mencoba checkout.
