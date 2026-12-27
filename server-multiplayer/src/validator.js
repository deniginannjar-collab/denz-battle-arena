import crypto from 'node:crypto';
import { SERVER_CONFIG } from './config.js';

const NAME_INVALID_CHARS = /[^A-Za-z0-9_@.-]/g;
const ROOM_CODE_REGEX = /^[A-Z0-9-]{4,12}$/;
const EVENT_ID_REGEX = /^[A-Za-z0-9_:-]{1,64}$/;

export function generateSessionToken() {
  return crypto.randomBytes(24).toString('base64url');
}

export function timingSafeTokenEqual(expected, provided) {
  if (typeof expected !== 'string' || typeof provided !== 'string') return false;
  const a = Buffer.from(expected, 'utf8');
  const b = Buffer.from(provided, 'utf8');
  if (a.length !== b.length) return false;
  return crypto.timingSafeEqual(a, b);
}

export function sanitizePlayerName(rawName) {
  if (typeof rawName !== 'string') return 'Petualang';
  const cleaned = rawName.trim().replace(NAME_INVALID_CHARS, '').slice(0, 20);
  return cleaned.length > 0 ? cleaned : 'Petualang';
}

export function normalizeRoomCode(rawCode) {
  if (typeof rawCode !== 'string') return null;
  const normalized = rawCode.trim().toUpperCase();
  return ROOM_CODE_REGEX.test(normalized) ? normalized : null;
}

export function normalizeCharacterId(rawCharacter) {
  if (typeof rawCharacter !== 'string') return 'hero_male';
  const cleaned = rawCharacter.trim().toLowerCase();
  return SERVER_CONFIG.allowedCharacters.includes(cleaned) ? cleaned : 'hero_male';
}

export function generateRoomCode() {
  const digits = crypto.randomInt(1000, 10000);
  return `DENZ-${digits}`;
}

export function validateCoordinates(x, z) {
  const { minX, maxX, minZ, maxZ } = SERVER_CONFIG.arenaBounds;
  if (!Number.isFinite(x) || !Number.isFinite(z)) {
    return { ok: false, reason: 'Koordinat harus berupa angka valid.' };
  }
  if (x < minX || x > maxX || z < minZ || z > maxZ) {
    return { ok: false, reason: 'Koordinat di luar batas arena Mystic Forest.' };
  }
  return { ok: true };
}

export function validateEventId(eventId, seenSet) {
  if (typeof eventId !== 'string' || !EVENT_ID_REGEX.test(eventId)) {
    return { ok: false, reason: 'Format eventId tidak valid.' };
  }
  if (seenSet.has(eventId)) {
    return { ok: false, reason: `Event duplikat ditolak (${eventId}).` };
  }
  if (seenSet.size >= SERVER_CONFIG.maxSeenEventIds) {
    const oldest = seenSet.values().next().value;
    if (oldest !== undefined) seenSet.delete(oldest);
  }
  seenSet.add(eventId);
  return { ok: true };
}

export function distance2D(ax, az, bx, bz) {
  const dx = ax - bx;
  const dz = az - bz;
  return Math.hypot(dx, dz);
}
