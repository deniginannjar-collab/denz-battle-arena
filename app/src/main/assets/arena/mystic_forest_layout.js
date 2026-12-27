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
 * Zona tengah (r < 6.5m) dibuat datar agar spawn pemain, monster, dan rune_altar_01
 * menapak rata; tepian luar memiliki undulasi ringan bernuansa lantai hutan.
 */
export function getGroundY(x, z) {
  const dist = Math.hypot(x, z);
  if (dist <= 6.5) return 0;
  const blend = Math.min(1, (dist - 6.5) / 14.0);
  const smooth = blend * blend * (3 - 2 * blend);
  const wave =
    Math.sin(x * 0.14) * Math.cos(z * 0.14) * 0.34 +
    Math.sin(x * 0.07 - z * 0.09) * 0.22;
  return Math.max(-0.18, wave * smooth);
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
    skyTopColor: 0x0f2433,
    skyMidColor: 0x1e4a47,
    skyHorizonColor: 0x4b7d6a,
    sunGlowColor: 0xffe4ad,
    sunDirection: { x: 0.42, y: 0.56, z: 0.38 },
    fogColor: 0x264844,
    fogDensity: {
      LOW: 0.022,
      MEDIUM: 0.017,
      HIGH: 0.014,
    },
    hemiSkyColor: 0x8ad8c4,
    hemiGroundColor: 0x1e3824,
    hemiIntensity: 0.95,
    sunColor: 0xffebc2,
    sunIntensity: 2.25,
    rimColor: 0x3ad6b5,
    rimIntensity: 0.72,
  },
  backdrop: {
    // Default false: utamakan shader gradasi langit + FogExp2 + lighting.
    usePanoramaGlb: false,
    file: 'env_panorama_01.glb',
    minTier: 'HIGH',
    radius: 78,
    offsetY: -2.0,
  },
  zones: {
    spawnSafeRadius: 3.4,
    altarCenter: { x: 0, z: 0 },
    arenaPlayRadius: 24.0,
    gateDistance: 13.5,
    perimeterRadiusMin: 21.5,
    perimeterRadiusMax: 27.5,
  },
  tiers: {
    LOW: {
      rockSlots: 6,
      archSlots: 2,
      fern01Count: 28,
      fern02Count: 0,
      enablePanorama: false,
      castEnvShadows: false,
    },
    MEDIUM: {
      rockSlots: 12,
      archSlots: 2,
      fern01Count: 60,
      fern02Count: 0,
      enablePanorama: false,
      castEnvShadows: true,
    },
    HIGH: {
      rockSlots: 18,
      archSlots: 4,
      fern01Count: 96,
      fern02Count: 42,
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
      targetMaxDim: 5.8,
      collision: false, // opsional: false agar spawn tengah tidak terjebak
      colliderRadius: 2.2,
      castShadow: true,
      receiveShadow: true,
      slots: [
        {
          id: 'altar_center',
          x: 0,
          z: 0,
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
          z: -13.5,
          scale: 1.0,
          rotationY: 0,
          offsetY: -0.08,
          minTier: 'LOW',
        },
        {
          id: 'arch_south',
          x: 0,
          z: 13.5,
          scale: 0.96,
          rotationY: Math.PI,
          offsetY: -0.08,
          minTier: 'LOW',
        },
        {
          id: 'arch_east',
          x: 14.5,
          z: 0,
          scale: 0.92,
          rotationY: Math.PI * 0.5,
          offsetY: -0.08,
          minTier: 'HIGH',
        },
        {
          id: 'arch_west',
          x: -14.5,
          z: 0,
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
      targetMaxDim: 4.8,
      collision: true,
      colliderScale: 0.42,
      castShadow: true,
      receiveShadow: true,
      slotOverrides: [
        { id: 'rock_00', scale: 1.32, rotationY: 0.4, offsetY: -0.18 },
        { id: 'rock_02', scale: 1.48, rotationY: 1.9, offsetY: -0.22 },
        { id: 'rock_04', scale: 1.24, rotationY: 2.8, offsetY: -0.16 },
      ],
    },
    fern_01: {
      file: 'fern_01.glb',
      fallbackFiles: [],
      minTier: 'LOW',
      instanced: true,
      targetHeight: 1.05,
      scaleMin: 0.78,
      scaleMax: 1.48,
      ringInnerRadius: 7.4,
      ringOuterRadius: 23.0,
      collision: false,
      castShadow: false,
      receiveShadow: false,
    },
    fern_02: {
      file: 'fern_02.glb',
      fallbackFiles: [],
      minTier: 'HIGH',
      instanced: true,
      targetHeight: 1.22,
      scaleMin: 0.85,
      scaleMax: 1.55,
      ringInnerRadius: 9.2,
      ringOuterRadius: 24.5,
      collision: false,
      castShadow: false,
      receiveShadow: false,
    },
  },
});
