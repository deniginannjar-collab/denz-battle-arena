# ASSET MANIFEST — DENZ REALM (DENZ BATTLE ARENA: MYSTIC FOREST)

**Tahap:** Tahap 2 — Manifest dan Pengadaan Aset 3D Realistis  
**Target Bioma:** Mystic Forest (sesuai Master Visual Reference)  
**Target Renderer:** Three.js `0.167.1` + `GLTFLoader` di `Arena3DWebView` (APK Offline-Ready via `WebViewAssetLoader`)  
**Status Dokumen:** Siap direview sebelum masuk Tahap 3 (Integrasi Model & Pipeline Loader)

---

## 1. Hasil Audit Folder `app/src/main/assets/` Saat Ini

Sebelum Tahap 2:
- `app/src/main/assets/` hanya berisi subfolder `arena/` dengan **9 file JS/HTML**:
  - Renderer Legacy (tetap dipertahankan): `index.html`, `engine.js`, `characters.js`, `math3d.js`, `meshes.js`, `terrain.js`, `textures.js`
  - Isolated Three.js POC (Tahap 1): `three_poc.html`, `three_poc.js`
- **Belum ada satupun** file `.glb`, `.gltf`, tekstur PBR (`.webp`/`.ktx2`), maupun `.hdr` realistis yang terpasang.

Struktur folder target yang **sudah disiapkan pada Tahap 2** (tanpa menghapus/memindah renderer lama):
```text
app/src/main/assets/arena/
├── models/
│   ├── asset_manifest.json
│   ├── README.txt
│   ├── characters/
│   ├── creatures/
│   ├── environment/
│   └── props/
└── textures/
    ├── README.txt
    ├── pbr/
    └── hdri/
```

---

## 2. Daftar Aset 3D & Material Realistis (Per Kategori)

> **Catatan Kepatuhan Lisensi:**  
> - **Poly Haven** & **ambientCG**: Seluruh aset berlisensi **CC0 1.0 Public Domain** (komersial penuh, tanpa atribusi wajib).  
> - **MakeHuman / MPFB2**: Mesh inti & rig default berlisensi **CC0 1.0**, namun aset baju/rambut pihak ketiga tetap harus diperiksa per item.  
> - **Adobe Mixamo**: Bebas royalti untuk game komersial **dengan syarat** model & animasi di-bake/kemas ke dalam build aplikasi (`.glb` terbundel di APK), dilarang mendistribusikan ulang sebagai asset pack mentah.  
> - **Sketchfab**: Lisensi **berbeda per kreator/model** (CC0, CC-BY 4.0, CC-BY-NC, atau Standard). Setiap item dari Sketchfab berstatus **`perlu verifikasi`** hingga kreator & atribusi finalnya diverifikasi sebelum diunduh.  
> - **Ready Player Me**: Layanan web/cloud publiknya telah dihentikan pasca-akuisisi dan secara historis memakai lisensi non-komersial (`CC BY-NC-SA`) tanpa kontrak enterprise — **tidak dipakai** sebagai default komersial.

### A. Karakter Pemain & Peserta Multiplayer (Manusia 3D Realistis)

| Nama Aset | Format File | Sumber Resmi | URL Sumber | Lisensi | Izin Penggunaan Komersial | Ketersediaan Animasi | Perkiraan Ukuran File | Status |
|---|---|---|---|---|---|---|---|---|
| **Hero Pria Adventurer** (Host / Player Male, gaya jaket/armor fantasi realistis) | `.glb` (Draco + 1K WebP) | MakeHuman / MPFB2 (Mesh) + Adobe Mixamo (Rig & Animasi) | `http://www.makehumancommunity.org/` & `https://www.mixamo.com/` | CC0 1.0 (Core Mesh MPFB2) + Adobe Mixamo Royalty-Free (wajib bake dalam APK) | **Ya** (komersial di dalam game build; dilarang jual ulang file mentah) | Ya — ekspor/retarget `Idle`, `Walk`, `Run`, `Jump`, `Attack`, `Defend` | ~4.5 MB | `perlu verifikasi` (butuh ekspor Blender/Mixamo & cek aset armor) |
| **Hero Wanita Adventurer** (Player Female) | `.glb` (Draco + 1K WebP) | MakeHuman / MPFB2 (Mesh) + Adobe Mixamo (Rig & Animasi) | `http://www.makehumancommunity.org/` & `https://www.mixamo.com/` | CC0 1.0 (Core Mesh MPFB2) + Adobe Mixamo Royalty-Free | **Ya** (wajib bake dalam APK) | Ya — `Idle`, `Walk`, `Run`, `Jump`, `Attack`, `Defend` | ~4.5 MB | `perlu verifikasi` |
| **Variasi Peserta Multiplayer** (Ally/Supporter Skins) | `.glb` (shared rig + material variant) | MakeHuman / MPFB2 + Blender Retarget | `https://github.com/makehumancommunity/mpfb2` | CC0 1.0 (Core); cek tiap pakaian/rambut tambahan | **Ya** (jika semua bagian pakai CC0/Mixamo) | Ya — berbagi skeleton/klip `Idle`, `Walk`, `Run`, `Jump`, `Attack`, `Defend` | ~3.5 MB | `perlu verifikasi` |
| **Referensi Teknis Rigging glTF** *(hanya untuk uji pipeline loader, bukan karakter final)* | `.gltf` / `.glb` | KhronosGroup glTF-Sample-Assets (`RiggedFigure`) | `https://github.com/KhronosGroup/glTF-Sample-Assets/tree/main/Models/RiggedFigure` | CC-BY 4.0 | **Ya** (dengan atribusi) | Ya (1 klip test skinning) | ~0.3 MB | `belum tersedia` (opsional uji loader) |

---

### B. Monster & Naga (Musuh & Boss Event)

| Nama Aset | Format File | Sumber Resmi | URL Sumber | Lisensi | Izin Penggunaan Komersial | Ketersediaan Animasi | Perkiraan Ukuran File | Status |
|---|---|---|---|---|---|---|---|---|
| **Forest Guardian** (Monster Hutan / Mossy Golem) | `.glb` | Sketchfab (Filter: *Downloadable* + *Animated* + *CC Attribution* / *CC0*) | `https://sketchfab.com/search` | CC-BY 4.0 atau CC0 *(wajib cek halaman model individual)* | **Ya** (jika CC0 / CC-BY 4.0, sertakan atribusi) | Wajib ada: `Idle`, `Walk`, `Attack`, `Hit`, `Death` | ~5.0 MB | `perlu verifikasi` |
| **Shadow Dragon Boss** (Boss Naga Event Gift) | `.glb` | Sketchfab (Filter: *Downloadable* + *Animated* + *CC Attribution* / *CC0*) | `https://sketchfab.com/search` | CC-BY 4.0 atau CC0 *(wajib cek halaman model individual)* | **Ya** (jika CC0 / CC-BY 4.0, sertakan atribusi) | Wajib ada: `Idle`, `Fly`, `Roar`, `FireBreath`, `WingAttack`, `Death` | ~7.5 MB | `perlu verifikasi` |

---

### C. Pohon (Realistic Mystic Forest)

| Nama Aset | Format File | Sumber Resmi | URL Sumber | Lisensi | Izin Penggunaan Komersial | Ketersediaan Animasi | Perkiraan Ukuran File | Status |
|---|---|---|---|---|---|---|---|---|
| **Pohon Daun Lebar 02** (`tree_small_02`) | `.glb` (LOD0 + LOD1 + alpha card daun) | Poly Haven | `https://polyhaven.com/a/tree_small_02` | CC0 1.0 Public Domain | **Ya** (tanpa atribusi wajib) | Tidak (sway angin via vertex shader Three.js) | ~4.0 MB (setelah optimasi mobile) | `belum tersedia` |
| **Pohon Pinus Hutan 01** (`pine_tree_01`) | `.glb` (LOD0 + LOD1) | Poly Haven | `https://polyhaven.com/a/pine_tree_01` | CC0 1.0 Public Domain | **Ya** | Tidak (sway angin via shader) | ~3.8 MB | `belum tersedia` |

---

### D. Vegetasi (Rumput, Semak, Pakis)

| Nama Aset | Format File | Sumber Resmi | URL Sumber | Lisensi | Izin Penggunaan Komersial | Ketersediaan Animasi | Perkiraan Ukuran File | Status |
|---|---|---|---|---|---|---|---|---|
| **Pakis & Semak Hutan** (`fern_02`) | `.glb` (InstancedMesh) | Poly Haven | `https://polyhaven.com/a/fern_02` | CC0 1.0 Public Domain | **Ya** | Tidak (wind shader) | ~1.5 MB | `belum tersedia` |
| **Rumpun Rumput Realistis** *(alpha foliage blades + instancing)* | `.glb` + `.webp` | Poly Haven / Custom foliage card berbasis tekstur CC0 | `https://ambientcg.com/view?id=Grass001` | CC0 1.0 Public Domain | **Ya** | Tidak (wind sway vertex shader) | ~0.8 MB | `belum tersedia` |

---

### E. Batu & Tebing

| Nama Aset | Format File | Sumber Resmi | URL Sumber | Lisensi | Izin Penggunaan Komersial | Ketersediaan Animasi | Perkiraan Ukuran File | Status |
|---|---|---|---|---|---|---|---|---|
| **Set Batu Alam Berlumut 01** (`rock_moss_set_01`) | `.glb` | Poly Haven | `https://polyhaven.com/a/rock_moss_set_01` | CC0 1.0 Public Domain | **Ya** | Tidak | ~2.8 MB | `belum tersedia` |
| **Set Batu Alam Berlumut 02** (`rock_moss_set_02`) | `.glb` | Poly Haven | `https://polyhaven.com/a/rock_moss_set_02` | CC0 1.0 Public Domain | **Ya** | Tidak | ~2.6 MB | `belum tersedia` |
| **Batu Besar & Tebing** (`boulder_01`) | `.glb` | Poly Haven | `https://polyhaven.com/a/boulder_01` | CC0 1.0 Public Domain | **Ya** | Tidak | ~3.2 MB | `belum tersedia` |

---

### F. Terrain & Air (Sungai)

| Nama Aset | Format File | Sumber Resmi | URL Sumber | Lisensi | Izin Penggunaan Komersial | Ketersediaan Animasi | Perkiraan Ukuran File | Status |
|---|---|---|---|---|---|---|---|---|
| **Terrain Lembah Mystic Forest** (Heightmap + Splatmap multi-layer) | `.glb` atau `.webp` heightmap | Custom heightmap + material PBR `ambientCG` | `https://ambientcg.com/view?id=Ground037` | CC0 1.0 Public Domain | **Ya** | Tidak | ~2.0 MB | `belum tersedia` |
| **Sungai Realistis** (Permukaan Air Reflektif + Normal Flow) | `.webp` normal map + GLSL Shader Three.js | Custom Three.js Water Shader + `ambientCG` water/surface maps | `https://ambientcg.com/` | CC0 1.0 Public Domain | **Ya** | Ya (UV flow & riak shader waktu nyata) | ~0.8 MB | `belum tersedia` |

---

### G. Bangunan, Jembatan, Reruntuhan & Props Interaktif

| Nama Aset | Format File | Sumber Resmi | URL Sumber | Lisensi | Izin Penggunaan Komersial | Ketersediaan Animasi | Perkiraan Ukuran File | Status |
|---|---|---|---|---|---|---|---|---|
| **Peti Harta Karun** (`treasure_chest`) | `.glb` | Poly Haven | `https://polyhaven.com/a/treasure_chest` | CC0 1.0 Public Domain | **Ya** | Ya setelah rigging engsel tutup (`Open`/`Close`) di Blender | ~2.2 MB | `belum tersedia` |
| **Jembatan Batu Sungai** | `.glb` | Sketchfab (*CC-BY/CC0*) + tekstur `rock_wall_13` Poly Haven | `https://polyhaven.com/a/rock_wall_13` & `https://sketchfab.com/search` | CC0 (tekstur) / CC-BY 4.0 atau CC0 (mesh, cek item) | **Ya** (jika CC0/CC-BY) | Tidak | ~3.5 MB | `perlu verifikasi` |
| **Reruntuhan Pilar & Kuil Kuno** | `.glb` | Sketchfab (*CC-BY/CC0*) + tekstur `castle_wall` Poly Haven | `https://polyhaven.com/a/castle_wall` & `https://sketchfab.com/search` | CC0 (tekstur) / CC-BY 4.0 atau CC0 (mesh, cek item) | **Ya** (jika CC0/CC-BY) | Tidak | ~4.0 MB | `perlu verifikasi` |
| **Kastil Fantasi** *(Latar belakang utama sesuai Master Visual Reference)* | `.glb` (far LOD) | Sketchfab (*CC-BY/CC0*) + tekstur `castle_wall` Poly Haven | `https://polyhaven.com/a/castle_wall` & `https://sketchfab.com/search` | CC-BY 4.0 atau CC0 (cek item) | **Ya** (jika CC0/CC-BY) | Tidak | ~8.0 MB | `perlu verifikasi` |
| **Portal Ajaib** *(Event Gift Portal)* | `.glb` + vortex shader | Sketchfab (Stone Archway *CC-BY/CC0*) + Three.js Shader | `https://sketchfab.com/search` | CC-BY 4.0 atau CC0 (cek item) | **Ya** (jika CC0/CC-BY) | Ya (shader pusaran energi) | ~2.0 MB | `perlu verifikasi` |

---

### H. Tekstur PBR (Permukaan Realistis 1K–2K WebP)

| Nama Aset | Format File | Sumber Resmi | URL Sumber | Lisensi | Izin Penggunaan Komersial | Ketersediaan Animasi | Perkiraan Ukuran File | Status |
|---|---|---|---|---|---|---|---|---|
| **Grass 001** (Rumput Hutan) | `.webp` (Color, Normal, Roughness, AO) | ambientCG | `https://ambientcg.com/view?id=Grass001` | CC0 1.0 Public Domain | **Ya** | Tidak | ~1.2 MB | `belum tersedia` |
| **Ground 037** (Tanah Hutan Lembap) | `.webp` (Color, Normal, Roughness, AO) | ambientCG | `https://ambientcg.com/view?id=Ground037` | CC0 1.0 Public Domain | **Ya** | Tidak | ~1.2 MB | `belum tersedia` |
| **Moss 002** (Lumut Tebal) | `.webp` (Color, Normal, Roughness, AO) | ambientCG | `https://ambientcg.com/view?id=Moss002` | CC0 1.0 Public Domain | **Ya** | Tidak | ~1.2 MB | `belum tersedia` |
| **Bark 015** (Kulit Kayu Pohon) | `.webp` (Color, Normal, Roughness, AO) | ambientCG | `https://ambientcg.com/view?id=Bark015` | CC0 1.0 Public Domain | **Ya** | Tidak | ~1.2 MB | `belum tersedia` |
| **PavingStones 070** (Jalan Batu Setapak) | `.webp` (Color, Normal, Roughness, AO) | ambientCG | `https://ambientcg.com/view?id=PavingStones070` | CC0 1.0 Public Domain | **Ya** | Tidak | ~1.2 MB | `belum tersedia` |
| **Rock 030** (Batu Tebing) | `.webp` (Color, Normal, Roughness, AO) | ambientCG | `https://ambientcg.com/view?id=Rock030` | CC0 1.0 Public Domain | **Ya** | Tidak | ~1.2 MB | `belum tersedia` |
| **Castle Wall** (Dinding Kastil) | `.webp` (Color, Normal, Roughness, AO) | Poly Haven | `https://polyhaven.com/a/castle_wall` | CC0 1.0 Public Domain | **Ya** | Tidak | ~1.4 MB | `belum tersedia` |
| **Rock Wall 13** (Batu Jembatan & Reruntuhan) | `.webp` (Color, Normal, Roughness, AO) | Poly Haven | `https://polyhaven.com/a/rock_wall_13` | CC0 1.0 Public Domain | **Ya** | Tidak | ~1.4 MB | `belum tersedia` |

---

### I. HDRI (Pencahayaan Lingkungan & Refleksi PBR)

| Nama Aset | Format File | Sumber Resmi | URL Sumber | Lisensi | Izin Penggunaan Komersial | Ketersediaan Animasi | Perkiraan Ukuran File | Status |
|---|---|---|---|---|---|---|---|---|
| **Forest Slope** (`forest_slope_1k.hdr`) | `.hdr` (1K equirectangular) | Poly Haven | `https://polyhaven.com/a/forest_slope` | CC0 1.0 Public Domain | **Ya** | Tidak | ~1.8 MB | `belum tersedia` |
| **Meadow** (`meadow_1k.hdr`) | `.hdr` (1K equirectangular) | Poly Haven | `https://polyhaven.com/a/meadow` | CC0 1.0 Public Domain | **Ya** | Tidak | ~1.8 MB | `belum tersedia` |

---

## 3. Estimasi Anggaran Memori & Ukuran APK (Android Target)

- **Target total aset tahap awal Mystic Forest (setelah kompresi Draco + WebP 1K):** ~55–65 MB.
- **Batas keamanan GPU WebView Android:**
  - Resolusi tekstur PBR di-downscale ke **1K (`1024x1024`)** untuk HP Android dan **2K hanya opsional untuk hero/castle** agar VRAM tidak meluap.
  - HDRI menggunakan versi **1K `.hdr`** untuk PMREM environment lighting Three.js.
  - Pohon, pakis, rumput, dan batu menggunakan **`THREE.InstancedMesh`** + LOD jarak pandang pada Tahap 4.

---

## 4. Rencana Tindak Lanjut (Menunggu Persetujuan Anda)

1. **Pengadaan / Ekspor Aset Terverifikasi:**
   - Unduh aset CC0 Poly Haven & ambientCG (pohon, pakis, batu, treasure chest, tekstur PBR, HDRI) lalu optimalkan ke `.glb` Draco + `.webp` 1K.
   - Siapkan karakter pria & wanita via **MakeHuman/MPFB2 + Adobe Mixamo** lalu ekspor ke `.glb` lengkap dengan klip `Idle`, `Walk`, `Run`, `Jump`, `Attack`, `Defend`.
   - Pilih model individual berlisensi jelas (**CC0** atau **CC-BY 4.0** dengan teks atribusi) dari Sketchfab untuk **Forest Guardian**, **Shadow Dragon**, **Stone Bridge**, **Ancient Ruins**, **Fantasy Castle**, dan **Magic Portal**.
2. **Tahap 3 (Setelah Disetujui):**
   - Membangun `GLTF` Asset Manager + `DRACOLoader` + `RGBELoader` dan memuat karakter realistis beserta animasi di `Arena3DWebView` tanpa menyentuh HUD, joystick, atau backend.
