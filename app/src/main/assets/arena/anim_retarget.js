import * as THREE from 'three';

/**
 * Maps standard Mixamo / Avaturn bone suffixes to UE5 Mannequin bone names
 * used by the action GLB clips in app/src/main/assets/models/*.glb.
 */
const SUFFIX_TO_UE5_BONE = {
  Hips: 'pelvis',
  Spine: 'spine_01',
  Spine1: 'spine_03',
  Spine2: 'spine_05',
  Neck: 'neck_01',
  Head: 'head',
  LeftShoulder: 'clavicle_l',
  LeftArm: 'upperarm_l',
  LeftForeArm: 'lowerarm_l',
  LeftHand: 'hand_l',
  RightShoulder: 'clavicle_r',
  RightArm: 'upperarm_r',
  RightForeArm: 'lowerarm_r',
  RightHand: 'hand_r',
  LeftUpLeg: 'thigh_l',
  LeftLeg: 'calf_l',
  LeftFoot: 'foot_l',
  LeftToeBase: 'ball_l',
  RightUpLeg: 'thigh_r',
  RightLeg: 'calf_r',
  RightFoot: 'foot_r',
  RightToeBase: 'ball_r',
  LeftHandThumb1: 'thumb_01_l',
  LeftHandThumb2: 'thumb_02_l',
  LeftHandThumb3: 'thumb_03_l',
  LeftHandMiddle1: 'middle_01_l',
  LeftHandMiddle2: 'middle_02_l',
  LeftHandMiddle3: 'middle_03_l',
  RightHandThumb1: 'thumb_01_r',
  RightHandThumb2: 'thumb_02_r',
  RightHandThumb3: 'thumb_03_r',
  RightHandMiddle1: 'middle_01_r',
  RightHandMiddle2: 'middle_02_r',
  RightHandMiddle3: 'middle_03_r',
};

const REST_CLIP_NAME_RE = /^(tpose|restpose|bindpose)$/i;

export function selectPrimaryActionClip(animations) {
  if (!Array.isArray(animations) || animations.length === 0) return null;
  const nonRest = animations.find((c) => c && c.name && !REST_CLIP_NAME_RE.test(c.name.trim()));
  return nonRest || animations[0] || null;
}

function normalizeBoneKey(name) {
  return String(name || '').replace(/^mixamorig:/i, '').replace(/^mixamorig/i, '').trim();
}

export function captureTargetBindRig(targetRoot, targetBones) {
  if (!targetRoot || !Array.isArray(targetBones) || targetBones.length === 0) return null;

  const prevPos = targetRoot.position.clone();
  const prevQuat = targetRoot.quaternion.clone();
  const prevScale = targetRoot.scale.clone();

  targetRoot.traverse((obj) => {
    if (obj.isSkinnedMesh && obj.skeleton && typeof obj.skeleton.pose === 'function') {
      obj.skeleton.pose();
    }
  });

  // Compute bind pose in clean un-rotated identity root space
  targetRoot.position.set(0, 0, 0);
  targetRoot.quaternion.identity();
  targetRoot.scale.set(1, 1, 1);
  targetRoot.updateMatrixWorld(true);

  const orderedBones = [];
  const boneSet = new Set();
  targetRoot.traverse((obj) => {
    if (obj.isBone || targetBones.includes(obj)) {
      if (!boneSet.has(obj)) {
        boneSet.add(obj);
        orderedBones.push(obj);
      }
    }
  });

  // Sort strictly top-down (parents before children). Mixamo/Avaturn GLBs often store
  // leaf bones earlier in node arrays; bottom-up processing breaks parentWorld lookup and
  // double-rotates torso/head/legs upside-down on crouch, prone, crawl, hit_react, and death.
  const computeDepth = (node) => {
    let d = 0;
    let cur = node;
    while (cur && cur.parent) {
      d++;
      cur = cur.parent;
    }
    return d;
  };
  orderedBones.sort((a, b) => computeDepth(a) - computeDepth(b));

  const bindWorldQuatByName = new Map();
  const parentWorldQuatByName = new Map();
  const bindLocalQuatByName = new Map();
  const ue5MappingByTargetName = new Map();
  let hipBone = null;

  for (const bone of orderedBones) {
    const wq = new THREE.Quaternion();
    bone.getWorldQuaternion(wq);
    bindWorldQuatByName.set(bone.name, wq);
    bindLocalQuatByName.set(bone.name, bone.quaternion.clone());

    const pwq = new THREE.Quaternion();
    if (bone.parent) {
      bone.parent.getWorldQuaternion(pwq);
    }
    parentWorldQuatByName.set(bone.name, pwq);

    const norm = normalizeBoneKey(bone.name);
    if (SUFFIX_TO_UE5_BONE[norm]) {
      ue5MappingByTargetName.set(bone.name, SUFFIX_TO_UE5_BONE[norm]);
      if (norm === 'Hips' && !hipBone) {
        hipBone = bone;
      }
    }
  }

  let hipBindWorldPos = new THREE.Vector3(0, 1, 0);
  let hipBindLocalPos = new THREE.Vector3(0, 1, 0);
  if (hipBone) {
    hipBone.getWorldPosition(hipBindWorldPos);
    hipBindLocalPos.copy(hipBone.position);
  }

  targetRoot.position.copy(prevPos);
  targetRoot.quaternion.copy(prevQuat);
  targetRoot.scale.copy(prevScale);
  targetRoot.updateMatrixWorld(true);

  return {
    targetRoot,
    orderedBones,
    boneNamesSet: new Set(orderedBones.map((b) => b.name)),
    bindWorldQuatByName,
    parentWorldQuatByName,
    bindLocalQuatByName,
    ue5MappingByTargetName,
    hipBoneName: hipBone ? hipBone.name : null,
    hipBindWorldPos,
    hipBindLocalPos,
  };
}

function clipAlreadyMatchesTarget(clip, targetBoneNamesSet) {
  if (!clip || !Array.isArray(clip.tracks) || clip.tracks.length === 0) return false;
  let matched = 0;
  let total = 0;
  for (const track of clip.tracks) {
    const dotIdx = track.name.indexOf('.');
    const nodeName = dotIdx >= 0 ? track.name.slice(0, dotIdx) : track.name;
    total++;
    if (targetBoneNamesSet.has(nodeName)) matched++;
  }
  return total > 0 && matched >= Math.max(3, Math.floor(total * 0.4));
}

const UE5_ROOT_DRIFT_NODE_RE = /^(root|armature|root_motion|pelvis|hips|mixamorig:?hips)$/i;

export function enforceQuaternionContinuity(values) {
  let flipsFixed = 0;
  if (!values || values.length < 8) return flipsFixed;
  // Normalize first keyframe if valid
  const len0 = Math.hypot(values[0], values[1], values[2], values[3]);
  if (len0 > 1e-6 && Math.abs(len0 - 1) > 1e-3) {
    values[0] /= len0;
    values[1] /= len0;
    values[2] /= len0;
    values[3] /= len0;
  }
  for (let i = 4; i < values.length; i += 4) {
    const len = Math.hypot(values[i], values[i + 1], values[i + 2], values[i + 3]);
    if (len > 1e-6 && Math.abs(len - 1) > 1e-3) {
      values[i] /= len;
      values[i + 1] /= len;
      values[i + 2] /= len;
      values[i + 3] /= len;
    }
    const dot =
      values[i - 4] * values[i] +
      values[i - 3] * values[i + 1] +
      values[i - 2] * values[i + 2] +
      values[i - 1] * values[i + 3];
    if (dot < 0) {
      values[i] = -values[i];
      values[i + 1] = -values[i + 1];
      values[i + 2] = -values[i + 2];
      values[i + 3] = -values[i + 3];
      flipsFixed++;
    }
  }
  return flipsFixed;
}

export function stripRootTranslationDriftXZ(clip, { lockToZero = false } = {}) {
  let tracksStripped = 0;
  if (!clip || !Array.isArray(clip.tracks)) return tracksStripped;
  for (const track of clip.tracks) {
    if (!track || !/\.position$/i.test(track.name) || !track.values || track.values.length < 3) {
      continue;
    }
    const dotIdx = track.name.lastIndexOf('.');
    const nodeName = (dotIdx >= 0 ? track.name.slice(0, dotIdx) : track.name).trim();
    if (!UE5_ROOT_DRIFT_NODE_RE.test(nodeName)) continue;
    const isRootNode = /^(root|armature|root_motion)$/i.test(nodeName);
    const baseX = lockToZero && isRootNode ? 0 : track.values[0];
    const baseZ = lockToZero && isRootNode ? 0 : track.values[2];
    for (let i = 0; i < track.values.length; i += 3) {
      track.values[i] = baseX;
      track.values[i + 2] = baseZ;
    }
    tracksStripped++;
  }
  return tracksStripped;
}

function sanitizeClipTracks(clip, stripRootXZ = true) {
  let signFlipsFixed = 0;
  if (!clip || !Array.isArray(clip.tracks)) {
    return { signFlipsFixed: 0, rootTracksStripped: 0 };
  }
  for (const track of clip.tracks) {
    if (track && /\.quaternion$/i.test(track.name) && track.values) {
      signFlipsFixed += enforceQuaternionContinuity(track.values);
    }
  }
  const rootTracksStripped = stripRootXZ ? stripRootTranslationDriftXZ(clip, { lockToZero: true }) : 0;
  return { signFlipsFixed, rootTracksStripped };
}

export function retargetClipToTargetRig(sourceGltf, targetBindRig, canonicalName, options = {}) {
  if (!sourceGltf || !sourceGltf.scene || !targetBindRig) return null;
  const selectedRawClip = selectPrimaryActionClip(sourceGltf.animations);
  if (!selectedRawClip) return null;
  const shouldStripRootXZ = options.stripRootXZ !== false;

  if (clipAlreadyMatchesTarget(selectedRawClip, targetBindRig.boneNamesSet)) {
    const direct = selectedRawClip.clone();
    if (canonicalName) direct.name = canonicalName;
    const stats = sanitizeClipTracks(direct, shouldStripRootXZ);
    direct.userData = {
      ...(direct.userData || {}),
      sourceClipName: selectedRawClip.name,
      rootDriftStripped: shouldStripRootXZ,
      rootTracksStripped: stats.rootTracksStripped,
      signFlipsFixed: stats.signFlipsFixed,
    };
    return direct;
  }

  // Clone and sanitize source clip before mixer sampling so UE5 sign flips (e.g., rifle_run, grenade_throw)
  // and root.T XZ locomotion drift never corrupt sampled bone poses.
  const rawClip = selectedRawClip.clone();
  const sourceStats = sanitizeClipTracks(rawClip, shouldStripRootXZ);

  const sourceRoot = sourceGltf.scene;
  sourceRoot.traverse((obj) => {
    if (obj.isSkinnedMesh && obj.skeleton && typeof obj.skeleton.pose === 'function') {
      obj.skeleton.pose();
    }
  });
  sourceRoot.position.set(0, 0, 0);
  sourceRoot.quaternion.identity();
  sourceRoot.scale.set(1, 1, 1);
  sourceRoot.updateMatrixWorld(true);

  const sourceBoneByName = new Map();
  sourceRoot.traverse((obj) => {
    if (obj.name && !sourceBoneByName.has(obj.name)) {
      sourceBoneByName.set(obj.name, obj);
    }
  });

  // Ensure source uses UE5 pelvis/bone names
  const mappedPairs = [];
  const sourceBindWorldInv = new Map();
  for (const targetBone of targetBindRig.orderedBones) {
    const srcName = targetBindRig.ue5MappingByTargetName.get(targetBone.name);
    if (!srcName) continue;
    const srcObj = sourceBoneByName.get(srcName);
    if (!srcObj) continue;
    const srcBindWorld = new THREE.Quaternion();
    srcObj.getWorldQuaternion(srcBindWorld);
    sourceBindWorldInv.set(targetBone.name, srcBindWorld.invert());
    mappedPairs.push({ targetBone, srcObj, isHip: targetBone.name === targetBindRig.hipBoneName });
  }

  // Ensure mappedPairs is strictly top-down (parent before child)
  const getDepth = (node) => {
    let d = 0;
    let cur = node;
    while (cur && cur.parent) {
      d++;
      cur = cur.parent;
    }
    return d;
  };
  mappedPairs.sort((a, b) => getDepth(a.targetBone) - getDepth(b.targetBone));

  if (mappedPairs.length < 4) {
    return null;
  }

  const srcHipObj = sourceBoneByName.get('pelvis') || null;
  const srcHipBindWorld = new THREE.Vector3(0, 0.96, 0);
  if (srcHipObj) {
    srcHipObj.getWorldPosition(srcHipBindWorld);
  }
  const hipScale = srcHipBindWorld.y > 0.1
    ? (targetBindRig.hipBindWorldPos.y / srcHipBindWorld.y)
    : 1.0;

  const duration = Math.max(0.05, Number(rawClip.duration) || 0.5);
  const fps = Math.min(30, Math.max(15, Number(options.fps) || 24));
  const numFrames = Math.max(2, Math.min(90, Math.round(duration * fps) + 1));
  const delta = duration / (numFrames - 1);

  const times = new Float32Array(numFrames);
  const quatValuesMap = new Map();
  for (const pair of mappedPairs) {
    quatValuesMap.set(pair.targetBone.name, new Float32Array(numFrames * 4));
  }
  const hipPosValues = targetBindRig.hipBoneName ? new Float32Array(numFrames * 3) : null;

  const mixer = new THREE.AnimationMixer(sourceRoot);
  const action = mixer.clipAction(rawClip);
  action.reset();
  action.enabled = true;
  action.setEffectiveWeight(1);
  action.setLoop(THREE.LoopOnce, 1);
  action.clampWhenFinished = true;
  action.play();

  const clipKeyLower = String(canonicalName || rawClip.name || '').toLowerCase();
  const poseRole = /prone|crawl/.test(clipKeyLower)
    ? 'PRONE'
    : (/kneel_aim|aim_walk|crouch/.test(clipKeyLower)
      ? 'CROUCH'
      : (/hit_react|gut_punch/.test(clipKeyLower) ? 'HIT_REACT' : 'OTHER'));

  const tmpSrcWorldQ = new THREE.Quaternion();
  const tmpDeltaQ = new THREE.Quaternion();
  const tmpTargetWorldQ = new THREE.Quaternion();
  const tmpParentWorldQInv = new THREE.Quaternion();
  const tmpTargetLocalQ = new THREE.Quaternion();
  const tmpIdentityQ = new THREE.Quaternion();
  const tmpSrcHipWorld = new THREE.Vector3();
  const frameTargetWorldQ = new Map();

  for (let i = 0; i < numFrames; i++) {
    const t = Math.min(duration - 0.0001, i * delta);
    times[i] = (i === numFrames - 1) ? duration : t;
    if (i === 0) {
      mixer.setTime(0);
    } else {
      mixer.setTime(t);
    }
    sourceRoot.updateMatrixWorld(true);
    frameTargetWorldQ.clear();

    for (const pair of mappedPairs) {
      const tName = pair.targetBone.name;
      pair.srcObj.getWorldQuaternion(tmpSrcWorldQ);
      const srcInv = sourceBindWorldInv.get(tName);
      const tgtBindW = targetBindRig.bindWorldQuatByName.get(tName);
      tmpDeltaQ.multiplyQuaternions(tmpSrcWorldQ, srcInv);
      // Prevent extreme backward/sideways hip bending during HIT_REACT across disparate rigs
      if (poseRole === 'HIT_REACT' && pair.isHip) {
        const clampedW = Math.min(1, Math.max(-1, Math.abs(tmpDeltaQ.w)));
        const angle = 2 * Math.acos(clampedW);
        const maxHitAngle = 0.58; // ~33 deg max recoil
        if (angle > maxHitAngle && angle > 0.001) {
          tmpDeltaQ.slerp(tmpIdentityQ, 1 - maxHitAngle / angle);
        }
      }
      tmpTargetWorldQ.multiplyQuaternions(tmpDeltaQ, tgtBindW);
      frameTargetWorldQ.set(tName, tmpTargetWorldQ.clone());

      const parentName = pair.targetBone.parent ? pair.targetBone.parent.name : null;
      const parentW = (parentName && frameTargetWorldQ.get(parentName))
        || targetBindRig.parentWorldQuatByName.get(tName);
      if (parentW) {
        tmpParentWorldQInv.copy(parentW).invert();
        tmpTargetLocalQ.multiplyQuaternions(tmpParentWorldQInv, tmpTargetWorldQ);
      } else {
        tmpTargetLocalQ.copy(tmpTargetWorldQ);
      }

      const arr = quatValuesMap.get(tName);
      const off = i * 4;
      arr[off] = tmpTargetLocalQ.x;
      arr[off + 1] = tmpTargetLocalQ.y;
      arr[off + 2] = tmpTargetLocalQ.z;
      arr[off + 3] = tmpTargetLocalQ.w;
    }

    if (hipPosValues && srcHipObj) {
      srcHipObj.getWorldPosition(tmpSrcHipWorld);
      const dy = (tmpSrcHipWorld.y - srcHipBindWorld.y) * hipScale;
      const bindY = targetBindRig.hipBindLocalPos.y;
      let safeY = Math.max(0.10, bindY + dy);
      if (poseRole === 'PRONE') {
        safeY = Math.max(0.10, Math.min(Math.max(0.24, bindY * 0.48), safeY));
      } else if (poseRole === 'CROUCH') {
        safeY = Math.max(Math.max(0.32, bindY * 0.42), Math.min(bindY * 0.88, safeY));
      }
      const off = i * 3;
      hipPosValues[off] = targetBindRig.hipBindLocalPos.x;
      hipPosValues[off + 1] = safeY;
      hipPosValues[off + 2] = targetBindRig.hipBindLocalPos.z;
    }
  }

  mixer.stopAllAction();
  mixer.uncacheClip(rawClip);

  const tracks = [];
  if (hipPosValues && targetBindRig.hipBoneName) {
    tracks.push(
      new THREE.VectorKeyframeTrack(
        `${targetBindRig.hipBoneName}.position`,
        times,
        hipPosValues
      )
    );
  }
  let outputFlipsFixed = 0;
  for (const pair of mappedPairs) {
    const tName = pair.targetBone.name;
    const qArr = quatValuesMap.get(tName);
    outputFlipsFixed += enforceQuaternionContinuity(qArr);
    tracks.push(
      new THREE.QuaternionKeyframeTrack(
        `${tName}.quaternion`,
        times,
        qArr
      )
    );
  }

  const outClip = new THREE.AnimationClip(canonicalName || rawClip.name, duration, tracks);
  outClip.userData = {
    sourceClipName: selectedRawClip.name,
    retargetedFrom: 'UE5_COSINDRA_TO_TARGET',
    topDownRetargeted: true,
    rootDriftStripped: shouldStripRootXZ,
    sourceRootTracksStripped: sourceStats.rootTracksStripped,
    sourceSignFlipsFixed: sourceStats.signFlipsFixed,
    outputSignFlipsFixed: outputFlipsFixed,
    poseRole,
    mappedBoneCount: mappedPairs.length,
  };
  return outClip;
}
