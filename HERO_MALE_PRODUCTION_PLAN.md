# HERO MALE PRODUCTION PLAN — DENZ REALM (TAHAP 3B-1: HERO PRIA REALISTIC CINEMATIC)

**Proyek:** DENZ REALM — **DENZ BATTLE ARENA**  
**Karakter Target:** **Hero Pria — Realistic Fantasy Adventurer** (Karakter Utama Host & Player Male)  
**Standar Kualitas:** Setara game PC/console modern (*Realistic 3D Cinematic* sesuai Master Visual Reference)  
**Pipeline Resmi:** **MPFB2 / MakeHuman** + **Blender 4.2+** + **Adobe Mixamo** + **Pedang CC-BY** -> `.glb` untuk **Three.js `0.167.1` (`GLTFLoader` + `DRACOLoader` + `AnimationMixer`)**  
**Status Tahap:** Rencana Produksi Lengkap (Pra-Pembuatan di Blender). **Belum ada aset yang diunduh** dan **belum ada kode game/renderer/UI/backend yang diubah**.

---

## 1. Konsep Desain Visual Lengkap — Hero Pria (*Aeron / Denz Vanguard*)

Mengacu langsung pada panel **1, 2, 3, 5, dan 8** pada Master Visual Reference:
- **Identitas & Siluet:** Pria dewasa muda (usia ~24–28 tahun), tinggi proporsional **1,78 m** (perbandingan kepala-tubuh realistis `1 : 7,5–8`), bahu atletis tegap, postur siap tempur yang elegan dan heroik (bukan *bodybuilder* kartun dan bukan proporsi *chibi/anime*).
- **Wajah, Kulit & Ekspresi Alami:**
  - Struktur tulang pipi tegas, rahang terdefinisi, hidung proporsional, bibir alami, dan dagu tegap; garis ekspresi mikro (alis serius/fokus, lipatan nasolabial halus).
  - Tekstur kulit manusia realistis dengan pori-pori halus (*micro-normal map*), variasi rona (*subsurface-like tint* hangat pada telinga, hidung, dan pipi), serta kekasaran (*roughness*) berbeda antara dahi/hidung (sedikit berminyak ~0,42) dan pipi (~0,55).
  - **Mata Realistis:** Bola mata terpisah dengan *iris texture* gelap/biru baja berdetail serat, pantulan kornea (*clearcoat / low roughness ~0,05*), kelopak mata berlapis, alis tebal alami, dan bulu mata (*alpha mask*).
- **Rambut Realistis (Layered Hair Cards):**
  - Gaya rambut petualang modern-fantasi: potongan *textured swept-back / layered dark hair* (sesuai karakter pria utama di panel 3 & 5 Master Visual Reference).
  - Menggunakan **layered hair cards** bertekstur helai rambut + *alpha clip* + *anisotropic/roughness sheen*, **bukan** helm blok geometris padat.
- **Palet Warna & Kostum (Serasi dengan Identitas DENZ BATTLE ARENA):**
  - **Dominan:** Kulit cokelat-arang gelap (`Leather037` / `Leather034`) & hitam pekat (`Leather026`), dipadukan tunik/kain biru-navy tua (`Fabric030` yang di-tint navy gelap).
  - **Aksen Logam & Energi:** Gesper, paku keling (*rivets*), pelindung bahu ringan (*pauldron trim*), dan bilah pedang memakai baja perak terpoles (`Metal049`) + kuningan gelap (`Metal034`), ditambah aksen jahitan (*stitching*) dan strap kulit di dada/pinggang.
- **Presentasi & Pencahayaan Sinematik:**
  - Dioptimalkan untuk PMREM HDRI (`forest_slope_1k.hdr` / `meadow_1k.hdr`) + *key directional sun light* bersudut rendah (*rim light* biru-emas pada bahu, rambut, dan tepi bilah pedang agar karakter terpisah tajam dari latar Mystic Forest).

---

## 2. Rincian Komponen Model, Pakaian, Rambut, Armor & Perlengkapan

Target total polygon Hero Pria adalah **28.000–35.000 triangles** (menjaga detail wajah, jari tangan, dan siluet baju tetap sinematik tanpa melampaui kapasitas WebView Android) + **2.300 triangles** pedang terpisah.

| No | Komponen | Detail Desain & Fungsi Visual | Estimasi Polygon | Resolusi & Material PBR |
|---|---|---|---|---|
| 1 | **Kepala, Leher & Lengan/Tangan Terlihat** | Anatomi wajah penuh, telinga realistis, tangan **5 jari terpisah** lengkap dengan buku jari & kuku *(bagian badan yang tertutup penuh oleh pakaian dihapus agar tidak tembus/clipping dan menghemat polycount)* | 10.500 – 12.500 tris | **2K WebP** (`BaseColor`, `Normal`, `ORM`) |
| 2 | **Mata, Alis, Bulu Mata & Gigi** | Bola mata terpisah (kornea + iris), strip bulu mata & alis alpha-clipped, baris gigi dalam mulut untuk animasi teriak/serang | 2.000 – 2.800 tris | **1K WebP** (kornea roughness ~0,05) |
| 3 | **Rambut Realistis (Hair Cards)** | 3 lapisan *hair cards* (base cap gelap, mid-layer volume, outer wispy strands) untuk rambut pria bertekstur dinamis | 3.200 – 4.500 tris | **1K WebP** (`Alpha Clip` threshold `0.5`, `DoubleSide`) |
| 4 | **Jaket / Armor Kulit Fantasi & Pelindung Bahu** | Rompi/jaket kulit berkerah tinggi berlapis (*layered leather gambeson/pauldrons*) dengan detail jahitan tepi (*double-stitching*), lipatan siku, & pelindung bahu asimetris | 5.000 – 6.500 tris | **2K/1K WebP Atlas** (`BaseColor`, `Normal`, `ORM`) |
| 5 | **Kain Petualang (Tunik, Celana & Ekor Jubah Pendek)** | Tunik dalam bertekstur tenunan kain, celana petualang berlipat alami di lutut, & *half-cape / coat tails* bagian belakang *(seperti panel 5 referensi)* | 3.200 – 4.200 tris | Gabung ke **Atlas Pakaian 2K/1K WebP** |
| 6 | **Sabuk Ganda, Kantong Kulit & Gesper Logam** | 2 sabuk menyilang di pinggang + sarung pedang (*scabbard*) di pinggul kiri, kantong kulit kecil, dan gesper logam berukir | 1.800 – 2.400 tris | Gabung ke **Atlas Pakaian** (logam `Metalness = 0.85–1.0`) |
| 7 | **Sarung Tangan Kulit & Pelindung Lengan (*Bracers*)** | Sarung tangan kulit bertali dengan ujung jari bebas/setengah atau penuh + *leather forearm bracers* berpaku keling logam | 1.400 – 1.800 tris | Gabung ke **Atlas Pakaian** |
| 8 | **Sepatu Bot Petualang Kulit Tinggi** | Sepatu bot selutut ber-sol tebal, lipatan pergelangan kaki, strap kulit, & pelindung tulang kering | 1.600 – 2.200 tris | Gabung ke **Atlas Pakaian** |
| 9 | **Pedang Fantasi (*Objek Terpisah*)** | Bilah baja tempa dengan ukiran/alur (*fuller*), *crossguard* logam, & gagang lilitan kulit | **2.300 tris** | **1K WebP** terpisah (`fantasy_sword.glb`) |
| **TOTAL** | **Hero Pria (`hero_male_adventurer.glb`) + Pedang** | **Siap `GLTFLoader` + `AnimationMixer` (<= 5 Draw Call)** | **~28.700 – 34.900 tris** *(+ 2.300 pedang)* | **Draco + WebP (Target file ~4,0–5,5 MB)** |

---

## 3. Sumber Setiap Aset & Audit Lisensi

| Komponen | Sumber Resmi | Tautan Resmi Terverifikasi | Lisensi & Kewajiban |
|---|---|---|---|
| **Software Pembuatan & Optimasi** | Blender 4.2+ & Extension MPFB2 | https://extensions.blender.org/add-ons/mpfb/ | **GPLv3** (kode tool; output model 100% milik developer untuk komersial) |
| **Base Tubuh, Wajah, Mata, Gigi, Alis, Rambut Dasar** | MakeHuman System Assets (`makehuman_system_assets`) | http://static.makehumancommunity.org/assets/assetpacks.html | **CC0 1.0 Public Domain** (komersial bebas tanpa atribusi) |
| **Material Kulit Armor, Sabuk, Bot & Sarung Tangan** | ambientCG (`Leather037`, `Leather034`, `Leather026`) | https://ambientcg.com/view?id=Leather037 <br> https://ambientcg.com/view?id=Leather034 <br> https://ambientcg.com/view?id=Leather026 | **CC0 1.0 Public Domain** (komersial bebas tanpa atribusi) |
| **Material Kain Tunik, Celana & Coat Tails** | ambientCG (`Fabric061`, `Fabric030`) | https://ambientcg.com/view?id=Fabric061 <br> https://ambientcg.com/view?id=Fabric030 | **CC0 1.0 Public Domain** (komersial bebas tanpa atribusi) |
| **Material Logam Gesper, Paku Keling & Trim Armor** | ambientCG (`Metal049`, `Metal034`) | https://ambientcg.com/view?id=Metal049 <br> https://ambientcg.com/view?id=Metal034 | **CC0 1.0 Public Domain** (komersial bebas tanpa atribusi) |
| **Pedang Fantasi (Objek Terpisah)** | Sketchfab — `Fantasy Sword` oleh **Mikołaj Michalak (`Nillusion`)** | https://sketchfab.com/3d-models/fantasy-sword-7283bf4ef98544c688d67280d52b3149 | **CC Attribution (CC-BY 4.0)** — Komersial OK; **WAJIB cantumkan kredit `Mikołaj Michalak (Nillusion)`** |
| **Auto-Rig Humanoid & 6 Animasi Tempur** | Adobe Mixamo (`mixamorig:*` 65-joint) | https://www.mixamo.com/ | **Adobe Mixamo Royalty-Free** — Komersial OK asal **di-bake menjadi `.glb` di dalam APK** (dilarang distribusi file mentah) |

> **Aturan Tambahan Pakaian/Rambut MPFB2:** Jika mengambil item pakaian/rambut dari *User-Contributed Repository* (`http://www.makehumancommunity.org/`), wajib memeriksa metadata masing-masing item — **hanya** pilih yang berlisensi `CC0` atau `CC-BY` (jangan gunakan item `CC-NC`). Alternatif paling bersih: sculpt/model armor kulit, sabuk, sarung tangan, bot, & *hair cards* langsung di Blender di atas base mesh CC0 MPFB2 menggunakan tekstur ambientCG CC0.

---

## 4. Tahapan Pembuatan Detail di Blender (Step-by-Step)

### Tahap A — Pembentukan Manusia Realistis di MPFB2
1. Buka Blender 4.2+, aktifkan addon **MPFB2** dan muat paket **MakeHuman System Assets (CC0)**.
2. Pada tab **New Human**: pilih gender **Male**, usia dewasa muda (~25 tahun), tinggi **1,78 m**, massa otot seimbang/atletis, dan atur proporsi wajah realistis (rahang tegas, tulang pipi natural, tidak berlebihan).
3. Terapkan **Skin (realistic human pores)**, **Eyes (high-detail cornea/iris)**, **Eyebrows**, **Eyelashes**, dan **Teeth/Tongue**.
4. Jalankan konversi ke mesh standar siap-edit (pertahankan *shape keys* yang sudah di-*bake*, lalu gunakan **Multi-Resolution / Sculpt** ringan bila perlu mempertegas lipatan kelopak mata, jembatan hidung, dan buku jari tangan).

### Tahap B — Modeling Kostum Adventurer, Hair Cards & Material PBR
5. **Hair Cards:** Buat *scalp cap* dasar, lalu susun 3 lapisan *curved quad strips* untuk rambut *swept-back* dengan UV map terarah ke tekstur helai rambut + alpha. Set material ke **`Alpha Clip`** (threshold `0.5`, `Double-Sided` aktif di glTF) agar bebas glitch Z-sorting di Three.js.
6. **Pakaian & Armor Kulit:**
   - Buat tunik dalam + celana + *coat tails* (`Shrinkwrap` / *Solidify* tipis + lipatan kain realistis di Sculpt Mode).
   - Buat jaket/armor kulit bertali, *shoulder leather pauldron*, 2 sabuk pinggang, *leather bracers*, sarung tangan, dan sepatu bot tinggi.
   - Tambahkan **detail jahitan (*stitching*)**, gesper logam (`Metal034` / `Metal049`), dan tali kulit (*straps*) pada high-poly detail lalu **bake ke Normal Map** agar hemat polygon!
7. **Culling Bagian Tubuh Tertutup:** Hapus/sembunyikan poligon kulit torso dan kaki yang tertutup permanen oleh baju/sepatu bot (sisakan tumpang tindih ~2 cm di leher, pergelangan tangan, dan pinggiran armor agar tidak bocor saat animasi).

### Tahap C — Retopology, UV Atlas & Texture Baking (1K–2K)
8. Optimalkan seluruh mesh sehingga total gabungan berada di **28.000–35.000 tris** (pastikan *edge loops* pada bahu, siku, pinggul, dan lutut tetap bersih untuk deformasi tulang).
9. Susun 2–3 UV Atlas utama:
   - **Atlas 1 (`Mat_HeroMale_SkinEyes`, 2K WebP):** Wajah, leher, tangan, & detail pori kulit.
   - **Atlas 2 (`Mat_HeroMale_Gear`, 2K/1K WebP):** Armor kulit, kain tunik, sabuk, gesper logam, sarung tangan, & sepatu bot.
   - **Atlas 3 (`Mat_HeroMale_Hair`, 1K WebP):** Hair cards + alis + bulu mata (*Alpha Clip*).
10. Bake **BaseColor (sRGB)**, **Normal Map (OpenGL, Y+, Linear)**, dan **ORM Packed Texture (`R = Ambient Occlusion`, `G = Roughness`, `B = Metallic`)** ke **Principled BSDF** standar glTF.

### Tahap D — Auto-Rig Mixamo & Penggabungan 6 Animasi (NLA)
11. Siapkan versi ekspor sementara **T-Pose FBX** bersih (`Apply All Transforms`, `1 unit = 1 meter`, normal mengarah keluar), upload ke **https://www.mixamo.com/**.
12. Tempatkan marker auto-rig (dagu, pergelangan tangan, siku, lutut, selangkangan) hingga terbentuk skeleton **65-joint (`mixamorig:*`)**.
13. Unduh **1 base T-Pose FBX (`With Skin`)** + **6 animasi FBX (`Without Skin`, 30 FPS, `In Place = ON` untuk semua gerak):**
    - `Idle` (`Sword and Shield Idle`)
    - `Walk` (`Sword and Shield Walk` — *In Place ON*)
    - `Run` (`Sword and Shield Run` — *In Place ON*)
    - `Jump` (`Sword and Shield Jump`)
    - `Attack` (`Sword And Shield Slash`)
    - `Defend` (`Sword And Shield Block`)
14. Di Blender, impor base FBX (*With Skin*), lalu perbaiki *weight paint* bila ada rambut, mata, atau jubah belakang yang bergeser (ikat mata/alis/rambut ke `mixamorig:Head`; atur transisi lembut tulang `Spine` -> `UpperLeg` pada ekor kain).
15. Impor 6 FBX animasi (*Without Skin*), **hapus translasi horizontal X/Z pada `mixamorig:Hips`** (sisakan gerak vertikal Y untuk `Jump` dan ayunan pinggul alami), lalu dorong masing-masing ke **NLA Track** dengan nama persis: `Idle`, `Walk`, `Run`, `Jump`, `Attack`, `Defend`.

### Tahap E — Penyiapan Pedang Terpisah (`fantasy_sword.glb`)
16. Impor `Fantasy Sword` (`Nillusion`, CC-BY 4.0), atur panjang total realistis (~1,05 m), letakkan titik origin `(0,0,0)` tepat di tengah gagang (*grip*), konversi tekstur ke **1K WebP**, dan ekspor terpisah sebagai `fantasy_sword.glb` untuk dipasang pada bone **`mixamorigRightHand`** / **`mixamorig:RightHand`** di Three.js.

---

## 5. Checklist Pemeriksaan Kualitas Sebelum Ekspor `.glb`

Seluruh poin di bawah ini **WAJIB LULUS** sebelum file `.glb` dinyatakan siap masuk ke `app/src/main/assets/arena/models/characters/`:

### 5.1 Kualitas Visual & Anatomi (Cinematic Check)
- [ ] Proporsi tubuh & wajah terlihat seperti manusia dewasa realistis (tidak berkepala besar, tidak kartun/anime).
- [ ] Mata memiliki kilau kornea nyata (tidak mati/flat) dan tidak bergeser dari rongga mata saat animasi `Attack`/`Jump`.
- [ ] Hair cards tidak mengalami artefak transparansi terbalik saat kamera berputar 360° (menggunakan `Alpha Clip`, bukan `Alpha Blend`).
- [ ] Kulit armor, kain, & logam memperlihatkan kontras PBR jelas di bawah pencahayaan HDRI (logam memantulkan cahaya, kulit bertekstur pori/jahitan, kain terlihat matte).

### 5.2 Geometri, Skala & Rigging
- [ ] Total triangle count Hero Pria berada pada rentang **25.000 – 35.000 tris** (`fantasy_sword.glb` terpisah ~2.300 tris).
- [ ] Tidak ada *non-manifold geometry*, *flipped normals*, atau *z-fighting* antara baju dan kulit di bawahnya.
- [ ] `Scale = (1, 1, 1)` dengan tinggi karakter **~1,78 meter**, menghadap **+Z**, kaki menapak tepat di `Y = 0.0`.
- [ ] Bone tangan kanan (`mixamorigRightHand` atau `mixamorig:RightHand`) terverifikasi bersih untuk socket pedang.

### 5.3 Animasi & Optimasi Three.js / Android
- [ ] Ke-6 klip bernama tepat: **`Idle`**, **`Walk`**, **`Run`**, **`Jump`**, **`Attack`**, **`Defend`**.
- [ ] Klip `Walk` & `Run` berputar mulus (*seamless loop*) dan **tetap di tempat (`In Place`)** tanpa bergeser maju di koordinat dunia.
- [ ] Tekstur dikemas ke **1K–2K WebP**, channel **ORM** terpasang benar (`Roughness` di Green, `Metallic` di Blue, `AO` di Red).
- [ ] Ekspor `.glb` menggunakan **Draco Mesh Compression** (total target ukuran file `hero_male_adventurer.glb` **<= 5,5 MB**).
- [ ] Lulus uji muat di **glTF Validator** tanpa error fatal dan siap dimuat `GLTFLoader` + `AnimationMixer` pada `three_poc` nanti.
