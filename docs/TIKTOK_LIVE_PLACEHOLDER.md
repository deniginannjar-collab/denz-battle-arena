# Modul TikTok LIVE — Placeholder & Batas Integrasi

**Status Saat Ini:** `NOT_CONNECTED` (Belum Terintegrasi ke API / Server Eksternal Resmi).

## Prinsip Kejujuran Teknis
- Aplikasi Android (`DENZ LIVE STUDIO`) dan server pelengkap (`server-multiplayer/`) **TIDAK** memalsukan koneksi TikTok LIVE aktif.
- Seluruh komentar/gift lokal di dalam aplikasi saat ini berjalan murni di **Simulation Mode** (`SIMULATION_ONLY`).
- Jalur **komentar & gift** (Event Adapter WebSocket/SSE terautentikasi) **dipisahkan** dari jalur **video broadcast (RTMP)** sesuai cetak biru.

## Kerangka Arsitektur yang Direncanakan
```text
[TikTok LIVE Provider / Resmi]
          │
          ▼ (Hanya setelah kredensial & izin resmi tersedia)
[server-multiplayer/src/tiktokLiveAdapter.placeholder.js]
   - Verifikasi tanda tangan / token server-side (process.env)
   - Sanitasi username & isi komentar
   - Deduplikasi eventId & batas cooldown gift
          │
          ▼
[RoomManager -> Broadcast event tervalidasi ke Host & Web Participant]
```

## Checklist Sebelum Mengaktifkan Produksi
1. Tentukan provider/API resmi yang diizinkan dan simpan seluruh secret/token hanya di `process.env` server (bukan di APK/browser).
2. Verifikasi batas rate limit, deduplikasi event gift, dan penanganan disconnect/reconnect.
3. Jalankan uji end-to-end terpisah sebelum mengubah label status UI dari `BELUM TERHUBUNG` / `SIMULASI LOKAL`.
