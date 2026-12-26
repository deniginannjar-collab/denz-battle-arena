# HERO GLB INTEGRATION REPORT — DENZ REALM (TAHAP 3C: AVATURN HERO PRIA)

**Proyek:** DENZ REALM — **DENZ BATTLE ARENA**  
**Tahap:** 3C — Uji Muat & Integrasi Awal Karakter Avaturn (`.glb`) ke Three.js `0.167.1`  
**Status Integrasi Kode:** **SIAP / TERPASANG DI `three_poc`**  
**Status File Biner `hero_male.glb`:** **MENUNGGU PENEMPATAN FILE ASLI OLEH ANDA** (`app/src/main/assets/models/hero_male.glb`)

---

## 1. Lokasi Penyimpanan Offline & Resolusi WebView

| Parameter | Nilai |
|---|---|
| **Lokasi File Utama (Wajib)** | `app/src/main/assets/models/hero_male.glb` |
| **Lokasi Fallback (Otomatis Dicek)** | `app/src/main/assets/arena/models/characters/hero_male.glb` |
| **URL Offline WebView (`ArenaWebAssetResolver`)** | `https://appassets.androidplatform.net/assets/models/hero_male.glb` |
| **MIME Type Terdaftar** | `model/gltf-binary` *(bebas CORS `file://`, berjalan 100% offline dari APK)* |

> **Catatan:** Folder `/app/src/main/assets/models/` beserta panduan singkat `README.txt` telah disiapkan. Jika file belum diletakkan, `three_poc` tetap berjalan aman tanpa crash dan menampilkan status `LETAKKAN hero_male.glb -> assets/models/` (tanpa mengganti dengan karakter geometri primitif).

---

## 2. Implementasi pada `three_poc.js` (`Three.js 0.167.1`)

1. **`GLTFLoader` + Pencahayaan PBR Offline:**
   - Memuat file biner `.glb` lewat `fetch(..., { cache: 'no-cache' })` + `GLTFLoader.parse(...)` sambil mencatat ukuran buffer (`heroBytes`) dan waktu muat (`heroLoadMs`).
   - Menambahkan procedural `PMREMGenerator` environment (`scene.environment`) + hemisphere light + directional sun shadow (`bias = -0.0005`, `normalBias = 0.02`) + rim light agar material PBR tertanam (`baseColor`, `normal`, `ORM`, `ao`) pada Avaturn `.glb` tampil natural dan berdimensi.
2. **Bayangan, Skala Proporsional & Posisi Lantai:**
   - Setiap sub-mesh (`avaturn_body`, `avaturn_hair_0`, `avaturn_shoes_0`, `avaturn_look_0`) otomatis mengaktifkan **`castShadow = true`** dan **`receiveShadow = true`**.
   - Menggunakan `THREE.Box3` untuk menskalakan karakter secara seragam tepat menjadi **tinggi `1,78 m`**, lalu menggeser `heroRoot.position.y -= scaledBox.min.y` agar telapak kaki menapak tepat di **`Y = 0`**.
3. **Kerangka `AnimationMixer` & Deteksi Daftar Bone:**
   - Menginisialisasi `heroMixer = new THREE.AnimationMixer(heroRoot)` dan memperbarui `heroMixer.update(dt)` di setiap frame `animate()`.
   - Menelusuri seluruh `Bone` & `SkinnedMesh.skeleton.bones`, lalu mencetak daftar lengkap ke console log:
     - `[DenzThreePOC][HeroMeshes]` (daftar mesh & kanal tekstur PBR terdeteksi)
     - `[DenzThreePOC][HeroBounds]` (tinggi asli vs hasil skala `1,78 m` & `minY = 0.0000`)
     - `[DenzThreePOC][HeroBones]` + `console.table(state.heroBones)` (indeks, nama bone, dan parent bone)
     - `[DenzThreePOC][HeroAnimations]` (klip animasi tertanam bila ada; jika `0 clips`, `AnimationMixer` tetap siap menerima klip Mixamo pada tahap animasi berikutnya).
   - Juga menyediakan `window.DenzArena.getHeroRigInfo()` dan memperluas `window.DenzArena.getStatus()` untuk inspeksi langsung via Android WebView / DevTools.
4. **Placeholder Socket Tangan Kanan (`weaponSocketRight`):**
   - Mencari tulang tangan kanan dengan urutan prioritas: `RightHand`, `mixamorigRightHand`, `mixamorig:RightHand`, `Hand_R`, `hand_r`, `Bip01_R_Hand` (plus regex fallback non-jari `/right.?hand|hand.?_?r$/i`).
   - Membuat `THREE.Group()` bernama **`weaponSocketRight`** (`position(0, 0.04, 0.02)`) dan menempelkannya ke bone tangan kanan (`rightHandBone.add(weaponSocketRight)`), siap dipasangi pedang fantasi pada tahap berikutnya.

---

## 3. Hasil Uji Teknis & Status Saat Ini

| Jenis Pemeriksaan | Hasil Nyata | Keterangan |
|---|---|---|
| **Validasi Sintaks ES Module (`three_poc.js`)** | **LULUS (`JS_SYNTAX_OK`)** | Diuji dengan `node --check` pada Node `v22.24.0`. |
| **Kompilasi Proyek Android (`compile_applet`)** | **LULUS (`Build succeeded`)** | Tidak ada error resource, assets, maupun Kotlin. |
| **Unit & Robolectric Test (`./gradlew :app:testDebugUnitTest`)** | **LULUS (`BUILD SUCCESSFUL`)** | Seluruh pengujian termasuk cek `ArenaWebAssetResolver` (`model/gltf-binary`), `GLTFLoader`, `AnimationMixer`, `weaponSocketRight`, `castShadow`, `receiveShadow`, HUD, joystick, & landscape pass. |
| **Uji Muat File Asli Avaturn `hero_male.glb` & Daftar 52 Bone** | **BELUM DAPAT DIJALANKAN DI KONTAINER** | File fisik `hero_male.glb` (~3,56 MB) **belum berada** di folder `app/src/main/assets/models/`, dan kontainer build server tidak memiliki emulator Android langsung. Daftar 52 bone aktual serta FPS perangkat Android akan terekam otomatis di Logcat/`console` begitu file diletakkan dan dibuka di mode **`THREE_POC`**. |

---

## 4. Keamanan Fitur Eksisting

- Renderer lama (`LEGACY` di `index.html`) tetap menjadi default dan tidak tersentuh.
- HUD Compose, virtual joystick, tombol attack/skill, switch kamera TP/FP, kualitas LOW/MEDIUM/HIGH, Android Bridge, Simulation Mode, WebSocket, dan konfigurasi Gradle/signing tidak diubah.

---

## 5. Cara Menguji dengan File Asli Anda

1. Salin file Avaturn `.glb` (~3,56 MB) Anda ke path berikut di proyek:
   **`app/src/main/assets/models/hero_male.glb`**
2. Jalankan/muat ulang aplikasi Android, masuk ke **Battle Arena**, lalu tekan tombol **Engine (`LEGACY` -> `THREE_POC`)**.
3. Periksa tampilan Hero Pria di arena (tinggi `1,78 m`, kaki di lantai `Y=0`, bayangan & material PBR aktif) dan lihat output Logcat/WebView Console `[DenzThreePOC][HeroBones]` untuk daftar lengkap 52 bone serta konfirmasi `[DenzThreePOC][WeaponSocket] Attached "weaponSocketRight" -> "RightHand"`.
