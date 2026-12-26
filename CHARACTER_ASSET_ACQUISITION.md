# CHARACTER ASSET ACQUISITION — DENZ REALM (TAHAP 3A: PERSIAPAN HERO REALISTIS)

**Proyek:** DENZ REALM — **DENZ BATTLE ARENA**  
**Pipeline Disetujui:** **MPFB2 (MakeHuman Plugin for Blender)** + **Adobe Mixamo (Rig & 6 Animasi)** + **Pedang Fantasi CC-BY**  
**Target Desain:** *Realistic 3D Cinematic Humanoid Fantasy Adventurer* (Hero Pria & Hero Wanita serasi — **bukan** low-poly, anime, kartun, atau chibi)  
**Target Runtime:** Three.js `0.167.1` (`GLTFLoader` + `DRACOLoader` + `AnimationMixer`) di `Arena3DWebView` Android  
**Status Saat Ini:** Dokumen persiapan & spesifikasi pengadaan selesai; **belum ada file aset biner yang diunduh atau diintegrasikan** ke proyek.

---

## 1. Daftar Aset Dasar yang Diperlukan (Hero Pria & Hero Wanita)

Agar wajah, mata, hidung, mulut, proporsi tubuh, tangan (5 jari terpisah), rambut, kulit, serta perlengkapan petualang (armor kulit, kain, sabuk, sarung tangan, sepatu bot) tampil realistis secara konsisten antara Hero Pria dan Hero Wanita:

| Komponen | Peruntukan | Sumber Resmi | Tautan Resmi | Format Sumber | Perkiraan Ukuran Unduhan | Lisensi & Status Komersial | Status File Saat Ini |
|---|---|---|---|---|---|---|---|
| **MPFB2 Add-on** (Blender 4.2+) | Generator manusia realistis di Blender | Blender Extensions / MakeHuman Community | https://extensions.blender.org/add-ons/mpfb/ & http://static.makehumancommunity.org/mpfb.html | `.zip` extension Blender | ~15–25 MB *(tergantung versi rilis)* | **GPLv3** untuk kode add-on; **output karakter 100% milik Anda** | `Belum diunduh` *(butuh Blender desktop)* |
| **MakeHuman System Assets** *(Wajib Pertama)* | Base mesh manusia realistis, kulit dasar, mata realistis, gigi, lidah, alis, bulu mata, proxy mesh | MakeHuman Static Asset Packs | http://static.makehumancommunity.org/assets/assetpacks.html | `.zip` asset pack (`makehuman_system_assets`) | Ratusan MB *(bervariasi per paket di halaman resmi)* | **CC0 1.0 Public Domain** (Komersial bebas, tanpa atribusi) | `Belum diunduh` |
| **MakeHuman CC0 Hair & Clothing Packs** | Rambut realistis pria & wanita, celana/kemeja/bot dasar (di-retekstur PBR) | MakeHuman Asset Packs & Community Repository | http://static.makehumancommunity.org/assets/assetpacks.html & http://www.makehumancommunity.org/ | `.zip` / `.mhclo` + `.mhmat` | Bervariasi per pack | Pack resmi **CC0 1.0**; item kontribusi user wajib cek **CC0 / CC-BY** *(tolak CC-NC)* | `Belum diunduh` *(perlu kurasi item kostum fantasi)* |
| **Tekstur PBR Armor Kulit, Kain & Logam** | Memberi detail nyata jahitan kulit, tenunan kain, & gesper logam pada sabuk, armor, sarung tangan, sepatu bot | ambientCG (rekomendasi `Leather`, `Fabric`, `Metal` 1K–2K) | https://ambientcg.com/ *(pilih item spesifik CC0 seperti kategori Leather/Fabric/Metal)* | `.zip` (Color, Normal, Roughness, AO) | ~9–35 MB per material (1K–2K) | **CC0 1.0 Public Domain** (Komersial bebas) | `Belum diunduh` |
| **Pedang Fantasi (Objek Terpisah)** | Senjata utama yang dipasang pada tangan kanan Hero Pria & Wanita | Sketchfab (`Fantasy Sword` oleh **Mikołaj Michalak / Nillusion**) | https://sketchfab.com/3d-models/fantasy-sword-7283bf4ef98544c688d67280d52b3149 | `.glb` / `.gltf` (PBR 4K -> downscale **1K WebP**) | Perlu verifikasi di halaman unduh *(sangat ringan: **2.300 tris / 1.200 verts**)* | **CC Attribution (CC-BY 4.0)** — Komersial OK dengan kredit `Mikołaj Michalak (Nillusion)` | `Belum diunduh` |
| **Auto-Rig & 6 Klip Animasi Humanoid** | Skeleton humanoid + `Idle`, `Walk`, `Run`, `Jump`, `Attack`, `Defend` | Adobe Mixamo | https://www.mixamo.com/ | **FBX Binary** (base T-pose *With Skin*; animasi *Without Skin* ~150–600 KB/klip) | ~1–4 MB total 6 klip FBX | **Adobe Mixamo Royalty-Free** — Komersial OK asal di-bake ke `.glb` di APK *(dilarang distribusi file mentah)* | `Belum diekspor` *(butuh login Adobe ID)* |

---

## 2. Target Visual & Anggaran Optimasi Android (25.000–35.000 Tris)

Agar karakter terlihat **sinematik realistis** sekaligus berjalan stabil (30–60 FPS) bersama 5–10 pemain multiplayer di WebView Android:

### 2.1 Rincian Anggaran Polygon Per Karakter
| Bagian Mesh Karakter | Target Triangle Count | Catatan Kualitas Realistis |
|---|---|---|
| **Kepala, Wajah & Tubuh Terlihat** *(kulit tersembunyi di bawah baju dihapus/alpha-masked)* | 10.000 – 13.000 tris | Topologi wajah mempertahankan ekspresi mata, hidung, bibir, & rahang realistis; tangan memiliki 5 jari penuh untuk genggaman pedang. |
| **Mata, Alis, Bulu Mata & Gigi** | 2.000 – 3.000 tris | Menggunakan material kornea mengilap (`roughness` rendah) dan kartu alpha bulu mata agar tidak terlihat seperti boneka. |
| **Rambut Realistis** *(Hair Cards dengan Alpha PBR)* | 3.000 – 4.500 tris | Gunakan *layered hair cards* bertekstur helai rambut + Normal Map, **bukan** blok rambut solid low-poly. |
| **Armor Kulit, Kain Jubah/Tunik, Sabuk, Sarung Tangan, Sepatu Bot** | 10.000 – 14.500 tris | Detail pelindung bahu kulit, ikat pinggang/gesper logam, lipatan kain, dan jahitan bot di-bake ke Normal Map. |
| **TOTAL PER KARAKTER (`hero_male` / `hero_female`)** | **25.000 – 35.000 tris** | Sesuai batas Android; dikompresi **Draco** saat ekspor `.glb` (estimasi **~3,5–5,5 MB/file**). |
| **Pedang Fantasi (`fantasy_sword.glb` terpisah)** | **2.300 tris** | Dimuat terpisah (instanced/reused untuk semua pemain). |

### 2.2 Standar Tekstur PBR (1K–2K WebP)
- **Wajah, Mata & Kulit:** **2K (2048×2048)** untuk target perangkat High/Medium (atau **1K** untuk paket dasar APK ringan), berisi `BaseColor` (sRGB), `Normal` (OpenGL, linear), `ORM` (channel R = AO, G = Roughness, B = Metallic), dan `Subsurface` tint/specular halus agar kulit manusia tidak tampak seperti plastik.
- **Pakaian Armor Kulit, Kain & Logam:** **1K–2K WebP** (dibake menjadi 1–2 material atlas agar *draw call* per karakter tetap ≤ 4–6 draw call).
- **Pedang:** Downscale dari 4K ke **1K (1024×1024) WebP**.

---

## 3. Verifikasi Kompatibilitas Rig Mixamo untuk Kedua Karakter

Kedua karakter (Hero Pria & Hero Wanita) akan menggunakan struktur tulang **Mixamo 65-Joint Humanoid Skeleton** (`mixamorig:*`), yang 100% kompatibel dengan `THREE.SkinnedMesh` dan `THREE.AnimationMixer` di Three.js `0.167.1`:

1. **Persiapan Mesh di MPFB2 Sebelum Upload ke Mixamo:**
   - Jalankan **`Operations -> Animation -> Reduced Doll`** pada MPFB2 atau gabungkan mesh pakaian + badan ke pose **T-Pose** bersih tanpa *shape keys* yang masih aktif dan hapus bone bantu MPFB2 sebelum ekspor FBX ke Mixamo.
   - Pastikan **berat kulit (*skin weights*) pada mata, alis, bulu mata, gigi, dan rambut** terikat sempurna ke tulang kepala (`mixamorig:Head`) setelah proses *auto-rigging* di Mixamo.
2. **Normalisasi Skala & Root Motion:**
   - Mixamo mengekspor FBX dalam satuan **sentimeter** (`scale 0.01`). Di Blender, lakukan **`Apply Scale`** sehingga tinggi Hero Pria (~1,78 m) dan Hero Wanita (~1,68 m) memakai **1 unit = 1 meter** sesuai standar koordinat Three.js/glTF.
   - Pada animasi berjalan/lari, **WAJIB mencentang `"In Place"`** di Mixamo (dan membersihkan keyframe translasi X/Z pada bone `Hips` jika masih tersisa) agar karakter tidak melompat kembali ke titik asal saat loop di Three.js.

---

## 4. Daftar Klip Animasi Wajib (`AnimationMixer`)

Seluruh klip diunduh dari perpustakaan **Adobe Mixamo** dalam format **FBX Binary (*Without Skin*)** dan digabung melalui **Blender NLA Editor** ke dalam 1 `.glb` masing-masing karakter:

| Nama Klip Final di `.glb` | Kata Kunci Pencarian Resmi Mixamo | Pengaturan Ekspor Mixamo | Mode Pemutaran di `AnimationMixer` |
|---|---|---|---|
| **`Idle`** | `Sword and Shield Idle` *(alternatif: `Standing Idle`)* | `In Place`: N/A, `With Skin`: Base T-Pose terpisah | `LoopRepeat`, crossFade `0.25s` |
| **`Walk`** | `Sword and Shield Walk` *(atau `Walking Guard`)* | **`In Place` = WAJIB ON**, *Without Skin* | `LoopRepeat`, crossFade `0.2s` |
| **`Run`** | `Sword and Shield Run` *(atau `Running Combat`)* | **`In Place` = WAJIB ON**, *Without Skin* | `LoopRepeat`, crossFade `0.2s` |
| **`Jump`** | `Sword and Shield Jump` *(atau `Combat Jump`)* | `In Place`: ON, *Without Skin* | `LoopOnce` (`clampWhenFinished = true`) |
| **`Attack`** | `Sword And Shield Slash` *(atau `One Handed Sword Attack`)* | `In Place`: ON, *Without Skin* | `LoopOnce`, kembali ke `Idle`/`Run` |
| **`Defend`** | `Sword And Shield Block` *(atau `Shield Block`)* | `In Place`: ON, *Without Skin* | `LoopRepeat` / `LoopOnce` saat tombol Defend ditahan |

---

## 5. Arsitektur Pemasangan Pedang Sebagai Objek Terpisah (Bone Socket)

Pedang **tidak** digabung permanen ke mesh kulit karakter, melainkan dimuat sebagai file terpisah (`arena/models/props/fantasy_sword.glb`) dan dipasang langsung ke **bone tangan kanan** pada runtime Three.js:

1. **Penyiapan Origin Pedang di Blender:**
   - Posisikan titik origin (`0, 0, 0`) `fantasy_sword.glb` tepat pada **tengah gagang (*grip*)** pedang, dengan sumbu bilah menghadap lurus mengikuti sumbu lokal tangan (+Y / +Z yang seragam).
2. **Alur Pemasangan pada `GLTFLoader` + `AnimationMixer`:**
   - Muat `hero_male_adventurer.glb` / `hero_female_adventurer.glb` ke `scene` dan inisialisasi `new THREE.AnimationMixer(characterScene)`.
   - Cari bone tangan kanan di dalam hierarki skeleton:
     ```js
     const rightHandBone =
       character.getObjectByName('mixamorigRightHand') ||
       character.getObjectByName('mixamorig:RightHand') ||
       character.getObjectByName('RightHand');
     ```
     *(Catatan: Blender glTF exporter kadang menghapus titik dua `:` sehingga menjadi `mixamorigRightHand`; pengecekan fallback memastikan socket tetap ketemu).*
   - Buat node `THREE.Group()` bernama `weaponSocketRight`, tambahkan ke `rightHandBone`, lalu masukkan `sword.scene.clone()` ke `weaponSocketRight` dengan fine-tuning rotasi/posisi lokal agar pas di genggaman jari.
3. **Keuntungan Teknis:**
   - Pedang otomatis mengikuti seluruh ayunan `Attack`, posisi bertahan `Defend`, dan gerak lari `Run`.
   - Ukuran APK hemat (1 file `fantasy_sword.glb` dapat dipakai oleh Host dan semua peserta multiplayer).
   - Mudah mengganti jenis pedang atau menyalakan efek partikel/glow saat skill atau Gift diaktifkan.

---

## 6. Alur Langkah Pembuatan End-to-End (Siap Eksekusi Tahap Pengadaan)

1. **Blender + MPFB2 (Authoring Mesh & Material):**
   - Instal addon MPFB2 + `MakeHuman System Assets` (CC0).
   - Bentuk proporsi wajah & tubuh **Hero Pria** dan **Hero Wanita** yang realistis & serasi.
   - Pasang rambut cards, armor kulit, kain petualang, sabuk, sarung tangan, dan sepatu bot CC0/PBR.
   - Optimasi geometri ke **25.000–35.000 tris** dan bake tekstur PBR ke atlas **1K–2K**.
2. **Adobe Mixamo (Rigging & 6 Animasi):**
   - Ekspor T-Pose FBX bersih -> upload ke `mixamo.com` untuk *auto-rigging* (`mixamorig:*`).
   - Unduh base FBX (*With Skin*) + 6 klip animasi (*Without Skin*, **In Place = ON**).
3. **Blender NLA Merge & Ekspor `.glb`:**
   - Impor base FBX + 6 klip animasi, samakan skala ke meter (`1.0`), hapus root motion XZ, beri nama NLA tracks persis (`Idle`, `Walk`, `Run`, `Jump`, `Attack`, `Defend`).
   - Ekspor menjadi `hero_male_adventurer.glb` dan `hero_female_adventurer.glb` dengan **Draco compression** + **WebP 1K/2K textures** untuk target `app/src/main/assets/arena/models/characters/`.
4. **Siapkan `fantasy_sword.glb`:**
   - Unduh `Fantasy Sword` (`Nillusion`, CC-BY 4.0), atur origin pada gagang, turunkan tekstur 4K ke **1K WebP**, ekspor ke `app/src/main/assets/arena/models/props/fantasy_sword.glb` dan catat kredit atribusi resmi.

---

## 7. Kendala Saat Ini (Transparan Sebelum Pengadaan)

1. **Lingkungan Build Kontainer:** Lingkungan terminal ini tidak memiliki aplikasi GUI **Blender**, addon **MPFB2**, maupun sesi login akun **Adobe ID Mixamo**; karena itu file `.blend`/`.fbx`/`.glb` belum dapat digenerate atau diunduh otomatis di sini.
2. **Kurasi Baju & Rambut Fantasi di MPFB2:** Paket *System Assets* bawaan MakeHuman lebih banyak berisi pakaian kasual/modern; pembuatan/penyesuaian armor kulit, sabuk, sarung tangan, dan sepatu bot bergaya *fantasy adventurer* memerlukan pemodelan/penyesuaian di Blender menggunakan material PBR CC0 atau pemilihan aset komunitas MakeHuman yang **benar-benar terverifikasi CC0/CC-BY** (tanpa klausa `CC-NC`).
3. **Atribusi CC-BY 4.0:** Jika menggunakan `Fantasy Sword` oleh Mikołaj Michalak (`Nillusion`), aplikasi wajib menampilkan kredit pembuat di layar *Credits / About* saat tahap integrasi nanti.
