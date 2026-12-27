/**
 * MYSTIC_FOREST_LAYOUT
 * Konfigurasi zona koordinat terpusat, PRNG deterministik, override per slot,
 * aturan tier grafis (LOW / MEDIUM / HIGH), dan fungsi ketinggian tanah getGroundY(x, z).
 */

export const TIER_ORDER = Object.freeze({
  LOW: 0,
  MEDIUM: 1,
  HIGH: 2,
});

export function tierMeetsRequirement(currentTier, minTier = 'LOW') {
  const cur = TIER_ORDER[currentTier] ?? TIER_ORDER.MEDIUM;
  const req = TIER_ORDER[minTier] ?? TIER_ORDER.LOW;
  return cur >= req;
}

/** Seeded PRNG deterministik (Mulberry32) agar posisi aset stabil di setiap run. */
export function createSeededRandom(seed = 20261227) {
  let state = seed >>> 0;
  return function nextRandom() {
    state |= 0;
    state = (state + 0x6d2b79f5) | 0;
    let t = Math.imul(state ^ (state >>> 15), 1 | state);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

/**
 * Fungsi tinggi permukaan arena (meter).
 * Zona tengah (r <= 6.5m) datar agar spawn pemain, altar, dan pergerakan awal
 * menapak stabil tanpa jitter; tepian luar memiliki kontur hutan halus.
 */
export function getGroundY(x, z) {
  const dist = Math.hypot(x, z);
  if (dist <= 6.5) return 0;
  const blend = Math.min(1, (dist - 6.5) / 14.0);
  const smooth = blend * blend * (3 - 2 * blend);
  const wave =
    Math.sin(x * 0.13) * Math.cos(z * 0.13) * 0.28 +
    Math.sin(x * 0.06 - z * 0.08) * 0.18;
  return Math.max(-0.14, wave * smooth);
}

export const MYSTIC_FOREST_LAYOUT = Object.freeze({
  seed: 20261227,
  baseModelsPath: 'models/env/mystic_forest/',
  groundTextures: {
    basePath: 'textures/env/mystic_forest/',
    diff: 'ground_moss_diff.jpg',
    nor: 'ground_moss_nor.jpg',
    rough: 'ground_moss_rough.jpg',
    repeat: 12,
  },
  atmosphere: {
    // Disinkronkan agar transisi horizon -> FogExp2 mulus tanpa blok gelap pekat
    skyTopColor: 0x214a6b,
    skyMidColor: 0x3b7682,
    skyHorizonColor: 0x64998b,
    sunGlowColor: 0xffe6ad,
    sunDirection: { x: 0.28, y: 0.42, z: -0.86 },
    fogColor: 0x64998b,
    fogDensity: {
      LOW: 0.017,
      MEDIUM: 0.014,
      HIGH: 0.0115,
    },
    hemiSkyColor: 0xa4e2d2,
    hemiGroundColor: 0x243f29,
    hemiIntensity: 1.05,
    sunColor: 0xfff0cc,
    sunIntensity: 2.35,
    rimColor: 0x4ae0be,
    rimIntensity: 0.78,
  },
  backdrop: {
    // Default false: utamakan shader gradasi langit + FogExp2 + lighting.
    usePanoramaGlb: false,
    file: 'env_panorama_01.glb',
    minTier: 'HIGH',
    radius: 132,
    offsetY: -2.0,
  },
  zones: {
    spawnSafeRadius: 2.8,
    altarCenter: { x: 0, z: -4.4 },
    arenaPlayRadius: 23.0,
    gateDistance: 10.8,
    midRockRadiusMin: 9.8,
    midRockRadiusMax: 15.2,
    perimeterRadiusMin: 16.5,
    perimeterRadiusMax: 22.8,
  },
  tiers: {
    LOW: {
      rockSlots: 8,
      archSlots: 2,
      fern01Count: 36,
      fern02Count: 0,
      enablePanorama: false,
      castEnvShadows: false,
    },
    MEDIUM: {
      rockSlots: 14,
      archSlots: 2,
      fern01Count: 76,
      fern02Count: 0,
      enablePanorama: false,
      castEnvShadows: true,
    },
    HIGH: {
      rockSlots: 20,
      archSlots: 4,
      fern01Count: 120,
      fern02Count: 52,
      enablePanorama: false,
      castEnvShadows: true,
    },
  },
  assets: {
    rune_altar_01: {
      file: 'rune_altar_01.glb',
      fallbackFiles: [],
      minTier: 'LOW',
      targetHeight: 1.05,
      targetMaxDim: 4.8,
      emissiveIntensityCap: 1.45,
      collision: false, // opsional: false agar jalur spawn & altar tetap lega
      colliderRadius: 1.8,
      castShadow: true,
      receiveShadow: true,
      slots: [
        {
          id: 'altar_center',
          x: 0,
          z: -4.4,
          scale: 1.0,
          rotationY: 0,
          offsetY: -0.02,
          collision: false,
        },
      ],
    },
    ruin_arch_01: {
      file: 'ruin_arch_01.glb',
      // Fallback URL-encoded untuk file dengan prefix zero-width space (\u200b) di repo
      fallbackFiles: ['%E2%80%8Bruin_arch_01.glb'],
      minTier: 'LOW',
      targetHeight: 5.4,
      collision: true,
      pillarHalfSpacing: 2.15,
      pillarColliderRadius: 0.72,
      castShadow: true,
      receiveShadow: true,
      slots: [
        {
          id: 'arch_north',
          x: 0,
          z: -10.8,
          scale: 1.04,
          rotationY: 0,
          offsetY: -0.08,
          minTier: 'LOW',
        },
        {
          id: 'arch_south',
          x: 0,
          z: 11.4,
          scale: 0.96,
          rotationY: Math.PI,
          offsetY: -0.08,
          minTier: 'LOW',
        },
        {
          id: 'arch_east',
          x: 11.8,
          z: -1.8,
          scale: 0.92,
          rotationY: Math.PI * 0.5,
          offsetY: -0.08,
          minTier: 'HIGH',
        },
        {
          id: 'arch_west',
          x: -11.8,
          z: -1.8,
          scale: 0.92,
          rotationY: -Math.PI * 0.5,
          offsetY: -0.08,
          minTier: 'HIGH',
        },
      ],
    },
    rock_moss_01: {
      file: 'rock_moss_01.glb',
      fallbackFiles: [],
      minTier: 'LOW',
      targetMaxDim: 4.2,
      collision: true,
      colliderScale: 0.40,
      castShadow: true,
      receiveShadow: true,
      slotOverrides: [
        { id: 'rock_00', x: -6.8, z: -7.8, scale: 1.08, rotationY: 0.45, offsetY: -0.14 },
        { id: 'rock_01', x: 6.9, z: -8.2, scale: 1.18, rotationY: 1.75, offsetY: -0.16 },
        { id: 'rock_02', x: -8.6, z: -2.4, scale: 0.96, rotationY: 2.55, offsetY: -0.14 },
        { id: 'rock_03', x: 8.8, z: -2.1, scale: 1.04, rotationY: 0.92, offsetY: -0.15 },
        { id: 'rock_04', x: -6.2, z: -14.2, scale: 1.38, rotationY: 3.05, offsetY: -0.22 },
        { id: 'rock_05', x: 6.4, z: -14.5, scale: 1.44, rotationY: 4.2, offsetY: -0.22 },
      ],
    },
    fern_01: {
      file: 'fern_01.glb',
      fallbackFiles: [],
      minTier: 'LOW',
      instanced: true,
      targetHeight: 1.05,
      scaleMin: 0.80,
      scaleMax: 1.52,
      ringInnerRadius: 4.2,
      ringOuterRadius: 19.8,
      collision: false,
      castShadow: false,
      receiveShadow: false,
    },
    fern_02: {
      file: 'fern_02.glb',
      fallbackFiles: [],
      minTier: 'HIGH',
      instanced: true,
      targetHeight: 1.24,
      scaleMin: 0.86,
      scaleMax: 1.58,
      ringInnerRadius: 5.8,
      ringOuterRadius: 20.8,
      collision: false,
      castShadow: false,
      receiveShadow: false,
    },
  },
});
