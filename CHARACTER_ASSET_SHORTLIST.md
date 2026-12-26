# CHARACTER ASSET SHORTLIST — DENZ REALM (TAHAP 2D: KARAKTER UTAMA REALISTIC FANTASY)

**Proyek:** DENZ REALM — **DENZ BATTLE ARENA**  
**Target Desain Karakter:** *Realistic Fantasy Adventurer* (Hero Pria & Hero Wanita)  
**Dokumen Acuan:** `/ASSET_VERIFICATION.md`  
**Status Dokumen:** Seleksi & perbandingan teknis pra-pengadaan. **Belum ada model yang diunduh** dan **belum ada perubahan kode/Three.js/UI/backend**.

---

## 1. Kesimpulan Status Ketersediaan Langsung

| Target Karakter | Status Model Siap-Pakai Langsung (`.glb`/`.fbx` Lengkap 6 Animasi + Armor Kulit/Kain + Pedang + Preview Terverifikasi) | Rekomendasi Pipeline Terverifikasi |
|---|---|---|
| **Hero Pria — Realistic Fantasy Adventurer** | **`BELUM TERSEDIA`** *(belum ada 1 file siap unduh publik yang memenuhi seluruh detail armor kulit, kain, sabuk, sarung tangan, bot, pedang, & 6 animasi dengan preview realistis terverifikasi)* | Gunakan **Kandidat A** (Mixamo + modifikasi Blender), **Kandidat B** (MPFB2 CC0 + Mixamo + Pedang CC-BY), atau verifikasi manual kandidat Sketchfab di Bagian 3. |
| **Hero Wanita — Realistic Fantasy Adventurer** | **`BELUM TERSEDIA`** *(belum ada 1 file siap unduh publik yang memenuhi seluruh syarat tanpa penyesuaian)* | Gunakan **Kandidat A** (`Erika Archer` Mixamo dilepas busurnya + pasang Pedang CC-BY), **Kandidat B** (MPFB2 CC0 + Mixamo + Pedang CC-BY), atau cek kandidat Sketchfab di Bagian 3. |

> **Peringatan Kepatuhan Lisensi Keras:**  
> - **Unreal Engine `Paragon` & `MetaHuman` / `Quixel Megascans` DILARANG** untuk proyek Three.js / Android WebView ini karena **Unreal Engine EULA** membatasi aset tersebut **hanya boleh dijalankan di dalam Unreal Engine**.  
> - **Ready Player Me** **TIDAK DIPAKAI** (layanan publik dihentikan & historis non-komersial `CC BY-NC-SA` + gaya *stylized*).  
> - **Adobe Mixamo** **DIIZINKAN untuk game komersial tanpa royalti**, dengan syarat model & animasi di-bake ke dalam build game (`.glb` di APK), **dilarang** mendistribusikan file FBX/GLB mentah sebagai asset store/pack terbuka.

---

## 2. Daftar Kandidat Terbaik & Perbandingan Teknis

### 2.1 Kandidat Utama Berbasis Pipeline Resmi (Paling Realistis & Komersial Aman)

| Opsi | Karakter / Sumber | URL Sumber Resmi | Anatomi & Desain Kostum vs Target | Rigging & Skeleton | Ketersediaan 6 Animasi (`Idle, Walk, Run, Jump, Attack, Defend`) | Format, Tekstur, Polygon & Ukuran | Lisensi Utama & Komponen Tambahan |
|---|---|---|---|---|---|---|---|
| **Opsi 1 (Tercepat)** | **Adobe Mixamo — Hero Pria (`Paladin WProp J Nordstrom` / `Castle Guard 01`) & Hero Wanita (`Erika Archer` / `Maria WProp J J Ong`)** | https://www.mixamo.com/ *(perlu login Adobe ID; SPA tidak punya URL statis per model)* | - `Erika Archer`: paling dekat ke desain *leather + cloth adventurer* (sarung tangan, sabuk, sepatu bot, rambut/wajah proporsional), namun membawa busur — **harus diganti pedang**. <br> - `Paladin`: membawa pedang, tetapi cenderung *plate armor* berat. <br> - `Maria`: perlu cek visual apakah terlalu *stylized*. | Rigged **65-joint humanoid (`mixamorig:Hips`, dll.)** — kompatibel langsung dengan seluruh animasi Mixamo | **Ya (100% tersedia di library Mixamo):** *Sword and Shield Idle*, *Walk*, *Run*, *Jump*, *Slash / Attack*, *Shield Block / Defend* | Ekspor resmi: **FBX** (~10k–25k tris; `Paladin` ~15k tris / 9,8k verts); Tekstur **2048×2048 PBR** (Diffuse, Normal, Specular/Roughness); konversi Blender -> `.glb` Draco + 1K WebP (**~3,5–5 MB**) | **Adobe Mixamo Royalty-Free** (komersial OK asal baked dalam APK; termasuk pedang bawaan `WProp`; jika pakai pedang terpisah gunakan Pedang CC-BY pada Bagian 2.2) |
| **Opsi 2 (Kontrol Penuh Desain)** | **MakeHuman / MPFB2 (Mesh Manusia Realistis) + Adobe Mixamo (Rig & Animasi) + Pedang CC-BY** | Mesh CC0: https://github.com/makehumancommunity/mpfb2 <br> Animasi: https://www.mixamo.com/ | Anatomi pria & wanita paling realistis (proporsi, wajah, rambut, tangan 5 jari, pakaian kulit/kain/sabuk/bot modular) | Auto-Rig Mixamo **65-joint humanoid** (`mixamorig:*`) atau GameEngine rig MPFB2 | **Ya (via Mixamo Motion Library):** `Idle`, `Walk`, `Run`, `Jump`, `Attack`, `Defend` digabung menjadi multi-clip `.glb` | Output target Blender -> **`.glb` Draco**; **~25k–35k tris**; Tekstur **1K–2K WebP** PBR; estimasi **~4–5 MB/karakter** | **CC0 1.0** (mesh tubuh & aset inti resmi MPFB2) + **Wajib cek item baju/rambut pihak ketiga** (tolak yang CC-NC) + **Mixamo Royalty-Free** (animasi) + **CC-BY 4.0** (pedang) |

---

### 2.2 Komponen Tambahan Terverifikasi: Senjata Pedang Fantasi

Jika memakai karakter tanpa pedang (`Erika Archer` setelah busur dilepas, `Castle Guard 01`, atau karakter `MPFB2`), berikut kandidat senjata pedang berlisensi komersial yang tautan langsung dan metriknya sudah terverifikasi:

| Nama Aset & Pembuat | Tautan Langsung | Format | Tekstur | Polygon Count | Ukuran File | Lisensi & Kewajiban Atribusi | Catatan Kelayakan Android |
|---|---|---|---|---|---|---|---|
| **Fantasy Sword** oleh **Mikołaj Michalak (`Nillusion`)** | https://sketchfab.com/3d-models/fantasy-sword-7283bf4ef98544c688d67280d52b3149 | `.glb`/`.gltf` via Sketchfab | **4096×4096 PBR** (wajib downscale ke **1K WebP** untuk prop tangan) | **2.300 tris** / 1.200 verts | Perlu verifikasi di halaman unduh *(ringan setelah tekstur 1K)* | **CC Attribution (CC-BY 4.0)** — Wajib kredit `Mikołaj Michalak / Nillusion` | **Sangat Layak** (geometri super ringan 2,3k tris, cocok ditempel ke bone `mixamorig:RightHand`). |
| **Fantasy Sword** oleh **`re1monsen`** | https://sketchfab.com/3d-models/fantasy-sword-f87c0a969f684cfc8ffec12879509dfc | `.glb`/`.gltf` via Sketchfab | Custom UV & tekstur | **33.100 tris** / 16.700 verts | Perlu verifikasi di halaman unduh | **CC Attribution (CC-BY 4.0)** — Wajib kredit `re1monsen` | Terlalu padat untuk senjata sekunder (33,1k tris); wajib decimate ke ~3k–5k tris jika dipilih. |

---

## 3. Kandidat Sketchfab Yang Memerlukan Inspeksi Preview & Tautan Halaman Langsung

Pencarian menemukan beberapa model karakter di Sketchfab dari kreator berikut, **tetapi** karena tanpa browser WebGL kita tidak dapat memeriksa preview visual (apakah wajah & kostum benar-benar realistis atau stylized), memeriksa ulang apakah seluruh komponen pakaian/senjata bebas klausa non-komersial, serta memastikan slug URL final & ukuran unduhannya, statusnya belum dapat dinyatakan layak produksi:

| Nama Model & Kreator | Target Peran | Info yang Ditemukan | Kekurangan / Hal yang Belum Terverifikasi |
|---|---|---|---|
| **Archer Woman for Medieval: Back and Forth** (`@Auriston.Pacheco`) | Hero Wanita | Dibuat di Blender 3.5 + Substance Painter (`#NoAI`), tema abad pertengahan realistis | Perlu verifikasi tautan halaman langsung, status *Downloadable* & lisensi komersial (apakah CC-BY atau *view-only* portofolio), ketersediaan rig, polycount, serta penambahan pedang. |
| **Archer Girl - GameReady** (`@Cssia`) | Hero Wanita | Rigged **Epic Skeleton**, modular, tekstur PBR | Perlu verifikasi tautan langsung, lisensi unduh (gratis CC-BY vs berbayar/store), preview armor kulit vs *archer*, dan konversi rig ke animasi pedang. |
| **Free Model - Rigged Fantasy Knight Character** (`Michael Fry`) | Hero Pria | Rigged, textured, game-ready, bebas dipakai sesuai catatan kreator | Perlu verifikasi tautan langsung, tag lisensi resmi Sketchfab, preview gaya visual (realistis vs stylized), dan polycount/ukuran file. |
| **Knight** (`nel_artcept`) | Hero Pria | Material PBR metal/cloth/battle-damage | Tercatat bergaya *stylized realism* & berzirah penuh (bukan petualang armor kulit); belum terverifikasi rig & 6 animasi. |
| **Handsome Knight All Anim** (`Shivoahm`) | Hero Pria | Mid-poly, pedang + perisai, sudah ada animasi (`idle`, `run`, `slash`, `death`) | Menggunakan tekstur TGA/DDS (butuh konversi WebP), belum terverifikasi preview apakah realistis atau stylized, belum ada konfirmasi animasi `Jump`/`Defend` & lisensi komersial bersih. |

### Kandidat yang Sudah Ditolak (Tidak Memenuhi Standar)
- **`Soldier.glb`** (`mrdoob/three.js`): Tentara modern, tidak sesuai tema *Fantasy Adventurer*.
- **`Woman Medieval Knight With Sword`** (`@ufrestudio`): *Stylized / Low-Poly Cartoon*.
- **`Khronos RiggedFigure` / `Fox`** & **`Ready Player Me`**: Bukan manusia fantasi realistis / lisensi non-komersial.

---

## 4. Perbandingan Kesesuaian Terhadap Target Desain DENZ BATTLE ARENA

| Kriteria Target Anda | Opsi 1 (Mixamo + Modifikasi Pedang) | Opsi 2 (MPFB2 CC0 + Mixamo + Pedang CC-BY) | Model Sketchfab Pihak Ketiga |
|---|---|---|---|
| **Anatomi & Wajah Realistis Pria & Wanita** | Cukup baik (`Erika Archer`), sebagian karakter lama Mixamo agak kaku | **Paling Realistis & Konsisten** antara Pria & Wanita | Bervariasi antar kreator (sering *stylized*) |
| **Armor Kulit, Kain, Sabuk, Sarung Tangan, Bot** | Terbatas pada kostum bawaan Mixamo (butuh edit di Blender) | **100% Sesuai** (dapat dirakit persis mengikuti Master Visual Reference) | Jarang cocok tepat untuk kedua gender sekaligus |
| **Pedang Fantasi Realistis** | Ya (via `Fantasy Sword` Mikołaj Michalak CC-BY / `WProp`) | Ya (attach `Fantasy Sword` CC-BY ke `RightHand`) | Sebagian tanpa pedang / bawa panah |
| **6 Animasi (`Idle, Walk, Run, Jump, Attack, Defend`)** | **Lengkap 100%** dari library Mixamo | **Lengkap 100%** dari library Mixamo | Umumnya tidak lengkap (sering tanpa `Jump`/`Defend`) |
| **Kelayakan Android (≤35k tris, 1K WebP, Draco)** | **Layak** (~15k–25k tris bawaan) | **Layak** (dikontrol saat ekspor Blender) | Sering >80k tris / tekstur TGA/4K mentah |
| **Keamanan Lisensi Komersial** | Aman asal baked di APK | Aman (CC0 + Mixamo baked + CC-BY atribusi) | Wajib audit per komponen & kreator |

---

## 5. Rencana Keputusan (Menunggu Persetujuan Anda)

Karena model karakter jadi yang memenuhi **seluruh** kriteria secara instan masih **`BELUM TERSEDIA`**, mohon konfirmasi pendekatan mana yang Anda setujui untuk pengadaan karakter utama:

1. **Pendekatan A (Rekomendasi Utama — Kualitas Tertinggi & Konsisten dengan Referensi):** Rakit pasangan **Hero Pria & Hero Wanita Realistic Fantasy Adventurer** menggunakan **MakeHuman/MPFB2 (CC0)** + pakaian kulit/kain/sepatu bot CC0 + pedang **Fantasy Sword (`Nillusion` CC-BY 4.0)** + rig & 6 animasi **Adobe Mixamo**, lalu ekspor ke `.glb` (Draco + 1K WebP).
2. **Pendekatan B (Cepat Berbasis Mixamo):** Gunakan karakter dasar **Mixamo** terdekat (misalnya `Erika Archer` + lepas busur/pasang pedang, dan `Castle Guard 01` / `Paladin` untuk pria) setelah Anda mengecek preview visualnya di `mixamo.com`.
3. **Pendekatan C (Kurasi/Lisensi Eksternal):** Anda menyediakan langsung file `.glb`/`.fbx` karakter pria & wanita komersial pilihan Anda (atau memverifikasi model spesifik di browser) untuk masuk ke folder `arena/models/characters/`.
