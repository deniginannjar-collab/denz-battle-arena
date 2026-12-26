# TAHAP 0 — Backup & Inventaris Proyek DENZ REALM / DENZ BATTLE ARENA

Tanggal Backup: 2026-12-25
Aplikasi ID: `com.aistudio.denzstudio.arenaxq` (tidak diubah)
Namespace: `com.example` (tidak diubah)

## 1. Inventaris Sumber Kode Kotlin & Compose (`app/src/main/java/com/example/`)
- `MainActivity.kt` — Entry point Compose Edge-to-Edge, `BackHandler`, orientasi studio/arena.
- `domain/model/StudioModels.kt` — Model state, menu, player, appearance, gift rules, quest, sim verification.
- `engine/SimulationEngine.kt` — `SimulationRosterFactory`, `AuthoritativeArenaValidator`.
- `ui/StudioViewModel.kt` — StateFlow ViewModel, Simulation Mode ticker, WebView bridge event handler.
- `ui/components/DenzUiComponents.kt` — Glass cards, `VirtualJoystick`, `ArenaWebController`, `Arena3DWebView`.
- `ui/studio/StudioDashboardScreen.kt` — Host dashboard & `BattleArenaScreen` (landscape 16:9 + portrait guard).
- `ui/studio/StudioSubScreens.kt` — TikTok Connect, Players, Gift Control, Leaderboard, Match History, Settings.
- `ui/player/PlayerPortalScreen.kt` — DENZ ADVENTURE PLAYER lobby & arena view.
- `ui/theme/{Color.kt,Theme.kt,Type.kt}` — Material 3 theme & custom typography.

## 2. Inventaris Aset 3D Lama (Dibackup utuh di folder ini)
Folder produksi: `app/src/main/assets/arena/`
- `index.html` — Host WebGL + loading/error overlay + status pill.
- `math3d.js` — Mat4 perspective, lookAt, TRS, projection helper.
- `textures.js` — 8 tekstur prosedural Canvas 2D + white 1x1.
- `meshes.js` — Primitif geometri prosedural (`sphere`, `rock`, `box`, `quad`, `grassTuft`, `spire`, `trunk`, `blade`, lathe limbs).
- `terrain.js` — Heightmap grid 68x68 & river ribbon.
- `characters.js` — Humanoid rakitan prosedural tanpa skeletal GLB.
- `engine.js` — Raw WebGL 1.0 renderer + Software 3D Canvas fallback + `DenzArena` bridge API.

## 3. Inventaris Dependensi Utama (`gradle/libs.versions.toml` & `app/build.gradle.kts`)
- AGP `9.1.1`, Kotlin `2.4.21`, KSP `2.3.14`
- Jetpack Compose BOM `2026.06.01`, Material 3, Lifecycle `2.8.7`
- Room `2.7.0`, Retrofit `2.12.0`, Moshi `1.15.2`, OkHttp `4.10.0`
- Firebase BOM `35.1.0` (`firebase-ai`, `appcheck`)
- Robolectric `4.16.1` untuk unit & UI tests.
