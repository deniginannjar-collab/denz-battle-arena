import { DenzWsSkeletonClient } from './ws-client.js';

const NAME_INVALID_CHARS = /[^A-Za-z0-9_@.-]/g;
const ROOM_CODE_REGEX = /^[A-Z0-9-]{4,12}$/;
const MAX_LOG_ITEMS = 24;
const COOLDOWNS_MS = {
  attack: 450,
  skill: 2500,
  jump: 600,
  defend: 300,
  interact: 700,
};

const els = {
  connPill: document.getElementById('conn-pill'),
  joinScreen: document.getElementById('join-screen'),
  arenaScreen: document.getElementById('arena-screen'),
  joinForm: document.getElementById('join-form'),
  playerName: document.getElementById('player-name-input'),
  roomCode: document.getElementById('room-code-input'),
  endpoint: document.getElementById('endpoint-input'),
  joinError: document.getElementById('join-error'),
  previewBtn: document.getElementById('preview-btn'),
  charCards: Array.from(document.querySelectorAll('.char-card')),
  hudRoomCode: document.getElementById('hud-room-code'),
  hudPlayerCount: document.getElementById('hud-player-count'),
  hudReadyCount: document.getElementById('hud-ready-count'),
  hudCharacter: document.getElementById('hud-character'),
  hudModeChip: document.getElementById('hud-mode-chip'),
  readyBtn: document.getElementById('ready-btn'),
  cameraBtn: document.getElementById('camera-btn'),
  leaveBtn: document.getElementById('leave-btn'),
  joystickBase: document.getElementById('joystick-base'),
  joystickKnob: document.getElementById('joystick-knob'),
  joystickReadout: document.getElementById('joystick-readout'),
  pingReadout: document.getElementById('ping-readout'),
  eventLog: document.getElementById('event-log'),
  actionButtons: Array.from(document.querySelectorAll('.action-btn')),
};

let selectedCharacter = 'hero_male';
let cameraMode = 'THIRD_PERSON';
let isReady = false;
const lastActionAt = new Map();

function sanitizeName(raw) {
  return String(raw || '').trim().replace(NAME_INVALID_CHARS, '').slice(0, 20);
}

function normalizeRoomCode(raw) {
  return String(raw || '').trim().toUpperCase();
}

function showError(msg) {
  if (!msg) {
    els.joinError.hidden = true;
    els.joinError.textContent = '';
    return;
  }
  els.joinError.hidden = false;
  els.joinError.textContent = msg;
}

function setConnectionStatus(state, label) {
  els.connPill.className = 'pill';
  if (state === 'connected') {
    els.connPill.classList.add('pill-connected');
  } else if (state === 'connecting') {
    els.connPill.classList.add('pill-connecting');
  } else {
    els.connPill.classList.add('pill-disconnected');
  }
  els.connPill.textContent = label;
}

function appendLog(direction, envelope) {
  const item = document.createElement('li');
  const time = new Date().toLocaleTimeString('id-ID', { hour12: false });
  const type = envelope && envelope.type ? envelope.type : 'UNKNOWN';
  const summary = envelope && envelope.ok === false
    ? `ERR: ${envelope.reason || 'gagal'}`
    : envelope && envelope.payload && envelope.payload.actionType
      ? envelope.payload.actionType
      : '';
  item.textContent = `[${time}] ${direction} ${type}${summary ? ` • ${summary}` : ''}`;
  els.eventLog.prepend(item);
  while (els.eventLog.children.length > MAX_LOG_ITEMS) {
    els.eventLog.removeChild(els.eventLog.lastChild);
  }
  if (type === 'PONG') {
    els.pingReadout.textContent = `PING: OK (${time})`;
  }
}

function applySnapshot(snapshot) {
  if (!snapshot) return;
  if (snapshot.roomCode) els.hudRoomCode.textContent = snapshot.roomCode;
  if (typeof snapshot.playerCount === 'number' && typeof snapshot.capacity === 'number') {
    els.hudPlayerCount.textContent = `${snapshot.playerCount}/${snapshot.capacity}`;
  }
  if (typeof snapshot.readyCount === 'number') {
    els.hudReadyCount.textContent = String(snapshot.readyCount);
  }
}

const client = new DenzWsSkeletonClient({
  onStatus: setConnectionStatus,
  onEnvelopeLog: appendLog,
  onSnapshot: applySnapshot,
});

function enterArenaScreen(mode, roomCode) {
  els.joinScreen.hidden = true;
  els.arenaScreen.hidden = false;
  els.hudRoomCode.textContent = roomCode;
  els.hudCharacter.textContent = selectedCharacter;
  els.hudModeChip.textContent = mode === 'local' ? 'MODE: SIMULATION' : `MODE: ${mode.toUpperCase()}`;
  isReady = false;
  updateReadyButton();
}

function returnToJoinScreen() {
  els.arenaScreen.hidden = true;
  els.joinScreen.hidden = false;
  els.eventLog.textContent = '';
  els.pingReadout.textContent = 'PING: —';
  resetJoystick();
}

function updateReadyButton() {
  els.readyBtn.textContent = isReady ? 'READY: SIAP' : 'READY: BELUM';
  els.readyBtn.classList.toggle('is-ready', isReady);
}

// Character selector
els.charCards.forEach((card) => {
  card.addEventListener('click', () => {
    selectedCharacter = card.dataset.charId || 'hero_male';
    els.charCards.forEach((btn) => {
      const active = btn === card;
      btn.classList.toggle('is-selected', active);
      btn.setAttribute('aria-checked', String(active));
    });
  });
});

// Join submit
els.joinForm.addEventListener('submit', async (event) => {
  event.preventDefault();
  showError('');

  const playerName = sanitizeName(els.playerName.value);
  const roomCode = normalizeRoomCode(els.roomCode.value);
  const endpointUrl = els.endpoint.value;

  if (playerName.length < 2) {
    showError('Nama pemain minimal 2 karakter (huruf, angka, _, ., -, @).');
    return;
  }
  if (!ROOM_CODE_REGEX.test(roomCode)) {
    showError('Format kode room harus 4–12 karakter (A-Z, 0-9, atau tanda hubung).');
    return;
  }

  const res = await client.connectAndJoin({
    playerName,
    roomCode,
    characterId: selectedCharacter,
    endpointUrl,
  });

  if (!res.ok) {
    showError(res.reason || 'Gagal bergabung ke room.');
    return;
  }
  enterArenaScreen(res.mode, roomCode);
});

// Offline preview button
els.previewBtn.addEventListener('click', async () => {
  showError('');
  const playerName = sanitizeName(els.playerName.value) || 'Peserta_Uji';
  const rawRoom = normalizeRoomCode(els.roomCode.value);
  const roomCode = ROOM_CODE_REGEX.test(rawRoom) ? rawRoom : 'DENZ-SIM';
  const res = await client.connectAndJoin({
    playerName,
    roomCode,
    characterId: selectedCharacter,
    endpointUrl: '',
  });
  if (res.ok) {
    enterArenaScreen(res.mode, roomCode);
  }
});

// Ready toggle
els.readyBtn.addEventListener('click', async () => {
  isReady = !isReady;
  updateReadyButton();
  await client.setReady(isReady);
});

// Camera TP/FP toggle
els.cameraBtn.addEventListener('click', () => {
  cameraMode = cameraMode === 'THIRD_PERSON' ? 'FIRST_PERSON' : 'THIRD_PERSON';
  els.cameraBtn.textContent = cameraMode === 'THIRD_PERSON' ? 'KAMERA: TP' : 'KAMERA: FP';
  appendLog('LOCAL', { type: 'CAMERA_MODE', payload: { actionType: cameraMode } });
});

// Leave room
els.leaveBtn.addEventListener('click', async () => {
  await client.leave();
  returnToJoinScreen();
});

// Action buttons with client-side cooldown hint
els.actionButtons.forEach((button) => {
  button.addEventListener('click', async () => {
    const action = button.dataset.action;
    if (!action) return;
    const now = Date.now();
    const cooldown = COOLDOWNS_MS[action] || 300;
    const last = lastActionAt.get(action) || 0;
    if (now - last < cooldown) {
      appendLog('BLOCK', { type: 'COOLDOWN', ok: false, reason: `${action} (${cooldown - (now - last)}ms)` });
      return;
    }
    lastActionAt.set(action, now);
    button.classList.add('is-cooldown');
    window.setTimeout(() => button.classList.remove('is-cooldown'), Math.min(cooldown, 500));
    await client.sendAction(action);
  });
});

// Virtual Joystick (pointer capture)
let activePointerId = null;

function resetJoystick() {
  activePointerId = null;
  els.joystickKnob.style.transform = 'translate(0px, 0px)';
  els.joystickReadout.textContent = 'MOVE x: 0.00 | y: 0.00';
}

function updateJoystick(clientX, clientY) {
  const rect = els.joystickBase.getBoundingClientRect();
  const cx = rect.left + rect.width / 2;
  const cy = rect.top + rect.height / 2;
  const maxRadius = rect.width * 0.32;
  const dx = clientX - cx;
  const dy = clientY - cy;
  const dist = Math.hypot(dx, dy);
  const clamped = Math.min(dist, maxRadius);
  const angle = Math.atan2(dy, dx);
  const ox = Math.cos(angle) * clamped;
  const oy = Math.sin(angle) * clamped;
  els.joystickKnob.style.transform = `translate(${ox.toFixed(1)}px, ${oy.toFixed(1)}px)`;
  const nx = maxRadius > 0 ? ox / maxRadius : 0;
  const ny = maxRadius > 0 ? oy / maxRadius : 0;
  els.joystickReadout.textContent = `MOVE x: ${nx.toFixed(2)} | y: ${ny.toFixed(2)}`;
}

els.joystickBase.addEventListener('pointerdown', (e) => {
  activePointerId = e.pointerId;
  els.joystickBase.setPointerCapture(e.pointerId);
  updateJoystick(e.clientX, e.clientY);
});

els.joystickBase.addEventListener('pointermove', (e) => {
  if (e.pointerId !== activePointerId) return;
  updateJoystick(e.clientX, e.clientY);
});

els.joystickBase.addEventListener('pointerup', (e) => {
  if (e.pointerId !== activePointerId) return;
  resetJoystick();
});

els.joystickBase.addEventListener('pointercancel', resetJoystick);
