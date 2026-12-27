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

/** Pastikan vertexColors mati jika geometry tidak punya atribut color (mencegah warna putih/pucat). */
function sanitizeMeshMaterials(root, { emissiveIntensityCap = null } = {}) {
  root.traverse((child) => {
    if (!child.isMesh) return;
    const hasColorAttr = Boolean(child.geometry && child.geometry.attributes && child.geometry.attributes.color);
    const mats = Array.isArray(child.material) ? child.material : [child.material];
    for (const mat of mats) {
      if (!mat) continue;
      if (!hasColorAttr && mat.vertexColors) {
        mat.vertexColors = false;
      }
      if (emissiveIntensityCap !== null && mat.emissiveIntensity !== undefined && mat.emissiveIntensity > emissiveIntensityCap) {
        mat.emissiveIntensity = emissiveIntensityCap;
      }
      mat.needsUpdate = true;
    }
  });
}

/**
 * Ekstrak tekstur PNG/JPG tertanam dari GLB yang memakai KHR_materials_pbrSpecularGlossiness
 * (extension yang sudah dihapus dari GLTFLoader Three.js r148+, penyebab pakis fern_01/02 jadi putih!).
 */
async function extractSpecGlossMaterialMap(glbBuffer) {
  const result = new Map();
  try {
    const view = new DataView(glbBuffer);
    if (glbBuffer.byteLength < 20 || view.getUint32(0, true) !== 0x46546c67) {
      return result;
    }
    const jsonLen = view.getUint32(12, true);
    const jsonType = view.getUint32(16, true);
    if (jsonType !== 0x4e4f534a || 20 + jsonLen > glbBuffer.byteLength) {
      return result;
    }
    const jsonBytes = new Uint8Array(glbBuffer, 20, jsonLen);
    const gltfJson = JSON.parse(new TextDecoder('utf-8').decode(jsonBytes));
    const hasSpecGloss = Array.isArray(gltfJson.extensionsUsed) &&
      gltfJson.extensionsUsed.includes('KHR_materials_pbrSpecularGlossiness');
    if (!hasSpecGloss || !Array.isArray(gltfJson.materials)) {
      return result;
    }

    const binHeaderOffset = 20 + jsonLen;
    if (binHeaderOffset + 8 > glbBuffer.byteLength) return result;
    const binLen = view.getUint32(binHeaderOffset, true);
    const binType = view.getUint32(binHeaderOffset + 4, true);
    if (binType !== 0x004e4942) return result;
    const binStart = binHeaderOffset + 8;
    const binBytes = new Uint8Array(glbBuffer, binStart, Math.min(binLen, glbBuffer.byteLength - binStart));

    const bufferViews = gltfJson.bufferViews || [];
    const images = gltfJson.images || [];
    const textures = gltfJson.textures || [];
    const texLoader = new THREE.TextureLoader();
    const decodedTexCache = new Map();

    const loadTexByIndex = async (texIdx, isColor) => {
      if (typeof texIdx !== 'number' || !textures[texIdx]) return null;
      const cacheKey = `${texIdx}:${isColor ? 'srgb' : 'lin'}`;
      if (decodedTexCache.has(cacheKey)) return decodedTexCache.get(cacheKey);
      const srcIdx = textures[texIdx].source;
      const img = images[srcIdx];
      if (!img || typeof img.bufferView !== 'number') return null;
      const bv = bufferViews[img.bufferView];
      if (!bv) return null;
      const byteOffset = bv.byteOffset || 0;
      const slice = binBytes.subarray(byteOffset, byteOffset + bv.byteLength);
      const mime = img.mimeType || 'image/png';
      const blob = new Blob([slice], { type: mime });
      const objUrl = URL.createObjectURL(blob);
      try {
        const tex = await new Promise((resolve, reject) => {
          texLoader.load(objUrl, resolve, undefined, reject);
        });
        tex.flipY = false; // Sesuai konvensi UV glTF 2.0
        if (isColor) tex.colorSpace = THREE.SRGBColorSpace;
        tex.wrapS = THREE.RepeatWrapping;
        tex.wrapT = THREE.RepeatWrapping;
        tex.needsUpdate = true;
        decodedTexCache.set(cacheKey, tex);
        return tex;
      } catch (e) {
        console.warn(`[DenzMysticForest][SpecGloss] Gagal decode texture #${texIdx}:`, e?.message || e);
        return null;
      } finally {
        URL.revokeObjectURL(objUrl);
      }
    };

    for (const matDef of gltfJson.materials) {
      const sg = matDef?.extensions?.KHR_materials_pbrSpecularGlossiness;
      if (!sg) continue;
      const diffuseTex = sg.diffuseTexture ? await loadTexByIndex(sg.diffuseTexture.index, true) : null;
      const normalTex = matDef.normalTexture ? await loadTexByIndex(matDef.normalTexture.index, false) : null;
      const keyName = String(matDef.name || '').trim().toLowerCase();
      const isAlphaBlend = matDef.alphaMode === 'BLEND' || matDef.alphaMode === 'MASK';
      result.set(keyName, {
        name: matDef.name || '',
        diffuseTex,
        normalTex,
        isAlphaBlend,
        diffuseFactor: sg.diffuseFactor || [1, 1, 1, 1],
      });
    }
  } catch (err) {
    console.warn('[DenzMysticForest][SpecGloss] Ekstraksi gagal; pakai fallback warna hijau:', err);
  }
  return result;
}

/**
 * Mengekstrak part geometry + material dari model GLB (mendukung multi-mesh/primitive)
 * dan membakar transform lokal terhadap root agar siap dipakai oleh InstancedMesh.
 * Memperbaiki material KHR_materials_pbrSpecularGlossiness agar pakis tampil hijau bertekstur.
 */
function extractNormalizedInstancingParts(modelRoot, opts, specGlossMap = null) {
  const normalizedSize = normalizeModelRoot(modelRoot, opts);
  modelRoot.updateMatrixWorld(true);
  const invRoot = new THREE.Matrix4().copy(modelRoot.matrixWorld).invert();
  const parts = [];

  modelRoot.traverse((child) => {
    if (!child.isMesh || !child.geometry) return;
    const geom = child.geometry.clone();
    const relMatrix = new THREE.Matrix4().multiplyMatrices(invRoot, child.matrixWorld);
    geom.applyMatrix4(relMatrix);

    const hasColorAttr = Boolean(geom.attributes && geom.attributes.color);
    const rawMat = Array.isArray(child.material) ? child.material[0] : child.material;
    const matNameKey = String(rawMat?.name || '').trim().toLowerCase();
    const sgMatch = specGlossMap && specGlossMap.has(matNameKey) ? specGlossMap.get(matNameKey) : null;

    let mat;
    if (sgMatch && sgMatch.diffuseTex) {
      mat = new THREE.MeshStandardMaterial({
        name: sgMatch.name || matNameKey,
        map: sgMatch.diffuseTex,
        normalMap: sgMatch.normalTex || null,
        color: 0xffffff,
        roughness: 0.86,
        metalness: 0.0,
        side: THREE.DoubleSide,
        vertexColors: hasColorAttr,
        alphaTest: sgMatch.isAlphaBlend ? 0.38 : 0.0,
        transparent: false,
      });
    } else {
      mat = rawMat ? rawMat.clone() : new THREE.MeshStandardMaterial({ color: 0x2f6b3a, roughness: 0.86 });
      if (!hasColorAttr) {
        mat.vertexColors = false;
      }
      if (mat.isMeshStandardMaterial || mat.isMeshPhysicalMaterial) {
        mat.side = THREE.DoubleSide;
        mat.metalness = 0.0;
        mat.roughness = Math.min(1, Math.max(0.65, mat.roughness ?? 0.86));
        if (mat.map) {
          if (mat.transparent || mat.alphaTest > 0) {
            mat.alphaTest = Math.max(mat.alphaTest || 0, 0.38);
            mat.transparent = false;
          }
        } else {
          // Jangan pernah biarkan pakis tanpa tekstur tampil putih pucat
          mat.color.setHex(matNameKey.includes('root') ? 0x4b3d2b : 0x2f6b3a);
        }
      }
    }
    mat.needsUpdate = true;
    parts.push({ geometry: geom, material: mat });
  });

  return { parts, normalizedSize };
}

/** Shader gradasi langit Mystic Forest (disinkronkan dengan FogExp2, aman di LOW/MEDIUM/HIGH). */
function createGradientSkyDome(atmosphere) {
  const sunDir = new THREE.Vector3(
    atmosphere.sunDirection.x,
    atmosphere.sunDirection.y,
    atmosphere.sunDirection.z
  ).normalize();

  const geo = new THREE.SphereGeometry(140, 28, 18);
  const mat = new THREE.ShaderMaterial({
    side: THREE.BackSide,
    depthWrite: false,
    depthTest: true,
    fog: false,
    uniforms: {
      uTopColor: { value: new THREE.Color(atmosphere.skyTopColor) },
      uMidColor: { value: new THREE.Color(atmosphere.skyMidColor) },
      uHorizonColor: { value: new THREE.Color(atmosphere.skyHorizonColor) },
      uSunGlowColor: { value: new THREE.Color(atmosphere.sunGlowColor) },
      uSunDir: { value: sunDir },
    },
    vertexShader: `
      varying vec3 vLocalDir;
      void main() {
        vLocalDir = normalize(position);
        gl_Position = projectionMatrix * modelViewMatrix * vec4(position, 1.0);
      }
    `,
    fragmentShader: `
      uniform vec3 uTopColor;
      uniform vec3 uMidColor;
      uniform vec3 uHorizonColor;
      uniform vec3 uSunGlowColor;
      uniform vec3 uSunDir;
      varying vec3 vLocalDir;
      void main() {
        float h = clamp(vLocalDir.y, 0.0, 1.0);
        vec3 col = mix(uHorizonColor, uMidColor, smoothstep(0.0, 0.28, h));
        col = mix(col, uTopColor, smoothstep(0.24, 0.85, h));
        float sunAmt = max(dot(normalize(vLocalDir), uSunDir), 0.0);
        col += uSunGlowColor * pow(sunAmt, 10.0) * 0.22;
        col += uSunGlowColor * pow(sunAmt, 96.0) * 0.42;
        gl_FragColor = vec4(col, 1.0);
        #include <colorspace_fragment>
      }
    `,
  });
  const mesh = new THREE.Mesh(geo, mat);
  mesh.name = 'MysticForestSkyShaderDome';
  mesh.renderOrder = -100;
  mesh.frustumCulled = false;
  return mesh;
}

/**
 * Tekstur tanah hutan lumut prosedural (CanvasTexture 256x256) sebagai fallback visual kaya
 * apabila ground_moss_{diff,nor,rough}.jpg belum tersedia di assets.
 */
function createProceduralMossGroundTexture(repeat = 12) {
  try {
    const canvas = document.createElement('canvas');
    canvas.width = 256;
    canvas.height = 256;
    const ctx = canvas.getContext('2d');
    if (!ctx) return null;

    ctx.fillStyle = '#2a472e';
    ctx.fillRect(0, 0, 256, 256);

    const rng = createSeededRandom(90210);
    // Bercak tanah lembap & lumut hijau tua/muda
    for (let i = 0; i < 420; i++) {
      const x = rng() * 256;
      const y = rng() * 256;
      const r = 4 + rng() * 20;
      const shade = rng();
      if (shade < 0.45) {
        ctx.fillStyle = `rgba(34, 62, 34, ${0.18 + rng() * 0.22})`;
      } else if (shade < 0.78) {
        ctx.fillStyle = `rgba(56, 94, 48, ${0.14 + rng() * 0.2})`;
      } else {
        ctx.fillStyle = `rgba(60, 52, 38, ${0.16 + rng() * 0.18})`;
      }
      ctx.beginPath();
      ctx.arc(x, y, r, 0, Math.PI * 2);
      ctx.fill();
    }
    // Kerikil halus & serat rumput kecil
    for (let i = 0; i < 900; i++) {
      const x = rng() * 256;
      const y = rng() * 256;
      const sz = 1 + rng() * 2.4;
      ctx.fillStyle = rng() > 0.35
        ? `rgba(74, 118, 60, ${0.22 + rng() * 0.25})`
        : `rgba(92, 86, 72, ${0.2 + rng() * 0.2})`;
      ctx.fillRect(x, y, sz, sz);
    }

    const tex = new THREE.CanvasTexture(canvas);
    tex.wrapS = THREE.RepeatWrapping;
    tex.wrapT = THREE.RepeatWrapping;
    tex.repeat.set(repeat, repeat);
    tex.colorSpace = THREE.SRGBColorSpace;
    tex.needsUpdate = true;
    return tex;
  } catch {
    return null;
  }
}

/** Membangun daftar slot batu pembatas secara deterministik (kluster tengah terlihat + ring luar). */
function buildRockSlots(layout, tierCfg) {
  const rng = createSeededRandom(layout.seed + 101);
  const spec = layout.assets.rock_moss_01;
  const overrides = spec.slotOverrides || [];
  const totalMax = layout.tiers.HIGH.rockSlots;
  const count = Math.min(totalMax, tierCfg.rockSlots);
  const gateAngles = [Math.PI * 0.5, -Math.PI * 0.5, 0, Math.PI];
  const slots = [];

  for (let i = 0; i < totalMax; i++) {
    const id = `rock_${String(i).padStart(2, '0')}`;
    const ov = overrides.find((o) => o.id === id);
    if (ov) {
      slots.push({
        id,
        x: ov.x,
        z: ov.z,
        scale: ov.scale ?? 1.0,
        rotationY: ov.rotationY ?? 0,
        offsetY: ov.offsetY ?? -0.16,
        activeInTier: i < count,
      });
      continue;
    }
    const baseAngle = ((i - overrides.length) / Math.max(1, totalMax - overrides.length)) * Math.PI * 2 + (rng() - 0.5) * 0.22;
    const isNearGate = gateAngles.some((ga) => {
      const diff = Math.abs(Math.atan2(Math.sin(baseAngle - ga), Math.cos(baseAngle - ga)));
      return diff < 0.20;
    });
    const useInner = i % 3 === 0 && !isNearGate;
    const rMin = useInner ? layout.zones.midRockRadiusMin : layout.zones.perimeterRadiusMin;
    const rMax = useInner ? layout.zones.midRockRadiusMax : layout.zones.perimeterRadiusMax;
    const rBase = isNearGate ? layout.zones.perimeterRadiusMax : rMin + rng() * (rMax - rMin);
    slots.push({
      id,
      x: Math.cos(baseAngle) * rBase,
      z: Math.sin(baseAngle) * rBase,
      scale: 0.78 + rng() * 0.78,
      rotationY: rng() * Math.PI * 2,
      offsetY: -0.16 - rng() * 0.08,
      activeInTier: i < count,
    });
  }
  return slots;
}

/** Membangun transform deterministik untuk instanced pakis (menghindari area spawn & tengah altar). */
function buildFernTransforms(layout, spec, count, seedOffset) {
  const rng = createSeededRandom(layout.seed + seedOffset);
  const transforms = [];
  const altar = layout.zones.altarCenter;
  let attempts = 0;

  while (transforms.length < count && attempts < count * 10) {
    attempts++;
    const angle = rng() * Math.PI * 2;
    const radius = spec.ringInnerRadius + Math.pow(rng(), 0.70) * (spec.ringOuterRadius - spec.ringInnerRadius);
    const x = Math.cos(angle) * radius;
    const z = Math.sin(angle) * radius;

    // Jaga jalur tengah utara-selatan dan area spawn/altar tetap jelas terlihat
    if (Math.abs(x) < 2.15 && z > -12.5 && z < 12.5) continue;
    if (Math.hypot(x, z) < layout.zones.spawnSafeRadius + 1.0) continue;
    if (Math.hypot(x - altar.x, z - altar.z) < 2.8) continue;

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
 * Jika file belum tersedia, mempertahankan tekstur Canvas prosedural lumut/tanah.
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

/** Mengadaptasi kontur vertex ground plane ke getGroundY(x, z). */
function applyTerrainHeightToGround(groundMesh) {
  if (!groundMesh || !groundMesh.geometry) return;
  const pos = groundMesh.geometry.attributes?.position;
  if (!pos) return;
  for (let i = 0; i < pos.count; i++) {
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
    groundTexLoaded: false,
    groundTextureMode: 'FLAT_FALLBACK',
    skyDomeActive: false,
    activePoseMode: 'INIT',
    fallbackUsed: false,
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
      scene.background.setHex(atm.skyHorizonColor);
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
    if (gridHelper && gridHelper.material) {
      gridHelper.material.opacity = 0.08;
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
      state.skyDomeActive = skyDome.visible;
    }

    rebuildFernTier(q);
    rebuildActiveColliders();
  }

  /** Selaraskan posisi sky dome ke kamera XZ agar tidak pernah terpotong tepi arena. */
  function update(camera) {
    if (skyDome && skyDome.visible && camera) {
      skyDome.position.set(camera.position.x, 0, camera.position.z);
    }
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

  function setActivePoseMode(mode) {
    state.activePoseMode = String(mode || 'UNKNOWN');
  }

  async function init() {
    state.status = 'LOADING';
    try {
      // 1. Pasang sky dome shader gradasi + FogExp2 + pencahayaan + kontur tanah + tekstur prosedural awal
      skyDome = createGradientSkyDome(layout.atmosphere);
      envGroup.add(skyDome);
      state.skyDomeActive = true;
      applyTerrainHeightToGround(groundMesh);

      if (groundMesh && groundMesh.material) {
        const procTex = createProceduralMossGroundTexture(layout.groundTextures.repeat);
        if (procTex) {
          groundMesh.material.map = procTex;
          groundMesh.material.color.setHex(0xffffff);
          groundMesh.material.roughness = 0.94;
          groundMesh.material.needsUpdate = true;
          state.groundTextureMode = 'PROCEDURAL_CANVAS';
        } else {
          groundMesh.material.color.setHex(0x2d5034);
          groundMesh.material.roughness = 0.94;
          state.groundTextureMode = 'FLAT_FALLBACK';
        }
      }
      applyAtmosphereAndLights(state.quality);

      // 2. Coba muat tekstur tanah 1K-JPG opsional secara paralel (upgrade jika file tersedia)
      tryApplyGroundTextures(assetsBaseUrl, groundMesh, layout).then((res) => {
        if (res.applied) {
          state.groundTextures = res.loaded;
          state.groundTexLoaded = true;
          state.groundTextureMode = 'PBR_JPG';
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
          sanitizeMeshMaterials(root, { emissiveIntensityCap: spec.emissiveIntensityCap });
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
          sanitizeMeshMaterials(template);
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
          sanitizeMeshMaterials(template);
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
          const [specGlossMap, gltf] = await Promise.all([
            extractSpecGlossMaterialMap(found.buffer),
            parseGlbBuffer(loader, found.buffer),
          ]);
          const extracted = extractNormalizedInstancingParts(
            gltf.scene,
            { targetHeight: spec.targetHeight },
            specGlossMap
          );
          disposeObjectSubtree(gltf.scene);
          if (extracted.parts.length === 0) {
            state.failedAssets.push(spec.file);
            return false;
          }
          if (key === 'fern_01') fern01Parts = extracted.parts;
          if (key === 'fern_02') fern02Parts = extracted.parts;
          state.loadedAssets.push(specGlossMap.size > 0 ? `${key} (specGloss fixed)` : key);
          return true;
        } catch (err) {
          console.warn(`[DenzMysticForest] Parse ${key} gagal:`, err);
          state.failedAssets.push(spec.file);
          return false;
        }
      };

      await Promise.all([loadAltar(), loadArches(), loadRocks()]);
      await loadFern('fern_01');
      if (state.quality === 'HIGH') {
        await loadFern('fern_02');
      } else {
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
        state.fallbackUsed = true;
        if (fallbackCrystal) fallbackCrystal.visible = true;
      } else if (state.failedAssets.length > 0) {
        state.status = 'PARTIAL';
        state.fallbackUsed = true;
      } else {
        state.status = 'READY';
        state.fallbackUsed = false;
      }
      onStatus(getStatus());
      return getStatus();
    } catch (fatal) {
      console.error('[DenzMysticForest] Fallback ke renderer lama:', fatal);
      state.status = 'FALLBACK';
      state.fallbackUsed = true;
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
      groundTexLoaded: state.groundTexLoaded,
      groundTextureMode: state.groundTextureMode,
      groundTextures: [...state.groundTextures],
      skyDomeActive: state.skyDomeActive,
      activePoseMode: state.activePoseMode,
      fallbackUsed: state.fallbackUsed,
      colliderCount: state.colliderCount,
      fernInstances: { ...state.fernInstances },
    };
  }

  return {
    root: envGroup,
    init,
    update,
    applyQuality,
    getGroundY,
    resolveCircleCollision,
    setActivePoseMode,
    getStatus,
    layout,
  };
}
