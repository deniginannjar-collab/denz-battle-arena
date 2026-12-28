import * as THREE from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';
import {
  captureTargetBindRig,
  retargetClipToTargetRig,
  selectPrimaryActionClip,
} from './anim_retarget.js';
import { createGrenadeSystem } from './grenade_fx.js';
import { createMonsterController, MONSTER_MODEL_FILES } from './monster_ai.js';
import { createMysticForestEnvironment } from './mystic_forest_placer.js';

const rootEl = document.getElementById('threeRoot');
const loadingOverlay = document.getElementById('loadingOverlay');
const loadingText = document.getElementById('loadingText');
const errorBanner = document.getElementById('errorBanner');
const statusPill = document.getElementById('statusPill');
const weaponDrawer = document.getElementById('weaponDrawer');
const weaponDrawerToggle = document.getElementById('weaponDrawerToggle');
const weaponSlotsBar = document.getElementById('weaponSlotsBar');

const ASSETS_BASE_URL = 'https://appassets.androidplatform.net/assets/';
const MODELS_BASE_URL = `${ASSETS_BASE_URL}models/`;
const WEAPONS_JSON_URL = `${ASSETS_BASE_URL}models/weapons/weapons.json`;
const WEAPON_STORAGE_KEY = 'denz_selected_weapon_id';
const WEAPON_TARGET_LENGTH_METERS = {
  pistol: 0.24,
  rifle: 0.72,
  shotgun: 0.68,
};

const HERO_TARGET_HEIGHT_METERS = 1.78;
const HERO_PRIMARY_CANDIDATES = [
  `${MODELS_BASE_URL}soldier_sf.glb`,
  `${MODELS_BASE_URL}Meshy_AI_soldier_sf_20261226_animate.glb`,
];
const HERO_FALLBACK_CANDIDATES = [
  `${MODELS_BASE_URL}hero_male.glb`,
];
const HERO_ANIM_CLIP_SOURCES = [
  {
    preferredName: 'Brag_n_Claps_Clean',
    urls: [
      `${MODELS_BASE_URL}avatar_brag_claps.glb`,
    ],
  },
];

const PLAYER_ACTION_CLIP_FILES = [
  { key: 'rifle_kneel_aim', file: 'rifle_kneel_aim.glb', priority: 1 },
  { key: 'rifle_aim_walk', file: 'rifle_aim_walk.glb', priority: 1 },
  { key: 'rifle_run', file: 'rifle_run.glb', priority: 1 },
  { key: 'rifle_fire', file: 'rifle_fire.glb', priority: 1 },
  { key: 'rifle_reload', file: 'rifle_reload.glb', priority: 1 },
  { key: 'pistol_fire', file: 'pistol_fire.glb', priority: 1 },
  { key: 'grenade_throw', file: 'grenade_throw.glb', priority: 2 },
  { key: 'prone_idle', file: 'prone_idle.glb', priority: 2 },
  { key: 'crawl_forward', file: 'crawl_forward.glb', priority: 2 },
  { key: 'hit_react', file: 'hit_react.glb', priority: 2 },
  { key: 'death_kneel_right', file: 'death_kneel_right.glb', priority: 2 },
  { key: 'melee_dagger_combo', file: 'melee_dagger_combo.glb', priority: 2 },
  { key: 'melee_sword_slash', file: 'melee_sword_slash.glb', priority: 2 },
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

function showWeaponError(msg, detail = null) {
  if (detail) {
    console.error(`[DenzThreePOC][Weapons][ERROR] ${msg}`, detail);
  } else {
    console.error(`[DenzThreePOC][Weapons][ERROR] ${msg}`);
  }
  state.weaponLoadError = msg;
  if (errorBanner) {
    errorBanner.style.display = 'block';
    errorBanner.textContent = msg;
  }
  notifyHost('DIAG', { message: msg, error: true, scope: 'WEAPONS' });
}

function clearWeaponError() {
  if (!state.weaponLoadError) return;
  state.weaponLoadError = null;
  if (errorBanner && !state.weaponsCatalogError) {
    errorBanner.style.display = 'none';
    errorBanner.textContent = '';
  }
}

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
  const directBone = root.getObjectByName('mixamorig:RightHand') || root.getObjectByName('RightHand');
  if (directBone) return directBone;
  const exactCandidates = [
    'mixamorig:RightHand',
    'RightHand',
    'mixamorigRightHand',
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

function resolveRightHandFormat(boneName) {
  if (!boneName) return 'NONE';
  if (boneName === 'mixamorig:RightHand' || /^mixamorig/i.test(boneName)) return 'MIXAMO';
  if (boneName === 'RightHand') return 'AVATURN';
  return 'GENERIC';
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
  heroModelLabel: 'soldier_sf',
  heroRole: null,
  heroUrl: null,
  heroBytes: 0,
  heroLoadMs: 0,
  heroTriangles: 0,
  heroMeshes: [],
  heroBones: [],
  heroHasRig: false,
  heroAnimations: [],
  activeAnimName: null,
  activeAnimIndex: -1,
  proceduralMotionActive: false,
  activePoseMode: 'INIT',
  requestedStance: 'STAND',
  appliedClipName: null,
  poseFallbackUsed: false,
  lastPoseDiagKey: '',
  rightHandBoneName: null,
  rightHandBoneFormat: null,
  socketMode: null,
  socketReady: false,
  weaponType: 'pistol',
  weaponVisible: true,
  activeWeaponId: null,
  activeWeaponSource: 'PROCEDURAL',
  activeWeaponNodesFound: { slide: null, trigger: null, magazine: null },
  weaponsCatalog: [],
  weaponsCatalogLoaded: false,
  weaponsCatalogError: null,
  weaponLoadError: null,
  muzzleFlashTimer: 0,
  recoilAmount: 0,
  recoilPosZ: 0,
  recoilPitchX: 0,
  cameraShake: 0,
  aimHoldTimer: 0,
  aimBlendWeight: 0,
  firearmGuardLoggedFor: new Set(),
  glbDiagLogged: new Set(),
  spectatorReady: false,
  spectatorClip: null,
  celebrationActive: false,
  celebrationTimer: 0,
  player: {
    x: 0,
    y: 0,
    z: 4.5,
    vy: 0,
    yaw: Math.PI,
    hp: 120,
    maxHp: 120,
    isDead: false,
    posture: 'STAND', // STAND | CROUCH | PRONE
    stanceCamYOffset: 2.0,
    stanceLookY: 1.15,
    stanceFppEyeY: 1.62,
    sabotageTimer: 0,
    ariseTimer: 0,
    emoteTimer: 0,
    attackTimer: 0,
    fireTimer: 0,
    reloadTimer: 0,
    grenadeTimer: 0,
    grenadeSpawnDelay: 0,
    grenadePending: false,
    grenadeCooldown: 0,
    hitReactTimer: 0,
    meleeTimer: 0,
    meleeComboIdx: 0,
    skillTimer: 0,
    defendTimer: 0,
    walkPhase: 0,
    wasAirborne: false,
    landSquashTimer: 0
  },
  ammo: {
    pistol: { current: 12, max: 12, reserve: 72, reloadSec: 1.15 },
    rifle: { current: 30, max: 30, reserve: 120, reloadSec: 1.65 },
    shotgun: { current: 6, max: 6, reserve: 36, reloadSec: 1.45 },
  },
  loadedExternalClips: {},
  failedExternalClips: {},
  monster: { x: 4.5, z: -3.5, hp: 180, hitFlash: 0, alive: true, aiState: 'PATROL' },
  bossActive: false
};

const ANIMATION_EVENT_MAP = {
  IDLE: { clip: 'Idle', loop: 'LoopRepeat', timeScale: 1.0, fade: 0.22 },
  WALK: { clip: 'Walking', loop: 'LoopRepeat', timeScale: 1.0, fade: 0.18 },
  RUN: { clip: 'Running', loop: 'LoopRepeat', timeScale: 1.15, fade: 0.18 },
  ATTACK: { clip: 'Attack', loop: 'LoopOnce', timeScale: 1.6, fade: 0.15 },
  SKILL: { clip: 'Skill_03', loop: 'LoopOnce', timeScale: 1.0, fade: 0.15 },
  UNARMED_ATTACK: { clip: 'Boxing_Practice', loop: 'LoopRepeat', timeScale: 1.0, fade: 0.18 },
  EMOTE: { clip: 'Boxing_Practice', loop: 'LoopRepeat', timeScale: 1.0, fade: 0.18 },
  LOW_HP: { clip: 'Unsteady_Walk', loop: 'LoopRepeat', timeScale: 1.0, fade: 0.20 },
  SABOTAGE: { clip: 'Unsteady_Walk', loop: 'LoopRepeat', timeScale: 1.0, fade: 0.20 },
  DEAD: { clip: 'death_kneel_right', fallbackClip: 'Dead', loop: 'LoopOnce', clampWhenFinished: true, timeScale: 1.0, fade: 0.15, model: 'death_kneel_right.glb' },
  DEATH_KNEEL_RIGHT: { clip: 'death_kneel_right', fallbackClip: 'Dead', loop: 'LoopOnce', clampWhenFinished: true, timeScale: 1.0, fade: 0.15, model: 'death_kneel_right.glb' },
  HIT_REACT: { clip: 'hit_react', fallbackClip: 'Unsteady_Walk', loop: 'LoopOnce', timeScale: 1.05, fade: 0.10, model: 'hit_react.glb' },
  RIFLE_KNEEL_AIM: { clip: 'rifle_kneel_aim', fallbackClip: 'Idle', loop: 'LoopRepeat', timeScale: 1.0, fade: 0.15, model: 'rifle_kneel_aim.glb' },
  RIFLE_AIM_WALK: { clip: 'rifle_aim_walk', fallbackClip: 'Walking', loop: 'LoopRepeat', timeScale: 1.0, fade: 0.14, model: 'rifle_aim_walk.glb' },
  RIFLE_RUN: { clip: 'rifle_run', fallbackClip: 'Running', loop: 'LoopRepeat', timeScale: 1.12, fade: 0.16, model: 'rifle_run.glb' },
  RIFLE_FIRE: { clip: 'rifle_fire', loop: 'LoopOnce', timeScale: 1.35, fade: 0.08, model: 'rifle_fire.glb' },
  RIFLE_RELOAD: { clip: 'rifle_reload', fallbackClip: 'Idle', loop: 'LoopOnce', timeScale: 1.0, fade: 0.15, model: 'rifle_reload.glb' },
  PISTOL_FIRE: { clip: 'pistol_fire', loop: 'LoopOnce', timeScale: 1.25, fade: 0.08, model: 'pistol_fire.glb' },
  GRENADE_THROW: { clip: 'grenade_throw', fallbackClip: 'Skill_03', loop: 'LoopOnce', timeScale: 1.1, fade: 0.12, model: 'grenade_throw.glb' },
  PRONE_IDLE: { clip: 'prone_idle', fallbackClip: 'Idle', loop: 'LoopRepeat', timeScale: 1.0, fade: 0.16, model: 'prone_idle.glb' },
  CRAWL_FORWARD: { clip: 'crawl_forward', fallbackClip: 'Walking', loop: 'LoopRepeat', timeScale: 1.0, fade: 0.14, model: 'crawl_forward.glb' },
  MELEE_DAGGER_COMBO: { clip: 'melee_dagger_combo', fallbackClip: 'Attack', loop: 'LoopOnce', timeScale: 1.25, fade: 0.12, model: 'melee_dagger_combo.glb' },
  MELEE_SWORD_SLASH: { clip: 'melee_sword_slash', fallbackClip: 'Attack', loop: 'LoopOnce', timeScale: 1.25, fade: 0.12, model: 'melee_sword_slash.glb' },
  // Canonical Phase 2 state aliases
  CROUCH: { clip: 'rifle_kneel_aim', fallbackClip: 'Idle', loop: 'LoopRepeat', timeScale: 1.0, fade: 0.15, model: 'rifle_kneel_aim.glb' },
  PRONE: { clip: 'prone_idle', fallbackClip: 'Idle', loop: 'LoopRepeat', timeScale: 1.0, fade: 0.16, model: 'prone_idle.glb' },
  FIRE_PISTOL: { clip: 'pistol_fire', loop: 'LoopOnce', timeScale: 1.25, fade: 0.08, model: 'pistol_fire.glb' },
  FIRE_RIFLE: { clip: 'rifle_fire', loop: 'LoopOnce', timeScale: 1.35, fade: 0.08, model: 'rifle_fire.glb' },
  FIRE_SHOTGUN: { clip: 'rifle_fire', loop: 'LoopOnce', timeScale: 1.10, fade: 0.10, model: null },
  MELEE: { clip: 'melee_sword_slash', fallbackClip: 'melee_dagger_combo', loop: 'LoopOnce', timeScale: 1.25, fade: 0.12, model: 'melee_sword_slash.glb' },
  MONSTER_WALK: { clip: 'MONSTER_WALK', loop: 'LoopRepeat', model: MONSTER_MODEL_FILES.walk },
  MONSTER_ROAR: { clip: 'MONSTER_ROAR', loop: 'LoopOnce', model: MONSTER_MODEL_FILES.roar },
  MONSTER_CLAW_SWIPE: { clip: 'MONSTER_CLAW_SWIPE', loop: 'LoopOnce', model: MONSTER_MODEL_FILES.clawSwipe },
  ARISE: { clip: 'Arise', loop: 'LoopOnce', autoReturnTo: 'Idle', timeScale: 1.0, fade: 0.15 },
  CELEBRATION: { clip: 'Brag_n_Claps_Clean', loop: 'LoopRepeat', model: 'avatar_brag_claps.glb' },
};

// Keep only 1 active player character in Three.js POC arena scene.
// Asset avatar_brag_claps.glb remains in app/src/main/assets/models/ for Studio preview.
const ENABLE_BACKGROUND_SPECTATOR = false;

/**
 * External firearm animation hook config.
 * Drop a new .glb clip into assets/models/ and set `clipUrl` + `clipName`
 * for PISTOL / RIFLE / SHOTGUN without rewriting renderer code.
 * While no compatible firearm clip is loaded, melee/slash clips remain blocked and
 * procedural recoil + forward aim + muzzle flash + Raycaster tracer run automatically.
 */
const WEAPON_ANIM_CONFIG = {
  pistol: {
    label: 'PISTOL',
    clipName: 'pistol_fire',
    clipUrl: `${MODELS_BASE_URL}pistol_fire.glb`,
    aimClipName: 'pistol_fire',
    keywords: ['pistol_fire', 'pistol_shoot', 'shoot', 'fire', 'pistol', 'aim'],
    timeScale: 1.25,
    fadeSec: 0.08,
    recoilPower: 0.52,
    range: 11.0,
    hitRange: 9.0,
    pelletCount: 1,
    spread: 0.018,
  },
  rifle: {
    label: 'RIFLE',
    clipName: 'rifle_fire',
    clipUrl: `${MODELS_BASE_URL}rifle_fire.glb`,
    aimClipName: 'rifle_kneel_aim',
    walkClipName: 'rifle_aim_walk',
    runClipName: 'rifle_run',
    reloadClipName: 'rifle_reload',
    keywords: ['rifle_fire', 'rifle_shoot', 'shoot', 'fire', 'rifle', 'aim'],
    timeScale: 1.35,
    fadeSec: 0.08,
    recoilPower: 0.72,
    range: 14.0,
    hitRange: 12.0,
    pelletCount: 1,
    spread: 0.012,
  },
  shotgun: {
    label: 'SHOTGUN',
    clipName: 'rifle_fire',
    clipUrl: null,
    aimClipName: 'rifle_kneel_aim',
    keywords: ['shotgun_fire', 'shotgun_shoot', 'rifle_fire', 'shoot', 'fire', 'shotgun', 'aim'],
    timeScale: 1.10,
    fadeSec: 0.10,
    recoilPower: 1.0,
    range: 8.5,
    hitRange: 7.5,
    pelletCount: 4,
    spread: 0.09,
  },
};

function getWeaponAnimConfig(weaponType) {
  const key = normalizeWeaponType(weaponType);
  return WEAPON_ANIM_CONFIG[key] || null;
}

function resolveWeaponFireClip(weaponType) {
  const cfg = getWeaponAnimConfig(weaponType);
  if (!cfg) return null;
  if (cfg.clipName) {
    const exact = Array.from(heroActions.keys()).find(
      (k) => k.toLowerCase() === String(cfg.clipName).toLowerCase()
    );
    if (exact && isFirearmClipCompatible(exact)) return exact;
  }
  const kwMatch = findAnimKeyByKeywords(cfg.keywords || ['shoot', 'fire', 'gun', 'aim']);
  return kwMatch && isFirearmClipCompatible(kwMatch) ? kwMatch : null;
}

function playWeaponFireAnimation(weaponType) {
  const cfg = getWeaponAnimConfig(weaponType);
  const clipName = resolveWeaponFireClip(weaponType);
  if (clipName && cfg) {
    playHeroAnimation(clipName, cfg.fadeSec || 0.10, true, cfg.timeScale || 1.25);
    return clipName;
  }
  const fallbackBlocked = findAnimKeyByKeywords(['attack', 'slash', 'swing']);
  if (!state.firearmGuardLoggedFor.has(weaponType)) {
    state.firearmGuardLoggedFor.add(weaponType);
    console.log(
      `[DenzThreePOC][FirearmGuard] Blocking melee clip "${fallbackBlocked || 'none'}" for firearm "${weaponType}"; using forward aim pose + procedural recoil + tracer.`
    );
  }
  return null;
}

let renderer = null;
let scene = null;
let camera = null;
let playerGroup = null;
let heroMotionGroup = null;
let heroRoot = null;
let heroBindRig = null;
let heroMixer = null;
const heroActions = new Map();
const heroActionList = [];
let activeHeroAction = null;
let spectatorGroup = null;
let spectatorMixer = null;
let spectatorAction = null;
let weaponSocketRight = null;
let weaponPivot = null;
let weaponGlbLoader = null;
let activeGlbWeaponGroup = null;
let activeGlbWeaponId = null;
let activeGlbWeaponFlash = null;
let activeWeaponNodes = null;
let weaponLoadToken = 0;
const weaponBufferCache = new Map();
let heroRightShoulderBone = null;
let heroRightArmBone = null;
let heroRightForeArmBone = null;
let heroRightHandBone = null;
let heroHeadBone = null;
let heroHipsBone = null;
const weaponMeshes = new Map();
const weaponMuzzleFlashes = [];
const activeTracers = [];
let weaponBasePos = new THREE.Vector3(0.005, 0.068, 0.002);
let weaponBaseRot = new THREE.Euler(Math.PI + 0.25, 0.0, 0.0);
let gltfCrystalGroup = null;
let monsterController = null;
let mysticForestEnv = null;
let heroBindFootOffsetY = 0;
let grenadeSystem = null;
let monsterMesh = null;
let novaRing = null;
let readySent = false;

const VALID_WEAPON_TYPES = ['pistol', 'rifle', 'shotgun', 'none'];

function normalizeWeaponType(rawType) {
  const key = String(rawType || '').trim().toLowerCase();
  if (!key || key === 'none' || key === 'unarmed' || key === 'empty' || key === 'kosong' || key === 'off' || key === 'hide') {
    return 'none';
  }
  if (key === 'rifle' || key === 'ar' || key === 'carbine' || key === 'smg' || key === 'assault') {
    return 'rifle';
  }
  if (key === 'shotgun' || key === 'sg' || key === 'pump') {
    return 'shotgun';
  }
  if (key === 'melee' || key === 'sword' || key === 'dagger' || key === 'knife' || key === 'blade') {
    return 'melee';
  }
  if (key === 'pistol' || key === 'gun' || key === 'handgun' || key === 'sidearm') {
    return 'pistol';
  }
  return 'pistol';
}

function createFirearmMaterials() {
  return {
    gunmetal: new THREE.MeshStandardMaterial({
      color: 0x262e38,
      metalness: 0.85,
      roughness: 0.28,
    }),
    darkSteel: new THREE.MeshStandardMaterial({
      color: 0x161b22,
      metalness: 0.78,
      roughness: 0.36,
    }),
    polymer: new THREE.MeshStandardMaterial({
      color: 0x1c2026,
      metalness: 0.18,
      roughness: 0.74,
    }),
    oliveGrip: new THREE.MeshStandardMaterial({
      color: 0x2f3b33,
      metalness: 0.12,
      roughness: 0.8,
    }),
    chrome: new THREE.MeshStandardMaterial({
      color: 0x8f9aa8,
      metalness: 0.9,
      roughness: 0.2,
    }),
    sightGlow: new THREE.MeshStandardMaterial({
      color: 0x22e8ff,
      emissive: 0x00b4d8,
      emissiveIntensity: 0.95,
      metalness: 0.2,
      roughness: 0.2,
    }),
    flashMat: new THREE.MeshBasicMaterial({
      color: 0xffc845,
      transparent: true,
      opacity: 0.92,
      side: THREE.DoubleSide,
    }),
  };
}

function attachMuzzleFlash(group, zTip, yBarrel, scale = 1.0) {
  const flashGroup = new THREE.Group();
  flashGroup.name = 'MuzzleFlash';
  flashGroup.position.set(0, yBarrel, zTip);
  flashGroup.visible = false;

  const coreMat = new THREE.MeshBasicMaterial({
    color: 0xfff3b0,
    transparent: true,
    opacity: 0.95,
  });
  const flameMat = new THREE.MeshBasicMaterial({
    color: 0xff8c1a,
    transparent: true,
    opacity: 0.82,
    side: THREE.DoubleSide,
  });

  const cone = new THREE.Mesh(new THREE.ConeGeometry(0.032 * scale, 0.13 * scale, 8), flameMat);
  cone.rotation.x = Math.PI / 2;
  cone.position.z = 0.06 * scale;
  flashGroup.add(cone);

  const core = new THREE.Mesh(new THREE.SphereGeometry(0.024 * scale, 8, 8), coreMat);
  flashGroup.add(core);

  group.add(flashGroup);
  weaponMuzzleFlashes.push(flashGroup);
}

function finalizeWeaponShadows(group) {
  group.traverse((part) => {
    if (part.isMesh && part.name !== 'MuzzleFlash' && part.parent?.name !== 'MuzzleFlash') {
      part.castShadow = true;
      part.receiveShadow = true;
    }
  });
}

function createPistolMesh(mats) {
  const g = new THREE.Group();
  g.name = 'Weapon_Pistol';

  // Grip centered near (0, 0, 0) to align inside mixamorig:RightHand palm
  const grip = new THREE.Mesh(new THREE.BoxGeometry(0.028, 0.105, 0.042), mats.polymer);
  grip.position.set(0, -0.012, -0.015);
  grip.rotation.x = -0.22;
  g.add(grip);

  const frame = new THREE.Mesh(new THREE.BoxGeometry(0.03, 0.024, 0.175), mats.polymer);
  frame.position.set(0, 0.042, 0.058);
  g.add(frame);

  const triggerGuard = new THREE.Mesh(new THREE.BoxGeometry(0.014, 0.026, 0.042), mats.polymer);
  triggerGuard.position.set(0, 0.022, 0.036);
  g.add(triggerGuard);

  const slide = new THREE.Mesh(new THREE.BoxGeometry(0.032, 0.03, 0.188), mats.gunmetal);
  slide.position.set(0, 0.064, 0.062);
  g.add(slide);

  const barrel = new THREE.Mesh(new THREE.CylinderGeometry(0.009, 0.009, 0.045, 10), mats.chrome);
  barrel.rotation.x = Math.PI / 2;
  barrel.position.set(0, 0.063, 0.165);
  g.add(barrel);

  const frontSight = new THREE.Mesh(new THREE.BoxGeometry(0.006, 0.008, 0.008), mats.sightGlow);
  frontSight.position.set(0, 0.082, 0.145);
  g.add(frontSight);

  attachMuzzleFlash(g, 0.19, 0.063, 0.9);
  finalizeWeaponShadows(g);
  return g;
}

function createRifleMesh(mats) {
  const g = new THREE.Group();
  g.name = 'Weapon_Rifle';

  const grip = new THREE.Mesh(new THREE.BoxGeometry(0.03, 0.105, 0.04), mats.oliveGrip);
  grip.position.set(0, -0.012, -0.01);
  grip.rotation.x = -0.24;
  g.add(grip);

  const receiver = new THREE.Mesh(new THREE.BoxGeometry(0.042, 0.062, 0.25), mats.gunmetal);
  receiver.position.set(0, 0.056, 0.065);
  g.add(receiver);

  const magazine = new THREE.Mesh(new THREE.BoxGeometry(0.026, 0.12, 0.048), mats.darkSteel);
  magazine.position.set(0, -0.02, 0.11);
  magazine.rotation.x = 0.2;
  g.add(magazine);

  const stock = new THREE.Mesh(new THREE.BoxGeometry(0.034, 0.085, 0.19), mats.polymer);
  stock.position.set(0, 0.042, -0.145);
  g.add(stock);

  const handguard = new THREE.Mesh(new THREE.BoxGeometry(0.04, 0.048, 0.22), mats.polymer);
  handguard.position.set(0, 0.06, 0.29);
  g.add(handguard);

  const barrel = new THREE.Mesh(new THREE.CylinderGeometry(0.011, 0.011, 0.24, 10), mats.darkSteel);
  barrel.rotation.x = Math.PI / 2;
  barrel.position.set(0, 0.064, 0.44);
  g.add(barrel);

  const muzzleBrake = new THREE.Mesh(new THREE.CylinderGeometry(0.015, 0.014, 0.042, 10), mats.chrome);
  muzzleBrake.rotation.x = Math.PI / 2;
  muzzleBrake.position.set(0, 0.064, 0.56);
  g.add(muzzleBrake);

  const opticBody = new THREE.Mesh(new THREE.BoxGeometry(0.028, 0.032, 0.075), mats.darkSteel);
  opticBody.position.set(0, 0.104, 0.08);
  g.add(opticBody);

  const opticLens = new THREE.Mesh(new THREE.BoxGeometry(0.018, 0.018, 0.08), mats.sightGlow);
  opticLens.position.set(0, 0.104, 0.08);
  g.add(opticLens);

  attachMuzzleFlash(g, 0.585, 0.064, 1.3);
  finalizeWeaponShadows(g);
  return g;
}

function createShotgunMesh(mats) {
  const g = new THREE.Group();
  g.name = 'Weapon_Shotgun';

  const grip = new THREE.Mesh(new THREE.BoxGeometry(0.032, 0.1, 0.042), mats.polymer);
  grip.position.set(0, -0.01, -0.01);
  grip.rotation.x = -0.25;
  g.add(grip);

  const receiver = new THREE.Mesh(new THREE.BoxGeometry(0.046, 0.058, 0.22), mats.darkSteel);
  receiver.position.set(0, 0.054, 0.065);
  g.add(receiver);

  const stock = new THREE.Mesh(new THREE.BoxGeometry(0.036, 0.08, 0.18), mats.polymer);
  stock.position.set(0, 0.038, -0.13);
  g.add(stock);

  const mainBarrel = new THREE.Mesh(new THREE.CylinderGeometry(0.015, 0.015, 0.38, 12), mats.gunmetal);
  mainBarrel.rotation.x = Math.PI / 2;
  mainBarrel.position.set(0, 0.07, 0.35);
  g.add(mainBarrel);

  const underTube = new THREE.Mesh(new THREE.CylinderGeometry(0.012, 0.012, 0.31, 10), mats.darkSteel);
  underTube.rotation.x = Math.PI / 2;
  underTube.position.set(0, 0.04, 0.31);
  g.add(underTube);

  const pump = new THREE.Mesh(new THREE.BoxGeometry(0.042, 0.036, 0.14), mats.oliveGrip);
  pump.position.set(0, 0.04, 0.28);
  g.add(pump);

  const reflexSight = new THREE.Mesh(new THREE.BoxGeometry(0.022, 0.018, 0.038), mats.sightGlow);
  reflexSight.position.set(0, 0.092, 0.09);
  g.add(reflexSight);

  attachMuzzleFlash(g, 0.55, 0.07, 1.55);
  finalizeWeaponShadows(g);
  return g;
}

function createMeleeMesh(mats) {
  const g = new THREE.Group();
  g.name = 'Weapon_Melee_Fallback';

  const grip = new THREE.Mesh(new THREE.CylinderGeometry(0.014, 0.016, 0.14, 10), mats.polymer);
  grip.position.set(0, 0.0, 0.0);
  g.add(grip);

  const pommel = new THREE.Mesh(new THREE.SphereGeometry(0.018, 10, 8), mats.gunmetal);
  pommel.position.set(0, -0.075, 0.0);
  g.add(pommel);

  const guard = new THREE.Mesh(new THREE.BoxGeometry(0.082, 0.016, 0.028), mats.darkSteel);
  guard.position.set(0, 0.072, 0.0);
  g.add(guard);

  const blade = new THREE.Mesh(new THREE.BoxGeometry(0.028, 0.42, 0.008), mats.gunmetal);
  blade.position.set(0, 0.29, 0.0);
  g.add(blade);

  const edge = new THREE.Mesh(new THREE.BoxGeometry(0.008, 0.40, 0.012), mats.sightGlow);
  edge.position.set(0.0, 0.295, 0.010);
  g.add(edge);

  // Consistent forward-ready blade orientation (+Z tilt, +Y edge up) matching studio_preview.js
  g.rotation.set(Math.PI * 0.38, 0, 0);
  finalizeWeaponShadows(g);
  return g;
}

function buildFirearmRack(socketGroup) {
  weaponMeshes.clear();
  weaponMuzzleFlashes.length = 0;

  weaponPivot = new THREE.Group();
  weaponPivot.name = 'FirearmPivot';

  const mats = createFirearmMaterials();
  const pistol = createPistolMesh(mats);
  const rifle = createRifleMesh(mats);
  const shotgun = createShotgunMesh(mats);
  const melee = createMeleeMesh(mats);

  weaponMeshes.set('pistol', pistol);
  weaponMeshes.set('rifle', rifle);
  weaponMeshes.set('shotgun', shotgun);
  weaponMeshes.set('melee', melee);

  weaponPivot.add(pistol);
  weaponPivot.add(rifle);
  weaponPivot.add(shotgun);
  weaponPivot.add(melee);
  socketGroup.add(weaponPivot);
}

const avaturnHandBasisMatrix = new THREE.Matrix4().makeBasis(
  new THREE.Vector3(0, -1, 0),
  new THREE.Vector3(0, 0, -1),
  new THREE.Vector3(1, 0, 0)
);

function applyWeaponSocketTransform() {
  if (!weaponSocketRight) return;
  if (state.socketMode === 'BONE_RIGHT_HAND') {
    if (state.rightHandBoneFormat === 'AVATURN') {
      weaponBasePos.set(0.005, 0.058, 0.004);
      weaponBaseRot.setFromRotationMatrix(avaturnHandBasisMatrix);
    } else {
      weaponBasePos.set(0.005, 0.068, 0.002);
      weaponBaseRot.set(Math.PI + 0.25, 0.0, 0.0);
    }
  } else {
    weaponBasePos.set(-0.34, 0.92, 0.18);
    weaponBaseRot.set(0.05, 0.0, 0.0);
  }
  weaponSocketRight.position.copy(weaponBasePos);
  weaponSocketRight.rotation.copy(weaponBaseRot);
}

function readSavedWeaponId() {
  try {
    return window.localStorage ? window.localStorage.getItem(WEAPON_STORAGE_KEY) : null;
  } catch (e) {
    console.warn('[DenzThreePOC][Weapons] localStorage tidak tersedia untuk membaca pilihan senjata:', e);
    return null;
  }
}

function saveSelectedWeaponId(weaponId) {
  try {
    if (!window.localStorage) return;
    if (weaponId) {
      window.localStorage.setItem(WEAPON_STORAGE_KEY, String(weaponId));
    } else {
      window.localStorage.removeItem(WEAPON_STORAGE_KEY);
    }
  } catch (e) {
    console.warn('[DenzThreePOC][Weapons] localStorage gagal menyimpan pilihan senjata:', e);
  }
}

function disposeMaterialResources(material) {
  if (!material) return;
  const texKeys = [
    'map', 'normalMap', 'roughnessMap', 'metalnessMap', 'aoMap',
    'emissiveMap', 'alphaMap', 'bumpMap', 'displacementMap', 'envMap',
    'specularMap', 'lightMap',
  ];
  for (const k of texKeys) {
    const tex = material[k];
    if (tex && typeof tex.dispose === 'function') {
      tex.dispose();
    }
  }
  if (typeof material.dispose === 'function') {
    material.dispose();
  }
}

function disposeObject3D(root) {
  if (!root) return;
  if (root.parent) {
    root.parent.remove(root);
  }
  root.traverse((obj) => {
    if (obj.geometry && typeof obj.geometry.dispose === 'function') {
      obj.geometry.dispose();
    }
    if (obj.material) {
      if (Array.isArray(obj.material)) {
        for (const m of obj.material) disposeMaterialResources(m);
      } else {
        disposeMaterialResources(obj.material);
      }
    }
  });
}

function clearActiveGlbWeapon() {
  if (activeGlbWeaponFlash) {
    const idx = weaponMuzzleFlashes.indexOf(activeGlbWeaponFlash);
    if (idx !== -1) weaponMuzzleFlashes.splice(idx, 1);
    activeGlbWeaponFlash = null;
  }
  if (activeGlbWeaponGroup) {
    disposeObject3D(activeGlbWeaponGroup);
    activeGlbWeaponGroup = null;
  }
  activeGlbWeaponId = null;
  activeWeaponNodes = null;
  state.activeWeaponNodesFound = { slide: null, trigger: null, magazine: null };
}

function findOptionalWeaponNode(root, requestedName, fallbackNames = []) {
  if (!root) return null;
  const candidates = [requestedName, ...fallbackNames]
    .map((n) => (n == null ? '' : String(n).trim()))
    .filter(Boolean);
  if (!candidates.length) return null;

  for (const candidate of candidates) {
    const direct = root.getObjectByName(candidate);
    if (direct) return direct;
  }

  let ciExact = null;
  let ciPartial = null;
  const lowered = candidates.map((c) => c.toLowerCase());
  root.traverse((obj) => {
    const objName = String(obj.name || '').trim().toLowerCase();
    if (!objName) return;
    if (!ciExact && lowered.includes(objName)) {
      ciExact = obj;
    } else if (!ciPartial && lowered.some((c) => c.length >= 3 && objName.includes(c))) {
      ciPartial = obj;
    }
  });
  return ciExact || ciPartial || null;
}

function extractOptionalWeaponNodes(modelScene, nodeSpec, modelScale) {
  const spec = nodeSpec && typeof nodeSpec === 'object' ? nodeSpec : {};
  const slideNode = findOptionalWeaponNode(modelScene, spec.slide, ['slide', 'bolt', 'charging_handle', 'action']);
  const triggerNode = findOptionalWeaponNode(modelScene, spec.trigger, ['trigger']);
  const magazineNode = findOptionalWeaponNode(modelScene, spec.magazine, ['mag', 'magazine', 'clip']);

  const safeScale = Math.max(0.0001, Number(modelScale) || 1.0);
  const extracted = {
    slide: slideNode,
    trigger: triggerNode,
    magazine: magazineNode,
    slideBasePos: slideNode ? slideNode.position.clone() : null,
    triggerBaseRot: triggerNode ? triggerNode.rotation.clone() : null,
    magazineBasePos: magazineNode ? magazineNode.position.clone() : null,
    slideRecoilDist: 0.03 / safeScale,
  };

  state.activeWeaponNodesFound = {
    slide: slideNode ? slideNode.name : null,
    trigger: triggerNode ? triggerNode.name : null,
    magazine: magazineNode ? magazineNode.name : null,
  };

  const missing = [];
  if (!slideNode) missing.push('slide/bolt');
  if (!triggerNode) missing.push('trigger');
  if (!magazineNode) missing.push('magazine');
  if (missing.length) {
    console.info(`[DenzThreePOC][Weapons] Node opsional tidak ditemukan (dilewati aman): ${missing.join(', ')}`);
  }
  return extracted;
}

function normalizeWeaponGlbTransform(modelScene, weaponType, modelPath = '') {
  const wrapper = new THREE.Group();
  wrapper.name = `WeaponGLB_${weaponType}`;
  wrapper.rotation.set(0, 0, 0);
  const orientGroup = new THREE.Group();
  orientGroup.name = 'WeaponGLBOrient';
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
  const longestAxis = Math.max(0.001, orientedSize.x, orientedSize.y, orientedSize.z);
  const targetLen = WEAPON_TARGET_LENGTH_METERS[weaponType] || 0.3;
  const scaleFactor = targetLen / longestAxis;
  orientGroup.scale.setScalar(scaleFactor);
  orientGroup.updateMatrixWorld(true);

  const scaledBox = new THREE.Box3().setFromObject(orientGroup);
  const center = new THREE.Vector3();
  scaledBox.getCenter(center);
  const scaledSize = new THREE.Vector3();
  scaledBox.getSize(scaledSize);

  // Place grip slightly behind center so the barrel projects forward (+Z) out of the hand socket
  orientGroup.position.x -= center.x;
  orientGroup.position.y -= center.y - scaledSize.y * 0.14;
  orientGroup.position.z -= scaledBox.min.z + scaledSize.z * (weaponType === 'pistol' ? 0.24 : 0.34);
  orientGroup.updateMatrixWorld(true);

  const finalBox = new THREE.Box3().setFromObject(orientGroup);
  wrapper.add(orientGroup);

  const muzzleTipZ = finalBox.max.z + 0.015;
  const muzzleTipY = finalBox.max.y * 0.72 + finalBox.min.y * 0.28;
  return { wrapper, muzzleTipZ, muzzleTipY, scaleFactor };
}

function resolveWeaponAssetUrl(modelPath) {
  const clean = String(modelPath || '').trim();
  if (!clean) return '';
  if (/^https?:\/\//i.test(clean)) return clean;
  return `${ASSETS_BASE_URL}${clean.replace(/^\/+/, '')}`;
}

function resolveCatalogEntry(idOrType) {
  const key = String(idOrType || '').trim().toLowerCase();
  if (!key || key === 'none' || key === 'unarmed' || key === 'kosong') return null;
  const byId = state.weaponsCatalog.find((w) => w.id.toLowerCase() === key);
  if (byId) return byId;
  return state.weaponsCatalog.find((w) => w.type.toLowerCase() === key && w.enabled) ||
    state.weaponsCatalog.find((w) => w.type.toLowerCase() === key) ||
    null;
}

function showProceduralWeaponFallback(normalizedType) {
  for (const [key, mesh] of weaponMeshes.entries()) {
    mesh.visible = state.weaponVisible && key === normalizedType;
  }
  state.activeWeaponSource = state.weaponVisible ? 'PROCEDURAL_FALLBACK' : 'NONE';
}

function updateWeaponDrawerToggleLabel() {
  if (!weaponDrawerToggle || !weaponDrawer) return;
  const isOpen = weaponDrawer.classList.contains('open');
  const activeEntry = state.weaponsCatalog.find((w) => w.id === state.activeWeaponId);
  const activeLabel = state.weaponVisible
    ? (activeEntry?.name || state.weaponType.toUpperCase())
    : 'KOSONG';
  weaponDrawerToggle.setAttribute('aria-expanded', isOpen ? 'true' : 'false');
  weaponDrawerToggle.textContent = `${activeLabel} ${isOpen ? '▼' : '▲'}`;
}

if (weaponDrawerToggle && weaponDrawer) {
  weaponDrawerToggle.addEventListener('click', () => {
    weaponDrawer.classList.toggle('open');
    updateWeaponDrawerToggleLabel();
  });
}

function renderWeaponSlotsBar() {
  if (!weaponSlotsBar) return;
  weaponSlotsBar.innerHTML = '';
  if (!state.weaponsCatalog.length) {
    if (weaponDrawer) weaponDrawer.style.display = 'none';
    return;
  }
  if (weaponDrawer) weaponDrawer.style.display = 'flex';

  for (const entry of state.weaponsCatalog) {
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 'weapon-slot';
    btn.dataset.weaponId = entry.id;
    btn.dataset.weaponType = entry.type;
    btn.setAttribute('role', 'tab');

    const isLocked = !entry.enabled;
    const isActive = state.weaponVisible && (
      state.activeWeaponId === entry.id ||
      (!state.activeWeaponId && state.weaponType === entry.type)
    );

    if (isLocked) {
      btn.classList.add('locked');
      btn.disabled = true;
      btn.setAttribute('aria-disabled', 'true');
      btn.setAttribute('aria-selected', 'false');
    } else if (isActive) {
      btn.classList.add('active');
      btn.setAttribute('aria-selected', 'true');
    } else {
      btn.setAttribute('aria-selected', 'false');
    }

    const dot = document.createElement('span');
    dot.className = 'slot-type-dot';
    btn.appendChild(dot);

    const label = document.createElement('span');
    label.textContent = entry.name || entry.type.toUpperCase();
    btn.appendChild(label);

    if (isLocked) {
      const badge = document.createElement('span');
      badge.className = 'slot-lock-badge';
      badge.textContent = 'LOCKED';
      btn.appendChild(badge);
    }

    btn.addEventListener('click', () => {
      if (isLocked) return;
      saveSelectedWeaponId(entry.id);
      equipWeaponById(entry.id, { fromSlotClick: true });
    });

    weaponSlotsBar.appendChild(btn);
  }
  updateWeaponDrawerToggleLabel();
}

async function fetchWeaponGlbBuffer(entry, url) {
  if (weaponBufferCache.has(url)) {
    return weaponBufferCache.get(url);
  }
  let res;
  try {
    res = await fetch(url, { cache: 'no-cache' });
  } catch (netErr) {
    throw new Error(`Network fetch gagal untuk GLB senjata "${entry.id}" (${url}): ${netErr && netErr.message ? netErr.message : String(netErr)}`);
  }
  if (!res.ok) {
    throw new Error(`HTTP ${res.status} (${res.statusText || 'Not Found'}) saat memuat GLB senjata "${entry.id}" dari ${url}`);
  }
  const buffer = await res.arrayBuffer();
  if (!buffer || buffer.byteLength < 12) {
    throw new Error(`File GLB senjata "${entry.id}" kosong atau tidak valid (${buffer ? buffer.byteLength : 0} bytes): ${url}`);
  }
  // Cache up to 4 raw buffers so re-equipping feels instant while old GPU meshes stay disposed.
  if (weaponBufferCache.size >= 4) {
    const oldestKey = weaponBufferCache.keys().next().value;
    weaponBufferCache.delete(oldestKey);
  }
  weaponBufferCache.set(url, buffer);
  return buffer;
}

async function loadWeaponGlbIntoSocket(entry) {
  if (!entry || !entry.modelPath) return false;
  if (!weaponPivot || !weaponGlbLoader) {
    // Hero rig/socket not yet mounted; state.activeWeaponId is remembered and loaded once socket is ready.
    return false;
  }

  const token = ++weaponLoadToken;
  const normalizedType = normalizeWeaponType(entry.type);
  const url = resolveWeaponAssetUrl(entry.modelPath);

  // Dispose and remove previous weapon GLB before mounting the new one
  clearActiveGlbWeapon();
  for (const mesh of weaponMeshes.values()) mesh.visible = false;

  let buffer;
  try {
    buffer = await fetchWeaponGlbBuffer(entry, url);
  } catch (fetchErr) {
    if (token !== weaponLoadToken) return false;
    showWeaponError(fetchErr.message || String(fetchErr), fetchErr);
    showProceduralWeaponFallback(normalizedType);
    return false;
  }

  if (token !== weaponLoadToken) return false;

  return new Promise((resolve) => {
    weaponGlbLoader.parse(
      buffer.slice(0),
      '',
      (gltf) => {
        if (token !== weaponLoadToken) {
          disposeObject3D(gltf.scene);
          resolve(false);
          return;
        }
        try {
          clearActiveGlbWeapon();
          for (const mesh of weaponMeshes.values()) mesh.visible = false;

          const modelScene = gltf.scene;
          modelScene.traverse((child) => {
            if (child.isMesh) {
              child.castShadow = true;
              child.receiveShadow = true;
              if (child.material && child.material.envMapIntensity !== undefined) {
                child.material.envMapIntensity = 0.95;
              }
            }
          });

          const { wrapper, muzzleTipZ, muzzleTipY, scaleFactor } = normalizeWeaponGlbTransform(modelScene, normalizedType, entry.modelPath);
          attachMuzzleFlash(wrapper, muzzleTipZ, muzzleTipY, normalizedType === 'shotgun' ? 1.45 : (normalizedType === 'rifle' ? 1.25 : 0.85));
          activeGlbWeaponFlash = weaponMuzzleFlashes[weaponMuzzleFlashes.length - 1] || null;
          finalizeWeaponShadows(wrapper);

          activeWeaponNodes = extractOptionalWeaponNodes(modelScene, entry.nodes, scaleFactor);
          activeGlbWeaponGroup = wrapper;
          activeGlbWeaponId = entry.id;
          weaponPivot.add(wrapper);

          state.activeWeaponId = entry.id;
          state.activeWeaponSource = 'GLB';
          clearWeaponError();
          console.log(
            `[DenzThreePOC][Weapons] GLB dimuat "${entry.id}" (${entry.name}) -> scale=${scaleFactor.toFixed(4)}, nodes=${JSON.stringify(state.activeWeaponNodesFound)}`
          );
          renderWeaponSlotsBar();
          notifyHost('WEAPON_CHANGED', {
            weaponId: entry.id,
            weaponType: state.weaponType,
            visible: state.weaponVisible,
            source: 'GLB',
            nodes: { ...state.activeWeaponNodesFound },
            bone: state.rightHandBoneName,
            boneFormat: state.rightHandBoneFormat,
          });
          resolve(true);
        } catch (mountErr) {
          showWeaponError(
            `Gagal memasang GLB senjata "${entry.id}" ke socket tangan: ${mountErr && mountErr.message ? mountErr.message : String(mountErr)}`,
            mountErr
          );
          showProceduralWeaponFallback(normalizedType);
          resolve(false);
        }
      },
      (parseErr) => {
        if (token !== weaponLoadToken) {
          resolve(false);
          return;
        }
        const errText = parseErr && parseErr.message ? parseErr.message : String(parseErr);
        showWeaponError(`GLTFLoader parse gagal untuk senjata "${entry.id}" (${url}): ${errText}`, parseErr);
        showProceduralWeaponFallback(normalizedType);
        resolve(false);
      }
    );
  });
}

async function loadWeaponsCatalog() {
  let res;
  try {
    res = await fetch(WEAPONS_JSON_URL, { cache: 'no-cache' });
  } catch (netErr) {
    state.weaponsCatalogError = `Gagal fetch weapons.json (${WEAPONS_JSON_URL}): ${netErr && netErr.message ? netErr.message : String(netErr)}`;
    showWeaponError(state.weaponsCatalogError, netErr);
    return [];
  }

  if (!res.ok) {
    state.weaponsCatalogError = `Gagal memuat weapons.json (HTTP ${res.status} ${res.statusText || 'Not Found'}): ${WEAPONS_JSON_URL}`;
    showWeaponError(state.weaponsCatalogError);
    return [];
  }

  let parsed;
  try {
    const rawText = await res.text();
    parsed = JSON.parse(rawText);
  } catch (parseErr) {
    state.weaponsCatalogError = `JSON parse error pada weapons.json (${WEAPONS_JSON_URL}): ${parseErr && parseErr.message ? parseErr.message : String(parseErr)}`;
    showWeaponError(state.weaponsCatalogError, parseErr);
    return [];
  }

  if (!Array.isArray(parsed)) {
    state.weaponsCatalogError = 'Format weapons.json tidak valid: root harus berupa array daftar senjata.';
    showWeaponError(state.weaponsCatalogError);
    return [];
  }

  state.weaponsCatalogError = null;
  state.weaponsCatalog = parsed
    .filter((item) => item && typeof item === 'object' && item.id)
    .map((item) => ({
      id: String(item.id),
      name: String(item.name || item.id),
      type: normalizeWeaponType(item.type || item.id),
      modelPath: String(item.modelPath || ''),
      enabled: item.enabled === true,
      nodes: item.nodes && typeof item.nodes === 'object' ? item.nodes : {},
      credits: String(item.credits || ''),
    }));
  state.weaponsCatalogLoaded = true;

  const savedId = readSavedWeaponId();
  const savedEntry = savedId ? state.weaponsCatalog.find((w) => w.id === savedId && w.enabled) : null;
  const firstEnabled = state.weaponsCatalog.find((w) => w.enabled) || null;
  const initialEntry = savedEntry || firstEnabled;

  if (initialEntry) {
    state.activeWeaponId = initialEntry.id;
    state.weaponType = normalizeWeaponType(initialEntry.type);
    state.weaponVisible = state.weaponType !== 'none';
    saveSelectedWeaponId(initialEntry.id);
    if (weaponPivot && weaponGlbLoader) {
      loadWeaponGlbIntoSocket(initialEntry);
    }
  } else {
    console.warn('[DenzThreePOC][Weapons] Tidak ada senjata dengan enabled:true di weapons.json');
  }

  renderWeaponSlotsBar();
  notifyHost('WEAPONS_CATALOG', {
    count: state.weaponsCatalog.length,
    selectedId: state.activeWeaponId,
    items: state.weaponsCatalog.map((w) => ({ id: w.id, name: w.name, type: w.type, enabled: w.enabled })),
  });
  return state.weaponsCatalog;
}

function equipWeaponById(weaponId, options = {}) {
  const entry = state.weaponsCatalog.find((w) => w.id === String(weaponId || '').trim());
  if (!entry) {
    showWeaponError(`ID senjata "${weaponId}" tidak ditemukan di weapons.json`);
    return getWeaponInfo();
  }
  if (!entry.enabled) {
    console.warn(`[DenzThreePOC][Weapons] Senjata "${entry.id}" terkunci (enabled: false).`);
    return getWeaponInfo();
  }
  return setWeapon(entry.id, { ...options, persist: true });
}

function setWeapon(typeOrId, options = {}) {
  const catalogEntry = resolveCatalogEntry(typeOrId);
  const isExactCatalogId = !!(catalogEntry && String(typeOrId || '').trim().toLowerCase() === catalogEntry.id.toLowerCase());
  if (isExactCatalogId && !catalogEntry.enabled && options.fromSlotClick) {
    console.warn(`[DenzThreePOC][Weapons] Slot "${catalogEntry.id}" terkunci (enabled: false).`);
    return getWeaponInfo();
  }

  const normalized = catalogEntry && isExactCatalogId
    ? normalizeWeaponType(catalogEntry.type)
    : normalizeWeaponType(typeOrId);
  const nextId = (normalized !== 'none' && catalogEntry && catalogEntry.enabled && catalogEntry.type === normalized)
    ? catalogEntry.id
    : null;

  const changed = state.weaponType !== normalized || state.activeWeaponId !== nextId;
  state.weaponType = normalized;
  state.weaponVisible = normalized !== 'none';
  state.activeWeaponId = nextId;

  if (options.persist !== false && nextId) {
    saveSelectedWeaponId(nextId);
  }

  if (!state.weaponVisible) {
    weaponLoadToken++;
    clearActiveGlbWeapon();
    for (const mesh of weaponMeshes.values()) mesh.visible = false;
    for (const flash of weaponMuzzleFlashes) flash.visible = false;
    state.muzzleFlashTimer = 0;
    state.activeWeaponSource = 'NONE';
  } else if (catalogEntry && catalogEntry.enabled && catalogEntry.modelPath && catalogEntry.type === normalized) {
    if (activeGlbWeaponId !== catalogEntry.id || !activeGlbWeaponGroup) {
      loadWeaponGlbIntoSocket(catalogEntry);
    } else {
      for (const mesh of weaponMeshes.values()) mesh.visible = false;
      activeGlbWeaponGroup.visible = true;
      state.activeWeaponSource = 'GLB';
    }
  } else {
    weaponLoadToken++;
    clearActiveGlbWeapon();
    showProceduralWeaponFallback(normalized);
  }

  if (changed) {
    // Clear stale recoil / flash / pivot transform so weapon swaps never double-recoil or double-flip
    state.recoilAmount = 0;
    state.recoilPosZ = 0;
    state.recoilPitchX = 0;
    state.muzzleFlashTimer = 0;
    for (const flash of weaponMuzzleFlashes) flash.visible = false;
    if (weaponPivot) {
      weaponPivot.position.set(0, 0, 0);
      weaponPivot.quaternion.identity();
    }
  }

  applyWeaponSocketTransform();
  renderWeaponSlotsBar();

  if (changed) {
    console.log(`[DenzThreePOC][Weapon] Active weapon -> ${state.weaponType} (id=${state.activeWeaponId || 'procedural'}, visible=${state.weaponVisible})`);
    notifyAmmoState();
    notifyHost('WEAPON_CHANGED', {
      weaponId: state.activeWeaponId,
      weaponType: state.weaponType,
      visible: state.weaponVisible,
      source: state.activeWeaponSource,
      nodes: { ...state.activeWeaponNodesFound },
      bone: state.rightHandBoneName,
      boneFormat: state.rightHandBoneFormat,
    });
  }
  return getWeaponInfo();
}

function hideWeapon() {
  return setWeapon('none', { persist: false });
}

function showWeapon(type) {
  const target = type ? normalizeWeaponType(type) : (state.weaponType === 'none' ? 'pistol' : state.weaponType);
  return setWeapon(target === 'none' ? 'pistol' : target);
}

function cycleWeapon() {
  const currentIdx = VALID_WEAPON_TYPES.indexOf(state.weaponType);
  const nextType = VALID_WEAPON_TYPES[(currentIdx + 1) % VALID_WEAPON_TYPES.length];
  return setWeapon(nextType);
}

function getWeaponInfo() {
  return {
    weaponId: state.activeWeaponId,
    weaponType: state.weaponType,
    visible: state.weaponVisible,
    source: state.activeWeaponSource,
    nodes: { ...state.activeWeaponNodesFound },
    catalogCount: state.weaponsCatalog.length,
    catalogError: state.weaponsCatalogError,
    loadError: state.weaponLoadError,
    boneName: state.rightHandBoneName,
    boneFormat: state.rightHandBoneFormat,
    supportedBoneFormats: ['mixamorig:RightHand', 'RightHand'],
    socketMode: state.socketMode,
    supportedTypes: VALID_WEAPON_TYPES.slice(),
  };
}

const FIREARM_CLIP_PATTERN = /shoot|fire|gun|pistol|rifle|shotgun|aim|reload/i;
const MELEE_CLIP_PATTERN = /attack|slash|swing|sword|blade|strike|cleave|melee|dagger/i;

function isFirearmClipCompatible(clipName) {
  if (!clipName) return false;
  if (MELEE_CLIP_PATTERN.test(clipName)) return false;
  return FIREARM_CLIP_PATTERN.test(clipName);
}

function findArmBone(bones, names) {
  const lowered = names.map((n) => n.toLowerCase());
  return bones.find((b) => lowered.includes(String(b.name || '').trim().toLowerCase())) || null;
}

function buildGlbDiagnostics() {
  const animationNames = state.heroAnimations.map((a) => a.name);
  const boneNames = state.heroBones.map((b) => b.name);
  const fireClips = animationNames.filter((name) => isFirearmClipCompatible(name));
  const meleeClips = animationNames.filter((name) => MELEE_CLIP_PATTERN.test(name));
  return {
    model: state.heroModelLabel || 'unknown',
    animationsCount: animationNames.length,
    animations: animationNames,
    hasFireClip: fireClips.length > 0,
    fireClips,
    meleeClipsBlockedForFirearm: meleeClips,
    bonesCount: boneNames.length,
    bones: boneNames,
    aimBones: {
      rightShoulder: heroRightShoulderBone ? heroRightShoulderBone.name : null,
      rightArm: heroRightArmBone ? heroRightArmBone.name : null,
      rightForeArm: heroRightForeArmBone ? heroRightForeArmBone.name : null,
      rightHand: heroRightHandBone ? heroRightHandBone.name : null,
    },
  };
}

function logActiveGlbDiagnosticsOnce(modelLabel, bones, animations) {
  const animNames = (animations || []).map((a) => (typeof a === 'string' ? a : a.name)).filter(Boolean);
  const boneNames = (bones || []).map((b) => (typeof b === 'string' ? b : b.name)).filter(Boolean);
  const diagKey = `${modelLabel || 'unknown'}::${animNames.join('|')}::${boneNames.length}`;
  if (state.glbDiagLogged.has(diagKey)) return null;
  state.glbDiagLogged.add(diagKey);

  const fireClips = animNames.filter((name) => isFirearmClipCompatible(name));
  const hasFireClip = fireClips.length > 0;
  const payload = {
    model: modelLabel || 'unknown',
    hasFireClip,
    fireClips,
    animations: animNames,
    bones: boneNames,
  };
  console.log(
    `[DenzThreePOC][GLB-Diagnostics] model=${payload.model}, hasFireClip=${hasFireClip}, fireClips=[${fireClips.join(', ')}], animations(${animNames.length})=[${animNames.join(', ')}]`
  );
  console.log(
    `[DenzThreePOC][GLB-Bones] model=${payload.model}, total=${boneNames.length}, bones=[${boneNames.join(', ')}]`
  );
  notifyHost('DIAG', {
    message: hasFireClip
      ? `GLB ${payload.model}: clip tembak ditemukan (${fireClips.join(', ')})`
      : `GLB ${payload.model}: tidak ada clip fire/shoot/aim (${animNames.length} clip, ${boneNames.length} bone) — aim prosedural aktif`,
    error: false,
  });
  return payload;
}

const bulletRaycaster = new THREE.Raycaster();

function spawnBulletTracer() {
  if (!scene || !state.weaponVisible || state.weaponType === 'none' || state.weaponType === 'melee') return;
  const proceduralActiveMesh = weaponMeshes.get(state.weaponType) || null;
  const activeFlash = (activeGlbWeaponFlash && activeGlbWeaponGroup && activeGlbWeaponGroup.visible)
    ? activeGlbWeaponFlash
    : weaponMuzzleFlashes.find((f) => proceduralActiveMesh && f.parent === proceduralActiveMesh && proceduralActiveMesh.visible) ||
      weaponMuzzleFlashes.find((f) => f.parent && f.parent.visible);
  const startPos = new THREE.Vector3();
  if (activeFlash) {
    activeFlash.updateWorldMatrix(true, false);
    activeFlash.getWorldPosition(startPos);
  } else {
    startPos.set(
      state.player.x + Math.sin(state.player.yaw) * 0.65,
      state.player.y + 1.32,
      state.player.z + Math.cos(state.player.yaw) * 0.65
    );
  }

  const cfg = getWeaponAnimConfig(state.weaponType);
  const fwdX = Math.sin(state.player.yaw);
  const fwdZ = Math.cos(state.player.yaw);
  const range = cfg ? cfg.range : 11.0;
  const pelletCount = cfg ? cfg.pelletCount : 1;
  const baseSpread = cfg ? cfg.spread : 0.018;
  const rayTargets = monsterController ? [monsterController.root] : (monsterMesh ? [monsterMesh] : []);

  for (let i = 0; i < pelletCount; i++) {
    const spreadAngle = (Math.random() - 0.5) * 2 * baseSpread;
    const cosS = Math.cos(spreadAngle);
    const sinS = Math.sin(spreadAngle);
    const dirVec = new THREE.Vector3(
      fwdX * cosS - fwdZ * sinS,
      (Math.random() - 0.5) * (state.weaponType === 'shotgun' ? 0.055 : 0.008),
      fwdX * sinS + fwdZ * cosS
    ).normalize();

    let endPos = new THREE.Vector3().copy(startPos).addScaledVector(dirVec, range);
    if (rayTargets.length > 0) {
      bulletRaycaster.set(startPos, dirVec);
      bulletRaycaster.near = 0.05;
      bulletRaycaster.far = range;
      const hits = bulletRaycaster.intersectObjects(rayTargets, true);
      if (hits.length > 0 && hits[0].point) {
        endPos.copy(hits[0].point);
        if (monsterController) {
          monsterController.flashHit(0.22);
        }
        state.monster.hitFlash = Math.max(state.monster.hitFlash, 0.22);
      }
    }

    const delta = new THREE.Vector3().subVectors(endPos, startPos);
    const length = Math.max(0.2, delta.length());
    const geo = new THREE.BoxGeometry(0.022, 0.022, length);
    const mat = new THREE.MeshBasicMaterial({
      color: state.weaponType === 'shotgun' ? 0xffc166 : 0xffe8a3,
      transparent: true,
      opacity: 0.92,
      depthWrite: false,
    });
    const beam = new THREE.Mesh(geo, mat);
    beam.position.copy(startPos).addScaledVector(delta, 0.5);
    beam.lookAt(endPos);
    scene.add(beam);
    activeTracers.push({ mesh: beam, life: 0.085, maxLife: 0.085 });
  }
}

function triggerMuzzleFlashAndRecoil() {
  if (!state.weaponVisible || state.weaponType === 'none' || state.weaponType === 'melee') return;
  const cfg = getWeaponAnimConfig(state.weaponType);
  state.muzzleFlashTimer = 0.095;
  const power = cfg ? cfg.recoilPower : 0.52;
  state.recoilAmount = power;
  state.recoilPosZ = -power * 0.068;
  state.recoilPitchX = -power * 0.18;
  state.cameraShake = Math.max(state.cameraShake, power * 0.85);
  state.aimHoldTimer = 1.25;
  for (const flash of weaponMuzzleFlashes) {
    const parentActive = flash.parent && flash.parent.visible;
    flash.visible = !!parentActive;
    if (parentActive) {
      flash.rotation.z = Math.random() * Math.PI * 2;
      flash.scale.setScalar(state.weaponType === 'shotgun' ? 1.28 : (state.weaponType === 'rifle' ? 1.05 : 0.85));
    }
  }
  spawnBulletTracer();
}

function notifyAmmoState() {
  const key = state.weaponType === 'none' ? 'rifle' : state.weaponType;
  const slot = state.ammo[key] || state.ammo.rifle;
  notifyHost('AMMO_STATE', {
    weaponType: state.weaponType,
    current: slot.current,
    max: slot.max,
    reserve: slot.reserve,
    reloading: state.player.reloadTimer > 0,
  });
}

function getAmmoState() {
  const key = state.weaponType === 'none' ? 'rifle' : state.weaponType;
  const slot = state.ammo[key] || state.ammo.rifle;
  return {
    weaponType: state.weaponType,
    current: slot.current,
    max: slot.max,
    reserve: slot.reserve,
    reloading: state.player.reloadTimer > 0,
  };
}

function completeReload() {
  const key = state.weaponType === 'none' ? 'rifle' : state.weaponType;
  const slot = state.ammo[key];
  if (!slot) return;
  const needed = Math.max(0, slot.max - slot.current);
  if (needed > 0) {
    if (slot.reserve <= 0) {
      slot.reserve = slot.max * 2;
    }
    const taken = Math.min(needed, slot.reserve);
    slot.current += taken;
    slot.reserve -= taken;
  } else {
    slot.current = slot.max;
  }
  if (activeWeaponNodes && activeWeaponNodes.magazine && activeWeaponNodes.magazineBasePos) {
    activeWeaponNodes.magazine.position.copy(activeWeaponNodes.magazineBasePos);
  }
  notifyAmmoState();
  notifyHost('RELOAD_COMPLETE', getAmmoState());
}

function triggerReloadSequence() {
  if (state.player.isDead) return null;
  if (!state.weaponVisible || state.weaponType === 'none') return null;
  if (state.player.reloadTimer > 0) return state.activeAnimName;

  const key = state.weaponType;
  const slot = state.ammo[key] || state.ammo.rifle;
  const reloadClipEntry = heroActionList.find((a) => a.name === 'rifle_reload');
  const reloadDur = reloadClipEntry && reloadClipEntry.duration > 0.3
    ? Math.min(2.2, reloadClipEntry.duration)
    : (slot ? slot.reloadSec : 1.5);

  state.player.reloadTimer = reloadDur;
  state.player.fireTimer = 0;
  state.aimHoldTimer = 0;
  notifyAmmoState();

  const reloadKey = findAnimKeyByKeywords(['rifle_reload', 'reload']);
  if (reloadKey) {
    return playHeroAnimation(reloadKey, 0.15, true, 1.0);
  }
  return state.activeAnimName;
}

function triggerGrenadeSequence() {
  if (state.player.isDead) return null;
  if (state.player.grenadeTimer > 0 || state.player.grenadeCooldown > 0) return null;

  const gClipEntry = heroActionList.find((a) => a.name === 'grenade_throw');
  const clipDur = gClipEntry && gClipEntry.duration > 0.35
    ? Math.min(1.6, gClipEntry.duration)
    : 1.1;

  state.player.grenadeTimer = clipDur;
  state.player.grenadeSpawnDelay = clipDur * 0.44;
  state.player.grenadePending = true;
  state.player.grenadeCooldown = 3.2;

  const grenadeKey = findAnimKeyByKeywords(['grenade_throw', 'grenade', 'skill_03', 'attack']);
  if (grenadeKey) {
    playHeroAnimation(grenadeKey, 0.12, true, 1.1);
  }
  return grenadeKey || 'PROCEDURAL_GRENADE';
}

function resetHeroPoseState({ resetBones = false } = {}) {
  if (heroMotionGroup) {
    heroMotionGroup.position.set(0, 0, 0);
    heroMotionGroup.rotation.set(0, 0, 0);
    heroMotionGroup.scale.set(1, 1, 1);
  }
  if (heroRoot) {
    heroRoot.position.y = heroBindFootOffsetY;
    heroRoot.rotation.set(0, 0, 0);
  }
  if (resetBones && heroBindRig && Array.isArray(heroBindRig.orderedBones) && heroBindRig.bindLocalQuatByName) {
    for (const bone of heroBindRig.orderedBones) {
      const bindQ = heroBindRig.bindLocalQuatByName.get(bone.name);
      if (bindQ) {
        bone.quaternion.copy(bindQ);
      }
    }
    if (heroBindRig.hipBoneName && heroBindRig.hipBindLocalPos) {
      const hip = heroRoot ? heroRoot.getObjectByName(heroBindRig.hipBoneName) : null;
      if (hip) {
        hip.position.copy(heroBindRig.hipBindLocalPos);
      }
    }
  }
}

function setPlayerPosture(nextPosture) {
  const norm = String(nextPosture || 'STAND').toUpperCase();
  const resolved = norm === 'PRONE' ? 'PRONE' : (norm === 'CROUCH' ? 'CROUCH' : 'STAND');
  if (state.player.isDead && resolved !== 'STAND') {
    return state.player.posture;
  }
  if (state.player.posture !== resolved) {
    state.player.posture = resolved;
    state.requestedStance = resolved;
    const groundY = mysticForestEnv ? mysticForestEnv.getGroundY(state.player.x, state.player.z) : 0;
    if (Math.abs(state.player.vy) <= 0.01 && state.player.y <= groundY + 0.15) {
      state.player.y = groundY;
    }
    resetHeroPoseState({ resetBones: true });
    notifyHost('POSTURE_CHANGED', {
      posture: resolved,
      stance: resolved,
      requestedStance: resolved,
      appliedClipName: state.appliedClipName,
      poseFallbackUsed: state.poseFallbackUsed,
    });
  }
  return state.player.posture;
}

function togglePronePosture() {
  return setPlayerPosture(state.player.posture === 'PRONE' ? 'STAND' : 'PRONE');
}

function toggleCrouchPosture() {
  return setPlayerPosture(state.player.posture === 'CROUCH' ? 'STAND' : 'CROUCH');
}

function triggerHitReactSequence(damage = 10) {
  if (state.player.isDead) return null;
  state.player.hitReactTimer = 0.48;
  state.cameraShake = Math.max(state.cameraShake, 0.45);
  const hitKey = findAnimKeyByKeywords(['hit_react', 'gut_punch', 'unsteady_walk', 'unsteady']);
  if (hitKey) {
    playHeroAnimation(hitKey, 0.10, true, 1.05);
  }
  notifyHost('PLAYER_HIT_REACT', { damage });
  return hitKey || 'PROCEDURAL_HIT_REACT';
}

function triggerMeleeSequence(style = 'auto') {
  if (state.player.isDead || state.player.reloadTimer > 0) return null;
  const pickDagger = style === 'dagger' || (style !== 'sword' && (state.player.meleeComboIdx % 2 === 1));
  state.player.meleeComboIdx = (state.player.meleeComboIdx + 1) % 2;

  const preferredKeywords = pickDagger
    ? ['melee_dagger_combo', 'melee_sword_slash', 'attack', 'boxing_practice']
    : ['melee_sword_slash', 'melee_dagger_combo', 'attack', 'boxing_practice'];
  const meleeKey = findAnimKeyByKeywords(preferredKeywords);
  const clipEntry = meleeKey ? heroActionList.find((a) => a.name === meleeKey) : null;
  state.player.meleeTimer = clipEntry && clipEntry.duration > 0.25 ? Math.min(1.0, clipEntry.duration * 0.85) : 0.65;
  state.player.attackTimer = state.player.meleeTimer;

  if (meleeKey) {
    playHeroAnimation(meleeKey, 0.12, true, 1.25);
  }

  const mPos = monsterController ? monsterController.state : state.monster;
  const d = Math.hypot(state.player.x - mPos.x, state.player.z - mPos.z);
  if (d < 3.6) {
    if (monsterController) monsterController.flashHit(0.28);
    state.monster.hitFlash = 0.28;
    notifyHost('HIT_MONSTER', { distance: d, weaponType: 'melee', style: pickDagger ? 'dagger' : 'sword' });
  } else {
    notifyHost('ATTACK_SWING', { x: state.player.x, z: state.player.z, weaponType: 'melee' });
  }
  return meleeKey || 'PROCEDURAL_MELEE';
}

function triggerAriseSequence(durationOverride = null) {
  state.player.isDead = false;
  state.player.posture = 'STAND';
  state.player.hitReactTimer = 0;
  resetHeroPoseState({ resetBones: true });
  notifyHost('POSTURE_CHANGED', { posture: 'STAND' });
  const ariseKey = findAnimKeyByKeywords(['arise', 'stand_up', 'spawn']);
  if (ariseKey) {
    const clipEntry = heroActionList.find((a) => a.name === ariseKey);
    const clipDur = durationOverride || (clipEntry && clipEntry.duration ? clipEntry.duration : 1.83);
    state.player.ariseTimer = clipDur;
    playHeroAnimation(ariseKey, 0.15, true, 1.0);
    return ariseKey;
  }
  return null;
}

function triggerDeadSequence() {
  state.player.isDead = true;
  if (state.player.posture !== 'STAND') {
    state.player.posture = 'STAND';
    notifyHost('POSTURE_CHANGED', { posture: 'STAND', stance: 'STAND' });
  }
  state.player.attackTimer = 0;
  state.player.fireTimer = 0;
  state.player.reloadTimer = 0;
  state.player.grenadeTimer = 0;
  state.player.grenadePending = false;
  state.player.hitReactTimer = 0;
  state.player.meleeTimer = 0;
  state.player.skillTimer = 0;
  state.player.emoteTimer = 0;
  state.player.defendTimer = 0;
  state.player.ariseTimer = 0;
  state.recoilAmount = 0;
  state.recoilPosZ = 0;
  state.recoilPitchX = 0;
  state.muzzleFlashTimer = 0;
  state.aimHoldTimer = 0;
  state.aimBlendWeight = 0;
  for (const flash of weaponMuzzleFlashes) flash.visible = false;
  const deadKey = findAnimKeyByKeywords(['death_kneel_right', 'kneeling_death', 'dead', 'death', 'die', 'ko']);
  if (deadKey) {
    playHeroAnimation(deadKey, 0.15, true, 1.0);
  }
  return deadKey;
}

function triggerEmoteSequence(durationSec = 2.6) {
  if (state.player.isDead) return null;
  state.player.emoteTimer = Math.max(0.8, Number(durationSec) || 2.6);
  const emoteKey = findAnimKeyByKeywords(['boxing_practice', 'boxing', 'emote', 'clap', 'brag']);
  if (emoteKey) {
    playHeroAnimation(emoteKey, 0.18, false, 1.0);
  }
  return emoteKey;
}

function triggerSabotageState(durationSec = 6.0) {
  if (state.player.isDead) return null;
  state.player.sabotageTimer = Math.max(state.player.sabotageTimer, Number(durationSec) || 6.0);
  const unsteadyKey = findAnimKeyByKeywords(['unsteady_walk', 'unsteady', 'injured', 'limp']);
  if (unsteadyKey) {
    playHeroAnimation(unsteadyKey, 0.20, false, 1.0);
  }
  return unsteadyKey;
}

function triggerWinnerCelebration(durationSec = 6.0) {
  state.celebrationActive = true;
  state.celebrationTimer = Math.max(2.0, Number(durationSec) || 6.0);
  if (spectatorAction) {
    spectatorAction.setEffectiveTimeScale(1.15);
    spectatorAction.play();
  }
  return {
    spectatorReady: state.spectatorReady,
    clip: state.spectatorClip,
    duration: state.celebrationTimer,
  };
}

function handleGameEvent(eventName, payload) {
  const evt = String(eventName || '').trim().toUpperCase();
  if (evt === 'UNARMED' || evt === 'SAFE_ZONE' || evt === 'HIDE_WEAPON') {
    return hideWeapon();
  }
  if (evt === 'BOSS_SPAWN' || evt === 'WORLD_BOSS' || evt === 'DRAGON_EVENT') {
    return setWeapon(state.weaponType === 'none' || state.weaponType === 'pistol' ? 'rifle' : state.weaponType);
  }
  if (evt === 'COMBAT_ENGAGE' || evt === 'EQUIP_DEFAULT' || evt === 'SHOW_WEAPON') {
    return showWeapon(payload && payload.weaponType ? payload.weaponType : 'pistol');
  }
  if (evt === 'SWITCH_WEAPON' && payload && payload.weaponType) {
    return setWeapon(payload.weaponType);
  }
  if (evt === 'RELOAD' || evt === 'RELOAD_WEAPON') {
    return { animation: triggerReloadSequence(), ammo: getAmmoState() };
  }
  if (evt === 'GRENADE' || evt === 'THROW_GRENADE') {
    return { animation: triggerGrenadeSequence() };
  }
  if (evt === 'PRONE' || evt === 'TIARAP') {
    return { posture: togglePronePosture() };
  }
  if (evt === 'CROUCH' || evt === 'KNEEL_AIM') {
    return { posture: toggleCrouchPosture() };
  }
  if (evt === 'MELEE' || evt === 'MELEE_SLASH') {
    return { animation: triggerMeleeSequence(payload && payload.style ? payload.style : 'auto') };
  }
  if (evt === 'PLAYER_HIT' || evt === 'HIT_REACT') {
    return { animation: triggerHitReactSequence(payload && payload.damage ? payload.damage : 10) };
  }
  if (evt === 'SABOTAGE' || evt === 'LOW_HP' || evt === 'INJURED') {
    return { animation: triggerSabotageState(payload && payload.duration ? payload.duration : 6.0) };
  }
  if (evt === 'EMOTE' || evt === 'BOXING' || evt === 'BOXING_PRACTICE') {
    return { animation: triggerEmoteSequence(payload && payload.duration ? payload.duration : 2.6) };
  }
  if (evt === 'SPECIAL_SKILL' || evt === 'GIFT_ATTACK') {
    window.DenzArena.triggerSkill();
    return { animation: state.activeAnimName };
  }
  if (evt === 'WINNER_CELEBRATION' || evt === 'VICTORY' || evt === 'SPECTATOR_CHEER') {
    return triggerWinnerCelebration(payload && payload.duration ? payload.duration : 6.0);
  }
  if (evt === 'PLAYER_DEAD' || evt === 'DEAD' || evt === 'KO') {
    return { animation: triggerDeadSequence() };
  }
  if (evt === 'ARISE' || evt === 'RESPAWN' || evt === 'REVIVE') {
    return { animation: triggerAriseSequence() };
  }
  return getWeaponInfo();
}

function playHeroAnimation(nameOrIndex, fadeSec = 0.2, loopOnce = false, timeScale = 1.0) {
  if (!heroMixer || !heroActions.size) return null;

  let clipKey = null;
  if (typeof nameOrIndex === 'number' && Number.isInteger(nameOrIndex)) {
    const entry = heroActionList[nameOrIndex];
    if (entry) clipKey = entry.name;
  } else {
    clipKey = Array.from(heroActions.keys()).find(
      (k) => k.toLowerCase() === String(nameOrIndex).toLowerCase()
    );
  }

  const targetScale = Math.max(0.1, Number(timeScale) || 1.0);
  if (!clipKey) return state.activeAnimName;

  if (
    state.weaponVisible &&
    state.weaponType !== 'none' &&
    state.player.fireTimer > 0 &&
    state.player.meleeTimer <= 0 &&
    MELEE_CLIP_PATTERN.test(clipKey)
  ) {
    if (!state.firearmGuardLoggedFor.has(`${state.weaponType}:${clipKey}`)) {
      state.firearmGuardLoggedFor.add(`${state.weaponType}:${clipKey}`);
      console.log(`[DenzThreePOC][FirearmGuard] Blocked melee clip "${clipKey}" during active firearm "${state.weaponType}" fire.`);
    }
    return state.activeAnimName;
  }

  const nextAction = heroActions.get(clipKey);
  if (!nextAction) return null;

  // Looping locomotion/idle clips stay continuous; one-shot clips (fire/reload/hit/grenade/melee) restart cleanly.
  if (!loopOnce && state.activeAnimName === clipKey && activeHeroAction === nextAction) {
    nextAction.setEffectiveTimeScale(targetScale);
    return state.activeAnimName;
  }

  const smoothFade = Math.max(0.08, Math.min(0.25, Number(fadeSec) || 0.2));
  const resolvePoseStanceGroup = (name) => {
    const lower = String(name || '').toLowerCase();
    if (/prone|crawl/.test(lower)) return 'PRONE';
    if (/kneel_aim|aim_walk|crouch/.test(lower)) return 'CROUCH';
    if (/death|dead|ko/.test(lower)) return 'DEATH';
    if (/hit_react|gut_punch/.test(lower)) return 'HIT';
    return 'OTHER';
  };
  const nextGroup = resolvePoseStanceGroup(clipKey);
  const clipLower = String(clipKey || '').toLowerCase();
  const isEmbeddedStandingClip = /^(idle|walking|running|attack|boxing_practice|unsteady_walk|arise)$/.test(clipLower);

  // Hard guard: prevent embedded standing clips (Idle/Walking/Running/Attack) from overwriting active PRONE/CROUCH/HIT_REACT/DEATH
  if (state.player.isDead && nextGroup !== 'DEATH') {
    return state.activeAnimName;
  }
  if (!state.player.isDead && state.player.hitReactTimer > 0 && isEmbeddedStandingClip && nextGroup !== 'HIT') {
    return state.activeAnimName;
  }
  if (!state.player.isDead && state.player.posture === 'PRONE' && state.player.grenadeTimer <= 0 && state.player.hitReactTimer <= 0 && isEmbeddedStandingClip) {
    return state.activeAnimName;
  }
  if (!state.player.isDead && state.player.posture === 'CROUCH' && state.player.grenadeTimer <= 0 && state.player.hitReactTimer <= 0 && isEmbeddedStandingClip) {
    return state.activeAnimName;
  }

  const prevGroup = resolvePoseStanceGroup(state.activeAnimName);
  const enteringNewClip = activeHeroAction && activeHeroAction !== nextAction;
  const switchingOutOfSpecialStance =
    (prevGroup !== 'OTHER' && prevGroup !== nextGroup) ||
    (nextGroup !== 'OTHER' && prevGroup !== nextGroup);
  if (enteringNewClip) {
    resetHeroPoseState({ resetBones: switchingOutOfSpecialStance });
  }
  nextAction.reset();
  nextAction.enabled = true;
  nextAction.paused = false;
  nextAction.setEffectiveWeight(1);
  nextAction.setEffectiveTimeScale(targetScale);

  if (loopOnce) {
    nextAction.setLoop(THREE.LoopOnce, 1);
    nextAction.clampWhenFinished = true;
  } else {
    nextAction.setLoop(THREE.LoopRepeat, Infinity);
    nextAction.clampWhenFinished = false;
  }

  nextAction.play();
  if (activeHeroAction && activeHeroAction !== nextAction) {
    if (switchingOutOfSpecialStance) {
      // Hard cut when switching into/out of PRONE/CROUCH/HIT_REACT/DEATH so embedded clips never ghost-blend
      activeHeroAction.setEffectiveWeight(0);
      activeHeroAction.stop();
      nextAction.fadeIn(Math.min(0.10, smoothFade));
    } else {
      activeHeroAction.crossFadeTo(nextAction, smoothFade, false);
    }
  } else {
    nextAction.fadeIn(smoothFade);
  }

  activeHeroAction = nextAction;
  state.activeAnimName = clipKey;
  state.appliedClipName = clipKey;
  state.activeAnimIndex = heroActionList.findIndex((a) => a.name === clipKey);
  return clipKey;
}

function resolveDefaultIdleAnimationName() {
  if (heroActions.has('Idle')) return 'Idle';
  if (heroActions.has('Brag_n_Claps_Clean')) return 'Brag_n_Claps_Clean';
  if (heroActionList.length > 0) return heroActionList[0].name;
  const firstKey = heroActions.keys().next();
  return firstKey && !firstKey.done ? firstKey.value : null;
}

function findAnimKeyByKeywords(keywords) {
  const keys = Array.from(heroActions.keys());
  for (const kw of keywords) {
    const exact = keys.find((k) => k.toLowerCase() === kw);
    if (exact) return exact;
    const partial = keys.find((k) => k.toLowerCase().includes(kw));
    if (partial) return partial;
  }
  return null;
}

function registerHeroAnimationClips(clips, sourceLabel) {
  if (!heroMixer || !Array.isArray(clips) || clips.length === 0) return 0;
  let added = 0;
  for (let i = 0; i < clips.length; i++) {
    const clip = clips[i];
    if (!clip) continue;
    const clipName = clip.name && clip.name.trim() ? clip.name.trim() : `Anim_${heroActionList.length}`;
    const action = heroMixer.clipAction(clip);
    heroActions.set(clipName, action);

    const existingListIdx = heroActionList.findIndex((a) => a.name === clipName);
    if (existingListIdx >= 0) {
      heroActionList[existingListIdx] = { name: clipName, action, duration: clip.duration };
    } else {
      heroActionList.push({ name: clipName, action, duration: clip.duration });
    }

    const existingIdx = state.heroAnimations.findIndex((a) => a.name === clipName);
    const summary = {
      index: heroActionList.findIndex((a) => a.name === clipName),
      name: clipName,
      duration: Number(clip.duration.toFixed(2)),
      tracks: Array.isArray(clip.tracks) ? clip.tracks.length : 0,
      source: sourceLabel,
    };
    if (existingIdx >= 0) {
      state.heroAnimations[existingIdx] = summary;
    } else {
      state.heroAnimations.push(summary);
    }
    added++;
    console.log(`[DenzThreePOC][Clip #${summary.index}] "${clipName}" | ${summary.duration}s | ${summary.tracks} tracks`);
  }
  return added;
}

function applyQuality(q) {
  state.quality = (q === 'LOW' || q === 'HIGH') ? q : 'MEDIUM';
  if (!renderer) return;
  const dpr = state.quality === 'LOW' ? 0.65 : (state.quality === 'HIGH' ? Math.min(window.devicePixelRatio || 1, 1.5) : 0.95);
  renderer.setPixelRatio(dpr);
  renderer.shadowMap.enabled = state.quality !== 'LOW';
  if (mysticForestEnv) {
    mysticForestEnv.applyQuality(state.quality);
  }
}

function resizeRenderer() {
  if (!renderer || !camera || !rootEl) return;
  const w = Math.max(16, rootEl.clientWidth || window.innerWidth || 640);
  const h = Math.max(16, rootEl.clientHeight || window.innerHeight || 360);
  camera.aspect = w / h;
  camera.updateProjectionMatrix();
  renderer.setSize(w, h, false);
}

async function fetchFirstAvailableBuffer(urls, label) {
  for (const url of urls) {
    try {
      const res = await fetch(url, { cache: 'no-cache' });
      if (res && res.ok) {
        const buffer = await res.arrayBuffer();
        if (buffer && buffer.byteLength > 12) {
          return { url, buffer };
        }
      }
    } catch (e) {
      console.warn(`[DenzThreePOC] Gagal probe URL ${label}:`, url, e);
    }
  }
  return null;
}

async function fetchFirstAvailableHeroGlb() {
  const primary = await fetchFirstAvailableBuffer(HERO_PRIMARY_CANDIDATES, 'soldier_sf');
  if (primary) {
    return { ...primary, modelLabel: 'soldier_sf', role: 'PRIMARY_SOLDIER_SF' };
  }
  console.warn('[DenzThreePOC] soldier_sf.glb tidak ditemukan/gagal dimuat; fallback ke hero_male.glb');
  const fallback = await fetchFirstAvailableBuffer(HERO_FALLBACK_CANDIDATES, 'hero_male_fallback');
  if (fallback) {
    return { ...fallback, modelLabel: 'hero_male', role: 'FALLBACK_HERO_MALE' };
  }
  return null;
}

let activeHeroModelFile = '';
let pendingHeroModelFile = '';
let heroSwapRequestId = 0;

function extractModelFileName(url) {
  const clean = String(url || '').split('?')[0].split('#')[0];
  const idx = clean.lastIndexOf('/');
  return (idx >= 0 ? clean.slice(idx + 1) : clean).toLowerCase();
}

function sanitizeHeroGlbFileName(rawName) {
  const trimmed = String(rawName || '').trim();
  if (!trimmed) return '';
  const base = trimmed.split('/').pop().split('\\').pop().trim();
  if (!/^[\w.-]+\.glb$/i.test(base)) return '';
  return base;
}

function mountLoadedHeroGlb(gltf, sourceUrl, byteLength, loadMs, modelLabel = 'soldier_sf', modelRole = 'PRIMARY_SOLDIER_SF') {
  weaponLoadToken++;
  clearActiveGlbWeapon();
  if (heroMixer) {
    try { heroMixer.stopAllAction(); } catch (e) {}
    try { heroMixer.uncacheRoot(heroRoot); } catch (e) {}
    heroMixer = null;
  }
  weaponMeshes.clear();
  weaponMuzzleFlashes.length = 0;
  weaponPivot = null;
  weaponSocketRight = null;
  if (heroMotionGroup) {
    disposeObject3D(heroMotionGroup);
    heroMotionGroup = null;
  }
  heroMotionGroup = new THREE.Group();
  heroMotionGroup.name = 'HeroMotionGroup';
  playerGroup.add(heroMotionGroup);

  heroRoot = gltf.scene;
  heroRoot.name = modelLabel === 'soldier_sf' ? 'SoldierSFAvatarRoot' : 'HeroMaleAvaturnRoot';
  activeHeroModelFile = extractModelFileName(sourceUrl) || `${modelLabel}.glb`.toLowerCase();
  if (pendingHeroModelFile && activeHeroModelFile === pendingHeroModelFile.toLowerCase()) {
    pendingHeroModelFile = '';
  }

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
        if (mat.emissiveMap) texFlags.push('emissive');
        if (mat.envMapIntensity !== undefined) mat.envMapIntensity = 0.9;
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
  heroBindFootOffsetY = heroRoot.position.y;
  heroRoot.rotation.set(0, 0, 0);
  heroRoot.updateMatrixWorld(true);

  heroMotionGroup.position.set(0, 0, 0);
  heroMotionGroup.rotation.set(0, 0, 0);
  heroMotionGroup.add(heroRoot);

  const bones = collectHeroBones(heroRoot);
  state.heroHasRig = bones.length > 0;
  state.heroBones = bones.map((b, idx) => ({
    index: idx,
    name: b.name,
    parent: b.parent ? b.parent.name : null,
  }));
  console.log('[DenzThreePOC][HeroMeshes]', JSON.stringify(meshSummaries));
  console.log(
    '[DenzThreePOC][HeroBounds]',
    `model=${modelLabel}, rawH=${rawSize.y.toFixed(3)}m -> scaled=${scaledSize.x.toFixed(3)}x${scaledSize.y.toFixed(3)}x${scaledSize.z.toFixed(3)}m, minY=${(scaledBox.min.y + heroRoot.position.y).toFixed(4)}`
  );
  console.log(`[DenzThreePOC][HeroBones] Total=${bones.length}${bones.length ? ': ' + bones.map((b) => b.name).join(', ') : ' (STATIC MESH - NO SKELETON)'}`);

  heroBindRig = captureTargetBindRig(heroRoot, bones);
  heroMixer = new THREE.AnimationMixer(heroRoot);
  heroMixer.addEventListener('finished', (event) => {
    const finishedName = event?.action?.getClip?.()?.name || '';
    if (finishedName.toLowerCase() === 'arise') {
      state.player.ariseTimer = 0;
      if (!state.player.isDead) {
        const idleKey = findAnimKeyByKeywords(['idle']) || resolveDefaultIdleAnimationName();
        if (idleKey) playHeroAnimation(idleKey, 0.2, false, 1.0);
      }
    }
  });
  heroActions.clear();
  heroActionList.length = 0;
  state.heroAnimations = [];
  state.loadedExternalClips = {};
  state.failedExternalClips = {};
  state.activeAnimName = null;
  state.activeAnimIndex = -1;
  activeHeroAction = null;
  state.proceduralMotionActive = false;

  if (Array.isArray(gltf.animations) && gltf.animations.length > 0) {
    registerHeroAnimationClips(gltf.animations, sourceUrl);
    const spawnClip = triggerAriseSequence();
    if (!spawnClip) {
      const defaultName = findAnimKeyByKeywords(['idle', 'stand', 'breath']) || resolveDefaultIdleAnimationName();
      if (defaultName) playHeroAnimation(defaultName, 0.2, false, 1.0);
    }
    console.log('[DenzThreePOC][HeroAnimations]', JSON.stringify(state.heroAnimations));
  } else if (bones.length === 0) {
    state.proceduralMotionActive = true;
    state.activeAnimName = 'ProceduralLocomotion';
    console.log('[DenzThreePOC][HeroAnimations] 0 embedded clips & 0 bones (static mesh); procedural idle/walk/attack/jump enabled.');
  } else {
    console.log(`[DenzThreePOC][HeroAnimations] 0 embedded clips in ${modelLabel}.glb; loading external clip(s)...`);
  }

  const rightHandBone = bones.length > 0 ? findRightHandBone(heroRoot, bones) : null;
  heroRightHandBone = rightHandBone;
  heroRightShoulderBone = bones.length > 0 ? findArmBone(bones, ['mixamorig:RightShoulder', 'RightShoulder']) : null;
  heroRightArmBone = bones.length > 0 ? findArmBone(bones, ['mixamorig:RightArm', 'RightArm', 'RightUpperArm']) : null;
  heroRightForeArmBone = bones.length > 0 ? findArmBone(bones, ['mixamorig:RightForeArm', 'RightForeArm', 'RightLowerArm']) : null;
  heroHeadBone = bones.length > 0 ? findArmBone(bones, ['mixamorig:Head', 'Head', 'head']) : null;
  heroHipsBone = bones.length > 0 ? findArmBone(bones, ['mixamorig:Hips', 'Hips', 'pelvis']) : null;
  logActiveGlbDiagnosticsOnce(modelLabel, bones, state.heroAnimations);
  weaponSocketRight = new THREE.Group();
  weaponSocketRight.name = 'weaponSocketRight';
  const invScale = heroRoot.scale.x > 0.0001 ? (1.0 / heroRoot.scale.x) : 1.0;
  if (rightHandBone) {
    weaponSocketRight.scale.setScalar(invScale);
    rightHandBone.add(weaponSocketRight);
    state.rightHandBoneName = rightHandBone.name;
    state.rightHandBoneFormat = resolveRightHandFormat(rightHandBone.name);
    state.socketMode = 'BONE_RIGHT_HAND';
    state.socketReady = true;
    console.log(`[DenzThreePOC][WeaponSocket] Attached "weaponSocketRight" -> bone "${rightHandBone.name}" (${state.rightHandBoneFormat})`);
  } else {
    heroMotionGroup.add(weaponSocketRight);
    state.rightHandBoneName = 'RightHand_StaticAnchor';
    state.rightHandBoneFormat = 'STATIC';
    state.socketMode = 'STATIC_ANCHOR';
    state.socketReady = true;
  }
  buildFirearmRack(weaponSocketRight);
  if (state.activeWeaponId && state.weaponsCatalogLoaded) {
    setWeapon(state.activeWeaponId, { persist: false });
  } else {
    setWeapon(state.weaponType, { persist: false });
  }

  state.heroStatus = 'HERO_GLB_READY';
  state.heroModelLabel = modelLabel;
  state.heroRole = modelRole;
  state.heroUrl = sourceUrl;
  state.heroBytes = byteLength;
  state.heroLoadMs = Math.round(loadMs);
  state.heroTriangles = totalTriangles;
  state.heroMeshes = meshSummaries;

  notifyHost('DIAG', {
    message: `${modelLabel}.glb dimuat (${(byteLength / (1024 * 1024)).toFixed(2)} MB, ${totalTriangles} tris, ${bones.length} bones, ${state.heroAnimations.length} animasi)`,
    error: false,
  });
}

try {
  scene = new THREE.Scene();
  scene.background = new THREE.Color(0x2a4f7c);
  scene.fog = new THREE.FogExp2(0x3b638f, 0.015);

  const initW = Math.max(16, rootEl.clientWidth || window.innerWidth || 640);
  const initH = Math.max(16, rootEl.clientHeight || window.innerHeight || 360);
  camera = new THREE.PerspectiveCamera(56, initW / initH, 0.15, 260);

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

  playerGroup = new THREE.Group();
  playerGroup.name = 'PlayerGroup';
  playerGroup.position.set(state.player.x, 0, state.player.z);
  scene.add(playerGroup);

  novaRing = new THREE.Mesh(
    new THREE.RingGeometry(0.65, 1.05, 32),
    new THREE.MeshBasicMaterial({ color: 0x22e8ff, side: THREE.DoubleSide, transparent: true, opacity: 0.78 })
  );
  novaRing.rotation.x = -Math.PI / 2;
  novaRing.position.set(state.player.x, 0.15, state.player.z);
  novaRing.visible = false;
  scene.add(novaRing);

  const loader = new GLTFLoader();
  weaponGlbLoader = loader;

  grenadeSystem = createGrenadeSystem(scene, {
    onExplode: (blast) => {
      state.cameraShake = Math.max(state.cameraShake, 0.95);
      const mState = monsterController ? monsterController.state : state.monster;
      const dist = Math.hypot(blast.x - mState.x, blast.z - mState.z);
      const hitMonster = dist <= blast.radius;
      const falloff = hitMonster ? Math.max(0.35, 1 - dist / blast.radius) : 0;
      const aoeDamage = hitMonster ? Math.round(blast.baseDamage * falloff) : 0;
      if (hitMonster && monsterController) {
        monsterController.flashHit(0.35);
      }
      if (hitMonster) {
        state.monster.hitFlash = 0.35;
      }
      notifyHost('GRENADE_EXPLODED', {
        x: blast.x,
        z: blast.z,
        radius: blast.radius,
        hitMonster,
        distance: dist,
        damage: aoeDamage,
      });
    },
  });

  monsterController = createMonsterController(scene, loader, MODELS_BASE_URL, {
    onRoar: (info) => {
      state.cameraShake = Math.max(state.cameraShake, 0.32);
      notifyHost('MONSTER_ROAR', info);
    },
    onClawHit: (hit) => {
      if (state.player.isDead) return;
      const blocked = state.player.defendTimer > 0;
      const actualDamage = blocked ? Math.max(2, Math.round((hit.damage || 12) * 0.25)) : (hit.damage || 12);
      if (!blocked) {
        triggerHitReactSequence(actualDamage);
      }
      notifyHost('MONSTER_ATTACK_PLAYER', {
        damage: actualDamage,
        blocked,
        distance: hit.distance,
      });
    },
    onStatus: (statusInfo) => {
      notifyHost('MONSTER_RIG_STATUS', statusInfo);
    },
  });
  monsterMesh = monsterController.root;
  monsterController.init();

  loadWeaponsCatalog();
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
      if (mysticForestEnv && mysticForestEnv.getStatus().loadedAssets.includes('rune_altar_01')) {
        gltfCrystalGroup.visible = false;
      }
      scene.add(gltfCrystalGroup);
      state.gltfStatus = 'GLB LOADER OK';
    },
    (err) => {
      state.gltfStatus = 'GLB ERROR';
      showError('GLTFLoader parse gagal: ' + (err && err.message ? err.message : String(err)));
    }
  );

  // Pasang susunan arena MYSTIC FOREST (non-blocking; otomatis fallback ke renderer lama bila gagal/timeout).
  try {
    mysticForestEnv = createMysticForestEnvironment({
      scene,
      loader,
      assetsBaseUrl: ASSETS_BASE_URL,
      groundMesh: ground,
      gridHelper: grid,
      fallbackCrystal: gltfCrystalGroup,
      lights: { hemi, sun, rimLight },
      initialQuality: state.quality,
      onStatus: (envStatus) => {
        if (envStatus && envStatus.loadedAssets && envStatus.loadedAssets.includes('rune_altar_01') && gltfCrystalGroup) {
          gltfCrystalGroup.visible = false;
        }
        notifyHost('MYSTIC_FOREST_STATUS', envStatus);
      },
    });
    mysticForestEnv.init().catch((envErr) => {
      console.warn('[DenzThreePOC][MysticForest] Fallback ke renderer lama:', envErr);
    });
  } catch (envInitErr) {
    console.warn('[DenzThreePOC][MysticForest] Inisialisasi gagal; renderer lama tetap aktif:', envInitErr);
    mysticForestEnv = null;
  }

  async function loadSinglePlayerActionClip(spec) {
    if (!heroMixer || !heroRoot || !state.heroHasRig || !spec) return false;
    if (state.loadedExternalClips[spec.key] || state.failedExternalClips[spec.key]) {
      return !!state.loadedExternalClips[spec.key];
    }
    const url = `${MODELS_BASE_URL}${spec.file}`;
    try {
      const res = await fetch(url, { cache: 'no-cache' });
      if (!res || !res.ok) {
        throw new Error(`HTTP ${res ? res.status : 'NET'}`);
      }
      const buffer = await res.arrayBuffer();
      if (!buffer || buffer.byteLength < 16) {
        throw new Error('Buffer GLB kosong');
      }
      return await new Promise((resolve) => {
        loader.parse(
          buffer.slice(0),
          '',
          (animGltf) => {
            try {
              const retargeted = heroBindRig
                ? retargetClipToTargetRig(animGltf, heroBindRig, spec.key, { stripRootXZ: true })
                : selectPrimaryActionClip(animGltf.animations);
              if (!retargeted) {
                throw new Error('Clip animasi tidak tersedia atau gagal retarget');
              }
              retargeted.name = spec.key;
              registerHeroAnimationClips([retargeted], url);
              state.loadedExternalClips[spec.key] = {
                file: spec.file,
                duration: Number(retargeted.duration.toFixed(2)),
                sourceClip: retargeted.userData?.sourceClipName || retargeted.name,
              };
              resolve(true);
            } catch (retargetErr) {
              console.warn(`[DenzThreePOC][ClipFallback] Retarget gagal untuk ${spec.file}:`, retargetErr);
              state.failedExternalClips[spec.key] = retargetErr.message || String(retargetErr);
              resolve(false);
            } finally {
              disposeObject3D(animGltf.scene);
            }
          },
          (parseErr) => {
            console.warn(`[DenzThreePOC][ClipFallback] GLTFLoader parse gagal untuk ${spec.file}:`, parseErr);
            state.failedExternalClips[spec.key] = parseErr?.message || String(parseErr);
            resolve(false);
          }
        );
      });
    } catch (err) {
      console.warn(`[DenzThreePOC][ClipFallback] Gagal memuat ${url}; fallback aman aktif:`, err);
      state.failedExternalClips[spec.key] = err?.message || String(err);
      return false;
    }
  }

  async function loadAllPlayerActionClipsBatched() {
    if (!heroMixer || !heroRoot || !state.heroHasRig) return;
    const sorted = PLAYER_ACTION_CLIP_FILES.slice().sort((a, b) => a.priority - b.priority);
    const batchSize = 3;
    for (let i = 0; i < sorted.length; i += batchSize) {
      const batch = sorted.slice(i, i + batchSize);
      await Promise.all(batch.map((spec) => loadSinglePlayerActionClip(spec)));
    }
    const loadedCount = Object.keys(state.loadedExternalClips).length;
    console.log(`[DenzThreePOC][ActionClips] Selesai memuat ${loadedCount}/${PLAYER_ACTION_CLIP_FILES.length} action clips dari models/*.glb`);
    notifyHost('DIAG', {
      message: `Action clips siap: ${loadedCount}/${PLAYER_ACTION_CLIP_FILES.length} klip dimuat`,
      error: false,
    });
    logActiveGlbDiagnosticsOnce(state.heroModelLabel || 'hero_glb', state.heroBones, state.heroAnimations);
  }

  async function loadExternalHeroAnimationClips() {
    if (!heroMixer || !heroRoot || !state.heroHasRig) return;
    for (const source of HERO_ANIM_CLIP_SOURCES) {
      const foundClipGlb = await fetchFirstAvailableBuffer(source.urls, source.preferredName);
      if (!foundClipGlb) {
        console.warn(`[DenzThreePOC][HeroAnimations] File animasi tidak ditemukan untuk ${source.preferredName}`);
        continue;
      }
      await new Promise((resolve) => {
        loader.parse(
          foundClipGlb.buffer,
          '',
          (animGltf) => {
            const count = registerHeroAnimationClips(animGltf.animations, foundClipGlb.url);
            if (count > 0) {
              const targetName = heroActions.has(source.preferredName)
                ? source.preferredName
                : (findAnimKeyByKeywords(['idle', 'stand', 'breath']) || resolveDefaultIdleAnimationName());
              if (targetName) {
                playHeroAnimation(targetName, 0.15, false);
              }
            }
            resolve();
          },
          (err) => {
            console.warn('[DenzThreePOC][HeroAnimations] Gagal parse animasi:', foundClipGlb.url, err);
            resolve();
          }
        );
      });
    }
    await loadConfiguredWeaponAnimationClips();
    await loadAllPlayerActionClipsBatched();
  }

  async function loadConfiguredWeaponAnimationClips() {
    if (!heroMixer || !heroRoot || !state.heroHasRig) return;
    for (const [weaponKey, cfg] of Object.entries(WEAPON_ANIM_CONFIG)) {
      if (!cfg || !cfg.clipUrl) continue;
      const matchingSpec = PLAYER_ACTION_CLIP_FILES.find((s) => `${MODELS_BASE_URL}${s.file}` === cfg.clipUrl);
      if (matchingSpec) {
        await loadSinglePlayerActionClip(matchingSpec);
        continue;
      }
      const foundClip = await fetchFirstAvailableBuffer([cfg.clipUrl], `weapon_anim_${weaponKey}`);
      if (!foundClip) {
        console.warn(`[DenzThreePOC][WeaponAnim] Clip eksternal belum ditemukan untuk ${weaponKey}: ${cfg.clipUrl}`);
        continue;
      }
      await new Promise((resolve) => {
        loader.parse(
          foundClip.buffer,
          '',
          (animGltf) => {
            const retargeted = heroBindRig
              ? retargetClipToTargetRig(animGltf, heroBindRig, cfg.clipName || `${weaponKey}_fire`)
              : selectPrimaryActionClip(animGltf.animations);
            const count = retargeted ? registerHeroAnimationClips([retargeted], foundClip.url) : 0;
            if (count > 0 && !cfg.clipName && retargeted?.name) {
              cfg.clipName = retargeted.name;
            }
            disposeObject3D(animGltf.scene);
            resolve();
          },
          (err) => {
            console.warn(`[DenzThreePOC][WeaponAnim] Gagal parse clip ${weaponKey}:`, err);
            resolve();
          }
        );
      });
    }
  }

  function parseHeroCandidate(candidate, startTs) {
    const swapToken = typeof candidate.swapToken === 'number' ? candidate.swapToken : heroSwapRequestId;
    loader.parse(
      candidate.buffer,
      '',
      (gltf) => {
        if (swapToken !== heroSwapRequestId) {
          if (gltf && gltf.scene) disposeObject3D(gltf.scene);
          return;
        }
        mountLoadedHeroGlb(
          gltf,
          candidate.url,
          candidate.buffer.byteLength,
          performance.now() - startTs,
          candidate.modelLabel,
          candidate.role
        );
        if (state.heroHasRig) {
          if (state.heroAnimations.length === 0) {
            loadExternalHeroAnimationClips();
          } else {
            loadConfiguredWeaponAnimationClips().then(() => loadAllPlayerActionClipsBatched());
          }
        }
      },
      async (err) => {
        if (swapToken !== heroSwapRequestId) return;
        console.warn(`[DenzThreePOC] Gagal parse ${candidate.modelLabel}.glb:`, err);
        if (candidate.role === 'PRIMARY_SOLDIER_SF' || candidate.role === 'USER_SELECTED_HERO') {
          const fallback = await fetchFirstAvailableBuffer(HERO_FALLBACK_CANDIDATES, 'hero_male_fallback');
          if (swapToken !== heroSwapRequestId) return;
          if (fallback) {
            parseHeroCandidate({ ...fallback, modelLabel: 'hero_male', role: 'FALLBACK_HERO_MALE', swapToken }, startTs);
            return;
          }
        }
        state.heroStatus = 'HERO_PARSE_ERROR';
        showError(`Gagal parse ${candidate.modelLabel}.glb: ` + (err && err.message ? err.message : String(err)));
      }
    );
  }

  async function loadSpectatorCelebrationAvatar() {
    if (!ENABLE_BACKGROUND_SPECTATOR) return;
    const celebSource = HERO_ANIM_CLIP_SOURCES[0];
    if (!celebSource) return;
    const found = await fetchFirstAvailableBuffer(celebSource.urls, 'avatar_brag_claps');
    if (!found) return;
    loader.parse(
      found.buffer,
      '',
      (gltf) => {
        if (!gltf || !gltf.scene) return;
        if (spectatorGroup) scene.remove(spectatorGroup);
        spectatorGroup = new THREE.Group();
        spectatorGroup.name = 'SpectatorCelebrationGroup';

        const model = gltf.scene;
        model.name = 'AvatarBragClapsSpectator';
        model.traverse((child) => {
          if (child.isMesh) {
            child.castShadow = true;
            child.receiveShadow = true;
            child.frustumCulled = false;
          }
        });
        model.updateMatrixWorld(true);
        const box = new THREE.Box3().setFromObject(model);
        const sz = new THREE.Vector3();
        box.getSize(sz);
        if (sz.y > 0.01) {
          model.scale.multiplyScalar(1.76 / sz.y);
        }
        model.updateMatrixWorld(true);
        const scaledBox = new THREE.Box3().setFromObject(model);
        model.position.y -= scaledBox.min.y;

        const specY = mysticForestEnv ? mysticForestEnv.getGroundY(-5.0, -4.6) : 0;
        spectatorGroup.add(model);
        spectatorGroup.position.set(-5.0, specY, -4.6);
        spectatorGroup.lookAt(0, specY, 0);
        spectatorGroup.rotation.x = 0;
        spectatorGroup.rotation.z = 0;
        scene.add(spectatorGroup);

        spectatorMixer = new THREE.AnimationMixer(model);
        const clips = Array.isArray(gltf.animations) ? gltf.animations : [];
        const clapClip = clips.find((c) => c.name === 'Brag_n_Claps_Clean') || clips[0] || null;
        if (clapClip) {
          spectatorAction = spectatorMixer.clipAction(clapClip);
          spectatorAction.setLoop(THREE.LoopRepeat, Infinity);
          spectatorAction.play();
          state.spectatorClip = clapClip.name;
        }
        state.spectatorReady = true;
        console.log(`[DenzThreePOC][Spectator] Loaded avatar_brag_claps.glb -> clip "${state.spectatorClip}"`);
      },
      (err) => {
        console.warn('[DenzThreePOC][Spectator] Gagal parse avatar_brag_claps.glb:', err);
      }
    );
  }

  (async () => {
    const startTs = performance.now();
    const found = await fetchFirstAvailableHeroGlb();
    if (!found) {
      state.heroStatus = 'MISSING_FILE';
      notifyHost('DIAG', {
        message: 'soldier_sf.glb & hero_male.glb belum ada di app/src/main/assets/models/',
        error: false,
      });
      return;
    }
    parseHeroCandidate(found, startTs);
    if (ENABLE_BACKGROUND_SPECTATOR) {
      loadSpectatorCelebrationAvatar();
    }
  })();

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

  const heldKeys = new Set();
  function syncKeyboardJoystick() {
    let kx = 0;
    let ky = 0;
    if (heldKeys.has('KeyA') || heldKeys.has('ArrowLeft')) kx -= 1;
    if (heldKeys.has('KeyD') || heldKeys.has('ArrowRight')) kx += 1;
    if (heldKeys.has('KeyW') || heldKeys.has('ArrowUp')) ky += 1;
    if (heldKeys.has('KeyS') || heldKeys.has('ArrowDown')) ky -= 1;
    state.joyX = kx;
    state.joyY = ky;
  }
  window.addEventListener('keydown', (e) => {
    const tag = e.target && e.target.tagName ? e.target.tagName.toLowerCase() : '';
    if (tag === 'input' || tag === 'textarea') return;
    if (['KeyW', 'KeyA', 'KeyS', 'KeyD', 'ArrowUp', 'ArrowDown', 'ArrowLeft', 'ArrowRight'].includes(e.code)) {
      heldKeys.add(e.code);
      syncKeyboardJoystick();
      return;
    }
    if (e.repeat) return;
    if (e.code === 'KeyR') window.DenzArena.triggerReload();
    else if (e.code === 'KeyG') window.DenzArena.triggerGrenade();
    else if (e.code === 'KeyX' || e.code === 'ControlLeft' || e.code === 'ControlRight' || e.code === 'KeyZ') {
      if (e.code === 'ControlLeft' || e.code === 'ControlRight') e.preventDefault();
      window.DenzArena.toggleProne();
    } else if (e.code === 'KeyC') window.DenzArena.toggleCrouchAim();
    else if (e.code === 'KeyV') window.DenzArena.triggerMelee();
    else if (e.code === 'KeyF') window.DenzArena.triggerAttack();
    else if (e.code === 'Space') window.DenzArena.triggerJump();
  });
  window.addEventListener('keyup', (e) => {
    if (heldKeys.delete(e.code)) {
      syncKeyboardJoystick();
    }
  });

  window.DenzArena = {
    resize: resizeRenderer,
    getStatus() {
      return {
        status: 'READY',
        engine: 'THREE_POC',
        revision: THREE.REVISION,
        gltf: state.gltfStatus,
        heroStatus: state.heroStatus,
        heroModel: state.heroModelLabel,
        heroRole: state.heroRole,
        heroUrl: state.heroUrl,
        heroBytes: state.heroBytes,
        heroTriangles: state.heroTriangles,
        hasRig: state.heroHasRig,
        bonesCount: state.heroBones.length,
        rightHandBone: state.rightHandBoneName,
        rightHandBoneFormat: state.rightHandBoneFormat,
        socketMode: state.socketMode,
        socketReady: state.socketReady,
        weaponType: state.weaponType,
        weaponVisible: state.weaponVisible,
        posture: state.player.posture,
        ammo: getAmmoState(),
        animationsCount: state.heroAnimations.length,
        loadedActionClips: Object.keys(state.loadedExternalClips),
        monster: monsterController ? monsterController.getStatus() : { ...state.monster },
        mysticForest: mysticForestEnv ? mysticForestEnv.getStatus() : null,
        activeAnimation: state.activeAnimName,
        appliedClipName: state.appliedClipName,
        requestedStance: state.requestedStance,
        poseFallbackUsed: state.poseFallbackUsed,
        activeAnimIndex: state.activeAnimIndex,
        proceduralMotion: state.proceduralMotionActive,
        spectatorReady: state.spectatorReady,
        spectatorClip: state.spectatorClip,
        celebrationActive: state.celebrationActive,
      };
    },
    getHeroRigInfo() {
      return {
        heroStatus: state.heroStatus,
        heroModel: state.heroModelLabel,
        heroRole: state.heroRole,
        hasRig: state.heroHasRig,
        meshes: state.heroMeshes,
        bones: state.heroBones,
        rightHandBone: state.rightHandBoneName,
        rightHandBoneFormat: state.rightHandBoneFormat,
        socketMode: state.socketMode,
        weaponSocketName: weaponSocketRight ? weaponSocketRight.name : null,
        weaponType: state.weaponType,
        weaponVisible: state.weaponVisible,
        posture: state.player.posture,
        ammo: getAmmoState(),
        animations: state.heroAnimations,
        loadedActionClips: { ...state.loadedExternalClips },
        failedActionClips: { ...state.failedExternalClips },
        animationMapping: ANIMATION_EVENT_MAP,
        activeAnimation: state.activeAnimName,
        appliedClipName: state.appliedClipName,
        requestedStance: state.requestedStance,
        poseFallbackUsed: state.poseFallbackUsed,
        activeAnimIndex: state.activeAnimIndex,
        proceduralMotion: state.proceduralMotionActive,
        spectatorReady: state.spectatorReady,
        spectatorClip: state.spectatorClip,
        celebrationActive: state.celebrationActive,
      };
    },
    getAnimationMapping() {
      return { ...ANIMATION_EVENT_MAP };
    },
    getWeaponAnimConfig() {
      return JSON.parse(JSON.stringify(WEAPON_ANIM_CONFIG));
    },
    getLoadedActionClips() {
      return {
        loaded: { ...state.loadedExternalClips },
        failed: { ...state.failedExternalClips },
      };
    },
    getAmmoState() {
      return getAmmoState();
    },
    getMonsterStatus() {
      return monsterController ? monsterController.getStatus() : { ...state.monster };
    },
    getMysticForestStatus() {
      if (mysticForestEnv) {
        return {
          ...mysticForestEnv.getStatus(),
          activePoseMode: state.activePoseMode,
          requestedStance: state.requestedStance,
          appliedClipName: state.appliedClipName,
          poseFallbackUsed: state.poseFallbackUsed,
        };
      }
      return {
        status: 'FALLBACK',
        fernInstances: { fern_01: 0, fern_02: 0 },
        groundTexLoaded: false,
        skyDomeActive: false,
        activePoseMode: state.activePoseMode,
        requestedStance: state.requestedStance,
        appliedClipName: state.appliedClipName,
        poseFallbackUsed: state.poseFallbackUsed,
        fallbackUsed: true,
      };
    },
    registerWeaponAnimationOverride(weaponType, overrides) {
      const key = normalizeWeaponType(weaponType);
      if (!WEAPON_ANIM_CONFIG[key] || !overrides || typeof overrides !== 'object') return null;
      Object.assign(WEAPON_ANIM_CONFIG[key], overrides);
      if (overrides.clipUrl) {
        loadConfiguredWeaponAnimationClips();
      }
      return { ...WEAPON_ANIM_CONFIG[key] };
    },
    dumpGlbStructure() {
      const diag = buildGlbDiagnostics();
      console.log('[DenzThreePOC][GLB-Dump]', JSON.stringify(diag));
      return diag;
    },
    setWeapon(type) {
      return setWeapon(type);
    },
    equipWeapon(type) {
      return setWeapon(type);
    },
    equipWeaponById(id) {
      return equipWeaponById(id);
    },
    getWeaponsCatalog() {
      return state.weaponsCatalog.map((w) => ({ ...w }));
    },
    reloadWeaponsCatalog() {
      return loadWeaponsCatalog();
    },
    hideWeapon() {
      return hideWeapon();
    },
    showWeapon(type) {
      return showWeapon(type);
    },
    cycleWeapon() {
      return cycleWeapon();
    },
    getWeaponInfo() {
      return getWeaponInfo();
    },
    onGameEvent(eventName, payload) {
      return handleGameEvent(eventName, payload);
    },
    triggerReload() {
      return triggerReloadSequence();
    },
    triggerGrenade() {
      return triggerGrenadeSequence();
    },
    toggleProne() {
      return togglePronePosture();
    },
    toggleCrouchAim() {
      return toggleCrouchPosture();
    },
    setPosture(posture) {
      return setPlayerPosture(posture);
    },
    setStance(stance) {
      return setPlayerPosture(stance);
    },
    getStance() {
      return state.player.posture;
    },
    triggerMelee(style = 'auto') {
      return triggerMeleeSequence(style);
    },
    triggerHitReact(damage = 10) {
      return triggerHitReactSequence(damage);
    },
    triggerEmote(durationSec = 2.6) {
      return triggerEmoteSequence(durationSec);
    },
    triggerSabotage(durationSec = 6.0) {
      return triggerSabotageState(durationSec);
    },
    triggerWinnerCelebration(durationSec = 6.0) {
      return triggerWinnerCelebration(durationSec);
    },
    triggerDead() {
      return triggerDeadSequence();
    },
    triggerRevive() {
      return triggerAriseSequence();
    },
    playAnimation(name, loopOnce = false, timeScale = 1.0) {
      playHeroAnimation(name, 0.2, !!loopOnce, Number(timeScale) || 1.0);
      return state.activeAnimName;
    },
    playAnimationByIndex(index, loopOnce = false, timeScale = 1.0) {
      playHeroAnimation(Number(index), 0.2, !!loopOnce, Number(timeScale) || 1.0);
      return state.activeAnimName;
    },
    nextAnimation() {
      if (!heroActionList.length) return null;
      const nextIdx = (state.activeAnimIndex + 1) % heroActionList.length;
      const clipName = heroActionList[nextIdx]?.name || '';
      const isRun = clipName.toLowerCase() === 'running';
      const isAtk = clipName.toLowerCase() === 'attack';
      const scale = isAtk ? 1.6 : (isRun ? 1.15 : 1.0);
      playHeroAnimation(nextIdx, 0.2, false, scale);
      return state.activeAnimName;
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
    setPlayerConfig(name, gender, accentHex, modelFileName, fallbackModelFileName) {
      if (name != null) state.playerName = String(name);
      if (gender != null) state.playerGender = String(gender);
      if (accentHex != null) state.playerAccentHex = String(accentHex);

      const primaryFile = sanitizeHeroGlbFileName(modelFileName);
      if (!primaryFile) return;

      const targetLower = primaryFile.toLowerCase();
      if (targetLower === activeHeroModelFile || targetLower === pendingHeroModelFile) {
        return;
      }

      const fallbackFile = sanitizeHeroGlbFileName(fallbackModelFileName);
      const candidates = [];
      const seen = new Set();
      for (const f of [primaryFile, fallbackFile, 'soldier_sf.glb', 'hero_male.glb']) {
        if (!f) continue;
        const k = f.toLowerCase();
        if (seen.has(k)) continue;
        seen.add(k);
        candidates.push(`${MODELS_BASE_URL}${f}`);
      }

      const mySwapToken = ++heroSwapRequestId;
      pendingHeroModelFile = targetLower;
      const startTs = performance.now();

      fetchFirstAvailableBuffer(candidates, `hero_swap_${primaryFile}`).then((found) => {
        if (mySwapToken !== heroSwapRequestId) return;
        if (!found) {
          pendingHeroModelFile = '';
          console.warn(`[DenzThreePOC] Gagal memuat model karakter: ${primaryFile}`);
          return;
        }
        const resolvedFile = extractModelFileName(found.url) || targetLower;
        if (resolvedFile === activeHeroModelFile) {
          pendingHeroModelFile = '';
          return;
        }
        const resolvedLabel = resolvedFile.replace(/\.glb$/i, '');
        const resolvedRole = resolvedFile === targetLower ? 'USER_SELECTED_HERO' : 'FALLBACK_HERO_MALE';
        parseHeroCandidate(
          { ...found, modelLabel: resolvedLabel, role: resolvedRole, swapToken: mySwapToken },
          startTs
        );
      });
    },
    setRemotePlayers() {},
    triggerJump() {
      if (state.player.isDead) return;
      if (state.player.posture !== 'STAND') {
        setPlayerPosture('STAND');
      }
      const groundY = mysticForestEnv ? mysticForestEnv.getGroundY(state.player.x, state.player.z) : 0;
      if ((state.player.y - groundY) <= 0.08) {
        state.player.vy = 7.4;
        const jumpKey = findAnimKeyByKeywords(['jump', 'leap', 'hop', 'rifle_run', 'running']);
        if (jumpKey) playHeroAnimation(jumpKey, 0.15, true, 1.15);
      }
    },
    triggerAttack() {
      if (state.player.isDead || state.player.reloadTimer > 0) return;
      const isArmed = state.weaponVisible && state.weaponType !== 'none' && state.weaponType !== 'melee';
      if (isArmed) {
        const ammoSlot = state.ammo[state.weaponType] || state.ammo.rifle;
        if (ammoSlot && ammoSlot.current <= 0) {
          triggerReloadSequence();
          return;
        }
        if (ammoSlot) {
          ammoSlot.current = Math.max(0, ammoSlot.current - 1);
          notifyAmmoState();
        }
        // Dedicated firearm FIRE state — never play wide melee sword-swing clips on rifles/pistols/shotguns.
        state.player.fireTimer = 0.28;
        state.aimHoldTimer = 1.45;
        state.player.attackTimer = 0;

        playWeaponFireAnimation(state.weaponType);
        triggerMuzzleFlashAndRecoil();

        const cfg = getWeaponAnimConfig(state.weaponType);
        const range = cfg ? cfg.hitRange : 9.0;
        const mPos = monsterController ? monsterController.state : state.monster;
        const d = Math.hypot(state.player.x - mPos.x, state.player.z - mPos.z);
        if (d < range) {
          if (monsterController) monsterController.flashHit(0.25);
          state.monster.hitFlash = 0.25;
          notifyHost('HIT_MONSTER', { distance: d, weaponType: state.weaponType });
        } else {
          notifyHost('ATTACK_SWING', { x: state.player.x, z: state.player.z, weaponType: state.weaponType });
        }
      } else {
        triggerMeleeSequence('auto');
      }
    },
    triggerSkill() {
      if (state.player.isDead) return;
      state.player.skillTimer = 0.85;
      const skillKey = findAnimKeyByKeywords(['skill_03', 'skill', 'nova', 'special', 'attack']);
      if (skillKey) playHeroAnimation(skillKey, 0.15, true, 1.0);
      triggerMuzzleFlashAndRecoil();
      const mPos = monsterController ? monsterController.state : state.monster;
      const d = Math.hypot(state.player.x - mPos.x, state.player.z - mPos.z);
      if (d < 10.5 && monsterController) {
        monsterController.flashHit(0.32);
      }
      notifyHost('SKILL_NOVA', { hitMonster: d < 10.5, weaponType: state.weaponType });
    },
    triggerDefend() {
      if (state.player.isDead) return;
      state.player.defendTimer = 1.2;
      const defKey = findAnimKeyByKeywords(['boxing_practice', 'boxing', 'defend', 'block', 'shield', 'guard']);
      if (defKey) playHeroAnimation(defKey, 0.18, false, 1.0);
    },
    triggerInteract() {
      notifyHost('EXPLORE_RUINS', { x: state.player.x, z: state.player.z });
    },
    syncWorldState(jsonStr) {
      try {
        const w = typeof jsonStr === 'string' ? JSON.parse(jsonStr) : jsonStr;
        if (typeof w.monsterHp === 'number') {
          state.monster.hp = w.monsterHp;
          if (monsterController) monsterController.setHp(w.monsterHp);
        }
        if (typeof w.bossActive === 'boolean') {
          const bossJustActivated = !state.bossActive && w.bossActive;
          const bossJustDefeated = state.bossActive && !w.bossActive && typeof w.bossHp === 'number' && w.bossHp <= 0;
          state.bossActive = w.bossActive;
          if (bossJustActivated && state.weaponType === 'none') {
            handleGameEvent('BOSS_SPAWN');
          }
          if (bossJustDefeated) {
            triggerWinnerCelebration(6.0);
          }
        }
        if (typeof w.weaponType === 'string') {
          setWeapon(w.weaponType);
        }
        if (typeof w.stance === 'string' && !state.player.isDead) {
          setPlayerPosture(w.stance);
        }
        if (typeof w.maxHp === 'number' && w.maxHp > 0) {
          state.player.maxHp = w.maxHp;
        }
        if (typeof w.hp === 'number') {
          const prevHp = state.player.hp;
          state.player.hp = w.hp;
          if (w.hp <= 0 && !state.player.isDead) {
            triggerDeadSequence();
          } else if (prevHp <= 0 && w.hp > 0 && state.player.isDead) {
            triggerAriseSequence();
          } else if (w.hp < prevHp && w.hp > 0 && state.player.defendTimer <= 0) {
            triggerHitReactSequence(prevHp - w.hp);
          }
        }
        if (typeof w.isSabotaged === 'boolean') {
          if (w.isSabotaged) {
            triggerSabotageState(5.0);
          } else {
            state.player.sabotageTimer = 0;
          }
        }
      } catch (e) {}
    }
  };

  const _wpSockInvQ = new THREE.Quaternion();
  const _wpPlayerQ = new THREE.Quaternion();
  const _wpRecoilEuler = new THREE.Euler(0, 0, 0, 'YXZ');
  const _wpRecoilQ = new THREE.Quaternion();
  const _wpAimDir = new THREE.Vector3();
  const _wpBonePos = new THREE.Vector3();
  const _wpChildPos = new THREE.Vector3();
  const _wpCurDir = new THREE.Vector3();
  const _wpDeltaQ = new THREE.Quaternion();
  const _wpCurWorldQ = new THREE.Quaternion();
  const _wpTargetWorldQ = new THREE.Quaternion();
  const _wpParentWorldQ = new THREE.Quaternion();

  let lastTs = performance.now();
  let tick = 0;
  function animate(now) {
    requestAnimationFrame(animate);
    const dt = Math.max(0.001, Math.min(0.05, (now - lastTs) / 1000));
    lastTs = now;
    tick++;

    const p = state.player;
    const isImpaired = p.sabotageTimer > 0 || (p.maxHp > 0 && (p.hp / p.maxHp) < 0.25);
    const mag = p.isDead ? 0 : Math.min(1, Math.hypot(state.joyX, state.joyY));
    if (mag > 0.04) {
      const nx = state.joyX / Math.max(1, Math.hypot(state.joyX, state.joyY));
      const ny = state.joyY / Math.max(1, Math.hypot(state.joyX, state.joyY));
      const fwdX = Math.sin(state.camYaw);
      const fwdZ = Math.cos(state.camYaw);
      const rightX = -Math.cos(state.camYaw);
      const rightZ = Math.sin(state.camYaw);
      const postureSpeed = p.posture === 'PRONE' ? 1.85 : (p.posture === 'CROUCH' ? 3.15 : (isImpaired ? 3.2 : 5.5));
      const speed = postureSpeed * mag;
      const vx = (fwdX * ny + rightX * nx) * speed * dt;
      const vz = (fwdZ * ny + rightZ * nx) * speed * dt;
      let nextX = Math.max(-25, Math.min(25, p.x + vx));
      let nextZ = Math.max(-25, Math.min(25, p.z + vz));
      if (mysticForestEnv) {
        const resolved = mysticForestEnv.resolveCircleCollision(nextX, nextZ, 0.45);
        nextX = Math.max(-25, Math.min(25, resolved.x));
        nextZ = Math.max(-25, Math.min(25, resolved.z));
      }
      p.x = nextX;
      p.z = nextZ;
      p.yaw = Math.atan2(vx, vz);
    }

    if (p.attackTimer > 0) p.attackTimer = Math.max(0, p.attackTimer - dt);
    if (p.fireTimer > 0) p.fireTimer = Math.max(0, p.fireTimer - dt);
    if (p.hitReactTimer > 0) {
      p.hitReactTimer = Math.max(0, p.hitReactTimer - dt);
      if (p.hitReactTimer <= 0 && !p.isDead) {
        resetHeroPoseState({ resetBones: true });
      }
    }
    if (p.meleeTimer > 0) p.meleeTimer = Math.max(0, p.meleeTimer - dt);
    if (p.grenadeCooldown > 0) p.grenadeCooldown = Math.max(0, p.grenadeCooldown - dt);
    if (p.grenadeTimer > 0) p.grenadeTimer = Math.max(0, p.grenadeTimer - dt);
    if (p.grenadePending) {
      p.grenadeSpawnDelay = Math.max(0, p.grenadeSpawnDelay - dt);
      if (p.grenadeSpawnDelay <= 0) {
        p.grenadePending = false;
        const spawnOrigin = new THREE.Vector3(
          p.x + Math.sin(p.yaw) * 0.45,
          p.y + 1.48,
          p.z + Math.cos(p.yaw) * 0.45
        );
        if (heroRightHandBone) {
          heroRightHandBone.updateWorldMatrix(true, false);
          heroRightHandBone.getWorldPosition(spawnOrigin);
        }
        if (grenadeSystem) {
          grenadeSystem.spawnGrenade(spawnOrigin, p.yaw, { baseDamage: 55, radius: 4.5 });
        }
      }
    }
    if (p.reloadTimer > 0) {
      p.reloadTimer = Math.max(0, p.reloadTimer - dt);
      if (activeWeaponNodes && activeWeaponNodes.magazine && activeWeaponNodes.magazineBasePos) {
        const dropFrac = p.reloadTimer > 0.25 ? Math.sin(Math.min(1, p.reloadTimer) * Math.PI) : 0;
        activeWeaponNodes.magazine.position.y = activeWeaponNodes.magazineBasePos.y - dropFrac * 0.08;
      }
      if (p.reloadTimer <= 0) {
        completeReload();
      }
    }
    if (state.aimHoldTimer > 0) state.aimHoldTimer = Math.max(0, state.aimHoldTimer - dt);
    if (state.cameraShake > 0) state.cameraShake = Math.max(0, state.cameraShake - dt * 8.5);
    if (p.skillTimer > 0) p.skillTimer = Math.max(0, p.skillTimer - dt);
    if (p.defendTimer > 0) p.defendTimer = Math.max(0, p.defendTimer - dt);
    if (p.emoteTimer > 0) p.emoteTimer = Math.max(0, p.emoteTimer - dt);
    if (p.ariseTimer > 0) p.ariseTimer = Math.max(0, p.ariseTimer - dt);
    if (p.sabotageTimer > 0) p.sabotageTimer = Math.max(0, p.sabotageTimer - dt);
    if (p.landSquashTimer > 0) p.landSquashTimer = Math.max(0, p.landSquashTimer - dt);

    if (grenadeSystem) grenadeSystem.update(dt);
    if (monsterController) {
      monsterController.update(dt, p);
      state.monster.x = monsterController.state.x;
      state.monster.z = monsterController.state.z;
      state.monster.aiState = monsterController.state.aiState;
      if (mysticForestEnv && monsterController.root) {
        monsterController.root.position.y = mysticForestEnv.getGroundY(state.monster.x, state.monster.z);
        monsterController.root.rotation.x = 0;
        monsterController.root.rotation.z = 0;
      }
    }

    if (state.celebrationTimer > 0) {
      state.celebrationTimer = Math.max(0, state.celebrationTimer - dt);
      if (state.celebrationTimer <= 0) {
        state.celebrationActive = false;
        if (spectatorAction) spectatorAction.setEffectiveTimeScale(1.0);
      }
    }
    if (spectatorMixer) {
      spectatorMixer.update(dt);
    }

    const groundFloorY = mysticForestEnv ? mysticForestEnv.getGroundY(p.x, p.z) : 0;
    if (p.y > groundFloorY || p.vy > 0) {
      p.wasAirborne = true;
      p.y += p.vy * dt;
      p.vy -= 18 * dt;
      if (p.y <= groundFloorY) {
        p.y = groundFloorY;
        p.vy = 0;
        if (p.wasAirborne) {
          p.wasAirborne = false;
          p.landSquashTimer = 0.16;
        }
      }
    } else {
      p.y = groundFloorY;
    }

    // Pisahkan wrapper yaw arah hadap (hanya Y) dari pose/bone root animasi GLB
    playerGroup.position.set(p.x, p.y, p.z);
    playerGroup.rotation.set(0, p.yaw, 0);
    if (heroRoot) {
      heroRoot.position.y = heroBindFootOffsetY;
      heroRoot.rotation.set(0, 0, 0);
    }

    if (heroMixer) {
      const isRifleGroup = state.weaponVisible && (state.weaponType === 'rifle' || state.weaponType === 'shotgun');
      if (p.isDead) {
        const deadKey = findAnimKeyByKeywords(['death_kneel_right', 'kneeling_death', 'dead', 'death', 'die']);
        if (deadKey) playHeroAnimation(deadKey, 0.15, true, 1.0);
      } else if (
        (p.y - groundFloorY) <= 0.06 &&
        p.ariseTimer <= 0 &&
        p.hitReactTimer <= 0 &&
        p.grenadeTimer <= 0 &&
        p.reloadTimer <= 0 &&
        p.meleeTimer <= 0 &&
        p.fireTimer <= 0 &&
        p.attackTimer <= 0 &&
        p.skillTimer <= 0 &&
        p.emoteTimer <= 0 &&
        p.defendTimer <= 0
      ) {
        if (p.posture === 'PRONE') {
          if (mag > 0.04) {
            const crawlKey = findAnimKeyByKeywords(['crawl_forward', 'crawl', 'prone_idle']);
            if (crawlKey) playHeroAnimation(crawlKey, 0.14, false, 1.05);
          } else {
            const proneKey = findAnimKeyByKeywords(['prone_idle', 'prone']);
            if (proneKey) playHeroAnimation(proneKey, 0.16, false, 1.0);
          }
        } else if (p.posture === 'CROUCH') {
          if (mag > 0.04) {
            const aimWalkKey = findAnimKeyByKeywords(['rifle_aim_walk', 'rifle_kneel_aim', 'kneel']);
            if (aimWalkKey) playHeroAnimation(aimWalkKey, 0.14, false, 1.0);
          } else {
            const kneelKey = findAnimKeyByKeywords(['rifle_kneel_aim', 'kneel']);
            if (kneelKey) playHeroAnimation(kneelKey, 0.15, false, 1.0);
          }
        } else if (isImpaired) {
          const unsteadyKey = findAnimKeyByKeywords(['unsteady_walk', 'unsteady', 'injured', 'limp']);
          if (unsteadyKey) playHeroAnimation(unsteadyKey, 0.20, false, 1.0);
        } else if (mag > 0.6) {
          const runKey = isRifleGroup
            ? findAnimKeyByKeywords(['rifle_run', 'running', 'run', 'sprint', 'jog'])
            : findAnimKeyByKeywords(['running', 'rifle_run', 'run', 'sprint', 'jog']);
          if (runKey) playHeroAnimation(runKey, 0.16, false, 1.12);
        } else if (mag > 0.04) {
          const walkKey = (isRifleGroup && state.aimHoldTimer > 0)
            ? findAnimKeyByKeywords(['rifle_aim_walk', 'walking', 'walk', 'stride'])
            : findAnimKeyByKeywords(['walking', 'rifle_aim_walk', 'walk', 'stride', 'move']);
          if (walkKey) playHeroAnimation(walkKey, 0.16, false, 1.0);
        } else if (isRifleGroup && state.aimHoldTimer > 0) {
          const aimIdleKey = findAnimKeyByKeywords(['rifle_kneel_aim', 'idle']);
          if (aimIdleKey) playHeroAnimation(aimIdleKey, 0.20, false, 1.0);
        } else if (!state.weaponVisible || state.weaponType === 'none') {
          const unarmedKey = findAnimKeyByKeywords(['idle', 'boxing_practice', 'boxing']);
          if (unarmedKey) playHeroAnimation(unarmedKey, 0.20, false, 1.0);
        } else {
          const defaultIdle = findAnimKeyByKeywords(['idle', 'stand', 'breath']) || resolveDefaultIdleAnimationName();
          if (defaultIdle) playHeroAnimation(defaultIdle, 0.22, false, 1.0);
        }
      }
      heroMixer.update(dt);
    }

    if (heroMotionGroup && state.proceduralMotionActive) {
      state.activePoseMode = 'PROCEDURAL';
      const tSec = now * 0.001;
      let targetPosY = p.posture === 'PRONE' ? -0.34 : (p.posture === 'CROUCH' ? -0.22 : 0);
      let targetPosZ = 0;
      // Jangan pernah memutar badan hingga terbalik; jaga rotasi X lembut untuk mesh statis
      let targetRotX = p.posture === 'PRONE' ? 0.24 : 0;
      let targetRotY = 0;
      let targetRotZ = 0;
      let targetScaleY = 1;
      let targetScaleXZ = 1;
      let weaponSwingX = 0;
      let weaponSwingY = 0;
      let weaponSwingZ = 0;

      const isFirearmActive = state.weaponVisible && state.weaponType !== 'none';
      if (isFirearmActive && (p.fireTimer > 0 || state.aimHoldTimer > 0)) {
        // Stable firearm recoil stance — zero horizontal sword-slash swing.
        const kick = state.recoilAmount;
        targetPosZ = -kick * 0.055;
        targetRotX -= kick * 0.06;
        targetRotY = -0.10;
        weaponSwingX = -kick * 0.14;
        weaponSwingY = 0;
        weaponSwingZ = 0;
      } else if ((!isFirearmActive && p.attackTimer > 0) || p.meleeTimer > 0 || p.skillTimer > 0) {
        const totalDur = p.skillTimer > 0 ? 0.65 : 0.45;
        const rem = p.skillTimer > 0 ? p.skillTimer : (p.meleeTimer > 0 ? p.meleeTimer : p.attackTimer);
        const prog = Math.max(0, Math.min(1, 1 - rem / totalDur));
        const swingArc = Math.sin(prog * Math.PI);
        targetPosZ = swingArc * 0.26;
        targetPosY += swingArc * 0.06;
        targetRotX += swingArc * 0.24;
        targetRotY = Math.sin(prog * Math.PI * 1.4 - 0.5) * 0.58;
        weaponSwingX = -1.15 * swingArc + 0.35;
        weaponSwingY = 0.65 * Math.cos(prog * Math.PI);
        weaponSwingZ = -0.35 * swingArc;
      } else if (p.defendTimer > 0) {
        targetScaleY = 0.94;
        targetScaleXZ = 1.03;
        targetRotY = -0.36;
        targetRotX += 0.12;
        weaponSwingX = -0.75;
        weaponSwingY = 0.95;
      } else if ((p.y - groundFloorY) > 0.06 || p.vy > 0) {
        targetRotX = p.vy >= 0 ? -0.15 : 0.12;
        targetScaleY = p.vy >= 0 ? 1.04 : 0.97;
        targetScaleXZ = p.vy >= 0 ? 0.97 : 1.02;
        weaponSwingX = -0.28;
      } else if (mag > 0.04) {
        p.walkPhase += dt * (7.5 + mag * 5.2);
        const step = Math.sin(p.walkPhase);
        targetPosY += Math.abs(step) * (0.045 + mag * 0.04);
        targetRotX += 0.09 + mag * 0.14;
        targetRotZ = step * (0.04 + mag * 0.035);
        targetRotY = Math.cos(p.walkPhase) * 0.045;
        weaponSwingX = step * 0.26;
        weaponSwingZ = Math.cos(p.walkPhase) * 0.08;
      } else {
        const breath = Math.sin(tSec * 2.2);
        targetScaleY = 1 + breath * 0.012;
        targetScaleXZ = 1 - breath * 0.004;
        targetRotZ = Math.sin(tSec * 1.1) * 0.012;
        targetRotX += Math.cos(tSec * 1.5) * 0.008;
        weaponSwingX = breath * 0.035;
      }

      if (p.landSquashTimer > 0) {
        const sq = Math.sin((p.landSquashTimer / 0.16) * Math.PI);
        targetScaleY -= sq * 0.08;
        targetScaleXZ += sq * 0.04;
      }

      const blend = Math.min(1, dt * 14);
      heroMotionGroup.position.y += (targetPosY - heroMotionGroup.position.y) * blend;
      heroMotionGroup.position.z += (targetPosZ - heroMotionGroup.position.z) * blend;
      heroMotionGroup.rotation.x += (targetRotX - heroMotionGroup.rotation.x) * blend;
      heroMotionGroup.rotation.y += (targetRotY - heroMotionGroup.rotation.y) * blend;
      heroMotionGroup.rotation.z += (targetRotZ - heroMotionGroup.rotation.z) * blend;
      heroMotionGroup.scale.x += (targetScaleXZ - heroMotionGroup.scale.x) * blend;
      heroMotionGroup.scale.y += (targetScaleY - heroMotionGroup.scale.y) * blend;
      heroMotionGroup.scale.z += (targetScaleXZ - heroMotionGroup.scale.z) * blend;

      if (weaponSocketRight && state.socketMode === 'STATIC_ANCHOR') {
        weaponSocketRight.rotation.x += (weaponBaseRot.x + weaponSwingX - weaponSocketRight.rotation.x) * blend;
        weaponSocketRight.rotation.y += (weaponBaseRot.y + weaponSwingY - weaponSocketRight.rotation.y) * blend;
        weaponSocketRight.rotation.z += (weaponBaseRot.z + weaponSwingZ - weaponSocketRight.rotation.z) * blend;
      }
    } else if (heroMotionGroup) {
      let hasStanceClip = true;
      let poseFallbackUsed = false;
      let targetMotionY = 0;
      let targetMotionZ = 0;
      let targetMotionRotX = 0;
      const requestedStance = p.isDead
        ? 'DEAD'
        : (p.hitReactTimer > 0 ? 'HIT_REACT' : p.posture);
      state.requestedStance = requestedStance;

      if (p.isDead) {
        state.activePoseMode = 'DEAD_CLIP';
        poseFallbackUsed = !heroActions.has('death_kneel_right') && !heroActions.has('Dead');
      } else if (p.hitReactTimer > 0) {
        const hasHitClip = heroActions.has('hit_react') && state.activeAnimName === 'hit_react';
        poseFallbackUsed = !hasHitClip;
        state.activePoseMode = hasHitClip ? 'GLB_CLIP_HIT_REACT' : 'FALLBACK_HIT_REACT';
        if (poseFallbackUsed) {
          const flinchEnv = Math.sin(Math.min(1, p.hitReactTimer / 0.48) * Math.PI);
          // Mild clamped upright recoil so character never arches upside-down
          targetMotionRotX = -0.18 * flinchEnv;
          targetMotionZ = -0.08 * flinchEnv;
        }
      } else if (p.posture === 'PRONE') {
        const activeIsProneClip = state.activeAnimName === 'prone_idle' || state.activeAnimName === 'crawl_forward';
        hasStanceClip = activeIsProneClip;
        let torsoStillUpright = false;
        if (activeIsProneClip && heroHeadBone && heroHipsBone && heroRoot) {
          heroHeadBone.getWorldPosition(_wpChildPos);
          heroHipsBone.getWorldPosition(_wpBonePos);
          // Measure in heroRoot local space (scaled to meters) so heroMotionGroup.rotation.x never causes oscillation
          heroRoot.worldToLocal(_wpChildPos);
          heroRoot.worldToLocal(_wpBonePos);
          const torsoDyMeters = (_wpChildPos.y - _wpBonePos.y) * Math.max(0.001, heroRoot.scale.y);
          torsoStillUpright = torsoDyMeters > 0.42;
        }
        poseFallbackUsed = !activeIsProneClip || torsoStillUpright;
        if (poseFallbackUsed) {
          state.activePoseMode = 'FALLBACK_HORIZONTAL_PRONE';
          targetMotionRotX = Math.PI * 0.47; // lay flat horizontally forward (+Z)
          targetMotionY = 0.22; // safe clearance above getGroundY(x, z)
        } else {
          state.activePoseMode = 'GLB_CLIP_PRONE';
        }
      } else if (p.posture === 'CROUCH') {
        const activeIsCrouchClip = state.activeAnimName === 'rifle_kneel_aim' || state.activeAnimName === 'rifle_aim_walk';
        hasStanceClip = activeIsCrouchClip;
        let hipsStillStanding = false;
        if (activeIsCrouchClip && heroHipsBone && heroRoot) {
          heroHipsBone.getWorldPosition(_wpBonePos);
          heroRoot.worldToLocal(_wpBonePos);
          const hipsRelYMeters = (_wpBonePos.y * Math.max(0.001, heroRoot.scale.y)) + heroBindFootOffsetY;
          hipsStillStanding = hipsRelYMeters > 0.80;
        }
        poseFallbackUsed = !activeIsCrouchClip || hipsStillStanding;
        if (poseFallbackUsed) {
          state.activePoseMode = 'FALLBACK_LOWERED_CROUCH';
          targetMotionY = -0.26;
        } else {
          state.activePoseMode = 'GLB_CLIP_CROUCH';
        }
      } else {
        state.activePoseMode = 'GLB_CLIP_STAND';
      }

      state.appliedClipName = state.activeAnimName;
      state.poseFallbackUsed = poseFallbackUsed;
      const diagKey = `${requestedStance}|${state.appliedClipName || 'NONE'}|${poseFallbackUsed}|${state.activePoseMode}`;
      if (diagKey !== state.lastPoseDiagKey) {
        state.lastPoseDiagKey = diagKey;
        console.log(
          `[DenzThreePOC][PoseDiag] requestedStance=${requestedStance} appliedClipName=${state.appliedClipName || 'NONE'} poseFallbackUsed=${poseFallbackUsed} mode=${state.activePoseMode}`
        );
      }

      const pivotLerp = Math.min(1, dt * 14);
      heroMotionGroup.position.x = 0;
      heroMotionGroup.position.z += (targetMotionZ - heroMotionGroup.position.z) * pivotLerp;
      heroMotionGroup.position.y += (targetMotionY - heroMotionGroup.position.y) * pivotLerp;
      heroMotionGroup.rotation.x += (targetMotionRotX - heroMotionGroup.rotation.x) * pivotLerp;
      heroMotionGroup.rotation.y = 0;
      heroMotionGroup.rotation.z = 0;
    }
    if (mysticForestEnv) {
      mysticForestEnv.setActivePoseMode(state.activePoseMode);
      mysticForestEnv.update(camera);
    }

    // Axis-agnostic upper-body ready-to-fire / aim stance overlay after heroMixer.update(dt)
    const isFirearmReady = state.weaponVisible && state.weaponType !== 'none' && state.weaponType !== 'melee';
    const shouldRaiseAim =
      isFirearmReady &&
      !p.isDead &&
      p.posture !== 'PRONE' &&
      p.reloadTimer <= 0 &&
      p.grenadeTimer <= 0 &&
      p.hitReactTimer <= 0 &&
      p.defendTimer <= 0 &&
      p.emoteTimer <= 0;
    const targetAimWeight = shouldRaiseAim
      ? ((state.aimHoldTimer > 0 || p.fireTimer > 0) ? 0.88 : (mag > 0.6 ? 0.28 : 0.62))
      : 0.0;
    state.aimBlendWeight += (targetAimWeight - state.aimBlendWeight) * Math.min(1, dt * 12);
    if (heroRightHandBone && state.aimBlendWeight > 0.01) {
      _wpAimDir.set(
        Math.sin(p.yaw),
        0.06 + state.recoilAmount * 0.16,
        Math.cos(p.yaw)
      ).normalize();

      const applyBoneAimAssist = (bone, targetChild, blendFactor) => {
        if (!bone || !targetChild || blendFactor <= 0.005) return;
        bone.updateWorldMatrix(true, false);
        targetChild.updateWorldMatrix(true, false);
        bone.getWorldPosition(_wpBonePos);
        targetChild.getWorldPosition(_wpChildPos);
        _wpCurDir.subVectors(_wpChildPos, _wpBonePos);
        if (_wpCurDir.lengthSq() <= 0.0001) return;
        _wpCurDir.normalize();
        _wpDeltaQ.setFromUnitVectors(_wpCurDir, _wpAimDir);
        bone.getWorldQuaternion(_wpCurWorldQ);
        _wpTargetWorldQ.multiplyQuaternions(_wpDeltaQ, _wpCurWorldQ);
        if (bone.parent) {
          bone.parent.getWorldQuaternion(_wpParentWorldQ);
          _wpParentWorldQ.invert();
          _wpTargetWorldQ.premultiply(_wpParentWorldQ);
        }
        bone.quaternion.slerp(_wpTargetWorldQ, blendFactor);
      };

      // Light shoulder bracing -> primary upper-arm aim -> forearm barrel leveling
      if (heroRightShoulderBone && heroRightArmBone) {
        applyBoneAimAssist(heroRightShoulderBone, heroRightArmBone, state.aimBlendWeight * 0.24);
      }
      if (heroRightArmBone) {
        applyBoneAimAssist(heroRightArmBone, heroRightHandBone, state.aimBlendWeight * 0.78);
      }
      if (heroRightForeArmBone) {
        applyBoneAimAssist(heroRightForeArmBone, heroRightHandBone, state.aimBlendWeight * 0.56);
      }
    }

    if (state.muzzleFlashTimer > 0) {
      state.muzzleFlashTimer = Math.max(0, state.muzzleFlashTimer - dt);
      if (state.muzzleFlashTimer <= 0) {
        for (const flash of weaponMuzzleFlashes) flash.visible = false;
      }
    }

    // Update & dispose fading bullet tracer beams
    for (let i = activeTracers.length - 1; i >= 0; i--) {
      const tr = activeTracers[i];
      tr.life -= dt;
      if (tr.life <= 0) {
        if (scene) scene.remove(tr.mesh);
        if (tr.mesh.geometry) tr.mesh.geometry.dispose();
        if (tr.mesh.material) tr.mesh.material.dispose();
        activeTracers.splice(i, 1);
      } else if (tr.mesh.material) {
        tr.mesh.material.opacity = Math.max(0, tr.life / tr.maxLife) * 0.92;
      }
    }

    if (state.recoilAmount > 0) {
      state.recoilAmount = Math.max(0, state.recoilAmount - dt * 8.5);
    }
    const recoilLerp = Math.min(1, dt * 11.5);
    state.recoilPosZ += (0 - state.recoilPosZ) * recoilLerp;
    state.recoilPitchX += (0 - state.recoilPitchX) * recoilLerp;
    if (weaponSocketRight) {
      weaponSocketRight.position.copy(weaponBasePos);
      weaponSocketRight.rotation.copy(weaponBaseRot);
    }
    if (weaponPivot) {
      if (
        isFirearmReady &&
        !p.isDead &&
        p.reloadTimer <= 0 &&
        p.grenadeTimer <= 0 &&
        p.defendTimer <= 0 &&
        p.emoteTimer <= 0 &&
        weaponSocketRight
      ) {
        // Lock firearm barrel (+Z) cleanly along hero forward yaw (+ recoil pitch UP) and top rail (+Y) upright,
        // working identically across Mixamo (soldier_sf.glb), Avaturn (hero_male.glb), and all poses.
        weaponSocketRight.updateWorldMatrix(true, false);
        weaponSocketRight.getWorldQuaternion(_wpSockInvQ);
        _wpSockInvQ.invert();
        _wpPlayerQ.copy(playerGroup.quaternion);
        _wpRecoilEuler.set(state.recoilPitchX, 0, 0, 'YXZ');
        _wpRecoilQ.setFromEuler(_wpRecoilEuler);
        weaponPivot.quaternion.copy(_wpSockInvQ).multiply(_wpPlayerQ).multiply(_wpRecoilQ);
        weaponPivot.position.set(0, 0, state.recoilPosZ).applyQuaternion(weaponPivot.quaternion);
      } else if (isFirearmReady) {
        weaponPivot.quaternion.identity();
        weaponPivot.position.set(0, 0, state.recoilPosZ * 0.72);
        weaponPivot.rotation.set(state.recoilPitchX * 0.85, 0, 0);
      } else {
        // Melee / unarmed: lock cleanly with zero stale recoil or double-flip
        weaponPivot.quaternion.identity();
        weaponPivot.position.set(0, 0, 0);
      }
    }
    if (activeWeaponNodes) {
      if (activeWeaponNodes.slide && activeWeaponNodes.slideBasePos) {
        activeWeaponNodes.slide.position.z =
          activeWeaponNodes.slideBasePos.z - state.recoilAmount * activeWeaponNodes.slideRecoilDist;
      }
      if (activeWeaponNodes.trigger && activeWeaponNodes.triggerBaseRot) {
        activeWeaponNodes.trigger.rotation.x =
          activeWeaponNodes.triggerBaseRot.x + state.recoilAmount * 0.28;
      }
    }

    if (gltfCrystalGroup) {
      gltfCrystalGroup.rotation.y += dt * 1.1;
      gltfCrystalGroup.position.y = 1.1 + Math.sin(now * 0.003) * 0.18;
    }

    if (p.skillTimer > 0) {
      novaRing.visible = true;
      const sc = 1 + (1 - p.skillTimer / 0.85) * 6.5;
      novaRing.scale.set(sc, sc, 1);
      novaRing.position.set(p.x, p.y + 0.15, p.z);
    } else {
      novaRing.visible = false;
    }

    if (state.monster.hitFlash > 0) {
      state.monster.hitFlash = Math.max(0, state.monster.hitFlash - dt);
    }

    const shakeAmp = state.cameraShake * 0.085;
    const shakeX = shakeAmp > 0.001 ? (Math.random() - 0.5) * shakeAmp : 0;
    const shakeY = shakeAmp > 0.001 ? Math.abs(Math.random() * shakeAmp * 0.9) : 0;
    const targetFppEyeY = p.isDead ? 0.65 : (p.posture === 'PRONE' ? 0.46 : (p.posture === 'CROUCH' ? 1.06 : 1.62));
    const targetLookY = p.isDead ? 0.72 : (p.posture === 'PRONE' ? 0.42 : (p.posture === 'CROUCH' ? 0.80 : 1.15));
    const targetCamYOffset = p.isDead ? 1.65 : (p.posture === 'PRONE' ? 1.22 : (p.posture === 'CROUCH' ? 1.60 : 2.0));
    const stanceCamLerp = Math.min(1, dt * 10);
    p.stanceFppEyeY += (targetFppEyeY - p.stanceFppEyeY) * stanceCamLerp;
    p.stanceLookY += (targetLookY - p.stanceLookY) * stanceCamLerp;
    p.stanceCamYOffset += (targetCamYOffset - p.stanceCamYOffset) * stanceCamLerp;
    if (state.cameraMode === 'FIRST_PERSON') {
      playerGroup.visible = false;
      camera.position.set(p.x + shakeX, p.y + p.stanceFppEyeY + shakeY, p.z);
      camera.lookAt(
        p.x + Math.sin(state.camYaw) * 6,
        p.y + p.stanceFppEyeY - Math.sin(state.camPitch) * 3 + state.cameraShake * 0.12,
        p.z + Math.cos(state.camYaw) * 6
      );
    } else {
      playerGroup.visible = true;
      const cx = p.x - Math.sin(state.camYaw) * state.camDist + shakeX;
      const cz = p.z - Math.cos(state.camYaw) * state.camDist;
      const cy = p.y + p.stanceCamYOffset + Math.sin(state.camPitch) * (state.camDist * 0.7) + shakeY;
      camera.position.set(cx, cy, cz);
      camera.lookAt(p.x, p.y + p.stanceLookY + state.cameraShake * 0.05, p.z);
    }

    renderer.render(scene, camera);

    if (!readySent) {
      readySent = true;
      if (loadingOverlay) loadingOverlay.classList.add('hidden');
      notifyAmmoState();
      notifyHost('READY', { renderer: `Three.js r${THREE.REVISION} (${state.gltfStatus})` });
    }
    if (statusPill) {
      if (state.heroStatus === 'HERO_GLB_READY') {
        const wTag = state.weaponVisible ? state.weaponType.toUpperCase() : 'UNARMED';
        const postureTag = p.posture !== 'STAND' ? ` • ${p.posture}` : '';
        const animCountTag = state.heroAnimations.length > 0 ? ` • ${state.heroAnimations.length}c` : '';
        const camTag = state.cameraMode === 'FIRST_PERSON' ? 'FP' : 'TP';
        statusPill.textContent = `r${THREE.REVISION} • ${wTag}${postureTag}${animCountTag} • ${camTag}`;
      } else {
        statusPill.textContent = `r${THREE.REVISION} • ${state.heroStatus}`;
      }
    }
    if (tick % 15 === 0) {
      notifyHost('POSITION', { x: p.x, z: p.z, yaw: p.yaw });
    }
  }
  requestAnimationFrame(animate);
} catch (err) {
  showError('Gagal menjalankan Three.js: ' + (err && err.message ? err.message : String(err)));
}
