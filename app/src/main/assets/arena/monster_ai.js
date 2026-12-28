import * as THREE from 'three';
import {
  MONSTER_ANIM_STATES,
  selectPrimaryActionClip,
  resolveMonsterClip,
} from './anim_retarget.js';

export const MONSTER_MODEL_FILES = {
  walk: 'monster_zombie_walk.glb',
  roar: 'monster_roar.glb',
  clawSwipe: 'monster_claw_swipe.glb',
};

export { MONSTER_ANIM_STATES };

export const STAGE_SPAWN_POOLS = {
  STAGE_1: ['zombie-walker.glb', 'zombie-runner.glb', 'zombie-woman.glb'],
  GATE_1: [],
  STAGE_2: ['stone-golem.glb', 'bog-monster.glb'],
  GATE_2: [],
  STAGE_3: { boss: 'lava-giant.glb', adds: 'horned-demon.glb' },
  GATE_3: [],
  STAGE_4: ['storm-dragon.glb'],
  STAGE_5: [
    'zombie-walker.glb',
    'zombie-runner.glb',
    'zombie-woman.glb',
    'stone-golem.glb',
    'bog-monster.glb',
    'lava-giant.glb',
    'horned-demon.glb',
    'storm-dragon.glb',
  ],
};

const ARCHETYPE_SPECS = {
  'zombie-walker.glb': {
    name: 'Zombie Walker',
    role: 'MINION',
    maxHp: 90,
    speed: 1.5,
    scale: 1.85,
    damage: 10,
    color: 0x3d6647,
    emissive: 0x112215,
    flightHeight: 0,
    attackRange: 2.3,
  },
  'zombie-runner.glb': {
    name: 'Zombie Runner',
    role: 'FAST_MINION',
    maxHp: 75,
    speed: 2.7,
    scale: 1.7,
    damage: 8,
    color: 0x7a3036,
    emissive: 0x331015,
    flightHeight: 0,
    attackRange: 2.3,
  },
  'zombie-woman.glb': {
    name: 'Zombie Woman',
    role: 'SWIFT_MINION',
    maxHp: 80,
    speed: 2.1,
    scale: 1.65,
    damage: 9,
    color: 0x2d5a5e,
    emissive: 0x0f2528,
    flightHeight: 0,
    attackRange: 2.3,
  },
  'stone-golem.glb': {
    name: 'Stone Golem',
    role: 'HEAVY_BRUTE',
    maxHp: 260,
    speed: 1.05,
    scale: 2.85,
    damage: 22,
    color: 0x4a525d,
    emissive: 0x00b4d8,
    emissiveIntensity: 0.6,
    flightHeight: 0,
    attackRange: 2.9,
  },
  'bog-monster.glb': {
    name: 'Bog Monster',
    role: 'SWAMP_STALKER',
    maxHp: 200,
    speed: 1.6,
    scale: 2.4,
    damage: 16,
    color: 0x384a2d,
    emissive: 0x1a3311,
    flightHeight: 0,
    attackRange: 2.6,
  },
  'lava-giant.glb': {
    name: 'Lava Giant',
    role: 'WORLD_BOSS',
    maxHp: 450,
    speed: 1.2,
    scale: 3.8,
    damage: 28,
    color: 0x241715,
    emissive: 0xff3b00,
    emissiveIntensity: 1.6,
    flightHeight: 0,
    attackRange: 3.6,
  },
  'horned-demon.glb': {
    name: 'Horned Demon',
    role: 'ELITE_ADD',
    maxHp: 160,
    speed: 2.2,
    scale: 2.1,
    damage: 18,
    color: 0x591b24,
    emissive: 0xff1744,
    emissiveIntensity: 0.9,
    flightHeight: 0,
    attackRange: 2.5,
  },
  'storm-dragon.glb': {
    name: 'Storm Dragon',
    role: 'AERIAL_BOSS',
    maxHp: 480,
    speed: 2.4,
    scale: 3.2,
    damage: 24,
    color: 0x1e3a5f,
    emissive: 0x00e5ff,
    emissiveIntensity: 1.8,
    flightHeight: 5.8,
    attackRange: 4.8,
  },
};

export function createMonsterController(scene, loader, modelsBaseUrl, callbacks = {}) {
  const onRoar = typeof callbacks.onRoar === 'function' ? callbacks.onRoar : () => {};
  const onClawHit = typeof callbacks.onClawHit === 'function' ? callbacks.onClawHit : () => {};
  const onStatus = typeof callbacks.onStatus === 'function' ? callbacks.onStatus : () => {};
  const onTacticalUpdate = typeof callbacks.onTacticalUpdate === 'function' ? callbacks.onTacticalUpdate : () => {};

  const masterGroup = new THREE.Group();
  masterGroup.name = 'TacticalMonsterMasterGroup';
  scene.add(masterGroup);

  const pillarsGroup = new THREE.Group();
  pillarsGroup.name = 'GateMonolithPillarsGroup';
  scene.add(pillarsGroup);

  // Template assets cache (strictly monster clips only)
  let templateGltfScene = null;
  let templateEmbeddedClips = [];
  let cachedWalkClip = null;
  let cachedRoarClip = null;
  let cachedClawClip = null;

  // Active tactical game state
  const tacticalState = {
    stageId: 1,
    stageName: 'Stage 1: Zombie Outbreak',
    stageTimeLeft: 120,
    stageTimerActive: true,
    gateActive: false,
    gateId: 0,
    gateName: '',
    gateTimeLeft: 60,
    gateObjective: '',
    activeArchetypes: STAGE_SPAWN_POOLS.STAGE_1.slice(),
    spawnCooldown: 2.5,
    maxActiveEnemies: 4,
    detailLevel: 2, // 1: LOW, 2: MEDIUM, 3: HIGH
    damageFrozen: false,
    gate1Locks: 0,
    gate3Code: '8412',
    gate3Input: '',
    pillars: [
      { id: 'pillar_1', name: 'Alpha (Utara)', heading: 0, x: 0, z: -14, sealed: false },
      { id: 'pillar_2', name: 'Beta (Timur)', heading: 90, x: 12, z: 2, sealed: false },
      { id: 'pillar_3', name: 'Gamma (Barat)', heading: 270, x: -12, z: 4, sealed: false },
    ],
    gate2CurrentTargetIdx: 0,
    failedBannerTimer: 0,
  };

  // Active monster entities list
  const activeMonsters = [];
  let pendingSpawnTimers = [];
  let pillarMeshes = [];

  // Compatibility single monster state for legacy access
  const primaryCompatState = {
    x: 4.5,
    z: -3.5,
    yaw: Math.PI * 0.75,
    hp: 180,
    maxHp: 180,
    alive: true,
    aiState: 'PATROL',
    hitFlash: 0,
  };

  // Helper fetch
  async function fetchBuffer(url) {
    try {
      const res = await fetch(url, { cache: 'no-cache' });
      if (!res || !res.ok) return null;
      const buf = await res.arrayBuffer();
      if (!buf || buf.byteLength < 16) return null;
      return buf;
    } catch {
      return null;
    }
  }

  function parseGlb(buffer) {
    return new Promise((resolve, reject) => {
      loader.parse(buffer.slice(0), '', resolve, reject);
    });
  }

  async function loadCoreTemplates() {
    try {
      const walkBuf = await fetchBuffer(`${modelsBaseUrl}${MONSTER_MODEL_FILES.walk}`);
      if (walkBuf) {
        const gltf = await parseGlb(walkBuf);
        templateGltfScene = gltf.scene;
        templateEmbeddedClips = Array.isArray(gltf.animations) ? gltf.animations : [];
        cachedWalkClip = selectPrimaryActionClip(templateEmbeddedClips);
      }
      const roarBuf = await fetchBuffer(`${modelsBaseUrl}${MONSTER_MODEL_FILES.roar}`);
      if (roarBuf) {
        const gltf = await parseGlb(roarBuf);
        cachedRoarClip = selectPrimaryActionClip(gltf.animations);
      }
      const clawBuf = await fetchBuffer(`${modelsBaseUrl}${MONSTER_MODEL_FILES.clawSwipe}`);
      if (clawBuf) {
        const gltf = await parseGlb(clawBuf);
        cachedClawClip = selectPrimaryActionClip(gltf.animations);
      }
      console.log('[DenzTacticalGate] Core monster templates & clips initialized.');
    } catch (e) {
      console.warn('[DenzTacticalGate] Warning loading core monster templates:', e);
    }
  }

  function isBossArchetype(archetype) {
    return archetype === 'lava-giant.glb' || archetype === 'storm-dragon.glb';
  }

  function buildMonsterActions(mixer, isBoss, embeddedClips = []) {
    const actions = {};
    if (!mixer) return actions;

    const addClip = (stateKey, clip, loopOnce = false) => {
      if (!clip) return;
      const action = mixer.clipAction(clip);
      if (loopOnce) {
        action.setLoop(THREE.LoopOnce, 1);
        action.clampWhenFinished = true;
      } else {
        action.setLoop(THREE.LoopRepeat, Infinity);
        action.clampWhenFinished = false;
      }
      actions[stateKey] = action;
    };

    if (isBoss) {
      addClip('idle', resolveMonsterClip(embeddedClips, 'idle', true));
      addClip('chase', resolveMonsterClip(embeddedClips, 'chase', true) || cachedWalkClip);
      addClip('slam', resolveMonsterClip(embeddedClips, 'slam', true) || cachedClawClip, true);
      addClip('roar', resolveMonsterClip(embeddedClips, 'roar', true) || cachedRoarClip, true);
      addClip('hit', resolveMonsterClip(embeddedClips, 'hit', true), true);
      addClip('death', resolveMonsterClip(embeddedClips, 'death', true), true);
    } else {
      addClip('idle', resolveMonsterClip(embeddedClips, 'idle', false));
      addClip('walk', resolveMonsterClip(embeddedClips, 'walk', false) || cachedWalkClip);
      addClip('attack', resolveMonsterClip(embeddedClips, 'attack', false) || cachedClawClip, true);
      addClip('hit', resolveMonsterClip(embeddedClips, 'hit', false), true);
      addClip('death', resolveMonsterClip(embeddedClips, 'death', false), true);
    }
    return actions;
  }

  function transitionMonsterAnimState(entity, nextState, fadeSec = 0.16) {
    if (!entity) return;
    const allowed = entity.isBoss ? MONSTER_ANIM_STATES.BOSS : MONSTER_ANIM_STATES.ZOMBIE;
    const normalized = String(nextState || '').toLowerCase();
    if (!allowed.includes(normalized)) return;
    if (entity.animState === 'death' && normalized !== 'death') return;

    const prevState = entity.animState;
    entity.animState = normalized;
    entity.aiState = normalized.toUpperCase();

    const nextAction = entity.actions ? entity.actions[normalized] : null;
    if (!entity.mixer || !nextAction) return;
    if (prevState === normalized && entity.activeAction === nextAction && normalized !== 'hit' && normalized !== 'attack' && normalized !== 'slam' && normalized !== 'roar') {
      return;
    }

    const isOneShot = normalized === 'attack' || normalized === 'slam' || normalized === 'roar' || normalized === 'hit' || normalized === 'death';
    nextAction.reset();
    nextAction.enabled = true;
    nextAction.setEffectiveWeight(1);
    if (isOneShot) {
      nextAction.setLoop(THREE.LoopOnce, 1);
      nextAction.clampWhenFinished = true;
    } else {
      nextAction.setLoop(THREE.LoopRepeat, Infinity);
      nextAction.clampWhenFinished = false;
    }
    nextAction.play();

    if (entity.activeAction && entity.activeAction !== nextAction) {
      entity.activeAction.crossFadeTo(nextAction, fadeSec, false);
    } else {
      nextAction.fadeIn(fadeSec);
    }
    entity.activeAction = nextAction;
  }

  // Cross-Stage Cleanup: Clean entities, remove meshes, clear timers
  function clearAllMonsters(removeFromScene = true) {
    pendingSpawnTimers.forEach((t) => clearTimeout(t));
    pendingSpawnTimers = [];

    for (const m of activeMonsters) {
      if (m.mixer) {
        m.mixer.stopAllAction();
      }
      m.animState = null;
      m.activeAction = null;
      m.animLockTimer = 0;
      m.deathTimer = 0;
      if (removeFromScene && m.root && m.root.parent) {
        m.root.parent.remove(m.root);
      }
      disposeHierarchy(m.root);
    }
    activeMonsters.length = 0;
    tacticalState.activeArchetypes = [];
    primaryCompatState.hp = 0;
    primaryCompatState.alive = false;
    primaryCompatState.aiState = 'IDLE';
    primaryCompatState.hitFlash = 0;
  }

  function disposeHierarchy(root) {
    if (!root) return;
    root.traverse((obj) => {
      if (obj.geometry && typeof obj.geometry.dispose === 'function') {
        obj.geometry.dispose();
      }
      if (obj.material) {
        const mats = Array.isArray(obj.material) ? obj.material : [obj.material];
        for (const mat of mats) {
          if (mat && typeof mat.dispose === 'function') mat.dispose();
        }
      }
    });
  }

  // Emit status to Android Bridge and HUD
  function broadcastTacticalStatus(failed = false, reason = '') {
    const payload = {
      stageId: tacticalState.stageId,
      stageName: tacticalState.stageName,
      stageTimeLeft: Math.ceil(tacticalState.stageTimeLeft),
      gateActive: tacticalState.gateActive,
      gateId: tacticalState.gateId,
      gateName: tacticalState.gateName,
      gateTimeLeft: Math.ceil(tacticalState.gateTimeLeft),
      gateProgress:
        tacticalState.gateId === 1
          ? `${tacticalState.gate1Locks}/3`
          : tacticalState.gateId === 2
          ? `${tacticalState.gate2CurrentTargetIdx}/3`
          : tacticalState.gateId === 3
          ? `${tacticalState.gate3Input.length}/4`
          : '',
      activeArchetypes: tacticalState.activeArchetypes.slice(),
      activeMonsterCount: activeMonsters.length,
      damageFrozen: tacticalState.damageFrozen,
      failed,
      reason,
      radarClue: tacticalState.gate3Code,
      message: failed
        ? 'Tantangan Gerbang Gagal! Reset penuh ke Stage 1.'
        : tacticalState.gateActive
        ? `[GERBANG ${tacticalState.gateId}] ${tacticalState.gateName} (${Math.ceil(tacticalState.gateTimeLeft)}s)`
        : `[STAGE ${tacticalState.stageId}] ${tacticalState.stageName}`,
    };

    onTacticalUpdate(payload);
    updateHtmlHud(payload);
  }

  // HTML Overlay & HUD DOM updates
  function updateHtmlHud(payload) {
    const hud = document.getElementById('tacticalGateHud');
    const stagePill = document.getElementById('hudStageTitle');
    const timerPill = document.getElementById('hudGateTimer');
    const objText = document.getElementById('hudObjectiveText');
    const modal = document.getElementById('tacticalGateModal');

    if (hud) {
      hud.classList.remove('hidden');
      if (stagePill) {
        stagePill.textContent = payload.gateActive
          ? `GERBANG ${payload.gateId}: ${payload.gateName}`
          : `STAGE ${payload.stageId}: ${payload.stageName.toUpperCase()}`;
      }
      if (timerPill) {
        if (payload.gateActive) {
          timerPill.classList.remove('hidden');
          timerPill.textContent = `⏱️ ${payload.gateTimeLeft}s`;
        } else {
          timerPill.classList.add('hidden');
        }
      }
      if (objText) {
        objText.textContent = payload.message;
      }
    }

    if (modal) {
      if (payload.gateActive && (payload.gateId === 1 || payload.gateId === 3)) {
        modal.classList.remove('hidden');
        const badge = document.getElementById('gateBadge');
        const timer = document.getElementById('gateTimerPill');
        const title = document.getElementById('gateTitle');
        const sub = document.getElementById('gateSubtitle');
        const g1 = document.getElementById('gate1RadarGame');
        const g3 = document.getElementById('gate3CipherGame');

        if (badge) badge.textContent = `GERBANG ${payload.gateId}`;
        if (timer) timer.textContent = `⏱️ ${payload.gateTimeLeft}s`;

        if (payload.gateId === 1) {
          if (title) title.textContent = 'KALIBRASI SINYAL RADAR';
          if (sub) sub.textContent = 'Kunci sinyal saat jarum tepat di zona hijau (3x berturut-turut)';
          if (g1) g1.classList.remove('hidden');
          if (g3) g3.classList.add('hidden');
        } else if (payload.gateId === 3) {
          if (title) title.textContent = 'SANDI KOORDINAT BADAI';
          if (sub) sub.textContent = 'Masukkan 4-digit kode frekuensi dari petunjuk radar';
          if (g1) g1.classList.add('hidden');
          if (g3) g3.classList.remove('hidden');
          const clue = document.getElementById('cipherRadarClueText');
          if (clue) clue.textContent = `${payload.radarClue} MHz`;
        }
      } else {
        modal.classList.add('hidden');
      }
    }
  }

  // HARD FAIL RULE:
  // Gagal atau habis 60 detik di Gate manapun -> reset penuh ke Stage 1
  function triggerHardFail(reason = 'TIMEOUT_GATE') {
    console.log(
      `[DenzTacticalGate] HARD RESET TO STAGE 1: stageId=1 activeArchetypes=${JSON.stringify(STAGE_SPAWN_POOLS.STAGE_1)} reason=${reason}`
    );

    clearAllMonsters(true);
    clearMonolithPillars();

    tacticalState.stageId = 1;
    tacticalState.stageName = 'Stage 1: Zombie Outbreak';
    tacticalState.stageTimeLeft = 120;
    tacticalState.stageTimerActive = true;
    tacticalState.gateActive = false;
    tacticalState.gateId = 0;
    tacticalState.gateName = '';
    tacticalState.gateTimeLeft = 60;
    tacticalState.damageFrozen = false;
    tacticalState.gate1Locks = 0;
    tacticalState.gate3Input = '';
    tacticalState.activeArchetypes = STAGE_SPAWN_POOLS.STAGE_1.slice();

    const failNotice = document.getElementById('gateFailNotice');
    if (failNotice) {
      failNotice.classList.remove('hidden');
      setTimeout(() => failNotice.classList.add('hidden'), 3500);
    }

    broadcastTacticalStatus(true, reason);
    spawnInitialWaveForCurrentStage();
  }

  // TRANSITION TO GATE
  function enterGate(gateId) {
    tacticalState.gateActive = true;
    tacticalState.gateId = gateId;
    tacticalState.gateTimeLeft = 60;
    tacticalState.stageTimerActive = false;

    if (gateId === 1) {
      tacticalState.gateName = 'Kalibrasi Sinyal Radar';
      tacticalState.damageFrozen = true;
      tacticalState.gate1Locks = 0;
      updateGate1UiProgress();
    } else if (gateId === 2) {
      tacticalState.gateName = 'Segel 3 Pilar Monolit';
      tacticalState.damageFrozen = false;
      // Arena tetap aktif tanpa spawn baru; kurangi ancaman musuh sisa
      for (const m of activeMonsters) {
        m.speed *= 0.22;
        m.damage = 0;
      }
      spawnMonolithPillars();
    } else if (gateId === 3) {
      tacticalState.gateName = 'Sandi Koordinat Badai';
      tacticalState.damageFrozen = true;
      tacticalState.gate3Code = String(1000 + Math.floor(Math.random() * 8999));
      tacticalState.gate3Input = '';
      updateGate3UiCode();
    }

    console.log(`[DenzTacticalGate] Enter Gate ${gateId}: ${tacticalState.gateName} (60s limit)`);
    broadcastTacticalStatus(false, `ENTER_GATE_${gateId}`);
  }

  // TRANSITION TO STAGE
  function enterStage(stageId) {
    clearAllMonsters(true);
    clearMonolithPillars();

    tacticalState.stageId = stageId;
    tacticalState.gateActive = false;
    tacticalState.gateId = 0;
    tacticalState.gateTimeLeft = 60;
    tacticalState.damageFrozen = false;
    tacticalState.stageTimerActive = true;

    if (stageId === 2) {
      tacticalState.stageName = 'Stage 2: Golem & Bog Invasion';
      tacticalState.stageTimeLeft = 90;
      tacticalState.activeArchetypes = STAGE_SPAWN_POOLS.STAGE_2.slice();
    } else if (stageId === 3) {
      tacticalState.stageName = 'Stage 3: Lava Giant Boss';
      tacticalState.stageTimeLeft = 140;
      tacticalState.activeArchetypes = ['lava-giant.glb', 'horned-demon.glb'];
    } else if (stageId === 4) {
      tacticalState.stageName = 'Stage 4: Aerial Storm Dragon';
      tacticalState.stageTimeLeft = 160;
      tacticalState.activeArchetypes = STAGE_SPAWN_POOLS.STAGE_4.slice();
    } else if (stageId === 5) {
      tacticalState.stageName = 'Stage 5: Endless Survival';
      tacticalState.stageTimeLeft = 9999;
      tacticalState.activeArchetypes = STAGE_SPAWN_POOLS.STAGE_5.slice();
    } else {
      tacticalState.stageName = 'Stage 1: Zombie Outbreak';
      tacticalState.stageTimeLeft = 120;
      tacticalState.activeArchetypes = STAGE_SPAWN_POOLS.STAGE_1.slice();
    }

    console.log(
      `[DenzTacticalGate] Stage Transition: stageId=${stageId} activeArchetypes=${JSON.stringify(tacticalState.activeArchetypes)}`
    );

    broadcastTacticalStatus(false, `STAGE_TRANSITION_${stageId}`);
    spawnInitialWaveForCurrentStage();
  }

  // MONOLITH PILLARS (GATE 2)
  function clearMonolithPillars() {
    for (const p of pillarMeshes) {
      if (p.root && p.root.parent) p.root.parent.remove(p.root);
      disposeHierarchy(p.root);
    }
    pillarMeshes = [];
    tacticalState.gate2CurrentTargetIdx = 0;
  }

  function spawnMonolithPillars() {
    clearMonolithPillars();
    tacticalState.pillars.forEach((p, idx) => {
      p.sealed = false;
      const group = new THREE.Group();
      group.name = `MonolithPillar_${idx}`;
      group.position.set(p.x, 0, p.z);

      // Obelisk stone
      const stoneMat = new THREE.MeshStandardMaterial({ color: 0x2b3842, roughness: 0.85, metalness: 0.2 });
      const obelisk = new THREE.Mesh(new THREE.BoxGeometry(1.2, 4.4, 1.2), stoneMat);
      obelisk.position.y = 2.2;
      obelisk.castShadow = true;
      obelisk.receiveShadow = true;
      group.add(obelisk);

      // Glowing rune rings
      const runeMat = new THREE.MeshBasicMaterial({
        color: idx === 0 ? 0x2de39d : 0x00e5ff,
        side: THREE.DoubleSide,
      });
      const ring = new THREE.Mesh(new THREE.TorusGeometry(1.05, 0.08, 8, 28), runeMat);
      ring.rotation.x = Math.PI / 2;
      ring.position.y = 2.4;
      group.add(ring);

      // Vertical beacon of light
      const beaconMat = new THREE.MeshBasicMaterial({
        color: idx === 0 ? 0x2de39d : 0x00e5ff,
        transparent: true,
        opacity: 0.45,
        depthWrite: false,
        blending: THREE.AdditiveBlending,
      });
      const beacon = new THREE.Mesh(new THREE.CylinderGeometry(0.35, 1.2, 28, 16), beaconMat);
      beacon.position.y = 14;
      group.add(beacon);

      pillarsGroup.add(group);
      pillarMeshes.push({
        idx,
        spec: p,
        root: group,
        obelisk,
        ring,
        beacon,
        runeMat,
        beaconMat,
      });
    });
  }

  function updatePillarVisuals() {
    pillarMeshes.forEach((p, i) => {
      const isTarget = i === tacticalState.gate2CurrentTargetIdx;
      const isSealed = p.spec.sealed;
      const col = isSealed ? 0x2de39d : (isTarget ? 0xffd166 : 0x00e5ff);
      p.runeMat.color.setHex(col);
      p.beaconMat.color.setHex(col);
      p.beaconMat.opacity = isSealed ? 0.75 : (isTarget ? 0.65 : 0.25);
      p.ring.rotation.z += 0.02;
    });
  }

  function interactPillar(pillarIndex) {
    if (tacticalState.gateId !== 2 || !tacticalState.gateActive) return false;
    if (pillarIndex === tacticalState.gate2CurrentTargetIdx) {
      tacticalState.pillars[pillarIndex].sealed = true;
      tacticalState.gate2CurrentTargetIdx++;
      console.log(`[DenzTacticalGate] Pillar ${pillarIndex + 1} sealed! Target next: ${tacticalState.gate2CurrentTargetIdx + 1}`);

      if (tacticalState.gate2CurrentTargetIdx >= 3) {
        console.log('[DenzTacticalGate] Gate 2 Completed! 3 Monolith Pillars Sealed.');
        enterStage(3);
        return true;
      }
      broadcastTacticalStatus(false, 'PILLAR_SEALED');
      return true;
    } else {
      // Wrong sequence warning
      console.warn(`[DenzTacticalGate] Wrong pillar order! Required: ${tacticalState.gate2CurrentTargetIdx + 1}, Hit: ${pillarIndex + 1}`);
      return false;
    }
  }

  // GATE 1 RADAR UI MINIGAME
  let sweepPos = 0;
  let sweepDir = 1;
  function updateGate1UiProgress() {
    const l1 = document.getElementById('lockInd1');
    const l2 = document.getElementById('lockInd2');
    const l3 = document.getElementById('lockInd3');
    if (l1) l1.className = `lock-indicator ${tacticalState.gate1Locks >= 1 ? 'locked' : ''}`;
    if (l2) l2.className = `lock-indicator ${tacticalState.gate1Locks >= 2 ? 'locked' : ''}`;
    if (l3) l3.className = `lock-indicator ${tacticalState.gate1Locks >= 3 ? 'locked' : ''}`;
  }

  function handleGate1LockTap() {
    if (tacticalState.gateId !== 1 || !tacticalState.gateActive) return;
    // Green zone is between 36% and 64%
    if (sweepPos >= 36 && sweepPos <= 64) {
      tacticalState.gate1Locks++;
      updateGate1UiProgress();
      if (tacticalState.gate1Locks >= 3) {
        console.log('[DenzTacticalGate] Gate 1 Completed: Radar Signal Calibrated!');
        enterStage(2);
      } else {
        broadcastTacticalStatus(false, 'GATE1_LOCK_SUCCESS');
      }
    } else {
      console.log('[DenzTacticalGate] Gate 1 Lock Missed outside green zone.');
    }
  }

  // GATE 3 CIPHER MINIGAME
  function updateGate3UiCode() {
    for (let i = 0; i < 4; i++) {
      const el = document.getElementById(`codeDigit${i}`);
      if (el) {
        el.textContent = tacticalState.gate3Input[i] || '-';
      }
    }
  }

  function handleGate3Keypad(val) {
    if (tacticalState.gateId !== 3 || !tacticalState.gateActive) return;
    if (val === 'CLEAR') {
      tacticalState.gate3Input = '';
      updateGate3UiCode();
      return;
    }
    if (val === 'SUBMIT') {
      if (tacticalState.gate3Input === tacticalState.gate3Code) {
        console.log('[DenzTacticalGate] Gate 3 Completed: Storm Coordinates Verified!');
        enterStage(4);
      } else {
        console.warn('[DenzTacticalGate] Gate 3 Code Incorrect!');
        tacticalState.gate3Input = '';
        updateGate3UiCode();
      }
      return;
    }
    if (tacticalState.gate3Input.length < 4) {
      tacticalState.gate3Input += val;
      updateGate3UiCode();
    }
  }

  // Attach DOM listeners safely once DOM is ready
  function initDomControls() {
    const btnLock = document.getElementById('btnRadarLock');
    if (btnLock) {
      btnLock.addEventListener('click', handleGate1LockTap);
      btnLock.addEventListener('pointerdown', (e) => {
        e.stopPropagation();
        handleGate1LockTap();
      });
    }
    const btnClear = document.getElementById('btnCipherClear');
    if (btnClear) btnClear.addEventListener('click', () => handleGate3Keypad('CLEAR'));
    const btnSub = document.getElementById('btnCipherSubmit');
    if (btnSub) btnSub.addEventListener('click', () => handleGate3Keypad('SUBMIT'));

    document.querySelectorAll('.keypad-btn[data-val]').forEach((btn) => {
      btn.addEventListener('click', () => handleGate3Keypad(btn.getAttribute('data-val')));
    });
  }

  // SPAWNING SYSTEM
  function createEntityMesh(archetype) {
    const spec = ARCHETYPE_SPECS[archetype] || ARCHETYPE_SPECS['zombie-walker.glb'];
    const root = new THREE.Group();
    root.name = `Entity_${archetype}`;

    if (archetype === 'storm-dragon.glb') {
      // Procedural Flying Dragon / Wyvern
      const bodyMat = new THREE.MeshStandardMaterial({
        color: spec.color,
        emissive: spec.emissive,
        emissiveIntensity: spec.emissiveIntensity || 1.2,
        roughness: 0.4,
        metalness: 0.5,
      });
      const body = new THREE.Mesh(new THREE.ConeGeometry(0.85, 3.8, 8), bodyMat);
      body.rotation.x = Math.PI / 2;
      body.castShadow = true;
      root.add(body);

      const wingMat = new THREE.MeshStandardMaterial({
        color: 0x0f2744,
        emissive: 0x00e5ff,
        emissiveIntensity: 0.8,
        side: THREE.DoubleSide,
      });
      const leftWing = new THREE.Mesh(new THREE.PlaneGeometry(3.6, 1.8), wingMat);
      leftWing.name = 'LeftWing';
      leftWing.position.set(-1.8, 0.4, 0);
      leftWing.rotation.x = Math.PI / 2;
      const rightWing = new THREE.Mesh(new THREE.PlaneGeometry(3.6, 1.8), wingMat);
      rightWing.name = 'RightWing';
      rightWing.position.set(1.8, 0.4, 0);
      rightWing.rotation.x = Math.PI / 2;
      root.add(leftWing, rightWing);
      root.scale.setScalar(spec.scale);
      return { root, mixer: null, actions: {}, isBoss: true, isDragon: true, leftWing, rightWing };
    }

    if (templateGltfScene) {
      const clone = templateGltfScene.clone(true);
      clone.traverse((child) => {
        if (child.isMesh && child.material) {
          child.castShadow = true;
          child.receiveShadow = true;
          const mat = child.material.clone();
          mat.color.setHex(spec.color);
          if (mat.emissive) {
            mat.emissive.setHex(spec.emissive);
            mat.emissiveIntensity = spec.emissiveIntensity || 0.4;
          }
          child.material = mat;
        }
      });
      clone.scale.setScalar(spec.scale);
      root.add(clone);

      const isBoss = isBossArchetype(archetype);
      const mixer = new THREE.AnimationMixer(clone);
      const actions = buildMonsterActions(mixer, isBoss, templateEmbeddedClips);
      return { root, mixer, actions, isBoss, isDragon: false };
    }

    // Procedural Fallback Mesh
    const mat = new THREE.MeshStandardMaterial({
      color: spec.color,
      emissive: spec.emissive,
      roughness: 0.65,
    });
    const fallbackMesh = new THREE.Mesh(new THREE.DodecahedronGeometry(0.85, 1), mat);
    fallbackMesh.position.y = 0.85;
    fallbackMesh.castShadow = true;
    root.add(fallbackMesh);
    root.scale.setScalar(spec.scale);
    return { root, mixer: null, actions: {}, isBoss: isBossArchetype(archetype), isDragon: false };
  }

  function spawnEntity(archetype, x, z) {
    const spec = ARCHETYPE_SPECS[archetype] || ARCHETYPE_SPECS['zombie-walker.glb'];
    const { root, mixer, actions, isBoss, isDragon, leftWing, rightWing } = createEntityMesh(archetype);
    root.position.set(x, spec.flightHeight, z);
    masterGroup.add(root);

    const resolvedIsBoss = Boolean(isBoss || isBossArchetype(archetype));
    const entity = {
      id: `m_${Date.now()}_${Math.random().toString(36).substr(2, 4)}`,
      archetype,
      spec,
      root,
      mixer,
      actions: actions || {},
      activeAction: null,
      isBoss: resolvedIsBoss,
      isDragon: Boolean(isDragon),
      leftWing,
      rightWing,
      x,
      z,
      yaw: 0,
      hp: spec.maxHp,
      maxHp: spec.maxHp,
      speed: spec.speed,
      damage: spec.damage,
      aiState: resolvedIsBoss ? 'CHASE' : 'WALK',
      animState: resolvedIsBoss ? 'chase' : 'walk',
      animLockTimer: 0,
      deathTimer: 0,
      roarCooldown: resolvedIsBoss ? 6.5 : 0,
      hitFlash: 0,
      attackCooldown: 1.0,
      wingPhase: 0,
    };
    transitionMonsterAnimState(entity, entity.isBoss ? 'chase' : 'walk', 0.12);
    activeMonsters.push(entity);
    return entity;
  }

  function spawnInitialWaveForCurrentStage() {
    const pool = tacticalState.activeArchetypes;
    if (!pool || pool.length === 0) return;

    if (tacticalState.stageId === 3) {
      // Boss Lava Giant + limited adds Horned Demon
      spawnEntity('lava-giant.glb', 0, -10);
      const addCount = tacticalState.detailLevel <= 1 ? 0 : (tacticalState.detailLevel === 2 ? 1 : 2);
      for (let i = 0; i < addCount; i++) {
        const angle = (i + 1) * Math.PI * 0.5;
        spawnEntity('horned-demon.glb', Math.cos(angle) * 7.5, Math.sin(angle) * 7.5 - 10);
      }
    } else if (tacticalState.stageId === 4) {
      // Aerial Boss Storm Dragon
      spawnEntity('storm-dragon.glb', 0, -12);
    } else {
      const count = Math.min(3, pool.length);
      for (let i = 0; i < count; i++) {
        const arch = pool[i % pool.length];
        const angle = (i / count) * Math.PI * 2 + Math.random() * 0.5;
        const dist = 9.0 + Math.random() * 4.0;
        spawnEntity(arch, Math.sin(angle) * dist, Math.cos(angle) * dist);
      }
    }
  }

  // Periodic Spawner
  function checkAndSpawnNextWave(dt) {
    if (tacticalState.gateActive) return; // No regular spawns while gate is active
    if (tacticalState.stageId === 3 || tacticalState.stageId === 4) return; // Boss stages handled upon kill

    tacticalState.spawnCooldown -= dt;
    if (tacticalState.spawnCooldown <= 0) {
      tacticalState.spawnCooldown = 8.5;
      const pool = tacticalState.activeArchetypes;
      if (pool.length > 0 && activeMonsters.length < tacticalState.maxActiveEnemies) {
        const arch = pool[Math.floor(Math.random() * pool.length)];
        const angle = Math.random() * Math.PI * 2;
        const dist = 12.0 + Math.random() * 5.0;
        spawnEntity(arch, Math.sin(angle) * dist, Math.cos(angle) * dist);
      }
    }
  }

  function finalizeEntityDeath(entity) {
    if (entity.mixer) entity.mixer.stopAllAction();
    if (entity.root && entity.root.parent) {
      entity.root.parent.remove(entity.root);
    }
    disposeHierarchy(entity.root);
    const idx = activeMonsters.indexOf(entity);
    if (idx !== -1) activeMonsters.splice(idx, 1);

    // Stage completion trigger for boss fights
    if (entity.archetype === 'lava-giant.glb' && tacticalState.stageId === 3) {
      console.log('[DenzTacticalGate] Lava Giant Boss Defeated! Advancing to Gate 3.');
      enterGate(3);
    } else if (entity.archetype === 'storm-dragon.glb' && tacticalState.stageId === 4) {
      console.log('[DenzTacticalGate] Storm Dragon Defeated! Advancing to Stage 5 Endless.');
      enterStage(5);
    }
  }

  // Damage application
  function applyDamageToEntity(entity, damage) {
    if (!entity || entity.animState === 'death') return;
    entity.hp = Math.max(0, entity.hp - damage);
    entity.hitFlash = 0.28;

    if (entity.hp <= 0) {
      console.log(`[DenzTacticalGate] Defeated ${entity.archetype} (${entity.spec.name})`);
      transitionMonsterAnimState(entity, 'death', 0.12);
      const deathAction = entity.actions && entity.actions.death;
      if (deathAction) {
        const clip = typeof deathAction.getClip === 'function' ? deathAction.getClip() : null;
        const rawDur = clip && Number.isFinite(clip.duration) ? clip.duration : 0.9;
        entity.deathTimer = Math.max(0.4, Math.min(2.5, rawDur));
      } else {
        finalizeEntityDeath(entity);
      }
      return;
    }

    entity.animLockTimer = 0.35;
    transitionMonsterAnimState(entity, 'hit', 0.08);
  }

  // Main update loop
  function update(dt, playerState, env) {
    const px = playerState ? playerState.x : 0;
    const pz = playerState ? playerState.z : 5;
    const playerAlive = !playerState || !playerState.isDead;

    // Tactical Gate sweep needle animation (Gate 1)
    if (tacticalState.gateActive && tacticalState.gateId === 1) {
      sweepPos += sweepDir * dt * 92;
      if (sweepPos > 96) { sweepPos = 96; sweepDir = -1; }
      if (sweepPos < 4) { sweepPos = 4; sweepDir = 1; }
      const needle = document.getElementById('radarSweepNeedle');
      if (needle) needle.style.left = `${sweepPos}%`;
    }

    // Gate countdown timer
    if (tacticalState.gateActive) {
      tacticalState.gateTimeLeft = Math.max(0, tacticalState.gateTimeLeft - dt);
      if (tacticalState.gateTimeLeft <= 0) {
        triggerHardFail('TIMEOUT_GATE');
        return;
      }
    } else if (tacticalState.stageTimerActive && tacticalState.stageTimeLeft < 9000) {
      tacticalState.stageTimeLeft = Math.max(0, tacticalState.stageTimeLeft - dt);
      if (tacticalState.stageTimeLeft <= 0) {
        if (tacticalState.stageId === 1) enterGate(1);
        else if (tacticalState.stageId === 2) enterGate(2);
      }
    }

    // Spawn check
    checkAndSpawnNextWave(dt);

    // Gate 2 Pillar animations
    if (tacticalState.gateId === 2) {
      updatePillarVisuals();
    }

    // Update active monsters
    for (let i = activeMonsters.length - 1; i >= 0; i--) {
      const m = activeMonsters[i];
      if (m.animState === 'death') {
        if (m.mixer) m.mixer.update(dt);
        m.deathTimer = Number.isFinite(m.deathTimer) ? Math.max(0, m.deathTimer - dt) : 0;
        if (m.deathTimer <= 0) {
          finalizeEntityDeath(m);
        }
        continue;
      }

      if (m.hitFlash > 0) m.hitFlash = Math.max(0, m.hitFlash - dt);
      if (m.attackCooldown > 0) m.attackCooldown = Math.max(0, m.attackCooldown - dt);
      if (m.animLockTimer > 0) m.animLockTimer = Math.max(0, m.animLockTimer - dt);
      if (m.isBoss && m.roarCooldown > 0) m.roarCooldown = Math.max(0, m.roarCooldown - dt);

      const dx = px - m.x;
      const dz = pz - m.z;
      const dist = Math.hypot(dx, dz);

      if (dist > 0.05) {
        m.yaw = Math.atan2(dx, dz);
      }

      // Movement & Flight
      let isMoving = false;
      if (playerAlive && dist > m.spec.attackRange && m.animLockTimer <= 0) {
        const step = m.speed * dt;
        m.x += (dx / dist) * Math.min(step, dist - m.spec.attackRange * 0.85);
        m.z += (dz / dist) * Math.min(step, dist - m.spec.attackRange * 0.85);
        isMoving = true;
      }

      // Boss roar trigger periodically at mid-range
      if (m.isBoss && playerAlive && m.animLockTimer <= 0 && m.roarCooldown <= 0 && dist > m.spec.attackRange && dist <= 16) {
        m.roarCooldown = 12.0;
        m.animLockTimer = 1.1;
        transitionMonsterAnimState(m, 'roar', 0.16);
        onRoar({ x: m.x, z: m.z });
      }

      // Dragon wing flapping & flight height
      let gy = 0;
      if (env && typeof env.getGroundY === 'function') {
        gy = env.getGroundY(m.x, m.z);
      }
      let targetY = gy;
      if (m.isDragon) {
        m.wingPhase += dt * 6.5;
        const flap = Math.sin(m.wingPhase) * 0.45;
        if (m.leftWing) m.leftWing.rotation.y = flap;
        if (m.rightWing) m.rightWing.rotation.y = -flap;
        targetY = gy + m.spec.flightHeight + Math.sin(m.wingPhase * 0.5) * 0.4;
      }

      m.root.position.set(m.x, targetY, m.z);
      m.root.rotation.y = m.yaw;

      // Attack player check (only if damage is NOT frozen)
      if (playerAlive && dist <= m.spec.attackRange && m.attackCooldown <= 0) {
        m.attackCooldown = 2.0;
        m.animLockTimer = 0.65;
        transitionMonsterAnimState(m, m.isBoss ? 'slam' : 'attack', 0.1);
        if (!tacticalState.damageFrozen && m.damage > 0) {
          onClawHit({ damage: m.damage, distance: dist });
        }
      } else if (m.animLockTimer <= 0) {
        const moveState = m.isBoss ? 'chase' : 'walk';
        transitionMonsterAnimState(m, isMoving ? moveState : 'idle', 0.2);
      }

      if (m.mixer) m.mixer.update(dt);
    }

    // Sync primary monster state for backward compatibility
    if (activeMonsters.length > 0) {
      const p = activeMonsters[0];
      primaryCompatState.x = p.x;
      primaryCompatState.z = p.z;
      primaryCompatState.yaw = p.yaw;
      primaryCompatState.hp = p.hp;
      primaryCompatState.maxHp = p.maxHp;
      primaryCompatState.alive = p.hp > 0;
      primaryCompatState.aiState = p.aiState;
      primaryCompatState.hitFlash = p.hitFlash;
    }

    broadcastTacticalStatus();
  }

  // Hit & Interaction Handlers
  function getRayTargets() {
    const list = [];
    for (const m of activeMonsters) {
      if (m.root && m.animState !== 'death') list.push(m.root);
    }
    if (tacticalState.gateId === 2) {
      for (const p of pillarMeshes) {
        if (p.root) list.push(p.root);
      }
    }
    return list;
  }

  function handleRaycastHit(hitEntry, weaponType, damage = 24) {
    if (!hitEntry || !hitEntry.object) return false;
    let curr = hitEntry.object;

    // Check if monolith pillar was hit
    while (curr) {
      if (curr.name && curr.name.startsWith('MonolithPillar_')) {
        const pIdx = parseInt(curr.name.split('_')[1], 10);
        return interactPillar(pIdx);
      }
      for (const m of activeMonsters) {
        if (m.root === curr && m.animState !== 'death') {
          applyDamageToEntity(m, damage);
          return true;
        }
      }
      curr = curr.parent;
    }
    return false;
  }

  function handleInteract(playerPos) {
    if (tacticalState.gateId !== 2 || !tacticalState.gateActive) return false;
    const px = playerPos ? playerPos.x : 0;
    const pz = playerPos ? playerPos.z : 0;

    let nearestIdx = -1;
    let nearestDist = 999;
    tacticalState.pillars.forEach((p, idx) => {
      const d = Math.hypot(p.x - px, p.z - pz);
      if (d < nearestDist) {
        nearestDist = d;
        nearestIdx = idx;
      }
    });

    if (nearestIdx !== -1 && nearestDist <= 4.2) {
      return interactPillar(nearestIdx);
    }
    return false;
  }

  function handleMeleeHit(playerPos, damage = 35) {
    const px = playerPos ? playerPos.x : 0;
    const pz = playerPos ? playerPos.z : 0;
    let hitAny = false;

    for (const m of activeMonsters) {
      if (m.animState === 'death') continue;
      const d = Math.hypot(m.x - px, m.z - pz);
      if (d <= 3.4) {
        applyDamageToEntity(m, damage);
        hitAny = true;
      }
    }
    if (tacticalState.gateId === 2) {
      tacticalState.pillars.forEach((p, idx) => {
        const d = Math.hypot(p.x - px, p.z - pz);
        if (d <= 3.6) {
          interactPillar(idx);
          hitAny = true;
        }
      });
    }
    return hitAny;
  }

  function handleAoEExplosion(centerPos, radius = 6.5, damage = 45) {
    const cx = centerPos ? centerPos.x : 0;
    const cz = centerPos ? centerPos.z : 0;
    let hitAny = false;

    for (const m of activeMonsters) {
      if (m.animState === 'death') continue;
      const d = Math.hypot(m.x - cx, m.z - cz);
      if (d <= radius) {
        applyDamageToEntity(m, damage);
        hitAny = true;
      }
    }
    return hitAny;
  }

  // Initialize
  async function init() {
    await loadCoreTemplates();
    initDomControls();
    spawnInitialWaveForCurrentStage();
    broadcastTacticalStatus();
    onStatus({ rigReady: true, archetypes: tacticalState.activeArchetypes });
  }

  return {
    root: masterGroup,
    state: primaryCompatState,
    tacticalState,
    init,
    update,
    getRayTargets,
    handleRaycastHit,
    handleInteract,
    onMeleeHit: handleMeleeHit,
    onNovaSkill: handleMeleeHit,
    onGrenadeExplosion: handleAoEExplosion,
    isDamageFrozen: () => tacticalState.damageFrozen,
    flashHit: (duration = 0.25) => {
      if (activeMonsters.length > 0) {
        applyDamageToEntity(activeMonsters[0], 25);
      }
    },
    setHp: (hp) => {
      if (activeMonsters.length === 0) return;
      const target = activeMonsters[0];
      const nextHp = Math.max(0, Number.isFinite(hp) ? hp : 0);
      if (nextHp <= 0) {
        target.hp = Math.max(target.hp, 1);
        applyDamageToEntity(target, target.hp);
        return;
      }
      target.hp = Math.min(target.maxHp, nextHp);
      if (target.animState === 'death') {
        target.animState = null;
        target.activeAction = null;
        target.deathTimer = 0;
        target.animLockTimer = 0;
        transitionMonsterAnimState(target, target.isBoss ? 'chase' : 'walk', 0.12);
      }
    },
    triggerRoar: () => {
      const boss = activeMonsters.find((m) => m.isBoss && m.hp > 0 && m.animState !== 'death');
      if (boss) {
        boss.animLockTimer = 1.0;
        transitionMonsterAnimState(boss, 'roar', 0.14);
      }
      onRoar({ x: primaryCompatState.x, z: primaryCompatState.z });
    },
    triggerClawAttack: () => {
      const attacker = activeMonsters.find((m) => m.hp > 0 && m.animState !== 'death');
      if (attacker) {
        attacker.animLockTimer = 0.65;
        transitionMonsterAnimState(attacker, attacker.isBoss ? 'slam' : 'attack', 0.1);
      }
    },
    getMonsterAnimationStates: () => ({
      zombie: [...MONSTER_ANIM_STATES.ZOMBIE],
      boss: [...MONSTER_ANIM_STATES.BOSS],
    }),
    getStatus: () => ({
      ...primaryCompatState,
      tacticalStage: tacticalState.stageId,
      gateActive: tacticalState.gateActive,
      gateId: tacticalState.gateId,
      activeArchetypes: tacticalState.activeArchetypes,
    }),
    setGraphicsQuality: (q) => {
      const level = q === 'LOW' ? 1 : (q === 'HIGH' ? 3 : 2);
      tacticalState.detailLevel = level;
      tacticalState.maxActiveEnemies = level === 1 ? 2 : (level === 3 ? 4 : 3);
    },
    solveCurrentGate: () => {
      if (tacticalState.gateId === 1) enterStage(2);
      else if (tacticalState.gateId === 2) enterStage(3);
      else if (tacticalState.gateId === 3) enterStage(4);
    },
    resetToStage1: (reason = 'USER_MANUAL_RESET') => triggerHardFail(reason),
  };
}
