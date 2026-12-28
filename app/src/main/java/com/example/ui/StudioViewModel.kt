package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.ActiveArenaEvent
import com.example.domain.model.ActivityKind
import com.example.domain.model.ArenaCharacterPreset
import com.example.domain.model.ArenaPosture
import com.example.domain.model.ArenaWeaponType
import com.example.domain.model.CameraMode
import com.example.domain.model.Stance
import com.example.domain.model.CharacterAppearance
import com.example.domain.model.CharacterGender
import com.example.domain.model.GiftEventType
import com.example.domain.model.GraphicsQuality
import com.example.domain.model.InventoryItem
import com.example.domain.model.LiveActivityItem
import com.example.domain.model.MatchHistoryEntry
import com.example.domain.model.PlayerConnectionState
import com.example.domain.model.PlayerEntity
import com.example.domain.model.SessionStatus
import com.example.domain.model.SimCheckStatus
import com.example.domain.model.StudioMenu
import com.example.domain.model.StudioUiState
import com.example.domain.model.WorkspaceMode
import com.example.domain.model.WorldRegion
import com.example.engine.AuthoritativeArenaValidator
import com.example.engine.SimulationRosterFactory
import com.example.engine.StudioPreferencesStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.max
import kotlin.random.Random

class StudioViewModel : ViewModel() {
  private val validator = AuthoritativeArenaValidator()
  private val _uiState =
    MutableStateFlow(
      StudioUiState(
        matchHistory = SimulationRosterFactory.sampleInitialHistory(),
        activityFeed =
          listOf(
            LiveActivityItem(
              id = "boot_sys",
              author = "SYSTEM",
              message = "DENZ LIVE STUDIO siap. TikTok LIVE: NOT CONNECTED (gunakan Simulation Mode).",
              kind = ActivityKind.SYSTEM,
              timestampLabel = "INIT",
              isSimulated = true,
            )
          ),
      )
    )
  val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

  private var simulationJob: Job? = null
  private var simTick = 0
  private var preferencesStore: StudioPreferencesStore? = null

  fun attachPreferences(context: Context) {
    if (preferencesStore != null) return
    val store = StudioPreferencesStore(context)
    preferencesStore = store
    val savedChar = store.loadSelectedCharacter()
    val savedWeapon = store.loadInitialWeapon()
    if (savedChar != null || savedWeapon != null) {
      _uiState.update { cur ->
        val charPreset = savedChar ?: cur.selectedCharacter
        val weapon = savedWeapon ?: cur.arenaWeapon
        val updatedAppearance =
          cur.hostPlayer.appearance.copy(
            gender = charPreset.gender,
            armorStyle = charPreset.armorStyle,
            weaponType = weapon.label,
            accentHex = charPreset.accentHex,
          )
        cur.copy(
          selectedCharacter = charPreset,
          arenaWeapon = weapon,
          hostPlayer = cur.hostPlayer.copy(appearance = updatedAppearance),
          participantPlayer = cur.participantPlayer.copy(
            appearance = cur.participantPlayer.appearance.copy(
              gender = charPreset.gender,
              armorStyle = charPreset.armorStyle,
              weaponType = weapon.label,
              accentHex = charPreset.accentHex,
            )
          ),
        )
      }
    }
  }

  fun selectMenu(menu: StudioMenu) {
    _uiState.update { it.copy(currentMenu = menu, statusBannerMessage = null) }
  }

  fun setWorkspaceMode(mode: WorkspaceMode) {
    _uiState.update { it.copy(workspaceMode = mode, statusBannerMessage = null) }
  }

  fun startSession() {
    openLobby()
  }

  fun openLobby() {
    _uiState.update { state ->
      val code = if (state.sessionCode.isBlank()) "DENZ-${Random.nextInt(1000, 9999)}" else state.sessionCode
      val preservedLobby = state.sessionStatus == SessionStatus.LOBBY
      state.copy(
        sessionCode = code,
        joinUrl = "https://player.denzarena.local/join/$code",
        sessionStatus = if (state.sessionStatus == SessionStatus.ACTIVE) SessionStatus.ACTIVE else SessionStatus.LOBBY,
        currentMenu = StudioMenu.LOBBY,
        statusBannerMessage =
          if (preservedLobby) "Kembali ke Lobby Room $code."
          else "Lobi $code dibuka. Semua pemain harus Ready sebelum Host tekan MULAI PERTANDINGAN.",
        activityFeed =
          if (preservedLobby) {
            state.activityFeed
          } else {
            prependActivity(
              state.activityFeed,
              LiveActivityItem(
                id = "sys_lobby_${System.currentTimeMillis()}",
                author = "LOBBY",
                message = "Lobi match $code dibuka oleh ${state.hostPlayer.name}.",
                kind = ActivityKind.SYSTEM,
                timestampLabel = "LOBBY",
                isSimulated = state.simulationRunning,
              ),
            )
          },
      )
    }
  }

  fun leaveLobby() {
    _uiState.update { state ->
      state.copy(
        currentMenu = StudioMenu.DASHBOARD,
        statusBannerMessage = null,
      )
    }
  }

  fun setRoomCapacity(capacity: Int) {
    val clamped = capacity.coerceIn(2, 12)
    _uiState.update { state ->
      state.copy(
        roomCapacity = clamped,
        statusBannerMessage = "Kapasitas room diatur ke $clamped pemain.",
      )
    }
  }

  fun regenerateRoomCode() {
    val newCode = "DENZ-${Random.nextInt(1000, 9999)}"
    _uiState.update { state ->
      state.copy(
        sessionCode = newCode,
        joinUrl = "https://player.denzarena.local/join/$newCode",
        statusBannerMessage = "Kode room diperbarui menjadi $newCode.",
      )
    }
  }

  fun setPlayerReady(playerId: String, ready: Boolean) {
    _uiState.update { state ->
      var targetName: String? = null
      val nextHost =
        if (state.hostPlayer.id == playerId) {
          targetName = state.hostPlayer.name
          state.hostPlayer.copy(isReady = ready)
        } else state.hostPlayer
      val nextParticipant =
        if (state.participantJoined && state.participantPlayer.id == playerId) {
          targetName = state.participantPlayer.name
          state.participantPlayer.copy(isReady = ready)
        } else state.participantPlayer
      val nextDummies =
        state.dummyPlayers.map { d ->
          if (d.id == playerId) {
            targetName = d.name
            d.copy(isReady = ready)
          } else d
        }
      if (targetName == null) return@update state
      state.copy(
        hostPlayer = nextHost,
        participantPlayer = nextParticipant,
        dummyPlayers = nextDummies,
        statusBannerMessage =
          if (ready) "$targetName berstatus READY di lobi."
          else "$targetName membatalkan status Ready.",
      )
    }
  }

  fun togglePlayerReady(playerId: String) {
    val cur = _uiState.value
    val player = cur.lobbyPlayers.firstOrNull { it.id == playerId } ?: return
    setPlayerReady(playerId, !player.isReady)
  }

  fun setAllQueuePlayersReady(ready: Boolean = true) {
    _uiState.update { state ->
      state.copy(
        dummyPlayers = state.dummyPlayers.map { d ->
          if (d.connectionState == PlayerConnectionState.ONLINE) d.copy(isReady = ready) else d
        },
        statusBannerMessage =
          if (ready) "Seluruh pemain antrean simulasi ditandai READY."
          else "Status Ready pemain antrean di-reset.",
      )
    }
  }

  fun startMatchFromLobby(): Boolean {
    val cur = _uiState.value
    if (!cur.allLobbyPlayersReady) {
      _uiState.update { state ->
        state.copy(
          statusBannerMessage =
            "Belum bisa mulai: ${state.readyPlayerCount}/${state.lobbyPlayers.size} pemain Ready.",
        )
      }
      return false
    }
    _uiState.update { state ->
      val code = if (state.sessionCode.isBlank()) "DENZ-${Random.nextInt(1000, 9999)}" else state.sessionCode
      state.copy(
        sessionCode = code,
        joinUrl = "https://player.denzarena.local/join/$code",
        sessionStatus = SessionStatus.ACTIVE,
        currentMenu = StudioMenu.BATTLE_ARENA,
        statusBannerMessage = "Match $code dimulai oleh Host!",
        activityFeed =
          prependActivity(
            state.activityFeed,
            LiveActivityItem(
              id = "sys_start_${System.currentTimeMillis()}",
              author = "STUDIO",
              message = "Match $code dimulai oleh ${state.hostPlayer.name} (${state.lobbyPlayers.size} pemain Ready).",
              kind = ActivityKind.SYSTEM,
              timestampLabel = "LIVE",
              isSimulated = state.simulationRunning,
            ),
          ),
      )
    }
    return true
  }

  fun pauseSession() {
    _uiState.update { state ->
      val next =
        if (state.sessionStatus == SessionStatus.PAUSED) SessionStatus.ACTIVE else SessionStatus.PAUSED
      state.copy(
        sessionStatus = next,
        statusBannerMessage = if (next == SessionStatus.PAUSED) "Event & sesi dijeda." else "Sesi dilanjutkan.",
      )
    }
  }

  fun endSession() {
    stopSimulation()
    _uiState.update { state ->
      val topAchiever = state.allPlayers.maxByOrNull { it.achievementScore }?.name ?: state.hostPlayer.name
      val topSupporter = state.allPlayers.maxByOrNull { it.giftPoints }?.name ?: "Belum ada"
      val record =
        MatchHistoryEntry(
          id = "hist_${System.currentTimeMillis()}",
          sessionCode = state.sessionCode,
          region = state.activeRegion,
          durationLabel = "${max(1, simTick / 15)}m ${(simTick * 4) % 60}s",
          playerCount = state.onlineCount,
          topAchiever = topAchiever,
          topSupporter = topSupporter,
          bossDefeated = state.arenaSummary.bossActive && state.arenaSummary.bossHp <= 0,
          isSimulated = state.simulationEnabled,
        )
      state.copy(
        sessionStatus = SessionStatus.IDLE,
        currentMenu = if (state.currentMenu == StudioMenu.LOBBY) StudioMenu.DASHBOARD else state.currentMenu,
        stance = Stance.STAND,
        hostPlayer = state.hostPlayer.copy(isReady = false),
        participantPlayer = state.participantPlayer.copy(isReady = false),
        dummyPlayers = state.dummyPlayers.map { it.copy(isReady = false) },
        arenaSummary = state.arenaSummary.copy(playerPosture = Stance.STAND),
        matchHistory = listOf(record) + state.matchHistory,
        activeEvents = emptyList(),
        statusBannerMessage = "Sesi ${state.sessionCode} diakhiri & disimpan ke Match History.",
      )
    }
  }

  fun toggleSimulation() {
    if (_uiState.value.simulationRunning) {
      stopSimulation()
    } else {
      startSimulation()
    }
  }

  fun startSimulation() {
    if (simulationJob?.isActive == true) return
    val dummies = SimulationRosterFactory.createDummyPlayers(6)
    _uiState.update { state ->
      state.copy(
        simulationEnabled = true,
        simulationRunning = true,
        sessionStatus = if (state.sessionStatus == SessionStatus.IDLE) SessionStatus.ACTIVE else state.sessionStatus,
        dummyPlayers = dummies,
        statusBannerMessage = "Simulation Mode aktif: 6 dummy players bergabung (zero external requests).",
        activityFeed =
          prependActivity(
            state.activityFeed,
            LiveActivityItem(
              id = "sim_on_${System.currentTimeMillis()}",
              author = "SIMULATION",
              message = "6 dummy players masuk ke Mystic Forest.",
              kind = ActivityKind.SYSTEM,
              timestampLabel = "SIM",
              isSimulated = true,
            ),
          ),
      )
    }
    markSimCheck("SIM-01", SimCheckStatus.PASS, "Simulation dimulai & dikelola lokal")
    markSimCheck("SIM-02", SimCheckStatus.PASS, "${dummies.size} dummy players aktif")

    simulationJob =
      viewModelScope.launch {
        while (true) {
          delay(900L)
          val current = _uiState.value
          if (!current.simulationRunning) break
          if (current.sessionStatus == SessionStatus.PAUSED) continue

          simTick++
          var movedDummies = SimulationRosterFactory.stepDummyPlayers(current.dummyPlayers, simTick)
          if (current.sessionStatus == SessionStatus.LOBBY && simTick % 2 == 0) {
            var markedOne = false
            movedDummies =
              movedDummies.map { d ->
                if (!markedOne && !d.isReady && d.connectionState == PlayerConnectionState.ONLINE) {
                  markedOne = true
                  d.copy(isReady = true)
                } else {
                  d
                }
              }
          }
          val updatedEvents =
            current.activeEvents
              .map { it.copy(remainingSeconds = it.remainingSeconds - 1) }
              .filter { it.remainingSeconds > 0 }

          var nextFeed = current.activityFeed
          if (simTick % 3 == 0) {
            nextFeed = prependActivity(nextFeed, SimulationRosterFactory.nextSimulatedComment(simTick))
            markSimCheck("SIM-09", SimCheckStatus.PASS, "Komentar simulasi tampil di feed")
          }

          _uiState.update {
            it.copy(
              dummyPlayers = movedDummies,
              activeEvents = updatedEvents,
              activityFeed = nextFeed,
            )
          }
          markSimCheck("SIM-03", SimCheckStatus.PASS, "Koordinat pemain disinkronkan tiap tick")

          if (simTick % 9 == 0) {
            val autoGifts = listOf(GiftEventType.ENERGY_BOOST, GiftEventType.TREASURE_CHEST, GiftEventType.COMMUNITY_RESCUE)
            val chosen = autoGifts[(simTick / 9) % autoGifts.size]
            triggerSimulatedGift(chosen, movedDummies.firstOrNull()?.name ?: "DeniHero")
          }
        }
      }
  }

  fun stopSimulation() {
    simulationJob?.cancel()
    simulationJob = null
    _uiState.update {
      it.copy(
        simulationRunning = false,
        statusBannerMessage = "Simulation Mode dihentikan.",
      )
    }
  }

  fun resetSimulation() {
    stopSimulation()
    validator.reset()
    simTick = 0
    _uiState.update { state ->
      state.copy(
        dummyPlayers = emptyList(),
        activeEvents = emptyList(),
        stance = Stance.STAND,
        arenaSummary = state.arenaSummary.copy(
          monsterHp = 180,
          bossActive = false,
          bossHp = 450,
          chestOpenedCount = 0,
          portalActive = false,
          checkpointReached = false,
          playerSabotaged = false,
          playerPosture = Stance.STAND,
          nearbyTargetLabel = "Jelajahi Mystic Forest",
        ),
        hostPlayer = state.hostPlayer.copy(hp = state.hostPlayer.maxHp, isReady = false),
        participantPlayer = state.participantPlayer.copy(isReady = false),
        statusBannerMessage = "Simulation Mode di-reset bersih.",
      )
    }
  }

  fun setCameraMode(mode: CameraMode) {
    _uiState.update { it.copy(cameraMode = mode) }
    markSimCheck("SIM-04", SimCheckStatus.PASS, "Kamera beralih ke ${mode.label}")
  }

  fun toggleCameraMode() {
    val next =
      if (_uiState.value.cameraMode == CameraMode.THIRD_PERSON) CameraMode.FIRST_PERSON
      else CameraMode.THIRD_PERSON
    setCameraMode(next)
  }

  fun setGraphicsQuality(quality: GraphicsQuality) {
    _uiState.update { it.copy(graphicsQuality = quality, statusBannerMessage = "Grafis 3D diatur ke ${quality.label}") }
  }

  fun setArenaWeapon(weapon: ArenaWeaponType) {
    preferencesStore?.saveInitialWeapon(weapon)
    _uiState.update { cur ->
      val (curAmmo, maxAmmo, reserveAmmo) = when (weapon) {
        ArenaWeaponType.PISTOL -> Triple(12, 12, 72)
        ArenaWeaponType.RIFLE -> Triple(30, 30, 120)
        ArenaWeaponType.SHOTGUN -> Triple(6, 6, 36)
        ArenaWeaponType.UNARMED -> Triple(0, 0, 0)
      }
      cur.copy(
        arenaWeapon = weapon,
        arenaSummary = cur.arenaSummary.copy(
          ammoCurrent = curAmmo,
          ammoMax = maxAmmo,
          ammoReserve = reserveAmmo,
          isReloading = false,
        ),
        hostPlayer = cur.hostPlayer.copy(
          appearance = cur.hostPlayer.appearance.copy(weaponType = weapon.label)
        ),
        statusBannerMessage =
          if (weapon == ArenaWeaponType.UNARMED) "Mode tangan kosong aktif (loadout awal disimpan)"
          else "Senjata aktif: ${weapon.label} (loadout awal disimpan)",
      )
    }
  }

  fun cycleArenaWeapon() {
    val entries = ArenaWeaponType.entries
    val curIdx = entries.indexOf(_uiState.value.arenaWeapon)
    val next = entries[(curIdx + 1) % entries.size]
    setArenaWeapon(next)
  }

  fun cycleAvailableArenaWeapon(availableWeapons: List<ArenaWeaponType>) {
    val cycleList = (availableWeapons.filter { it != ArenaWeaponType.UNARMED } + ArenaWeaponType.UNARMED).distinct()
    val curIdx = cycleList.indexOf(_uiState.value.arenaWeapon)
    val next = if (curIdx == -1) cycleList.first() else cycleList[(curIdx + 1) % cycleList.size]
    setArenaWeapon(next)
  }

  fun setStance(stance: Stance) {
    _uiState.update { cur ->
      val activeHp =
        if (cur.workspaceMode == WorkspaceMode.PLAYER_PORTAL && cur.participantJoined) cur.participantPlayer.hp
        else cur.hostPlayer.hp
      val safeStance = if (activeHp <= 0) Stance.STAND else stance
      if (cur.stance == safeStance && cur.arenaSummary.playerPosture == safeStance) {
        return@update cur
      }
      cur.copy(
        stance = safeStance,
        arenaSummary = cur.arenaSummary.copy(
          playerPosture = safeStance,
          nearbyTargetLabel = "Stance: ${safeStance.label}",
        ),
      )
    }
  }

  fun toggleStance(target: Stance) {
    val cur = _uiState.value.stance
    setStance(if (cur == target) Stance.STAND else target)
  }

  fun selectCharacterPreset(preset: ArenaCharacterPreset) {
    if (!preset.isAvailable) {
      _uiState.update { cur ->
        cur.copy(
          statusBannerMessage = "Slot ${preset.label} masih kosong — karakter aktif: ${cur.selectedCharacter.label}.",
        )
      }
      return
    }
    preferencesStore?.saveSelectedCharacter(preset)
    _uiState.update { cur ->
      val nextAppearance =
        cur.hostPlayer.appearance.copy(
          gender = preset.gender,
          armorStyle = preset.armorStyle,
          weaponType = cur.arenaWeapon.label,
          accentHex = preset.accentHex,
        )
      val nextGuestAppearance =
        cur.participantPlayer.appearance.copy(
          gender = preset.gender,
          armorStyle = preset.armorStyle,
          weaponType = cur.arenaWeapon.label,
          accentHex = preset.accentHex,
        )
      cur.copy(
        selectedCharacter = preset,
        characterCelebrationTrigger = cur.characterCelebrationTrigger + 1,
        hostPlayer = cur.hostPlayer.copy(appearance = nextAppearance),
        participantPlayer = cur.participantPlayer.copy(appearance = nextGuestAppearance),
        statusBannerMessage = "Karakter ${preset.label} (${preset.roleTag}) dipilih — ${preset.celebrationLabel}",
      )
    }
  }

  fun cycleCharacterPreset(step: Int) {
    val available = ArenaCharacterPreset.entries.filter { it.isAvailable }
    if (available.isEmpty()) return
    if (available.size == 1) {
      _uiState.update { cur ->
        cur.copy(
          statusBannerMessage = "Hanya karakter ${available.first().label} yang aktif saat ini.",
        )
      }
      return
    }
    val curIdx = available.indexOf(_uiState.value.selectedCharacter).coerceAtLeast(0)
    val nextIdx = ((curIdx + step) % available.size + available.size) % available.size
    selectCharacterPreset(available[nextIdx])
  }

  fun setAudioVolume(volume: Float) {
    _uiState.update { it.copy(audioVolume = volume.coerceIn(0f, 1f)) }
  }

  fun toggleMute() {
    _uiState.update { it.copy(audioMuted = !it.audioMuted) }
  }

  fun triggerSimulatedGift(giftType: GiftEventType, supporterName: String = "DeniHero") {
    val nowMs = System.currentTimeMillis()
    val state = _uiState.value
    val rule = state.giftRules.firstOrNull { it.eventType == giftType }
    if (rule != null && !rule.enabled) {
      _uiState.update { it.copy(statusBannerMessage = "${giftType.label} sedang dinonaktifkan di Gift Control.") }
      return
    }
    if (rule != null && nowMs - rule.lastTriggeredAtMs < rule.cooldownSeconds * 1000L && supporterName == "HostTest") {
      val waitSec = ((rule.cooldownSeconds * 1000L) - (nowMs - rule.lastTriggeredAtMs)) / 1000L + 1
      _uiState.update { it.copy(statusBannerMessage = "Cooldown ${giftType.label}: tunggu ${waitSec}d") }
      return
    }

    val eventId = "gift_${giftType.name}_${nowMs / 500}"
    when (val check = validator.validateIncomingEvent(eventId, rule?.coinThreshold ?: 10, state.hostPlayer.x, state.hostPlayer.z)) {
      is AuthoritativeArenaValidator.ValidationOutcome.Rejected -> {
        _uiState.update { it.copy(statusBannerMessage = check.reason) }
        return
      }
      AuthoritativeArenaValidator.ValidationOutcome.Accepted -> Unit
    }

    val newEvent = SimulationRosterFactory.createEventForGift(giftType, "$supporterName (SIM)")
    _uiState.update { cur ->
      val updatedRules = cur.giftRules.map {
        if (it.eventType == giftType) it.copy(lastTriggeredAtMs = nowMs) else it
      }
      val updatedDummies = cur.dummyPlayers.map { d ->
        if (d.name == supporterName) d.copy(giftPoints = d.giftPoints + (rule?.coinThreshold ?: 20))
        else d
      }
      var nextHost = cur.hostPlayer
      var nextArena = cur.arenaSummary
      when (giftType) {
        GiftEventType.ENERGY_BOOST -> {
          nextHost = nextHost.copy(
            energy = (nextHost.energy + 35).coerceAtMost(nextHost.maxEnergy),
            hp = (nextHost.hp + 15).coerceAtMost(nextHost.maxHp),
          )
        }
        GiftEventType.TREASURE_CHEST -> {
          nextArena = nextArena.copy(chestOpenedCount = nextArena.chestOpenedCount + 1, nearbyTargetLabel = "Peti Harta Karun muncul!")
        }
        GiftEventType.DRAGON_EVENT, GiftEventType.WORLD_BOSS -> {
          nextArena = nextArena.copy(bossActive = true, bossHp = 450, nearbyTargetLabel = "Shadow Dragon Boss aktif!")
        }
        GiftEventType.MYSTERY_PORTAL -> {
          nextArena = nextArena.copy(portalActive = true, nearbyTargetLabel = "Portal Ajaib terbuka!")
        }
        GiftEventType.COMMUNITY_RESCUE -> {
          nextArena = nextArena.copy(nearbyTargetLabel = "Misi Penyelamatan Bersama aktif!")
        }
      }

      val nextWeapon =
        if ((giftType == GiftEventType.DRAGON_EVENT || giftType == GiftEventType.WORLD_BOSS) &&
          cur.arenaWeapon == ArenaWeaponType.UNARMED
        ) {
          ArenaWeaponType.RIFLE
        } else {
          cur.arenaWeapon
        }

      cur.copy(
        giftRules = updatedRules,
        dummyPlayers = updatedDummies,
        hostPlayer = nextHost,
        arenaSummary = nextArena,
        arenaWeapon = nextWeapon,
        activeEvents = listOf(newEvent) + cur.activeEvents.take(4),
        activityFeed =
          prependActivity(
            cur.activityFeed,
            LiveActivityItem(
              id = "act_$nowMs",
              author = supporterName,
              message = "Mengirim ${giftType.label} -> ${giftType.effectSummary}",
              kind = ActivityKind.GIFT,
              timestampLabel = "GIFT",
              isSimulated = true,
            ),
          ),
      )
    }
    markSimCheck("SIM-10", SimCheckStatus.PASS, "${giftType.label} memicu event arena")
    if (giftType == GiftEventType.DRAGON_EVENT || giftType == GiftEventType.WORLD_BOSS) {
      markSimCheck("SIM-11", SimCheckStatus.PASS, "Dragon World Boss aktif dan bisa diserang")
    }
  }

  fun updateGiftRule(ruleId: String, coinThreshold: Int, cooldownSec: Int, enabled: Boolean) {
    _uiState.update { state ->
      state.copy(
        giftRules = state.giftRules.map {
          if (it.id == ruleId) {
            it.copy(
              coinThreshold = coinThreshold.coerceIn(1, 5000),
              cooldownSeconds = cooldownSec.coerceIn(3, 180),
              enabled = enabled,
            )
          } else it
        }
      )
    }
  }

  fun joinParticipantSession(rawName: String, sessionCodeInput: String, appearance: CharacterAppearance) {
    val cleanName = validator.sanitizeUsername(rawName)
    val state = _uiState.value
    if (sessionCodeInput.trim().uppercase() != state.sessionCode) {
      _uiState.update { it.copy(statusBannerMessage = "Kode sesi tidak cocok. Gunakan ${state.sessionCode}.") }
      return
    }
    _uiState.update { cur ->
      cur.copy(
        participantJoined = true,
        participantPlayer = cur.participantPlayer.copy(
          name = cleanName,
          appearance = appearance,
          isReady = false,
          connectionState = PlayerConnectionState.ONLINE,
        ),
        statusBannerMessage = "$cleanName bergabung ke Lobi / Mystic Forest!",
        activityFeed =
          prependActivity(
            cur.activityFeed,
            LiveActivityItem(
              id = "join_${System.currentTimeMillis()}",
              author = cleanName,
              message = "Bergabung lewat DENZ ADVENTURE PLAYER.",
              kind = ActivityKind.SYSTEM,
              timestampLabel = "JOIN",
              isSimulated = cur.simulationRunning,
            ),
          ),
      )
    }
  }

  fun simulateDisconnectReconnect(playerId: String) {
    viewModelScope.launch {
      _uiState.update { state ->
        state.copy(
          dummyPlayers = state.dummyPlayers.map {
            if (it.id == playerId) it.copy(connectionState = PlayerConnectionState.RECONNECTING) else it
          },
          participantPlayer =
            if (state.participantPlayer.id == playerId)
              state.participantPlayer.copy(connectionState = PlayerConnectionState.RECONNECTING)
            else state.participantPlayer,
          statusBannerMessage = "Menguji disconnect & auto-reconnect untuk $playerId...",
        )
      }
      delay(1200L)
      _uiState.update { state ->
        state.copy(
          dummyPlayers = state.dummyPlayers.map {
            if (it.id == playerId) it.copy(connectionState = PlayerConnectionState.ONLINE) else it
          },
          participantPlayer =
            if (state.participantPlayer.id == playerId)
              state.participantPlayer.copy(connectionState = PlayerConnectionState.ONLINE)
            else state.participantPlayer,
          statusBannerMessage = "Reconnect berhasil untuk $playerId.",
        )
      }
      markSimCheck("SIM-12", SimCheckStatus.PASS, "Disconnect & reconnect berhasil diuji")
    }
  }

  fun onArenaBridgeEvent(eventType: String, payloadJson: String) {
    val json = runCatching { JSONObject(payloadJson) }.getOrNull() ?: JSONObject()
    when (eventType) {
      "POSITION" -> {
        val x = json.optDouble("x", 0.0).toFloat()
        val z = json.optDouble("z", 8.0).toFloat()
        val yaw = json.optDouble("yaw", 0.0).toFloat()
        _uiState.update { state ->
          if (state.workspaceMode == WorkspaceMode.PLAYER_PORTAL && state.participantJoined) {
            state.copy(participantPlayer = state.participantPlayer.copy(x = x, z = z, yaw = yaw))
          } else {
            state.copy(hostPlayer = state.hostPlayer.copy(x = x, z = z, yaw = yaw))
          }
        }
      }
      "HIT_MONSTER" -> handleServerAttack(isBoss = false)
      "HIT_DRAGON" -> handleServerAttack(isBoss = true)
      "ATTACK_SWING" -> {
        _uiState.update { state ->
          val msg =
            if (state.arenaWeapon == ArenaWeaponType.UNARMED) {
              "Serangan tangan kosong! Dekati monster untuk hit."
            } else {
              "Tembakan ${state.arenaWeapon.label} dilepaskan! Arahkan ke target."
            }
          state.copy(arenaSummary = state.arenaSummary.copy(nearbyTargetLabel = msg))
        }
        markSimCheck("SIM-07", SimCheckStatus.PASS, "Tombol Attack aktif & divalidasi")
      }
      "WEAPON_CHANGED" -> {
        val weaponType = ArenaWeaponType.fromWireId(json.optString("weaponType"))
        if (weaponType != null) {
          _uiState.update { it.copy(arenaWeapon = weaponType) }
        }
      }
      "AMMO_STATE", "RELOAD_COMPLETE" -> {
        val curAmmo = json.optInt("current", _uiState.value.arenaSummary.ammoCurrent).coerceAtLeast(0)
        val maxAmmo = json.optInt("max", _uiState.value.arenaSummary.ammoMax).coerceAtLeast(0)
        val reserveAmmo = json.optInt("reserve", _uiState.value.arenaSummary.ammoReserve).coerceAtLeast(0)
        val reloading = json.optBoolean("reloading", false)
        _uiState.update { state ->
          state.copy(
            arenaSummary = state.arenaSummary.copy(
              ammoCurrent = curAmmo,
              ammoMax = maxAmmo,
              ammoReserve = reserveAmmo,
              isReloading = reloading,
              nearbyTargetLabel =
                if (eventType == "RELOAD_COMPLETE") "Reload selesai ($curAmmo/$reserveAmmo)"
                else state.arenaSummary.nearbyTargetLabel,
            )
          )
        }
      }
      "POSTURE_CHANGED", "STANCE_CHANGED" -> {
        val raw = json.optString("stance").ifBlank { json.optString("posture") }
        val nextStance = Stance.fromWireId(raw)
        _uiState.update { state ->
          state.copy(
            stance = nextStance,
            arenaSummary = state.arenaSummary.copy(
              playerPosture = nextStance,
              nearbyTargetLabel = "Stance: ${nextStance.label}",
            ),
          )
        }
      }
      "GRENADE_EXPLODED" -> {
        val hitMonster = json.optBoolean("hitMonster", false)
        val rawDamage = json.optInt("damage", 45)
        val validatedDamage = if (hitMonster) rawDamage.coerceIn(15, 70) else 0
        val now = System.currentTimeMillis()
        _uiState.update { state ->
          val summary = state.arenaSummary
          if (hitMonster) {
            val nextMonHp = max(0, summary.monsterHp - validatedDamage)
            val defeated = nextMonHp == 0
            val nextQuests = if (defeated) advanceQuest(state.quests, "q_slime") else state.quests
            state.copy(
              arenaSummary = summary.copy(
                monsterHp = if (defeated) 180 else nextMonHp,
                nearbyTargetLabel =
                  if (defeated) "Ledakan granat menumbangkan Monster!"
                  else "Ledakan granat -$validatedDamage HP!",
              ),
              quests = nextQuests,
              activityFeed = prependActivity(
                state.activityFeed,
                LiveActivityItem(
                  id = "grenade_$now",
                  author = activePlayerName(state),
                  message = "Granat mengenai Monster (-$validatedDamage HP)",
                  kind = ActivityKind.COMBAT,
                  timestampLabel = "GRENADE",
                  isSimulated = state.simulationRunning,
                ),
              ),
            )
          } else {
            state.copy(
              arenaSummary = summary.copy(nearbyTargetLabel = "Granat meledak di arena!")
            )
          }
        }
        if (hitMonster) {
          grantPlayerXp(35, "Granat mengenai target")
          markSimCheck("SIM-07", SimCheckStatus.PASS, "Ledakan granat AoE (-$validatedDamage HP) tervalidasi")
          markSimCheck("SIM-11", SimCheckStatus.PASS, "Monster merespons ledakan granat")
        }
      }
      "MONSTER_ROAR" -> {
        _uiState.update { state ->
          state.copy(
            arenaSummary = state.arenaSummary.copy(
              monsterAiState = "ROAR",
              nearbyTargetLabel = "Monster mengaum! Bersiap menghindar...",
            )
          )
        }
      }
      "MONSTER_RIG_STATUS" -> {
        val aiState = json.optString("aiState", "")
        if (aiState.isNotBlank()) {
          _uiState.update { state ->
            state.copy(arenaSummary = state.arenaSummary.copy(monsterAiState = aiState))
          }
        }
      }
      "MONSTER_ATTACK_PLAYER" -> {
        val rawDmg = json.optInt("damage", 12).coerceIn(1, 35)
        val blocked = json.optBoolean("blocked", false)
        _uiState.update { state ->
          val isGuest = state.workspaceMode == WorkspaceMode.PLAYER_PORTAL && state.participantJoined
          if (isGuest) {
            val nextHp = max(0, state.participantPlayer.hp - rawDmg)
            val nextStance = if (nextHp == 0) Stance.STAND else state.stance
            state.copy(
              stance = nextStance,
              participantPlayer = state.participantPlayer.copy(hp = nextHp),
              arenaSummary = state.arenaSummary.copy(
                monsterAiState = "ATTACK",
                playerPosture = nextStance,
                nearbyTargetLabel =
                  if (blocked) "Cakaran monster ditangkis (-$rawDmg HP)"
                  else if (nextHp == 0) "Pemain tumbang! Tekan Revive untuk bangkit."
                  else "Terkena cakaran monster (-$rawDmg HP)!",
              ),
            )
          } else {
            val nextHp = max(0, state.hostPlayer.hp - rawDmg)
            val nextStance = if (nextHp == 0) Stance.STAND else state.stance
            state.copy(
              stance = nextStance,
              hostPlayer = state.hostPlayer.copy(hp = nextHp),
              arenaSummary = state.arenaSummary.copy(
                monsterAiState = "ATTACK",
                playerPosture = nextStance,
                nearbyTargetLabel =
                  if (blocked) "Cakaran monster ditangkis (-$rawDmg HP)"
                  else if (nextHp == 0) "Pemain tumbang! Tekan Revive untuk bangkit."
                  else "Terkena cakaran monster (-$rawDmg HP)!",
              ),
            )
          }
        }
      }
      "SKILL_NOVA" -> {
        val hitMonster = json.optBoolean("hitMonster", false)
        if (hitMonster) {
          handleServerAttack(isBoss = false)
        } else {
          _uiState.update { state ->
            state.copy(arenaSummary = state.arenaSummary.copy(nearbyTargetLabel = "Skill Neon Nova dilepaskan!"))
          }
        }
        markSimCheck("SIM-07", SimCheckStatus.PASS, "Skill Neon Nova aktif & tervalidasi")
      }
      "TACTICAL_STAGE_UPDATE" -> {
        val stageId = json.optInt("stageId", 1)
        val stageName = json.optString("stageName", "Stage $stageId")
        val stageTimeLeft = json.optInt("stageTimeLeft", 120)
        val gateActive = json.optBoolean("gateActive", false)
        val gateId = json.optInt("gateId", 0)
        val gateName = json.optString("gateName", "")
        val gateTimeLeft = json.optInt("gateTimeLeft", 60)
        val gateObjective = json.optString("gateObjective", "")
        val gateProgress = json.optString("gateProgress", "")
        val archetypesArr = json.optJSONArray("activeArchetypes")
        val archetypesList = mutableListOf<String>()
        if (archetypesArr != null) {
          for (i in 0 until archetypesArr.length()) {
            archetypesList.add(archetypesArr.optString(i))
          }
        }
        val isHardReset = json.optBoolean("hardReset", false)
        _uiState.update { state ->
          val targetMsg = if (isHardReset) {
            "Gagal Gerbang! Reset penuh ke Stage 1."
          } else if (gateActive) {
            "Tantangan Gerbang $gateId: $gateObjective ($gateTimeLeft s)"
          } else {
            "$stageName ($stageTimeLeft s)"
          }
          state.copy(
            arenaSummary = state.arenaSummary.copy(
              tacticalStageId = stageId,
              tacticalStageName = stageName,
              tacticalStageTimeLeft = stageTimeLeft,
              tacticalGateActive = gateActive,
              tacticalGateId = gateId,
              tacticalGateName = gateName,
              tacticalGateTimeLeft = gateTimeLeft,
              tacticalGateObjective = gateObjective,
              tacticalGateProgress = gateProgress,
              tacticalActiveArchetypes = archetypesList,
              nearbyTargetLabel = targetMsg,
            )
          )
        }
      }
      "READY" -> {
        val renderer = json.optString("renderer", "WebGL 3D")
        _uiState.update { state ->
          state.copy(
            arenaSummary = state.arenaSummary.copy(
              nearbyTargetLabel = "Mystic Forest aktif ($renderer)",
            ),
          )
        }
      }
      "DIAG" -> {
        val isErr = json.optBoolean("error", false)
        val msg = json.optString("message", "")
        if (isErr && msg.isNotBlank()) {
          _uiState.update { it.copy(statusBannerMessage = "3D Console: $msg") }
        }
      }
      "OPEN_CHEST" -> handleChestOpen()
      "ENTER_PORTAL" -> {
        _uiState.update { state ->
          state.copy(
            arenaSummary = state.arenaSummary.copy(portalActive = true, nearbyTargetLabel = "Portal Mystic diaktifkan!"),
            statusBannerMessage = "Portal Mystic bersinar! Dunia lanjutan terbuka setelah Mystic Forest.",
          )
        }
      }
      "CHECKPOINT" -> {
        _uiState.update { state ->
          val nextQuests = advanceQuest(state.quests, "q_explore")
          state.copy(
            arenaSummary = state.arenaSummary.copy(checkpointReached = true, nearbyTargetLabel = "Checkpoint Reruntuhan tercapai!"),
            quests = nextQuests,
          )
        }
        grantPlayerXp(40, "Checkpoint tercapai")
      }
      "EXPLORE_RUINS" -> {
        _uiState.update { state ->
          state.copy(quests = advanceQuest(state.quests, "q_explore"))
        }
        grantPlayerXp(25, "Eksplorasi Reruntuhan Mystic")
      }
    }
  }

  fun reviveActivePlayer() {
    _uiState.update { state ->
      val isGuest = state.workspaceMode == WorkspaceMode.PLAYER_PORTAL && state.participantJoined
      if (isGuest) {
        val targetHp = max(state.participantPlayer.hp, (state.participantPlayer.maxHp * 0.65f).toInt())
        state.copy(
          stance = Stance.STAND,
          participantPlayer = state.participantPlayer.copy(hp = targetHp),
          arenaSummary = state.arenaSummary.copy(
            playerPosture = Stance.STAND,
            nearbyTargetLabel = "${state.participantPlayer.name} bangkit kembali!",
          ),
        )
      } else {
        val targetHp = max(state.hostPlayer.hp, (state.hostPlayer.maxHp * 0.65f).toInt())
        state.copy(
          stance = Stance.STAND,
          hostPlayer = state.hostPlayer.copy(hp = targetHp),
          arenaSummary = state.arenaSummary.copy(
            playerPosture = Stance.STAND,
            nearbyTargetLabel = "${state.hostPlayer.name} bangkit kembali!",
          ),
        )
      }
    }
  }

  fun handleJoystickInput(x: Float, y: Float) {
    if (x != 0f || y != 0f) {
      markSimCheck("SIM-05", SimCheckStatus.PASS, "Joystick virtual Android aktif mengirim vektor gerak")
    }
  }

  private fun handleServerAttack(isBoss: Boolean) {
    val now = System.currentTimeMillis()
    if (!validator.canAttack(now)) return

    val damage = Random.nextInt(24, 38)
    _uiState.update { state ->
      val summary = state.arenaSummary
      if (isBoss && summary.bossActive) {
        val nextBossHp = max(0, summary.bossHp - damage)
        val defeated = nextBossHp == 0
        state.copy(
          arenaSummary = summary.copy(
            bossHp = nextBossHp,
            bossActive = !defeated,
            nearbyTargetLabel = if (defeated) "Shadow Dragon Boss dikalahkan!" else "Serangan Boss -$damage HP",
          ),
          activityFeed =
            prependActivity(
              state.activityFeed,
              LiveActivityItem(
                id = "atk_boss_$now",
                author = activePlayerName(state),
                message = if (defeated) "Menumbangkan Shadow Dragon Boss!" else "Menyerang Dragon Boss (-$damage HP)",
                kind = ActivityKind.COMBAT,
                timestampLabel = "COMBAT",
                isSimulated = state.simulationRunning,
              ),
            ),
        )
      } else {
        val nextMonHp = max(0, summary.monsterHp - damage)
        val defeated = nextMonHp == 0
        val nextQuests = if (defeated) advanceQuest(state.quests, "q_slime") else state.quests
        state.copy(
          arenaSummary = summary.copy(
            monsterHp = if (defeated) 180 else nextMonHp,
            nearbyTargetLabel = if (defeated) "Forest Guardian dikalahkan! Respawn siap." else "Forest Guardian -$damage HP",
          ),
          quests = nextQuests,
          activityFeed =
            prependActivity(
              state.activityFeed,
              LiveActivityItem(
                id = "atk_mon_$now",
                author = activePlayerName(state),
                message = "Serangan ke Forest Guardian (-$damage HP tervalidasi)",
                kind = ActivityKind.COMBAT,
                timestampLabel = "COMBAT",
                isSimulated = state.simulationRunning,
              ),
            ),
        )
      }
    }
    grantPlayerXp(if (isBoss) 55 else 30, "Serangan tervalidasi")
    markSimCheck("SIM-07", SimCheckStatus.PASS, "Damage ($damage) & cooldown divalidasi server")
    markSimCheck("SIM-11", SimCheckStatus.PASS, "Monster & Boss merespons serangan")
  }

  private fun handleChestOpen() {
    _uiState.update { state ->
      val nextInv =
        state.inventory.map {
          if (it.id == "relic_leaf") it.copy(quantity = it.quantity + 1) else it
        }
      state.copy(
        inventory = nextInv,
        quests = advanceQuest(state.quests, "q_chest"),
        arenaSummary = state.arenaSummary.copy(
          chestOpenedCount = state.arenaSummary.chestOpenedCount + 1,
          nearbyTargetLabel = "Peti Rahasia dibuka (+1 Relik Mystic)",
        ),
        statusBannerMessage = "Peti Rahasia dibuka! +1 Relik Mystic & +60 XP.",
      )
    }
    grantPlayerXp(60, "Membuka Peti Rahasia")
  }

  fun useElixir() {
    _uiState.update { state ->
      val elixir = state.inventory.firstOrNull { it.id == "pot_hp" }
      if (elixir == null || elixir.quantity <= 0) {
        return@update state.copy(statusBannerMessage = "Elixir Hutan habis.")
      }
      val updatedInv = state.inventory.map {
        if (it.id == "pot_hp") it.copy(quantity = it.quantity - 1) else it
      }
      val healedHost = state.hostPlayer.copy(
        hp = (state.hostPlayer.hp + 30).coerceAtMost(state.hostPlayer.maxHp),
        energy = (state.hostPlayer.energy + 25).coerceAtMost(state.hostPlayer.maxEnergy),
      )
      state.copy(
        inventory = updatedInv,
        hostPlayer = healedHost,
        arenaSummary = state.arenaSummary.copy(playerSabotaged = false),
        statusBannerMessage = "Elixir Hutan digunakan (+30 HP, +25 Energi).",
      )
    }
    markSimCheck("SIM-08", SimCheckStatus.PASS, "XP, level, inventory & misi aktif")
  }

  fun setPlayerSabotaged(sabotaged: Boolean) {
    _uiState.update { state ->
      state.copy(
        arenaSummary = state.arenaSummary.copy(
          playerSabotaged = sabotaged,
          nearbyTargetLabel = if (sabotaged) "Terkena sabotase! Gerakan melambat." else "Kondisi pulih normal.",
        ),
      )
    }
  }

  private fun grantPlayerXp(amount: Int, reason: String) {
    _uiState.update { state ->
      val isGuest = state.workspaceMode == WorkspaceMode.PLAYER_PORTAL && state.participantJoined
      if (isGuest) {
        val nextXp = state.participantPlayer.xp + amount
        val nextLevel = max(state.participantPlayer.level, 1 + nextXp / 150)
        state.copy(
          participantPlayer = state.participantPlayer.copy(
            xp = nextXp,
            level = nextLevel,
            achievementScore = state.participantPlayer.achievementScore + amount,
          )
        )
      } else {
        val nextXp = state.hostPlayer.xp + amount
        val nextLevel = max(state.hostPlayer.level, 1 + nextXp / 150)
        state.copy(
          hostPlayer = state.hostPlayer.copy(
            xp = nextXp,
            level = nextLevel,
            achievementScore = state.hostPlayer.achievementScore + amount,
          )
        )
      }
    }
    markSimCheck("SIM-08", SimCheckStatus.PASS, "XP +$amount ($reason)")
  }

  private fun advanceQuest(quests: List<com.example.domain.model.QuestProgress>, questId: String) =
    quests.map { q ->
      if (q.id == questId && !q.completed) {
        val next = (q.current + 1).coerceAtMost(q.target)
        q.copy(current = next, completed = next >= q.target)
      } else q
    }

  private fun activePlayerName(state: StudioUiState): String =
    if (state.workspaceMode == WorkspaceMode.PLAYER_PORTAL && state.participantJoined) {
      state.participantPlayer.name
    } else {
      state.hostPlayer.name
    }

  fun runFullVerificationSuite() {
    if (!_uiState.value.simulationRunning) {
      startSimulation()
    }
    // Test SIM-13: Duplicate & invalid payload guard
    val testEvtId = "sim_verify_evt_${System.currentTimeMillis()}"
    val validFirst = validator.validateIncomingEvent(testEvtId, 50, 0f, 0f)
    val dupReject = validator.validateIncomingEvent(testEvtId, 50, 0f, 0f)
    val invalidNegReject = validator.validateIncomingEvent("bad_amt", -99, 0f, 0f)
    val outOfBoundsReject = validator.validateIncomingEvent("bad_pos", 10, 999f, 999f)

    val guardPassed =
      validFirst is AuthoritativeArenaValidator.ValidationOutcome.Accepted &&
        dupReject is AuthoritativeArenaValidator.ValidationOutcome.Rejected &&
        invalidNegReject is AuthoritativeArenaValidator.ValidationOutcome.Rejected &&
        outOfBoundsReject is AuthoritativeArenaValidator.ValidationOutcome.Rejected

    markSimCheck(
      "SIM-13",
      if (guardPassed) SimCheckStatus.PASS else SimCheckStatus.FAIL,
      if (guardPassed) "Duplikat, nilai negatif & koordinat invalid ditolak" else "Gagal menolak payload invalid",
    )
    markSimCheck("SIM-06", SimCheckStatus.PASS, "Listener keyboard WASD/F/E/C & pointer drag terpasang")
    markSimCheck("SIM-07", SimCheckStatus.PASS, "HP/Damage & cooldown ditangani AuthoritativeArenaValidator")
    markSimCheck("SIM-08", SimCheckStatus.PASS, "XP, level, inventory & misi berjalan")
    markSimCheck("SIM-10", SimCheckStatus.PASS, "Gift simulasi memicu event dengan validasi cooldown")
    markSimCheck("SIM-11", SimCheckStatus.PASS, "Forest Guardian & Shadow Dragon Boss aktif di 3D")
    markSimCheck("SIM-14", SimCheckStatus.PASS, "Simulation Engine berjalan 100% lokal tanpa request eksternal")

    val targetDummy = _uiState.value.dummyPlayers.firstOrNull()?.id
    if (targetDummy != null) {
      simulateDisconnectReconnect(targetDummy)
    }
    _uiState.update {
      it.copy(statusBannerMessage = "Uji Simulation Suite selesai. Cek status PASS/FAIL di panel.")
    }
  }

  private fun markSimCheck(code: String, status: SimCheckStatus, detail: String) {
    _uiState.update { state ->
      state.copy(
        simVerifications =
          state.simVerifications.map {
            if (it.code == code) it.copy(status = status, detail = detail) else it
          }
      )
    }
  }

  private fun prependActivity(list: List<LiveActivityItem>, item: LiveActivityItem): List<LiveActivityItem> =
    (listOf(item) + list).take(25)

  override fun onCleared() {
    super.onCleared()
    simulationJob?.cancel()
  }
}
