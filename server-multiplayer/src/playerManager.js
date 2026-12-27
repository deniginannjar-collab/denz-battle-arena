import { SERVER_CONFIG } from './config.js';
import {
  distance2D,
  generateSessionToken,
  normalizeCharacterId,
  sanitizePlayerName,
  timingSafeTokenEqual,
  validateCoordinates,
} from './validator.js';

export class PlayerManager {
  constructor() {
    this.players = new Map();
  }

  createPlayer({ id, name, isHost = false, characterId = 'hero_male', nowMs = Date.now() }) {
    const safeName = sanitizePlayerName(name);
    const safeChar = normalizeCharacterId(characterId);
    const sessionToken = generateSessionToken();
    const player = {
      id,
      name: safeName,
      isHost: Boolean(isHost),
      isVerifiedTikTok: false,
      characterId: safeChar,
      cameraMode: 'THIRD_PERSON',
      isReady: false,
      connectionState: 'ONLINE',
      x: isHost ? 0 : (this.players.size % 2 === 0 ? 3 : -3),
      z: isHost ? 8 : 10,
      yaw: 0,
      hp: isHost ? 120 : 100,
      maxHp: isHost ? 120 : 100,
      lastHeartbeatMs: nowMs,
      disconnectedAtMs: null,
      lastActionAtMs: {},
      sessionToken,
    };
    this.players.set(id, player);
    return { player, sessionToken };
  }

  getPlayer(playerId) {
    return this.players.get(playerId) || null;
  }

  verifySession(playerId, providedToken) {
    const player = this.players.get(playerId);
    if (!player) return false;
    return timingSafeTokenEqual(player.sessionToken, providedToken);
  }

  removePlayer(playerId) {
    return this.players.delete(playerId);
  }

  markDisconnected(playerId, nowMs = Date.now()) {
    const player = this.players.get(playerId);
    if (!player) return null;
    player.connectionState = 'RECONNECTING';
    player.disconnectedAtMs = nowMs;
    return player;
  }

  reconnect(playerId, sessionToken, nowMs = Date.now()) {
    const player = this.players.get(playerId);
    if (!player) return { ok: false, reason: 'Pemain tidak ditemukan di room.' };
    if (!timingSafeTokenEqual(player.sessionToken, sessionToken)) {
      return { ok: false, reason: 'Token sesi tidak valid.' };
    }
    if (
      player.disconnectedAtMs !== null &&
      nowMs - player.disconnectedAtMs > SERVER_CONFIG.reconnectGraceMs
    ) {
      return { ok: false, reason: 'Batas waktu reconnect sudah berakhir.' };
    }
    player.connectionState = 'ONLINE';
    player.disconnectedAtMs = null;
    player.lastHeartbeatMs = nowMs;
    return { ok: true, player };
  }

  recordHeartbeat(playerId, nowMs = Date.now()) {
    const player = this.players.get(playerId);
    if (!player) return { ok: false, reason: 'Pemain tidak ditemukan.' };
    player.lastHeartbeatMs = nowMs;
    if (player.connectionState === 'RECONNECTING') {
      player.connectionState = 'ONLINE';
      player.disconnectedAtMs = null;
    }
    return { ok: true, serverTimeMs: nowMs };
  }

  sweepStalePlayers(nowMs = Date.now()) {
    const changed = [];
    for (const player of this.players.values()) {
      const idleMs = nowMs - player.lastHeartbeatMs;
      if (player.connectionState === 'ONLINE' && idleMs > SERVER_CONFIG.heartbeatTimeoutMs) {
        player.connectionState = 'RECONNECTING';
        player.disconnectedAtMs = nowMs;
        changed.push({ playerId: player.id, state: 'RECONNECTING' });
      } else if (
        player.connectionState === 'RECONNECTING' &&
        player.disconnectedAtMs !== null &&
        nowMs - player.disconnectedAtMs > SERVER_CONFIG.reconnectGraceMs
      ) {
        player.connectionState = 'OFFLINE';
        changed.push({ playerId: player.id, state: 'OFFLINE' });
      }
    }
    return changed;
  }

  updateMovement(playerId, { x, z, yaw }) {
    const player = this.players.get(playerId);
    if (!player) return { ok: false, reason: 'Pemain tidak ditemukan.' };
    const coordCheck = validateCoordinates(x, z);
    if (!coordCheck.ok) return coordCheck;
    if (!Number.isFinite(yaw)) return { ok: false, reason: 'Nilai yaw tidak valid.' };
    player.x = x;
    player.z = z;
    player.yaw = yaw;
    return { ok: true, player };
  }

  validateAndStampAction(playerId, actionType, targetPos = null, nowMs = Date.now()) {
    const player = this.players.get(playerId);
    if (!player) return { ok: false, reason: 'Pemain tidak ditemukan.' };
    if (player.connectionState !== 'ONLINE') {
      return { ok: false, reason: 'Aksi ditolak: pemain sedang tidak ONLINE.' };
    }
    const cooldownMs = SERVER_CONFIG.actionCooldownsMs[actionType];
    if (cooldownMs === undefined) {
      return { ok: false, reason: `Jenis aksi tidak dikenali (${actionType}).` };
    }
    const lastMs = player.lastActionAtMs[actionType] || 0;
    if (nowMs - lastMs < cooldownMs) {
      return { ok: false, reason: `Cooldown ${actionType} belum selesai.` };
    }
    if (targetPos && SERVER_CONFIG.maxActionDistances[actionType] !== undefined) {
      const coordCheck = validateCoordinates(targetPos.x, targetPos.z);
      if (!coordCheck.ok) return coordCheck;
      const dist = distance2D(player.x, player.z, targetPos.x, targetPos.z);
      if (dist > SERVER_CONFIG.maxActionDistances[actionType]) {
        return { ok: false, reason: `Jarak target terlalu jauh untuk ${actionType} (${dist.toFixed(1)}m).` };
      }
    }
    player.lastActionAtMs[actionType] = nowMs;
    return { ok: true, actionType, executedAtMs: nowMs };
  }

  toPublicList() {
    return Array.from(this.players.values()).map((p) => ({
      id: p.id,
      name: p.name,
      isHost: p.isHost,
      isVerifiedTikTok: p.isVerifiedTikTok,
      characterId: p.characterId,
      cameraMode: p.cameraMode,
      isReady: p.isReady,
      connectionState: p.connectionState,
      x: p.x,
      z: p.z,
      yaw: p.yaw,
      hp: p.hp,
      maxHp: p.maxHp,
    }));
  }

  get onlineCount() {
    let count = 0;
    for (const p of this.players.values()) {
      if (p.connectionState === 'ONLINE') count += 1;
    }
    return count;
  }

  get allOnlineReady() {
    if (this.players.size === 0) return false;
    for (const p of this.players.values()) {
      if (p.connectionState !== 'ONLINE' || !p.isReady) return false;
    }
    return true;
  }
}
