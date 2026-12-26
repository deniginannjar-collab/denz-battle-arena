(function (global) {
  'use strict';

  function uploadMesh(gl, positions, normals, uvs, colors) {
    const posBuf = gl.createBuffer();
    gl.bindBuffer(gl.ARRAY_BUFFER, posBuf);
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(positions), gl.STATIC_DRAW);

    const normBuf = gl.createBuffer();
    gl.bindBuffer(gl.ARRAY_BUFFER, normBuf);
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(normals), gl.STATIC_DRAW);

    const uvBuf = gl.createBuffer();
    gl.bindBuffer(gl.ARRAY_BUFFER, uvBuf);
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(uvs), gl.STATIC_DRAW);

    let colBuf = null;
    if (colors) {
      colBuf = gl.createBuffer();
      gl.bindBuffer(gl.ARRAY_BUFFER, colBuf);
      gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(colors), gl.STATIC_DRAW);
    }

    return { posBuf, normBuf, uvBuf, colBuf, count: positions.length / 3 };
  }

  // Smooth UV Sphere / Ellipsoid (for heads, joints, foliage clusters, sky dome)
  function buildSphere(gl, latSegs, lonSegs, noiseAmp) {
    const p = [], n = [], u = [];
    function vert(lat, lon) {
      const theta = (lat / latSegs) * Math.PI;
      const phi = (lon / lonSegs) * Math.PI * 2;
      const sinT = Math.sin(theta);
      let r = 0.5;
      if (noiseAmp) {
        r += Math.sin(phi * 3.0 + theta * 2.0) * noiseAmp + Math.cos(phi * 5.0 - theta * 3.0) * (noiseAmp * 0.5);
      }
      const x = r * sinT * Math.cos(phi);
      const y = r * Math.cos(theta);
      const z = r * sinT * Math.sin(phi);
      const len = Math.hypot(x, y, z) || 1;
      return {
        p: [x, y, z],
        n: [x / len, y / len, z / len],
        u: [lon / lonSegs, lat / latSegs]
      };
    }

    for (let lat = 0; lat < latSegs; lat++) {
      for (let lon = 0; lon < lonSegs; lon++) {
        const a = vert(lat, lon);
        const b = vert(lat + 1, lon);
        const c = vert(lat + 1, lon + 1);
        const d = vert(lat, lon + 1);
        p.push(...a.p, ...b.p, ...c.p, ...a.p, ...c.p, ...d.p);
        n.push(...a.n, ...b.n, ...c.n, ...a.n, ...c.n, ...d.n);
        u.push(...a.u, ...b.u, ...c.u, ...a.u, ...c.u, ...d.u);
      }
    }
    return uploadMesh(gl, p, n, u, null);
  }

  // Smooth Lathe Mesh (for proportional humanoid torso, limbs, capes, trunks)
  function buildLathe(gl, profilePairs, segs) {
    // profilePairs: array of [radius, y] from bottom to top
    const p = [], n = [], u = [];
    for (let i = 0; i < profilePairs.length - 1; i++) {
      const [r0, y0] = profilePairs[i];
      const [r1, y1] = profilePairs[i + 1];
      const dy = y1 - y0;
      const dr = r1 - r0;
      const ny = -dr;
      const nr = dy;
      const nLen = Math.hypot(nr, ny) || 1;

      for (let s = 0; s < segs; s++) {
        const a0 = (s / segs) * Math.PI * 2;
        const a1 = ((s + 1) / segs) * Math.PI * 2;
        const c0 = Math.cos(a0), s0 = Math.sin(a0);
        const c1 = Math.cos(a1), s1 = Math.sin(a1);

        const p00 = [c0 * r0, y0, s0 * r0];
        const p10 = [c1 * r0, y0, s1 * r0];
        const p11 = [c1 * r1, y1, s1 * r1];
        const p01 = [c0 * r1, y1, s0 * r1];

        const n0 = [c0 * nr / nLen, ny / nLen, s0 * nr / nLen];
        const n1 = [c1 * nr / nLen, ny / nLen, s1 * nr / nLen];

        const v0 = i / (profilePairs.length - 1);
        const v1 = (i + 1) / (profilePairs.length - 1);
        const u0 = s / segs;
        const u1 = (s + 1) / segs;

        p.push(...p00, ...p10, ...p11, ...p00, ...p11, ...p01);
        n.push(...n0, ...n1, ...n1, ...n0, ...n1, ...n0);
        u.push(u0, v0, u1, v0, u1, v1, u0, v0, u1, v1, u0, v1);
      }
    }
    return uploadMesh(gl, p, n, u, null);
  }

  // Textured Box (for stone ruins, castle towers, bridge deck, chest)
  function buildBox(gl, uvScale) {
    const s = uvScale || 1;
    const p = [], n = [], u = [];
    function face(v0, v1, v2, v3, nx, ny, nz) {
      p.push(...v0, ...v1, ...v2, ...v0, ...v2, ...v3);
      for (let i = 0; i < 6; i++) n.push(nx, ny, nz);
      u.push(0, 0, s, 0, s, s, 0, 0, s, s, 0, s);
    }
    const h = 0.5;
    face([-h,-h, h], [ h,-h, h], [ h, h, h], [-h, h, h], 0, 0, 1);
    face([ h,-h,-h], [-h,-h,-h], [-h, h,-h], [ h, h,-h], 0, 0,-1);
    face([-h, h, h], [ h, h, h], [ h, h,-h], [-h, h,-h], 0, 1, 0);
    face([-h,-h,-h], [ h,-h,-h], [ h,-h, h], [-h,-h, h], 0,-1, 0);
    face([ h,-h, h], [ h,-h,-h], [ h, h,-h], [ h, h, h], 1, 0, 0);
    face([-h,-h,-h], [-h,-h, h], [-h, h, h], [-h, h,-h],-1, 0, 0);
    return uploadMesh(gl, p, n, u, null);
  }

  // Grounded Crossed Grass Blade Cluster (natural meadow grass, NOT cones!)
  function buildGrassTuft(gl) {
    const p = [], n = [], u = [];
    function blade(angle, lean, w, h) {
      const ca = Math.cos(angle), sa = Math.sin(angle);
      const hw = w * 0.5;
      const b0 = [-ca * hw, 0, -sa * hw];
      const b1 = [ca * hw, 0, sa * hw];
      const tip = [-sa * lean, h, ca * lean];
      p.push(...b0, ...b1, ...tip);
      n.push(0, 0.85, 0.5, 0, 0.85, 0.5, 0, 1, 0);
      u.push(0, 0, 1, 0, 0.5, 1);
      // Double-sided face for all camera angles
      p.push(...b1, ...b0, ...tip);
      n.push(0, 0.85, -0.5, 0, 0.85, -0.5, 0, 1, 0);
      u.push(1, 0, 0, 0, 0.5, 1);
    }
    blade(0.0, 0.14, 0.24, 0.72);
    blade(1.05, 0.18, 0.22, 0.85);
    blade(2.15, 0.12, 0.25, 0.65);
    return uploadMesh(gl, p, n, u, null);
  }

  // Flat Quad (for soft shadows & cape / banners)
  function buildQuad(gl) {
    const p = [
      -0.5, 0, -0.5,  0.5, 0, -0.5,  0.5, 0, 0.5,
      -0.5, 0, -0.5,  0.5, 0,  0.5, -0.5, 0, 0.5
    ];
    const n = [
      0, 1, 0,  0, 1, 0,  0, 1, 0,
      0, 1, 0,  0, 1, 0,  0, 1, 0
    ];
    const u = [0, 0, 1, 0, 1, 1, 0, 0, 1, 1, 0, 1];
    return uploadMesh(gl, p, n, u, null);
  }

  // Pointed Castle Spire Cone (smooth 12-segment roof for Castle Towers only)
  function buildSpire(gl) {
    return buildLathe(gl, [[0.55, 0], [0.42, 0.3], [0.22, 0.65], [0.02, 1.0]], 12);
  }

  function createCoreMeshes(gl) {
    return {
      sphere: buildSphere(gl, 10, 14, 0),
      rock: buildSphere(gl, 7, 10, 0.11),
      foliageCluster: buildSphere(gl, 8, 12, 0.08),
      box: buildBox(gl, 1),
      castleBox: buildBox(gl, 3),
      quad: buildQuad(gl),
      grassTuft: buildGrassTuft(gl),
      spire: buildSpire(gl),
      // Humanoid proportional anatomical parts
      torsoMale: buildLathe(gl, [[0.20, 0.0], [0.19, 0.18], [0.24, 0.42], [0.28, 0.62], [0.16, 0.72]], 12),
      torsoFemale: buildLathe(gl, [[0.22, 0.0], [0.16, 0.22], [0.22, 0.48], [0.23, 0.62], [0.14, 0.70]], 12),
      limbUpper: buildLathe(gl, [[0.085, 0.0], [0.105, 0.22], [0.11, 0.40]], 10),
      limbLower: buildLathe(gl, [[0.07, 0.0], [0.095, 0.26], [0.085, 0.42]], 10),
      boot: buildLathe(gl, [[0.11, 0.0], [0.095, 0.10], [0.08, 0.20]], 10),
      trunk: buildLathe(gl, [[0.42, 0.0], [0.30, 0.35], [0.24, 0.75], [0.18, 1.0]], 10),
      blade: buildLathe(gl, [[0.04, 0.0], [0.055, 0.25], [0.045, 0.78], [0.005, 1.0]], 6)
    };
  }

  global.DenzMeshes = { uploadMesh, createCoreMeshes };
})(window);
