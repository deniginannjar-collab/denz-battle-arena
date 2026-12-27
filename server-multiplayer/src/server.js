import http from 'node:http';
import { SERVER_CONFIG } from './config.js';
import { RoomManager } from './roomManager.js';
import { TikTokLiveAdapterPlaceholder } from './tiktokLiveAdapter.placeholder.js';
import { dispatchClientEnvelope } from './wsProtocol.js';

const roomManager = new RoomManager();
const tikTokAdapter = new TikTokLiveAdapterPlaceholder();

function setSecurityHeaders(res, req) {
  res.setHeader('X-Content-Type-Options', 'nosniff');
  res.setHeader('Cache-Control', 'no-store');
  const origin = req.headers.origin;
  if (SERVER_CONFIG.allowedOrigin && origin === SERVER_CONFIG.allowedOrigin) {
    res.setHeader('Access-Control-Allow-Origin', origin);
    res.setHeader('Vary', 'Origin');
  }
}

function sendJson(res, req, statusCode, data) {
  setSecurityHeaders(res, req);
  res.writeHead(statusCode, { 'Content-Type': 'application/json; charset=utf-8' });
  res.end(JSON.stringify(data));
}

function readJsonBody(req, maxBytes = 16 * 1024) {
  return new Promise((resolve, reject) => {
    let size = 0;
    const chunks = [];
    req.on('data', (chunk) => {
      size += chunk.length;
      if (size > maxBytes) {
        reject(new Error('Body terlalu besar.'));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => {
      try {
        resolve(JSON.parse(Buffer.concat(chunks).toString('utf8') || '{}'));
      } catch {
        reject(new Error('JSON tidak valid.'));
      }
    });
    req.on('error', reject);
  });
}

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url || '/', 'http://localhost');

  if (req.method === 'GET' && url.pathname === '/health') {
    return sendJson(res, req, 200, {
      status: 'ok',
      service: 'denz-battle-arena-multiplayer-skeleton',
      tiktok: tikTokAdapter.getStatus(),
      roomsActive: roomManager.rooms.size,
    });
  }

  if (req.method === 'GET' && url.pathname === '/api/rooms') {
    return sendJson(res, req, 200, { rooms: roomManager.listRoomSummaries() });
  }

  if (req.method === 'POST' && url.pathname === '/api/envelope') {
    try {
      const body = await readJsonBody(req);
      const reply = dispatchClientEnvelope(roomManager, body);
      return sendJson(res, req, reply.ok === false ? 400 : 200, reply);
    } catch (err) {
      return sendJson(res, req, 400, { ok: false, reason: err.message });
    }
  }

  return sendJson(res, req, 404, { ok: false, reason: 'Endpoint tidak ditemukan.' });
});

setInterval(() => {
  roomManager.sweepAllHeartbeats(Date.now());
}, SERVER_CONFIG.heartbeatCheckIntervalMs).unref();

server.listen(SERVER_CONFIG.port, () => {
  console.log(`[denz-multiplayer-skeleton] Listening on port ${SERVER_CONFIG.port}`);
});
