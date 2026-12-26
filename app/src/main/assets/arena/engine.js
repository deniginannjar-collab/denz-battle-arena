(function (global) {
  'use strict';

  const M = global.DenzMath3D;
  const Tex = global.DenzTextures;
  const Meshes = global.DenzMeshes;
  const Terrain = global.DenzTerrain;
  const Chars = global.DenzCharacters;

  const glCanvas = document.getElementById('glCanvas');
  const labelCanvas = document.getElementById('labelCanvas');
  const labelCtx = labelCanvas ? labelCanvas.getContext('2d') : null;
  const statusPill = document.getElementById('statusPill');
  const loadingOverlay = document.getElementById('loadingOverlay');
  const loadingText = document.getElementById('loadingText');
  const loadingSubtext = document.getElementById('loadingSubtext');
  const errorBanner = document.getElementById('errorBanner');

  let engineStatus = 'LOADING';
  let lastErrorMsg = '';
  let readyReported = false;

  function notifyHost(eventType, payload) {
    if (global.AndroidArenaBridge && typeof global.AndroidArenaBridge.onArenaEvent === 'function') {
      try {
        global.AndroidArenaBridge.onArenaEvent(eventType, JSON.stringify(payload || {}));
      } catch (e) {}
    }
  }

  function showError(msg) {
    lastErrorMsg = msg;
    console.error('[Denz3D]', msg);
    if (errorBanner) {
      errorBanner.style.display = 'block';
      errorBanner.textContent = msg;
    }
    notifyHost('DIAG', { message: msg, error: true });
  }

  function setLoadingStage(title, subtitle) {
    if (loadingText && title) loadingText.textContent = title;
    if (loadingSubtext && subtitle) loadingSubtext.textContent = subtitle;
    if (statusPill && title) statusPill.textContent = 'MYSTIC FOREST 3D • ' + title;
  }

  function markReady(rendererMode) {
    engineStatus = 'READY';
    if (loadingOverlay) {
      loadingOverlay.classList.add('hidden');
    }
    if (!readyReported) {
      readyReported = true;
      notifyHost('READY', { renderer: rendererMode, error: lastErrorMsg || null });
    }
  }

  function logDiag(msg, isError) {
    if (isError) showError(msg);
    else {
      console.log('[Denz3D]', msg);
      notifyHost('DIAG', { message: msg, error: false });
    }
  }

  window.addEventListener('unhandledrejection', function (e) {
    const reason = e && e.reason ? (e.reason.message || String(e.reason)) : 'Promise rejected';
    showError('Async error: ' + reason);
  });

  if (!M || !Tex || !Meshes || !Terrain || !Chars || !glCanvas || !labelCanvas || !labelCtx) {
    const missing = [
      !M && 'math3d.js',
      !Tex && 'textures.js',
      !Meshes && 'meshes.js',
      !Terrain && 'terrain.js',
      !Chars && 'characters.js',
      !glCanvas && 'glCanvas',
      !labelCanvas && 'labelCanvas'
    ].filter(Boolean).join(', ');
    showError('Gagal memuat modul Arena 3D: ' + missing);
    if (statusPill) statusPill.textContent = 'MYSTIC FOREST 3D • ERROR';
    return;
  }

  // ---- WebGL Initialization (GLSL ES 1.00 strictly verified) ----
  let gl = null;
  let webglReady = false;
  let prog = null;
  let locs = null;
  let meshes = null;
  let textures = {};
  let terrainMesh = null;
  let riverMesh = null;

  const VS_SRC = `
    attribute vec3 aPos;
    attribute vec3 aNormal;
    attribute vec2 aUV;
    attribute vec3 aVertColor;
    uniform mat4 uMVP;
    uniform mat4 uModel;
    uniform vec2 uUVOffset;
    uniform float uSway;
    varying vec3 vNormal;
    varying vec3 vWorldPos;
    varying vec2 vUV;
    varying vec3 vVertColor;
    void main() {
      vec3 pos = aPos;
      if (uSway > 0.001 && pos.y > 0.1) {
        pos.x += sin(uSway + pos.z * 2.0) * 0.10 * pos.y;
      }
      vec4 world = uModel * vec4(pos, 1.0);
      vWorldPos = world.xyz;
      vNormal = (uModel * vec4(aNormal, 0.0)).xyz;
      vUV = aUV + uUVOffset;
      vVertColor = aVertColor;
      gl_Position = uMVP * vec4(pos, 1.0);
    }
  `;

  const FS_SRC = `
    precision mediump float;
    varying vec3 vNormal;
    varying vec3 vWorldPos;
    varying vec2 vUV;
    varying vec3 vVertColor;
    uniform sampler2D uTex;
    uniform float uUseTex;
    uniform vec3 uColor;
    uniform vec3 uEmissive;
    uniform float uAlpha;
    uniform float uSpecularPow;
    uniform vec3 uFogColor;
    uniform float uFogDensity;
    uniform vec3 uCamPos;
    uniform vec3 uSunDir;
    void main() {
      vec4 texSample = texture2D(uTex, vUV);
      if (uUseTex > 0.5 && uAlpha < 0.99 && texSample.a < 0.05) discard;

      vec3 baseCol = uColor * vVertColor;
      if (uUseTex > 0.5) {
        baseCol *= mix(vec3(1.0), texSample.rgb, uUseTex);
      }

      vec3 N = normalize(vNormal + vec3(0.0001, 0.0001, 0.0001));
      vec3 L = normalize(uSunDir);
      float diff = max(dot(N, L), 0.0);
      float hemi = 0.5 + 0.5 * N.y;

      vec3 skyAmb = vec3(0.38, 0.50, 0.72);
      vec3 groundAmb = vec3(0.18, 0.24, 0.20);
      vec3 sunCol = vec3(1.05, 0.95, 0.78);
      vec3 ambient = mix(groundAmb, skyAmb, hemi);

      vec3 V = normalize(uCamPos - vWorldPos);
      vec3 H = normalize(L + V);
      float spec = pow(max(dot(N, H), 0.0), max(8.0, uSpecularPow)) * (uSpecularPow > 30.0 ? 0.55 : 0.16);

      vec3 lit = baseCol * (ambient + sunCol * diff * 0.95) + vec3(spec) + uEmissive;
      float dist = length(uCamPos - vWorldPos);
      float fogFactor = clamp(1.0 - exp(-dist * uFogDensity), 0.0, 0.84);
      vec3 finalColor = mix(lit, uFogColor, fogFactor);
      float outAlpha = uAlpha * (uUseTex > 0.5 ? texSample.a : 1.0);
      gl_FragColor = vec4(finalColor, outAlpha);
    }
  `;

  function compileShader(glCtx, type, src) {
    const s = glCtx.createShader(type);
    glCtx.shaderSource(s, src);
    glCtx.compileShader(s);
    if (!glCtx.getShaderParameter(s, glCtx.COMPILE_STATUS)) {
      const info = glCtx.getShaderInfoLog(s) || 'Unknown compile failure';
      showError('Shader error: ' + info);
      glCtx.deleteShader(s);
      return null;
    }
    return s;
  }

  function initWebGLResources() {
    setLoadingStage('MEMUAT WEBGL...', 'Menginisialisasi renderer 3D');
    try {
      gl = glCanvas.getContext('webgl', { antialias: true, alpha: false, powerPreference: 'high-performance' })
        || glCanvas.getContext('experimental-webgl', { antialias: true, alpha: false });
    } catch (err) {
      showError('WebGL context gagal dibuat: ' + err.message + ' (beralih ke mode fallback 3D)');
      return false;
    }

    if (!gl) {
      showError('Perangkat/WebView tidak mendukung WebGL (beralih ke mode fallback 3D)');
      return false;
    }

    try {
      setLoadingStage('MEMUAT SHADER...', 'Mengompilasi pencahayaan & kabut Mystic Forest');
      const vs = compileShader(gl, gl.VERTEX_SHADER, VS_SRC);
      const fs = compileShader(gl, gl.FRAGMENT_SHADER, FS_SRC);
      if (!vs || !fs) return false;

      prog = gl.createProgram();
      gl.attachShader(prog, vs);
      gl.attachShader(prog, fs);
      gl.linkProgram(prog);
      if (!gl.getProgramParameter(prog, gl.LINK_STATUS)) {
        showError('Program link error: ' + (gl.getProgramInfoLog(prog) || 'unknown'));
        return false;
      }

      gl.useProgram(prog);
      locs = {
        pos: gl.getAttribLocation(prog, 'aPos'),
        normal: gl.getAttribLocation(prog, 'aNormal'),
        uv: gl.getAttribLocation(prog, 'aUV'),
        vertColor: gl.getAttribLocation(prog, 'aVertColor'),
        mvp: gl.getUniformLocation(prog, 'uMVP'),
        model: gl.getUniformLocation(prog, 'uModel'),
        uvOffset: gl.getUniformLocation(prog, 'uUVOffset'),
        sway: gl.getUniformLocation(prog, 'uSway'),
        tex: gl.getUniformLocation(prog, 'uTex'),
        useTex: gl.getUniformLocation(prog, 'uUseTex'),
        color: gl.getUniformLocation(prog, 'uColor'),
        emissive: gl.getUniformLocation(prog, 'uEmissive'),
        alpha: gl.getUniformLocation(prog, 'uAlpha'),
        specPow: gl.getUniformLocation(prog, 'uSpecularPow'),
        fogColor: gl.getUniformLocation(prog, 'uFogColor'),
        fogDensity: gl.getUniformLocation(prog, 'uFogDensity'),
        camPos: gl.getUniformLocation(prog, 'uCamPos'),
        sunDir: gl.getUniformLocation(prog, 'uSunDir')
      };

      setLoadingStage('MEMUAT TEKSTUR...', 'Membuat tekstur alam prosedural');
      try {
        textures = Tex.createProceduralTextures(gl) || {};
      } catch (texErr) {
        textures = {};
        showError('Tekstur prosedural gagal dimuat (' + texErr.message + '), memakai warna dasar.');
      }

      setLoadingStage('MEMBANGUN DUNIA...', 'Menyiapkan medan, kastil, pepohonan & karakter');
      meshes = Meshes.createCoreMeshes(gl);
      terrainMesh = Terrain.buildTerrainMesh(gl, Meshes.uploadMesh);
      riverMesh = Terrain.buildRiverMesh(gl, Meshes.uploadMesh);

      webglReady = true;
      logDiag('Realistic Mystic Forest 3D initialized cleanly', false);
      return true;
    } catch (e) {
      webglReady = false;
      showError('Inisialisasi scene 3D gagal: ' + e.message + ' (memakai mode fallback 3D)');
      return false;
    }
  }

  glCanvas.addEventListener('webglcontextlost', function (e) {
    e.preventDefault();
    webglReady = false;
    showError('Konteks WebGL terputus, beralih ke mode fallback 3D.');
  }, false);

  glCanvas.addEventListener('webglcontextrestored', function () {
    initWebGLResources();
  }, false);

  let activeVP = M.mat4Identity();
  function drawMesh(mesh, modelMat, vpMat, color, emissive, tex, isTransparent, opts) {
    if (!webglReady || !gl || !mesh || !mesh.posBuf || !mesh.count) return;
    const o = opts || {};
    const mvp = M.mat4Multiply(vpMat, modelMat);

    if (locs.pos >= 0) {
      gl.bindBuffer(gl.ARRAY_BUFFER, mesh.posBuf);
      gl.enableVertexAttribArray(locs.pos);
      gl.vertexAttribPointer(locs.pos, 3, gl.FLOAT, false, 0, 0);
    }

    if (locs.normal >= 0) {
      gl.bindBuffer(gl.ARRAY_BUFFER, mesh.normBuf);
      gl.enableVertexAttribArray(locs.normal);
      gl.vertexAttribPointer(locs.normal, 3, gl.FLOAT, false, 0, 0);
    }

    if (locs.uv >= 0) {
      gl.bindBuffer(gl.ARRAY_BUFFER, mesh.uvBuf);
      gl.enableVertexAttribArray(locs.uv);
      gl.vertexAttribPointer(locs.uv, 2, gl.FLOAT, false, 0, 0);
    }

    if (locs.vertColor >= 0) {
      if (mesh.colBuf) {
        gl.bindBuffer(gl.ARRAY_BUFFER, mesh.colBuf);
        gl.enableVertexAttribArray(locs.vertColor);
        gl.vertexAttribPointer(locs.vertColor, 3, gl.FLOAT, false, 0, 0);
      } else {
        gl.disableVertexAttribArray(locs.vertColor);
        gl.vertexAttrib3f(locs.vertColor, 1.0, 1.0, 1.0);
      }
    }

    const activeTex = tex || textures.white || null;
    gl.activeTexture(gl.TEXTURE0);
    gl.bindTexture(gl.TEXTURE_2D, activeTex);
    gl.uniform1i(locs.tex, 0);
    if (tex) {
      gl.uniform1f(locs.useTex, o.texBlend !== undefined ? o.texBlend : 0.92);
    } else {
      gl.uniform1f(locs.useTex, 0.0);
    }

    if (isTransparent) {
      gl.enable(gl.BLEND);
      gl.blendFunc(gl.SRC_ALPHA, gl.ONE_MINUS_SRC_ALPHA);
      gl.depthMask(false);
    } else {
      gl.disable(gl.BLEND);
      gl.depthMask(true);
    }

    gl.uniformMatrix4fv(locs.mvp, false, mvp);
    gl.uniformMatrix4fv(locs.model, false, modelMat);
    gl.uniform2f(locs.uvOffset, o.uvX || 0, o.uvY || 0);
    gl.uniform1f(locs.sway, o.sway || 0);
    gl.uniform3fv(locs.color, color);
    gl.uniform3fv(locs.emissive, emissive || [0, 0, 0]);
    gl.uniform1f(locs.alpha, o.alpha !== undefined ? o.alpha : 1.0);
    gl.uniform1f(locs.specPow, o.specPow || 20.0);
    gl.drawArrays(gl.TRIANGLES, 0, mesh.count);

    if (isTransparent) {
      gl.depthMask(true);
      gl.disable(gl.BLEND);
    }
  }

  // ---- Audio Synthesizer ----
  const audio = {
    ctx: null,
    volume: 0.65,
    muted: false,
    ensure() {
      if (this.muted) return null;
      if (!this.ctx && (window.AudioContext || window.webkitAudioContext)) {
        const AC = window.AudioContext || window.webkitAudioContext;
        this.ctx = new AC();
      }
      if (this.ctx && this.ctx.state === 'suspended') {
        this.ctx.resume().catch(() => {});
      }
      return this.ctx;
    },
    beep(freq, dur, type) {
      try {
        const ctx = this.ensure();
        if (!ctx || this.muted) return;
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = type || 'triangle';
        osc.frequency.setValueAtTime(freq, ctx.currentTime);
        gain.gain.setValueAtTime(0.12 * this.volume, ctx.currentTime);
        gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + dur);
        osc.connect(gain);
        gain.connect(ctx.destination);
        osc.start();
        osc.stop(ctx.currentTime + dur);
      } catch (e) {}
    }
  };

  // ---- World State ----
  const spawnGroundY = Terrain.getTerrainHeight(0, 10);
  const initialCamZ = 10 + 6.6;
  const initialCamY = Math.max(spawnGroundY + 3.45, Terrain.getTerrainHeight(0, initialCamZ) + 1.2);

  const state = {
    time: 0,
    quality: 'MEDIUM',
    cameraMode: 'THIRD_PERSON',
    camDist: 6.6,
    camYaw: Math.PI, // Look north (-Z) toward river, bridge, and castle
    camPitch: 0.24,
    smoothCam: [0, initialCamY, initialCamZ],
    joyX: 0,
    joyY: 0,
    keys: {},
    player: {
      name: '@Deni_Ginanjar',
      x: 0,
      y: spawnGroundY,
      z: 10,
      vy: 0,
      yaw: Math.PI,
      moveSpeed: 0,
      gender: 'MALE',
      accent: [0.0, 0.9, 1.0],
      attackTimer: 0,
      skillTimer: 0,
      defendTimer: 0,
      walkPhase: 0,
      hp: 120,
      maxHp: 120
    },
    remotePlayers: [],
    monster: { x: 5.0, z: -2.0, hp: 180, maxHp: 180, hitFlash: 0, alive: true },
    dragon: { active: false, x: 0, y: 10, z: -15, hp: 450, maxHp: 450, hitFlash: 0 },
    chest: { x: -6.8, z: 1.8, opened: false },
    portal: { x: 0, z: -16.5, active: false },
    checkpoint: { x: -3.6, z: 5.2, reached: false },
    trees: [],
    rocks: [],
    grass: [],
    colliders: []
  };

  function initForestWorld() {
    const treeSeeds = [
      [-12, -12, 1.35], [-17, -4, 1.5], [-13, 6, 1.25], [-19, 13, 1.45],
      [12, -13, 1.4], [17, -4, 1.3], [14, 7, 1.5], [19, 14, 1.35],
      [-10, -19, 1.6], [10, -20, 1.55], [-22, -16, 1.75], [22, -16, 1.65],
      [-12, 17, 1.3], [12, 18, 1.35], [22, 2, 1.45], [-22, 1, 1.45],
      [-7.5, 13, 1.15], [8.5, 12, 1.25], [-15, -24, 1.6], [15, -24, 1.6],
      [-26, -8, 1.7], [26, -7, 1.7], [-25, 10, 1.5], [25, 11, 1.5],
      [-5.5, -14, 1.2], [6.5, -14, 1.25]
    ];
    state.trees = treeSeeds.map(([x, z, s], idx) => ({
      x, z, y: Terrain.getTerrainHeight(x, z), s, rot: idx * 1.1
    }));
    state.colliders = treeSeeds.map(([x, z]) => ({ x, z, r: 0.75 }));

    const rockSeeds = [
      [-8.5, 2.8, 1.1], [8.2, -1.2, 1.3], [-4.8, -10.8, 1.0],
      [6.4, -11.4, 1.2], [10.5, 4.8, 0.95], [-10.2, -3.5, 1.15],
      [3.8, -4.5, 0.8], [-3.2, -4.8, 0.85], [14.5, -15, 1.6], [-14.5, -15, 1.5]
    ];
    state.rocks = rockSeeds.map(([x, z, s], idx) => ({
      x, z, y: Terrain.getTerrainHeight(x, z), s, rot: idx * 0.7
    }));
    state.rocks.forEach(r => state.colliders.push({ x: r.x, z: r.z, r: r.s * 0.72 }));

    state.grass = [];
    for (let i = 0; i < 72; i++) {
      const ang = i * 2.3999;
      const dist = 3.5 + (i % 9) * 2.6;
      const gx = Math.cos(ang) * dist;
      const gz = Math.sin(ang) * dist;
      const rz = Terrain.riverCenterZ(gx);
      if (Math.abs(gz - rz) > 3.6 && Math.abs(gx - Terrain.pathCenterX(gz)) > 1.8) {
        state.grass.push({
          x: gx,
          z: gz,
          y: Terrain.getTerrainHeight(gx, gz),
          s: 0.85 + (i % 4) * 0.25,
          tint: i % 3 === 0 ? [0.42, 0.74, 0.28] : (i % 3 === 1 ? [0.28, 0.62, 0.26] : [0.58, 0.72, 0.25])
        });
      }
    }

    state.colliders.push({ x: -8.5, z: -26.5, r: 2.4 });
    state.colliders.push({ x: 8.5, z: -26.5, r: 2.4 });
    state.colliders.push({ x: 0, z: -29.5, r: 5.5 });
  }
  initForestWorld();
  initWebGLResources();

  function parseHexRgb(hex) {
    if (!hex || hex[0] !== '#' || hex.length !== 7) return [0, 0.9, 1];
    return [
      parseInt(hex.slice(1, 3), 16) / 255,
      parseInt(hex.slice(3, 5), 16) / 255,
      parseInt(hex.slice(5, 7), 16) / 255
    ];
  }

  // ---- Organic Multi-Branch Tree Renderer ----
  function drawOrganicTree(t, vp) {
    const { x, y, z, s, rot } = t;
    drawMesh(meshes.quad, M.mat4TRS(x, y + 0.04, z, 0, 0, 0, 4.2 * s, 1, 4.2 * s), vp, [1,1,1], [0,0,0], textures.shadow, true);

    const trunkH = 3.2 * s;
    drawMesh(meshes.trunk, M.mat4TRS(x, y - 0.1, z, 0, rot, 0, 0.95 * s, trunkH, 0.95 * s), vp, [0.58, 0.42, 0.30], [0,0,0], textures.bark);

    for (let b = 0; b < 3; b++) {
      const ba = rot + b * 2.09;
      const bx = x + Math.cos(ba) * 0.45 * s;
      const bz = z + Math.sin(ba) * 0.45 * s;
      drawMesh(meshes.trunk, M.mat4TRS(bx, y + trunkH * 0.72, bz, Math.sin(ba) * 0.55, ba, Math.cos(ba) * 0.55, 0.45 * s, 1.8 * s, 0.45 * s), vp, [0.54, 0.39, 0.28], [0,0,0], textures.bark);
    }

    const clusters = [
      [0, 3.6, 0, 2.7, 2.1, 2.7, [0.36, 0.70, 0.32]],
      [-1.1, 3.1, 0.7, 2.0, 1.7, 2.0, [0.28, 0.58, 0.26]],
      [1.15, 3.2, -0.6, 2.1, 1.8, 2.1, [0.46, 0.76, 0.34]],
      [0.2, 4.3, -0.3, 1.9, 1.5, 1.9, [0.52, 0.80, 0.36]],
      [-0.4, 3.0, -1.1, 1.8, 1.6, 1.8, [0.32, 0.62, 0.28]]
    ];
    for (const [cx, cy, cz, sx, sy, sz, col] of clusters) {
      const ca = Math.cos(rot), sa = Math.sin(rot);
      const wx = x + (cx * ca - cz * sa) * s;
      const wz = z + (cx * sa + cz * ca) * s;
      drawMesh(meshes.foliageCluster, M.mat4TRS(wx, y + cy * s, wz, 0, rot, 0, sx * s, sy * s, sz * s), vp, col, [0,0,0], textures.foliage);
    }
  }

  // ---- Arched Stone Bridge & Grand Fantasy Castle ----
  function drawBridgeAndCastle(vp) {
    const bx = Terrain.pathCenterX(-7.0);
    const bz = Terrain.riverCenterZ(bx);
    drawMesh(meshes.castleBox, M.mat4TRS(bx, 0.22, bz, 0, 0.08, 0, 4.2, 0.45, 7.6), vp, [0.85, 0.82, 0.76], [0,0,0], textures.stone);
    drawMesh(meshes.castleBox, M.mat4TRS(bx - 1.9, 0.75, bz, 0, 0.08, 0, 0.38, 0.75, 7.6), vp, [0.78, 0.76, 0.72], [0,0,0], textures.stone);
    drawMesh(meshes.castleBox, M.mat4TRS(bx + 1.9, 0.75, bz, 0, 0.08, 0, 0.38, 0.75, 7.6), vp, [0.78, 0.76, 0.72], [0,0,0], textures.stone);

    const cy = Terrain.getTerrainHeight(0, -27);
    drawMesh(meshes.castleBox, M.mat4TRS(-5.8, cy + 3.2, -26.5, 0, 0, 0, 7.2, 6.4, 2.6), vp, [0.80, 0.84, 0.92], [0,0,0], textures.stone);
    drawMesh(meshes.castleBox, M.mat4TRS(5.8, cy + 3.2, -26.5, 0, 0, 0, 7.2, 6.4, 2.6), vp, [0.80, 0.84, 0.92], [0,0,0], textures.stone);
    drawMesh(meshes.castleBox, M.mat4TRS(0, cy + 5.8, -29.5, 0, 0, 0, 9.5, 11.5, 6.5), vp, [0.86, 0.88, 0.96], [0,0,0], textures.stone);
    drawMesh(meshes.spire, M.mat4TRS(0, cy + 11.5, -29.5, 0, 0, 0, 6.5, 6.2, 6.5), vp, [0.22, 0.30, 0.56]);

    const towers = [
      [-8.5, -26.0, 9.0, 2.6],
      [8.5, -26.0, 9.0, 2.6],
      [-4.2, -28.0, 12.2, 2.3],
      [4.2, -28.0, 12.2, 2.3]
    ];
    for (const [tx, tz, th, tw] of towers) {
      drawMesh(meshes.trunk, M.mat4TRS(tx, cy, tz, 0, 0, 0, tw * 1.4, th, tw * 1.4), vp, [0.82, 0.85, 0.94], [0,0,0], textures.stone);
      drawMesh(meshes.spire, M.mat4TRS(tx, cy + th, tz, 0, 0, 0, tw * 1.6, 3.8, tw * 1.6), vp, [0.24, 0.32, 0.62]);
    }
  }

  function renderWebGL(w, h, eye, vp) {
    gl.viewport(0, 0, w, h);
    gl.enable(gl.DEPTH_TEST);
    gl.clearColor(0.32, 0.54, 0.80, 1.0);
    gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);

    gl.uniform3fv(locs.fogColor, [0.46, 0.64, 0.82]);
    gl.uniform1f(locs.fogDensity, state.quality === 'LOW' ? 0.017 : 0.011);
    gl.uniform3fv(locs.camPos, eye);
    gl.uniform3fv(locs.sunDir, [0.55, 0.78, 0.42]);

    // Golden Sun
    drawMesh(meshes.sphere, M.mat4TRS(32, 28, -56, 0, 0, 0, 7.5, 7.5, 7.5), vp, [1.0, 0.92, 0.68], [1.0, 0.85, 0.50]);

    // Terrain & River
    drawMesh(terrainMesh, M.mat4Identity(), vp, [1.0, 1.0, 1.0], [0,0,0], textures.terrain, false, { texBlend: 0.72 });
    drawMesh(
      riverMesh,
      M.mat4Identity(),
      vp,
      [0.40, 0.82, 1.0],
      [0.04, 0.16, 0.28],
      textures.water,
      true,
      { uvX: state.time * 0.18, uvY: state.time * 0.05, alpha: 0.86, specPow: 64.0 }
    );

    drawBridgeAndCastle(vp);

    for (const r of state.rocks) {
      drawMesh(meshes.rock, M.mat4TRS(r.x, r.y + 0.3 * r.s, r.z, 0.15, r.rot, 0.1, 1.5 * r.s, 0.95 * r.s, 1.3 * r.s), vp, [0.74, 0.76, 0.80], [0,0,0], textures.rock);
    }

    const grassLimit = state.quality === 'LOW' ? 18 : (state.quality === 'MEDIUM' ? 38 : state.grass.length);
    const grassCount = Math.min(grassLimit, state.grass.length);
    for (let i = 0; i < grassCount; i++) {
      const g = state.grass[i];
      drawMesh(meshes.grassTuft, M.mat4TRS(g.x, g.y - 0.04, g.z, 0, i * 0.9, 0, g.s, g.s, g.s), vp, g.tint, [0,0,0], null, false, { sway: state.time * 2.2 + i });
    }

    const treeLimit = state.quality === 'LOW' ? 14 : (state.quality === 'MEDIUM' ? 20 : state.trees.length);
    const treeCount = Math.min(treeLimit, state.trees.length);
    for (let i = 0; i < treeCount; i++) {
      drawOrganicTree(state.trees[i], vp);
    }

    const cp = state.checkpoint;
    const cpY = Terrain.getTerrainHeight(cp.x, cp.z);
    const cpCol = cp.reached ? [0.1, 0.95, 0.65] : [0.1, 0.85, 1.0];
    drawMesh(meshes.spire, M.mat4TRS(cp.x, cpY, cp.z, 0, state.time, 0, 0.85, 2.5, 0.85), vp, cpCol, [cpCol[0]*0.5, cpCol[1]*0.5, cpCol[2]*0.5]);

    const ch = state.chest;
    const chY = Terrain.getTerrainHeight(ch.x, ch.z);
    drawMesh(meshes.box, M.mat4TRS(ch.x, chY + 0.35, ch.z, 0, 0.4, 0, 1.1, 0.65, 0.8), vp, [0.58, 0.36, 0.16], [0,0,0], textures.bark);
    drawMesh(meshes.box, M.mat4TRS(ch.x, chY + 0.78, ch.z, ch.opened ? -0.85 : 0, 0.4, 0, 1.15, 0.24, 0.84), vp, [0.98, 0.76, 0.18], ch.opened ? [0.6, 0.45, 0.08] : [0.22, 0.15, 0.03]);

    const po = state.portal;
    const poY = Terrain.getTerrainHeight(po.x, po.z);
    const portalEm = po.active ? [0.75, 0.28, 1.0] : [0.28, 0.14, 0.52];
    drawMesh(meshes.sphere, M.mat4TRS(po.x, poY + 2.1, po.z, 0, state.time * 1.4, 0, 2.8, 3.6, 0.35), vp, [0.62, 0.25, 0.98], portalEm);

    const mon = state.monster;
    if (mon.alive) {
      const my = Terrain.getTerrainHeight(mon.x, mon.z);
      const bob = Math.sin(state.time * 3.2) * 0.14;
      const mCol = mon.hitFlash > 0 ? [1.0, 0.3, 0.3] : [0.32, 0.76, 0.44];
      const mEm = mon.hitFlash > 0 ? [0.8, 0.1, 0.1] : [0.04, 0.18, 0.08];
      drawMesh(meshes.quad, M.mat4TRS(mon.x, my + 0.04, mon.z, 0, 0, 0, 2.1, 1, 2.1), vp, [1,1,1], [0,0,0], textures.shadow, true);
      drawMesh(meshes.rock, M.mat4TRS(mon.x, my + 1.1 + bob, mon.z, 0, state.time * 0.8, 0, 1.6, 1.7, 1.4), vp, mCol, mEm, textures.rock);
      drawMesh(meshes.sphere, M.mat4TRS(mon.x - 0.35, my + 1.5 + bob, mon.z + 0.6, 0, 0, 0, 0.24, 0.24, 0.24), vp, [1, 0.2, 0.3], [0.9, 0.1, 0.2]);
      drawMesh(meshes.sphere, M.mat4TRS(mon.x + 0.35, my + 1.5 + bob, mon.z + 0.6, 0, 0, 0, 0.24, 0.24, 0.24), vp, [1, 0.2, 0.3], [0.9, 0.1, 0.2]);
    }

    if (state.dragon.active) {
      const dr = state.dragon;
      const dx = Math.sin(state.time * 0.65) * 10;
      const dz = -11 + Math.cos(state.time * 0.65) * 6;
      const dy = 7.5 + Math.sin(state.time * 2.1) * 0.85;
      dr.x = dx; dr.y = dy; dr.z = dz;
      const dCol = dr.hitFlash > 0 ? [1, 0.4, 0.2] : [0.52, 0.16, 0.30];
      drawMesh(meshes.torsoMale, M.mat4TRS(dx, dy, dz, Math.PI * 0.5, -state.time * 0.65, 0, 3.2, 4.5, 2.2), vp, dCol, [0.75, 0.15, 0.08]);
      const flap = Math.sin(state.time * 5.2) * 0.45;
      drawMesh(meshes.box, M.mat4TRS(dx - 2.8, dy + 0.4, dz, 0, 0, flap, 4.2, 0.14, 1.9), vp, [0.28, 0.10, 0.32], [0.4, 0.06, 0.28]);
      drawMesh(meshes.box, M.mat4TRS(dx + 2.8, dy + 0.4, dz, 0, 0, -flap, 4.2, 0.14, 1.9), vp, [0.28, 0.10, 0.32], [0.4, 0.06, 0.28]);
    }

    const p = state.player;
    if (p.skillTimer > 0) {
      const progRatio = 1.0 - (p.skillTimer / 0.65);
      const rad = 2.0 + progRatio * 10.0;
      drawMesh(meshes.sphere, M.mat4TRS(p.x, p.y + 0.25, p.z, 0, state.time * 4, 0, rad, 0.25, rad), vp, [0.1, 0.9, 1.0], [0.2, 0.8, 1.0], null, true, { alpha: 0.45 });
    }

    const pGroundY = Terrain.getTerrainHeight(p.x, p.z);
    Chars.drawAdventurer({ draw: drawMesh, meshes, textures, vp, time: state.time }, {
      x: p.x, y: p.y, z: p.z, yaw: p.yaw,
      moveSpeed: p.moveSpeed,
      isJumping: p.y > pGroundY + 0.1,
      walkPhase: p.walkPhase,
      attackTimer: p.attackTimer,
      defendTimer: p.defendTimer,
      gender: p.gender,
      accent: p.accent,
      hideHead: state.cameraMode === 'FIRST_PERSON',
      groundY: pGroundY
    });

    for (const rp of state.remotePlayers) {
      const ry = Terrain.getTerrainHeight(rp.x, rp.z);
      Chars.drawAdventurer({ draw: drawMesh, meshes, textures, vp, time: state.time }, {
        x: rp.x, y: ry, z: rp.z, yaw: rp.yaw || 0,
        moveSpeed: 0.55,
        isJumping: false,
        walkPhase: state.time * 7 + (rp.x || 0),
        attackTimer: 0,
        defendTimer: 0,
        gender: rp.gender || 'MALE',
        accent: parseHexRgb(rp.accentHex),
        hideHead: false,
        groundY: ry
      });
    }
  }

  // ---- Software Projected 3D Fallback (Guaranteed visible Mystic Forest even without WebGL) ----
  function renderSoftware3DFallback(w, h, vp) {
    const sky = labelCtx.createLinearGradient(0, 0, 0, h);
    sky.addColorStop(0, '#1e4273');
    sky.addColorStop(0.52, '#4f82b5');
    sky.addColorStop(0.53, '#33622d');
    sky.addColorStop(1, '#1e4422');
    labelCtx.fillStyle = sky;
    labelCtx.fillRect(0, 0, w, h);

    // Terrain grid & river lines
    labelCtx.strokeStyle = 'rgba(116, 178, 86, 0.35)';
    labelCtx.lineWidth = 1;
    for (let z = -28; z <= 22; z += 4) {
      let started = false;
      labelCtx.beginPath();
      for (let x = -28; x <= 28; x += 4) {
        const y = Terrain.getTerrainHeight(x, z);
        const pt = M.projectPoint(vp, x, y, z, w, h);
        if (pt) {
          if (!started) { labelCtx.moveTo(pt.x, pt.y); started = true; }
          else labelCtx.lineTo(pt.x, pt.y);
        }
      }
      labelCtx.stroke();
    }

    // Castle silhouette
    const castlePt = M.projectPoint(vp, 0, Terrain.getTerrainHeight(0, -27) + 4, -28, w, h);
    if (castlePt) {
      const s = Math.max(18, 220 / castlePt.depth);
      labelCtx.fillStyle = '#52607d';
      labelCtx.fillRect(castlePt.x - s * 1.4, castlePt.y - s, s * 2.8, s * 1.5);
      labelCtx.fillStyle = '#2d3f6b';
      labelCtx.beginPath();
      labelCtx.moveTo(castlePt.x - s * 0.6, castlePt.y - s);
      labelCtx.lineTo(castlePt.x, castlePt.y - s * 1.9);
      labelCtx.lineTo(castlePt.x + s * 0.6, castlePt.y - s);
      labelCtx.closePath();
      labelCtx.fill();
    }

    // Depth-sorted entities
    const items = [];
    for (const t of state.trees) {
      items.push({ kind: 'TREE', x: t.x, y: t.y, z: t.z, s: t.s });
    }
    if (state.monster.alive) {
      items.push({ kind: 'MONSTER', x: state.monster.x, y: Terrain.getTerrainHeight(state.monster.x, state.monster.z), z: state.monster.z });
    }
    items.push({ kind: 'CHEST', x: state.chest.x, y: Terrain.getTerrainHeight(state.chest.x, state.chest.z), z: state.chest.z });
    items.push({ kind: 'PORTAL', x: state.portal.x, y: Terrain.getTerrainHeight(state.portal.x, state.portal.z), z: state.portal.z });
    if (state.cameraMode !== 'FIRST_PERSON') {
      items.push({ kind: 'PLAYER', x: state.player.x, y: state.player.y, z: state.player.z });
    }
    for (const rp of state.remotePlayers) {
      items.push({ kind: 'REMOTE', x: rp.x, y: Terrain.getTerrainHeight(rp.x, rp.z), z: rp.z, col: rp.accentHex || '#9D4EDD' });
    }

    const projected = items.map(it => {
      const p = M.projectPoint(vp, it.x, it.y + 1, it.z, w, h);
      return p ? { it, p } : null;
    }).filter(Boolean).sort((a, b) => b.p.depth - a.p.depth);

    for (const { it, p } of projected) {
      const sc = Math.max(8, 120 / p.depth);
      if (it.kind === 'TREE') {
        labelCtx.fillStyle = '#4f3828';
        labelCtx.fillRect(p.x - sc * 0.14, p.y - sc * 0.3, sc * 0.28, sc * 0.9);
        labelCtx.fillStyle = '#2d6a32';
        labelCtx.beginPath();
        labelCtx.arc(p.x, p.y - sc * 0.65, sc * 0.65, 0, Math.PI * 2);
        labelCtx.fill();
      } else if (it.kind === 'MONSTER') {
        labelCtx.fillStyle = '#3dc26a';
        labelCtx.beginPath();
        labelCtx.arc(p.x, p.y, sc * 0.55, 0, Math.PI * 2);
        labelCtx.fill();
      } else if (it.kind === 'CHEST') {
        labelCtx.fillStyle = '#d99a26';
        labelCtx.fillRect(p.x - sc * 0.35, p.y, sc * 0.7, sc * 0.45);
      } else if (it.kind === 'PORTAL') {
        labelCtx.strokeStyle = '#b45cff';
        labelCtx.lineWidth = 3;
        labelCtx.beginPath();
        labelCtx.ellipse(p.x, p.y - sc * 0.4, sc * 0.5, sc * 0.85, 0, 0, Math.PI * 2);
        labelCtx.stroke();
      } else if (it.kind === 'PLAYER' || it.kind === 'REMOTE') {
        labelCtx.fillStyle = it.kind === 'PLAYER' ? '#00E5FF' : it.col;
        labelCtx.fillRect(p.x - sc * 0.22, p.y - sc * 0.5, sc * 0.44, sc * 0.75);
        labelCtx.fillStyle = '#f2c29b';
        labelCtx.beginPath();
        labelCtx.arc(p.x, p.y - sc * 0.72, sc * 0.20, 0, Math.PI * 2);
        labelCtx.fill();
      }
    }
  }

  function resizeCanvases() {
    const cssW = glCanvas.clientWidth || window.innerWidth || 0;
    const cssH = glCanvas.clientHeight || window.innerHeight || 0;
    if (cssW < 16 || cssH < 16) return null;

    const dpr = state.quality === 'LOW' ? 0.65 : (state.quality === 'HIGH' ? Math.min(window.devicePixelRatio || 1, 1.75) : 0.92);
    const w = Math.max(16, Math.floor(cssW * dpr));
    const h = Math.max(16, Math.floor(cssH * dpr));

    if (glCanvas.width !== w || glCanvas.height !== h) {
      glCanvas.width = w;
      glCanvas.height = h;
    }
    if (labelCanvas.width !== cssW || labelCanvas.height !== cssH) {
      labelCanvas.width = cssW;
      labelCanvas.height = cssH;
    }
    return { cssW, cssH, w, h };
  }

  window.addEventListener('resize', resizeCanvases);
  window.addEventListener('orientationchange', resizeCanvases);
  if (typeof ResizeObserver === 'function' && glCanvas) {
    new ResizeObserver(resizeCanvases).observe(glCanvas);
  }

  function renderScene(dt) {
    const dims = resizeCanvases();
    if (!dims) return;
    const { cssW, cssH, w, h } = dims;

    const p = state.player;
    const isFP = state.cameraMode === 'FIRST_PERSON';
    let targetEye, center;
    if (isFP) {
      targetEye = [p.x, p.y + 1.62, p.z];
      center = [
        p.x + Math.sin(state.camYaw) * 6,
        p.y + 1.62 - Math.sin(state.camPitch) * 3.5,
        p.z + Math.cos(state.camYaw) * 6
      ];
      state.smoothCam = targetEye;
    } else {
      const dist = state.camDist;
      const desiredX = p.x - Math.sin(state.camYaw) * dist;
      const desiredZ = p.z - Math.cos(state.camYaw) * dist;
      const desiredY = p.y + 1.9 + Math.sin(state.camPitch) * (dist * 0.65);

      const groundAtCam = Terrain.getTerrainHeight(desiredX, desiredZ);
      const clampedY = Math.max(desiredY, groundAtCam + 0.85);

      const lerpFactor = Math.min(1, dt * 10);
      state.smoothCam[0] += (desiredX - state.smoothCam[0]) * lerpFactor;
      state.smoothCam[1] += (clampedY - state.smoothCam[1]) * lerpFactor;
      state.smoothCam[2] += (desiredZ - state.smoothCam[2]) * lerpFactor;

      targetEye = state.smoothCam;
      center = [p.x, p.y + 1.35, p.z];
    }

    const proj = M.mat4Perspective(58 * Math.PI / 180, cssW / cssH, 0.15, 130);
    const view = M.mat4LookAt(targetEye, center, [0, 1, 0]);
    activeVP = M.mat4Multiply(proj, view);

    labelCtx.clearRect(0, 0, cssW, cssH);

    let usedWebGL = false;
    if (webglReady) {
      try {
        renderWebGL(w, h, targetEye, activeVP);
        usedWebGL = true;
      } catch (renderErr) {
        webglReady = false;
        showError('Render WebGL error: ' + renderErr.message + ' (beralih ke mode fallback 3D)');
      }
    }

    if (!usedWebGL) {
      renderSoftware3DFallback(cssW, cssH, activeVP);
    }

    // ---- Crisp Floating Nameplates ----
    labelCtx.font = 'bold 11px sans-serif';
    labelCtx.textAlign = 'center';

    function drawTag(tx, ty, tz, text, color) {
      const projPt = M.projectPoint(activeVP, tx, ty, tz, cssW, cssH);
      if (!projPt || projPt.depth > 48) return;
      const pad = 6;
      const tw = labelCtx.measureText(text).width + pad * 2;
      labelCtx.fillStyle = 'rgba(5, 8, 22, 0.74)';
      labelCtx.fillRect(projPt.x - tw / 2, projPt.y - 16, tw, 18);
      labelCtx.strokeStyle = color;
      labelCtx.lineWidth = 1;
      labelCtx.strokeRect(projPt.x - tw / 2, projPt.y - 16, tw, 18);
      labelCtx.fillStyle = '#FFFFFF';
      labelCtx.fillText(text, projPt.x, projPt.y - 3);
    }

    if (!isFP) drawTag(p.x, p.y + 2.25, p.z, p.name, '#00E5FF');
    for (const rp of state.remotePlayers) {
      const ry = Terrain.getTerrainHeight(rp.x, rp.z);
      drawTag(rp.x, ry + 2.25, rp.z, rp.name, rp.accentHex || '#9D4EDD');
    }
    if (state.monster.alive) {
      const my = Terrain.getTerrainHeight(state.monster.x, state.monster.z);
      drawTag(state.monster.x, my + 2.45, state.monster.z, `Forest Guardian (${state.monster.hp}/${state.monster.maxHp})`, '#FF3B6B');
    }
    if (state.dragon.active) {
      drawTag(state.dragon.x, state.dragon.y + 2.0, state.dragon.z, `Dragon Boss (${state.dragon.hp})`, '#FFB703');
    }
    const chY = Terrain.getTerrainHeight(state.chest.x, state.chest.z);
    drawTag(state.chest.x, chY + 1.4, state.chest.z, state.chest.opened ? 'Peti Terbuka' : 'Peti Rahasia [E]', '#FFB703');
    const poY = Terrain.getTerrainHeight(state.portal.x, state.portal.z);
    drawTag(state.portal.x, poY + 4.1, state.portal.z, state.portal.active ? 'Portal Aktif!' : 'Portal Mystic', '#9D4EDD');

    const modeTag = usedWebGL ? 'WebGL 3D' : 'Fallback 3D';
    statusPill.textContent = `MYSTIC FOREST • ${isFP ? 'FIRST PERSON' : 'THIRD PERSON'} • ${state.quality} • ${modeTag}`;
    markReady(modeTag);
  }

  // ---- Movement, Terrain Grounding & Collisions ----
  function updateMovement(dt) {
    const p = state.player;
    let mx = state.joyX;
    let my = state.joyY;

    if (state.keys['KeyW'] || state.keys['ArrowUp']) my += 1;
    if (state.keys['KeyS'] || state.keys['ArrowDown']) my -= 1;
    if (state.keys['KeyA'] || state.keys['ArrowLeft']) mx -= 1;
    if (state.keys['KeyD'] || state.keys['ArrowRight']) mx += 1;

    const mag = Math.min(1, Math.hypot(mx, my));
    p.moveSpeed = mag;

    if (mag > 0.04) {
      const nx = mx / Math.max(1, Math.hypot(mx, my));
      const ny = my / Math.max(1, Math.hypot(mx, my));
      const fwdX = Math.sin(state.camYaw);
      const fwdZ = Math.cos(state.camYaw);
      const rightX = -Math.cos(state.camYaw);
      const rightZ = Math.sin(state.camYaw);

      const speed = 4.2 + mag * 4.2;
      const vx = (fwdX * ny + rightX * nx) * speed * dt;
      const vz = (fwdZ * ny + rightZ * nx) * speed * dt;

      let nextX = Math.max(-28, Math.min(28, p.x + vx));
      let nextZ = Math.max(-24, Math.min(24, p.z + vz));

      for (const c of state.colliders) {
        const dx = nextX - c.x;
        const dz = nextZ - c.z;
        const dist = Math.hypot(dx, dz);
        const minDist = c.r + 0.50;
        if (dist < minDist && dist > 0.001) {
          nextX = c.x + (dx / dist) * minDist;
          nextZ = c.z + (dz / dist) * minDist;
        }
      }

      p.x = nextX;
      p.z = nextZ;
      p.yaw = Math.atan2(vx, vz);
      p.walkPhase += dt * (6.5 + mag * 6.5);
    }

    const groundY = Terrain.getTerrainHeight(p.x, p.z);
    if (p.y > groundY || p.vy > 0) {
      p.y += p.vy * dt;
      p.vy -= 18 * dt;
      if (p.y <= groundY) {
        p.y = groundY;
        p.vy = 0;
      }
    } else {
      p.y = groundY;
    }

    if (p.attackTimer > 0) p.attackTimer = Math.max(0, p.attackTimer - dt);
    if (p.skillTimer > 0) p.skillTimer = Math.max(0, p.skillTimer - dt);
    if (p.defendTimer > 0) p.defendTimer = Math.max(0, p.defendTimer - dt);
    if (state.monster.hitFlash > 0) state.monster.hitFlash = Math.max(0, state.monster.hitFlash - dt);
    if (state.dragon.hitFlash > 0) state.dragon.hitFlash = Math.max(0, state.dragon.hitFlash - dt);

    const cpDist = Math.hypot(p.x - state.checkpoint.x, p.z - state.checkpoint.z);
    if (!state.checkpoint.reached && cpDist < 2.2) {
      state.checkpoint.reached = true;
      audio.beep(660, 0.2, 'sine');
      notifyHost('CHECKPOINT', { x: p.x, z: p.z });
    }
  }

  // ---- Input Listeners ----
  window.addEventListener('keydown', (e) => {
    state.keys[e.code] = true;
    if (e.code === 'Space') api.triggerJump();
    if (e.code === 'KeyF') api.triggerAttack();
    if (e.code === 'KeyQ') api.triggerSkill();
    if (e.code === 'KeyE') api.triggerInteract();
    if (e.code === 'KeyC') {
      api.setCameraMode(state.cameraMode === 'THIRD_PERSON' ? 'FIRST_PERSON' : 'THIRD_PERSON');
    }
  });
  window.addEventListener('keyup', (e) => { state.keys[e.code] = false; });

  const activePointers = new Map();
  let lastPinchDist = null;
  glCanvas.addEventListener('pointerdown', (e) => {
    activePointers.set(e.pointerId, { x: e.clientX, y: e.clientY });
  });
  window.addEventListener('pointermove', (e) => {
    if (!activePointers.has(e.pointerId)) return;
    const prev = activePointers.get(e.pointerId);
    const dx = e.clientX - prev.x;
    const dy = e.clientY - prev.y;
    activePointers.set(e.pointerId, { x: e.clientX, y: e.clientY });

    if (activePointers.size === 1) {
      state.camYaw -= dx * 0.008;
      state.camPitch = Math.max(-0.15, Math.min(0.82, state.camPitch + dy * 0.006));
    } else if (activePointers.size === 2) {
      const pts = Array.from(activePointers.values());
      const dist = Math.hypot(pts[0].x - pts[1].x, pts[0].y - pts[1].y);
      if (lastPinchDist !== null) {
        const delta = lastPinchDist - dist;
        state.camDist = Math.max(4.2, Math.min(10.5, state.camDist + delta * 0.02));
      }
      lastPinchDist = dist;
    }
  });
  function clearPointer(e) {
    activePointers.delete(e.pointerId);
    if (activePointers.size < 2) lastPinchDist = null;
  }
  window.addEventListener('pointerup', clearPointer);
  window.addEventListener('pointercancel', clearPointer);

  // ---- Android Bridge API ----
  const api = {
    resize: resizeCanvases,
    getStatus() {
      return { status: engineStatus, webglReady, error: lastErrorMsg };
    },
    setJoystick(x, y) {
      state.joyX = Math.max(-1, Math.min(1, Number(x) || 0));
      state.joyY = Math.max(-1, Math.min(1, Number(y) || 0));
    },
    setCameraMode(mode) {
      state.cameraMode = mode === 'FIRST_PERSON' ? 'FIRST_PERSON' : 'THIRD_PERSON';
      audio.beep(520, 0.08, 'sine');
    },
    setCameraDistance(dist) {
      state.camDist = Math.max(4.2, Math.min(10.5, Number(dist) || 6.6));
    },
    setGraphicsQuality(q) {
      state.quality = (q === 'LOW' || q === 'HIGH') ? q : 'MEDIUM';
    },
    setAudio(volume, muted) {
      audio.volume = Math.max(0, Math.min(1, Number(volume) || 0));
      audio.muted = Boolean(muted);
    },
    setPlayerConfig(name, gender, accentHex) {
      if (name) state.player.name = name;
      if (gender) state.player.gender = gender;
      if (accentHex) state.player.accent = parseHexRgb(accentHex);
    },
    setRemotePlayers(playersJson) {
      try {
        const list = typeof playersJson === 'string' ? JSON.parse(playersJson) : playersJson;
        if (Array.isArray(list)) state.remotePlayers = list;
      } catch (e) {}
    },
    triggerJump() {
      const groundY = Terrain.getTerrainHeight(state.player.x, state.player.z);
      if (state.player.y <= groundY + 0.08) {
        state.player.vy = 7.6;
        audio.beep(360, 0.12, 'triangle');
      }
    },
    triggerAttack() {
      state.player.attackTimer = 0.38;
      audio.beep(230, 0.11, 'sawtooth');
      const p = state.player;
      const dMon = Math.hypot(p.x - state.monster.x, p.z - state.monster.z);
      if (state.monster.alive && dMon < 5.5) {
        state.monster.hitFlash = 0.25;
        notifyHost('HIT_MONSTER', { distance: dMon });
      } else {
        notifyHost('ATTACK_SWING', { x: p.x, z: p.z });
      }
      if (state.dragon.active) {
        const dDrag = Math.hypot(p.x - state.dragon.x, p.z - state.dragon.z);
        if (dDrag < 16) {
          state.dragon.hitFlash = 0.25;
          notifyHost('HIT_DRAGON', { distance: dDrag });
        }
      }
    },
    triggerSkill() {
      state.player.skillTimer = 0.65;
      state.player.attackTimer = 0.45;
      audio.beep(540, 0.22, 'sine');
      const p = state.player;
      const dMon = Math.hypot(p.x - state.monster.x, p.z - state.monster.z);
      notifyHost('SKILL_NOVA', { hitMonster: Boolean(state.monster.alive && dMon < 9.5) });
    },
    triggerDefend() {
      state.player.defendTimer = 1.2;
      audio.beep(420, 0.14, 'sine');
    },
    triggerInteract() {
      const p = state.player;
      if (Math.hypot(p.x - state.chest.x, p.z - state.chest.z) < 4.5) {
        state.chest.opened = true;
        audio.beep(780, 0.24, 'triangle');
        notifyHost('OPEN_CHEST', {});
        return;
      }
      if (Math.hypot(p.x - state.portal.x, p.z - state.portal.z) < 5.5) {
        state.portal.active = true;
        audio.beep(620, 0.3, 'sine');
        notifyHost('ENTER_PORTAL', {});
        return;
      }
      notifyHost('EXPLORE_RUINS', { x: p.x, z: p.z });
    },
    syncWorldState(jsonStr) {
      try {
        const w = typeof jsonStr === 'string' ? JSON.parse(jsonStr) : jsonStr;
        if (typeof w.monsterHp === 'number') {
          state.monster.hp = w.monsterHp;
          state.monster.alive = w.monsterHp > 0;
        }
        if (typeof w.bossActive === 'boolean') state.dragon.active = w.bossActive;
        if (typeof w.bossHp === 'number') state.dragon.hp = w.bossHp;
        if (typeof w.portalActive === 'boolean') state.portal.active = w.portalActive;
        if (typeof w.chestOpenedCount === 'number' && w.chestOpenedCount > 0) state.chest.opened = true;
      } catch (e) {}
    }
  };

  global.DenzArena = api;

  let lastTs = performance.now();
  let syncCounter = 0;
  function frame(now) {
    try {
      const dt = Math.max(0.001, Math.min(0.05, ((now || performance.now()) - lastTs) / 1000));
      lastTs = now || performance.now();
      state.time += dt;

      updateMovement(dt);
      renderScene(dt);

      syncCounter++;
      if (syncCounter % 15 === 0) {
        notifyHost('POSITION', { x: state.player.x, z: state.player.z, yaw: state.player.yaw });
      }
    } catch (frameErr) {
      engineStatus = 'ERROR';
      if (loadingOverlay) loadingOverlay.classList.add('hidden');
      if (statusPill) statusPill.textContent = 'MYSTIC FOREST 3D • ERROR';
      showError('Render frame error: ' + (frameErr && frameErr.message ? frameErr.message : String(frameErr)));
    }
    requestAnimationFrame(frame);
  }
  requestAnimationFrame(frame);
})(window);
