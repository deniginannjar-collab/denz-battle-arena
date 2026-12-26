(function (global) {
  'use strict';

  function riverCenterZ(x) {
    return -7.0 + Math.sin(x * 0.085) * 3.2;
  }

  // Distance to winding adventure cobblestone path (from plaza x=0,z=14 across bridge to castle x=0,z=-28)
  function pathCenterX(z) {
    return Math.sin(z * 0.11) * 2.4;
  }

  function getTerrainHeight(x, z) {
    // Base gentle rolling hills
    let h = Math.sin(x * 0.07) * Math.cos(z * 0.07) * 0.9 + Math.sin(x * 0.16 + z * 0.12) * 0.32;

    // Flatten central adventure plaza near spawn (0, 8)
    const plazaDist = Math.hypot(x, z - 8.5);
    if (plazaDist < 10) {
      const blend = Math.max(0, 1 - plazaDist / 10);
      h *= (1 - blend * 0.85);
    }

    // Outer perimeter mountain/forest ridge rise
    const edgeDist = Math.max(Math.abs(x), Math.abs(z));
    if (edgeDist > 26) {
      h += Math.pow((edgeDist - 26) * 0.16, 1.45);
    }

    // Carve natural riverbed channel
    const rz = riverCenterZ(x);
    const distRiver = Math.abs(z - rz);
    if (distRiver < 4.5) {
      const carve = Math.cos((distRiver / 4.5) * Math.PI * 0.5);
      h -= carve * 1.45;
    }

    // Slightly elevate castle plateau at north end (z < -21)
    if (z < -19) {
      const plateau = Math.min(1, (-19 - z) / 6);
      h += plateau * 1.25;
    }

    return h;
  }

  function buildTerrainMesh(gl, uploadMesh) {
    const half = 54;
    const grid = 68;
    const step = (half * 2) / grid;
    const p = [], n = [], u = [], c = [];

    function sampleNormal(x, z) {
      const e = 0.4;
      const hL = getTerrainHeight(x - e, z);
      const hR = getTerrainHeight(x + e, z);
      const hD = getTerrainHeight(x, z - e);
      const hU = getTerrainHeight(x, z + e);
      const nx = hL - hR;
      const ny = 2 * e;
      const nz = hD - hU;
      const len = Math.hypot(nx, ny, nz) || 1;
      return [nx / len, ny / len, nz / len];
    }

    function sampleVertexColor(x, z, y) {
      const rz = riverCenterZ(x);
      const distRiver = Math.abs(z - rz);
      const px = pathCenterX(z);
      const distPath = Math.abs(x - px);

      // Riverbank sandy mud
      if (distRiver < 3.6) {
        return [0.46, 0.42, 0.30];
      }
      // Winding adventure pathway
      if (distPath < 2.2 && z > -28 && z < 18) {
        return [0.68, 0.58, 0.42];
      }
      // Rocky highlands
      if (y > 2.2) {
        return [0.38, 0.44, 0.40];
      }
      // Sunlit meadow grass variation
      const sunPatch = 0.5 + 0.5 * Math.sin(x * 0.19 + z * 0.13);
      return [
        0.34 + sunPatch * 0.22,
        0.56 + sunPatch * 0.22,
        0.26 + sunPatch * 0.08
      ];
    }

    for (let gz = 0; gz < grid; gz++) {
      for (let gx = 0; gx < grid; gx++) {
        const x0 = -half + gx * step;
        const z0 = -half + gz * step;
        const x1 = x0 + step;
        const z1 = z0 + step;

        const y00 = getTerrainHeight(x0, z0);
        const y10 = getTerrainHeight(x1, z0);
        const y11 = getTerrainHeight(x1, z1);
        const y01 = getTerrainHeight(x0, z1);

        const n00 = sampleNormal(x0, z0);
        const n10 = sampleNormal(x1, z0);
        const n11 = sampleNormal(x1, z1);
        const n01 = sampleNormal(x0, z1);

        const c00 = sampleVertexColor(x0, z0, y00);
        const c10 = sampleVertexColor(x1, z0, y10);
        const c11 = sampleVertexColor(x1, z1, y11);
        const c01 = sampleVertexColor(x0, z1, y01);

        const uvScale = 0.18;
        p.push(x0, y00, z0, x0, y01, z1, x1, y11, z1);
        p.push(x0, y00, z0, x1, y11, z1, x1, y10, z0);

        n.push(...n00, ...n01, ...n11, ...n00, ...n11, ...n10);
        c.push(...c00, ...c01, ...c11, ...c00, ...c11, ...c10);
        u.push(
          x0 * uvScale, z0 * uvScale, x0 * uvScale, z1 * uvScale, x1 * uvScale, z1 * uvScale,
          x0 * uvScale, z0 * uvScale, x1 * uvScale, z1 * uvScale, x1 * uvScale, z0 * uvScale
        );
      }
    }

    return uploadMesh(gl, p, n, u, c);
  }

  function buildRiverMesh(gl, uploadMesh) {
    const p = [], n = [], u = [];
    const segs = 44;
    const xStart = -54, xEnd = 54;
    const step = (xEnd - xStart) / segs;
    const waterY = -0.38;
    const halfW = 3.2;

    for (let i = 0; i < segs; i++) {
      const x0 = xStart + i * step;
      const x1 = x0 + step;
      const z0 = riverCenterZ(x0);
      const z1 = riverCenterZ(x1);

      p.push(x0, waterY, z0 - halfW, x0, waterY, z0 + halfW, x1, waterY, z1 + halfW);
      p.push(x0, waterY, z0 - halfW, x1, waterY, z1 + halfW, x1, waterY, z1 - halfW);
      for (let k = 0; k < 6; k++) n.push(0, 1, 0);
      const u0 = i * 0.45, u1 = (i + 1) * 0.45;
      u.push(u0, 0, u0, 1, u1, 1, u0, 0, u1, 1, u1, 0);
    }
    return uploadMesh(gl, p, n, u, null);
  }

  global.DenzTerrain = {
    riverCenterZ,
    pathCenterX,
    getTerrainHeight,
    buildTerrainMesh,
    buildRiverMesh
  };
})(window);
