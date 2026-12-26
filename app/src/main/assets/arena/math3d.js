(function (global) {
  'use strict';

  function mat4Identity() {
    return new Float32Array([
      1, 0, 0, 0,
      0, 1, 0, 0,
      0, 0, 1, 0,
      0, 0, 0, 1
    ]);
  }

  function mat4Multiply(a, b) {
    const out = new Float32Array(16);
    for (let c = 0; c < 4; c++) {
      for (let r = 0; r < 4; r++) {
        out[c * 4 + r] =
          a[0 * 4 + r] * b[c * 4 + 0] +
          a[1 * 4 + r] * b[c * 4 + 1] +
          a[2 * 4 + r] * b[c * 4 + 2] +
          a[3 * 4 + r] * b[c * 4 + 3];
      }
    }
    return out;
  }

  function mat4Perspective(fovRad, aspect, near, far) {
    const f = 1.0 / Math.tan(fovRad / 2);
    const nf = 1 / (near - far);
    return new Float32Array([
      f / aspect, 0, 0, 0,
      0, f, 0, 0,
      0, 0, (far + near) * nf, -1,
      0, 0, 2 * far * near * nf, 0
    ]);
  }

  function mat4LookAt(eye, center, up) {
    let zx = eye[0] - center[0];
    let zy = eye[1] - center[1];
    let zz = eye[2] - center[2];
    let len = Math.hypot(zx, zy, zz) || 1;
    zx /= len; zy /= len; zz /= len;

    let xx = up[1] * zz - up[2] * zy;
    let xy = up[2] * zx - up[0] * zz;
    let xz = up[0] * zy - up[1] * zx;
    len = Math.hypot(xx, xy, xz) || 1;
    xx /= len; xy /= len; xz /= len;

    const yx = zy * xz - zz * xy;
    const yy = zz * xx - zx * xz;
    const yz = zx * xy - zy * xx;

    return new Float32Array([
      xx, yx, zx, 0,
      xy, yy, zy, 0,
      xz, yz, zz, 0,
      -(xx * eye[0] + xy * eye[1] + xz * eye[2]),
      -(yx * eye[0] + yy * eye[1] + yz * eye[2]),
      -(zx * eye[0] + zy * eye[1] + zz * eye[2]),
      1
    ]);
  }

  function mat4TRS(tx, ty, tz, rx, ry, rz, sx, sy, sz) {
    const cy = Math.cos(ry), syA = Math.sin(ry);
    const cx = Math.cos(rx), sxA = Math.sin(rx);
    const cz = Math.cos(rz), szA = Math.sin(rz);

    // Rotation order Y * X * Z
    const m00 = cy * cz + syA * sxA * szA;
    const m01 = cx * szA;
    const m02 = -syA * cz + cy * sxA * szA;

    const m10 = -cy * szA + syA * sxA * cz;
    const m11 = cx * cz;
    const m12 = syA * szA + cy * sxA * cz;

    const m20 = syA * cx;
    const m21 = -sxA;
    const m22 = cy * cx;

    return new Float32Array([
      m00 * sx, m01 * sx, m02 * sx, 0,
      m10 * sy, m11 * sy, m12 * sy, 0,
      m20 * sz, m21 * sz, m22 * sz, 0,
      tx, ty, tz, 1
    ]);
  }

  function projectPoint(mvp, x, y, z, width, height) {
    const cx = mvp[0] * x + mvp[4] * y + mvp[8] * z + mvp[12];
    const cy = mvp[1] * x + mvp[5] * y + mvp[9] * z + mvp[13];
    const cw = mvp[3] * x + mvp[7] * y + mvp[11] * z + mvp[15];
    if (cw <= 0.1) return null;
    const ndcX = cx / cw;
    const ndcY = cy / cw;
    return {
      x: (ndcX * 0.5 + 0.5) * width,
      y: (-ndcY * 0.5 + 0.5) * height,
      depth: cw
    };
  }

  global.DenzMath3D = {
    mat4Identity,
    mat4Multiply,
    mat4Perspective,
    mat4LookAt,
    mat4TRS,
    projectPoint
  };
})(window);
