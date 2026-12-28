package com.example.ui.studio

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardDoubleArrowDown
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.ArenaWeaponType
import com.example.domain.model.CameraMode
import com.example.domain.model.GraphicsQuality
import com.example.domain.model.SessionStatus
import com.example.domain.model.Stance
import com.example.domain.model.StudioUiState
import com.example.ui.StudioViewModel
import com.example.ui.components.Arena3DWebView
import com.example.ui.components.ArenaWebController
import com.example.ui.components.DenzGlassCard
import com.example.ui.components.VirtualJoystick
import com.example.ui.theme.DenzCrimson
import com.example.ui.theme.DenzDeepSpace
import com.example.ui.theme.DenzEmerald
import com.example.ui.theme.DenzGlassBorder
import com.example.ui.theme.DenzGold
import com.example.ui.theme.DenzNeonCyan
import com.example.ui.theme.DenzTextPrimary
import com.example.ui.theme.DenzTextSecondary
import kotlinx.coroutines.delay

private const val NOVA_COOLDOWN_SEC = 5f
private const val GRENADE_COOLDOWN_SEC = 3.2f

private tailrec fun Context.findHostActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
  }

@Composable
fun BattleArenaScreen(
  state: StudioUiState,
  viewModel: StudioViewModel,
  onExitArena: () -> Unit,
  isParticipantMode: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val controller = remember { ArenaWebController() }
  val activePlayer = if (isParticipantMode) state.participantPlayer else state.hostPlayer
  val context = LocalContext.current

  var showSettingsDialog by remember { mutableStateOf(false) }
  var showBackpackDialog by remember { mutableStateOf(false) }
  var showEndMatchDialog by remember { mutableStateOf(false) }
  var autoFireEnabled by remember { mutableStateOf(false) }
  var camZoomPreset by remember { mutableIntStateOf(1) }
  var novaCooldownSec by remember { mutableFloatStateOf(0f) }
  var grenadeCooldownSec by remember { mutableFloatStateOf(0f) }

  val zoomBadges = listOf("1x", "2x", "3x")
  val zoomDists = listOf(4.6f, 6.6f, 9.2f)

  val elixirQty = remember(state.inventory) {
    state.inventory.firstOrNull { it.id == "pot_hp" }?.quantity ?: 0
  }
  val teammateNeedsRevive = remember(state.allPlayers, activePlayer.id, activePlayer.hp, activePlayer.maxHp) {
    val selfLow = activePlayer.maxHp > 0 && (activePlayer.hp.toFloat() / activePlayer.maxHp) < 0.30f
    val allyLow = state.allPlayers.any { p ->
      p.id != activePlayer.id && p.maxHp > 0 && (p.hp.toFloat() / p.maxHp) < 0.35f
    }
    selfLow || allyLow
  }

  LaunchedEffect(novaCooldownSec > 0f) {
    while (novaCooldownSec > 0f) {
      delay(100L)
      novaCooldownSec = (novaCooldownSec - 0.1f).coerceAtLeast(0f)
    }
  }

  LaunchedEffect(grenadeCooldownSec > 0f) {
    while (grenadeCooldownSec > 0f) {
      delay(100L)
      grenadeCooldownSec = (grenadeCooldownSec - 0.1f).coerceAtLeast(0f)
    }
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize().background(DenzDeepSpace)) {
    val isLandscape = maxWidth > maxHeight

    if (!isLandscape) {
      Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        DenzGlassCard(
          borderColor = DenzNeonCyan,
          modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              shape = CircleShape,
              color = DenzNeonCyan.copy(alpha = 0.16f),
              border = BorderStroke(1.5.dp, DenzNeonCyan),
              modifier = Modifier.size(68.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.ScreenRotation,
                  contentDescription = "Putar HP ke posisi horizontal",
                  tint = DenzNeonCyan,
                  modifier = Modifier.size(34.dp),
                )
              }
            }

            Text(
              text = "Putar HP ke posisi horizontal untuk bermain",
              style = MaterialTheme.typography.headlineMedium,
              color = DenzTextPrimary,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "DENZ BATTLE ARENA (Mystic Forest 3D) dirancang khusus untuk mode landscape 16:9 agar area pandang luas dan kontrol joystick + skill optimal.",
              style = MaterialTheme.typography.bodyMedium,
              color = DenzTextSecondary,
              textAlign = TextAlign.Center,
            )

            Button(
              onClick = {
                context.findHostActivity()?.requestedOrientation =
                  ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
              },
              colors = ButtonDefaults.buttonColors(containerColor = DenzNeonCyan, contentColor = DenzDeepSpace),
              modifier = Modifier.fillMaxWidth().testTag("btn_force_landscape"),
            ) {
              Icon(Icons.Filled.ScreenRotation, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Aktifkan Mode Landscape (16:9)")
            }

            OutlinedButton(
              onClick = onExitArena,
              border = BorderStroke(1.dp, DenzGlassBorder),
              modifier = Modifier.fillMaxWidth().testTag("btn_exit_portrait_arena"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = DenzTextSecondary, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Kembali ke Dashboard", color = DenzTextSecondary)
            }
          }
        }
      }
    } else {
      Box(
        modifier =
          Modifier.fillMaxSize().onPreviewKeyEvent { keyEvent ->
            if (keyEvent.type == KeyEventType.KeyDown) {
              when (keyEvent.key) {
                Key.C -> {
                  viewModel.toggleStance(Stance.CROUCH)
                  true
                }
                Key.X, Key.CtrlLeft, Key.CtrlRight, Key.Z -> {
                  viewModel.toggleStance(Stance.PRONE)
                  true
                }
                else -> false
              }
            } else {
              false
            }
          },
      ) {
        // Full-screen Three.js arena canvas (camera/touch area remains unobstructed)
        Arena3DWebView(
          state = state,
          controller = controller,
          onBridgeEvent = { type, payload -> viewModel.onArenaBridgeEvent(type, payload) },
          modifier = Modifier.fillMaxSize(),
        )

        Box(
          modifier =
            Modifier.fillMaxSize()
              .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
        ) {
          // --- TOP TACTICAL BAR: Radar+HP (Left) | Compass (Center) | Camera/Zoom/Settings/Pause/End (Right) ---
          Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            // Top-left: Compact Radar mini-map + slim vitals pill
            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.Top,
            ) {
              TacticalRadarMiniMap(
                activePlayer = activePlayer,
                allPlayers = state.allPlayers,
                arenaSummary = state.arenaSummary,
              )

              Surface(
                shape = RoundedCornerShape(9.dp),
                color = Color.Black.copy(alpha = 0.44f),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier.width(106.dp),
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                  verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "Lv ${activePlayer.level}",
                      color = DenzGold,
                      fontSize = 9.sp,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                    )
                    Text(
                      text = if (state.simulationRunning) "SIM·${state.onlineCount}" else "${state.onlineCount} ON",
                      color = DenzEmerald,
                      fontSize = 8.sp,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                    )
                  }

                  val hpRatio = if (activePlayer.maxHp > 0) (activePlayer.hp.toFloat() / activePlayer.maxHp).coerceIn(0f, 1f) else 0f
                  LinearProgressIndicator(
                    progress = { hpRatio },
                    color = if (hpRatio < 0.3f) DenzCrimson else DenzEmerald,
                    trackColor = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                  )

                  val xpRatio = ((activePlayer.xp % 150) / 150f).coerceIn(0.05f, 1f)
                  LinearProgressIndicator(
                    progress = { xpRatio },
                    color = DenzGold,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(3.dp)),
                  )
                }
              }
            }

            // Top-center: Clean single-readout Compass tape synchronized with Three.js yaw
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(3.dp),
              modifier = Modifier.padding(horizontal = 4.dp),
            ) {
              TacticalCompassStrip(
                yawRadians = activePlayer.yaw,
                modifier = Modifier.widthIn(min = 148.dp, max = 186.dp),
              )
              if (state.sessionStatus == SessionStatus.PAUSED) {
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = Color.Black.copy(alpha = 0.65f),
                  border = BorderStroke(1.dp, DenzGold),
                ) {
                  Text(
                    text = "SESI DIJEDA",
                    color = DenzGold,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                  )
                }
              } else if (state.arenaSummary.playerSabotaged) {
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = DenzCrimson.copy(alpha = 0.68f),
                ) {
                  Text(
                    text = "SABOTASE AKTIF",
                    color = Color.White,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                  )
                }
              } else if (state.arenaSummary.tacticalGateActive) {
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = DenzGold.copy(alpha = 0.88f),
                  border = BorderStroke(1.dp, Color.White.copy(alpha = 0.8f)),
                ) {
                  Text(
                    text = "GERBANG ${state.arenaSummary.tacticalGateId}: ${state.arenaSummary.tacticalGateTimeLeft}s",
                    color = Color.Black,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              } else if (state.arenaSummary.tacticalStageId > 0) {
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = Color.Black.copy(alpha = 0.55f),
                  border = BorderStroke(0.8.dp, DenzNeonCyan.copy(alpha = 0.5f)),
                ) {
                  Text(
                    text = "STAGE ${state.arenaSummary.tacticalStageId} (${state.arenaSummary.tacticalStageTimeLeft}s)",
                    color = DenzNeonCyan,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                  )
                }
              }
            }

            // Top-right: Unclipped horizontal camera/zoom/settings icons + match control buttons
            Row(
              horizontalArrangement = Arrangement.spacedBy(0.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TacticalHudIconButton(
                iconRes = R.drawable.ic_hud_camera,
                contentDescription = "Ganti Kamera TPP atau FPP",
                onClick = { viewModel.toggleCameraMode() },
                visualSize = 36.dp,
                badgeText = if (state.cameraMode == CameraMode.THIRD_PERSON) "TPP" else "FPP",
                badgeColor = DenzNeonCyan,
                modifier = Modifier.testTag("arena_camera_switch"),
              )
              TacticalHudIconButton(
                iconRes = R.drawable.ic_hud_zoom,
                contentDescription = "Zoom Kamera ADS",
                onClick = {
                  camZoomPreset = (camZoomPreset + 1) % zoomDists.size
                  controller.setCameraDistance(zoomDists[camZoomPreset])
                },
                visualSize = 36.dp,
                badgeText = zoomBadges[camZoomPreset],
                badgeColor = DenzGold,
                modifier = Modifier.testTag("arena_camera_zoom"),
              )
              TacticalHudIconButton(
                iconRes = R.drawable.ic_hud_settings,
                contentDescription = "Pengaturan Arena dan GFX",
                onClick = { showSettingsDialog = true },
                visualSize = 36.dp,
                modifier = Modifier.testTag("arena_settings_button"),
              )
              TacticalHudControlButton(
                assetRes = R.drawable.btn_control_pause,
                contentDescription = if (state.sessionStatus == SessionStatus.PAUSED) "Lanjutkan Sesi" else "Jeda Sesi",
                onClick = { viewModel.pauseSession() },
                highlighted = state.sessionStatus == SessionStatus.PAUSED,
                modifier = Modifier.testTag("arena_pause_button"),
              )
              TacticalHudControlButton(
                assetRes = R.drawable.btn_control_end,
                contentDescription = "Keluar atau Akhiri Sesi",
                onClick = { showEndMatchDialog = true },
                modifier = Modifier.testTag("arena_exit_to_studio"),
              )
            }
          }

          // --- LEFT TACTICAL STANCE & ACTION PAD (Sits cleanly between Radar and Joystick) ---
          Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
          ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              TacticalActionPillButton(
                icon = Icons.Filled.KeyboardDoubleArrowDown,
                label = "TIARAP",
                subLabel = "X",
                contentDescription = "Merunduk atau Tiarap",
                active = state.stance == Stance.PRONE,
                accentColor = DenzEmerald,
                onClick = { viewModel.toggleStance(Stance.PRONE) },
                modifier = Modifier.testTag("btn_arena_prone"),
              )
              TacticalActionPillButton(
                icon = Icons.Filled.MyLocation,
                label = "JONGKOK",
                subLabel = "C",
                contentDescription = "Jongkok Bidik",
                active = state.stance == Stance.CROUCH,
                accentColor = DenzNeonCyan,
                onClick = { viewModel.toggleStance(Stance.CROUCH) },
                modifier = Modifier.testTag("btn_arena_crouch"),
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              val hasFirearm = state.arenaWeapon != ArenaWeaponType.UNARMED
              val ammoTag =
                if (!hasFirearm) "--"
                else if (state.arenaSummary.isReloading) "ISI..."
                else "${state.arenaSummary.ammoCurrent}/${state.arenaSummary.ammoReserve}"
              TacticalActionPillButton(
                icon = Icons.Filled.Refresh,
                label = "RELOAD",
                subLabel = ammoTag,
                contentDescription = "Reload Senjata",
                active = state.arenaSummary.isReloading,
                enabled = hasFirearm && !state.arenaSummary.isReloading,
                accentColor = DenzGold,
                onClick = { controller.triggerReload() },
                modifier = Modifier.testTag("btn_arena_reload"),
              )
              TacticalActionPillButton(
                icon = Icons.Filled.SportsMartialArts,
                label = "MELEE",
                contentDescription = "Serangan Jarak Dekat",
                accentColor = Color(0xFFFF7A90),
                onClick = { controller.triggerMelee() },
                modifier = Modifier.testTag("btn_arena_melee"),
              )
            }
          }

          // --- BOTTOM-LEFT: Multi-touch Virtual Joystick (lifted cleanly above compact bottom-left statusPill) ---
          VirtualJoystick(
            onMove = { x, y ->
              controller.setJoystick(x, y)
              viewModel.handleJoystickInput(x, y)
            },
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 22.dp),
          )

          // --- BOTTOM-CENTER: Compact Horizontal Weapon Slot Bar (clear of Joystick & Fire/Jump cluster) ---
          TacticalWeaponSlots(
            activeWeapon = state.arenaWeapon,
            vertical = false,
            onSelectWeapon = { weapon ->
              viewModel.setArenaWeapon(weapon)
              if (weapon.wireId == "none") controller.hideWeapon()
              else controller.setWeapon(weapon.wireId)
            },
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
          )

          // --- RIGHT-LOWER UTILITY ROW: Revive, Interact, Backpack, Medkit (TopEnd badge) aligned above Jump ---
          Row(
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 162.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TacticalHudIconButton(
              iconRes = R.drawable.ic_hud_revive,
              contentDescription = "Revive Rekan",
              onClick = {
                viewModel.reviveActivePlayer()
                controller.triggerRevive()
              },
              visualSize = 44.dp,
              backingColor = Color.Black.copy(alpha = 0.35f),
              highlighted = teammateNeedsRevive,
              borderColor = if (teammateNeedsRevive) DenzEmerald else Color.White.copy(alpha = 0.25f),
              modifier = Modifier.testTag("btn_arena_revive"),
            )
            TacticalHudIconButton(
              iconRes = R.drawable.ic_hud_interact,
              contentDescription = "Interaksi atau Ambil Item",
              onClick = { controller.triggerInteract() },
              visualSize = 44.dp,
              backingColor = Color.Black.copy(alpha = 0.35f),
              modifier = Modifier.testTag("btn_arena_interact"),
            )
            TacticalHudIconButton(
              iconRes = R.drawable.ic_hud_backpack,
              contentDescription = "Tas Inventory",
              onClick = { showBackpackDialog = true },
              visualSize = 44.dp,
              backingColor = Color.Black.copy(alpha = 0.35f),
              modifier = Modifier.testTag("btn_arena_backpack"),
            )
            TacticalHudIconButton(
              iconRes = R.drawable.ic_hud_medkit,
              contentDescription = "Gunakan Medkit Elixir",
              onClick = { viewModel.useElixir() },
              visualSize = 44.dp,
              backingColor = Color.Black.copy(alpha = 0.35f),
              badgeText = "$elixirQty",
              badgeColor = if (elixirQty > 0) DenzEmerald else DenzCrimson,
              badgeAlignment = Alignment.TopEnd,
              enabled = elixirQty > 0,
              modifier = Modifier.testTag("btn_use_elixir"),
            )
          }

          // --- BOTTOM-RIGHT COMBAT CLUSTER (Anchored to bottomEnd with 16dp safe margin) ---
          // Fire (80dp) corner | Jump (52dp) above Fire | Defend (52dp) left of Fire | Nova (52dp) left of Defend | AUTO above Nova
          Box(
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 16.dp),
          ) {
            // AUTO toggle positioned cleanly above Nova (clear of Defend & Utility row)
            Box(
              modifier =
                Modifier.align(Alignment.BottomEnd)
                  .padding(end = 152.dp, bottom = 62.dp)
                  .minimumInteractiveComponentSize()
                  .height(48.dp)
                  .testTag("btn_arena_autofire_toggle")
                  .clickable { autoFireEnabled = !autoFireEnabled },
              contentAlignment = Alignment.Center,
            ) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (autoFireEnabled) DenzCrimson.copy(alpha = 0.72f) else Color.Black.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, if (autoFireEnabled) DenzGold else Color.White.copy(alpha = 0.30f)),
              ) {
                Text(
                  text = if (autoFireEnabled) "AUTO ON" else "AUTO",
                  color = if (autoFireEnabled) Color.White else Color.White.copy(alpha = 0.85f),
                  fontSize = 8.5.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                )
              }
            }

            // Nova skill (52dp) to the left of Defend with 10dp gap
            TacticalNovaButton(
              cooldownRemainingSec = novaCooldownSec,
              totalCooldownSec = NOVA_COOLDOWN_SEC,
              onTrigger = {
                controller.triggerSkill()
                novaCooldownSec = NOVA_COOLDOWN_SEC
              },
              modifier =
                Modifier.align(Alignment.BottomEnd)
                  .padding(end = 152.dp)
                  .testTag("btn_arena_skill"),
            )

            // Defend shield (52dp) to the left of Fire with 10dp gap
            TacticalHudIconButton(
              iconRes = R.drawable.ic_hud_defend,
              contentDescription = "Bertahan dengan Perisai",
              onClick = { controller.triggerDefend() },
              visualSize = 52.dp,
              iconScale = 1.48f,
              backingColor = Color.Black.copy(alpha = 0.35f),
              borderColor = DenzNeonCyan.copy(alpha = 0.55f),
              modifier =
                Modifier.align(Alignment.BottomEnd)
                  .padding(end = 90.dp)
                  .testTag("btn_arena_defend"),
            )

            // Grenade throw (48dp) neatly between AUTO and Jump
            TacticalGrenadeButton(
              cooldownRemainingSec = grenadeCooldownSec,
              totalCooldownSec = GRENADE_COOLDOWN_SEC,
              onTrigger = {
                controller.triggerGrenade()
                grenadeCooldownSec = GRENADE_COOLDOWN_SEC
              },
              modifier =
                Modifier.align(Alignment.BottomEnd)
                  .padding(end = 74.dp, bottom = 88.dp)
                  .testTag("btn_arena_grenade"),
            )

            // Jump (52dp) above-right of Fire with 8dp gap
            TacticalHudIconButton(
              iconRes = R.drawable.ic_hud_jump,
              contentDescription = "Lompat",
              onClick = {
                viewModel.setStance(Stance.STAND)
                controller.triggerJump()
              },
              visualSize = 52.dp,
              backingColor = Color.Black.copy(alpha = 0.35f),
              modifier =
                Modifier.align(Alignment.BottomEnd)
                  .padding(bottom = 88.dp)
                  .testTag("btn_arena_jump"),
            )

            // Primary Fire button (80dp) anchored right in the bottom-right corner
            TacticalFireButton(
              activeWeapon = state.arenaWeapon,
              autoFireEnabled = autoFireEnabled,
              onFire = { controller.triggerAttack() },
              modifier = Modifier.align(Alignment.BottomEnd),
            )
          }
        }
      }
    }
  }

  if (showSettingsDialog) {
    ArenaSettingsDialog(
      state = state,
      isParticipantMode = isParticipantMode,
      onDismiss = { showSettingsDialog = false },
      onCycleGraphics = {
        val next =
          when (state.graphicsQuality) {
            GraphicsQuality.LOW -> GraphicsQuality.MEDIUM
            GraphicsQuality.MEDIUM -> GraphicsQuality.HIGH
            GraphicsQuality.HIGH -> GraphicsQuality.LOW
          }
        viewModel.setGraphicsQuality(next)
      },
      onTriggerEmote = { controller.triggerEmote() },
      onSetVolume = { viewModel.setAudioVolume(it) },
      onToggleMute = { muted ->
        if (muted != state.audioMuted) viewModel.toggleMute()
      },
      onReconnect = { viewModel.simulateDisconnectReconnect(activePlayer.id) },
    )
  }

  if (showBackpackDialog) {
    ArenaBackpackDialog(
      inventory = state.inventory,
      onUseElixir = { viewModel.useElixir() },
      onDismiss = { showBackpackDialog = false },
    )
  }

  if (showEndMatchDialog) {
    ArenaEndMatchDialog(
      onBackToStudio = onExitArena,
      onEndSession = {
        viewModel.endSession()
        onExitArena()
      },
      onDismiss = { showEndMatchDialog = false },
    )
  }
}
