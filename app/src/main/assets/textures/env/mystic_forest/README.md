# Mystic Forest Ground PBR Textures (Opsional, 1K-JPG)

Auto-placer Three.js (`arena/mystic_forest_placer.js`) otomatis mendeteksi dan memasang tekstur lantai berikut apabila file sudah tersedia, tanpa memblokir proses pemuatan arena bila belum ada:

- `app/src/main/assets/textures/env/mystic_forest/ground_moss_diff.jpg` (BaseColor / Albedo, sRGB)
- `app/src/main/assets/textures/env/mystic_forest/ground_moss_nor.jpg` (Normal Map, OpenGL)
- `app/src/main/assets/textures/env/mystic_forest/ground_moss_rough.jpg` (Roughness Map, Linear)

**Spesifikasi disarankan:** 1024×1024 (1K JPG), seamless/tileable (repeat `12×12` pada lantai arena `70×70m`).
Jika salah satu atau seluruh file belum tersedia, arena tetap menggunakan material tanah lumut prosedural dari renderer utama secara aman.
