# HERO MALE PRODUCTION READINESS — DENZ REALM (TAHAP 3B-2)

**Proyek:** DENZ REALM — **DENZ BATTLE ARENA**  
**Dokumen Acuan:** `/HERO_MALE_PRODUCTION_PLAN.md`  
**Status Pemeriksaan:** Audit kesiapan lingkungan kerja, akses sumber resmi, lisensi, kebutuhan authoring Blender, dan pembagian kerja Komputer vs Android selesai. **Belum ada aset yang diunduh** dan **belum ada kode/renderer/konfigurasi yang diubah**.

---

## 1. Hasil Pemeriksaan Lingkungan Kerja Saat Ini (Fakta Teknis Jujur)

| Komponen / Tool | Status di Lingkungan Kontainer Ini | Hasil Verifikasi Nyata | Implikasi Produksi |
|---|---|---|---|
| **Blender (Desktop / CLI)** | **BELUM TERSEDIA** | `which blender` -> `NOT FOUND`; tidak ada `~/.config/blender` | Seluruh authoring mesh 3D, sculpt, UV, texture baking, & ekspor `.glb` **wajib dikerjakan di komputer (Windows/macOS/Linux desktop) dengan Blender GUI**. |
| **Addon MPFB2** | **BELUM TERSEDIA** | Sumber resmi `https://extensions.blender.org/add-ons/mpfb/` dan `http://static.makehumancommunity.org/mpfb.html` terverifikasi **HTTP 200** (dapat diakses), tetapi belum terpasang karena tidak ada Blender. | Diinstal langsung di dalam Blender 4.2+ pada komputer kerja. |
| **MakeHuman System Assets & Packs** | **SUMBER TERVERIFIKASI DAPAT DIAKSES (Belum Diunduh)** | `http://static.makehumancommunity.org/assets/assetpacks.html` dan sub-halaman pack mengembalikan **HTTP 200**. | Paket zip CC0 siap diunduh di komputer kerja saat memulai produksi. |
| **Adobe Mixamo** | **PERLU LOGIN BROWSER** | `https://www.mixamo.com/` mengembalikan **HTTP 200**, tetapi membutuhkan login **Adobe ID** secara interaktif di browser. | Proses *auto-rig* dan unduh 6 FBX animasi dikerjakan lewat browser di komputer. |
| **ambientCG (Tekstur PBR Kulit/Kain/Logam)** | **DIBLOKIR/TIMEOUT DARI KONTAINER (`HTTP 000ERR`)** | Uji `curl` ke `ambientcg.com` dari kontainer server gagal (`HTTP 000ERR`, proteksi bot/jaringan). | Unduh melalui browser komputer, **atau** gunakan **Poly Haven Textures** (`https://polyhaven.com/textures`, terverifikasi **HTTP 200**, CC0) sebagai sumber cadangan terakses penuh. |
| **Sketchfab (`Fantasy Sword` — Nillusion)** | **PERLU VERIFIKASI BROWSER (`HTTP 404` pada `curl`)** | Probe `curl` ke `https://sketchfab.com/3d-models/fantasy-sword-7283bf4ef98544c688d67280d52b3149` mengembalikan **HTTP 404** (indikasi blokir bot Sketchfab pada `curl` atau URL harus dicek manual di browser). | Wajib dibuka langsung di browser komputer untuk konfirmasi unduhan `.glb` + kredit `Mikołaj Michalak`, atau disiapkan cadangan pedang CC0 buatan Blender. |
| **Toolchain Android & Runtime Uji (`DENZ REALM`)** | **SUDAH TERSEDIA** | Android SDK, Gradle, Python `3.11.2`, Node `v22.24.0` + `npx`, serta `Arena3DWebView` + `Three.js 0.167.1` (`GLTFLoader` + `three_poc`) sudah aktif di proyek. | Proyek Android siap menampung dan memvalidasi `.glb` saat nanti masuk tahap integrasi. |

---

## 2. Daftar Komponen yang Benar-Benar Dapat Diperoleh & Audit Lisensi

Hasil pemeriksaan langsung pada indeks resmi MakeHuman (`http://static.makehumancommunity.org/assets/assetpacks.html`) dan sumber lainnya:

| Komponen | Paket / Sumber Spesifik | Tautan Resmi | Ukuran / Catatan | Lisensi Terverifikasi | Izin Komersial | Status |
|---|---|---|---|---|---|---|
| **Base Tubuh, Mata, Alis, Bulu Mata, Gigi** | `makehuman_system_assets` | http://static.makehumancommunity.org/assets/assetpacks/makehuman_system_assets.html | **267 MB** (berisi mata detail, alis, bulu mata, base mesh & proxy) | **CC0 1.0 Public Domain** | **Ya** (bebas tanpa atribusi) | Dapat diunduh, belum diunduh |
| **Tekstur Kulit Manusia Realistis** | `skins01` *(dan `skins02`/`skins03` bila perlu)* | http://static.makehumancommunity.org/assets/assetpacks/skins01.html | **99 MB** (kulit pria/wanita fotorealistis) | **CC0 1.0 Public Domain** | **Ya** (bebas tanpa atribusi) | Dapat diunduh, belum diunduh |
| **Sarung Tangan Hero** | `gloves01` (`culturalibre_hero-heroine_gloves_1..4`) | http://static.makehumancommunity.org/assets/assetpacks/gloves01.html | Ringan (berisi 4 varian sarung tangan Hero/Heroine) | **CC0 1.0 Public Domain** | **Ya** (bebas tanpa atribusi) | Dapat diunduh, belum diunduh |
| **Sepatu & Bot Dasar** | `shoes01` | http://static.makehumancommunity.org/assets/assetpacks/shoes01.html | **79 MB** (sepatu & bot dasar) | **CC0 / Cek per item di pack** | **Ya** (verifikasi item terpilih di halaman pack) | Dapat diunduh, perlu pilih model bot & re-tekstur PBR |
| **Celana / Atasan Dasar** | `pants01` / `shirts01` | http://static.makehumancommunity.org/assets/assetpacks/pants01.html | **20 MB** (`pants01`) | **Cek per item di halaman pack** | Umumnya CC0 (verifikasi item terpilih) | Dapat dipakai sebagai dasar celana/tunik sebelum di-sculpt & re-tekstur |
| **Peralatan Hero** | `equipment01` | http://static.makehumancommunity.org/assets/assetpacks/equipment01.html | **17 MB** | **CC0 1.0 Public Domain** | **Ya** | Dapat diunduh (opsional) |
| **Rambut Bawaan `hair01`** | `hair01` | http://static.makehumancommunity.org/assets/assetpacks/hair01.html | **PERINGATAN:** Deskripsi resmi tertulis *"mostly low-poly and stylized hair"* | — | — | **TIDAK DIPAKAI** untuk produksi utama — rambut wajib dibuat/disempurnakan pakai **hair cards realistis di Blender** |
| **Material PBR Kulit, Kain & Logam** | **ambientCG** (`Leather037`, `Fabric030`, `Metal049`, `Metal034`) **atau Poly Haven Textures** | https://ambientcg.com/view?id=Leather037 & https://polyhaven.com/textures | ~9–35 MB per material (1K–2K) | **CC0 1.0 Public Domain** | **Ya** (bebas tanpa atribusi) | `polyhaven.com` HTTP 200; `ambientcg.com` via browser komputer |
| **Pedang Fantasi** | `Fantasy Sword` (`Nillusion`) *atau* Sculpt Pedang CC0 di Blender | https://sketchfab.com/3d-models/fantasy-sword-7283bf4ef98544c688d67280d52b3149 | 2.300 tris (Sketchfab) | **CC-BY 4.0** *(Sketchfab)* / **CC0** *(jika dibuat di Blender)* | **Ya** (wajib kredit jika pakai Sketchfab CC-BY) | **Perlu verifikasi manual di browser** karena `curl` mengembalikan 404 |
| **Skeleton & 6 Animasi** | Adobe Mixamo (`Idle`, `Walk`, `Run`, `Jump`, `Attack`, `Defend`) | https://www.mixamo.com/ | ~1–4 MB total 6 klip FBX | **Adobe Mixamo Royalty-Free** | **Ya** (wajib baked dalam `.glb` di APK, dilarang distribusi file mentah) | Membutuhkan login Adobe ID di browser |

---

## 3. Bagian yang Wajib Dibuat atau Disempurnakan di Blender

Meskipun base mesh MPFB2 sangat kuat untuk proporsi anatomi, **6 bagian krusial berikut tidak bisa langsung dipakai mentah** dan **wajib dibuat atau disempurnakan di Blender** agar setara game PC/console modern:

1. **Wajah (*Face & Eyes*):**
   - Menyesuaikan bentuk rahang, tulang pipi, hidung, kelopak mata, dan ekspresi natural dewasa Hero Pria di MPFB2.
   - Menambahkan peta normal pori kulit + memisahkan material kornea (`roughness ~0,05`) dengan iris beresolusi tinggi serta bulu mata alpha agar tatapan mata hidup.
2. **Rambut (*Realistic Hair Cards*):**
   - Karena paket `hair01` MakeHuman mayoritas *low-poly/stylized*, rambut pria **wajib dibuat ulang menggunakan layered hair cards** (3–4 ribu tris) bertekstur helai rambut + `Alpha Clip` (`alphaMode: "MASK"`, `DoubleSide`) agar realistis dan bebas glitch Z-sorting di Three.js.
3. **Armor Kulit & Kain Petualang (*Outfit, Stitching, Buckles*):**
   - MakeHuman tidak menyediakan set armor kulit fantasi siap pakai dengan jahitan & gesper setara game AAA.
   - Wajib dimodelkan/di-sculpt di Blender di atas base mesh: jaket/rompi armor kulit berlapis, pelindung bahu (*pauldrons*), *coat tails* kain navy, 2 sabuk kulit bersilang, sarung pedang, dan paku keling/gesper logam; lalu dipadukan dengan PBR `Leather/Fabric/Metal` (CC0) dan di-bake ke **UV Atlas 1K–2K + Normal Map + ORM**.
4. **Tangan (*Hands & Gauntlets*):**
   - Memastikan topologi 5 jari penuh bebas cacat lipatan di persendian, menambahkan *leather bracers* & sarung tangan (`gloves01` yang disempurnakan detail jahitannya), serta memverifikasi *weight paint* jari dan posisi socket `mixamorigRightHand`.
5. **Sepatu (*Boots*):**
   - Mengambil bentuk dasar dari `shoes01` atau memodelkan bot kulit tinggi selutut dengan sol bergerigi, strap, dan lipatan kulit pergelangan kaki agar menyatu dengan celana tanpa *mesh clipping*.
6. **Pedang (*Fantasy Sword*):**
   - Jika memakai `Fantasy Sword` (`Nillusion`), perlu pengecekan halaman Sketchfab di browser, penurunan tekstur ke **1K WebP**, penyesuaian panjang (~1,05 m), dan pemindahan titik origin `(0,0,0)` tepat ke tengah gagang. Jika tautan Sketchfab bermasalah, pedang realistis (~2.500 tris) dapat dimodelkan langsung di Blender menggunakan material `Metal049`/`Leather037` (CC0) tanpa ketergantungan pihak ketiga.

---

## 4. Urutan Pekerjaan Produksi (Pembagian Komputer vs Perangkat Android)

### Fase I — Komputer Kerja (Browser + Blender GUI + MPFB2 + Mixamo)
1. **Unduh & Instal Tools:** Pasang Blender 4.2+, addon MPFB2 (`extensions.blender.org/add-ons/mpfb/`), lalu unduh paket CC0 `makehuman_system_assets` (267 MB), `skins01` (99 MB), `gloves01`, `shoes01`, dan material PBR CC0 (`Poly Haven` / `ambientCG`).
2. **Authoring Karakter di Blender:** Bentuk Hero Pria 1,78 m di MPFB2 -> bangun *hair cards* realistis -> sculpt & model armor kulit, kain, sabuk, gesper, sarung tangan, bot -> culling kulit tertutup -> retopo total ke **28.000–35.000 tris**.
3. **Baking PBR Atlas (1K–2K):** Bake `BaseColor`, `Normal (OpenGL)`, dan `ORM` (`R=AO, G=Roughness, B=Metallic`).
4. **Rigging & 6 Animasi di Mixamo (`mixamo.com`):** Login Adobe ID -> upload T-Pose FBX -> auto-rig `mixamorig:*` -> unduh base FBX (*With Skin*) + 6 klip (`Idle`, `Walk`, `Run`, `Jump`, `Attack`, `Defend` *Without Skin*, `In Place = ON`).
5. **Finalisasi NLA & Ekspor `.glb`:** Impor kembali ke Blender -> perbaiki *weight paint* mata/rambut/armor -> normalisasi skala meter (`1.0`) & hapus drift XZ `Hips` -> susun 6 NLA tracks -> ekspor `hero_male_adventurer.glb` (Draco + WebP) dan `fantasy_sword.glb` terpisah.

### Fase II — Validasi Pra-Integrasi (Komputer / Proyek Android)
6. **Validasi Struktur glTF:** Periksa file `.glb` dengan glTF Validator (nama klip animasi, nama bone `mixamorigRightHand`, jumlah tris, dan ukuran file <= 5,5 MB).
7. **Uji Render Target Android (Pada Tahap Integrasi Nanti):** Uji muat di perangkat Android fisik / emulator melalui `Arena3DWebView` untuk memastikan 30–60 FPS, tanpa OOM WebView, dan tampilan pencahayaan PBR/HDRI sesuai standar sinematik. *(Baru dilakukan setelah Tahap 3B disetujui untuk masuk integrasi).*

---

## 5. Ringkasan Jujur Kesiapan Saat Ini

- **Sudah Tersedia & Terverifikasi:** Rencana produksi teknis lengkap (`HERO_MALE_PRODUCTION_PLAN.md`), jalur sumber resmi MakeHuman (`HTTP 200`), Mixamo (`HTTP 200`), Poly Haven (`HTTP 200`), serta infrastruktur Android WebView + Three.js `0.167.1` + `GLTFLoader` di proyek.
- **Belum Tersedia di Lingkungan Kontainer Ini:** Blender GUI, addon MPFB2 terpasang, file zip MakeHuman/PBR terunduh, sesi login Adobe Mixamo, dan file model `.glb` Hero Pria maupun Pedang.
- **Butuh Tindakan di Komputer / Browser Anda:** Menjalankan fase Blender + MPFB2 + Mixamo (atau menyediakan mesin dengan Blender GUI + akun Mixamo) serta mengecek halaman Sketchfab `Fantasy Sword` di browser (atau memilih opsi pembuatan pedang CC0 di Blender).
