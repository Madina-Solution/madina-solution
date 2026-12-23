# Firebase Social Authentication Setup

## Provider yang didukung

Madina Solution menggunakan:
- **Google**
- **GitHub**

Facebook tidak digunakan pada alur login sosial Madina Solution.

Browser melakukan autentikasi melalui Firebase Authentication. Firebase ID token dan token akses OAuth provider dikirim sementara ke endpoint server `POST /api/auth/firebase`. Server memverifikasi tanda tangan, issuer, audience dan waktu autentikasi Firebase, lalu memverifikasi token provider secara langsung sebelum membuat sesi Madina Solution. Token provider tidak disimpan.

## Environment web yang diperlukan

```env
NEXT_PUBLIC_FIREBASE_API_KEY=AIza...
NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN=PROJECT_ID.firebaseapp.com
NEXT_PUBLIC_FIREBASE_PROJECT_ID=PROJECT_ID
NEXT_PUBLIC_FIREBASE_STORAGE_BUCKET=PROJECT_ID.firebasestorage.app
NEXT_PUBLIC_FIREBASE_MESSAGING_SENDER_ID=1234567890
NEXT_PUBLIC_FIREBASE_APP_ID=1:1234567890:web:abcdef
FIREBASE_PROJECT_ID=PROJECT_ID
```

Minimal `NEXT_PUBLIC_FIREBASE_API_KEY`, `NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN`, `NEXT_PUBLIC_FIREBASE_PROJECT_ID` dan `NEXT_PUBLIC_FIREBASE_APP_ID` harus benar. `FIREBASE_PROJECT_ID` dipakai server saat memverifikasi ID token. Jangan menaruh secret server dalam variable `NEXT_PUBLIC_*`.

## Firebase Console

1. Firebase Console → Authentication → Sign-in method → **Google** → Enable.
2. Firebase Console → Authentication → Sign-in method → **GitHub** → Enable.
3. Pada provider GitHub di Firebase, isi OAuth Client ID dan Client Secret dari GitHub OAuth App.
4. Salin callback/authorization URL yang ditampilkan Firebase ke pengaturan GitHub OAuth App. Gunakan URL persis dari Firebase Console; jangan menebak callback.
5. Untuk GitHub, aplikasi meminta scope `user:email`. Server memakai token OAuth sementara untuk memanggil GitHub `GET /user` dan `GET /user/emails`, lalu memilih email terverifikasi dan memeriksa ID akun provider.
6. Firebase Authentication → Settings → Authorized domains → tambahkan `madinasolution.vercel.app` dan setiap domain production/preview yang memang diizinkan.
7. Pastikan semua Firebase environment mengacu pada Project ID yang sama.

## Vercel

Periksa variable yang telah ada:

```bash
vercel env ls
```

Tambahkan atau perbarui variable production melalui Vercel Project Settings atau CLI. Lakukan deployment baru setelah environment berubah; deployment lama tidak menerima perubahan environment secara retroaktif.

## Verifikasi keamanan provider

Server tidak mempercayai field `provider` dari browser begitu saja. Token Firebase harus memiliki:
- Issuer dan audience yang cocok dengan Firebase Project ID.
- Algoritma tanda tangan RS256 dan waktu autentikasi yang valid.
- `firebase.sign_in_provider` yang cocok dengan provider yang diminta: `google.com` atau `github.com`.
- `firebase.identities` harus memuat ID akun provider yang sama dengan hasil verifikasi token OAuth.

Untuk Google, server memanggil Google OpenID Connect UserInfo endpoint dan mensyaratkan `email_verified: true`. Untuk GitHub, server memanggil `GET /user` dan `GET /user/emails` dengan scope `user:email`, lalu mensyaratkan alamat email yang dipilih memiliki `verified: true`. Ini penting karena Firebase mengklasifikasikan GitHub sebagai provider yang emailnya tidak otomatis dipercaya untuk klaim `email_verified`; jangan menolak semua pengguna GitHub hanya karena klaim Firebase itu bernilai false.

Token OAuth provider hanya digunakan untuk verifikasi server-to-server selama permintaan login dan tidak disimpan ke database atau log. Token dengan provider tidak cocok, akun provider yang berbeda, atau tidak memiliki email terverifikasi ditolak. Pengaitan akun tetap harus mengikuti konflik identitas dan kepemilikan email yang telah diverifikasi.

## Pemeriksaan

Gunakan halaman admin Pengaturan → Status Integrasi untuk memeriksa konfigurasi Firebase web. Pemeriksaan tersebut hanya memastikan environment utama tersedia; lakukan uji login nyata untuk Google dan GitHub secara terpisah.

- `auth/unauthorized-domain`: domain belum diizinkan oleh Firebase Authentication.
- `auth/popup-closed-by-user`: jendela login ditutup.
- `auth/popup-blocked`: browser memblokir jendela login.
- Token ditolak oleh server: periksa project, callback/provider di Firebase, email yang terverifikasi dan klaim provider.

Pada browser, Firebase memakai popup. Untuk aplikasi mobile, gunakan alur native Firebase yang sesuai; jangan mengasumsikan session cookie web otomatis tersimpan di OkHttp. Lihat [Android Backend API Gaps](docs/rebuild/ANDROID_BACKEND_API_GAPS.md) untuk desain sesi native dan keterbatasan integrasinya.
