import crypto from 'node:crypto';
import { SERVER_CONFIG } from './config.js';
import { PlayerManager } from './playerManager.js';
import { generateRoomCode, normalizeRoomCode, validateEventId } from './validator.js';

export class RoomManager {
  constructor() {
    this.rooms = new Map();
  }

  createRoom({ hostName, capacity = SERVER_CONFIG.defaultRoomCapacity, characterId = 'soldier_sf', nowMs = Date.now() }) {
    let roomCode = generateRoomCode();
    while (this.rooms.has(roomCode)) {
      roomCode = generateRoomCode();
    }
    const clampedCapacity = Math.min(
      SERVER_CONFIG.maxRoomCapacity,
      Math.max(SERVER_CONFIG.minRoomCapacity, Number.parseInt(capacity, 10) || SERVER_CONFIG.defaultRoomCapacity),
    );
    const playerManager = new PlayerManager();
    const hostId = `host_${crypto.randomBytes(6).toString('hex')}`;
    const { player: host, sessionToken } = playerManager.createPlayer({
      id: hostId,
      name: hostName,
      isHost: true,
      characterId,
      nowMs,
    });

    const room = {
      roomCode,
      region: 'MYSTIC_FOREST',
      status: 'LOBBY',
      capacity: clampedCapacity,
      hostId: host.id,
      createdAtMs: nowMs,
      playerManager,
      seenEventIds: new Set(),
    };
    this.rooms.set(roomCode, room);
    return {
      ok: true,
      roomCode,
      playerId: host.id,
      sessionToken,
      snapshot: this.getRoomSnapshot(roomCode),
    };
  }

  joinRoom({ roomCode, playerName, characterId = 'hero_male', nowMs = Date.now() }) {
    const normalized = normalizeRoomCode(roomCode);
    if (!normalized) return { ok: false, reason: 'Format kode room tidak valid.' };
    const room = this.rooms.get(normalized);
    if (!room) return { ok: false, reason: `Room ${normalized} tidak ditemukan.` };
    if (room.status === 'CLOSED') return { ok: false, reason: 'Room sudah ditutup.' };
    if (room.playerManager.players.size >= room.capacity) {
      return { ok: false, reason: `Room penuh (${room.capacity}/${room.capacity}).` };
    }
    const playerId = `plr_${crypto.randomBytes(6).toString('hex')}`;
    const { player, sessionToken } = room.playerManager.createPlayer({
      id: playerId,
      name: playerName,
      isHost: false,
      characterId,
      nowMs,
    });
    return {
      ok: true,
      roomCode: normalized,
      playerId: player.id,
      sessionToken,
      snapshot: this.getRoomSnapshot(normalized),
    };
  }

  leaveRoom({ roomCode, playerId, sessionToken }) {
    const normalized = normalizeRoomCode(roomCode);
    const room = normalized ? this.rooms.get(normalized) : null;
    if (!room) return { ok: false, reason: 'Room tidak ditemukan.' };
    if (!room.playerManager.verifySession(playerId, sessionToken)) {
      return { ok: false, reason: 'Otorisasi sesi tidak valid.' };
    }
    const isHostLeaving = room.hostId === playerId;
    room.playerManager.removePlayer(playerId);
    if (isHostLeaving || room.playerManager.players.size === 0) {
      room.status = 'CLOSED';
      this.rooms.delete(normalized);
      return { ok: true, roomClosed: true, roomCode: normalized };
    }
    return { ok: true, roomClosed: false, snapshot: this.getRoomSnapshot(normalized) };
  }

  closeRoom({ roomCode, requesterId, sessionToken }) {
    const normalized = normalizeRoomCode(roomCode);
    const room = normalized ? this.rooms.get(normalized) : null;
    if (!room) return { ok: false, reason: 'Room tidak ditemukan.' };
    if (!room.playerManager.verifySession(requesterId, sessionToken)) {
      return { ok: false, reason: 'Token sesi tidak valid.' };
    }
    if (room.hostId !== requesterId) {
      return { ok: false, reason: 'Hanya Host yang berwenang menutup room.' };
    }
    room.status = 'CLOSED';
    this.rooms.delete(normalized);
    return { ok: true, roomClosed: true, roomCode: normalized };
  }

  reconnectPlayer({ roomCode, playerId, sessionToken, nowMs = Date.now() }) {
    const normalized = normalizeRoomCode(roomCode);
    const room = normalized ? this.rooms.get(normalized) : null;
    if (!room) return { ok: false, reason: 'Room tidak ditemukan.' };
    const result = room.playerManager.reconnect(playerId, sessionToken, nowMs);
    if (!result.ok) return result;
    return { ok: true, snapshot: this.getRoomSnapshot(normalized) };
  }

  setReady({ roomCode, playerId, sessionToken, isReady }) {
    const normalized = normalizeRoomCode(roomCode);
    const room = normalized ? this.rooms.get(normalized) : null;
    if (!room) return { ok: false, reason: 'Room tidak ditemukan.' };
    if (!room.playerManager.verifySession(playerId, sessionToken)) {
      return { ok: false, reason: 'Token sesi tidak valid.' };
    }
    const player = room.playerManager.getPlayer(playerId);
    if (!player) return { ok: false, reason: 'Pemain tidak ditemukan.' };
    player.isReady = Boolean(isReady);
    return { ok: true, snapshot: this.getRoomSnapshot(normalized) };
  }

  startMatch({ roomCode, requesterId, sessionToken }) {
    const normalized = normalizeRoomCode(roomCode);
    const room = normalized ? this.rooms.get(normalized) : null;
    if (!room) return { ok: false, reason: 'Room tidak ditemukan.' };
    if (!room.playerManager.verifySession(requesterId, sessionToken)) {
      return { ok: false, reason: 'Token sesi tidak valid.' };
    }
    if (room.hostId !== requesterId) {
      return { ok: false, reason: 'Hanya Host yang berwenang memulai pertandingan.' };
    }
    if (!room.playerManager.allOnlineReady) {
      return { ok: false, reason: 'Semua pemain harus berstatus READY sebelum pertandingan dimulai.' };
    }
    room.status = 'ACTIVE';
    return { ok: true, snapshot: this.getRoomSnapshot(normalized) };
  }

  handlePlayerAction({ roomCode, playerId, sessionToken, eventId, actionType, targetPos = null, nowMs = Date.now() }) {
    const normalized = normalizeRoomCode(roomCode);
    const room = normalized ? this.rooms.get(normalized) : null;
    if (!room) return { ok: false, reason: 'Room tidak ditemukan.' };
    if (!room.playerManager.verifySession(playerId, sessionToken)) {
      return { ok: false, reason: 'Token sesi tidak valid.' };
    }
    const dupCheck = validateEventId(eventId, room.seenEventIds);
    if (!dupCheck.ok) return dupCheck;
    return room.playerManager.validateAndStampAction(playerId, actionType, targetPos, nowMs);
  }

  handleHeartbeat({ roomCode, playerId, sessionToken, nowMs = Date.now() }) {
    const normalized = normalizeRoomCode(roomCode);
    const room = normalized ? this.rooms.get(normalized) : null;
    if (!room) return { ok: false, reason: 'Room tidak ditemukan.' };
    if (!room.playerManager.verifySession(playerId, sessionToken)) {
      return { ok: false, reason: 'Token sesi tidak valid.' };
    }
    return room.playerManager.recordHeartbeat(playerId, nowMs);
  }

  sweepAllHeartbeats(nowMs = Date.now()) {
    const report = [];
    for (const [roomCode, room] of this.rooms.entries()) {
      const updates = room.playerManager.sweepStalePlayers(nowMs);
      if (updates.length > 0) {
        report.push({ roomCode, updates });
      }
    }
    return report;
  }

  getRoomSnapshot(roomCode) {
    const normalized = normalizeRoomCode(roomCode);
    const room = normalized ? this.rooms.get(normalized) : null;
    if (!room) return null;
    const players = room.playerManager.toPublicList();
    const readyCount = players.filter((p) => p.isReady && p.connectionState === 'ONLINE').length;
    return {
      roomCode: room.roomCode,
      region: room.region,
      status: room.status,
      capacity: room.capacity,
      playerCount: players.length,
      readyCount,
      allPlayersReady: room.playerManager.allOnlineReady,
      players,
    };
  }

  listRoomSummaries() {
    return Array.from(this.rooms.values()).map((room) => ({
      roomCode: room.roomCode,
      region: room.region,
      status: room.status,
      playerCount: room.playerManager.players.size,
      capacity: room.capacity,
    }));
  }
}
