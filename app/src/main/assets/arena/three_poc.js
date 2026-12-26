import * as THREE from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';

const rootEl = document.getElementById('threeRoot');
const loadingOverlay = document.getElementById('loadingOverlay');
const loadingText = document.getElementById('loadingText');
const errorBanner = document.getElementById('errorBanner');
const statusPill = document.getElementById('statusPill');

const HERO_TARGET_HEIGHT_METERS = 1.78;
const HERO_CANDIDATE_URLS = [
  'https://appassets.androidplatform.net/assets/models/hero_male.glb',
  'https://appassets.androidplatform.net/assets/arena/models/characters/hero_male.glb',
];

function notifyHost(eventType, payload) {
  if (window.AndroidArenaBridge && typeof window.AndroidArenaBridge.onArenaEvent === 'function') {
    try {
      window.AndroidArenaBridge.onArenaEvent(eventType, JSON.stringify(payload || {}));
    } catch (e) {}
  }
}

function showError(msg) {
  console.error('[DenzThreePOC]', msg);
  if (errorBanner) {
    errorBanner.style.display = 'block';
    errorBanner.textContent = msg;
  }
  if (loadingOverlay) loadingOverlay.classList.add('hidden');
  if (statusPill) statusPill.textContent = 'THREE.JS POC • ERROR';
  notifyHost('DIAG', { message: msg, error: true });
}

/**
 * Builds a procedural HDR-like environment texture via PMREMGenerator so
 * embedded PBR materials (metallic/roughness/ORM) on Avaturn GLB models
 * reflect realistic ambient sky/ground tones offline.
 */
function createProceduralEnvironment(webGlRenderer) {
  const pmrem = new THREE.PMREMGenerator(webGlRenderer);
  const envScene = new THREE.Scene();
  envScene.background = new THREE.Color(0x3a618f);

  const sky = new THREE.Mesh(
    new THREE.SphereGeometry(20, 16, 12),
    new THREE.MeshBasicMaterial({ color: 0x7cb6e8, side: THREE.BackSide })
  );
  envScene.add(sky);

  const sunBounce = new THREE.Mesh(
    new THREE.PlaneGeometry(14, 14),
    new THREE.MeshBasicMaterial({ color: 0xfff2d6, side: THREE.DoubleSide })
  );
  sunBounce.position.set(8, 12, 8);
  sunBounce.lookAt(0, 0, 0);
  envScene.add(sunBounce);

  const groundBounce = new THREE.Mesh(
    new THREE.PlaneGeometry(24, 24),
    new THREE.MeshBasicMaterial({ color: 0x2f5432, side: THREE.DoubleSide })
  );
  groundBounce.position.set(0, -6, 0);
  groundBounce.rotation.x = -Math.PI / 2;
  envScene.add(groundBounce);

  const rt = pmrem.fromScene(envScene, 0.04);
  pmrem.dispose();
  return rt.texture;
}

/**
 * Builds a valid binary glTF 2.0 (.glb) rune crystal in memory to keep
 * baseline GLTFLoader.parse() verification active alongside Hero GLB loading.
 */
function createTestRuneCrystalGlbBuffer() {
  const positions = new Float32Array([
     0.0,  1.2,  0.0,  -0.45, 0.35,  0.45,   0.45, 0.35,  0.45,
     0.0,  1.2,  0.0,   0.45, 0.35,  0.45,   0.45, 0.35, -0.45,
     0.0,  1.2,  0.0,   0.45, 0.35, -0.45,  -0.45, 0.35, -0.45,
     0.0,  1.2,  0.0,  -0.45, 0.35, -0.45,  -0.45, 0.35,  0.45,
     0.0, -0.35, 0.0,   0.45, 0.35,  0.45,  -0.45, 0.35,  0.45,
     0.0, -0.35, 0.0,   0.45, 0.35, -0.45,   0.45, 0.35,  0.45,
     0.0, -0.35, 0.0,  -0.45, 0.35, -0.45,   0.45, 0.35, -0.45,
     0.0, -0.35, 0.0,  -0.45, 0.35,  0.45,  -0.45, 0.35, -0.45,
  ]);
  const binBytes = positions.byteLength;
  const jsonObj = {
    asset: { version: '2.0', generator: 'DenzRealm-Tahap3C-POC' },
    scene: 0,
    scenes: [{ nodes: [0] }],
    nodes: [{ mesh: 0, name: 'TestRuneCrystal' }],
    meshes: [{
      name: 'RuneCrystalMesh',
      primitives: [{ attributes: { POSITION: 0 }, material: 0 }]
    }],
    materials: [{
      name: 'CrystalPBR',
      pbrMetallicRoughness: {
        baseColorFactor: [0.15, 0.85, 1.0, 1.0],
        metallicFactor: 0.35,
        roughnessFactor: 0.22
      },
      emissiveFactor: [0.05, 0.35, 0.55]
    }],
    buffers: [{ byteLength: binBytes }],
    bufferViews: [{ buffer: 0, byteOffset: 0, byteLength: binBytes, target: 34962 }],
    accessors: [{
      bufferView: 0,
      componentType: 5126,
      count: positions.length / 3,
      type: 'VEC3',
      min: [-0.45, -0.35, -0.45],
      max: [0.45, 1.2, 0.45]
    }]
  };

  const encoder = new TextEncoder();
  const rawJson = encoder.encode(JSON.stringify(jsonObj));
  const jsonPad = (4 - (rawJson.length % 4)) % 4;
  const jsonLen = rawJson.length + jsonPad;
  const binPad = (4 - (binBytes % 4)) % 4;
  const paddedBinLen = binBytes + binPad;
  const totalLen = 12 + 8 + jsonLen + 8 + paddedBinLen;

  const glb = new ArrayBuffer(totalLen);
  const view = new DataView(glb);
  const u8 = new Uint8Array(glb);

  view.setUint32(0, 0x46546c67, true);
  view.setUint32(4, 2, true);
  view.setUint32(8, totalLen, true);

  view.setUint32(12, jsonLen, true);
  view.setUint32(16, 0x4e4f534a, true);
  u8.set(rawJson, 20);
  for (let i = 0; i < jsonPad; i++) u8[20 + rawJson.length + i] = 0x20;

  const binHeaderOffset = 20 + jsonLen;
  view.setUint32(binHeaderOffset, paddedBinLen, true);
  view.setUint32(binHeaderOffset + 4, 0x004e4942, true);
  u8.set(new Uint8Array(positions.buffer), binHeaderOffset + 8);

  return glb;
}

function findRightHandBone(root, collectedBones) {
  const exactCandidates = [
    'RightHand',
    'mixamorigRightHand',
    'mixamorig:RightHand',
    'Hand_R',
    'hand_r',
    'Bip01_R_Hand',
  ];
  for (const name of exactCandidates) {
    const match = root.getObjectByName(name) || collectedBones.find((b) => b.name === name);
    if (match) return match;
  }
  const fingerKeywords = /thumb|index|middle|ring|pinky|little/i;
  return collectedBones.find(
    (b) => /right.?hand|hand.?_?r$/i.test(b.name) && !fingerKeywords.test(b.name)
  ) || null;
}

function collectHeroBones(root) {
  const boneSet = new Set();
  const ordered = [];
  root.traverse((obj) => {
    if (obj.isBone && !boneSet.has(obj)) {
      boneSet.add(obj);
      ordered.push(obj);
    }
    if (obj.isSkinnedMesh && obj.skeleton && Array.isArray(obj.skeleton.bones)) {
      for (const bone of obj.skeleton.bones) {
        if (bone && !boneSet.has(bone)) {
          boneSet.add(bone);
          ordered.push(bone);
        }
      }
    }
  });
  return ordered;
}

const state = {
  quality: 'MEDIUM',
  cameraMode: 'THIRD_PERSON',
  camDist: 5.4,
  camYaw: Math.PI,
  camPitch: 0.24,
  joyX: 0,
  joyY: 0,
  gltfStatus: 'LOADING',
  heroStatus: 'CHECKING_GLB',
  heroUrl: null,
  heroBytes: 0,
  heroLoadMs: 0,
  heroTriangles: 0,
  heroMeshes: [],
  heroBones: [],
  heroAnimations: [],
  activeAnimName: null,
  rightHandBoneName: null,
  socketReady: false,
  player: {
    x: 0,
    y: 0,
    z: 4.5,
    vy: 0,
    yaw: Math.PI,
    attackTimer: 0,
    skillTimer: 0,
    defendTimer: 0
  },
  monster: { x: 4.5, z: -3.5, hp: 180, hitFlash: 0, alive: true },
  bossActive: false
};

let renderer = null;
let scene = null;
let camera = null;
let playerGroup = null;
let heroRoot = null;
let heroMixer = null;
const heroActions = new Map();
let activeHeroAction = null;
let weaponSocketRight = null;
let gltfCrystalGroup = null;
let monsterMesh = null;
let novaRing = null;
let readySent = false;

function playHeroAnimation(name, fadeSec = 0.2, loopOnce = false) {
  if (!heroMixer || !heroActions.size) return;
  const clipKey = Array.from(heroActions.keys()).find(
    (k) => k.toLowerCase() === String(name).toLowerCase()
  );
  if (!clipKey || state.activeAnimName === clipKey) return;
  const nextAction = heroActions.get(clipKey);
  if (!nextAction) return;

  nextAction.reset();
  if (loopOnce) {
    nextAction.setLoop(THREE.LoopOnce, 1);
    nextAction.clampWhenFinished = true;
  } else {
    nextAction.setLoop(THREE.LoopRepeat, Infinity);
    nextAction.clampWhenFinished = false;
  }
  nextAction.fadeIn(fadeSec).play();
  if (activeHeroAction && activeHeroAction !== nextAction) {
    activeHeroAction.fadeOut(fadeSec);
  }
  activeHeroAction = nextAction;
  state.activeAnimName = clipKey;
}

function applyQuality(q) {
  state.quality = (q === 'LOW' || q === 'HIGH') ? q : 'MEDIUM';
  if (!renderer) return;
  const dpr = state.quality === 'LOW' ? 0.65 : (state.quality === 'HIGH' ? Math.min(window.devicePixelRatio || 1, 1.5) : 0.95);
  renderer.setPixelRatio(dpr);
  renderer.shadowMap.enabled = state.quality !== 'LOW';
}

function resizeRenderer() {
  if (!renderer || !camera || !rootEl) return;
  const w = Math.max(16, rootEl.clientWidth || window.innerWidth || 640);
  const h = Math.max(16, rootEl.clientHeight || window.innerHeight || 360);
  camera.aspect = w / h;
  camera.updateProjectionMatrix();
  renderer.setSize(w, h, false);
}

async function fetchFirstAvailableHeroGlb() {
  for (const url of HERO_CANDIDATE_URLS) {
    try {
      const res = await fetch(url, { cache: 'no-cache' });
      if (res && res.ok) {
        const buffer = await res.arrayBuffer();
        if (buffer && buffer.byteLength > 12) {
          return { url, buffer };
        }
      }
    } catch (e) {
      console.warn('[DenzThreePOC] Gagal probe URL hero:', url, e);
    }
  }
  return null;
}

function mountLoadedHeroGlb(gltf, sourceUrl, byteLength, loadMs) {
  heroRoot = gltf.scene;
  heroRoot.name = 'HeroMaleAvaturnRoot';

  let totalTriangles = 0;
  const meshSummaries = [];

  heroRoot.traverse((child) => {
    if (child.isMesh) {
      child.castShadow = true;
      child.receiveShadow = true;
      child.frustumCulled = false;

      if (child.geometry) {
        if (child.geometry.index) {
          totalTriangles += Math.floor(child.geometry.index.count / 3);
        } else if (child.geometry.attributes && child.geometry.attributes.position) {
          totalTriangles += Math.floor(child.geometry.attributes.position.count / 3);
        }
      }

      const mats = Array.isArray(child.material) ? child.material : [child.material];
      const texFlags = [];
      for (const mat of mats) {
        if (!mat) continue;
        if (mat.map) texFlags.push('baseColor');
        if (mat.normalMap) texFlags.push('normal');
        if (mat.roughnessMap) texFlags.push('roughness');
        if (mat.metalnessMap) texFlags.push('metallic');
        if (mat.aoMap) texFlags.push('ao');
        if (mat.envMapIntensity !== undefined) mat.envMapIntensity = 0.85;
      }
      meshSummaries.push({
        name: child.name || 'unnamed_mesh',
        isSkinned: !!child.isSkinnedMesh,
        castShadow: child.castShadow,
        receiveShadow: child.receiveShadow,
        textures: Array.from(new Set(texFlags)),
      });
    }
  });

  // Scale uniformly to exact 1.78 m and snap feet strictly to Y = 0
  heroRoot.updateMatrixWorld(true);
  heroRoot.traverse((c) => {
    if (c.isSkinnedMesh && c.skeleton) c.skeleton.update();
  });
  const rawBox = new THREE.Box3().setFromObject(heroRoot);
  const rawSize = new THREE.Vector3();
  rawBox.getSize(rawSize);
  if (rawSize.y > 0.01) {
    const scaleFactor = HERO_TARGET_HEIGHT_METERS / rawSize.y;
    heroRoot.scale.multiplyScalar(scaleFactor);
  }
  heroRoot.updateMatrixWorld(true);
  heroRoot.traverse((c) => {
    if (c.isSkinnedMesh && c.skeleton) c.skeleton.update();
  });
  const scaledBox = new THREE.Box3().setFromObject(heroRoot);
  const scaledSize = new THREE.Vector3();
  scaledBox.getSize(scaledSize);
  heroRoot.position.y -= scaledBox.min.y;
  heroRoot.updateMatrixWorld(true);

  playerGroup.add(heroRoot);

  // Collect and log all skeleton bones/joints for rigging compatibility verification
  const bones = collectHeroBones(heroRoot);
  state.heroBones = bones.map((b, idx) => ({
    index: idx,
    name: b.name,
    parent: b.parent ? b.parent.name : null,
  }));
  console.log('[DenzThreePOC][HeroMeshes]', JSON.stringify(meshSummaries));
  console.log(
    '[DenzThreePOC][HeroBounds]',
    `rawH=${rawSize.y.toFixed(3)}m -> scaled=${scaledSize.x.toFixed(3)}x${scaledSize.y.toFixed(3)}x${scaledSize.z.toFixed(3)}m, minY=${(scaledBox.min.y + heroRoot.position.y).toFixed(4)}`
  );
  console.log(`[DenzThreePOC][HeroBones] Total=${bones.length}:`, bones.map((b) => b.name).join(', '));
  console.table(state.heroBones);

  // Initialize AnimationMixer scaffold
  heroMixer = new THREE.AnimationMixer(heroRoot);
  heroActions.clear();
  state.heroAnimations = [];
  if (Array.isArray(gltf.animations) && gltf.animations.length > 0) {
    for (const clip of gltf.animations) {
      const action = heroMixer.clipAction(clip);
      heroActions.set(clip.name, action);
      state.heroAnimations.push({ name: clip.name, duration: Number(clip.duration.toFixed(2)) });
    }
    const defaultName = heroActions.has('Idle') ? 'Idle' : gltf.animations[0].name;
    playHeroAnimation(defaultName, 0.1, false);
    console.log('[DenzThreePOC][HeroAnimations]', JSON.stringify(state.heroAnimations));
  } else {
    console.log('[DenzThreePOC][HeroAnimations] 0 embedded clips; AnimationMixer ready for Mixamo clips.');
  }

  // Attach placeholder THREE.Group weaponSocketRight to RightHand bone
  const rightHandBone = findRightHandBone(heroRoot, bones);
  if (rightHandBone) {
    weaponSocketRight = new THREE.Group();
    weaponSocketRight.name = 'weaponSocketRight';
    weaponSocketRight.position.set(0, 0.04, 0.02);
    weaponSocketRight.rotation.set(0, 0, 0);
    rightHandBone.add(weaponSocketRight);
    state.rightHandBoneName = rightHandBone.name;
    state.socketReady = true;
    console.log(`[DenzThreePOC][WeaponSocket] Attached "weaponSocketRight" -> "${rightHandBone.name}"`);
  } else {
    state.rightHandBoneName = null;
    state.socketReady = false;
    console.warn('[DenzThreePOC][WeaponSocket] Bone tangan kanan (RightHand) tidak ditemukan.');
  }

  state.heroStatus = 'HERO_GLB_READY';
  state.heroUrl = sourceUrl;
  state.heroBytes = byteLength;
  state.heroLoadMs = Math.round(loadMs);
  state.heroTriangles = totalTriangles;
  state.heroMeshes = meshSummaries;

  notifyHost('DIAG', {
    message: `Hero GLB dimuat (${(byteLength / (1024 * 1024)).toFixed(2)} MB, ${totalTriangles} tris, ${bones.length} bones, socket=${state.rightHandBoneName || 'none'})`,
    error: false,
  });
}

try {
  scene = new THREE.Scene();
  scene.background = new THREE.Color(0x2a4f7c);
  scene.fog = new THREE.FogExp2(0x3b638f, 0.015);

  const initW = Math.max(16, rootEl.clientWidth || window.innerWidth || 640);
  const initH = Math.max(16, rootEl.clientHeight || window.innerHeight || 360);
  camera = new THREE.PerspectiveCamera(56, initW / initH, 0.15, 160);

  renderer = new THREE.WebGLRenderer({ antialias: true, powerPreference: 'high-performance' });
  renderer.outputColorSpace = THREE.SRGBColorSpace;
  renderer.toneMapping = THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.08;
  renderer.shadowMap.enabled = true;
  renderer.shadowMap.type = THREE.PCFSoftShadowMap;
  renderer.domElement.style.width = '100%';
  renderer.domElement.style.height = '100%';
  renderer.domElement.style.display = 'block';
  rootEl.appendChild(renderer.domElement);
  applyQuality(state.quality);
  resizeRenderer();

  scene.environment = createProceduralEnvironment(renderer);

  // Lighting tuned for realistic PBR character & shadow clarity
  const hemi = new THREE.HemisphereLight(0xaad8ff, 0x264428, 0.9);
  scene.add(hemi);

  const sun = new THREE.DirectionalLight(0xfff1d0, 2.35);
  sun.position.set(12, 22, 11);
  sun.castShadow = true;
  sun.shadow.mapSize.set(1024, 1024);
  sun.shadow.bias = -0.0005;
  sun.shadow.normalBias = 0.02;
  sun.shadow.camera.near = 1;
  sun.shadow.camera.far = 70;
  sun.shadow.camera.left = -20;
  sun.shadow.camera.right = 20;
  sun.shadow.camera.top = 20;
  sun.shadow.camera.bottom = -20;
  scene.add(sun);

  const rimLight = new THREE.DirectionalLight(0x52c8ff, 0.65);
  rimLight.position.set(-8, 6, -10);
  scene.add(rimLight);

  // Test Ground + Path Grid
  const groundGeo = new THREE.PlaneGeometry(70, 70, 24, 24);
  const groundMat = new THREE.MeshStandardMaterial({ color: 0x3b6e38, roughness: 0.92, metalness: 0.02 });
  const ground = new THREE.Mesh(groundGeo, groundMat);
  ground.rotation.x = -Math.PI / 2;
  ground.receiveShadow = true;
  scene.add(ground);

  const grid = new THREE.GridHelper(48, 24, 0x00e5ff, 0x224c38);
  grid.position.y = 0.015;
  grid.material.opacity = 0.25;
  grid.material.transparent = true;
  scene.add(grid);

  // Player Root Group (No primitive replacement character geometry!)
  playerGroup = new THREE.Group();
  playerGroup.name = 'PlayerGroup';
  playerGroup.position.set(state.player.x, 0, state.player.z);
  scene.add(playerGroup);

  // Target Monster Marker
  monsterMesh = new THREE.Mesh(
    new THREE.DodecahedronGeometry(0.95, 1),
    new THREE.MeshStandardMaterial({ color: 0x45a85f, roughness: 0.7 })
  );
  monsterMesh.position.set(state.monster.x, 0.95, state.monster.z);
  monsterMesh.castShadow = true;
  monsterMesh.receiveShadow = true;
  scene.add(monsterMesh);

  // Skill Nova Ring
  novaRing = new THREE.Mesh(
    new THREE.RingGeometry(0.6, 1.2, 32),
    new THREE.MeshBasicMaterial({ color: 0x00e5ff, side: THREE.DoubleSide, transparent: true, opacity: 0.75 })
  );
  novaRing.rotation.x = -Math.PI / 2;
  novaRing.visible = false;
  scene.add(novaRing);

  // Baseline GLTFLoader parse check + Avaturn Hero GLB load
  if (loadingText) loadingText.textContent = 'MEMERIKSA HERO_MALE.GLB & GLTFLOADER...';
  const loader = new GLTFLoader();
  const glbBuffer = createTestRuneCrystalGlbBuffer();
  loader.parse(
    glbBuffer,
    '',
    (gltf) => {
      gltfCrystalGroup = gltf.scene;
      gltfCrystalGroup.position.set(-4.2, 1.1, 1.5);
      gltfCrystalGroup.traverse((child) => {
        if (child.isMesh) {
          child.castShadow = true;
          child.geometry.computeVertexNormals();
        }
      });
      scene.add(gltfCrystalGroup);
      state.gltfStatus = 'GLB LOADER OK';
    },
    (err) => {
      state.gltfStatus = 'GLB ERROR';
      showError('GLTFLoader parse gagal: ' + (err && err.message ? err.message : String(err)));
    }
  );

  // Load real offline Avaturn hero_male.glb if placed in app/src/main/assets/models/hero_male.glb
  (async () => {
    const startTs = performance.now();
    const found = await fetchFirstAvailableHeroGlb();
    if (!found) {
      state.heroStatus = 'MISSING_FILE';
      console.warn(
        '[DenzThreePOC] File hero_male.glb belum ditemukan. Letakkan file asli di app/src/main/assets/models/hero_male.glb'
      );
      notifyHost('DIAG', {
        message: 'hero_male.glb belum ada di app/src/main/assets/models/hero_male.glb',
        error: false,
      });
      return;
    }

    loader.parse(
      found.buffer,
      '',
      (gltf) => {
        mountLoadedHeroGlb(gltf, found.url, found.buffer.byteLength, performance.now() - startTs);
      },
      (err) => {
        state.heroStatus = 'HERO_PARSE_ERROR';
        showError('Gagal parse hero_male.glb: ' + (err && err.message ? err.message : String(err)));
      }
    );
  })();

  // Pointer camera orbit
  let activePointer = null;
  renderer.domElement.addEventListener('pointerdown', (e) => {
    activePointer = { id: e.pointerId, x: e.clientX, y: e.clientY };
  });
  window.addEventListener('pointermove', (e) => {
    if (!activePointer || e.pointerId !== activePointer.id) return;
    const dx = e.clientX - activePointer.x;
    const dy = e.clientY - activePointer.y;
    activePointer.x = e.clientX;
    activePointer.y = e.clientY;
    state.camYaw -= dx * 0.008;
    state.camPitch = Math.max(-0.1, Math.min(0.85, state.camPitch + dy * 0.006));
  });
  window.addEventListener('pointerup', () => { activePointer = null; });
  window.addEventListener('resize', resizeRenderer);
  window.addEventListener('orientationchange', resizeRenderer);
  if (typeof ResizeObserver === 'function' && rootEl) {
    new ResizeObserver(resizeRenderer).observe(rootEl);
  }

  // Preserve exact Android Bridge contract + expose Hero rig inspection helper
  window.DenzArena = {
    resize: resizeRenderer,
    getStatus() {
      return {
        status: 'READY',
        engine: 'THREE_POC',
        revision: THREE.REVISION,
        gltf: state.gltfStatus,
        heroStatus: state.heroStatus,
        heroUrl: state.heroUrl,
        heroBytes: state.heroBytes,
        heroTriangles: state.heroTriangles,
        bonesCount: state.heroBones.length,
        rightHandBone: state.rightHandBoneName,
        socketReady: state.socketReady,
        animationsCount: state.heroAnimations.length,
      };
    },
    getHeroRigInfo() {
      return {
        heroStatus: state.heroStatus,
        meshes: state.heroMeshes,
        bones: state.heroBones,
        rightHandBone: state.rightHandBoneName,
        weaponSocketName: weaponSocketRight ? weaponSocketRight.name : null,
        animations: state.heroAnimations,
      };
    },
    setJoystick(x, y) {
      state.joyX = Math.max(-1, Math.min(1, Number(x) || 0));
      state.joyY = Math.max(-1, Math.min(1, Number(y) || 0));
    },
    setCameraMode(mode) {
      state.cameraMode = mode === 'FIRST_PERSON' ? 'FIRST_PERSON' : 'THIRD_PERSON';
    },
    setCameraDistance(dist) {
      state.camDist = Math.max(3.4, Math.min(11.0, Number(dist) || 5.4));
    },
    setGraphicsQuality(q) {
      applyQuality(q);
    },
    setAudio() {},
    setPlayerConfig() {},
    setRemotePlayers() {},
    triggerJump() {
      if (state.player.y <= 0.05) {
        state.player.vy = 7.4;
        playHeroAnimation('Jump', 0.12, true);
      }
    },
    triggerAttack() {
      state.player.attackTimer = 0.45;
      playHeroAnimation('Attack', 0.1, true);
      const d = Math.hypot(state.player.x - state.monster.x, state.player.z - state.monster.z);
      if (d < 5.5) {
        state.monster.hitFlash = 0.25;
        notifyHost('HIT_MONSTER', { distance: d });
      } else {
        notifyHost('ATTACK_SWING', { x: state.player.x, z: state.player.z });
      }
    },
    triggerSkill() {
      state.player.skillTimer = 0.65;
      playHeroAnimation('Attack', 0.1, true);
      const d = Math.hypot(state.player.x - state.monster.x, state.player.z - state.monster.z);
      notifyHost('SKILL_NOVA', { hitMonster: d < 9.5 });
    },
    triggerDefend() {
      state.player.defendTimer = 1.0;
      playHeroAnimation('Defend', 0.12, false);
    },
    triggerInteract() {
      notifyHost('EXPLORE_RUINS', { x: state.player.x, z: state.player.z });
    },
    syncWorldState(jsonStr) {
      try {
        const w = typeof jsonStr === 'string' ? JSON.parse(jsonStr) : jsonStr;
        if (typeof w.monsterHp === 'number') state.monster.hp = w.monsterHp;
        if (typeof w.bossActive === 'boolean') state.bossActive = w.bossActive;
      } catch (e) {}
    }
  };

  let lastTs = performance.now();
  let tick = 0;
  function animate(now) {
    requestAnimationFrame(animate);
    const dt = Math.max(0.001, Math.min(0.05, (now - lastTs) / 1000));
    lastTs = now;
    tick++;

    const p = state.player;
    const mag = Math.min(1, Math.hypot(state.joyX, state.joyY));
    if (mag > 0.04) {
      const nx = state.joyX / Math.max(1, Math.hypot(state.joyX, state.joyY));
      const ny = state.joyY / Math.max(1, Math.hypot(state.joyX, state.joyY));
      const fwdX = Math.sin(state.camYaw);
      const fwdZ = Math.cos(state.camYaw);
      const rightX = -Math.cos(state.camYaw);
      const rightZ = Math.sin(state.camYaw);
      const speed = 5.5 * mag;
      const vx = (fwdX * ny + rightX * nx) * speed * dt;
      const vz = (fwdZ * ny + rightZ * nx) * speed * dt;
      p.x = Math.max(-25, Math.min(25, p.x + vx));
      p.z = Math.max(-25, Math.min(25, p.z + vz));
      p.yaw = Math.atan2(vx, vz);
    }

    if (p.attackTimer > 0) p.attackTimer = Math.max(0, p.attackTimer - dt);
    if (p.defendTimer > 0) p.defendTimer = Math.max(0, p.defendTimer - dt);

    if (p.y > 0 || p.vy > 0) {
      p.y += p.vy * dt;
      p.vy -= 18 * dt;
      if (p.y < 0) { p.y = 0; p.vy = 0; }
    }

    playerGroup.position.set(p.x, p.y, p.z);
    playerGroup.rotation.y = p.yaw;

    if (heroMixer) {
      if (p.y <= 0.05 && p.attackTimer <= 0 && p.defendTimer <= 0) {
        if (mag > 0.6) playHeroAnimation('Run', 0.18, false);
        else if (mag > 0.04) playHeroAnimation('Walk', 0.18, false);
        else playHeroAnimation('Idle', 0.22, false);
      }
      heroMixer.update(dt);
    }

    if (gltfCrystalGroup) {
      gltfCrystalGroup.rotation.y += dt * 1.1;
      gltfCrystalGroup.position.y = 1.1 + Math.sin(now * 0.003) * 0.18;
    }

    if (p.skillTimer > 0) {
      p.skillTimer = Math.max(0, p.skillTimer - dt);
      novaRing.visible = true;
      const sc = 1 + (1 - p.skillTimer / 0.65) * 6.5;
      novaRing.scale.set(sc, sc, 1);
      novaRing.position.set(p.x, p.y + 0.15, p.z);
    } else {
      novaRing.visible = false;
    }

    if (state.monster.hitFlash > 0) {
      state.monster.hitFlash = Math.max(0, state.monster.hitFlash - dt);
      monsterMesh.material.color.setHex(0xff3b6b);
    } else {
      monsterMesh.material.color.setHex(0x45a85f);
    }

    if (state.cameraMode === 'FIRST_PERSON') {
      playerGroup.visible = false;
      camera.position.set(p.x, p.y + 1.62, p.z);
      camera.lookAt(
        p.x + Math.sin(state.camYaw) * 6,
        p.y + 1.62 - Math.sin(state.camPitch) * 3,
        p.z + Math.cos(state.camYaw) * 6
      );
    } else {
      playerGroup.visible = true;
      const cx = p.x - Math.sin(state.camYaw) * state.camDist;
      const cz = p.z - Math.cos(state.camYaw) * state.camDist;
      const cy = p.y + 2.0 + Math.sin(state.camPitch) * (state.camDist * 0.7);
      camera.position.set(cx, cy, cz);
      camera.lookAt(p.x, p.y + 1.15, p.z);
    }

    renderer.render(scene, camera);

    if (!readySent) {
      readySent = true;
      if (loadingOverlay) loadingOverlay.classList.add('hidden');
      notifyHost('READY', { renderer: `Three.js r${THREE.REVISION} (${state.gltfStatus})` });
    }
    if (statusPill) {
      const heroBadge = state.heroStatus === 'HERO_GLB_READY'
        ? `HERO OK (${state.heroBones.length} bones${state.socketReady ? ' + Socket' : ''})`
        : 'LETAKKAN hero_male.glb -> assets/models/';
      statusPill.textContent = `THREE.JS r${THREE.REVISION} • ${heroBadge} • ${state.cameraMode === 'FIRST_PERSON' ? 'FP' : 'TP'} • ${state.quality}`;
    }
    if (tick % 15 === 0) {
      notifyHost('POSITION', { x: p.x, z: p.z, yaw: p.yaw });
    }
  }
  requestAnimationFrame(animate);
} catch (err) {
  showError('Gagal menjalankan Three.js: ' + (err && err.message ? err.message : String(err)));
}
