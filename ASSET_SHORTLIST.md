# ASSET SHORTLIST — DENZ REALM (TAHAP 2B: SELEKSI ASET 3D NYATA)

**Proyek:** DENZ REALM — **DENZ BATTLE ARENA**  
**Bioma Target:** Mystic Forest (*Realistic Cinematic Fantasy Adventure*, sesuai Master Visual Reference)  
**Dokumen Acuan:** `/ASSET_MANIFEST.md`  
**Aturan Seleksi:**
1. Prioritas utama pada aset **photogrammetry / realistic PBR** berlisensi **CC0** atau lisensi komersial yang jelas (**CC-BY 4.0** / **Mixamo baked-in-APK**).
2. Seluruh tautan mengarah **langsung ke halaman aset spesifik**, bukan halaman beranda situs.
3. Aset *stylized / low-poly / sample rig* **dipisahkan** dari daftar utama realistis.
4. Untuk aset yang belum memiliki kandidat berlisensi jelas & tautan langsung yang terverifikasi kualitas realistisnya, ditulis tegas **`BELUM TERSEDIA`**.
5. *Catatan Verifikasi Visual:* Lingkungan kerja saat ini tidak memiliki viewport browser WebGL interaktif; oleh karena itu aset **Poly Haven** dan **ambientCG** terverifikasi sebagai *real-world photogrammetry / realistic PBR scan*, sedangkan kandidat **Sketchfab** wajib dicek preview visual 3D-nya secara langsung oleh Anda sebelum diunduh pada tahap pengadaan.

---

## 1. SHORTLIST PRIORITAS MYSTIC FOREST (SIAP PENGADAAN — CC0 REALISTIS)

Aset-aset di bawah ini **lolos seluruh syarat** (tautan langsung valid, kualitas fotorealistis nyata, lisensi **CC0 Public Domain**, komersial 100% tanpa royalti/atribusi wajib).

### 1.1 Pohon, Vegetasi & Batu Alam (Poly Haven — Photogrammetry Realistis)

| Prioritas | Nama Aset | Tautan Langsung | Format Tersedia | Resolusi Tekstur | Jumlah Polygon | Ukuran Unduhan | Lisensi & Atribusi | Catatan Preview Visual & Kesiapan Mobile |
|---|---|---|---|---|---|---|---|---|
| **P1** | **Rock Moss Set 02** (`rock_moss_set_02`) | https://polyhaven.com/a/rock_moss_set_02 | `.gltf` / `.glb` / `.blend` / `.fbx` | Hingga 8K PBR (ambil **1K–2K WebP**) | ~57.000 tris | ~0,7 MiB (varian GLB ringan; lebih besar untuk 4K/8K) | **CC0 1.0** (Atribusi tidak wajib) | Set batu alam lapuk berlumut sangat fotorealistis; cocok untuk tepi sungai & tebing hutan. |
| **P1** | **Rock Moss Set 01** (`rock_moss_set_01`) | https://polyhaven.com/a/rock_moss_set_01 | `.gltf` / `.glb` / `.blend` / `.fbx` | Hingga 8K PBR (kepadatan 6.1 px/cm; ambil **1K–2K**) | ~63.000 tris (bentang 8 m) | Tergantung paket resolusi (1K/2K/4K/8K) | **CC0 1.0** (Atribusi tidak wajib) | Set batu hutan berlumut skala lebar (8 m) untuk pembentuk kontur arena. |
| **P1** | **Boulder 01** (`boulder_01`) | https://polyhaven.com/a/boulder_01 | `.gltf` / `.glb` / `.blend` / `.fbx` | Hingga 8K PBR (27.7 px/cm; ambil **1K–2K**) | ~124.000 tris (lebar 1,8 m) | Tergantung resolusi (disarankan decimate ke ~15k–25k tris) | **CC0 1.0** (Atribusi tidak wajib) | Batu besar realistis untuk penutup area tebing & area boss. |
| **P1** | **Fern 02** (`fern_02`) | https://polyhaven.com/a/fern_02 | `.gltf` / `.glb` / `.blend` / `.fbx` | 2K–4K alpha-tested PBR (ambil **1K WebP**) | Tidak terindeks eksplisit (4 variasi rumpun ~2,0×0,4×1,7 m) | Tergantung resolusi | **CC0 1.0** (Atribusi tidak wajib) | 4 variasi pakis hutan fotorealistis; ideal untuk `InstancedMesh` lantai Mystic Forest. |
| **P1** | **Tree Small 02** (`tree_small_02`) | https://polyhaven.com/a/tree_small_02 | `.gltf` / `.glb` / `.blend` / `.fbx` | 4K / 8K PBR (ambil **1K WebP**) | **~4.652.585 poligon** (sumber mentah) | Besar pada sumber; **wajib decimate LOD** ke ~15k–30k tris | **CC0 1.0** (Atribusi tidak wajib) | Pohon berdaun alami realistis (2,92 × 4,29 × 4,65 m); wajib optimasi LOD sebelum dipakai di Android WebView. |
| **P1** | **Pine Tree 01** (`pine_tree_01`) | https://polyhaven.com/a/pine_tree_01 | `.gltf` / `.glb` / `.blend` / `.fbx` | 4K / 8K PBR (ambil **1K WebP**) | **~17.427.094 poligon** (sumber mentah) | Sangat besar pada sumber; **wajib decimate/bake alpha card** | **CC0 1.0** (Atribusi tidak wajib) | Pohon pinus raksasa (~26,7 m); memberi siluet hutan tinggi khas latar kastil pada referensi. |
| **P1** | **Treasure Chest** (`treasure_chest`) | https://polyhaven.com/a/treasure_chest | `.gltf` / `.glb` / `.blend` / `.fbx` | Hingga 8K PBR (29.5 px/cm; ambil **1K–2K**) | ~103.330 tris (lebar 1 m) | Tergantung resolusi (decimate ke ~15k–25k tris) | **CC0 1.0** (Atribusi tidak wajib) | Peti harta karun kayu & besi antik realistis; **statis** (butuh pemisahan/rig engsel tutup di Blender untuk animasi buka). |

### 1.2 Tekstur PBR Permukaan & HDRI Pencahayaan (CC0 Realistis)

| Prioritas | Nama Aset | Tautan Langsung | Format Tersedia | Resolusi Tekstur | Ukuran Unduhan | Lisensi & Atribusi | Kegunaan di Mystic Forest |
|---|---|---|---|---|---|---|---|
| **P1** | **Forest Slope HDRI** (`forest_slope`) | https://polyhaven.com/a/forest_slope | `.hdr` / `.exr` | Tersedia **1K, 2K, 4K, 8K, 16K, 19K** (pilih **1K `.hdr`**) | ~1,8–3 MB (1K) | **CC0 1.0** (Tanpa atribusi) | IBL & refleksi sinar matahari menembus kanopi hutan pinus & batu berlumut. |
| **P1** | **Meadow HDRI** (`meadow`) | https://polyhaven.com/a/meadow | `.hdr` / `.exr` | Tersedia **1K–16K** (pilih **1K `.hdr`**) | ~1,8–3 MB (1K) | **CC0 1.0** (Tanpa atribusi) | Alternatif pencahayaan langit terbuka menuju kastil & sungai. |
| **P1** | **Grass 001** (`Grass001`) | https://ambientcg.com/view?id=Grass001 | `.zip` (Color, Normal, Roughness, AO, Disp) | **1K–8K** (target Android: **1K**) | 1K JPG ~10 MB (2K JPG ~37 MB) | **CC0 1.0** (Tanpa atribusi) | Lapisan utama padang rumput arena. |
| **P1** | **Ground 037** (`Ground037`) | https://ambientcg.com/view?id=Ground037 | `.zip` PBR lengkap | **1K–8K** (target **1K**) | 1K JPG ~10 MB (2K JPG ~36 MB) | **CC0 1.0** (Tanpa atribusi) | Tanah hutan lembap di bawah kanopi & tepian sungai. |
| **P1** | **Moss 002** (`Moss002`) | https://ambientcg.com/view?id=Moss002 | `.zip` PBR lengkap | **1K–8K** (target **1K**) | 1K JPG 10 MB (2K JPG 38 MB) | **CC0 1.0** (Tanpa atribusi) | Blending lumut pada batu, reruntuhan, dan akar pohon. |
| **P1** | **Bark 015** (`Bark015`) | https://ambientcg.com/view?id=Bark015 | `.zip` PBR lengkap | **1K–8K** (target **1K**) | 1K JPG ~9 MB (2K JPG ~32 MB) | **CC0 1.0** (Tanpa atribusi) | Tekstur kulit batang pohon photogrammetry. |
| **P1** | **Paving Stones 070** (`PavingStones070`) | https://ambientcg.com/view?id=PavingStones070 | `.zip` PBR lengkap | **1K–8K** (target **1K**) | 1K JPG 9 MB (2K JPG ~30 MB) | **CC0 1.0** (Tanpa atribusi) | Jalan setapak batu menuju jembatan & kastil. |
| **P1** | **Rock 030** (`Rock030`) | https://ambientcg.com/view?id=Rock030 | `.zip` PBR lengkap | **1K–8K** (target **1K**) | 1K JPG 9 MB (2K JPG 32 MB) | **CC0 1.0** (Tanpa atribusi) | Material tebing & batuan besar di lereng arena. |
| **P1** | **Castle Wall** (`castle_wall`) | https://polyhaven.com/a/castle_wall | `.zip` / map individual | **1K–8K** (target **1K–2K**) | Tergantung resolusi | **CC0 1.0** (Tanpa atribusi) | Material dinding batu abad pertengahan untuk kastil & reruntuhan. |
| **P1** | **Rock Wall 13** (`rock_wall_13`) | https://polyhaven.com/a/rock_wall_13 | `.zip` / map individual | **1K–16K** (target **1K**) | ~13 MB (varian mid/low) | **CC0 1.0** (Tanpa atribusi) | Material batu jembatan & struktur kuno. |

---

## 2. KANDIDAT PERLU VERIFIKASI VISUAL & ASET ANIMASI (SKETCHFAB / PIPELINE KHUSUS)

Kandidat berikut memiliki **tautan langsung nyata** dan **lisensi komersial yang jelas (CC-BY 4.0 dengan atribusi)**, namun **belum dapat diverifikasi tampilan visual WebGL-nya secara langsung** maupun ukuran file unduhannya dari lingkungan terminal tanpa browser:

### 2.1 Shadow Dragon Boss (Animated)

| Nama Aset | Tautan Langsung | Format | Resolusi Tekstur | Jumlah Polygon | Ukuran Unduhan | Lisensi & Atribusi | Catatan Animasi & Verifikasi Visual |
|---|---|---|---|---|---|---|---|
| **Animated Dragon v2** (oleh `klrxyz`) | https://sketchfab.com/3d-models/animated-dragon-v2-777640243e8a4a5893d142d7653202e0 | `.glb` / `.gltf` (konversi Sketchfab) | Perlu verifikasi di halaman model | **500.000 tris** / 250.000 verts | Perlu verifikasi di halaman model | **CC Attribution (CC-BY 4.0)** — Wajib cantumkan kredit `klrxyz` | Terdaftar **Animated**; jumlah poligon sangat tinggi sehingga wajib di-decimate di Blender untuk Android. Wajib cek preview visual & daftar klip (`Fly`, `Roar`, `Attack`). |
| **Dragon** (oleh `simoslay`) | https://sketchfab.com/3d-models/dragon-9b935d2127234676be451c890280eb4c | `.glb` / `.gltf` (konversi Sketchfab) | Perlu verifikasi di halaman model | **38.000 tris** / 19.400 verts | Perlu verifikasi di halaman model | **CC Attribution (CC-BY 4.0)** — Wajib cantumkan kredit `simoslay` | Jumlah poligon ideal untuk boss mobile (38k tris), namun **wajib verifikasi** ketersediaan rig/animasi & kesesuaian gaya realistis pada preview Sketchfab. |
| **dragon** (oleh `eddy animations` / `@cstrdgr`) | https://sketchfab.com/3d-models/dragon-454c517c24f64d008bb467a9cf062b9a | `.glb` / `.gltf` (konversi Sketchfab) | Perlu verifikasi di halaman model | **21.100 tris** / 10.800 verts | Perlu verifikasi di halaman model | **CC Attribution (CC-BY 4.0)** — Wajib cantumkan kredit `@cstrdgr` | Poligon ringan (21.1k tris); wajib verifikasi di preview apakah visualnya realistis (bukan stylized) dan klip animasinya lengkap. |

### 2.2 Bangunan Jembatan Batu

| Nama Aset | Tautan Langsung | Format | Resolusi Tekstur | Jumlah Polygon | Ukuran Unduhan | Lisensi & Atribusi | Catatan Preview & Verifikasi |
|---|---|---|---|---|---|---|---|
| **Medieval Stone Bridge** (oleh `Sereib`) | https://sketchfab.com/3d-models/medieval-stone-bridge-88f6d803e0a8433b91b83ea8af17c46a | `.glb` / `.gltf` (konversi Sketchfab) | Perlu verifikasi di halaman model | Perlu verifikasi di halaman model | Perlu verifikasi di halaman model | **CC Attribution (CC-BY 4.0)** — Wajib cantumkan kredit `Sereib` | Deskripsi: jembatan batu abad pertengahan dengan lengkungan kubah & detail bata individual. Wajib cek ukuran file & polycount pada inspector Sketchfab sebelum download. |

---

## 3. KARAKTER MANUSIA PRIA & WANITA (RIGGABLE & ANIMATABLE)

| Kebutuhan Karakter | Status Seleksi | Tautan Langsung / Pipeline | Format, Tekstur, Polygon, Ukuran | Lisensi & Atribusi | Penjelasan Teknis |
|---|---|---|---|---|---|
| **Hero Pria & Hero Wanita Fantasi Realistis** *(pakaian/armor petualang siap pakai berformat `.glb` langsung unduh dengan preview terverifikasi)* | **`BELUM TERSEDIA`** | — *(Tidak ditemukan tautan langsung model siap-unduh CC0/CC-BY yang pasti realistis untuk pasangan Pria + Wanita tanpa verifikasi visual manual)* | — | — | Agar tidak salah memilih model *stylized* atau lisensi ambigu, belum ada file `.glb` pihak ketiga siap pakai yang masuk shortlist final. |
| **Pipeline Resmi Pembuatan Karakter Realistis Pria & Wanita** *(MakeHuman/MPFB2 + Adobe Mixamo)* | **Rekomendasi Utama** *(butuh proses ekspor Blender)* | Pembuat Mesh CC0: https://github.com/makehumancommunity/mpfb2 <br> Rig & Animasi: https://www.mixamo.com/ | Output target: `.glb` (Draco + 1K WebP), ~25k–40k tris, ~4–5 MB per karakter; mendukung klip `Idle`, `Walk`, `Run`, `Jump`, `Attack`, `Defend` | **CC0 1.0** (mesh inti MPFB2; aset pakaian eksternal harus dicek per item) + **Adobe Mixamo Royalty-Free** (wajib di-bake dalam APK, dilarang distribusi mentah) | Memungkinkan pembuatan karakter manusia pria & wanita proporsional realistis yang konsisten antara Host & peserta multiplayer. |
| **Prototipe Rig Humanoid Realistis** (`Soldier.glb`) | *Cadangan uji rig saja (bukan tema fantasi)* | https://github.com/mrdoob/three.js/blob/dev/examples/models/gltf/Soldier.glb | `.glb` (~2,2 MB, tekstur tersemat, animasi `Idle`, `Walk`, `Run`) | **Adobe Mixamo Royalty-Free** (hanya untuk build aplikasi, bukan redistribusi file mentah) | Karakter tentara modern realistis dari contoh Three.js — berguna hanya untuk uji teknis skinning manusia, **tidak** sesuai tema kostum fantasi DENZ BATTLE ARENA. |

---

## 4. ASET YANG DINYATAKAN `BELUM TERSEDIA` (BELUM MEMENUHI STANDAR REALISTIS / TAUTAN & LISENSI TERVERIFIKASI)

Sesuai aturan seleksi (dilarang mengarang nama/tautan atau memasukkan aset *stylized*), kategori berikut berstatus **`BELUM TERSEDIA`** hingga ditemukan kandidat dengan tautan langsung, preview visual realistis, dan lisensi komersial yang terverifikasi:

1. **Monster — Forest Guardian (Animasi Lengkap, Gaya Realistis):** **`BELUM TERSEDIA`**  
   *(Kandidat seperti `Rock Golem` / `treant anim` belum memiliki verifikasi visual realistis & kelengkapan klip tempur `Idle`, `Walk`, `Attack`, `Hit`, `Death`, serta sebagian cenderung stylized).*
2. **Hero Pria & Hero Wanita Fantasi Realistis Siap Unduh (`.glb` jadi):** **`BELUM TERSEDIA`** *(Gunakan pipeline CC0 MPFB2 + Mixamo pada Bagian 3 atau seleksi manual terverifikasi).*
3. **Kastil Fantasi Realistis (Latar Utama):** **`BELUM TERSEDIA`**  
   *(Kandidat `Fantasy Castle` oleh `@giimann` / `@zul_gv` memiliki polycount 255k–472k tris namun belum terverifikasi preview realistis vs stylized dan tautan langsung finalnya).*
4. **Reruntuhan Kuil & Pilar Kuno Realistis:** **`BELUM TERSEDIA`**  
   *(Kandidat `Ancient Ruins` oleh `@c3posw01` ber-gaya stylized dan kandidat multi-level oleh `Davidez27` berbasis GenAI tanpa verifikasi visual langsung).*
5. **Portal Ajaib Realistis (Event Gift Portal):** **`BELUM TERSEDIA`** *(Disarankan membangun archway batu menggunakan tekstur CC0 `castle_wall`/`rock_wall_13` + shader pusaran Three.js pada Tahap 3/4).*

---

## 5. PEMISAHAN ASET STYLIZED / LOW-POLY / NON-PRODUKSI (DITOLAK UNTUK VISUAL UTAMA)

Aset-aset berikut **sengaja dipisahkan dan tidak dimasukkan** ke shortlist Mystic Forest karena tidak memenuhi target *realistic cinematic*:

| Nama Aset | Gaya Visual | Alasan Pemisahan |
|---|---|---|
| **Woman Medieval Knight With Sword** (`@ufrestudio`) | *Stylized / Low-Poly Cartoon* | Proporsi dan shading kartun, bertentangan dengan Master Visual Reference yang menuntut manusia realistis. |
| **Ancient Ruins** (`@c3posw01`) | *Stylized Environment Set* | Tercatat eksplisit sebagai aset *stylized*; tidak cocok dipadukan dengan aset photogrammetry Poly Haven & ambientCG. |
| **Khronos `RiggedFigure` & `Fox`** | *Sample Teknis / Stylized Low-Poly* | Hanya berguna sebagai referensi teknis loader glTF (`Skin` / `AnimationMixer`), bukan aset game realistis. |
| **Ready Player Me Avatars** | *Stylized Avatar* + Layanan Dihentikan | Tidak cocok secara visual dan lisensi historisnya `CC BY-NC-SA` (non-komersial tanpa kontrak khusus). |

---

## 6. RINGKASAN KESIAPAN UNTUK TAHAP BERIKUTNYA

- **Siap langsung diunduh & dioptimasi oleh Anda (100% CC0 Realistis):** Pohon (`tree_small_02`, `pine_tree_01`), Pakis (`fern_02`), Batu (`rock_moss_set_01`, `rock_moss_set_02`, `boulder_01`), Peti Harta Karun (`treasure_chest`), 8 set Tekstur PBR (`Grass001`, `Ground037`, `Moss002`, `Bark015`, `PavingStones070`, `Rock030`, `castle_wall`, `rock_wall_13`), dan 2 HDRI (`forest_slope`, `meadow`).
- **Butuh pengecekan visual manual Anda di halaman Sketchfab sebelum diunduh:** 3 kandidat **Dragon** (`klrxyz`, `simoslay`, `cstrdgr`) dan **Medieval Stone Bridge** (`Sereib`).
- **Butuh pengadaan / ekspor khusus:** **Hero Pria & Wanita Fantasi** (pipeline MPFB2 + Mixamo atau kurasi manual), **Forest Guardian**, **Kastil Fantasi**, **Reruntuhan Kuno**, dan **Portal Ajaib**.
