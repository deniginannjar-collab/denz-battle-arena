package com.example.domain.model

enum class StudioMenu(val label: String, val shortLabel: String) {
  DASHBOARD("Dashboard", "Studio"),
  LOBBY("Lobby Match", "Lobby"),
  BATTLE_ARENA("Battle Arena", "Arena 3D"),
  TIKTOK_CONNECT("TikTok Connect", "TikTok"),
  PLAYERS("Players", "Players"),
  GIFT_CONTROL("Gift Control", "Gifts"),
  LEADERBOARD("Leaderboard", "Ranks"),
  MATCH_HISTORY("Match History", "History"),
  SETTINGS("Settings", "Settings"),
}

enum class WorkspaceMode {
  HOST_STUDIO,
  PLAYER_PORTAL,
}

enum class SessionStatus(val label: String) {
  IDLE("STANDBY"),
  LOBBY("LOBBY"),
  ACTIVE("SESSION LIVE"),
  PAUSED("PAUSED"),
}

enum class TikTokConnectionStatus(val label: String) {
  NOT_CONNECTED("NOT CONNECTED"),
  SIMULATION_ONLY("SIMULATION ONLY"),
}

enum class CameraMode(val label: String) {
  THIRD_PERSON("Third Person"),
  FIRST_PERSON("First Person"),
}

enum class GraphicsQuality(val label: String, val pixelRatio: Float, val detailLevel: Int) {
  LOW("Low", 0.65f, 1),
  MEDIUM("Medium", 0.85f, 2),
  HIGH("High", 1.0f, 3),
}

enum class ArenaWeaponType(val wireId: String, val label: String) {
  PISTOL("pistol", "Pistol"),
  RIFLE("rifle", "Rifle"),
  SHOTGUN("shotgun", "Shotgun"),
  UNARMED("none", "Kosong");

  companion object {
    fun fromWireId(raw: String?): ArenaWeaponType? =
      entries.firstOrNull { it.wireId.equals(raw?.trim(), ignoreCase = true) }
  }
}

enum class Stance(val wireId: String, val label: String) {
  STAND("STAND", "BERDIRI"),
  CROUCH("CROUCH", "JONGKOK"),
  PRONE("PRONE", "TIARAP");

  companion object {
    fun fromWireId(raw: String?): Stance =
      entries.firstOrNull { it.wireId.equals(raw?.trim(), ignoreCase = true) } ?: STAND
  }
}

typealias ArenaPosture = Stance

enum class ArenaCharacterPreset(
  val label: String,
  val roleTag: String,
  val gender: CharacterGender,
  val armorStyle: String,
  val accentHex: String,
  val isAvailable: Boolean = true,
  val modelFileName: String,
  val fallbackModelFileName: String,
  val celebrationClipName: String,
  val celebrationLabel: String,
  val shortModelTag: String,
) {
  SOLDIER(
    label = "Soldier",
    roleTag = "Tactical Ops",
    gender = CharacterGender.MALE,
    armorStyle = "Tactical Forest",
    accentHex = "#2DE39D",
    isAvailable = true,
    modelFileName = "soldier_sf.glb",
    fallbackModelFileName = "hero_male.glb",
    celebrationClipName = "",
    celebrationLabel = "Siaga",
    shortModelTag = "SF",
  ),
  EXPLORER(
    label = "Hero",
    roleTag = "Avaturn Hero",
    gender = CharacterGender.MALE,
    armorStyle = "Avaturn Suit",
    accentHex = "#D6A962",
    isAvailable = true,
    modelFileName = "hero_male.glb",
    fallbackModelFileName = "soldier_sf.glb",
    celebrationClipName = "",
    celebrationLabel = "Siaga",
    shortModelTag = "HM",
  ),
  KNIGHT(
    label = "Knight",
    roleTag = "KayKit Knight",
    gender = CharacterGender.MALE,
    armorStyle = "Steel Plate",
    accentHex = "#60A5FA",
    isAvailable = true,
    modelFileName = "Knight.glb",
    fallbackModelFileName = "soldier_sf.glb",
    celebrationClipName = "",
    celebrationLabel = "Siaga",
    shortModelTag = "KN",
  ),
  SCOUT(
    label = "Scout",
    roleTag = "Kosong",
    gender = CharacterGender.MALE,
    armorStyle = "Canopy Recon",
    accentHex = "#38BDF8",
    isAvailable = false,
    modelFileName = "",
    fallbackModelFileName = "",
    celebrationClipName = "",
    celebrationLabel = "",
    shortModelTag = "",
  ),
  MEDIC(
    label = "Medic",
    roleTag = "Kosong",
    gender = CharacterGender.MALE,
    armorStyle = "Medic Tactical",
    accentHex = "#F472B6",
    isAvailable = false,
    modelFileName = "",
    fallbackModelFileName = "",
    celebrationClipName = "",
    celebrationLabel = "",
    shortModelTag = "",
  );

  companion object {
    fun fromName(raw: String?): ArenaCharacterPreset? =
      entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
  }
}

enum class WorldRegion(
  val title: String,
  val subtitle: String,
  val isPlayableNow: Boolean,
) {
  MYSTIC_FOREST("MYSTIC FOREST", "Hutan hijau, sungai, reruntuhan, monster hutan & peti rahasia", true),
  LOST_DUNGEON("LOST DUNGEON", "Ruang bawah tanah, jebakan & harta karun (Tahap Lanjutan)", false),
  FROZEN_MOUNTAIN("FROZEN MOUNTAIN", "Gunung es, salju, gua & monster es (Tahap Lanjutan)", false),
  DRAGON_KINGDOM("DRAGON KINGDOM", "Benteng kerajaan naga & boss legendaris (Tahap Lanjutan)", false),
  ANCIENT_KINGDOM("ANCIENT KINGDOM", "Desa kuno, kastil & misi eksplorasi (Tahap Lanjutan)", false),
}

enum class CharacterGender(val label: String) {
  MALE("Pria"),
  FEMALE("Wanita"),
}

data class CharacterAppearance(
  val gender: CharacterGender = CharacterGender.MALE,
  val hairStyle: String = "Cyber Spike",
  val armorStyle: String = "Tactical Forest",
  val weaponType: String = "Pistol",
  val accentHex: String = "#2DE39D",
)

enum class PlayerConnectionState(val label: String) {
  ONLINE("Online"),
  RECONNECTING("Reconnecting"),
  OFFLINE("Offline"),
}

data class InventoryItem(
  val id: String,
  val name: String,
  val category: String,
  val quantity: Int,
)

data class QuestProgress(
  val id: String,
  val title: String,
  val description: String,
  val current: Int,
  val target: Int,
  val rewardXp: Int,
  val completed: Boolean = current >= target,
)

data class PlayerEntity(
  val id: String,
  val name: String,
  val isHost: Boolean = false,
  val isDummy: Boolean = false,
  val isReady: Boolean = false,
  val isVerifiedTikTok: Boolean = false,
  val hp: Int = 100,
  val maxHp: Int = 100,
  val energy: Int = 100,
  val maxEnergy: Int = 100,
  val xp: Int = 0,
  val level: Int = 1,
  val x: Float = 0f,
  val z: Float = 6f,
  val yaw: Float = 0f,
  val region: WorldRegion = WorldRegion.MYSTIC_FOREST,
  val appearance: CharacterAppearance = CharacterAppearance(),
  val connectionState: PlayerConnectionState = PlayerConnectionState.ONLINE,
  val questsCompleted: Int = 0,
  val achievementScore: Int = 0,
  val giftPoints: Int = 0,
)

enum class GiftEventType(val label: String, val effectSummary: String) {
  ENERGY_BOOST("Gift -> Energi", "Pulihkan +35 Energi & +15 HP seluruh petualang"),
  TREASURE_CHEST("Gift -> Harta Karun", "Munculkan Peti Rahasia berisi XP & Relik"),
  DRAGON_EVENT("Gift -> Event Dragon", "Bangunkan Shadow Wyvern di langit Mystic Forest"),
  MYSTERY_PORTAL("Gift -> Portal Ajaib", "Buka Portal Ajaib di Reruntuhan Kuno"),
  COMMUNITY_RESCUE("Community Rescue", "Misi penyelamatan bersama: 2x XP selama 30 detik"),
  WORLD_BOSS("World Boss", "Boss Naga muncul untuk diserang bersama"),
}

data class GiftRuleConfig(
  val id: String,
  val eventType: GiftEventType,
  val coinThreshold: Int,
  val cooldownSeconds: Int,
  val lastTriggeredAtMs: Long = 0L,
  val enabled: Boolean = true,
)

data class ActiveArenaEvent(
  val id: String,
  val title: String,
  val eventType: GiftEventType,
  val sourceLabel: String,
  val remainingSeconds: Int,
  val totalSeconds: Int,
)

enum class ActivityKind {
  COMMENT,
  GIFT,
  SYSTEM,
  COMBAT,
}

data class LiveActivityItem(
  val id: String,
  val author: String,
  val message: String,
  val kind: ActivityKind,
  val timestampLabel: String,
  val isSimulated: Boolean,
)

data class MatchHistoryEntry(
  val id: String,
  val sessionCode: String,
  val region: WorldRegion,
  val durationLabel: String,
  val playerCount: Int,
  val topAchiever: String,
  val topSupporter: String,
  val bossDefeated: Boolean,
  val isSimulated: Boolean,
)

enum class SimCheckStatus {
  PENDING,
  PASS,
  FAIL,
}

data class SimVerificationItem(
  val code: String,
  val title: String,
  val status: SimCheckStatus = SimCheckStatus.PENDING,
  val detail: String = "Belum dijalankan",
)

data class ArenaWorldSummary(
  val monsterHp: Int = 180,
  val monsterMaxHp: Int = 180,
  val monsterAiState: String = "PATROL",
  val bossActive: Boolean = false,
  val bossHp: Int = 450,
  val bossMaxHp: Int = 450,
  val chestOpenedCount: Int = 0,
  val portalActive: Boolean = false,
  val checkpointReached: Boolean = false,
  val playerSabotaged: Boolean = false,
  val nearbyTargetLabel: String = "Jelajahi Mystic Forest",
  val ammoCurrent: Int = 12,
  val ammoMax: Int = 12,
  val ammoReserve: Int = 72,
  val isReloading: Boolean = false,
  val playerPosture: ArenaPosture = ArenaPosture.STAND,
  val tacticalStageId: Int = 1,
  val tacticalStageName: String = "Stage 1: Zombie Outbreak",
  val tacticalStageTimeLeft: Int = 120,
  val tacticalGateActive: Boolean = false,
  val tacticalGateId: Int = 0,
  val tacticalGateName: String = "",
  val tacticalGateTimeLeft: Int = 60,
  val tacticalGateObjective: String = "",
  val tacticalGateProgress: String = "",
  val tacticalActiveArchetypes: List<String> = emptyList(),
)

data class StudioUiState(
  val currentMenu: StudioMenu = StudioMenu.DASHBOARD,
  val workspaceMode: WorkspaceMode = WorkspaceMode.HOST_STUDIO,
  val sessionCode: String = "DENZ-7492",
  val joinUrl: String = "https://player.denzarena.local/join/DENZ-7492",
  val roomCapacity: Int = 8,
  val sessionStatus: SessionStatus = SessionStatus.IDLE,
  val simulationEnabled: Boolean = true,
  val simulationRunning: Boolean = false,
  val tikTokStatus: TikTokConnectionStatus = TikTokConnectionStatus.NOT_CONNECTED,
  val rtmpStatus: String = "NOT CONFIGURED (Terpisah dari jalur komentar/gift)",
  val activeRegion: WorldRegion = WorldRegion.MYSTIC_FOREST,
  val cameraMode: CameraMode = CameraMode.THIRD_PERSON,
  val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
  val arenaWeapon: ArenaWeaponType = ArenaWeaponType.PISTOL,
  val stance: Stance = Stance.STAND,
  val selectedCharacter: ArenaCharacterPreset = ArenaCharacterPreset.SOLDIER,
  val characterCelebrationTrigger: Int = 0,
  val audioVolume: Float = 0.65f,
  val audioMuted: Boolean = false,
  val hostPlayer: PlayerEntity =
    PlayerEntity(
      id = "host_deni",
      name = "@Deni_Ginanjar",
      isHost = true,
      isDummy = false,
      isVerifiedTikTok = false,
      hp = 120,
      maxHp = 120,
      energy = 100,
      maxEnergy = 100,
      xp = 840,
      level = 10,
      x = 0f,
      z = 8f,
      achievementScore = 1420,
    ),
  val participantPlayer: PlayerEntity =
    PlayerEntity(
      id = "guest_player_1",
      name = "Petualang_01",
      isHost = false,
      isDummy = false,
      isVerifiedTikTok = false,
      hp = 100,
      maxHp = 100,
      energy = 100,
      maxEnergy = 100,
      xp = 210,
      level = 3,
      x = -3.5f,
      z = 10f,
      appearance =
        CharacterAppearance(
          gender = CharacterGender.FEMALE,
          hairStyle = "Valkyrie Wave",
          armorStyle = "Crimson Ranger",
          weaponType = "Arcane Spear",
          accentHex = "#9D4EDD",
        ),
      achievementScore = 310,
    ),
  val participantJoined: Boolean = false,
  val dummyPlayers: List<PlayerEntity> = emptyList(),
  val inventory: List<InventoryItem> =
    listOf(
      InventoryItem("pot_hp", "Elixir Hutan", "Consumable", 3),
      InventoryItem("relic_leaf", "Relik Mystic", "Material", 2),
      InventoryItem("sword_neon", "Neon Blade Lv.1", "Weapon", 1),
    ),
  val quests: List<QuestProgress> =
    listOf(
      QuestProgress("q_explore", "Jelajah Reruntuhan", "Temukan Reruntuhan Mystic Forest", 0, 1, 120),
      QuestProgress("q_slime", "Penjaga Hutan", "Kalahkan 2 Forest Guardian", 0, 2, 180),
      QuestProgress("q_chest", "Pemburu Harta", "Buka 1 Peti Rahasia", 0, 1, 150),
    ),
  val giftRules: List<GiftRuleConfig> =
    listOf(
      GiftRuleConfig("g_energy", GiftEventType.ENERGY_BOOST, 10, 8),
      GiftRuleConfig("g_chest", GiftEventType.TREASURE_CHEST, 30, 15),
      GiftRuleConfig("g_dragon", GiftEventType.DRAGON_EVENT, 100, 30),
      GiftRuleConfig("g_portal", GiftEventType.MYSTERY_PORTAL, 75, 25),
      GiftRuleConfig("g_rescue", GiftEventType.COMMUNITY_RESCUE, 50, 20),
      GiftRuleConfig("g_boss", GiftEventType.WORLD_BOSS, 150, 45),
    ),
  val activeEvents: List<ActiveArenaEvent> = emptyList(),
  val activityFeed: List<LiveActivityItem> = emptyList(),
  val matchHistory: List<MatchHistoryEntry> = emptyList(),
  val arenaSummary: ArenaWorldSummary = ArenaWorldSummary(),
  val simVerifications: List<SimVerificationItem> = defaultSimChecks(),
  val statusBannerMessage: String? = null,
) {
  val allPlayers: List<PlayerEntity>
    get() = buildList {
      add(hostPlayer)
      if (participantJoined) add(participantPlayer)
      addAll(dummyPlayers)
    }

  val onlineCount: Int
    get() = allPlayers.count { it.connectionState == PlayerConnectionState.ONLINE }

  val lobbyPlayers: List<PlayerEntity>
    get() = allPlayers

  val readyPlayerCount: Int
    get() = lobbyPlayers.count { it.isReady && it.connectionState == PlayerConnectionState.ONLINE }

  val allLobbyPlayersReady: Boolean
    get() = lobbyPlayers.isNotEmpty() &&
      lobbyPlayers.all { it.isReady && it.connectionState == PlayerConnectionState.ONLINE }
}

fun defaultSimChecks(): List<SimVerificationItem> =
  listOf(
    SimVerificationItem("SIM-01", "Start & Stop Simulation"),
    SimVerificationItem("SIM-02", "5-10 Dummy Players Bergabung"),
    SimVerificationItem("SIM-03", "Pergerakan Pemain Sinkron"),
    SimVerificationItem("SIM-04", "Switch Kamera TP / FP"),
    SimVerificationItem("SIM-05", "Joystick Virtual Android"),
    SimVerificationItem("SIM-06", "Input Keyboard & Mouse"),
    SimVerificationItem("SIM-07", "Validasi HP & Damage Server"),
    SimVerificationItem("SIM-08", "XP, Level, Inventory & Misi"),
    SimVerificationItem("SIM-09", "Simulated Comments Tampil"),
    SimVerificationItem("SIM-10", "Simulated Gifts Memicu Event"),
    SimVerificationItem("SIM-11", "Monster & World Boss"),
    SimVerificationItem("SIM-12", "Disconnect & Reconnect"),
    SimVerificationItem("SIM-13", "Tolak Payload Invalid & Duplikat"),
    SimVerificationItem("SIM-14", "Zero External Request di Simulation"),
  )
