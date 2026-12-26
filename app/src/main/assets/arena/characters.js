(function (global) {
  'use strict';

  const M = global.DenzMath3D;

  // Hierarchical 4x4 transform helper for articulated humanoid skeleton
  function childMat(parentMat, tx, ty, tz, rx, ry, rz, sx, sy, sz) {
    const local = M.mat4TRS(tx, ty, tz, rx, ry, rz, sx, sy, sz);
    return M.mat4Multiply(parentMat, local);
  }

  function drawAdventurer(ctx, opts) {
    const { draw, meshes, textures, vp, time } = ctx || {};
    const {
      x = 0, y = 0, z = 0, yaw = 0, moveSpeed = 0, isJumping = false,
      walkPhase = 0, attackTimer = 0, defendTimer = 0,
      gender = 'MALE', accent = [0, 0.9, 1], hideHead = false, groundY
    } = opts || {};
    if (typeof draw !== 'function' || !meshes) return;

    const isFemale = gender === 'FEMALE';
    const speedNorm = Math.min(1, Math.max(0, moveSpeed || 0));
    const isMoving = speedNorm > 0.04;

    // Soft contact shadow projected onto ground terrain
    draw(
      meshes.quad,
      M.mat4TRS(x, (groundY !== undefined ? groundY : y) + 0.03, z, 0, 0, 0, 1.35, 1, 1.35),
      vp,
      [1, 1, 1],
      [0, 0, 0],
      textures.shadow,
      true
    );

    // Animation channels (Idle / Walk / Run / Jump / Attack)
    const breathe = Math.sin(time * 2.6) * 0.018;
    const strideAmp = isMoving ? (0.35 + speedNorm * 0.48) : 0.03;
    const legSwing = isJumping ? 0.45 : Math.sin(walkPhase) * strideAmp;
    const kneeBendL = isJumping ? 0.65 : (isMoving ? Math.max(0, -Math.sin(walkPhase)) * (0.45 + speedNorm * 0.45) : 0.06);
    const kneeBendR = isJumping ? 0.35 : (isMoving ? Math.max(0, Math.sin(walkPhase)) * (0.45 + speedNorm * 0.45) : 0.06);

    const torsoLean = (isMoving ? speedNorm * 0.16 : 0) + (attackTimer > 0 ? Math.sin(attackTimer * Math.PI * 2.5) * 0.25 : 0);
    const bob = isJumping ? 0 : (isMoving ? Math.abs(Math.sin(walkPhase)) * (0.04 + speedNorm * 0.05) : breathe);

    const rootMat = M.mat4TRS(x, y + bob, z, 0, yaw, 0, 1, 1, 1);

    const skinCol = [0.90, 0.72, 0.59];
    const tunicCol = isFemale ? [0.24, 0.16, 0.46] : [0.15, 0.22, 0.38];
    const trimCol = [0.85, 0.68, 0.28];
    const leatherCol = [0.22, 0.15, 0.12];
    const hairCol = isFemale ? [0.16, 0.09, 0.22] : [0.10, 0.11, 0.16];
    const cloakCol = isFemale ? [0.42, 0.14, 0.48] : [0.12, 0.24, 0.44];

    // Pelvis / Belt
    const pelvisMat = childMat(rootMat, 0, 0.84, 0, 0, 0, 0, 1, 1, 1);
    draw(meshes.sphere, childMat(pelvisMat, 0, 0, 0, 0, 0, 0, isFemale ? 0.34 : 0.38, 0.18, 0.26), vp, tunicCol, [0,0,0], textures.armor);
    draw(meshes.sphere, childMat(pelvisMat, 0, 0.04, 0, 0, 0, 0, isFemale ? 0.36 : 0.40, 0.07, 0.28), vp, trimCol);

    // ---- Legs (Thigh -> Knee -> Shin -> Boot) ----
    function drawLeg(side, swing, kneeBend) {
      const hipX = side * (isFemale ? 0.11 : 0.13);
      const hipJoint = childMat(pelvisMat, hipX, -0.02, 0, swing, 0, 0, 1, 1, 1);
      // Thigh
      draw(meshes.limbUpper, childMat(hipJoint, 0, -0.38, 0, 0, 0, 0, 1.05, 1.0, 1.05), vp, tunicCol, [0,0,0], textures.armor);
      // Knee joint & Shin
      const kneeJoint = childMat(hipJoint, 0, -0.38, 0, -kneeBend, 0, 0, 1, 1, 1);
      draw(meshes.sphere, childMat(kneeJoint, 0, 0, 0.02, 0, 0, 0, 0.16, 0.14, 0.16), vp, trimCol);
      draw(meshes.limbLower, childMat(kneeJoint, 0, -0.40, 0, 0, 0, 0, 1.0, 1.0, 1.0), vp, leatherCol);
      // Boot
      draw(meshes.boot, childMat(kneeJoint, 0, -0.44, 0.04, 0, 0, 0, 1.0, 1.0, 1.25), vp, leatherCol);
    }
    drawLeg(-1, legSwing, kneeBendL);
    drawLeg(1, -legSwing, kneeBendR);

    // ---- Torso + Fantasy Armor + Flowing Cape ----
    const atkTwist = attackTimer > 0 ? Math.sin(attackTimer * Math.PI * 3) * 0.45 : 0;
    const torsoJoint = childMat(pelvisMat, 0, 0.04, 0, torsoLean, atkTwist, 0, 1, 1, 1);
    const torsoMesh = isFemale ? meshes.torsoFemale : meshes.torsoMale;
    draw(torsoMesh, childMat(torsoJoint, 0, 0, 0, 0, 0, 0, 1, 1, 0.78), vp, tunicCol, [0,0,0], textures.armor);
    // Glowing chest core emblem
    draw(meshes.sphere, childMat(torsoJoint, 0, 0.46, 0.18, 0, 0, 0, 0.12, 0.12, 0.06), vp, accent, [accent[0]*0.6, accent[1]*0.6, accent[2]*0.6]);

    // Flowing Adventurer Cape
    const capeWave = 0.14 + speedNorm * 0.35 + Math.sin(time * (3.2 + speedNorm * 6)) * (0.06 + speedNorm * 0.08);
    draw(
      meshes.box,
      childMat(torsoJoint, 0, 0.25, -0.22 - speedNorm * 0.12, capeWave, 0, 0, 0.46, 0.86, 0.04),
      vp,
      cloakCol,
      [0,0,0],
      textures.armor
    );

    // ---- Arms & Weapon ----
    const armSwing = isJumping ? -0.9 : (isMoving ? Math.sin(walkPhase) * (0.45 + speedNorm * 0.45) : Math.sin(time * 2.0) * 0.04);
    const atkArm = attackTimer > 0 ? -1.8 + Math.sin((1 - attackTimer / 0.38) * Math.PI) * 2.4 : 0;

    // Left Arm (with optional Shield)
    const shX = isFemale ? 0.27 : 0.31;
    const leftSh = childMat(torsoJoint, -shX, 0.58, 0, (defendTimer > 0 ? -1.05 : -armSwing), 0, 0.14, 1, 1, 1);
    draw(meshes.sphere, childMat(leftSh, 0, 0, 0, 0, 0, 0, 0.20, 0.16, 0.20), vp, trimCol);
    draw(meshes.limbUpper, childMat(leftSh, 0, -0.34, 0, 0, 0, 0, 0.85, 0.85, 0.85), vp, tunicCol, [0,0,0], textures.armor);
    const leftEl = childMat(leftSh, 0, -0.34, 0, isMoving ? 0.35 : 0.15, 0, 0, 1, 1, 1);
    draw(meshes.limbLower, childMat(leftEl, 0, -0.32, 0, 0, 0, 0, 0.78, 0.78, 0.78), vp, skinCol);

    if (defendTimer > 0) {
      draw(meshes.sphere, childMat(leftEl, -0.1, -0.12, 0.35, 0, 0, 0, 0.9, 1.05, 0.12), vp, [0.1, 0.9, 1.0], [0.0, 0.55, 0.75]);
    }

    // Right Arm + Sword
    const rightSh = childMat(torsoJoint, shX, 0.58, 0, (attackTimer > 0 ? atkArm : armSwing), 0, -0.14, 1, 1, 1);
    draw(meshes.sphere, childMat(rightSh, 0, 0, 0, 0, 0, 0, 0.20, 0.16, 0.20), vp, trimCol);
    draw(meshes.limbUpper, childMat(rightSh, 0, -0.34, 0, 0, 0, 0, 0.85, 0.85, 0.85), vp, tunicCol, [0,0,0], textures.armor);
    const rightEl = childMat(rightSh, 0, -0.34, 0, attackTimer > 0 ? 0.2 : 0.38, 0, 0, 1, 1, 1);
    draw(meshes.limbLower, childMat(rightEl, 0, -0.32, 0, 0, 0, 0, 0.78, 0.78, 0.78), vp, skinCol);

    // Ornate Fantasy Sword in Right Hand
    const handMat = childMat(rightEl, 0, -0.32, 0.05, 1.25, 0, 0, 1, 1, 1);
    draw(meshes.box, childMat(handMat, 0, 0.06, 0, 0, 0, 0, 0.26, 0.05, 0.08), vp, trimCol);
    draw(meshes.blade, childMat(handMat, 0, 0.08, 0, 0, 0, 0, 1.15, 1.12, 0.65), vp, accent, [accent[0]*0.55, accent[1]*0.55, accent[2]*0.55]);

    // Glowing slash arc during attack
    if (attackTimer > 0) {
      draw(
        meshes.sphere,
        childMat(torsoJoint, 0.1, 0.45, 0.85, 0.3, 0, 0.4, 1.35, 0.08, 0.65),
        vp,
        accent,
        [accent[0]*0.9, accent[1]*0.9, accent[2]*0.9]
      );
    }

    // ---- Head & Sculpted Hair ----
    if (!hideHead) {
      const headBase = childMat(torsoJoint, 0, 0.74, 0, -torsoLean * 0.5, 0, 0, 1, 1, 1);
      // Neck
      draw(meshes.limbLower, childMat(headBase, 0, -0.05, 0, 0, 0, 0, 0.65, 0.28, 0.65), vp, skinCol);
      // Head ellipsoid
      draw(meshes.sphere, childMat(headBase, 0, 0.16, 0.01, 0, 0, 0, 0.27, 0.32, 0.28), vp, skinCol);
      // Hair crown
      draw(meshes.sphere, childMat(headBase, 0, 0.24, -0.03, -0.15, 0, 0, 0.30, 0.24, 0.31), vp, hairCol);
      if (isFemale) {
        // Flowing ponytail
        draw(meshes.limbUpper, childMat(headBase, 0, -0.08, -0.18, 0.35 + speedNorm * 0.3, 0, 0, 0.9, 0.8, 0.9), vp, hairCol);
      } else {
        // Sideburns / swept bangs
        draw(meshes.sphere, childMat(headBase, 0, 0.27, 0.06, 0.3, 0, 0, 0.26, 0.12, 0.22), vp, hairCol);
      }
    }
  }

  global.DenzCharacters = { drawAdventurer };
})(window);
