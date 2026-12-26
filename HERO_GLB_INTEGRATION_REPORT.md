# HERO GLB INTEGRATION REPORT — DENZ REALM (TAHAP 3C: SOLDIER_SF & HERO_MALE)

**Proyek:** DENZ REALM — **DENZ BATTLE ARENA**  
**Tahap:** 3C — Integrasi & Pemeriksaan `soldier_sf.glb` (Aktif Sementara) + Cadangan `hero_male.glb` di Three.js `0.167.1`  
**Status Integrasi Kode:** **TERPASANG & TERVERIFIKASI DI `three_poc.js`**  
**Status File Aset:** **`soldier_sf.glb` (utama), `hero_male.glb` (cadangan), dan `avatar_brag_claps.glb` tersedia di `app/src/main/assets/models/`**

---

## 1. Hasil Inspeksi Teknis File `.glb` di `app/src/main/assets/models/`

### A. `soldier_sf.glb` (Karakter Aktif Sementara di `THREE_POC`)
> **Catatan Penting Nama File:** File yang tersinkron di `app/src/main/assets/models/` saat ini memiliki karakter tak terlihat *Zero-Width Space* (`U+200B`, UTF-8 `E2 80 8B`) di awal nama file (`\u200bsoldier_sf.glb`). Loader di `three_poc.js` telah menangani baik URL standar (`soldier_sf.glb`) maupun URL dengan `\u200b` / `%E2%80%8B` tanpa mengubah file `.glb` asli.

| Parameter Inspeksi | Hasil Verifikasi Biner |
|---|---|
| **Lokasi File Aktual** | `app/src/main/assets/models/\u200bsoldier_sf.glb` |
| **URL Offline WebView** | `https://appassets.androidplatform.net/assets/models/soldier_sf.glb` *(plus probe otomatis `\u200bsoldier_sf.glb` & `%E2%80%8Bsoldier_sf.glb`)* |
| **Ukuran File** | **1.833.908 byte** (~1,75 MiB / 1,83 MB) |
| **Format & Generator** | glTF `2.0` Binary (`pygltflib@v1.16.5`), `extensionsUsed: None`, `extensionsRequired: None` *(tanpa Draco/WebP)* |
| **Jumlah Mesh & Polygon** | **1 mesh** (`node[0]: "Mesh"`), **19.148 triangles** |
| **Dimensi Asli & Normalisasi** | Tinggi asli **1,908 m** (`Y: -0,952..+0,955 m`, pusat di origin) -> diskalakan ke **1,78 m** dan digeser ke lantai **`Y = 0`** |
| **Material & Tekstur PBR** | **1 material PBR** (`baseColorFactor=[1,1,1,1]`, `metallic=1`, `roughness=1`) dengan **3 gambar JPEG embedded**: `diffuse` (`baseColorTexture`), `orm` (`metallicRoughnessTexture`), `normal` (`normalTexture`) |
| **Skeleton / Rigging (`skins`)** | **`0` skin / `0` bone** — **MODEL STATIS (tanpa skeleton & tanpa bone `RightHand`)** |
| **Animasi Bawaan (`animations`)** | **`0` klip animasi bawaan** |

### B. `hero_male.glb` (Cadangan Otomatis) & `avatar_brag_claps.glb`
- **`hero_male.glb`**: `3.585.012` byte (~3,42 MiB), `4` mesh (`19.284` triangles), `14` gambar PBR tertanam, **52 joints** (`Armature`, termasuk **`RightHand`** di indeks `28`), `0` klip animasi bawaan.
- **`avatar_brag_claps.glb`**: `3.931.288` byte (~3,75 MiB), rig `52` joints identik, `1` klip animasi **`Brag_n_Claps_Clean`** (`53` channel, durasi `10,00` detik).

---

## 2. Perubahan di `three_poc.js` (`Three.js 0.167.1`)

1. **Prioritas Muat `soldier_sf.glb` + Fallback `hero_male.glb`:**
   - `fetchFirstAvailableHeroGlb()` menguji `HERO_PRIMARY_CANDIDATES` (`soldier_sf.glb`, `\u200bsoldier_sf.glb`, `%E2%80%8Bsoldier_sf.glb`, serta fallback path `arena/models/characters/soldier_sf.glb`).
   - Jika gagal ditemukan atau gagal parse, loader otomatis beralih ke `HERO_FALLBACK_CANDIDATES` (`hero_male.glb`) dan memuat klip `Brag_n_Claps_Clean` apabila rig humanoid tersedia.
2. **Skala Proporsional, Posisi Lantai, Bayangan & Arah Hadap:**
   - Menggunakan `THREE.Box3` untuk menormalkan tinggi ke **`1,78 m`** dan menapakkan kaki tepat di **`Y = 0`** (`heroRoot.position.y -= scaledBox.min.y`).
   - Mengaktifkan **`castShadow = true`** dan **`receiveShadow = true`** pada seluruh mesh serta menyesuaikan `envMapIntensity = 0.9` agar tekstur PBR (`diffuse`, `orm`, `normal`) tampil jelas di pencahayaan arena.
   - `playerGroup.rotation.y = p.yaw` menghadapkan sisi depan karakter (`+Z`) mengikuti arah gerak joystick dan orientasi kamera.
3. **Gerak Prosedural Halus untuk Model Statis (`heroMotionGroup`):**
   - Karena `soldier_sf.glb` berstatus statis (`0` bone, `0` klip), `three_poc.js` menggerakkan `heroMotionGroup` secara halus pada setiap kondisi kontrol:
     - **Idle (diam):** pernapasan vertikal halus (`scale.y`) & ayunan mikro torso.
     - **Walk/Run (joystick):** bobbing langkah vertikal, condong ke depan sesuai kecepatan joystick, dan goyangan bahu kiri-kanan.
     - **Attack / Skill:** lunge maju, putaran ayunan tubuh, dan tebasan senjata di tangan kanan.
     - **Jump & Landing:** tilt tubuh saat melompat/turun serta efek pegas (*squash*) singkat saat mendarat di `Y = 0`.
     - **Defend:** sikap bertahan merunduk dan senjata terangkat melindungi tubuh.
4. **Socket Tangan Kanan (`weaponSocketRight`) & Senjata 3D Sementara:**
   - Pada model ber-rig (`hero_male.glb`), `weaponSocketRight` menempel langsung pada bone **`RightHand`**.
   - Pada model statis (`soldier_sf.glb`), `weaponSocketRight` ditempatkan pada jangkar tangan kanan terukur (**`(-0,34, 0,82, 0,06)`** m pada skala `1,78 m`) dan dipasangi model 3D pedang taktis **`TempRightHandSword`** (bilah baja PBR + inti energi cyan + crossguard + grip dengan `castShadow = true`).
5. **Inspeksi & Status Runtime:**
   - Menambahkan log `[DenzThreePOC][HeroInspection]` serta memperbarui `statusPill`, `window.DenzArena.getStatus()`, dan `window.DenzArena.getHeroRigInfo()` (`heroModel`, `heroRole`, `hasRig`, `bonesCount`, `socketMode`, `proceduralMotion`).

---

## 3. Hasil Uji & Validasi Lokal

| Jenis Pemeriksaan | Hasil | Keterangan |
|---|---|---|
| **Inspeksi Biner `soldier_sf.glb`** | **TERVERIFIKASI** | `1.833.908` byte, `1` mesh (`19.148` tris), `3` tekstur PBR (`diffuse`, `orm`, `normal`), `0` bone, `0` animasi; ditemukan awalan `\u200b` pada nama file disk dan sudah ditangani di loader. |
| **Validasi Sintaks ES Module (`three_poc.js`)** | **LULUS (`JS_SYNTAX_OK`)** | Diperiksa dengan `node --check`. |
| **Kompilasi Proyek Android (`compile_applet`)** | **LULUS (`Build succeeded`)** | Seluruh aset `.glb`, resource, dan Kotlin terkompilasi tanpa error. |
| **Unit & Robolectric Test (`./gradlew :app:testDebugUnitTest`)** | **LULUS (`BUILD SUCCESSFUL`)** | Seluruh unit test dan Robolectric test lulus tanpa error. |
| **Uji Kontrol & Visual Live di HP Android (`THREE_POC`)** | **SIAP DIUJI ANDA** | Container server tidak memiliki emulator Android/ADB; buka mode **`THREE_POC`** di perangkat Android untuk menguji model `soldier_sf.glb`, joystick, dan tombol Attack/Jump/Skill secara langsung. |

---

## 4. Batasan yang Dipatuhi

- **Tidak ada perubahan** pada HUD Compose, virtual joystick, kamera TP/FP, renderer `LEGACY` (`index.html`), Android Bridge, Simulation Mode, WebSocket, file `.glb` asli, maupun konfigurasi Gradle.
- Perubahan lokal belum di-push ke GitHub sebelum persetujuan Anda.
