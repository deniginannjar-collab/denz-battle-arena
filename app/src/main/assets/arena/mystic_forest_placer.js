import * as THREE from 'three';
import {
  MYSTIC_FOREST_LAYOUT,
  createSeededRandom,
  getGroundY,
  tierMeetsRequirement,
} from './mystic_forest_layout.js';

const DEFAULT_FETCH_TIMEOUT_MS = 14000;
const GROUND_TEX_TIMEOUT_MS = 6000;

/** Fetch binary/resource dengan AbortController timeout agar WebView tidak pernah hang. */
async function fetchWithTimeout(url, timeoutMs = DEFAULT_FETCH_TIMEOUT_MS) {
  const controller = typeof AbortController === 'function' ? new AbortController() : null;
  const timer = controller ? setTimeout(() => controller.abort(), timeoutMs) : null;
  try {
    const res = await fetch(url, {
      cache: 'no-cache',
      signal: controller ? controller.signal : undefined,
    });
    if (!res || !res.ok) return null;
    return res;
  } catch (err) {
    console.warn(`[DenzMysticForest] Fetch gagal/timeout: ${url}`, err?.name || err?.message || err);
    return null;
  } finally {
    if (timer) clearTimeout(timer);
  }
}

async function fetchGlbCandidates(baseUrl, primaryFile, fallbackFiles = [], timeoutMs = DEFAULT_FETCH_TIMEOUT_MS) {
  const candidates = [primaryFile, ...(Array.isArray(fallbackFiles) ? fallbackFiles : [])].filter(Boolean);
  for (const fileName of candidates) {
    const url = `${baseUrl}${fileName}`;
    const res = await fetchWithTimeout(url, timeoutMs);
    if (!res) continue;
    try {
      const buffer = await res.arrayBuffer();
      if (buffer && buffer.byteLength > 16) {
        return { url, fileName, buffer };
      }
    } catch (e) {
      console.warn(`[DenzMysticForest] Gagal membaca buffer ${url}:`, e);
    }
  }
  return null;
}

function parseGlbBuffer(loader, buffer) {
  return new Promise((resolve, reject) => {
    try {
      loader.parse(
        buffer.slice(0),
        '',
        (gltf) => resolve(gltf),
        (err) => reject(err)
      );
    } catch (err) {
      reject(err);
    }
  });
}

function disposeObjectSubtree(root) {
  if (!root) return;
  root.traverse((obj) => {
    if (obj.geometry && typeof obj.geometry.dispose === 'function') {
      obj.geometry.dispose();
    }
    if (obj.material) {
      const mats = Array.isArray(obj.material) ? obj.material : [obj.material];
      for (const m of mats) {
        if (!m) continue;
        if (typeof m.dispose === 'function') m.dispose();
      }
    }
  });
}

/**
 * Normalisasi model GLB menggunakan Box3:
 * - Menyelaraskan skala berdasarkan targetHeight atau targetMaxDim.
 * - Memusatkan X/Z di origin lokal dan menempatkan dasar kaki (min.y) tepat di y=0.
 */
function normalizeModelRoot(modelRoot, { targetHeight = null, targetMaxDim = null } = {}) {
  modelRoot.updateMatrixWorld(true);
  const rawBox = new THREE.Box3().setFromObject(modelRoot);
  if (rawBox.isEmpty()) return new THREE.Vector3(1, 1, 1);

  const rawSize = new THREE.Vector3();
  rawBox.getSize(rawSize);
  let scaleFactor = 1.0;
  if (targetMaxDim && Math.max(rawSize.x, rawSize.y, rawSize.z) > 0.001) {
    scaleFactor = targetMaxDim / Math.max(rawSize.x, rawSize.y, rawSize.z);
  } else if (targetHeight && rawSize.y > 0.001) {
    scaleFactor = targetHeight / rawSize.y;
  }
  modelRoot.scale.multiplyScalar(scaleFactor);
  modelRoot.updateMatrixWorld(true);

  const scaledBox = new THREE.Box3().setFromObject(modelRoot);
  const center = new THREE.Vector3();
  const finalSize = new THREE.Vector3();
  scaledBox.getCenter(center);
  scaledBox.getSize(finalSize);

  modelRoot.position.x -= center.x;
  modelRoot.position.z -= center.z;
  modelRoot.position.y -= scaledBox.min.y;
  modelRoot.updateMatrixWorld(true);
  return finalSize;
}

/**
 * Mengekstrak part geometry + material dari model GLB (mendukung multi-mesh/primitive)
 * dan membakar transform lokal terhadap root agar siap dipakai oleh InstancedMesh.
 */
function extractNormalizedInstancingParts(modelRoot, opts) {
  const normalizedSize = normalizeModelRoot(modelRoot, opts);
  modelRoot.updateMatrixWorld(true);
  const invRoot = new THREE.Matrix4().copy(modelRoot.matrixWorld).invert();
  const parts = [];

  modelRoot.traverse((child) => {
    if (!child.isMesh || !child.geometry) return;
    const geom = child.geometry.clone();
    const relMatrix = new THREE.Matrix4().multiplyMatrices(invRoot, child.matrixWorld);
    geom.applyMatrix4(relMatrix);

    // Clone material secara ringan & pastikan alpha/doubleSide aman untuk dedaunan pakis
    const rawMat = Array.isArray(child.material) ? child.material[0] : child.material;
    let mat = rawMat ? rawMat.clone() : new THREE.MeshStandardMaterial({ color: 0x2f6a3c, roughness: 0.85 });
    if (mat.isMeshStandardMaterial || mat.isMeshPhysicalMaterial) {
      mat.side = THREE.DoubleSide;
      if (mat.map && mat.transparent) {
        mat.alphaTest = Math.max(mat.alphaTest || 0, 0.32);
      }
      mat.roughness = Math.min(1, Math.max(0.45, mat.roughness ?? 0.82));
    }
    parts.push({ geometry: geom, material: mat });
  });

  return { parts, normalizedSize };
}

/** Shader gradasi langit Mystic Forest (utamakan ini sebelum dome GLB opsional). */
function createGradientSkyDome(atmosphere) {
  const sunDir = new THREE.Vector3(
    atmosphere.sunDirection.x,
    atmosphere.sunDirection.y,
    atmosphere.sunDirection.z
  ).normalize();

  const geo = new THREE.SphereGeometry(92, 24, 16);
  const mat = new THREE.ShaderMaterial({
    side: THREE.BackSide,
    depthWrite: false,
    fog: false,
    uniforms: {
      uTopColor: { value: new THREE.Color(atmosphere.skyTopColor) },
      uMidColor: { value: new THREE.Color(atmosphere.skyMidColor) },
      uHorizonColor: { value: new THREE.Color(atmosphere.skyHorizonColor) },
      uSunGlowColor: { value: new THREE.Color(atmosphere.sunGlowColor) },
      uSunDir: { value: sunDir },
    },
    vertexShader: `
      varying vec3 vWorldDir;
      void main() {
        vec4 worldPos = modelMatrix * vec4(position, 1.0);
        vWorldDir = normalize(position);
        gl_Position = projectionMatrix * viewMatrix * worldPos;
      }
    `,
    fragmentShader: `
      uniform vec3 uTopColor;
      uniform vec3 uMidColor;
      uniform vec3 uHorizonColor;
      uniform vec3 uSunGlowColor;
      uniform vec3 uSunDir;
      varying vec3 vWorldDir;
      void main() {
        float h = clamp(vWorldDir.y, 0.0, 1.0);
        vec3 col = mix(uHorizonColor, uMidColor, smoothstep(0.0, 0.36, h));
        col = mix(col, uTopColor, smoothstep(0.32, 0.95, h));
        float sunAmt = max(dot(normalize(vWorldDir), uSunDir), 0.0);
        col += uSunGlowColor * pow(sunAmt, 14.0) * 0.24;
        col += uSunGlowColor * pow(sunAmt, 160.0) * 0.45;
        gl_FragColor = vec4(col, 1.0);
      }
    `,
  });
  const mesh = new THREE.Mesh(geo, mat);
  mesh.name = 'MysticForestSkyShaderDome';
  mesh.renderOrder = -10;
  return mesh;
}

/** Membangun daftar slot batu pembatas secara deterministik untuk menghindari tumpang tindih gerbang. */
function buildRockSlots(layout, tierCfg) {
  const rng = createSeededRandom(layout.seed + 101);
  const spec = layout.assets.rock_moss_01;
  const overridesById = new Map((spec.slotOverrides || []).map((o) => [o.id, o]));
  const totalMax = layout.tiers.HIGH.rockSlots;
  const count = Math.min(totalMax, tierCfg.rockSlots);
  const gateAngles = [Math.PI * 0.5, -Math.PI * 0.5, 0, Math.PI]; // hindari tepat di bukaan arch
  const slots = [];

  for (let i = 0; i < totalMax; i++) {
    const id = `rock_${String(i).padStart(2, '0')}`;
    const baseAngle = (i / totalMax) * Math.PI * 2 + (rng() - 0.5) * 0.14;
    const isNearGate = gateAngles.some((ga) => {
      const diff = Math.abs(Math.atan2(Math.sin(baseAngle - ga), Math.cos(baseAngle - ga)));
      return diff < 0.17;
    });
    const rBase = isNearGate ? layout.zones.perimeterRadiusMax : layout.zones.perimeterRadiusMin + rng() * (layout.zones.perimeterRadiusMax - layout.zones.perimeterRadiusMin);
    const ov = overridesById.get(id) || {};
    slots.push({
      id,
      x: ov.x ?? Math.cos(baseAngle) * rBase,
      z: ov.z ?? Math.sin(baseAngle) * rBase,
      scale: ov.scale ?? (0.78 + rng() * 0.72),
      rotationY: ov.rotationY ?? rng() * Math.PI * 2,
      offsetY: ov.offsetY ?? -0.18,
      activeInTier: i < count,
    });
  }
  return slots;
}

/** Membangun transform deterministik untuk instanced pakis (menghindari area spawn & altar). */
function buildFernTransforms(layout, spec, count, seedOffset) {
  const rng = createSeededRandom(layout.seed + seedOffset);
  const transforms = [];
  let attempts = 0;

  while (transforms.length < count && attempts < count * 8) {
    attempts++;
    const angle = rng() * Math.PI * 2;
    const radius = spec.ringInnerRadius + Math.pow(rng(), 0.72) * (spec.ringOuterRadius - spec.ringInnerRadius);
    const x = Math.cos(angle) * radius;
    const z = Math.sin(angle) * radius;

    // Jaga koridor jalur utama utara-selatan tetap bersih dan mudah dilalui
    if (Math.abs(x) < 2.25 && Math.abs(z) < 16.5) continue;
    // Jaga radius aman spawn / altar tengah
    if (Math.hypot(x, z) < layout.zones.spawnSafeRadius + 3.0) continue;

    const y = getGroundY(x, z) - 0.03;
    const scale = spec.scaleMin + rng() * (spec.scaleMax - spec.scaleMin);
    const rotY = rng() * Math.PI * 2;
    const tiltX = (rng() - 0.5) * 0.14;
    const tiltZ = (rng() - 0.5) * 0.14;
    transforms.push({ x, y, z, scale, rotY, tiltX, tiltZ });
  }
  return transforms;
}

function buildInstancedMeshGroup(name, parts, transforms) {
  const group = new THREE.Group();
  group.name = name;
  const dummy = new THREE.Object3D();

  for (let pIdx = 0; pIdx < parts.length; pIdx++) {
    const part = parts[pIdx];
    const im = new THREE.InstancedMesh(part.geometry, part.material, transforms.length);
    im.name = `${name}_Part${pIdx}`;
    im.castShadow = false;
    im.receiveShadow = false;
    im.frustumCulled = false;

    for (let i = 0; i < transforms.length; i++) {
      const tr = transforms[i];
      dummy.position.set(tr.x, tr.y, tr.z);
      dummy.rotation.set(tr.tiltX, tr.rotY, tr.tiltZ);
      dummy.scale.setScalar(tr.scale);
      dummy.updateMatrix();
      im.setMatrixAt(i, dummy.matrix);
    }
    im.instanceMatrix.needsUpdate = true;
    group.add(im);
  }
  return group;
}

/**
 * Memuat tekstur PBR tanah 1K-JPG secara opsional & non-blocking.
 * Jika file belum tersedia, material lantai lama tetap dipakai tanpa error.
 */
async function tryApplyGroundTextures(assetsBaseUrl, groundMesh, layout) {
  if (!groundMesh || !groundMesh.material) return { applied: false, loaded: [] };
  const texCfg = layout.groundTextures;
  const baseUrl = `${assetsBaseUrl}${texCfg.basePath}`;
  const texLoader = new THREE.TextureLoader();
  const entries = [
    { key: 'map', file: texCfg.diff, isColor: true },
    { key: 'normalMap', file: texCfg.nor, isColor: false },
    { key: 'roughnessMap', file: texCfg.rough, isColor: false },
  ];

  const loaded = [];
  await Promise.all(entries.map(async (entry) => {
    const url = `${baseUrl}${entry.file}`;
    const probe = await fetchWithTimeout(url, GROUND_TEX_TIMEOUT_MS);
    if (!probe) return;
    try {
      const blob = await probe.blob();
      const objUrl = URL.createObjectURL(blob);
      const tex = await new Promise((resolve, reject) => {
        texLoader.load(objUrl, resolve, undefined, reject);
      });
      URL.revokeObjectURL(objUrl);
      tex.wrapS = THREE.RepeatWrapping;
      tex.wrapT = THREE.RepeatWrapping;
      tex.repeat.set(texCfg.repeat, texCfg.repeat);
      if (entry.isColor) {
        tex.colorSpace = THREE.SRGBColorSpace;
      }
      groundMesh.material[entry.key] = tex;
      if (entry.key === 'map') {
        groundMesh.material.color.setHex(0xffffff);
      }
      if (entry.key === 'roughnessMap') {
        groundMesh.material.roughness = 0.96;
      }
      groundMesh.material.needsUpdate = true;
      loaded.push(entry.file);
    } catch (e) {
      console.warn(`[DenzMysticForest][GroundTex] Skip ${entry.file}:`, e?.message || e);
    }
  }));

  return { applied: loaded.length > 0, loaded };
}

/**
 * Mengadaptasi kontur vertex ground plane ke getGroundY(x, z) agar batu, altar,
 * dan pakis menyatu mulus dengan permukaan tanah.
 */
function applyTerrainHeightToGround(groundMesh) {
  if (!groundMesh || !groundMesh.geometry) return;
  const pos = groundMesh.geometry.attributes?.position;
  if (!pos) return;
  for (let i = 0; i < pos.count; i++) {
    // PlaneGeometry belum dirotasi di koordinat lokal; setelah rotation.x = -PI/2:
    // worldX = localX, worldZ = -localY, worldY = localZ.
    const lx = pos.getX(i);
    const ly = pos.getY(i);
    pos.setZ(i, getGroundY(lx, -ly));
  }
  pos.needsUpdate = true;
  groundMesh.geometry.computeVertexNormals();
}

export function createMysticForestEnvironment({
  scene,
  loader,
  assetsBaseUrl,
  groundMesh = null,
  gridHelper = null,
  fallbackCrystal = null,
  lights = {},
  initialQuality = 'MEDIUM',
  onStatus = () => {},
}) {
  const layout = MYSTIC_FOREST_LAYOUT;
  const modelsBaseUrl = `${assetsBaseUrl}${layout.baseModelsPath}`;
  const envGroup = new THREE.Group();
  envGroup.name = 'MysticForestEnvRoot';
  scene.add(envGroup);

  const state = {
    status: 'INIT', // INIT | LOADING | READY | PARTIAL | FALLBACK
    quality: initialQuality === 'LOW' || initialQuality === 'HIGH' ? initialQuality : 'MEDIUM',
    backdropMode: 'SKY_SHADER_FOG',
    loadedAssets: [],
    failedAssets: [],
    groundTextures: [],
    colliderCount: 0,
    fernInstances: { fern_01: 0, fern_02: 0 },
  };

  let skyDome = null;
  let panoramaMesh = null;
  let altarObj = null;
  const archEntries = []; // { obj, minTier, colliders[] }
  const rockEntries = []; // { obj, slotIndex, collider }
  let fern01Parts = null;
  let fern01Group = null;
  let fern02Parts = null;
  let fern02Group = null;
  const activeColliders = [];

  function rebuildActiveColliders() {
    activeColliders.length = 0;
    if (altarObj && layout.assets.rune_altar_01.collision) {
      activeColliders.push({
        id: 'altar_center',
        x: altarObj.position.x,
        z: altarObj.position.z,
        radius: layout.assets.rune_altar_01.colliderRadius,
      });
    }
    for (const arch of archEntries) {
      if (arch.obj.visible && arch.colliders) {
        activeColliders.push(...arch.colliders);
      }
    }
    for (const rock of rockEntries) {
      if (rock.obj.visible && rock.collider) {
        activeColliders.push(rock.collider);
      }
    }
    state.colliderCount = activeColliders.length;
  }

  function applyAtmosphereAndLights(quality) {
    const atm = layout.atmosphere;
    if (scene.fog && scene.fog.isFogExp2) {
      scene.fog.color.setHex(atm.fogColor);
      scene.fog.density = atm.fogDensity[quality] ?? atm.fogDensity.MEDIUM;
    } else {
      scene.fog = new THREE.FogExp2(atm.fogColor, atm.fogDensity[quality] ?? atm.fogDensity.MEDIUM);
    }
    if (scene.background && scene.background.isColor) {
      scene.background.setHex(atm.skyMidColor);
    }
    if (lights.hemi) {
      lights.hemi.color.setHex(atm.hemiSkyColor);
      lights.hemi.groundColor.setHex(atm.hemiGroundColor);
      lights.hemi.intensity = atm.hemiIntensity;
    }
    if (lights.sun) {
      lights.sun.color.setHex(atm.sunColor);
      lights.sun.intensity = atm.sunIntensity;
    }
    if (lights.rimLight) {
      lights.rimLight.color.setHex(atm.rimColor);
      lights.rimLight.intensity = atm.rimIntensity;
    }
    if (groundMesh && groundMesh.material && state.groundTextures.length === 0) {
      groundMesh.material.color.setHex(0x2d5034);
      groundMesh.material.roughness = 0.94;
    }
    if (gridHelper && gridHelper.material) {
      gridHelper.material.opacity = 0.11;
    }
  }

  function rebuildFernTier(tier) {
    const tierCfg = layout.tiers[tier] || layout.tiers.MEDIUM;

    if (fern01Group) {
      envGroup.remove(fern01Group);
      fern01Group = null;
    }
    if (fern01Parts && tierCfg.fern01Count > 0) {
      const transforms = buildFernTransforms(layout, layout.assets.fern_01, tierCfg.fern01Count, 303);
      fern01Group = buildInstancedMeshGroup('MysticFern01Instanced', fern01Parts, transforms);
      envGroup.add(fern01Group);
      state.fernInstances.fern_01 = transforms.length;
    } else {
      state.fernInstances.fern_01 = 0;
    }

    if (fern02Group) {
      envGroup.remove(fern02Group);
      fern02Group = null;
    }
    if (fern02Parts && tierMeetsRequirement(tier, layout.assets.fern_02.minTier) && tierCfg.fern02Count > 0) {
      const transforms = buildFernTransforms(layout, layout.assets.fern_02, tierCfg.fern02Count, 709);
      fern02Group = buildInstancedMeshGroup('MysticFern02Instanced', fern02Parts, transforms);
      envGroup.add(fern02Group);
      state.fernInstances.fern_02 = transforms.length;
    } else {
      state.fernInstances.fern_02 = 0;
    }
  }

  function applyQuality(nextQuality) {
    const q = nextQuality === 'LOW' || nextQuality === 'HIGH' ? nextQuality : 'MEDIUM';
    state.quality = q;
    const tierCfg = layout.tiers[q] || layout.tiers.MEDIUM;
    applyAtmosphereAndLights(q);

    for (const arch of archEntries) {
      arch.obj.visible = tierMeetsRequirement(q, arch.minTier);
      arch.obj.traverse((c) => {
        if (c.isMesh) {
          c.castShadow = tierCfg.castEnvShadows && layout.assets.ruin_arch_01.castShadow;
          c.receiveShadow = layout.assets.ruin_arch_01.receiveShadow;
        }
      });
    }
    for (const rock of rockEntries) {
      rock.obj.visible = rock.slotIndex < tierCfg.rockSlots;
      rock.obj.traverse((c) => {
        if (c.isMesh) {
          c.castShadow = tierCfg.castEnvShadows && layout.assets.rock_moss_01.castShadow;
          c.receiveShadow = layout.assets.rock_moss_01.receiveShadow;
        }
      });
    }
    if (altarObj) {
      altarObj.traverse((c) => {
        if (c.isMesh) {
          c.castShadow = tierCfg.castEnvShadows && layout.assets.rune_altar_01.castShadow;
          c.receiveShadow = layout.assets.rune_altar_01.receiveShadow;
        }
      });
    }
    if (panoramaMesh) {
      panoramaMesh.visible = layout.backdrop.usePanoramaGlb && tierCfg.enablePanorama;
    }
    if (skyDome) {
      skyDome.visible = !(panoramaMesh && panoramaMesh.visible);
    }

    rebuildFernTier(q);
    rebuildActiveColliders();
  }

  function resolveCircleCollision(x, z, entityRadius = 0.45) {
    let outX = x;
    let outZ = z;
    let collided = false;
    for (let i = 0; i < activeColliders.length; i++) {
      const c = activeColliders[i];
      const dx = outX - c.x;
      const dz = outZ - c.z;
      const minDist = c.radius + entityRadius;
      const distSq = dx * dx + dz * dz;
      if (distSq < minDist * minDist) {
        collided = true;
        const dist = Math.sqrt(Math.max(distSq, 0.0001));
        const push = minDist - dist;
        outX += (dx / dist) * push;
        outZ += (dz / dist) * push;
      }
    }
    return { x: outX, z: outZ, collided };
  }

  async function init() {
    state.status = 'LOADING';
    try {
      // 1. Pasang shader langit gradasi + fog + pencahayaan + kontur tanah terlebih dulu (non-blocking).
      skyDome = createGradientSkyDome(layout.atmosphere);
      envGroup.add(skyDome);
      applyTerrainHeightToGround(groundMesh);
      applyAtmosphereAndLights(state.quality);

      // 2. Coba muat tekstur tanah 1K-JPG secara paralel tanpa menghalangi load GLB.
      tryApplyGroundTextures(assetsBaseUrl, groundMesh, layout).then((res) => {
        if (res.applied) {
          state.groundTextures = res.loaded;
          onStatus({ ...getStatus(), scope: 'GROUND_TEXTURES' });
        }
      });

      // 3. Muat model utama Mystic Forest secara aman dengan try/catch + timeout per aset.
      const loadAltar = async () => {
        const spec = layout.assets.rune_altar_01;
        const found = await fetchGlbCandidates(modelsBaseUrl, spec.file, spec.fallbackFiles);
        if (!found) {
          state.failedAssets.push(spec.file);
          return false;
        }
        try {
          const gltf = await parseGlbBuffer(loader, found.buffer);
          const root = gltf.scene;
          root.name = 'MysticRuneAltar01';
          normalizeModelRoot(root, { targetMaxDim: spec.targetMaxDim });
          const slot = spec.slots[0];
          root.scale.multiplyScalar(slot.scale);
          root.rotation.y = slot.rotationY;
          root.position.set(slot.x, getGroundY(slot.x, slot.z) + slot.offsetY, slot.z);
          envGroup.add(root);
          altarObj = root;
          if (fallbackCrystal) fallbackCrystal.visible = false;
          state.loadedAssets.push('rune_altar_01');
          return true;
        } catch (err) {
          console.warn('[DenzMysticForest] Parse rune_altar_01 gagal:', err);
          state.failedAssets.push(spec.file);
          return false;
        }
      };

      const loadArches = async () => {
        const spec = layout.assets.ruin_arch_01;
        const found = await fetchGlbCandidates(modelsBaseUrl, spec.file, spec.fallbackFiles);
        if (!found) {
          state.failedAssets.push(spec.file);
          return false;
        }
        try {
          const gltf = await parseGlbBuffer(loader, found.buffer);
          const template = gltf.scene;
          normalizeModelRoot(template, { targetHeight: spec.targetHeight });

          for (const slot of spec.slots) {
            const clone = template.clone(true);
            clone.name = `MysticRuinArch_${slot.id}`;
            clone.scale.multiplyScalar(slot.scale);
            clone.rotation.y = slot.rotationY;
            const gy = getGroundY(slot.x, slot.z) + slot.offsetY;
            clone.position.set(slot.x, gy, slot.z);

            const half = spec.pillarHalfSpacing * slot.scale;
            const cosR = Math.cos(slot.rotationY);
            const sinR = Math.sin(slot.rotationY);
            const colliders = spec.collision ? [
              {
                id: `${slot.id}_pillar_l`,
                x: slot.x - cosR * half,
                z: slot.z + sinR * half,
                radius: spec.pillarColliderRadius * slot.scale,
              },
              {
                id: `${slot.id}_pillar_r`,
                x: slot.x + cosR * half,
                z: slot.z - sinR * half,
                radius: spec.pillarColliderRadius * slot.scale,
              },
            ] : [];

            envGroup.add(clone);
            archEntries.push({ obj: clone, minTier: slot.minTier || spec.minTier, colliders });
          }
          disposeObjectSubtree(template);
          state.loadedAssets.push(found.fileName === spec.file ? 'ruin_arch_01' : 'ruin_arch_01 (fallback ZWSP)');
          return true;
        } catch (err) {
          console.warn('[DenzMysticForest] Parse ruin_arch_01 gagal:', err);
          state.failedAssets.push(spec.file);
          return false;
        }
      };

      const loadRocks = async () => {
        const spec = layout.assets.rock_moss_01;
        const found = await fetchGlbCandidates(modelsBaseUrl, spec.file, spec.fallbackFiles);
        if (!found) {
          state.failedAssets.push(spec.file);
          return false;
        }
        try {
          const gltf = await parseGlbBuffer(loader, found.buffer);
          const template = gltf.scene;
          const baseSize = normalizeModelRoot(template, { targetMaxDim: spec.targetMaxDim });
          const baseRadius = Math.max(baseSize.x, baseSize.z) * spec.colliderScale;
          const slots = buildRockSlots(layout, layout.tiers.HIGH);

          slots.forEach((slot, idx) => {
            const clone = template.clone(true);
            clone.name = `MysticRock_${slot.id}`;
            clone.scale.multiplyScalar(slot.scale);
            clone.rotation.y = slot.rotationY;
            clone.position.set(slot.x, getGroundY(slot.x, slot.z) + slot.offsetY, slot.z);
            envGroup.add(clone);
            rockEntries.push({
              obj: clone,
              slotIndex: idx,
              collider: spec.collision ? {
                id: slot.id,
                x: slot.x,
                z: slot.z,
                radius: Math.max(0.85, baseRadius * slot.scale),
              } : null,
            });
          });
          disposeObjectSubtree(template);
          state.loadedAssets.push('rock_moss_01');
          return true;
        } catch (err) {
          console.warn('[DenzMysticForest] Parse rock_moss_01 gagal:', err);
          state.failedAssets.push(spec.file);
          return false;
        }
      };

      const loadFern = async (key) => {
        const spec = layout.assets[key];
        const found = await fetchGlbCandidates(modelsBaseUrl, spec.file, spec.fallbackFiles);
        if (!found) {
          state.failedAssets.push(spec.file);
          return false;
        }
        try {
          const gltf = await parseGlbBuffer(loader, found.buffer);
          const extracted = extractNormalizedInstancingParts(gltf.scene, { targetHeight: spec.targetHeight });
          disposeObjectSubtree(gltf.scene);
          if (extracted.parts.length === 0) {
            state.failedAssets.push(spec.file);
            return false;
          }
          if (key === 'fern_01') fern01Parts = extracted.parts;
          if (key === 'fern_02') fern02Parts = extracted.parts;
          state.loadedAssets.push(key);
          return true;
        } catch (err) {
          console.warn(`[DenzMysticForest] Parse ${key} gagal:`, err);
          state.failedAssets.push(spec.file);
          return false;
        }
      };

      // Muat struktur inti terlebih dahulu, lalu vegetasi pakis (dan fern_02 hanya bila diperlukan di HIGH).
      await Promise.all([loadAltar(), loadArches(), loadRocks()]);
      await loadFern('fern_01');
      if (state.quality === 'HIGH') {
        await loadFern('fern_02');
      } else {
        // Lazy-load fern_02 di latar belakang saat tidak mengganggu frame awal bila user naik ke HIGH nanti
        setTimeout(() => {
          if (!fern02Parts) {
            loadFern('fern_02').then((ok) => {
              if (ok && state.quality === 'HIGH') {
                rebuildFernTier(state.quality);
                onStatus(getStatus());
              }
            });
          }
        }, 2500);
      }

      // env_panorama_01.glb hanya dimuat jika secara eksplisit diaktifkan pada layout
      if (layout.backdrop.usePanoramaGlb && tierMeetsRequirement(state.quality, layout.backdrop.minTier)) {
        const pano = await fetchGlbCandidates(modelsBaseUrl, layout.backdrop.file, []);
        if (pano) {
          try {
            const gltf = await parseGlbBuffer(loader, pano.buffer);
            panoramaMesh = gltf.scene;
            panoramaMesh.name = 'MysticForestPanoramaFallback';
            normalizeModelRoot(panoramaMesh, { targetMaxDim: layout.backdrop.radius * 2 });
            panoramaMesh.position.y = layout.backdrop.offsetY;
            panoramaMesh.traverse((c) => {
              if (c.isMesh && c.material) {
                const mats = Array.isArray(c.material) ? c.material : [c.material];
                mats.forEach((m) => { if (m) m.side = THREE.BackSide; });
              }
            });
            envGroup.add(panoramaMesh);
            state.backdropMode = 'PANORAMA_GLB';
            state.loadedAssets.push('env_panorama_01');
          } catch (e) {
            console.warn('[DenzMysticForest] Panorama fallback ke shader langit:', e);
          }
        }
      }

      applyQuality(state.quality);

      if (state.loadedAssets.length === 0) {
        state.status = 'FALLBACK';
        if (fallbackCrystal) fallbackCrystal.visible = true;
      } else if (state.failedAssets.length > 0) {
        state.status = 'PARTIAL';
      } else {
        state.status = 'READY';
      }
      onStatus(getStatus());
      return getStatus();
    } catch (fatal) {
      console.error('[DenzMysticForest] Fallback ke renderer lama:', fatal);
      state.status = 'FALLBACK';
      if (fallbackCrystal) fallbackCrystal.visible = true;
      onStatus(getStatus());
      return getStatus();
    }
  }

  function getStatus() {
    return {
      status: state.status,
      quality: state.quality,
      backdropMode: state.backdropMode,
      loadedAssets: [...state.loadedAssets],
      failedAssets: [...state.failedAssets],
      groundTextures: [...state.groundTextures],
      colliderCount: state.colliderCount,
      fernInstances: { ...state.fernInstances },
    };
  }

  return {
    root: envGroup,
    init,
    applyQuality,
    getGroundY,
    resolveCircleCollision,
    getStatus,
    layout,
  };
}
