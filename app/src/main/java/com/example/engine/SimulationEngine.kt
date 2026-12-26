package com.example.engine

import com.example.domain.model.ActiveArenaEvent
import com.example.domain.model.ActivityKind
import com.example.domain.model.CharacterAppearance
import com.example.domain.model.CharacterGender
import com.example.domain.model.GiftEventType
import com.example.domain.model.LiveActivityItem
import com.example.domain.model.MatchHistoryEntry
import com.example.domain.model.PlayerConnectionState
import com.example.domain.model.PlayerEntity
import com.example.domain.model.SimCheckStatus
import com.example.domain.model.WorldRegion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Authoritative in-memory simulation engine for DENZ LIVE STUDIO.
 * Enforces cooldowns, payload sanitization, duplicate event protection,
 * HP/damage bounds, and XP/level progression without making external requests.
 */
class AuthoritativeArenaValidator {
  private val seenEventIds = LinkedHashSet<String>()
  private var lastAttackAtMs = 0L

  sealed class ValidationOutcome {
    data object Accepted : ValidationOutcome()
    data class Rejected(val reason: String) : ValidationOutcome()
  }

  fun validateIncomingEvent(
    eventId: String,
    payloadAmount: Int,
    playerX: Float,
    playerZ: Float,
  ): ValidationOutcome {
    if (eventId.isBlank() || eventId.length > 64) {
      return ValidationOutcome.Rejected("Payload ditolak: eventId tidak valid")
    }
    if (seenEventIds.contains(eventId)) {
      return ValidationOutcome.Rejected("Event duplikat ditolak ($eventId)")
    }
    if (payloadAmount <= 0 || payloadAmount > 10_000) {
      return ValidationOutcome.Rejected("Payload ditolak: nilai di luar batas aman ($payloadAmount)")
    }
    if (playerX.isNaN() || playerZ.isNaN() || playerX !in -45f..45f || playerZ !in -45f..45f) {
      return ValidationOutcome.Rejected("Koordinat di luar batas Mystic Forest")
    }
    if (seenEventIds.size > 500) {
      val first = seenEventIds.firstOrNull()
      if (first != null) seenEventIds.remove(first)
    }
    seenEventIds.add(eventId)
    return ValidationOutcome.Accepted
  }

  fun canAttack(nowMs: Long, cooldownMs: Long = 450L): Boolean {
    if (nowMs - lastAttackAtMs < cooldownMs) return false
    lastAttackAtMs = nowMs
    return true
  }

  fun sanitizeUsername(raw: String): String {
    val cleaned = raw.trim().replace(Regex("[^A-Za-z0-9_@.-]"), "")
    return cleaned.take(20).ifBlank { "Petualang" }
  }

  fun reset() {
    seenEventIds.clear()
    lastAttackAtMs = 0L
  }
}

object SimulationRosterFactory {
  private val sampleNames =
    listOf(
      "DeniHero" to CharacterGender.MALE,
      "AyuBlade" to CharacterGender.FEMALE,
      "BudiPro" to CharacterGender.MALE,
      "SitiQueen" to CharacterGender.FEMALE,
      "AlexGaming" to CharacterGender.MALE,
      "RinaStar" to CharacterGender.FEMALE,
      "FajarKnight" to CharacterGender.MALE,
    )

  private val sampleComments =
    listOf(
      "JOIN" to "AyuBlade",
      "Attack!" to "BudiPro",
      "Mantap, serang boss!" to "SitiQueen",
      "Go ke reruntuhan!" to "AlexGaming",
      "Hebat! Buka peti!" to "RinaStar",
      "Hati-hati di sungai!" to "FajarKnight",
    )

  fun createDummyPlayers(count: Int = 6): List<PlayerEntity> {
    val clamped = count.coerceIn(5, 10)
    return (0 until clamped).map { idx ->
      val (name, gender) = sampleNames[idx % sampleNames.size]
      val angle = (idx.toFloat() / clamped) * 2f * PI.toFloat()
      val radius = 7f + (idx % 3) * 3.5f
      PlayerEntity(
        id = "sim_player_${idx + 1}",
        name = if (idx < sampleNames.size) name else "${name}_${idx + 1}",
        isHost = false,
        isDummy = true,
        isVerifiedTikTok = false,
        hp = 90 + (idx % 3) * 10,
        maxHp = 110,
        energy = 85 + (idx % 2) * 15,
        maxEnergy = 100,
        xp = 320 + idx * 115,
        level = 3 + (idx % 5),
        x = cos(angle) * radius,
        z = sin(angle) * radius,
        yaw = angle + 1.5f,
        region = WorldRegion.MYSTIC_FOREST,
        appearance =
          CharacterAppearance(
            gender = gender,
            hairStyle = if (gender == CharacterGender.MALE) "Ranger Cut" else "Aurora Wave",
            armorStyle = listOf("Cobalt Guard", "Violet Shadow", "Forest Plate")[idx % 3],
            weaponType = listOf("Neon Blade", "Arcane Spear", "Runic Axe")[idx % 3],
            accentHex = listOf("#00E5FF", "#9D4EDD", "#FFB703")[idx % 3],
          ),
        connectionState = PlayerConnectionState.ONLINE,
        questsCompleted = 1 + (idx % 3),
        achievementScore = 450 + (7 - idx) * 135,
        giftPoints = (7 - idx) * 45,
      )
    }
  }

  fun stepDummyPlayers(players: List<PlayerEntity>, tick: Int): List<PlayerEntity> {
    return players.mapIndexed { idx, player ->
      if (player.connectionState != PlayerConnectionState.ONLINE) return@mapIndexed player
      val phase = tick * 0.14f + idx * 1.15f
      val radius = 6.5f + (idx % 3) * 4f
      val nextX = (cos(phase) * radius).coerceIn(-22f, 22f)
      val nextZ = (sin(phase * 0.85f) * radius).coerceIn(-22f, 22f)
      val nextYaw = (phase + PI.toFloat() * 0.5f)
      val xpGain = if (tick % 4 == idx % 4) 15 else 0
      val nextXp = player.xp + xpGain
      val nextLevel = max(player.level, 1 + nextXp / 200)
      player.copy(
        x = nextX,
        z = nextZ,
        yaw = nextYaw,
        xp = nextXp,
        level = nextLevel,
        achievementScore = player.achievementScore + xpGain,
      )
    }
  }

  fun nextSimulatedComment(tick: Int): LiveActivityItem {
    val (msg, author) = sampleComments[tick % sampleComments.size]
    return LiveActivityItem(
      id = "sim_cmt_${tick}_${Random.nextInt(1000, 9999)}",
      author = author,
      message = msg,
      kind = ActivityKind.COMMENT,
      timestampLabel = "SIM T+$tick",
      isSimulated = true,
    )
  }

  fun createEventForGift(giftType: GiftEventType, source: String): ActiveArenaEvent {
    val duration =
      when (giftType) {
        GiftEventType.ENERGY_BOOST -> 15
        GiftEventType.TREASURE_CHEST -> 25
        GiftEventType.DRAGON_EVENT -> 35
        GiftEventType.MYSTERY_PORTAL -> 30
        GiftEventType.COMMUNITY_RESCUE -> 30
        GiftEventType.WORLD_BOSS -> 45
      }
    return ActiveArenaEvent(
      id = "evt_${giftType.name}_${System.currentTimeMillis()}",
      title = giftType.label,
      eventType = giftType,
      sourceLabel = source,
      remainingSeconds = duration,
      totalSeconds = duration,
    )
  }

  fun sampleInitialHistory(): List<MatchHistoryEntry> =
    listOf(
      MatchHistoryEntry(
        id = "hist_001",
        sessionCode = "DENZ-7410",
        region = WorldRegion.MYSTIC_FOREST,
        durationLabel = "14m 20s",
        playerCount = 7,
        topAchiever = "@Deni_Ginanjar (Lv 10)",
        topSupporter = "DeniHero (320 pts)",
        bossDefeated = true,
        isSimulated = true,
      )
    )
}
