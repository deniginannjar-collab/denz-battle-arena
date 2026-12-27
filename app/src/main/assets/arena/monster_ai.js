import * as THREE from 'three';
import { selectPrimaryActionClip } from './anim_retarget.js';

export const MONSTER_MODEL_FILES = {
  walk: 'monster_zombie_walk.glb',
  roar: 'monster_roar.glb',
  clawSwipe: 'monster_claw_swipe.glb',
};

export function createMonsterController(scene, loader, modelsBaseUrl, callbacks = {}) {
  const onRoar = typeof callbacks.onRoar === 'function' ? callbacks.onRoar : () => {};
  const onClawHit = typeof callbacks.onClawHit === 'function' ? callbacks.onClawHit : () => {};
  const onStatus = typeof callbacks.onStatus === 'function' ? callbacks.onStatus : () => {};

  const monsterGroup = new THREE.Group();
  monsterGroup.name = 'MonsterRoot';
  monsterGroup.position.set(4.5, 0, -3.5);
  scene.add(monsterGroup);

  const fallbackMat = new THREE.MeshStandardMaterial({ color: 0x45a85f, roughness: 0.7 });
  const fallbackMesh = new THREE.Mesh(new THREE.DodecahedronGeometry(0.95, 1), fallbackMat);
  fallbackMesh.name = 'MonsterFallbackMesh';
  fallbackMesh.position.set(0, 0.95, 0);
  fallbackMesh.castShadow = true;
  fallbackMesh.receiveShadow = true;
  monsterGroup.add(fallbackMesh);

  // Roar shockwave visual ring
  const roarRingMat = new THREE.MeshBasicMaterial({
    color: 0xff3b6b,
    side: THREE.DoubleSide,
    transparent: true,
    opacity: 0.0,
    depthWrite: false,
  });
  const roarRing = new THREE.Mesh(new THREE.RingGeometry(0.45, 0.75, 28), roarRingMat);
  roarRing.rotation.x = -Math.PI / 2;
  roarRing.position.y = 0.06;
  roarRing.visible = false;
  monsterGroup.add(roarRing);

  const monsterState = {
    x: 4.5,
    z: -3.5,
    yaw: Math.PI * 0.75,
    hp: 180,
    maxHp: 180,
    alive: true,
    aiState: 'PATROL', // PATROL | ROAR | CHASE | ATTACK
    stateTimer: 0,
    attackCooldown: 0,
    roarCooldown: 0,
    clawImpactSent: false,
    hitFlash: 0,
    patrolIdx: 0,
    rigReady: false,
    activeClip: null,
    loadedClips: [],
  };

  const patrolPoints = [
    new THREE.Vector2(4.5, -3.5),
    new THREE.Vector2(8.5, -7.5),
    new THREE.Vector2(1.5, -9.5),
    new THREE.Vector2(-3.5, -5.0),
  ];

  let monsterRig = null;
  let monsterMixer = null;
  const monsterActions = new Map();
  let activeAction = null;
  const monsterMaterials = [];
  let roarVisualTimer = 0;

  function playMonsterClip(key, loopOnce = false, timeScale = 1.0, fadeSec = 0.2) {
    if (!monsterMixer || !monsterActions.has(key)) return null;
    const next = monsterActions.get(key);
    if (!next) return null;
    if (!loopOnce && monsterState.activeClip === key && activeAction === next) {
      next.setEffectiveTimeScale(timeScale);
      return key;
    }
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
    monsterState.activeClip = key;
    return key;
  }

  async function fetchGlb(fileName) {
    const url = `${modelsBaseUrl}${fileName}`;
    try {
      const res = await fetch(url, { cache: 'no-cache' });
      if (!res || !res.ok) {
        console.warn(`[DenzThreePOC][Monster][Fallback] Gagal fetch ${url} (HTTP ${res ? res.status : 'NET'})`);
        return null;
      }
      const buf = await res.arrayBuffer();
      if (!buf || buf.byteLength < 16) return null;
      return { url, buf };
    } catch (e) {
      console.warn(`[DenzThreePOC][Monster][Fallback] Error fetch ${url}:`, e);
      return null;
    }
  }

  function parseGlb(buffer) {
    return new Promise((resolve, reject) => {
      loader.parse(buffer.slice(0), '', resolve, reject);
    });
  }

  function styleMonsterMesh(root) {
    monsterMaterials.length = 0;
    root.traverse((child) => {
      if (!child.isMesh) return;
      child.castShadow = true;
      child.receiveShadow = true;
      child.frustumCulled = false;

      const mats = Array.isArray(child.material) ? child.material : [child.material];
      for (const m of mats) {
        if (!m) continue;
        const name = String(m.name || '').toLowerCase();
        if (name.includes('accent')) {
          m.color?.setHex(0xb8293d);
          if (m.emissive) m.emissive.setHex(0x661120);
        } else if (name.includes('joint')) {
          m.color?.setHex(0x1b2620);
        } else {
          m.color?.setHex(0x2f5338);
        }
        if (m.roughness !== undefined) m.roughness = 0.72;
        monsterMaterials.push({
          mat: m,
          baseColor: m.color ? m.color.clone() : new THREE.Color(0x2f5338),
          baseEmissive: m.emissive ? m.emissive.clone() : new THREE.Color(0x000000),
        });
      }
    });
  }

  async function loadClipIntoMonster(fileName, stateKey) {
    if (!monsterMixer) return false;
    const fetched = await fetchGlb(fileName);
    if (!fetched) return false;
    try {
      const gltf = await parseGlb(fetched.buf);
      const clip = selectPrimaryActionClip(gltf.animations);
      if (!clip) return false;
      const cloned = clip.clone();
      cloned.name = stateKey;
      const action = monsterMixer.clipAction(cloned);
      monsterActions.set(stateKey, action);
      if (!monsterState.loadedClips.includes(stateKey)) {
        monsterState.loadedClips.push(stateKey);
      }
      console.log(`[DenzThreePOC][Monster] Loaded clip "${stateKey}" <- ${fileName} (${clip.name}, ${clip.duration.toFixed(2)}s)`);
      return true;
    } catch (e) {
      console.warn(`[DenzThreePOC][Monster][Fallback] Gagal parse ${fileName}:`, e);
      return false;
    }
  }

  async function init() {
    const walkAsset = await fetchGlb(MONSTER_MODEL_FILES.walk);
    if (!walkAsset) {
      onStatus({ rigReady: false, fallback: true });
      return;
    }
    try {
      const gltf = await parseGlb(walkAsset.buf);
      monsterRig = gltf.scene;
      monsterRig.name = 'MonsterZombieRig';
      styleMonsterMesh(monsterRig);

      monsterRig.updateMatrixWorld(true);
      const rawBox = new THREE.Box3().setFromObject(monsterRig);
      const rawSize = new THREE.Vector3();
      rawBox.getSize(rawSize);
      if (rawSize.y > 0.05) {
        monsterRig.scale.multiplyScalar(2.05 / rawSize.y);
      }
      monsterRig.updateMatrixWorld(true);
      const scaledBox = new THREE.Box3().setFromObject(monsterRig);
      monsterRig.position.y -= scaledBox.min.y;
      monsterGroup.add(monsterRig);
      fallbackMesh.visible = false;

      monsterMixer = new THREE.AnimationMixer(monsterRig);
      const walkClip = selectPrimaryActionClip(gltf.animations);
      if (walkClip) {
        const cloned = walkClip.clone();
        cloned.name = 'MONSTER_WALK';
        monsterActions.set('MONSTER_WALK', monsterMixer.clipAction(cloned));
        monsterState.loadedClips.push('MONSTER_WALK');
        playMonsterClip('MONSTER_WALK', false, 1.0, 0.15);
      }
      monsterState.rigReady = true;

      // Load roar & claw swipe clips concurrently with safe fallbacks
      await Promise.all([
        loadClipIntoMonster(MONSTER_MODEL_FILES.roar, 'MONSTER_ROAR'),
        loadClipIntoMonster(MONSTER_MODEL_FILES.clawSwipe, 'MONSTER_CLAW_SWIPE'),
      ]);

      onStatus({
        rigReady: true,
        clips: monsterState.loadedClips.slice(),
      });
    } catch (e) {
      console.warn('[DenzThreePOC][Monster][Fallback] Gagal mount monster rig; memakai fallback mesh:', e);
      fallbackMesh.visible = true;
      onStatus({ rigReady: false, fallback: true });
    }
  }

  function rotateTowards(targetYaw, dt, turnSpeed = 5.5) {
    let diff = targetYaw - monsterState.yaw;
    while (diff > Math.PI) diff -= Math.PI * 2;
    while (diff < -Math.PI) diff += Math.PI * 2;
    monsterState.yaw += diff * Math.min(1, dt * turnSpeed);
  }

  function triggerRoar(playerPos) {
    monsterState.aiState = 'ROAR';
    monsterState.stateTimer = 1.45;
    monsterState.roarCooldown = 9.0;
    roarVisualTimer = 0.95;
    if (playerPos) {
      monsterState.yaw = Math.atan2(playerPos.x - monsterState.x, playerPos.z - monsterState.z);
    }
    playMonsterClip('MONSTER_ROAR', true, 1.0, 0.15);
    onRoar({ x: monsterState.x, z: monsterState.z, clip: monsterState.activeClip });
  }

  function triggerClawAttack(playerPos) {
    monsterState.aiState = 'ATTACK';
    monsterState.stateTimer = 1.05;
    monsterState.attackCooldown = 2.0;
    monsterState.clawImpactSent = false;
    if (playerPos) {
      monsterState.yaw = Math.atan2(playerPos.x - monsterState.x, playerPos.z - monsterState.z);
    }
    playMonsterClip('MONSTER_CLAW_SWIPE', true, 1.15, 0.12);
  }

  function update(dt, playerState) {
    if (monsterState.hitFlash > 0) {
      monsterState.hitFlash = Math.max(0, monsterState.hitFlash - dt);
    }
    if (monsterState.attackCooldown > 0) {
      monsterState.attackCooldown = Math.max(0, monsterState.attackCooldown - dt);
    }
    if (monsterState.roarCooldown > 0) {
      monsterState.roarCooldown = Math.max(0, monsterState.roarCooldown - dt);
    }

    const px = playerState ? playerState.x : 0;
    const pz = playerState ? playerState.z : 5;
    const playerAlive = !playerState || !playerState.isDead;
    const dx = px - monsterState.x;
    const dz = pz - monsterState.z;
    const distToPlayer = Math.hypot(dx, dz);

    if (monsterState.aiState === 'ROAR') {
      monsterState.stateTimer -= dt;
      rotateTowards(Math.atan2(dx, dz), dt, 7.0);
      if (monsterState.stateTimer <= 0) {
        monsterState.aiState = playerAlive && distToPlayer < 17.5 ? 'CHASE' : 'PATROL';
      }
    } else if (monsterState.aiState === 'ATTACK') {
      monsterState.stateTimer -= dt;
      rotateTowards(Math.atan2(dx, dz), dt, 8.0);
      // Impact peak ~0.58s remaining (approx 45% through 1.05s swipe)
      if (!monsterState.clawImpactSent && monsterState.stateTimer <= 0.58) {
        monsterState.clawImpactSent = true;
        if (playerAlive && distToPlayer <= 2.85) {
          onClawHit({ damage: 12, distance: distToPlayer });
        }
      }
      if (monsterState.stateTimer <= 0) {
        monsterState.aiState = playerAlive && distToPlayer < 17.5 ? 'CHASE' : 'PATROL';
      }
    } else if (monsterState.aiState === 'CHASE') {
      if (!playerAlive || distToPlayer > 18.0) {
        monsterState.aiState = 'PATROL';
      } else if (distToPlayer <= 2.3 && monsterState.attackCooldown <= 0) {
        triggerClawAttack({ x: px, z: pz });
      } else {
        playMonsterClip('MONSTER_WALK', false, 1.25, 0.2);
        if (distToPlayer > 1.75) {
          const speed = 2.35;
          const step = Math.min(speed * dt, distToPlayer - 1.65);
          monsterState.x = Math.max(-24, Math.min(24, monsterState.x + (dx / distToPlayer) * step));
          monsterState.z = Math.max(-24, Math.min(24, monsterState.z + (dz / distToPlayer) * step));
        }
        rotateTowards(Math.atan2(dx, dz), dt, 6.0);
      }
    } else {
      // PATROL
      if (playerAlive && distToPlayer <= 11.0 && monsterState.roarCooldown <= 0) {
        triggerRoar({ x: px, z: pz });
      } else if (playerAlive && distToPlayer <= 8.5) {
        monsterState.aiState = 'CHASE';
      } else {
        playMonsterClip('MONSTER_WALK', false, 0.95, 0.2);
        const wp = patrolPoints[monsterState.patrolIdx % patrolPoints.length];
        const wx = wp.x - monsterState.x;
        const wz = wp.y - monsterState.z;
        const wDist = Math.hypot(wx, wz);
        if (wDist < 0.7) {
          monsterState.patrolIdx = (monsterState.patrolIdx + 1) % patrolPoints.length;
        } else {
          const speed = 1.35;
          monsterState.x += (wx / wDist) * speed * dt;
          monsterState.z += (wz / wDist) * speed * dt;
          rotateTowards(Math.atan2(wx, wz), dt, 4.0);
        }
      }
    }

    monsterGroup.position.set(monsterState.x, 0, monsterState.z);
    monsterGroup.rotation.y = monsterState.yaw;

    if (monsterMixer) {
      monsterMixer.update(dt);
    } else {
      // Subtle hover for geometric fallback
      fallbackMesh.position.y = 0.95 + Math.sin(performance.now() * 0.004) * 0.1;
      fallbackMesh.rotation.y += dt * 0.9;
    }

    // Hit flash tint
    const isHit = monsterState.hitFlash > 0;
    if (fallbackMesh.visible) {
      fallbackMat.color.setHex(isHit ? 0xff3b6b : 0x45a85f);
    }
    for (const entry of monsterMaterials) {
      if (isHit) {
        entry.mat.color?.setHex(0xff3b6b);
        if (entry.mat.emissive) entry.mat.emissive.setHex(0x881122);
      } else {
        entry.mat.color?.copy(entry.baseColor);
        if (entry.mat.emissive) entry.mat.emissive.copy(entry.baseEmissive);
      }
    }

    // Roar shockwave ring animation
    if (roarVisualTimer > 0) {
      roarVisualTimer = Math.max(0, roarVisualTimer - dt);
      roarRing.visible = true;
      const p = 1 - roarVisualTimer / 0.95;
      const sc = 1 + p * 7.5;
      roarRing.scale.set(sc, sc, 1);
      roarRingMat.opacity = Math.max(0, (1 - p) * 0.85);
    } else {
      roarRing.visible = false;
    }
  }

  return {
    root: monsterGroup,
    state: monsterState,
    init,
    update,
    flashHit: (duration = 0.25) => {
      monsterState.hitFlash = Math.max(monsterState.hitFlash, duration);
    },
    triggerRoar: () => triggerRoar(null),
    triggerClawAttack: () => triggerClawAttack(null),
  };
}
