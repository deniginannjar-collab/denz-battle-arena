/**
 * Kerangka Klien WebSocket / HTTP Envelope untuk DENZ Battle Arena.
 * Catatan keamanan:
 * - sessionToken hanya disimpan di memori tab (TIDAK pernah di localStorage).
 * - URL endpoint divalidasi ketat (hanya http:, https:, ws:, wss:).
 * - Jika endpoint kosong, otomatis berjalan dalam mode SIMULATION / PLACEHOLDER lokal.
 */

const ALLOWED_PROTOCOLS = new Set(['http:', 'https:', 'ws:', 'wss:']);

export function validateEndpointUrl(rawUrl) {
  const trimmed = (rawUrl || '').trim();
  if (!trimmed) return { ok: true, mode: 'local', url: '' };
  try {
    const parsed = new URL(trimmed);
    if (!ALLOWED_PROTOCOLS.has(parsed.protocol)) {
      return { ok: false, reason: 'Endpoint hanya mendukung http://, https://, ws://, atau wss://.' };
    }
    const mode = parsed.protocol === 'ws:' || parsed.protocol === 'wss:' ? 'ws' : 'http';
    return { ok: true, mode, url: parsed.toString() };
  } catch {
    return { ok: false, reason: 'Format URL endpoint tidak valid.' };
  }
}

export class DenzWsSkeletonClient {
  constructor({ onStatus, onEnvelopeLog, onSnapshot }) {
    this.onStatus = onStatus;
    this.onEnvelopeLog = onEnvelopeLog;
    this.onSnapshot = onSnapshot;

    // Kredensial sesi disimpan hanya di memori runtime
    this.mode = 'local';
    this.endpointUrl = '';
    this.ws = null;
    this.pingTimer = null;
    this.seq = 0;

    this.roomCode = null;
    this.playerId = null;
    this.sessionToken = null;
    this.characterId = 'hero_male';
    this.playerName = '';
    this.isReady = false;
  }

  _nextEventId(prefix) {
    this.seq += 1;
    const rand = Math.random().toString(36).slice(2, 7);
    return `${prefix}_${Date.now()}_${this.seq}_${rand}`;
  }

  _log(direction, envelope) {
    if (this.onEnvelopeLog) {
      this.onEnvelopeLog(direction, envelope);
    }
  }

  _setStatus(state, label) {
    if (this.onStatus) {
      this.onStatus(state, label);
    }
  }

  async connectAndJoin({ playerName, roomCode, characterId, endpointUrl }) {
    const check = validateEndpointUrl(endpointUrl);
    if (!check.ok) {
      return { ok: false, reason: check.reason };
    }

    this.mode = check.mode;
    this.endpointUrl = check.url;
    this.playerName = playerName;
    this.roomCode = roomCode;
    this.characterId = characterId;
    this.isReady = false;

    const envelope = {
      type: 'JOIN_ROOM',
      payload: {
        roomCode,
        playerName,
        characterId,
      },
    };

    if (this.mode === 'local') {
      this.playerId = `sim_${Math.random().toString(36).slice(2, 8)}`;
      this.sessionToken = null;
      this._setStatus('connected', 'SIMULATION');
      this._log('OUT', envelope);
      const localSnapshot = {
        roomCode,
        capacity: 8,
        playerCount: 1,
        readyCount: 0,
        players: [{ id: this.playerId, name: playerName, characterId, isReady: false }],
      };
      this._log('IN', { type: 'ROOM_JOINED', ok: true, mode: 'LOCAL_SKELETON', snapshot: localSnapshot });
      if (this.onSnapshot) this.onSnapshot(localSnapshot);
      this._startHeartbeat();
      return { ok: true, mode: 'local', snapshot: localSnapshot };
    }

    this._setStatus('connecting', 'CONNECTING');

    if (this.mode === 'http') {
      const response = await this._sendHttpEnvelope(envelope);
      if (!response.ok) {
        this._setStatus('disconnected', 'DISCONNECTED');
        return response;
      }
      this.playerId = response.playerId || null;
      this.sessionToken = response.sessionToken || null;
      this._setStatus('connected', 'CONNECTED');
      if (response.snapshot && this.onSnapshot) this.onSnapshot(response.snapshot);
      this._startHeartbeat();
      return { ok: true, mode: 'http', snapshot: response.snapshot };
    }

    // Mode WebSocket (RFC-6455) — menunggu backend WS produksi aktif
    return this._openWebSocket(envelope);
  }

  _openWebSocket(initialEnvelope) {
    return new Promise((resolve) => {
      try {
        const ws = new WebSocket(this.endpointUrl);
        this.ws = ws;
        let settled = false;

        const finish = (result) => {
          if (!settled) {
            settled = true;
            resolve(result);
          }
        };

        ws.addEventListener('open', () => {
          this._setStatus('connected', 'CONNECTED');
          this._log('OUT', initialEnvelope);
          ws.send(JSON.stringify(initialEnvelope));
          this._startHeartbeat();
          finish({ ok: true, mode: 'ws', snapshot: null });
        });

        ws.addEventListener('message', (event) => {
          try {
            const data = JSON.parse(String(event.data));
            this._log('IN', data);
            if (data.playerId) this.playerId = data.playerId;
            if (data.sessionToken) this.sessionToken = data.sessionToken;
            if (data.snapshot && this.onSnapshot) this.onSnapshot(data.snapshot);
          } catch {
            this._log('IN', { type: 'PARSE_ERROR', ok: false });
          }
        });

        ws.addEventListener('error', () => {
          this._setStatus('disconnected', 'DISCONNECTED');
          finish({ ok: false, reason: 'Koneksi WebSocket gagal. Pastikan server WS sudah aktif.' });
        });

        ws.addEventListener('close', () => {
          this._stopHeartbeat();
          this.ws = null;
          if (this.roomCode) {
            this._setStatus('disconnected', 'DISCONNECTED');
          }
        });
      } catch {
        this._setStatus('disconnected', 'DISCONNECTED');
        resolve({ ok: false, reason: 'Tidak dapat membuka koneksi WebSocket.' });
      }
    });
  }

  async _sendHttpEnvelope(envelope) {
    this._log('OUT', envelope);
    try {
      const res = await fetch(this.endpointUrl, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(envelope),
      });
      const data = await res.json();
      this._log('IN', data);
      return data;
    } catch {
      const err = { ok: false, reason: 'Server HTTP /api/envelope tidak dapat dijangkau.' };
      this._log('IN', { type: 'NETWORK_ERROR', ...err });
      return err;
    }
  }

  async sendEnvelope(type, extraPayload = {}) {
    const envelope = {
      type,
      payload: {
        roomCode: this.roomCode,
        playerId: this.playerId,
        sessionToken: this.sessionToken,
        ...extraPayload,
      },
    };

    if (this.mode === 'local') {
      this._log('OUT', { type, payload: { ...extraPayload, mode: 'LOCAL_SKELETON' } });
      return { ok: true, local: true };
    }

    if (this.mode === 'http') {
      const res = await this._sendHttpEnvelope(envelope);
      if (res.snapshot && this.onSnapshot) this.onSnapshot(res.snapshot);
      return res;
    }

    if (this.mode === 'ws' && this.ws && this.ws.readyState === WebSocket.OPEN) {
      this._log('OUT', { type, payload: { ...extraPayload, roomCode: this.roomCode } });
      this.ws.send(JSON.stringify(envelope));
      return { ok: true };
    }

    return { ok: false, reason: 'Belum terhubung ke server.' };
  }

  async setReady(isReady) {
    this.isReady = Boolean(isReady);
    const res = await this.sendEnvelope('SET_READY', { isReady: this.isReady });
    if (this.mode === 'local' && this.onSnapshot) {
      this.onSnapshot({
        roomCode: this.roomCode,
        capacity: 8,
        playerCount: 1,
        readyCount: this.isReady ? 1 : 0,
      });
    }
    return res;
  }

  async sendAction(actionType, payload = {}) {
    const eventId = this._nextEventId(actionType);
    return this.sendEnvelope('PLAYER_ACTION', {
      eventId,
      actionType,
      ...payload,
    });
  }

  _startHeartbeat() {
    this._stopHeartbeat();
    this.pingTimer = window.setInterval(() => {
      if (this.roomCode) {
        this.sendEnvelope('PING');
      }
    }, 10_000);
  }

  _stopHeartbeat() {
    if (this.pingTimer !== null) {
      window.clearInterval(this.pingTimer);
      this.pingTimer = null;
    }
  }

  async leave() {
    if (this.roomCode) {
      await this.sendEnvelope('LEAVE_ROOM');
    }
    this._stopHeartbeat();
    if (this.ws) {
      this.ws.close();
      this.ws = null;
    }
    this.roomCode = null;
    this.playerId = null;
    this.sessionToken = null;
    this.isReady = false;
    this._setStatus('disconnected', 'DISCONNECTED');
  }
}
