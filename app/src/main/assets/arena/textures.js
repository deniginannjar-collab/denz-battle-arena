(function (global) {
  'use strict';

  function makeCanvasTexture(gl, size, drawFn, repeat) {
    try {
      const c = document.createElement('canvas');
      c.width = size;
      c.height = size;
      const ctx = c.getContext('2d');
      if (!ctx) return null;
      drawFn(ctx, size);

      const tex = gl.createTexture();
      if (!tex) return null;
      gl.bindTexture(gl.TEXTURE_2D, tex);
      gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, c);
      gl.generateMipmap(gl.TEXTURE_2D);
      gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR_MIPMAP_LINEAR);
      gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
      const wrap = repeat ? gl.REPEAT : gl.CLAMP_TO_EDGE;
      gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, wrap);
      gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, wrap);
      return tex;
    } catch (e) {
      return null;
    }
  }

  function makeWhiteTexture(gl) {
    const tex = gl.createTexture();
    if (!tex) return null;
    gl.bindTexture(gl.TEXTURE_2D, tex);
    gl.texImage2D(
      gl.TEXTURE_2D,
      0,
      gl.RGBA,
      1,
      1,
      0,
      gl.RGBA,
      gl.UNSIGNED_BYTE,
      new Uint8Array([255, 255, 255, 255])
    );
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.NEAREST);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.NEAREST);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
    return tex;
  }

  function createProceduralTextures(gl) {
    const white = makeWhiteTexture(gl);
    // 1. Lush forest meadow & soil variation texture
    const terrain = makeCanvasTexture(gl, 256, (ctx, s) => {
      ctx.fillStyle = '#3a6b35';
      ctx.fillRect(0, 0, s, s);
      for (let i = 0; i < 1600; i++) {
        const x = (i * 73) % s;
        const y = (i * 137) % s;
        const r = 2 + (i % 5);
        ctx.fillStyle = i % 3 === 0 ? 'rgba(92, 148, 62, 0.35)' : (i % 3 === 1 ? 'rgba(34, 72, 32, 0.35)' : 'rgba(130, 142, 74, 0.25)');
        ctx.fillRect(x, y, r, r * 2);
      }
    }, true);

    // 2. Natural Oak / Ancient Bark texture
    const bark = makeCanvasTexture(gl, 128, (ctx, s) => {
      ctx.fillStyle = '#4f3828';
      ctx.fillRect(0, 0, s, s);
      for (let x = 0; x < s; x += 4) {
        ctx.fillStyle = x % 8 === 0 ? 'rgba(34, 22, 14, 0.55)' : 'rgba(104, 78, 56, 0.35)';
        ctx.fillRect(x, 0, 3, s);
      }
      for (let i = 0; i < 180; i++) {
        ctx.fillStyle = i % 4 === 0 ? 'rgba(65, 102, 50, 0.35)' : 'rgba(28, 18, 12, 0.4)';
        ctx.fillRect((i * 29) % s, (i * 53) % s, 2, 12);
      }
    }, true);

    // 3. Leafy Canopy Foliage texture
    const foliage = makeCanvasTexture(gl, 128, (ctx, s) => {
      ctx.fillStyle = '#2d6a32';
      ctx.fillRect(0, 0, s, s);
      for (let i = 0; i < 420; i++) {
        const x = (i * 47) % s;
        const y = (i * 89) % s;
        ctx.fillStyle = i % 3 === 0 ? '#4d9442' : (i % 3 === 1 ? '#1e4d23' : '#73ab4b');
        ctx.beginPath();
        ctx.arc(x, y, 4 + (i % 5), 0, Math.PI * 2);
        ctx.fill();
      }
    }, true);

    // 4. Weathered Fantasy Castle Stone & Cobblestone
    const stone = makeCanvasTexture(gl, 256, (ctx, s) => {
      ctx.fillStyle = '#626c7f';
      ctx.fillRect(0, 0, s, s);
      const rows = 8;
      const rh = s / rows;
      for (let r = 0; r < rows; r++) {
        const offset = (r % 2) * 16;
        for (let c = -1; c < 8; c++) {
          const bx = c * 32 + offset;
          const by = r * rh;
          const shade = 92 + ((r * 13 + c * 29) % 28);
          ctx.fillStyle = `rgb(${shade}, ${shade + 6}, ${shade + 18})`;
          ctx.fillRect(bx + 1.5, by + 1.5, 29, rh - 3);
        }
      }
      for (let i = 0; i < 200; i++) {
        ctx.fillStyle = 'rgba(65, 110, 62, 0.25)';
        ctx.fillRect((i * 61) % s, (i * 97) % s, 3, 3);
      }
    }, true);

    // 5. Sparkling River Water Ripples
    const water = makeCanvasTexture(gl, 256, (ctx, s) => {
      const g = ctx.createLinearGradient(0, 0, s, s);
      g.addColorStop(0, '#186fa3');
      g.addColorStop(0.5, '#228dc4');
      g.addColorStop(1, '#145a8a');
      ctx.fillStyle = g;
      ctx.fillRect(0, 0, s, s);
      for (let i = 0; i < 280; i++) {
        const x = (i * 59) % s;
        const y = (i * 101) % s;
        ctx.fillStyle = i % 2 === 0 ? 'rgba(175, 238, 255, 0.26)' : 'rgba(10, 50, 82, 0.22)';
        ctx.fillRect(x, y, 16 + (i % 14), 2);
      }
    }, true);

    // 6. Craggy Rock / Cliff Texture
    const rock = makeCanvasTexture(gl, 128, (ctx, s) => {
      ctx.fillStyle = '#5a5f6b';
      ctx.fillRect(0, 0, s, s);
      for (let i = 0; i < 500; i++) {
        const v = 64 + ((i * 37) % 56);
        ctx.fillStyle = `rgba(${v}, ${v + 2}, ${v + 6}, 0.45)`;
        ctx.fillRect((i * 31) % s, (i * 79) % s, 6, 4);
      }
    }, true);

    // 7. Brushed Fantasy Armor & Cloth
    const armor = makeCanvasTexture(gl, 128, (ctx, s) => {
      ctx.fillStyle = '#24324f';
      ctx.fillRect(0, 0, s, s);
      for (let y = 0; y < s; y += 2) {
        ctx.fillStyle = y % 4 === 0 ? 'rgba(255,255,255,0.06)' : 'rgba(0,0,0,0.08)';
        ctx.fillRect(0, y, s, 1);
      }
      ctx.strokeStyle = 'rgba(255, 196, 64, 0.35)';
      ctx.lineWidth = 2;
      ctx.strokeRect(4, 4, s - 8, s - 8);
    }, true);

    // 8. Soft Radial Shadow Disc
    const shadow = makeCanvasTexture(gl, 64, (ctx, s) => {
      const g = ctx.createRadialGradient(s / 2, s / 2, 2, s / 2, s / 2, s / 2);
      g.addColorStop(0, 'rgba(5, 10, 20, 0.70)');
      g.addColorStop(0.6, 'rgba(5, 10, 20, 0.30)');
      g.addColorStop(1, 'rgba(5, 10, 20, 0.0)');
      ctx.fillStyle = g;
      ctx.fillRect(0, 0, s, s);
    }, false);

    return { white, terrain, bark, foliage, stone, water, rock, armor, shadow };
  }

  global.DenzTextures = { createProceduralTextures };
})(window);
