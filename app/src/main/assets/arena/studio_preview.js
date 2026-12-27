import * as THREE from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';

const rootEl = document.getElementById('previewRoot');
const MODELS_BASE_URL = 'https://appassets.androidplatform.net/assets/models/';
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
};

const modelCache = new Map();
let cachedAvaturnClapClip = null;
let scene = null;
let camera = null;
let renderer = null;
let stageGroup = null;
let activeModel = null;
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

function clearCurrentModel() {
  if (activeMixer) {
    activeMixer.stopAllAction();
    activeMixer = null;
  }
  actionsMap.clear();
  activeAction = null;
  if (activeModel && stageGroup) {
    stageGroup.remove(activeModel);
    activeModel.traverse((child) => {
      if (child.isMesh) {
        if (child.geometry) child.geometry.dispose();
        if (Array.isArray(child.material)) {
          child.material.forEach((m) => m && m.dispose && m.dispose());
        } else if (child.material && child.material.dispose) {
          child.material.dispose();
        }
      }
    });
  }
  activeModel = null;
  state.activeClipName = null;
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
      // Subtle dark-emerald backdrop matching the Studio card
      const grad = ctx2d.createLinearGradient(0, 0, 0, thumbH);
      grad.addColorStop(0, '#10211c');
      grad.addColorStop(1, '#07110e');
      ctx2d.fillStyle = grad;
      ctx2d.fillRect(0, 0, thumbW, thumbH);

      // Center-crop the rendered frame with exact aspect ratio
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
      ctx2d.drawImage(renderer.domElement, sx, sy, sw, sh, 0, 0, thumbW, thumbH);
      const dataUrl = off.toDataURL('image/png');
      notifyHost('THUMBNAIL', { model: modelFileLabel, dataUrl });
    }

    // Restore stage camera immediately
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
    return false;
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

    state.ready = true;
    notifyHost('READY', {
      model: resolvedFile,
      animations: Array.from(actionsMap.keys()),
      isAvaturnRig: state.isAvaturnRig,
    });

    // Capture the exact idle portrait thumbnail before firing celebration
    returnToIdle();
    capturePortraitThumbnail(resolvedFile);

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
    triggerCelebration,
    resize,
    getStatus() {
      return {
        ready: state.ready,
        model: state.modelFile,
        activeClip: state.activeClipName,
        celebrating: state.celebrating,
      };
    },
  };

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
