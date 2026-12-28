import * as THREE from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';

const rootEl = document.getElementById('previewRoot');
const ASSETS_BASE_URL = 'https://appassets.androidplatform.net/assets/';
const MODELS_BASE_URL = `${ASSETS_BASE_URL}models/`;
const CELEBRATE_CLIP_PATTERN = /brag|clap|celebrat|cheer|victory|dance|emote|boxing|skill_03|arise/i;
const IDLE_CLIP_PATTERN = /idle|stand|breath/i;

function notifyHost(eventType, payload) {
  if (window.AndroidStudioPreviewBridge && typeof window.AndroidStudioPreviewBridge.onPreviewEvent === 'function') {
    try {
      window.AndroidStudioPreviewBridge.onPreviewEvent(eventType, JSON.stringify(payload || {}));
    } catch (e) {}
  }
}

const state = {
  modelFile: null,
  fallbackFile: null,
  preferredCelebrationClip: null,
  ready: false,
  celebrating: false,
  celebrationTimer: 0,
  targetYawOffset: 0,
  currentYawOffset: 0,
  activeClipName: null,
  loadRequestId: 0,
  isAvaturnRig: false,
  bounceTimer: 0,
  activeWeaponType: 'none',
  activeWeaponModelPath: null,
  activeWeaponSource: 'NONE',
  weaponSocketMode: 'NONE',
  weaponAttached: false,
  boneFoundName: null,
  weaponClipCount: 0,
  weaponWorldDim: 0,
  weaponLoadRequestId: 0,
  muzzleFlashTimer: 0,
  recoilAmount: 0,
  recoilPosZ: 0,
  recoilPitchX: 0,
};

const modelCache = new Map();
const weaponBufferCache = new Map();
const weaponThumbCache = new Map();
let cachedAvaturnClapClip = null;
let scene = null;
let camera = null;
let renderer = null;
let stageGroup = null;
let activeModel = null;
let activeWeaponSocket = null;
let activeWeaponMesh = null;
let activeMuzzleFlash = null;
let activeRightHandBone = null;
let activeRightShoulderBone = null;
let activeRightArmBone = null;
let activeRightForeArmBone = null;
let activeRightArmBaseQuat = null;
let activeRightForeArmBaseQuat = null;
let activeMixer = null;
let activeAction = null;
const actionsMap = new Map();
let pedestalRing = null;
let dragPointer = null;
const loader = new GLTFLoader();

function resize() {
  if (!renderer || !camera || !rootEl) return;
  const w = Math.max(16, rootEl.clientWidth || window.innerWidth || 320);
  const h = Math.max(16, rootEl.clientHeight || window.innerHeight || 220);
  camera.aspect = w / h;
  camera.updateProjectionMatrix();
  renderer.setSize(w, h, false);
}

async function fetchGlbBuffer(fileName) {
  if (!fileName) return null;
  if (modelCache.has(fileName)) return modelCache.get(fileName);
  try {
    const resp = await fetch(MODELS_BASE_URL + encodeURIComponent(fileName), { cache: 'no-store' });
    if (!resp.ok) return null;
    const buf = await resp.arrayBuffer();
    if (!buf || buf.byteLength < 64) return null;
    modelCache.set(fileName, buf);
    return buf;
  } catch (e) {
    return null;
  }
}

function parseGlb(buffer) {
  return new Promise((resolve, reject) => {
    loader.parse(buffer.slice(0), '', resolve, reject);
  });
}

async function ensureAvaturnClapClip() {
  if (cachedAvaturnClapClip) return cachedAvaturnClapClip;
  const buf = await fetchGlbBuffer('avatar_brag_claps.glb');
  if (!buf) return null;
  try {
    const gltf = await parseGlb(buf);
    const clips = Array.isArray(gltf.animations) ? gltf.animations : [];
    cachedAvaturnClapClip =
      clips.find((c) => c.name === 'Brag_n_Claps_Clean') ||
      clips.find((c) => /clap|brag|celebrat|cheer/i.test(c.name)) ||
      clips[0] ||
      null;
    return cachedAvaturnClapClip;
  } catch (e) {
    return null;
  }
}

function findBestClip(keywordsPattern, preferredName = null) {
  const keys = Array.from(actionsMap.keys());
  if (preferredName) {
    const exact = keys.find((k) => k.toLowerCase() === String(preferredName).toLowerCase());
    if (exact) return exact;
  }
  if (keywordsPattern) {
    const hit = keys.find((k) => keywordsPattern.test(k));
    if (hit) return hit;
  }
  return null;
}

function playClip(clipName, loopOnce = false, fadeSec = 0.2, timeScale = 1.0) {
  if (!activeMixer || !clipName) return null;
  const next = actionsMap.get(clipName);
  if (!next) return null;

  next.reset();
  next.enabled = true;
  next.paused = false;
  next.setEffectiveWeight(1);
  next.setEffectiveTimeScale(timeScale);
  if (loopOnce) {
    next.setLoop(THREE.LoopOnce, 1);
    next.clampWhenFinished = true;
  } else {
    next.setLoop(THREE.LoopRepeat, Infinity);
    next.clampWhenFinished = false;
  }
  next.play();

  if (activeAction && activeAction !== next) {
    activeAction.crossFadeTo(next, fadeSec, false);
  } else {
    next.fadeIn(fadeSec);
  }
  activeAction = next;
  state.activeClipName = clipName;
  return clipName;
}

function returnToIdle() {
  state.celebrating = false;
  const idleKey = findBestClip(IDLE_CLIP_PATTERN);
  if (idleKey) {
    playClip(idleKey, false, 0.24, 1.0);
  } else if (actionsMap.size > 0) {
    const fallbackKey = Array.from(actionsMap.keys())[0];
    playClip(fallbackKey, false, 0.24, 0.7);
  }
}

function triggerCelebration(preferredClip = null, durationSec = 2.6) {
  state.celebrating = true;
  state.celebrationTimer = Math.max(1.2, Number(durationSec) || 2.6);
  state.bounceTimer = 0.65;

  const targetClip =
    findBestClip(/brag|clap|celebrat|cheer/i, preferredClip || state.preferredCelebrationClip) ||
    findBestClip(CELEBRATE_CLIP_PATTERN, preferredClip || state.preferredCelebrationClip);

  if (targetClip) {
    playClip(targetClip, true, 0.16, 1.05);
    notifyHost('CELEBRATION_STARTED', { model: state.modelFile, clip: targetClip });
    return targetClip;
  }
  notifyHost('CELEBRATION_STARTED', { model: state.modelFile, clip: 'PROCEDURAL_HOP' });
  return 'PROCEDURAL_HOP';
}

function clearActiveWeapon() {
  activeMuzzleFlash = null;
  state.muzzleFlashTimer = 0;
  state.recoilAmount = 0;
  state.recoilPosZ = 0;
  state.recoilPitchX = 0;
  if (activeWeaponMesh) {
    if (activeWeaponMesh.parent) {
      activeWeaponMesh.parent.remove(activeWeaponMesh);
    }
    disposeTempObject3D(activeWeaponMesh);
    activeWeaponMesh = null;
  }
  state.activeWeaponSource = 'NONE';
  state.weaponAttached = false;
  state.weaponWorldDim = 0;
}

function clearWeaponSocket() {
  clearActiveWeapon();
  if (activeWeaponSocket && activeWeaponSocket.parent) {
    activeWeaponSocket.parent.remove(activeWeaponSocket);
  }
  activeWeaponSocket = null;
  activeRightHandBone = null;
  activeRightShoulderBone = null;
  activeRightArmBone = null;
  activeRightForeArmBone = null;
  activeRightArmBaseQuat = null;
  activeRightForeArmBaseQuat = null;
  state.weaponSocketMode = 'NONE';
  state.boneFoundName = null;
}

function clearCurrentModel() {
  clearWeaponSocket();
  if (activeMixer) {
    activeMixer.stopAllAction();
    activeMixer = null;
  }
  actionsMap.clear();
  activeAction = null;
  if (activeModel && stageGroup) {
    stageGroup.remove(activeModel);
    disposeTempObject3D(activeModel);
  }
  activeModel = null;
  state.activeClipName = null;
}

function normalizePreviewWeaponType(raw) {
  const key = String(raw || '').trim().toLowerCase();
  if (!key || key === 'none' || key === 'unarmed' || key === 'kosong' || key === 'empty') return 'none';
  if (key === 'rifle' || key === 'ar' || key === 'carbine' || key === 'smg') return 'rifle';
  if (key === 'shotgun' || key === 'sg' || key === 'pump') return 'shotgun';
  if (key === 'melee' || key === 'sword' || key === 'dagger' || key === 'knife' || key === 'blade') return 'melee';
  if (key === 'pistol' || key === 'gun' || key === 'handgun' || key === 'sidearm') return 'pistol';
  return 'pistol';
}

function findRightHandBoneForPreview(root) {
  if (!root) return null;
  const exactCandidates = [
    'mixamorig:RightHand',
    'RightHand',
    'mixamorigRightHand',
    'Hand_R',
    'hand_r',
    'Bip01_R_Hand',
  ];
  for (const name of exactCandidates) {
    const hit = root.getObjectByName(name);
    if (hit) return hit;
  }
  let regexHit = null;
  const fingerRe = /thumb|index|middle|ring|pinky|little/i;
  root.traverse((obj) => {
    if (!regexHit && obj.isBone && /right.?hand|hand.?_?r$/i.test(obj.name) && !fingerRe.test(obj.name)) {
      regexHit = obj;
    }
  });
  return regexHit;
}

function findBoneByNames(root, names) {
  if (!root) return null;
  for (const n of names) {
    const hit = root.getObjectByName(n);
    if (hit) return hit;
  }
  return null;
}

const _tmpSocketWorldScale = new THREE.Vector3(1, 1, 1);

function safeInvScaleComponent(v) {
  if (!Number.isFinite(v) || Math.abs(v) < 0.0001) return 1.0;
  return Math.max(0.01, Math.min(200.0, 1.0 / Math.abs(v)));
}

function countWeaponActionClips() {
  let count = 0;
  for (const key of actionsMap.keys()) {
    if (/weapon|pistol|rifle|shotgun|fire|shoot|aim|reload|melee|sword|dagger|attack/i.test(key)) {
      count++;
    }
  }
  return count;
}

function attachWeaponFallbackAnchor(socket) {
  if (!socket || !stageGroup) return socket;
  if (socket.parent) socket.parent.remove(socket);
  socket.scale.set(1, 1, 1);
  socket.rotation.set(0, 0, 0);
  socket.position.set(0.24, 1.18, 0.24);
  stageGroup.add(socket);
  state.weaponSocketMode = 'STATIC_OFFSET_FALLBACK';
  return socket;
}

function ensureWeaponWorldVisibilityGuard(wrapper, weaponType) {
  if (!wrapper) return 0;
  wrapper.visible = true;
  wrapper.traverse((obj) => {
    obj.visible = true;
    if (obj.isMesh) {
      obj.frustumCulled = false;
    }
  });
  if (stageGroup) stageGroup.updateMatrixWorld(true);
  const box = new THREE.Box3().setFromObject(wrapper);
  const sz = new THREE.Vector3();
  box.getSize(sz);
  let maxDim = Math.max(sz.x, sz.y, sz.z);
  const targetLen =
    weaponType === 'rifle' ? 0.72 :
    weaponType === 'shotgun' ? 0.68 :
    weaponType === 'melee' ? 0.50 : 0.24;

  // Guard against scale=0, degenerate bone scale, or clipped/invisible weapon mesh
  if (!Number.isFinite(maxDim) || maxDim < 0.08 || maxDim > 1.35) {
    console.warn(`[DenzStudioPreview][WeaponGuard] Dimensi senjata tidak normal (${maxDim}) untuk ${weaponType}; pindah ke fallback anchor dada/tangan.`);
    if (activeWeaponSocket) {
      attachWeaponFallbackAnchor(activeWeaponSocket);
    }
    wrapper.position.set(0, 0, 0);
    wrapper.scale.set(1, 1, 1);
    if (stageGroup) stageGroup.updateMatrixWorld(true);
    const fbBox = new THREE.Box3().setFromObject(wrapper);
    fbBox.getSize(sz);
    maxDim = Math.max(sz.x, sz.y, sz.z);
    if (Number.isFinite(maxDim) && maxDim > 0.001) {
      const fixScale = targetLen / maxDim;
      wrapper.scale.setScalar(fixScale);
      if (stageGroup) stageGroup.updateMatrixWorld(true);
      maxDim = targetLen;
    }
  }
  return Number.isFinite(maxDim) ? Number(maxDim.toFixed(3)) : 0;
}

function emitWeaponDiag(weaponType, source) {
  const payload = {
    weaponType,
    source,
    socketMode: state.weaponSocketMode,
    weaponAttached: state.weaponAttached,
    boneFoundName: state.boneFoundName,
    weaponClipCount: state.weaponClipCount,
    worldMaxDim: state.weaponWorldDim,
  };
  console.log(
    `[DenzStudioPreview][WeaponDiag] weaponAttached=${payload.weaponAttached} boneFoundName=${payload.boneFoundName || 'NONE'} weaponClipCount=${payload.weaponClipCount} type=${payload.weaponType} source=${payload.source} socket=${payload.socketMode} maxDim=${payload.worldMaxDim}`
  );
  notifyHost('WEAPON_EQUIPPED', payload);
}

function attachWeaponSocketToModel(model) {
  clearWeaponSocket();
  if (!model) return null;
  model.updateMatrixWorld(true);
  const socket = new THREE.Group();
  socket.name = 'StudioWeaponSocketRight';
  const handBone = findRightHandBoneForPreview(model);

  if (handBone) {
    handBone.updateWorldMatrix(true, false);
    handBone.getWorldScale(_tmpSocketWorldScale);
    const sx = _tmpSocketWorldScale.x;
    const sy = _tmpSocketWorldScale.y;
    const sz = _tmpSocketWorldScale.z;
    const validScale =
      Number.isFinite(sx) && Number.isFinite(sy) && Number.isFinite(sz) &&
      Math.abs(sx) >= 0.0001 && Math.abs(sy) >= 0.0001 && Math.abs(sz) >= 0.0001;

    if (validScale) {
      socket.scale.set(
        safeInvScaleComponent(sx),
        safeInvScaleComponent(sy),
        safeInvScaleComponent(sz)
      );
      handBone.add(socket);
      activeRightHandBone = handBone;
      activeRightShoulderBone = findBoneByNames(model, ['mixamorig:RightShoulder', 'RightShoulder']);
      activeRightArmBone = findBoneByNames(model, ['mixamorig:RightArm', 'RightArm', 'RightUpperArm']);
      activeRightForeArmBone = findBoneByNames(model, ['mixamorig:RightForeArm', 'RightForeArm', 'RightLowerArm']);
      activeRightArmBaseQuat = activeRightArmBone ? activeRightArmBone.quaternion.clone() : null;
      activeRightForeArmBaseQuat = activeRightForeArmBone ? activeRightForeArmBone.quaternion.clone() : null;
      state.boneFoundName = handBone.name || 'RightHand';
      state.weaponSocketMode = 'BONE_RIGHT_HAND';
    } else {
      state.boneFoundName = handBone.name || 'RightHand_BadScale';
      attachWeaponFallbackAnchor(socket);
    }
  } else {
    state.boneFoundName = null;
    attachWeaponFallbackAnchor(socket);
  }
  activeWeaponSocket = socket;
  return socket;
}

function createStudioMuzzleFlash(tipZ, tipY, scale = 1.0) {
  const mat = new THREE.MeshBasicMaterial({
    color: 0xffd56a,
    transparent: true,
    opacity: 0.92,
    depthWrite: false,
    blending: THREE.AdditiveBlending,
    side: THREE.DoubleSide,
  });
  const group = new THREE.Group();
  const planeA = new THREE.Mesh(new THREE.PlaneGeometry(0.16 * scale, 0.16 * scale), mat);
  const planeB = new THREE.Mesh(new THREE.PlaneGeometry(0.16 * scale, 0.16 * scale), mat);
  planeB.rotation.y = Math.PI / 2;
  const cone = new THREE.Mesh(new THREE.ConeGeometry(0.045 * scale, 0.22 * scale, 6), mat);
  cone.rotation.x = Math.PI / 2;
  cone.position.z = 0.08 * scale;
  group.add(planeA, planeB, cone);
  group.position.set(0, tipY, tipZ);
  group.visible = false;
  return group;
}

function triggerFire() {
  if (state.activeWeaponType === 'none' || state.activeWeaponType === 'melee' || !activeWeaponMesh) {
    return false;
  }
  const power = state.activeWeaponType === 'shotgun' ? 1.0 : (state.activeWeaponType === 'rifle' ? 0.72 : 0.52);
  state.muzzleFlashTimer = 0.11;
  state.recoilAmount = power;
  state.recoilPosZ = -power * 0.065;
  state.recoilPitchX = -power * 0.20;
  if (activeMuzzleFlash) {
    activeMuzzleFlash.visible = true;
    activeMuzzleFlash.rotation.z = Math.random() * Math.PI * 2;
  }
  notifyHost('WEAPON_FIRED', { weaponType: state.activeWeaponType, source: state.activeWeaponSource });
  return true;
}

function buildProceduralWeaponMesh(weaponType) {
  const group = new THREE.Group();
  const metal = new THREE.MeshStandardMaterial({ color: 0x3b4852, metalness: 0.72, roughness: 0.34 });
  const accent = new THREE.MeshStandardMaterial({ color: 0xd6a962, metalness: 0.55, roughness: 0.38 });
  const grip = new THREE.MeshStandardMaterial({ color: 0x1e2428, metalness: 0.15, roughness: 0.8 });

  if (weaponType === 'rifle') {
    const body = new THREE.Mesh(new THREE.BoxGeometry(0.06, 0.09, 0.44), metal);
    const barrel = new THREE.Mesh(new THREE.CylinderGeometry(0.014, 0.014, 0.28, 10), metal);
    barrel.rotation.x = Math.PI / 2;
    barrel.position.set(0, 0.018, 0.32);
    const stock = new THREE.Mesh(new THREE.BoxGeometry(0.05, 0.08, 0.18), grip);
    stock.position.set(0, -0.01, -0.26);
    const mag = new THREE.Mesh(new THREE.BoxGeometry(0.036, 0.12, 0.055), accent);
    mag.position.set(0, -0.085, 0.06);
    group.add(body, barrel, stock, mag);
  } else if (weaponType === 'shotgun') {
    const body = new THREE.Mesh(new THREE.BoxGeometry(0.065, 0.085, 0.38), metal);
    const barrel = new THREE.Mesh(new THREE.CylinderGeometry(0.022, 0.022, 0.34, 12), metal);
    barrel.rotation.x = Math.PI / 2;
    barrel.position.set(0, 0.02, 0.32);
    const pump = new THREE.Mesh(new THREE.BoxGeometry(0.072, 0.055, 0.14), accent);
    pump.position.set(0, -0.02, 0.18);
    const stock = new THREE.Mesh(new THREE.BoxGeometry(0.052, 0.085, 0.2), grip);
    stock.position.set(0, -0.025, -0.24);
    group.add(body, barrel, pump, stock);
  } else if (weaponType === 'melee') {
    const bladeGroup = new THREE.Group();
    const handle = new THREE.Mesh(new THREE.CylinderGeometry(0.018, 0.02, 0.16, 10), grip);
    const guard = new THREE.Mesh(new THREE.BoxGeometry(0.11, 0.022, 0.03), accent);
    guard.position.set(0, 0.08, 0);
    const blade = new THREE.Mesh(new THREE.BoxGeometry(0.042, 0.42, 0.012), new THREE.MeshStandardMaterial({ color: 0xcbe3ee, metalness: 0.85, roughness: 0.2 }));
    blade.position.set(0, 0.3, 0);
    const edge = new THREE.Mesh(new THREE.BoxGeometry(0.008, 0.40, 0.014), new THREE.MeshStandardMaterial({ color: 0x22e8ff, emissive: 0x00b4d8, emissiveIntensity: 0.7 }));
    edge.position.set(0, 0.295, 0.010);
    bladeGroup.add(handle, guard, blade, edge);
    // Consistent forward-ready blade orientation (+Z tilt, +Y edge up) matching arena renderer
    bladeGroup.rotation.set(Math.PI * 0.38, 0, 0);
    group.add(bladeGroup);
  } else {
    const slide = new THREE.Mesh(new THREE.BoxGeometry(0.042, 0.052, 0.22), metal);
    const handle = new THREE.Mesh(new THREE.BoxGeometry(0.036, 0.12, 0.048), grip);
    handle.position.set(0, -0.068, -0.065);
    handle.rotation.x = 0.22;
    const muzzle = new THREE.Mesh(new THREE.BoxGeometry(0.024, 0.024, 0.03), accent);
    muzzle.position.set(0, 0.008, 0.12);
    group.add(slide, handle, muzzle);
  }
  if (weaponType !== 'melee') {
    const tipZ = weaponType === 'rifle' ? 0.48 : (weaponType === 'shotgun' ? 0.50 : 0.14);
    const tipY = weaponType === 'pistol' ? 0.008 : 0.02;
    const flash = createStudioMuzzleFlash(tipZ, tipY, weaponType === 'shotgun' ? 1.3 : 1.0);
    group.add(flash);
    activeMuzzleFlash = flash;
  }
  return group;
}

function normalizeAndPlaceWeapon(wrapper, modelScene, weaponType, modelPath = '') {
  const orientGroup = new THREE.Group();
  orientGroup.name = 'StudioWeaponOrient';
  orientGroup.rotation.set(0, 0, 0);
  orientGroup.add(modelScene);

  modelScene.updateMatrixWorld(true);
  const rawBox = new THREE.Box3().setFromObject(modelScene);
  const rawSize = new THREE.Vector3();
  rawBox.getSize(rawSize);

  const pathLower = String(modelPath || '').toLowerCase();
  // Explicit Phase 1/2 barrel alignment (+Z forward, +Y top):
  // - rifle_hk416.glb exports with +X = barrel tip, -X = stock -> rotation.y = -PI/2
  // - weapon_pistol.glb exports with +Z = muzzle, -Z = grip, +Y = slide top -> rotation.y = 0
  if (pathLower.includes('rifle_hk416')) {
    orientGroup.rotation.y = -Math.PI / 2;
  } else if (pathLower.includes('weapon_pistol')) {
    orientGroup.rotation.y = 0;
  } else if (rawSize.x > rawSize.z * 1.15 && rawSize.x >= rawSize.y) {
    orientGroup.rotation.y = -Math.PI / 2;
  }
  orientGroup.updateMatrixWorld(true);

  const orientedBox = new THREE.Box3().setFromObject(orientGroup);
  const orientedSize = new THREE.Vector3();
  orientedBox.getSize(orientedSize);
  const maxDim = Math.max(0.01, orientedSize.x, orientedSize.y, orientedSize.z);
  const targetLen =
    weaponType === 'rifle' ? 0.72 :
    weaponType === 'shotgun' ? 0.68 :
    weaponType === 'melee' ? 0.50 : 0.24;
  const scaleFactor = targetLen / maxDim;
  orientGroup.scale.setScalar(scaleFactor);
  orientGroup.updateMatrixWorld(true);

  const scaledBox = new THREE.Box3().setFromObject(orientGroup);
  const center = new THREE.Vector3();
  const scaledSize = new THREE.Vector3();
  scaledBox.getCenter(center);
  scaledBox.getSize(scaledSize);

  // Anchor grip near wrapper origin so barrel projects cleanly forward along +Z
  orientGroup.position.x -= center.x;
  orientGroup.position.y -= center.y - scaledSize.y * 0.14;
  orientGroup.position.z -= scaledBox.min.z + scaledSize.z * (weaponType === 'pistol' ? 0.24 : 0.34);
  orientGroup.updateMatrixWorld(true);

  const finalBox = new THREE.Box3().setFromObject(orientGroup);
  wrapper.rotation.set(0, 0, 0);
  wrapper.position.set(0, 0, 0);
  wrapper.add(orientGroup);

  if (weaponType !== 'melee') {
    const tipZ = finalBox.max.z + 0.015;
    const tipY = finalBox.max.y * 0.72 + finalBox.min.y * 0.28;
    const flash = createStudioMuzzleFlash(tipZ, tipY, weaponType === 'shotgun' ? 1.35 : (weaponType === 'rifle' ? 1.15 : 0.85));
    wrapper.add(flash);
    activeMuzzleFlash = flash;
  }
}

async function fetchWeaponAssetBuffer(modelPath) {
  if (!modelPath) return null;
  const cleanRel = String(modelPath).replace(/^\/+/, '');
  const url = cleanRel.startsWith('https://') ? cleanRel : `${ASSETS_BASE_URL}${cleanRel}`;
  if (weaponBufferCache.has(url)) return weaponBufferCache.get(url);
  try {
    const resp = await fetch(url, { cache: 'force-cache' });
    if (!resp || !resp.ok) return null;
    const buf = await resp.arrayBuffer();
    if (!buf || buf.byteLength < 64) return null;
    weaponBufferCache.set(url, buf);
    return buf;
  } catch {
    return null;
  }
}

async function setWeapon(rawWeaponType, modelPath = null) {
  const weaponType = normalizePreviewWeaponType(rawWeaponType);
  const reqId = ++state.weaponLoadRequestId;
  state.activeWeaponType = weaponType;
  state.activeWeaponModelPath = modelPath || null;

  clearActiveWeapon();
  if (weaponType === 'none' || !activeWeaponSocket) {
    emitWeaponDiag(weaponType, 'NONE');
    return;
  }

  let glbBuf = modelPath ? await fetchWeaponAssetBuffer(modelPath) : null;
  if (reqId !== state.weaponLoadRequestId || !activeWeaponSocket) return;

  if (glbBuf) {
    try {
      const gltf = await parseGlb(glbBuf);
      if (reqId !== state.weaponLoadRequestId || !activeWeaponSocket) {
        disposeTempObject3D(gltf.scene);
        return;
      }
      clearActiveWeapon();
      const modelScene = gltf.scene;
      modelScene.traverse((child) => {
        if (child.isMesh) {
          child.castShadow = true;
          child.receiveShadow = true;
          child.frustumCulled = false;
          if (child.material && child.material.envMapIntensity !== undefined) {
            child.material.envMapIntensity = 1.15;
          }
        }
      });
      const wrapper = new THREE.Group();
      wrapper.name = `PreviewWeapon_${weaponType}`;
      normalizeAndPlaceWeapon(wrapper, modelScene, weaponType, modelPath);
      activeWeaponSocket.add(wrapper);
      activeWeaponMesh = wrapper;
      state.weaponWorldDim = ensureWeaponWorldVisibilityGuard(wrapper, weaponType);
      state.weaponAttached = true;
      state.activeWeaponSource = 'GLB';
      emitWeaponDiag(weaponType, 'GLB');
      return;
    } catch {
      // Lanjut ke fallback prosedural aman
    }
  }

  if (reqId !== state.weaponLoadRequestId || !activeWeaponSocket) return;
  const fallbackMesh = buildProceduralWeaponMesh(weaponType);
  fallbackMesh.name = `PreviewWeaponFallback_${weaponType}`;
  if (state.weaponSocketMode === 'BONE_RIGHT_HAND') {
    fallbackMesh.position.set(0.02, 0.04, 0.04);
  }
  activeWeaponSocket.add(fallbackMesh);
  activeWeaponMesh = fallbackMesh;
  state.weaponWorldDim = ensureWeaponWorldVisibilityGuard(fallbackMesh, weaponType);
  state.weaponAttached = true;
  state.activeWeaponSource = 'PROCEDURAL_FALLBACK';
  emitWeaponDiag(weaponType, 'PROCEDURAL_FALLBACK');
}

function detectAvaturnRig(root) {
  let found = false;
  root.traverse((obj) => {
    const name = String(obj.name || '');
    if (name.includes('avaturn_') || name === 'RightHand') {
      found = true;
    }
  });
  return found;
}

function capturePortraitThumbnail(modelFileLabel) {
  if (!renderer || !scene || !activeModel) return null;
  let tempFillLight = null;
  let prevExposure = renderer.toneMappingExposure;
  try {
    const prevRingVis = pedestalRing ? pedestalRing.visible : false;
    const prevRotY = stageGroup ? stageGroup.rotation.y : 0;
    const prevPosY = stageGroup ? stageGroup.position.y : 0;
    const prevCamPos = camera.position.clone();
    const prevCamQuat = camera.quaternion.clone();
    const prevCamFov = camera.fov;
    const prevCamAspect = camera.aspect;

    if (pedestalRing) pedestalRing.visible = false;
    if (stageGroup) {
      stageGroup.rotation.y = 0;
      stageGroup.position.y = 0;
    }
    if (activeMixer) activeMixer.update(0.016);

    tempFillLight = new THREE.DirectionalLight(0xf2f9ff, 1.35);
    tempFillLight.position.set(0.35, 1.65, 2.2);
    scene.add(tempFillLight);
    renderer.toneMappingExposure = 1.48;

    // Frame head, helmet & upper chest cleanly with zero aspect distortion
    const thumbW = 160;
    const thumbH = 192;
    const srcW = Math.max(1, renderer.domElement.width);
    const srcH = Math.max(1, renderer.domElement.height);
    const portCam = new THREE.PerspectiveCamera(28, srcW / srcH, 0.1, 20);
    portCam.position.set(0, 1.48, 1.32);
    portCam.lookAt(0, 1.38, 0);
    portCam.updateProjectionMatrix();

    renderer.render(scene, portCam);

    const off = document.createElement('canvas');
    off.width = thumbW;
    off.height = thumbH;
    const ctx2d = off.getContext('2d');
    if (ctx2d && srcW > 0 && srcH > 0) {
      ctx2d.clearRect(0, 0, thumbW, thumbH);
      // Center-crop the rendered frame with exact aspect ratio on transparent backdrop so Compose rim-light shines behind it
      const srcAspect = srcW / srcH;
      const dstAspect = thumbW / thumbH;
      let sx = 0, sy = 0, sw = srcW, sh = srcH;
      if (srcAspect > dstAspect) {
        sw = srcH * dstAspect;
        sx = (srcW - sw) * 0.5;
      } else {
        sh = srcW / dstAspect;
        sy = (srcH - sh) * 0.5;
      }
      ctx2d.save();
      ctx2d.shadowColor = 'rgba(226, 248, 238, 0.65)';
      ctx2d.shadowBlur = 8;
      if ('filter' in ctx2d) {
        ctx2d.filter = 'brightness(1.18) contrast(1.08)';
      }
      ctx2d.drawImage(renderer.domElement, sx, sy, sw, sh, 0, 0, thumbW, thumbH);
      ctx2d.restore();
      const dataUrl = off.toDataURL('image/png');
      notifyHost('THUMBNAIL', { model: modelFileLabel, dataUrl });
    }

    // Restore stage camera and lighting immediately
    if (tempFillLight) {
      scene.remove(tempFillLight);
      tempFillLight = null;
    }
    renderer.toneMappingExposure = prevExposure;
    if (pedestalRing) pedestalRing.visible = prevRingVis;
    if (stageGroup) {
      stageGroup.rotation.y = prevRotY;
      stageGroup.position.y = prevPosY;
    }
    camera.position.copy(prevCamPos);
    camera.quaternion.copy(prevCamQuat);
    camera.fov = prevCamFov;
    camera.aspect = prevCamAspect;
    camera.updateProjectionMatrix();
    renderer.render(scene, camera);
    return true;
  } catch (e) {
    if (tempFillLight) {
      scene.remove(tempFillLight);
    }
    renderer.toneMappingExposure = prevExposure;
    return false;
  }
}

function disposeTempObject3D(root) {
  if (!root) return;
  root.traverse((obj) => {
    if (obj.geometry && typeof obj.geometry.dispose === 'function') {
      obj.geometry.dispose();
    }
    if (obj.material) {
      const mats = Array.isArray(obj.material) ? obj.material : [obj.material];
      for (const m of mats) {
        if (!m) continue;
        ['map', 'normalMap', 'roughnessMap', 'metalnessMap', 'aoMap', 'emissiveMap'].forEach((k) => {
          if (m[k] && typeof m[k].dispose === 'function') m[k].dispose();
        });
        if (typeof m.dispose === 'function') m.dispose();
      }
    }
  });
}

async function renderSingleWeaponThumbnail(wireId, modelPath) {
  if (!wireId || !modelPath || !renderer) return null;
  if (weaponThumbCache.has(wireId)) {
    const cached = weaponThumbCache.get(wireId);
    notifyHost('WEAPON_THUMBNAIL', { wireId, modelPath, dataUrl: cached });
    return cached;
  }
  const cleanRel = String(modelPath).replace(/^\/+/, '');
  const url = cleanRel.startsWith('https://') ? cleanRel : `${ASSETS_BASE_URL}${cleanRel}`;
  let gltfScene = null;
  const prevExposure = renderer.toneMappingExposure;
  try {
    const resp = await fetch(url, { cache: 'force-cache' });
    if (!resp || !resp.ok) return null;
    const buf = await resp.arrayBuffer();
    if (!buf || buf.byteLength < 64) return null;
    const gltf = await parseGlb(buf);
    gltfScene = gltf.scene;

    // Gentle PBR lift on disposable thumbnail clone so dark metal receivers/barrels catch studio fill light
    gltfScene.traverse((obj) => {
      if (!obj.isMesh || !obj.material) return;
      const mats = Array.isArray(obj.material) ? obj.material : [obj.material];
      for (const m of mats) {
        if (!m) continue;
        if (typeof m.metalness === 'number' && m.metalness > 0.55) {
          m.metalness = 0.52;
        }
        if (typeof m.roughness === 'number') {
          m.roughness = Math.min(0.58, Math.max(0.28, m.roughness));
        }
        if (m.emissive && m.emissive.setHex) {
          m.emissive.setHex(0x1f2d2a);
          m.emissiveIntensity = 0.34;
        }
      }
    });

    const wScene = new THREE.Scene();
    wScene.add(new THREE.AmbientLight(0xdcebf2, 0.95));
    wScene.add(new THREE.HemisphereLight(0xf3f9ff, 0x3b544c, 2.05));
    const kLight = new THREE.DirectionalLight(0xfff7e8, 2.8);
    kLight.position.set(1.8, 2.6, 4.4);
    wScene.add(kLight);
    const topLight = new THREE.DirectionalLight(0xffffff, 1.85);
    topLight.position.set(-0.4, 4.0, 1.5);
    wScene.add(topLight);
    const rLight = new THREE.DirectionalLight(0x7ef7c9, 1.55);
    rLight.position.set(-3.2, 1.8, -2.2);
    wScene.add(rLight);
    const bottomBounce = new THREE.DirectionalLight(0xc8d8d3, 1.05);
    bottomBounce.position.set(0.5, -2.6, 2.4);
    wScene.add(bottomBounce);

    const orientGroup = new THREE.Group();
    orientGroup.add(gltfScene);
    gltfScene.updateMatrixWorld(true);
    const rawBox = new THREE.Box3().setFromObject(gltfScene);
    const rawSize = new THREE.Vector3();
    rawBox.getSize(rawSize);
    // Orient longest barrel axis horizontally along X for a clean side-profile icon
    if (rawSize.z > rawSize.x * 1.1 && rawSize.z >= rawSize.y) {
      orientGroup.rotation.y = Math.PI / 2;
    } else if (rawSize.y > rawSize.x * 1.3 && rawSize.y > rawSize.z) {
      orientGroup.rotation.z = -Math.PI / 2;
    }
    orientGroup.rotation.y += wireId === 'pistol' ? -0.22 : -0.18;
    orientGroup.rotation.x = 0.08;
    orientGroup.updateMatrixWorld(true);

    const box = new THREE.Box3().setFromObject(orientGroup);
    const size = new THREE.Vector3();
    const center = new THREE.Vector3();
    box.getSize(size);
    box.getCenter(center);
    const maxDim = Math.max(0.01, size.x, size.y, size.z);
    const normScale = 1.6 / maxDim;
    orientGroup.scale.setScalar(normScale);
    orientGroup.position.set(-center.x * normScale, -center.y * normScale, -center.z * normScale);
    wScene.add(orientGroup);

    const srcW = Math.max(1, renderer.domElement.width);
    const srcH = Math.max(1, renderer.domElement.height);
    const wCam = new THREE.PerspectiveCamera(28, srcW / srcH, 0.05, 25);
    wCam.position.set(0, 0.12, 3.05);
    wCam.lookAt(0, 0, 0);
    wCam.updateProjectionMatrix();

    renderer.toneMappingExposure = 1.65;
    renderer.render(wScene, wCam);

    const thumbW = 192;
    const thumbH = 128;
    const off = document.createElement('canvas');
    off.width = thumbW;
    off.height = thumbH;
    const ctx2d = off.getContext('2d');
    let dataUrl = null;
    if (ctx2d) {
      ctx2d.clearRect(0, 0, thumbW, thumbH);
      const srcAspect = srcW / srcH;
      const dstAspect = thumbW / thumbH;
      let sx = 0, sy = 0, sw = srcW, sh = srcH;
      if (srcAspect > dstAspect) {
        sw = srcH * dstAspect;
        sx = (srcW - sw) * 0.5;
      } else {
        sh = srcW / dstAspect;
        sy = (srcH - sh) * 0.5;
      }
      ctx2d.save();
      ctx2d.shadowColor = 'rgba(240, 252, 246, 0.80)';
      ctx2d.shadowBlur = 8;
      if ('filter' in ctx2d) {
        ctx2d.filter = 'brightness(1.24) contrast(1.12)';
      }
      ctx2d.drawImage(renderer.domElement, sx, sy, sw, sh, 0, 0, thumbW, thumbH);
      ctx2d.restore();
      dataUrl = off.toDataURL('image/png');
      weaponThumbCache.set(wireId, dataUrl);
      notifyHost('WEAPON_THUMBNAIL', { wireId, modelPath, dataUrl });
    }

    renderer.toneMappingExposure = prevExposure;
    disposeTempObject3D(gltfScene);
    gltfScene = null;
    if (scene && camera) {
      renderer.render(scene, camera);
    }
    return dataUrl;
  } catch (e) {
    renderer.toneMappingExposure = prevExposure;
    if (gltfScene) disposeTempObject3D(gltfScene);
    return null;
  }
}

async function renderWeaponThumbnails(entries) {
  if (!Array.isArray(entries)) return;
  for (const item of entries) {
    if (!item || !item.wireId || !item.modelPath) continue;
    await renderSingleWeaponThumbnail(item.wireId, item.modelPath);
  }
}

async function loadCharacter(modelFile, fallbackFile = null, preferredClip = null, accentHex = '#2DE39D', celebrateNow = true) {
  const reqId = ++state.loadRequestId;
  state.modelFile = modelFile;
  state.fallbackFile = fallbackFile;
  state.preferredCelebrationClip = preferredClip;

  if (pedestalRing && pedestalRing.material) {
    try {
      pedestalRing.material.color.set(accentHex || '#2DE39D');
    } catch (e) {}
  }

  let resolvedFile = modelFile;
  let buf = await fetchGlbBuffer(modelFile);
  if (!buf && fallbackFile) {
    resolvedFile = fallbackFile;
    buf = await fetchGlbBuffer(fallbackFile);
  }
  if (reqId !== state.loadRequestId) return;
  if (!buf) {
    state.ready = false;
    notifyHost('ERROR', { message: `Model tidak ditemukan: ${modelFile}` });
    return;
  }

  try {
    const gltf = await parseGlb(buf);
    if (reqId !== state.loadRequestId) return;

    clearCurrentModel();
    const model = gltf.scene;
    model.traverse((child) => {
      if (child.isMesh) {
        child.castShadow = true;
        child.receiveShadow = true;
        child.frustumCulled = false;
      }
    });

    model.updateMatrixWorld(true);
    const box = new THREE.Box3().setFromObject(model);
    const size = new THREE.Vector3();
    box.getSize(size);
    const scaleFactor = size.y > 0.01 ? 1.78 / size.y : 1.0;
    model.scale.setScalar(scaleFactor);
    model.updateMatrixWorld(true);
    const scaledBox = new THREE.Box3().setFromObject(model);
    const center = new THREE.Vector3();
    scaledBox.getCenter(center);
    model.position.x -= center.x;
    model.position.z -= center.z;
    model.position.y -= scaledBox.min.y;

    stageGroup.add(model);
    activeModel = model;
    state.isAvaturnRig = detectAvaturnRig(model);
    attachWeaponSocketToModel(model);

    activeMixer = new THREE.AnimationMixer(model);
    activeMixer.addEventListener('finished', () => {
      if (state.celebrating) {
        returnToIdle();
      }
    });

    const embeddedClips = Array.isArray(gltf.animations) ? gltf.animations : [];
    for (const clip of embeddedClips) {
      if (clip && clip.name) {
        actionsMap.set(clip.name, activeMixer.clipAction(clip));
      }
    }

    // For Avaturn rigs with no embedded clips (e.g. hero_male.glb), attach avatar_brag_claps.glb clip.
    if (state.isAvaturnRig && !findBestClip(/brag|clap|celebrat|cheer/i)) {
      const clapClip = await ensureAvaturnClapClip();
      if (reqId !== state.loadRequestId) return;
      if (clapClip && activeMixer) {
        actionsMap.set(clapClip.name, activeMixer.clipAction(clapClip));
      }
    }

    state.weaponClipCount = countWeaponActionClips();
    state.ready = true;
    notifyHost('READY', {
      model: resolvedFile,
      animations: Array.from(actionsMap.keys()),
      isAvaturnRig: state.isAvaturnRig,
      weaponSocketMode: state.weaponSocketMode,
      weaponAttached: state.weaponAttached,
      boneFoundName: state.boneFoundName,
      weaponClipCount: state.weaponClipCount,
    });

    // Capture the exact idle portrait thumbnail before firing celebration/equip
    returnToIdle();
    capturePortraitThumbnail(resolvedFile);

    // Re-equip active weapon automatically onto the newly mounted character
    if (state.activeWeaponType && state.activeWeaponType !== 'none') {
      setWeapon(state.activeWeaponType, state.activeWeaponModelPath);
    }

    if (celebrateNow) {
      triggerCelebration(preferredClip, 2.8);
    }
  } catch (err) {
    if (reqId !== state.loadRequestId) return;
    if (fallbackFile && fallbackFile !== modelFile) {
      return loadCharacter(fallbackFile, null, preferredClip, accentHex, celebrateNow);
    }
    state.ready = false;
    notifyHost('ERROR', { message: err && err.message ? err.message : String(err) });
  }
}

try {
  scene = new THREE.Scene();
  const w = Math.max(16, rootEl.clientWidth || window.innerWidth || 320);
  const h = Math.max(16, rootEl.clientHeight || window.innerHeight || 220);
  camera = new THREE.PerspectiveCamera(34, w / h, 0.1, 40);
  camera.position.set(0, 1.15, 3.65);
  camera.lookAt(0, 0.92, 0);

  renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true, preserveDrawingBuffer: true, powerPreference: 'low-power' });
  renderer.outputColorSpace = THREE.SRGBColorSpace;
  renderer.toneMapping = THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.15;
  renderer.setClearColor(0x000000, 0);
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
  renderer.domElement.style.width = '100%';
  renderer.domElement.style.height = '100%';
  renderer.domElement.style.display = 'block';
  renderer.domElement.style.background = 'transparent';
  rootEl.appendChild(renderer.domElement);
  resize();

  const hemi = new THREE.HemisphereLight(0xd9f2ff, 0x1e3824, 1.35);
  scene.add(hemi);

  const keyLight = new THREE.DirectionalLight(0xfff1d6, 2.2);
  keyLight.position.set(3.5, 5.5, 4.5);
  scene.add(keyLight);

  const rimLight = new THREE.DirectionalLight(0x45e6a8, 1.1);
  rimLight.position.set(-4, 3, -3);
  scene.add(rimLight);

  stageGroup = new THREE.Group();
  scene.add(stageGroup);

  pedestalRing = new THREE.Mesh(
    new THREE.RingGeometry(0.46, 0.56, 48),
    new THREE.MeshBasicMaterial({
      color: 0x2de39d,
      side: THREE.DoubleSide,
      transparent: true,
      opacity: 0.42,
    })
  );
  pedestalRing.rotation.x = -Math.PI / 2;
  pedestalRing.position.y = 0.01;
  scene.add(pedestalRing);

  renderer.domElement.addEventListener('pointerdown', (e) => {
    dragPointer = { id: e.pointerId, x: e.clientX };
  });
  window.addEventListener('pointermove', (e) => {
    if (!dragPointer || e.pointerId !== dragPointer.id) return;
    const dx = e.clientX - dragPointer.x;
    dragPointer.x = e.clientX;
    state.targetYawOffset += dx * 0.012;
  });
  window.addEventListener('pointerup', () => { dragPointer = null; });
  window.addEventListener('resize', resize);
  if (typeof ResizeObserver === 'function' && rootEl) {
    new ResizeObserver(resize).observe(rootEl);
  }

  window.DenzStudioPreview = {
    loadCharacter,
    setWeapon,
    triggerFire,
    triggerCelebration,
    renderWeaponThumbnails,
    resize,
    getStatus() {
      return {
        ready: state.ready,
        model: state.modelFile,
        activeClip: state.activeClipName,
        celebrating: state.celebrating,
        weaponType: state.activeWeaponType,
        weaponSource: state.activeWeaponSource,
        weaponSocketMode: state.weaponSocketMode,
        weaponAttached: state.weaponAttached,
        boneFoundName: state.boneFoundName,
        weaponClipCount: state.weaponClipCount,
        weaponWorldDim: state.weaponWorldDim,
        hasWeapon: !!activeWeaponMesh,
      };
    },
  };

  const _tmpBonePos = new THREE.Vector3();
  const _tmpChildPos = new THREE.Vector3();
  const _tmpCurDir = new THREE.Vector3();
  const _tmpDeltaQ = new THREE.Quaternion();
  const _tmpCurWorldQ = new THREE.Quaternion();
  const _tmpTargetWorldQ = new THREE.Quaternion();
  const _tmpParentWorldQ = new THREE.Quaternion();
  const _tmpStageWorldQ = new THREE.Quaternion();
  const _tmpAimDir = new THREE.Vector3();
  const _tmpRecoilEuler = new THREE.Euler(0, 0, 0, 'YXZ');
  const _tmpRecoilQ = new THREE.Quaternion();

  function applyStudioBoneAim(bone, targetChild, desiredWorldDir, blend) {
    if (!bone || !targetChild || blend <= 0.005) return;
    bone.updateWorldMatrix(true, false);
    targetChild.updateWorldMatrix(true, false);
    bone.getWorldPosition(_tmpBonePos);
    targetChild.getWorldPosition(_tmpChildPos);
    _tmpCurDir.subVectors(_tmpChildPos, _tmpBonePos);
    if (_tmpCurDir.lengthSq() <= 0.0001) return;
    _tmpCurDir.normalize();
    _tmpDeltaQ.setFromUnitVectors(_tmpCurDir, desiredWorldDir);
    bone.getWorldQuaternion(_tmpCurWorldQ);
    _tmpTargetWorldQ.multiplyQuaternions(_tmpDeltaQ, _tmpCurWorldQ);
    if (bone.parent) {
      bone.parent.getWorldQuaternion(_tmpParentWorldQ);
      _tmpParentWorldQ.invert();
      _tmpTargetWorldQ.premultiply(_tmpParentWorldQ);
    }
    bone.quaternion.slerp(_tmpTargetWorldQ, Math.min(1, blend));
  }

  let lastTs = performance.now();
  function animate(now) {
    requestAnimationFrame(animate);
    const dt = Math.min(0.05, Math.max(0.001, (now - lastTs) / 1000));
    lastTs = now;

    if (activeMixer) {
      activeMixer.update(dt);
    }
    if (state.celebrating) {
      state.celebrationTimer = Math.max(0, state.celebrationTimer - dt);
      if (state.celebrationTimer <= 0) {
        returnToIdle();
      }
    }
    if (state.bounceTimer > 0) {
      state.bounceTimer = Math.max(0, state.bounceTimer - dt);
    }

    state.currentYawOffset += (state.targetYawOffset - state.currentYawOffset) * Math.min(1, dt * 8);
    if (stageGroup) {
      const idleSway = Math.sin(now * 0.0012) * 0.08;
      stageGroup.rotation.y = state.currentYawOffset + idleSway;
      const bounceProg = state.bounceTimer > 0 ? 1 - state.bounceTimer / 0.65 : 0;
      const hopY = state.bounceTimer > 0 ? Math.sin(bounceProg * Math.PI) * 0.14 : 0;
      stageGroup.position.y = hopY;
      stageGroup.updateMatrixWorld(true);
    }

    if (state.muzzleFlashTimer > 0) {
      state.muzzleFlashTimer = Math.max(0, state.muzzleFlashTimer - dt);
      if (state.muzzleFlashTimer <= 0 && activeMuzzleFlash) {
        activeMuzzleFlash.visible = false;
      }
    }
    if (state.recoilAmount > 0) state.recoilAmount = Math.max(0, state.recoilAmount - dt * 7.5);
    const recoilLerp = Math.min(1, dt * 11);
    state.recoilPosZ += (0 - state.recoilPosZ) * recoilLerp;
    state.recoilPitchX += (0 - state.recoilPitchX) * recoilLerp;

    const isFirearm = state.activeWeaponType === 'pistol' || state.activeWeaponType === 'rifle' || state.activeWeaponType === 'shotgun';
    if (!state.celebrating && isFirearm && stageGroup) {
      stageGroup.getWorldQuaternion(_tmpStageWorldQ);
      // Stance siap tembak / bidik forward (+Z di ruang karakter), axis-agnostic untuk Mixamo & Avaturn
      _tmpAimDir.set(0, 0.06 + state.recoilAmount * 0.16, 1).normalize().applyQuaternion(_tmpStageWorldQ);
      if (activeRightShoulderBone && activeRightArmBone) {
        applyStudioBoneAim(activeRightShoulderBone, activeRightArmBone, _tmpAimDir, 0.25);
      }
      if (activeRightArmBone && activeRightHandBone) {
        applyStudioBoneAim(activeRightArmBone, activeRightHandBone, _tmpAimDir, 0.78);
      }
      if (activeRightForeArmBone && activeRightHandBone) {
        applyStudioBoneAim(activeRightForeArmBone, activeRightHandBone, _tmpAimDir, 0.56);
      }
      // Kunci orientasi senjata agar laras (+Z) selalu lurus ke depan & optic/slide selalu di atas (+Y)
      if (activeWeaponMesh && activeWeaponSocket) {
        activeWeaponSocket.updateWorldMatrix(true, false);
        activeWeaponSocket.getWorldQuaternion(_tmpParentWorldQ);
        _tmpParentWorldQ.invert();
        _tmpRecoilEuler.set(state.recoilPitchX, 0, 0, 'YXZ');
        _tmpRecoilQ.setFromEuler(_tmpRecoilEuler);
        activeWeaponMesh.quaternion.copy(_tmpParentWorldQ).multiply(_tmpStageWorldQ).multiply(_tmpRecoilQ);
        activeWeaponMesh.position.set(0, 0, state.recoilPosZ).applyQuaternion(activeWeaponMesh.quaternion);
      }
    } else if (activeWeaponMesh) {
      // Lock cleanly with zero stale recoil or double-flip during melee or celebration states
      activeWeaponMesh.position.set(0, 0, 0);
      if (!state.celebrating && state.activeWeaponType === 'melee') {
        activeWeaponMesh.rotation.set(0, 0, 0);
      } else {
        activeWeaponMesh.quaternion.identity();
      }
    }

    if (pedestalRing && pedestalRing.material) {
      const pulse = state.celebrating ? 1.0 + Math.sin(now * 0.012) * 0.12 : 1.0 + Math.sin(now * 0.003) * 0.03;
      pedestalRing.scale.set(pulse, pulse, 1);
      pedestalRing.material.opacity = state.celebrating ? 0.78 : 0.34;
    }

    renderer.render(scene, camera);
  }
  requestAnimationFrame(animate);
} catch (err) {
  notifyHost('ERROR', { message: err && err.message ? err.message : String(err) });
}
