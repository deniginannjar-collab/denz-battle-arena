# server-multiplayer (Skeleton)

Kerangka backend multiplayer standalone berbasis Node.js (zero external dependency, ES Modules) untuk **DENZ BATTLE ARENA** tanpa menyentuh aplikasi Android yang sudah berjalan.

## Modul Utama
- `src/roomManager.js`: create, join, leave, close, reconnect, kapasitas room, otorisasi host, dan ready gating sebelum `startMatch`.
- `src/playerManager.js`: identitas sesi (`crypto.randomBytes` + `timingSafeEqual`), sanitasi nama, pergerakan dalam batas arena Mystic Forest, validasi cooldown & jarak aksi, serta heartbeat/ping sweep.
- `src/wsProtocol.js`: dispatcher envelope WebSocket (`PING`, `CREATE_ROOM`, `JOIN_ROOM`, `RECONNECT`, `SET_READY`, `START_MATCH`, `LEAVE_ROOM`, `CLOSE_ROOM`, `PLAYER_ACTION`).
- `src/tiktokLiveAdapter.placeholder.js`: adapter TikTok LIVE terpisah (tetap `NOT_CONNECTED`, belum terintegrasi).

## Menjalankan & Pengujian
```bash
node --test tests/multiplayer.test.js
node src/server.js
```

> Catatan: Transport upgrade WebSocket penuh (RFC 6455 / library `ws`) dan deployment produksi belum diaktifkan pada tahap kerangka ini.
