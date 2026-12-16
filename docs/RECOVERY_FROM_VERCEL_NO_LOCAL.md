# Panduan Pemulihan Source Code v1.23.2 dari Vercel (Saat Project Lokal Terhapus)

**Tanggal:** 16 Desember 2026  
**Situasi:** Folder project lokal v1.23.2 sudah terhapus, dan repo GitHub `origin/main` masih tertinggal di commit `dc59184` (`23 Sep 2026`).

> **KABAR BAIK:** Source code **v1.23.2** (tertanggal `6 Okt 2026`) **MASIH TERSIMPAN UTUH** di dalam deployment CLI Vercel **`dpl_HnfRZk11qPgks7EzhML3JeG13BB9`** (`team_Im3INeF9dvqVSsHOFPyK2wX5`) pada folder `src/` — lengkap dengan `CHANGELOG.md`, `RELEASE_AUDIT_2026-10-06_1.23.2_EDITORIAL_DB_LINT.md`, dan seluruh source file aplikasi.

---

## ⚠️ Aturan Keselamatan Utama (WAJIB)
1. **JANGAN menghapus, me-redeploy, atau menimpa deployment `dpl_HnfRZk11qPgks7EzhML3JeG13BB9`** (maupun cadangan **`dpl_8Wgu2KnDihyqUaWwjv98EruW2esj`**) sebelum seluruh source code berhasil dipulihkan **dan** ter-push ke GitHub. Saat ini keduanya adalah **satu-satunya salinan v1.23.2** yang tersisa.
2. **JANGAN mengunduh atau meng-commit `src/.env` ke GitHub!** Repo `Madina-Solution/madina-solution` bersifat **publik**. Script pemulihan di repo ini (`scripts/recover-vercel-deployment.mjs`) **otomatis melewati** `.env`, `.env.*` (kecuali `.env.example`), key/cert, dan credential JSON.
3. **Gunakan token Vercel sementara** dan **langsung hapus/revoke** token tersebut begitu proses pemulihan selesai.

---

## Mengapa Tidak Bisa Diunduh Langsung dari Agen?
Di sesi ini, konektor Vercel menyediakan daftar struktur file (`list_deployment_files`), namun **tidak menyediakan tool baca isi file** (`get_deployment_file_contents`), dan jaringan sandbox memblokir akses langsung ke `api.vercel.com`. Karena itu, langkah unduh cukup dijalankan **1 kali** dari browser (GitHub Codespaces) atau komputer mana pun yang memiliki Node.js 18+.

---

## Langkah Pemulihan (Bisa Tanpa Setup Laptop — Pakai GitHub Codespaces)

### Opsi A — Paling Mudah (Langsung dari Browser, Gratis)
1. Buka repo **`https://github.com/Madina-Solution/madina-solution`** di browser.
2. Klik tombol hijau **`<> Code`** → tab **`Codespaces`** → **`Create codespace on main`**.
   *(Tunggu terminal browser terbuka — Node.js & Git sudah terpasang.)*

### Opsi B — Dari Komputer/Terminal Lokal
```bash
git clone https://github.com/Madina-Solution/madina-solution.git
cd madina-solution
```

---

### Langkah 1 — Buat Token Vercel Sementara (1 Menit)
1. Buka **`https://vercel.com/account/tokens`** (login dengan akun pemilik project, mis. `perc.madina@gmail.com`).
2. Klik **Create Token**:
   - Name: `temp-recover-v1232`
   - Scope: team yang memiliki `madina-solution`
   - Expiration: **1 day** (atau sesingkat mungkin)
3. Salin token tersebut (jangan tempel ke chat, jangan simpan ke file repo).

---

### Langkah 2 — Ambil Script Recovery dari Branch Ini (atau Buat Lokal)
Pastikan Anda menjalankan file **`scripts/recover-vercel-deployment.mjs`** (bila branch `arena/665b8927-madina-solution` sudah tersedia di remote, checkout file itu; atau salin isinya ke `recover.mjs`).

Lalu jalankan **mode `--dry-run` dulu** (tidak mengunduh apa pun, hanya mengecek daftar file & memastikan `.env` dilewati):

```bash
export VERCEL_TOKEN="PASTE_TOKEN_SEMENTARA_DI_SINI"

node scripts/recover-vercel-deployment.mjs \
  --deployment dpl_HnfRZk11qPgks7EzhML3JeG13BB9 \
  --team team_Im3INeF9dvqVSsHOFPyK2wX5 \
  --out ../recovered-v1.23.2 \
  --dry-run
```

Jika terlihat daftar file lengkap dan baris `[SKIP:env-secret] .env` muncul, **jalankan pemulihan sebenarnya**:

```bash
node scripts/recover-vercel-deployment.mjs \
  --deployment dpl_HnfRZk11qPgks7EzhML3JeG13BB9 \
  --team team_Im3INeF9dvqVSsHOFPyK2wX5 \
  --out ../recovered-v1.23.2
```

---

### Langkah 3 — Push ke Branch Baru `reconcile/prod-v1.23.2` (BUKAN `main`!)
```bash
# Buat branch baru dari main di folder clone repo
git checkout -b reconcile/prod-v1.23.2

# Hapus file manifest sementara dari hasil recovery
rm -f ../recovered-v1.23.2/_vercel_recovery_manifest.json

# Salin seluruh file hasil recovery (tanpa menimpa .git)
cp -a ../recovered-v1.23.2/. .

# Cek KEAMANAN: pastikan TIDAK ADA .env nyata atau key!
git status --short | grep -iE '\.env($|\.)|\.pem$|\.key$|service[-_]?account|firebase-adminsdk' | grep -v '\.env\.example' || echo "AMAN: tidak ada secret"

# Commit & push ke branch rekonsiliasi (TIDAK menyentuh main atau produksi!)
git add -A
git commit -m "chore(reconcile): recover live production v1.23.2 source from Vercel deployment"
git push -u origin reconcile/prod-v1.23.2

# Hapus variabel token dari shell & segera REVOKE token di vercel.com/account/tokens
unset VERCEL_TOKEN
```

*(Opsional jika Anda juga ingin langsung menyimpan backup cadangan v1.23.2 di lokal: download ZIP branch `reconcile/prod-v1.23.2` dari GitHub atau simpan di Google Drive pribadi — tetap tanpa `.env`.)*

---

### Langkah 4 — Setelah Push Selesai, Beri Tahu Saya
Cukup kirim pesan: **"sudah push ke `reconcile/prod-v1.23.2`"**.
Saya akan langsung:
1. Mengambil branch `reconcile/prod-v1.23.2` dan mengaudit selisih `dc59184` → `v1.23.2`.
2. Menggabungkan seluruh perbaikan P0/P1 dari commit **`b83f79c`** + 12 draf artikel & panduan dari **`bde06e4`** secara **3-way merge yang hati-hati** (tanpa menghapus fitur v1.11–v1.23.2).
3. Menjalankan seluruh gate statis (`typecheck`, `lint`, `validate:*`).

---

## Catatan Tentang Poin 2 (Rotasi Secret, Fix Author Email, Upgrade Pro, Custom Domain)
Anda tidak perlu menyelesaikan poin 2 sekarang untuk menyelamatkan source code:
- **Yang mendesak sekarang:** Hanya **Langkah 1–3 di atas** (gratis, bisa dari browser Codespaces, menyelamatkan kode v1.23.2 sebelum hilang/tertimpa).
- **Yang bisa menyusul nanti saat Anda siap:**
  1. Rotasi semua secret yang dulu ada di `src/.env` (database password Neon, `SESSION_SECRET`, kredensial payment/email/Cloudinary/Firebase).
  2. Setelah `reconcile/prod-v1.23.2` aman di GitHub & secret sudah dirotasi, hapus deployment lama di Vercel yang masih menyimpan `src/.env`.
  3. Perbaiki email author Git (`mwc.nukedu.online@gmail.comm` → email akun GitHub/Vercel yang valid).
  4. Upgrade Vercel `hobby` → `pro` & pasang domain kustom sebelum mengaktifkan komersialisasi/AdSense.
