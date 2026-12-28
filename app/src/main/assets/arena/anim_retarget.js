/**
 * Monster-only animation clip selector & state definitions.
 * All player / soldier / hero / avatar retargeting and legacy clip mappings have been removed.
 */

export const MONSTER_ANIM_STATES = {
  ZOMBIE: Object.freeze(['idle', 'walk', 'attack', 'hit', 'death']),
  BOSS: Object.freeze(['idle', 'chase', 'slam', 'roar', 'hit', 'death']),
};

const REST_CLIP_NAME_RE = /^(tpose|restpose|bindpose)$/i;

const MONSTER_STATE_PATTERNS = {
  idle: /idle|stand|breath/i,
  walk: /walk|run|jog|move|stride|shamble/i,
  chase: /chase|charge|run|walk|sprint|rush/i,
  attack: /attack|swipe|claw|bite|strike|slash/i,
  slam: /slam|skill|smash|stomp|heavy|breath|attack/i,
  roar: /roar|scream|howl|taunt|shout/i,
  hit: /hit|hurt|damage|pain|flinch|stagger/i,
  death: /death|dead|die|fall|collapse/i,
};

export function selectPrimaryActionClip(animations) {
  if (!Array.isArray(animations) || animations.length === 0) return null;
  const nonRest = animations.find(
    (c) => c && c.name && !REST_CLIP_NAME_RE.test(String(c.name).trim())
  );
  return nonRest || animations[0] || null;
}

export function resolveMonsterClip(animations, stateKey, isBoss = false) {
  if (!Array.isArray(animations) || animations.length === 0) return null;
  const allowed = isBoss ? MONSTER_ANIM_STATES.BOSS : MONSTER_ANIM_STATES.ZOMBIE;
  const normalized = String(stateKey || '').toLowerCase();
  if (!allowed.includes(normalized)) return null;
  const pattern = MONSTER_STATE_PATTERNS[normalized];
  if (!pattern) return null;
  return (
    animations.find(
      (c) => c && c.name && !REST_CLIP_NAME_RE.test(String(c.name).trim()) && pattern.test(c.name)
    ) || null
  );
}
