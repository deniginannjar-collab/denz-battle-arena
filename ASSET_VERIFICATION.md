# ASSET VERIFICATION — DENZ REALM (TAHAP 2C: VERIFIKASI FINAL ASET 3D)

**Proyek:** DENZ REALM — **DENZ BATTLE ARENA**  
**Bioma Target:** Mystic Forest (*Realistic Cinematic Fantasy Adventure*)  
**Dokumen Acuan:** `/ASSET_SHORTLIST.md` dan `/ASSET_MANIFEST.md`  
**Status:** Verifikasi final pra-unduh & pra-integrasi. **Belum ada aset yang diunduh** dan **belum ada perubahan kode/Three.js/UI/backend**.

---

## 1. Ringkasan Metodologi & Temuan Kritis Verifikasi

1. **Verifikasi URL & Pembuat:** Seluruh tautan di `ASSET_SHORTLIST.md` telah diperiksa ulang satu per satu.
   - **Koreksi Penting URL Poly Haven:** Tautan lama `https://polyhaven.com/a/castle_wall` ternyata bukan ID aset final yang valid di Poly Haven; ID resmi yang terverifikasi adalah **`castle_wall_slates`** (`https://polyhaven.com/a/castle_wall_slates`, oleh Rob Tuytel) dan **`castle_brick_01`** (`https://polyhaven.com/a/castle_brick_01`).
   - **Kandidat Sketchfab (4 URL):** Halaman, judul, pembuat (`klrxyz`, `simoslay`, `eddy animations/@cstrdgr`, `Sereib`), dan jenis lisensi (`CC Attribution`) terverifikasi melalui indeks pencarian, **namun** pemeriksaan *preview 3D WebGL viewport* serta ukuran unduhan `.glb` tidak dapat dirender langsung dari lingkungan server tanpa browser — sehingga keempatnya secara jujur ditempatkan di kategori **`BELUM DAPAT DIVERIFIKASI`**.
2. **Standar Kelayakan Android WebView (Target HP Menengah):**
   - Budget total scene aktif: **≤ 150.000–250.000 tris** visible per frame, tekstur **1K WebP** (maks. 2K untuk hero/bos), dan kompresi **Draco / Meshopt**.
   - Model photogrammetry Poly Haven seperti `pine_tree_01` (~17,4M tris) dan `tree_small_02` (~4,65M tris) **dilarang keras** dimuat mentah ke Android WebView karena akan menyebabkan OOM/crash — wajib melalui pipeline decimation & baking di Blender.

---

## 2. KLASIFIKASI FINAL KANDIDAT ASET

### A. LAYAK DIGUNAKAN *(Siap pakai pada perangkat Android, CC0, realistis, 1K target)*

| Kategori | Nama Aset & Pembuat | URL Terverifikasi | Format & Tekstur | Polygon / Ukuran | Lisensi & Atribusi | Penilaian Kelayakan Android |
|---|---|---|---|---|---|---|
| Vegetasi | **Fern 02** (`fern_02`) — Poly Haven | https://polyhaven.com/a/fern_02 | `.glb` / `.gltf` (PBR alpha 1K–4K, pilih **1K**) | **6.232 tris** (`.glb` **0,7 MiB**, `.gltf` 716,8 KiB) | **CC0 1.0 Public Domain** (Komersial bebas, tanpa atribusi) | **Sangat Layak.** Ringan dan cocok langsung dipakai dengan `THREE.InstancedMesh`. |
| HDRI | **Forest Slope** (`forest_slope`) — Poly Haven | https://polyhaven.com/a/forest_slope | `.hdr` / `.exr` (pilih **1K `.hdr`**) | ~1,5–2,0 MB (1K `.hdr`) | **CC0 1.0 Public Domain** (Tanpa atribusi) | **Layak.** Optimal untuk PMREM lighting hutan berkanopi. |
| HDRI | **Meadow** (`meadow`) — Poly Haven | https://polyhaven.com/a/meadow | `.hdr` / `.exr` (pilih **1K `.hdr`**) | ~1,5–1,8 MB (1K `.hdr`) | **CC0 1.0 Public Domain** (Tanpa atribusi) | **Layak.** Optimal untuk zona terang & latar kastil. |
| Tekstur PBR | **Grass 001** (`Grass001`) — ambientCG | https://ambientcg.com/view?id=Grass001 | `.zip` (Color, Normal, Roughness, AO, Disp — pakai **1K**) | ~10 MB (1K JPG zip; jauh lebih kecil setelah konversi WebP) | **CC0 1.0 Public Domain** (Tanpa atribusi) | **Layak.** Gunakan 1K WebP agar hemat VRAM WebView. |
| Tekstur PBR | **Ground 037** (`Ground037`) — ambientCG | https://ambientcg.com/view?id=Ground037 | `.zip` PBR lengkap (pilih **1K**) | ~10 MB (1K JPG zip) | **CC0 1.0 Public Domain** (Tanpa atribusi) | **Layak.** Tanah hutan lembap realistis. |
| Tekstur PBR | **Moss 002** (`Moss002`) — ambientCG | https://ambientcg.com/view?id=Moss002 | `.zip` PBR lengkap (pilih **1K**) | ~10 MB (1K JPG zip) | **CC0 1.0 Public Domain** (Tanpa atribusi) | **Layak.** Lapisan lumut tepi sungai & bebatuan. |
| Tekstur PBR | **Bark 015** (`Bark015`) — ambientCG | https://ambientcg.com/view?id=Bark015 | `.zip` PBR lengkap (pilih **1K**) | ~9 MB (1K JPG zip) | **CC0 1.0 Public Domain** (Tanpa atribusi) | **Layak.** Kulit batang pohon realistis. |
| Tekstur PBR | **Paving Stones 070** (`PavingStones070`) — ambientCG | https://ambientcg.com/view?id=PavingStones070 | `.zip` PBR lengkap (pilih **1K**) | ~9 MB (1K JPG zip) | **CC0 1.0 Public Domain** (Tanpa atribusi) | **Layak.** Jalan batu kuno menuju jembatan. |
| Tekstur PBR | **Rock 030** (`Rock030`) — ambientCG | https://ambientcg.com/view?id=Rock030 | `.zip` PBR lengkap (pilih **1K**) | ~9 MB (1K JPG zip) | **CC0 1.0 Public Domain** (Tanpa atribusi) | **Layak.** Permukaan tebing batu. |
| Tekstur PBR | **Castle Wall Slates** (`castle_wall_slates`) — Rob Tuytel / Poly Haven | https://polyhaven.com/a/castle_wall_slates | Map PBR lengkap (pilih **1K–2K**) | Tergantung resolusi (1K ringan) | **CC0 1.0 Public Domain** (Tanpa atribusi) | **Layak.** Pengganti slug `castle_wall` yang tidak akurat; cocok untuk kastil & tembok benteng. |
| Tekstur PBR | **Castle Brick 01** (`castle_brick_01`) — Poly Haven | https://polyhaven.com/a/castle_brick_01 | Map PBR lengkap (pilih **1K–2K**) | Tergantung resolusi (1K ringan) | **CC0 1.0 Public Domain** (Tanpa atribusi) | **Layak.** Bata kastil lembap berlumut untuk reruntuhan & menara. |
| Tekstur PBR | **Rock Wall 13** (`rock_wall_13`) — Poly Haven | https://polyhaven.com/a/rock_wall_13 | Map PBR lengkap (pilih **1K**) | ~13 MB (paket mid/low) | **CC0 1.0 Public Domain** (Tanpa atribusi) | **Layak.** Material jembatan & dinding batu. |

---

### B. LAYAK SETELAH OPTIMASI *(Terverifikasi CC0/komersial & realistis, tetapi wajib decimation / LOD / baking / rigging sebelum masuk Android)*

| Kategori | Nama Aset & Pembuat | URL Terverifikasi | Polygon & Ukuran Sumber | Masalah Android Saat Ini | Syarat Optimasi Wajib | Lisensi & Atribusi |
|---|---|---|---|---|---|---|
| Batu | **Rock Moss Set 02** (`rock_moss_set_02`) — Poly Haven | https://polyhaven.com/a/rock_moss_set_02 | ~57.000 tris (~0,7 MiB GLB varian ringan; lebih besar di 4K/8K) | Terlalu padat jika di-instance puluhan kali sekaligus | Decimate per batu ke **~5k–12k tris**, tekstur **1K WebP**, kompresi **Draco** | **CC0 1.0** (Tanpa atribusi) |
| Batu | **Rock Moss Set 01** (`rock_moss_set_01`) — Poly Haven | https://polyhaven.com/a/rock_moss_set_01 | ~63.000 tris (bentang 8 m) | Padat jika tidak dipecah per batu | Pisahkan mesh batu individu, decimate ke **~6k–15k tris**, **1K WebP + Draco** | **CC0 1.0** (Tanpa atribusi) |
| Batu / Tebing | **Boulder 01** (`boulder_01`) — Poly Haven | https://polyhaven.com/a/boulder_01 | ~124.000 tris | 124k tris untuk satu batu memboroskan GPU mobile | Decimate ke **~10k–18k tris**, bake Normal Map, **1K WebP + Draco** | **CC0 1.0** (Tanpa atribusi) |
| Props | **Treasure Chest** (`treasure_chest`) — Poly Haven | https://polyhaven.com/a/treasure_chest | ~103.330 tris (statis) | 103k tris terlalu berat untuk prop & belum ada rig engsel tutup | Decimate ke **~12k–20k tris**, pisahkan tutup peti & pasang bone animasi `Open`/`Close` di Blender | **CC0 1.0** (Tanpa atribusi) |
| Pohon | **Tree Small 02** (`tree_small_02`) — Rico Cilliers / Poly Haven | https://polyhaven.com/a/tree_small_02 | **~4.652.585 poligon** (sumber Blender) | Akan menyebabkan freeze/OOM jika dimuat mentah di WebView | Bake daun ke alpha branch cards, decimate batang ke **LOD0 ~15k–25k tris / LOD1 ~5k tris**, **1K WebP** | **CC0 1.0** (Tanpa atribusi) |
| Pohon | **Pine Tree 01** (`pine_tree_01`) — Poly Haven | https://polyhaven.com/a/pine_tree_01 | **~17.427.094 poligon** (~949 MB – >1,1 GB mentah) | Mustahil dijalankan mentah di Android | Rekonstruksi/decimate ekstrem dengan alpha needle cards menjadi **≤ 20k tris**, **1K WebP + Draco** | **CC0 1.0** (Tanpa atribusi) |
| Karakter (Pipeline) | **MakeHuman / MPFB2 + Adobe Mixamo** *(Pipeline Pembuatan Karakter Pria & Wanita)* | https://github.com/makehumancommunity/mpfb2 & https://www.mixamo.com/ | Belum berupa `.glb` jadi; target ekspor **~25k–35k tris** (~4–5 MB/karakter) | Membutuhkan proses authoring, retargeting 6 animasi (`Idle`, `Walk`, `Run`, `Jump`, `Attack`, `Defend`), & optimasi | Ekspor ke `.glb` (Draco + 1K WebP), pastikan tidak ada pakaian pihak ketiga non-CC0, & bake ke dalam APK (dilarang distribusi file mentah) | **CC0 1.0** (mesh inti MPFB2) + **Adobe Mixamo Royalty-Free** |

---

### C. TIDAK LAYAK *(Ditolak untuk aset produksi utama Mystic Forest)*

| Nama Aset | URL / Sumber | Alasan Penolakan |
|---|---|---|
| `polyhaven.com/a/castle_wall` *(entri awal di shortlist)* | URL tidak akurat (bukan slug aset spesifik) | Diganti ke aset terverifikasi `castle_wall_slates` dan `castle_brick_01`. |
| **`Soldier.glb`** (Three.js Examples / Mixamo) | https://github.com/mrdoob/three.js/blob/dev/examples/models/gltf/Soldier.glb | Meski ringan (~11.400 tris, `.glb` dengan `Idle`/`Walk`/`Run`), kostum tentara modern **tidak sesuai** dengan dunia fantasi *Mystic Forest* DENZ BATTLE ARENA (hanya cadangan teknis sementara jika dibutuhkan, bukan aset final). |
| **Woman Medieval Knight With Sword** (`@ufrestudio`) | Sketchfab (`ufrestudio`) | Bergaya *stylized / low-poly cartoon-style* — tidak memenuhi standar manusia realistis. |
| **Ancient Ruins** (`@c3posw01`) | Sketchfab (`c3posw01`) | Bergaya *stylized* — tidak seragam dengan material photogrammetry realistis. |
| **Khronos `RiggedFigure` & `Fox`** | `KhronosGroup/glTF-Sample-Assets` | Aset sampel teknis/low-poly untuk pengujian loader, bukan aset produksi realistis. |
| **Ready Player Me Avatars** | Layanan publik dihentikan | Tidak realistis & lisensi historisnya `CC BY-NC-SA` (non-komersial tanpa kontrak khusus). |

---

### D. BELUM DAPAT DIVERIFIKASI *(Tautan, nama model, pembuat, & lisensi CC-BY 4.0 ada — namun preview visual 3D, ukuran file, & kelengkapan klip animasi WAJIB diperiksa langsung di browser)*

| Kategori | Nama Aset & Pembuat | URL Terverifikasi | Polygon Count | Lisensi & Kewajiban Atribusi | Hal yang Belum Dapat Diverifikasi Tanpa Browser WebGL |
|---|---|---|---|---|---|
| Bangunan | **Medieval Stone Bridge** oleh **Sereib** | https://sketchfab.com/3d-models/medieval-stone-bridge-88f6d803e0a8433b91b83ea8af17c46a | **~374.400 tris** / 189.600 verts (1.200+ bata) | **CC Attribution (CC-BY 4.0)** — Wajib cantumkan kredit **Sereib** (komersial diizinkan) | Ukuran unduhan `.glb`, resolusi tekstur, & inspeksi visual WebGL; **catatan Android:** 374,4k tris terlalu berat sehingga jika lolos visual, tetap wajib di-decimate ke ≤ 35k tris. |
| Naga Boss | **Animated Dragon v2** oleh **klrxyz** | https://sketchfab.com/3d-models/animated-dragon-v2-777640243e8a4a5893d142d7653202e0 | **500.000 tris** / 250.000 verts | **CC Attribution (CC-BY 4.0)** — Wajib cantumkan kredit **klrxyz** (komersial diizinkan) | Tampilan visual (realistis vs stylized), daftar klip animasi (`Fly`, `Roar`, `FireBreath`), resolusi tekstur, & ukuran `.glb`; **catatan Android:** 500k tris wajib decimate berat ke ≤ 45k tris. |
| Naga Boss | **Dragon** oleh **simoslay** | https://sketchfab.com/3d-models/dragon-9b935d2127234676be451c890280eb4c | **38.000 tris** / 19.400 verts | **CC Attribution (CC-BY 4.0)** — Wajib cantumkan kredit **simoslay** (komersial diizinkan) | Ketersediaan rig/animasi, tampilan visual (realistis vs stylized), resolusi tekstur, & ukuran `.glb`. |
| Naga Boss | **dragon** oleh **eddy animations (`@cstrdgr`)** | https://sketchfab.com/3d-models/dragon-454c517c24f64d008bb467a9cf062b9a | **21.100 tris** / 10.800 verts | **CC Attribution (CC-BY 4.0)** — Wajib cantumkan kredit **@cstrdgr / eddy animations** (komersial diizinkan) | Tampilan visual (realistis vs stylized), daftar animasi, resolusi tekstur, & ukuran `.glb`. |

---

## 3. ASET YANG MASIH `BELUM TERSEDIA`

Sesuai aturan agar **tidak mengganti dengan aset low-poly** hanya demi melengkapi daftar, kategori berikut tetap dinyatakan **`BELUM TERSEDIA`**:

1. **Hero Pria & Hero Wanita Fantasi Realistis (`.glb` siap unduh langsung):** **`BELUM TERSEDIA`** *(Gunakan pipeline MPFB2 + Mixamo di Bagian 2.B atau pengadaan/komisi terverifikasi).*
2. **Monster — Forest Guardian (Animasi Lengkap, Gaya Realistis):** **`BELUM TERSEDIA`**.
3. **Kastil Fantasi Realistis (Latar Belakang Utama Referensi):** **`BELUM TERSEDIA`**.
4. **Reruntuhan Pilar & Kuil Kuno Realistis:** **`BELUM TERSEDIA`**.
5. **Portal Ajaib Realistis (Event Gift Portal):** **`BELUM TERSEDIA`** *(Kandidat terbaik: rakit archway batu di Blender memakai tekstur CC0 `castle_wall_slates`/`rock_wall_13` + shader pusaran energi Three.js).*

---

## 4. Rekomendasi Keputusan Sebelum Tahap 3

1. **Tahap Pengadaan Gelombang 1 (Tanpa Risiko Lisensi):** Anda dapat menyetujui pengunduhan & optimasi aset **CC0** di bagian **2.A** (`fern_02`, 9 set tekstur PBR 1K, 2 HDRI 1K) dan **2.B** (batu, pohon setelah decimate LOD, peti harta karun).
2. **Verifikasi Browser Manual oleh Anda:** Buka 4 tautan Sketchfab di bagian **2.D** (`Medieval Stone Bridge`, `Animated Dragon v2`, `Dragon`, `dragon`) untuk memastikan gaya visualnya realistis (bukan low-poly/kartun) dan mencatat ukuran `.glb` serta animasi yang tersedia.
3. **Pembuatan / Kurasi Karakter & Monster:** Tentukan apakah karakter **Hero Pria & Wanita** akan dibuat melalui pipeline **MPFB2 + Mixamo**, atau menggunakan sumber komersial lain pilihan Anda, serta pengadaan model **Forest Guardian** & **Kastil Fantasi**.
