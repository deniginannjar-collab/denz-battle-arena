/**
 * WebSocket Envelope Protocol Dispatcher (Skeleton).
 * Keeps wire messages typed, explicit, and validated before mutating RoomManager state.
 */
export function dispatchClientEnvelope(roomManager, envelope, nowMs = Date.now()) {
  if (!envelope || typeof envelope !== 'object' || typeof envelope.type !== 'string') {
    return { type: 'ERROR', ok: false, reason: 'Envelope WebSocket tidak valid.' };
  }

  const p = envelope.payload && typeof envelope.payload === 'object' ? envelope.payload : {};
  switch (envelope.type) {
    case 'PING':
      if (p.roomCode && p.playerId && p.sessionToken) {
        const hb = roomManager.handleHeartbeat({
          roomCode: p.roomCode,
          playerId: p.playerId,
          sessionToken: p.sessionToken,
          nowMs,
        });
        return { type: 'PONG', ...hb, serverTimeMs: nowMs };
      }
      return { type: 'PONG', ok: true, serverTimeMs: nowMs };
    case 'CREATE_ROOM':
      return { type: 'ROOM_CREATED', ...roomManager.createRoom({ ...p, nowMs }) };
    case 'JOIN_ROOM':
      return { type: 'ROOM_JOINED', ...roomManager.joinRoom({ ...p, nowMs }) };
    case 'RECONNECT':
      return { type: 'RECONNECTED', ...roomManager.reconnectPlayer({ ...p, nowMs }) };
    case 'SET_READY':
      return { type: 'ROOM_SNAPSHOT', ...roomManager.setReady(p) };
    case 'START_MATCH':
      return { type: 'MATCH_STARTED', ...roomManager.startMatch(p) };
    case 'LEAVE_ROOM':
      return { type: 'LEFT_ROOM', ...roomManager.leaveRoom(p) };
    case 'CLOSE_ROOM':
      return { type: 'ROOM_CLOSED', ...roomManager.closeRoom(p) };
    case 'PLAYER_ACTION':
      return { type: 'ACTION_RESULT', ...roomManager.handlePlayerAction({ ...p, nowMs }) };
    default:
      return { type: 'ERROR', ok: false, reason: `Tipe pesan tidak didukung: ${envelope.type}` };
  }
}
