/**
 * Cloudflare R2 remote GLB loader with manifest/runtime override and automatic
 * local fallback to app/src/main/assets/models/Knight.glb.
 *
 * Strictly scoped to non-monster character/animation assets.
 */

export const DEFAULT_R2_BASE_URL = 'https://pub-cc1b7da1863b406297c6197b3a601ec6.r2.dev';
export const ASSET_MANIFEST_URL = 'https://appassets.androidplatform.net/assets/arena/models/asset_manifest.json';
export const LOCAL_KNIGHT_FALLBACK_FILE = 'Knight.glb';
export const LOCAL_KNIGHT_FALLBACK_URL = 'https://appassets.androidplatform.net/assets/models/Knight.glb';
export const DEFAULT_REMOTE_TIMEOUT_MS = 6000;

export const DEFAULT_REMOTE_ASSETS = Object.freeze({
  'prone_forward.glb': Object.freeze({
    id: 'prone_forward',
    fileName: 'prone_forward.glb',
    role: 'character_remote',
    category: 'non_monster',
    fallbackLocalFile: LOCAL_KNIGHT_FALLBACK_FILE,
    stripAnimations: false,
  }),
});

let cachedConfigPromise = null;

function normalizeBaseUrl(rawUrl) {
  const trimmed = String(rawUrl || '').trim();
  if (!trimmed) return DEFAULT_R2_BASE_URL;
  return trimmed.replace(/\/+$/, '');
}

function cleanFileName(rawName) {
  const base = String(rawName || '').trim().split('?')[0].split('#')[0].split('/').pop().split('\\').pop();
  return base ? base.trim() : '';
}

function getRuntimeOverrideBaseUrl() {
  if (typeof window === 'undefined') return '';
  if (typeof window.DENZ_R2_BASE_URL === 'string' && window.DENZ_R2_BASE_URL.trim()) {
    return window.DENZ_R2_BASE_URL.trim();
  }
  if (
    window.DENZ_ASSET_CONFIG &&
    typeof window.DENZ_ASSET_CONFIG.r2BaseUrl === 'string' &&
    window.DENZ_ASSET_CONFIG.r2BaseUrl.trim()
  ) {
    return window.DENZ_ASSET_CONFIG.r2BaseUrl.trim();
  }
  return '';
}

export function isRemoteCharacterAsset(nameOrFile, registry = DEFAULT_REMOTE_ASSETS) {
  const cleaned = cleanFileName(nameOrFile).toLowerCase();
  if (!cleaned) return false;
  if (cleaned === 'prone_forward.glb') return true;
  if (registry && typeof registry === 'object') {
    return Object.keys(registry).some((k) => k.toLowerCase() === cleaned);
  }
  return false;
}

export function isCharacterWithEmbeddedMixer(nameOrFile, registry = DEFAULT_REMOTE_ASSETS) {
  const cleaned = cleanFileName(nameOrFile).toLowerCase();
  if (!cleaned) return false;
  if (/^knight(\.glb)?$/i.test(cleaned)) return true;
  if (/^prone_forward(\.glb)?$/i.test(cleaned)) return true;
  return isRemoteCharacterAsset(cleaned, registry);
}

export async function resolveR2Config() {
  if (cachedConfigPromise) return cachedConfigPromise;

  cachedConfigPromise = (async () => {
    const runtimeOverride = getRuntimeOverrideBaseUrl();
    let r2BaseUrl = runtimeOverride ? normalizeBaseUrl(runtimeOverride) : DEFAULT_R2_BASE_URL;
    const remoteAssets = { ...DEFAULT_REMOTE_ASSETS };

    try {
      const resp = await fetch(ASSET_MANIFEST_URL, { cache: 'no-cache' });
      if (resp && resp.ok) {
        const manifest = await resp.json();
        if (!runtimeOverride && manifest && typeof manifest.r2BaseUrl === 'string' && manifest.r2BaseUrl.trim()) {
          r2BaseUrl = normalizeBaseUrl(manifest.r2BaseUrl);
        }
        if (manifest && Array.isArray(manifest.remoteAssets)) {
          for (const item of manifest.remoteAssets) {
            if (!item || !item.fileName) continue;
            const key = cleanFileName(item.fileName);
            if (!key) continue;
            remoteAssets[key] = {
              id: item.id || key.replace(/\.glb$/i, ''),
              fileName: key,
              role: item.role || 'character_remote',
              category: item.category || 'non_monster',
              fallbackLocalFile: cleanFileName(item.fallbackLocalFile) || LOCAL_KNIGHT_FALLBACK_FILE,
              stripAnimations: Boolean(item.stripAnimations),
              remoteUrl: typeof item.remoteUrl === 'string' && item.remoteUrl.trim() ? item.remoteUrl.trim() : null,
            };
          }
        }
      }
    } catch (e) {
      // Manifest optional; keep DEFAULT_R2_BASE_URL and DEFAULT_REMOTE_ASSETS
    }

    return { r2BaseUrl, remoteAssets };
  })();

  return cachedConfigPromise;
}

export function resetR2ConfigCache() {
  cachedConfigPromise = null;
}

export function buildRemoteAssetUrl(fileName, r2BaseUrl = DEFAULT_R2_BASE_URL, entry = null) {
  if (entry && entry.remoteUrl) return entry.remoteUrl;
  const cleaned = cleanFileName(fileName);
  const base = normalizeBaseUrl(r2BaseUrl);
  return `${base}/${encodeURIComponent(cleaned)}`;
}

function loadGltfFromUrlWithTimeout(loader, url, timeoutMs = DEFAULT_REMOTE_TIMEOUT_MS) {
  return new Promise((resolve, reject) => {
    let settled = false;
    const timer = setTimeout(() => {
      if (settled) return;
      settled = true;
      reject(new Error(`Timeout (${timeoutMs}ms) saat memuat ${url}`));
    }, timeoutMs);

    try {
      loader.load(
        url,
        (gltf) => {
          if (settled) return;
          settled = true;
          clearTimeout(timer);
          resolve(gltf);
        },
        undefined,
        (err) => {
          if (settled) return;
          settled = true;
          clearTimeout(timer);
          const msg = err && err.message ? err.message : (typeof err === 'string' ? err : 'Network/CORS/404 error');
          reject(new Error(msg));
        }
      );
    } catch (syncErr) {
      if (settled) return;
      settled = true;
      clearTimeout(timer);
      reject(syncErr instanceof Error ? syncErr : new Error(String(syncErr)));
    }
  });
}

function parseGlbBuffer(loader, buffer) {
  return new Promise((resolve, reject) => {
    loader.parse(buffer.slice(0), '', resolve, reject);
  });
}

/**
 * Loads a remote non-monster character/animation GLB from Cloudflare R2 via GLTFLoader.
 * On any failure (network/CORS/404/offline/timeout/parse), automatically falls back to
 * local app/src/main/assets/models/Knight.glb while preserving embedded gltf.animations.
 */
export async function loadRemoteCharacterGlbWithFallback(loader, fileName = 'prone_forward.glb', options = {}) {
  const onStatus = typeof options.onStatus === 'function' ? options.onStatus : () => {};
  const timeoutMs = Number.isFinite(options.timeoutMs) ? options.timeoutMs : DEFAULT_REMOTE_TIMEOUT_MS;
  const cleaned = cleanFileName(fileName) || 'prone_forward.glb';
  const config = await resolveR2Config();
  const entryKey = Object.keys(config.remoteAssets).find((k) => k.toLowerCase() === cleaned.toLowerCase());
  const entry = entryKey ? config.remoteAssets[entryKey] : null;
  const remoteUrl = buildRemoteAssetUrl(cleaned, config.r2BaseUrl, entry);

  onStatus({
    phase: 'LOADING_REMOTE',
    url: remoteUrl,
    fileName: cleaned,
    r2BaseUrl: config.r2BaseUrl,
    message: `Memuat remote R2: ${cleaned}...`,
  });

  const startTs = typeof performance !== 'undefined' ? performance.now() : Date.now();
  try {
    if (typeof navigator !== 'undefined' && navigator.onLine === false) {
      throw new Error('Offline (navigator.onLine === false)');
    }
    const gltf = await loadGltfFromUrlWithTimeout(loader, remoteUrl, timeoutMs);
    const loadMs = Math.round((typeof performance !== 'undefined' ? performance.now() : Date.now()) - startTs);
    const animCount = gltf && Array.isArray(gltf.animations) ? gltf.animations.length : 0;
    console.log(`[DenzR2Loader] Berhasil memuat remote GLB: ${remoteUrl} (${loadMs}ms, ${animCount} klip)`);
    onStatus({
      phase: 'REMOTE_READY',
      url: remoteUrl,
      fileName: cleaned,
      source: 'R2_REMOTE',
      fallbackUsed: false,
      animCount,
      loadMs,
      message: `R2 OK: ${cleaned} (${animCount} klip, ${loadMs}ms)`,
    });
    return {
      gltf,
      sourceUrl: remoteUrl,
      resolvedFile: cleaned,
      source: 'R2_REMOTE',
      fallbackUsed: false,
      reason: null,
      loadMs,
      r2BaseUrl: config.r2BaseUrl,
    };
  } catch (remoteErr) {
    const reason = remoteErr && remoteErr.message ? remoteErr.message : String(remoteErr);
    console.warn(`[DenzR2Loader] Gagal memuat remote R2 (${remoteUrl}): ${reason}. Fallback ke ${LOCAL_KNIGHT_FALLBACK_FILE}.`);
    onStatus({
      phase: 'FALLBACK_LOCAL',
      url: LOCAL_KNIGHT_FALLBACK_URL,
      remoteUrl,
      fileName: LOCAL_KNIGHT_FALLBACK_FILE,
      source: 'LOCAL_FALLBACK_KNIGHT',
      fallbackUsed: true,
      reason,
      message: `R2 gagal (${cleaned}) → fallback ${LOCAL_KNIGHT_FALLBACK_FILE}`,
    });

    const resp = await fetch(LOCAL_KNIGHT_FALLBACK_URL, { cache: 'no-cache' });
    if (!resp || !resp.ok) {
      throw new Error(`R2 gagal (${reason}) dan fallback lokal ${LOCAL_KNIGHT_FALLBACK_FILE} tidak tersedia`);
    }
    const buf = await resp.arrayBuffer();
    if (!buf || buf.byteLength < 64) {
      throw new Error(`Fallback lokal ${LOCAL_KNIGHT_FALLBACK_FILE} kosong atau korup`);
    }
    const gltf = await parseGlbBuffer(loader, buf);
    const loadMs = Math.round((typeof performance !== 'undefined' ? performance.now() : Date.now()) - startTs);
    const animCount = gltf && Array.isArray(gltf.animations) ? gltf.animations.length : 0;
    return {
      gltf,
      sourceUrl: LOCAL_KNIGHT_FALLBACK_URL,
      resolvedFile: LOCAL_KNIGHT_FALLBACK_FILE,
      source: 'LOCAL_FALLBACK_KNIGHT',
      fallbackUsed: true,
      reason,
      loadMs,
      byteLength: buf.byteLength,
      animCount,
      r2BaseUrl: config.r2BaseUrl,
    };
  }
}
