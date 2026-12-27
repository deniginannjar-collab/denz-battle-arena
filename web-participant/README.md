# Web Participant Skeleton (`web-participant/`)

Kerangka halaman web peserta **mobile-first landscape** untuk **DENZ BATTLE ARENA (MYSTIC FOREST)**, dibuat terpisah tanpa mengubah aplikasi Android/Kotlin yang sudah ada.

## Status Jujur
- **Siap sebagai kerangka:** Form nama pemain, kode room, pemilih karakter (`hero_male`, `hero_female`, `soldier_sf`), tombol `JOIN ARENA`, indikator koneksi, info room, overlay rotasi `portrait -> landscape`, slot kontrol sentuh (`Joystick`, `Attack`, `Skill`, `Jump`, `Defend`, `Interact`, `TP/FP`), dan pengirim envelope (`ws-client.js`).
- **Belum aktif di produksi:**
  - Server WebSocket produksi (RFC-6455) belum terpasang/di-deploy.
  - Default tanpa endpoint berjalan di mode `SIMULATION` / dry-run lokal.
  - Karakter `hero_female` masih berstatus placeholder pada `docs/asset_manifest.json`.
  - Integrasi komentar & gift **TikTok LIVE** berstatus `NOT_CONNECTED` (lihat `docs/TIKTOK_LIVE_PLACEHOLDER.md`).

## Catatan Keamanan
- Seluruh teks log/status dirender memakai `textContent` (tanpa `innerHTML`).
- `sessionToken` disimpan hanya di memori runtime tab (tidak ditulis ke `localStorage`).
- Input endpoint divalidasi hanya untuk protokol `http:`, `https:`, `ws:`, atau `wss:`.

## Pratinjau Lokal
Jalankan static server ringan dari folder ini (mis. `npx --yes serve web-participant`), atau uji envelope HTTP bersama `server-multiplayer/` setelah menyetel `ALLOWED_ORIGIN` sesuai origin lokal.
