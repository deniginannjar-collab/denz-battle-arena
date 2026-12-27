import assert from 'node:assert/strict';
import test from 'node:test';
import { RoomManager } from '../src/roomManager.js';
import { TikTokLiveAdapterPlaceholder } from '../src/tiktokLiveAdapter.placeholder.js';
import { dispatchClientEnvelope } from '../src/wsProtocol.js';

test('Room create, join, capacity, name sanitization, and host-only close/start', () => {
  const rm = new RoomManager();
  const created = rm.createRoom({ hostName: '<Host>@Deni!', capacity: 2 });
  assert.equal(created.ok, true);
  assert.equal(created.snapshot.players[0].name, 'Host@Deni');
  assert.equal(created.snapshot.capacity, 2);

  const guest = rm.joinRoom({ roomCode: created.roomCode, playerName: 'Pemain<Web>01', characterId: 'hero_female' });
  assert.equal(guest.ok, true);
  assert.equal(guest.snapshot.players[1].name, 'PemainWeb01');
  assert.equal(guest.snapshot.players[1].characterId, 'hero_female');

  // Room full check (2/2)
  const overflow = rm.joinRoom({ roomCode: created.roomCode, playerName: 'Extra' });
  assert.equal(overflow.ok, false);

  // Non-host cannot close room or start match
  assert.equal(rm.closeRoom({ roomCode: created.roomCode, requesterId: guest.playerId, sessionToken: guest.sessionToken }).ok, false);
  assert.equal(rm.startMatch({ roomCode: created.roomCode, requesterId: guest.playerId, sessionToken: guest.sessionToken }).ok, false);

  // Host cannot start until all players Ready
  assert.equal(rm.startMatch({ roomCode: created.roomCode, requesterId: created.playerId, sessionToken: created.sessionToken }).ok, false);
  rm.setReady({ roomCode: created.roomCode, playerId: created.playerId, sessionToken: created.sessionToken, isReady: true });
  rm.setReady({ roomCode: created.roomCode, playerId: guest.playerId, sessionToken: guest.sessionToken, isReady: true });
  const started = rm.startMatch({ roomCode: created.roomCode, requesterId: created.playerId, sessionToken: created.sessionToken });
  assert.equal(started.ok, true);
  assert.equal(started.snapshot.status, 'ACTIVE');

  // Host closes room cleanly
  assert.equal(rm.closeRoom({ roomCode: created.roomCode, requesterId: created.playerId, sessionToken: created.sessionToken }).ok, true);
  assert.equal(rm.getRoomSnapshot(created.roomCode), null);
});

test('Heartbeat timeout, reconnect token validation, cooldown, duplicate eventId, and distance validation', () => {
  const rm = new RoomManager();
  const t0 = 1_000_000;
  const created = rm.createRoom({ hostName: 'Host', nowMs: t0 });
  const guest = rm.joinRoom({ roomCode: created.roomCode, playerName: 'Guest', nowMs: t0 });

  // Valid attack
  const atk1 = rm.handlePlayerAction({
    roomCode: created.roomCode,
    playerId: guest.playerId,
    sessionToken: guest.sessionToken,
    eventId: 'evt_1',
    actionType: 'attack',
    targetPos: { x: 0, z: 10 },
    nowMs: t0 + 100,
  });
  assert.equal(atk1.ok, true);

  // Duplicate eventId rejected
  const dup = rm.handlePlayerAction({
    roomCode: created.roomCode,
    playerId: guest.playerId,
    sessionToken: guest.sessionToken,
    eventId: 'evt_1',
    actionType: 'attack',
    nowMs: t0 + 900,
  });
  assert.equal(dup.ok, false);

  // Cooldown rejected
  const fast = rm.handlePlayerAction({
    roomCode: created.roomCode,
    playerId: guest.playerId,
    sessionToken: guest.sessionToken,
    eventId: 'evt_2',
    actionType: 'attack',
    nowMs: t0 + 200,
  });
  assert.equal(fast.ok, false);

  // Too-far distance rejected
  const far = rm.handlePlayerAction({
    roomCode: created.roomCode,
    playerId: guest.playerId,
    sessionToken: guest.sessionToken,
    eventId: 'evt_3',
    actionType: 'interact',
    targetPos: { x: 40, z: 40 },
    nowMs: t0 + 2_000,
  });
  assert.equal(far.ok, false);

  // Heartbeat sweep marks silent player RECONNECTING
  const swept = rm.sweepAllHeartbeats(t0 + 20_000);
  assert.equal(swept.length, 1);

  // Bad token reconnect rejected
  assert.equal(rm.reconnectPlayer({ roomCode: created.roomCode, playerId: guest.playerId, sessionToken: 'wrong', nowMs: t0 + 21_000 }).ok, false);

  // Valid token reconnect succeeds
  const rec = rm.reconnectPlayer({ roomCode: created.roomCode, playerId: guest.playerId, sessionToken: guest.sessionToken, nowMs: t0 + 21_000 });
  assert.equal(rec.ok, true);

  // Envelope PING / PONG
  const pong = dispatchClientEnvelope(rm, {
    type: 'PING',
    payload: { roomCode: created.roomCode, playerId: guest.playerId, sessionToken: guest.sessionToken },
  }, t0 + 22_000);
  assert.equal(pong.type, 'PONG');
  assert.equal(pong.ok, true);
});

test('TikTok LIVE placeholder stays honestly NOT_CONNECTED', async () => {
  const adapter = new TikTokLiveAdapterPlaceholder();
  assert.equal(adapter.getStatus().status, 'NOT_CONNECTED');
  const res = await adapter.connect();
  assert.equal(res.ok, false);
  assert.equal(res.status, 'NOT_CONNECTED');
});
