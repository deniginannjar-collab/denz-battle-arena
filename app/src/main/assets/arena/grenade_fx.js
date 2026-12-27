import * as THREE from 'three';

/**
 * Ballistic grenade projectile + Three.js particle explosion + AoE damage manager.
 */
export function createGrenadeSystem(scene, options = {}) {
  const activeGrenades = [];
  const activeExplosions = [];
  const onExplode = typeof options.onExplode === 'function' ? options.onExplode : () => {};

  const grenadeBodyMat = new THREE.MeshStandardMaterial({
    color: 0x2f3b2f,
    metalness: 0.45,
    roughness: 0.5,
  });
  const grenadeBandMat = new THREE.MeshStandardMaterial({
    color: 0xffb703,
    emissive: 0xff6b00,
    emissiveIntensity: 0.85,
  });

  function createGrenadeMesh() {
    const group = new THREE.Group();
    const body = new THREE.Mesh(new THREE.CylinderGeometry(0.065, 0.06, 0.14, 10), grenadeBodyMat);
    const band = new THREE.Mesh(new THREE.CylinderGeometry(0.068, 0.068, 0.024, 10), grenadeBandMat);
    band.position.y = 0.025;
    group.add(body);
    group.add(band);
    group.castShadow = true;
    return group;
  }

  function spawnGrenade(startPos, yaw, speed = 10.5, upwardVel = 5.4, fuseSec = 1.35) {
    if (!scene) return null;
    const mesh = createGrenadeMesh();
    mesh.position.copy(startPos);
    scene.add(mesh);

    const vx = Math.sin(yaw) * speed;
    const vz = Math.cos(yaw) * speed;
    const entry = {
      mesh,
      vx,
      vy: upwardVel,
      vz,
      fuse: fuseSec,
      radius: 5.5,
      baseDamage: 65,
    };
    activeGrenades.push(entry);
    return entry;
  }

  function spawnExplosionParticles(pos, blastRadius = 5.5) {
    if (!scene) return;
    const flashMat = new THREE.MeshBasicMaterial({
      color: 0xffaa33,
      transparent: true,
      opacity: 0.95,
      depthWrite: false,
    });
    const flashMesh = new THREE.Mesh(new THREE.SphereGeometry(0.55, 14, 12), flashMat);
    flashMesh.position.copy(pos);
    flashMesh.position.y = Math.max(0.4, pos.y + 0.35);
    scene.add(flashMesh);

    const ringMat = new THREE.MeshBasicMaterial({
      color: 0xff5a1f,
      side: THREE.DoubleSide,
      transparent: true,
      opacity: 0.85,
      depthWrite: false,
    });
    const ringMesh = new THREE.Mesh(new THREE.RingGeometry(0.35, 0.72, 28), ringMat);
    ringMesh.rotation.x = -Math.PI / 2;
    ringMesh.position.set(pos.x, 0.08, pos.z);
    scene.add(ringMesh);

    const particles = [];
    const particleCount = 30;
    const sparkGeo = new THREE.BoxGeometry(0.11, 0.11, 0.11);
    for (let i = 0; i < particleCount; i++) {
      const isSmoke = i % 3 === 0;
      const pMat = new THREE.MeshBasicMaterial({
        color: isSmoke ? 0x3b3532 : (i % 2 === 0 ? 0xff7b00 : 0xffe066),
        transparent: true,
        opacity: isSmoke ? 0.78 : 0.96,
        depthWrite: false,
      });
      const pMesh = new THREE.Mesh(sparkGeo, pMat);
      pMesh.position.set(pos.x, Math.max(0.2, pos.y + 0.25), pos.z);
      const angle = Math.random() * Math.PI * 2;
      const horiz = (isSmoke ? 2.4 : 5.6) * (0.45 + Math.random() * 0.75);
      const vert = (isSmoke ? 3.2 : 6.4) * (0.45 + Math.random() * 0.75);
      pMesh.scale.setScalar(isSmoke ? 1.8 : (0.7 + Math.random() * 0.8));
      scene.add(pMesh);
      particles.push({
        mesh: pMesh,
        vx: Math.cos(angle) * horiz,
        vy: vert,
        vz: Math.sin(angle) * horiz,
        isSmoke,
      });
    }

    activeExplosions.push({
      flashMesh,
      ringMesh,
      sparkGeo,
      particles,
      life: 0.72,
      maxLife: 0.72,
      blastRadius,
    });
  }

  function update(dt) {
    for (let i = activeGrenades.length - 1; i >= 0; i--) {
      const g = activeGrenades[i];
      g.fuse -= dt;
      g.vy -= 14.5 * dt;
      g.mesh.position.x += g.vx * dt;
      g.mesh.position.y += g.vy * dt;
      g.mesh.position.z += g.vz * dt;
      g.mesh.rotation.x += dt * 10.5;
      g.mesh.rotation.z += dt * 7.2;

      if (g.mesh.position.y <= 0.08) {
        g.mesh.position.y = 0.08;
        g.vy = Math.abs(g.vy) * 0.36;
        g.vx *= 0.62;
        g.vz *= 0.62;
      }

      if (g.fuse <= 0) {
        const impactPos = g.mesh.position.clone();
        scene.remove(g.mesh);
        g.mesh.traverse((c) => {
          if (c.isMesh && c.geometry) c.geometry.dispose();
        });
        activeGrenades.splice(i, 1);

        spawnExplosionParticles(impactPos, g.radius);
        onExplode({
          x: impactPos.x,
          y: impactPos.y,
          z: impactPos.z,
          radius: g.radius,
          baseDamage: g.baseDamage,
        });
      }
    }

    for (let i = activeExplosions.length - 1; i >= 0; i--) {
      const ex = activeExplosions[i];
      ex.life -= dt;
      const t = Math.max(0, 1 - ex.life / ex.maxLife);

      if (ex.flashMesh) {
        const flashScale = 1 + t * 5.2;
        ex.flashMesh.scale.setScalar(flashScale);
        ex.flashMesh.material.opacity = Math.max(0, (1 - t * 1.45) * 0.9);
      }
      if (ex.ringMesh) {
        const ringScale = 1 + t * (ex.blastRadius * 1.35);
        ex.ringMesh.scale.set(ringScale, ringScale, 1);
        ex.ringMesh.material.opacity = Math.max(0, (1 - t) * 0.8);
      }
      for (const p of ex.particles) {
        p.vy -= (p.isSmoke ? 2.5 : 11.5) * dt;
        p.mesh.position.x += p.vx * dt;
        p.mesh.position.y = Math.max(0.06, p.mesh.position.y + p.vy * dt);
        p.mesh.position.z += p.vz * dt;
        p.mesh.rotation.x += dt * 5;
        p.mesh.rotation.y += dt * 6;
        p.mesh.material.opacity = Math.max(0, 1 - t);
      }

      if (ex.life <= 0) {
        if (ex.flashMesh) {
          scene.remove(ex.flashMesh);
          ex.flashMesh.geometry.dispose();
          ex.flashMesh.material.dispose();
        }
        if (ex.ringMesh) {
          scene.remove(ex.ringMesh);
          ex.ringMesh.geometry.dispose();
          ex.ringMesh.material.dispose();
        }
        for (const p of ex.particles) {
          scene.remove(p.mesh);
          p.mesh.material.dispose();
        }
        ex.sparkGeo.dispose();
        activeExplosions.splice(i, 1);
      }
    }
  }

  return {
    spawnGrenade,
    spawnExplosionParticles,
    update,
    getActiveCount: () => activeGrenades.length,
  };
}
