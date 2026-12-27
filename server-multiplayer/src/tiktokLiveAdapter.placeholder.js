/**
 * Standalone TikTok LIVE Adapter Placeholder.
 *
 * IMPORTANT: No live TikTok API/OAuth/event stream is connected here.
 * This module intentionally stays in NOT_CONNECTED mode so the app never
 * fabricates live viewer comments or gifts as real events.
 */
export class TikTokLiveAdapterPlaceholder {
  constructor() {
    this.status = 'NOT_CONNECTED';
    this.configured = Boolean(process.env.TIKTOK_LIVE_PROVIDER_KEY);
  }

  getStatus() {
    return {
      status: this.status,
      configured: this.configured,
      broadcastPathSeparatedFromEvents: true,
      note: 'Placeholder saja: integrasi komentar/gift TikTok LIVE resmi belum diaktifkan.',
    };
  }

  async connect() {
    return {
      ok: false,
      status: this.status,
      reason: 'Integrasi TikTok LIVE resmi belum dihubungkan. Gunakan Simulation Mode lokal untuk pengujian.',
    };
  }

  async disconnect() {
    this.status = 'NOT_CONNECTED';
    return { ok: true, status: this.status };
  }
}
