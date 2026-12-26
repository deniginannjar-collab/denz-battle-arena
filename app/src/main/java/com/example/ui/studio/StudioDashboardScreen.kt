package com.example.ui.studio

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.ActivityKind
import com.example.domain.model.ArenaWeaponType
import com.example.domain.model.CameraMode
import com.example.domain.model.GraphicsQuality
import com.example.domain.model.RendererEngine
import com.example.domain.model.SessionStatus
import com.example.domain.model.StudioMenu
import com.example.domain.model.StudioUiState
import com.example.domain.model.WorldRegion
import com.example.ui.StudioViewModel
import com.example.ui.components.Arena3DWebView
import com.example.ui.components.ArenaWebController
import com.example.ui.components.DenzGlassCard
import com.example.ui.components.DenzQrPreviewBox
import com.example.ui.components.DenzStatusChip
import com.example.ui.components.GlbInspectorDialog
import com.example.ui.components.VirtualJoystick
import com.example.ui.theme.DenzCrimson
import com.example.ui.theme.DenzDeepSpace
import com.example.ui.theme.DenzElectricPurple
import com.example.ui.theme.DenzEmerald
import com.example.ui.theme.DenzGlassBorder
import com.example.ui.theme.DenzGold
import com.example.ui.theme.DenzNavyElevated
import com.example.ui.theme.DenzNeonCyan
import com.example.ui.theme.DenzTextMuted
import com.example.ui.theme.DenzTextPrimary
import com.example.ui.theme.DenzTextSecondary

@Composable
fun StudioDashboardScreen(
  state: StudioUiState,
  viewModel: StudioViewModel,
  onOpenArena: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val clipboard = LocalClipboardManager.current
  var showGlbInspector by remember { mutableStateOf(false) }

  if (showGlbInspector) {
    GlbInspectorDialog(onDismiss = { showGlbInspector = false })
  }

  LazyColumn(
    modifier = modifier.fillMaxSize().padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Hero Studio Banner + Session Controls
    item {
      DenzGlassCard(borderColor = DenzNeonCyan) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "PUSAT KENDALI STUDIO",
              style = MaterialTheme.typography.labelSmall,
              color = DenzNeonCyan,
            )
            Text(
              text = "DENZ BATTLE ARENA — LIVE CONTROL",
              style = MaterialTheme.typography.headlineMedium,
              color = DenzTextPrimary,
            )
            Text(
              text = "Bersama Menjelajah, Bersama Menang!",
              style = MaterialTheme.typography.bodyMedium,
              color = DenzGold,
            )
          }
          DenzStatusChip(
            text = state.sessionStatus.label,
            color =
              when (state.sessionStatus) {
                SessionStatus.ACTIVE -> DenzEmerald
                SessionStatus.PAUSED -> DenzGold
                SessionStatus.IDLE -> DenzTextSecondary
              },
          )
        }

        Spacer(Modifier.height(12.dp))

        // KPI Metric Strip
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          MetricTile("Pemain Online", "${state.onlineCount} Aktif", DenzNeonCyan, Modifier.weight(1f))
          MetricTile("TikTok LIVE", state.tikTokStatus.label, DenzCrimson, Modifier.weight(1f))
          MetricTile("Dunia Aktif", "Mystic Forest", DenzEmerald, Modifier.weight(1f))
        }

        Spacer(Modifier.height(12.dp))

        // Primary Studio Buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = { viewModel.startSession() },
            colors = ButtonDefaults.buttonColors(containerColor = DenzNeonCyan, contentColor = DenzDeepSpace),
            modifier = Modifier.weight(1f).testTag("btn_start_session"),
          ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Start", maxLines = 1)
          }
          OutlinedButton(
            onClick = { viewModel.pauseSession() },
            border = BorderStroke(1.dp, DenzGold),
            modifier = Modifier.weight(1f).testTag("btn_pause_event"),
          ) {
            Icon(Icons.Filled.Pause, contentDescription = null, tint = DenzGold, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (state.sessionStatus == SessionStatus.PAUSED) "Resume" else "Pause", color = DenzGold, maxLines = 1)
          }
          OutlinedButton(
            onClick = { viewModel.endSession() },
            border = BorderStroke(1.dp, DenzCrimson),
            modifier = Modifier.weight(1f).testTag("btn_end_session"),
          ) {
            Icon(Icons.Filled.Stop, contentDescription = null, tint = DenzCrimson, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("End", color = DenzCrimson, maxLines = 1)
          }
        }

        Spacer(Modifier.height(8.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = { viewModel.toggleSimulation() },
            colors =
              ButtonDefaults.buttonColors(
                containerColor = if (state.simulationRunning) DenzEmerald else DenzElectricPurple,
                contentColor = if (state.simulationRunning) DenzDeepSpace else DenzTextPrimary,
              ),
            modifier = Modifier.weight(1f).testTag("btn_simulation_toggle"),
          ) {
            Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              if (state.simulationRunning) "Stop Simulation" else "Simulation Mode",
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Button(
            onClick = onOpenArena,
            colors = ButtonDefaults.buttonColors(containerColor = DenzNavyElevated, contentColor = DenzNeonCyan),
            border = BorderStroke(1.dp, DenzNeonCyan),
            modifier = Modifier.weight(1f).testTag("btn_open_arena_3d"),
          ) {
            Icon(Icons.Filled.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Main 3D Arena", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
          onClick = { showGlbInspector = true },
          border = BorderStroke(1.dp, DenzGold.copy(alpha = 0.75f)),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_open_glb_inspector"),
        ) {
          Icon(Icons.Filled.DataObject, contentDescription = null, tint = DenzGold, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Inspeksi Struktur .GLB (Sementara)", color = DenzGold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }

    // 2. Host Active Character + Session Join Code & QR
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        DenzGlassCard(modifier = Modifier.weight(1f), borderColor = DenzElectricPurple) {
          Text("HOST AKTIF DI DUNIA", style = MaterialTheme.typography.labelSmall, color = DenzElectricPurple)
          Spacer(Modifier.height(4.dp))
          Text(state.hostPlayer.name, style = MaterialTheme.typography.titleMedium, color = DenzTextPrimary)
          Text(
            "Lv ${state.hostPlayer.level} • XP ${state.hostPlayer.xp}",
            style = MaterialTheme.typography.labelMedium,
            color = DenzGold,
          )
          Spacer(Modifier.height(6.dp))
          Text("HP ${state.hostPlayer.hp}/${state.hostPlayer.maxHp}", style = MaterialTheme.typography.labelSmall, color = DenzTextSecondary)
          LinearProgressIndicator(
            progress = { state.hostPlayer.hp.toFloat() / state.hostPlayer.maxHp },
            color = DenzEmerald,
            trackColor = DenzDeepSpace,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
          )
          Spacer(Modifier.height(6.dp))
          Text(
            "Pos: (${"%.1f".format(state.hostPlayer.x)}, ${"%.1f".format(state.hostPlayer.z)})",
            style = MaterialTheme.typography.labelSmall,
            color = DenzTextMuted,
          )
        }

        DenzGlassCard(modifier = Modifier.weight(1f), borderColor = DenzNeonCyan) {
          Text("KODE SESI & GABUNG", style = MaterialTheme.typography.labelSmall, color = DenzNeonCyan)
          Spacer(Modifier.height(6.dp))
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DenzQrPreviewBox(seedText = state.joinUrl)
            Column(modifier = Modifier.weight(1f)) {
              Text(state.sessionCode, style = MaterialTheme.typography.titleLarge, color = DenzGold)
              Text(
                state.joinUrl,
                style = MaterialTheme.typography.labelSmall,
                color = DenzTextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              IconButton(
                onClick = { clipboard.setText(AnnotatedString(state.sessionCode)) },
                modifier = Modifier.testTag("copy_session_code"),
              ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Salin Kode Sesi", tint = DenzNeonCyan, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }

    // 3. Five Open-World Regions Overview (Mystic Forest Playable + Roadmap)
    item {
      DenzGlassCard {
        Text("DUNIA PETUALANGAN (OPEN WORLD)", style = MaterialTheme.typography.labelSmall, color = DenzNeonCyan)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(WorldRegion.entries) { region ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = if (region.isPlayableNow) DenzNavyElevated else DenzDeepSpace.copy(alpha = 0.7f),
              border = BorderStroke(1.dp, if (region.isPlayableNow) DenzEmerald else DenzGlassBorder),
              modifier =
                Modifier.width(210.dp)
                  .clickable { if (region.isPlayableNow) onOpenArena() },
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(region.title, style = MaterialTheme.typography.titleMedium, color = DenzTextPrimary)
                  DenzStatusChip(
                    text = if (region.isPlayableNow) "PLAYABLE" else "TAHAP LANJUT",
                    color = if (region.isPlayableNow) DenzEmerald else DenzTextMuted,
                  )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                  region.subtitle,
                  style = MaterialTheme.typography.bodyMedium,
                  color = DenzTextSecondary,
                  maxLines = 3,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }

    // 4. Live Events & Community Activity Feed
    item {
      DenzGlassCard(borderColor = DenzElectricPurple) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("AKTIVITAS KOMENTAR, GIFT & EVENT", style = MaterialTheme.typography.labelSmall, color = DenzElectricPurple)
          if (state.simulationRunning) {
            DenzStatusChip(text = "SIMULATED STREAM", color = DenzEmerald)
          }
        }
        Spacer(Modifier.height(8.dp))

        if (state.activeEvents.isNotEmpty()) {
          state.activeEvents.forEach { evt ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = DenzElectricPurple.copy(alpha = 0.18f),
              border = BorderStroke(1.dp, DenzElectricPurple),
              modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(evt.title, style = MaterialTheme.typography.titleMedium, color = DenzGold)
                  Text("Dari ${evt.sourceLabel}", style = MaterialTheme.typography.labelSmall, color = DenzTextSecondary)
                }
                DenzStatusChip(text = "${evt.remainingSeconds}s", color = DenzNeonCyan)
              }
            }
          }
        }

        state.activityFeed.take(8).forEach { act ->
          val badgeColor =
            when (act.kind) {
              ActivityKind.GIFT -> DenzGold
              ActivityKind.COMBAT -> DenzCrimson
              ActivityKind.COMMENT -> DenzNeonCyan
              ActivityKind.SYSTEM -> DenzEmerald
            }
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.Top,
          ) {
            DenzStatusChip(text = act.timestampLabel, color = badgeColor)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(act.author, style = MaterialTheme.typography.labelMedium, color = DenzTextPrimary, fontWeight = FontWeight.Bold)
              Text(act.message, style = MaterialTheme.typography.bodyMedium, color = DenzTextSecondary)
            }
          }
        }
      }
    }
  }
}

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
  val context = androidx.compose.ui.platform.LocalContext.current

  BoxWithConstraints(modifier = modifier.fillMaxSize().background(DenzDeepSpace)) {
    val isLandscape = maxWidth > maxHeight

    if (!isLandscape) {
      // Portrait orientation prompt: DENZ BATTLE ARENA requires horizontal 16:9 play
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
              textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Text(
              text = "DENZ BATTLE ARENA (Mystic Forest 3D) dirancang khusus untuk mode landscape 16:9 agar area pandang luas dan kontrol joystick + skill optimal.",
              style = MaterialTheme.typography.bodyMedium,
              color = DenzTextSecondary,
              textAlign = androidx.compose.ui.text.style.TextAlign.Center,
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
      // Fullscreen Landscape Arena Viewport (fills 100% of 16:9, 20:9, and tablet screens)
      Box(modifier = Modifier.fillMaxSize()) {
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
        // TOP HUD: Left (Player Name, Level, HP, XP) | Right (Camera, Graphics, Engine, SIM, Exit)
        Row(
          modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = DenzDeepSpace.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, DenzNeonCyan.copy(alpha = 0.72f)),
            modifier = Modifier.widthIn(min = 210.dp, max = 300.dp),
          ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  "${activePlayer.name} • Lv ${activePlayer.level}",
                  style = MaterialTheme.typography.labelMedium,
                  color = DenzNeonCyan,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  "${state.onlineCount} Online",
                  style = MaterialTheme.typography.labelSmall,
                  color = DenzEmerald,
                )
              }
              Spacer(Modifier.height(4.dp))
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("HP", style = MaterialTheme.typography.labelSmall, color = DenzEmerald)
                LinearProgressIndicator(
                  progress = { activePlayer.hp.toFloat() / activePlayer.maxHp },
                  color = DenzEmerald,
                  trackColor = DenzNavyElevated,
                  modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(4.dp)),
                )
                Text("${activePlayer.hp}/${activePlayer.maxHp}", style = MaterialTheme.typography.labelSmall, color = DenzTextPrimary)
              }
              Spacer(Modifier.height(3.dp))
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("XP", style = MaterialTheme.typography.labelSmall, color = DenzGold)
                val xpFraction = ((activePlayer.xp % 150) / 150f).coerceIn(0.05f, 1f)
                LinearProgressIndicator(
                  progress = { xpFraction },
                  color = DenzGold,
                  trackColor = DenzNavyElevated,
                  modifier = Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(4.dp)),
                )
                Text("${activePlayer.xp}", style = MaterialTheme.typography.labelSmall, color = DenzGold)
              }
              Spacer(Modifier.height(3.dp))
              Text(
                state.arenaSummary.nearbyTargetLabel,
                style = MaterialTheme.typography.labelSmall,
                color = DenzTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (state.simulationRunning) {
              DenzStatusChip("SIM", DenzEmerald)
            }

            if (isParticipantMode) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = DenzDeepSpace.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, DenzGold),
                modifier = Modifier.clickable { viewModel.simulateDisconnectReconnect(activePlayer.id) },
              ) {
                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.Refresh, contentDescription = "Reconnect", tint = DenzGold, modifier = Modifier.size(16.dp))
                }
              }
            }

            var camZoomPreset by remember { androidx.compose.runtime.mutableIntStateOf(1) }
            val zoomLabels = listOf("Dekat", "Sedang", "Jauh")
            val zoomDists = listOf(4.6f, 6.6f, 9.2f)

            val isUnarmed = state.arenaWeapon == ArenaWeaponType.UNARMED
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = DenzDeepSpace.copy(alpha = 0.84f),
              border = BorderStroke(1.dp, if (isUnarmed) DenzTextMuted else DenzGold.copy(alpha = 0.85f)),
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("arena_weapon_cycle")
                  .clickable { viewModel.cycleArenaWeapon() },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.GpsFixed,
                  contentDescription = "Ganti Senjata",
                  tint = if (isUnarmed) DenzTextSecondary else DenzGold,
                  modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                  text = state.arenaWeapon.label,
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isUnarmed) DenzTextSecondary else DenzGold,
                )
              }
            }

            Surface(
              shape = RoundedCornerShape(10.dp),
              color = DenzDeepSpace.copy(alpha = 0.84f),
              border = BorderStroke(1.dp, DenzElectricPurple),
              modifier =
                Modifier.testTag("arena_camera_switch")
                  .clickable { viewModel.toggleCameraMode() },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = "Switch Kamera", tint = DenzNeonCyan, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                  if (state.cameraMode == CameraMode.THIRD_PERSON) "TP Cam" else "FP Cam",
                  style = MaterialTheme.typography.labelMedium,
                  color = DenzTextPrimary,
                )
              }
            }

            Surface(
              shape = RoundedCornerShape(10.dp),
              color = DenzDeepSpace.copy(alpha = 0.84f),
              border = BorderStroke(1.dp, DenzNeonCyan.copy(alpha = 0.7f)),
              modifier =
                Modifier.testTag("arena_camera_zoom")
                  .clickable {
                    camZoomPreset = (camZoomPreset + 1) % zoomDists.size
                    controller.setCameraDistance(zoomDists[camZoomPreset])
                  },
            ) {
              Text(
                "Zoom: ${zoomLabels[camZoomPreset]}",
                style = MaterialTheme.typography.labelSmall,
                color = DenzNeonCyan,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 11.dp),
              )
            }

            Surface(
              shape = RoundedCornerShape(10.dp),
              color = DenzDeepSpace.copy(alpha = 0.84f),
              border = BorderStroke(1.dp, DenzGlassBorder),
              modifier =
                Modifier.testTag("arena_graphics_cycle")
                  .clickable {
                    val next =
                      when (state.graphicsQuality) {
                        GraphicsQuality.LOW -> GraphicsQuality.MEDIUM
                        GraphicsQuality.MEDIUM -> GraphicsQuality.HIGH
                        GraphicsQuality.HIGH -> GraphicsQuality.LOW
                      }
                    viewModel.setGraphicsQuality(next)
                  },
            ) {
              Text(
                "GFX: ${state.graphicsQuality.label}",
                style = MaterialTheme.typography.labelSmall,
                color = DenzGold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
              )
            }

            Surface(
              shape = RoundedCornerShape(10.dp),
              color = DenzDeepSpace.copy(alpha = 0.84f),
              border = BorderStroke(1.dp, if (state.rendererEngine == RendererEngine.THREE_POC) DenzEmerald else DenzNeonCyan.copy(alpha = 0.65f)),
              modifier =
                Modifier.testTag("arena_engine_toggle")
                  .clickable { viewModel.toggleRendererEngine() },
            ) {
              Text(
                state.rendererEngine.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (state.rendererEngine == RendererEngine.THREE_POC) DenzEmerald else DenzNeonCyan,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
              )
            }

            Surface(
              shape = RoundedCornerShape(10.dp),
              color = DenzDeepSpace.copy(alpha = 0.84f),
              border = BorderStroke(1.dp, DenzCrimson.copy(alpha = 0.85f)),
              modifier =
                Modifier.testTag("arena_exit_to_studio")
                  .clickable { onExitArena() },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali ke Studio", tint = DenzCrimson, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Studio", style = MaterialTheme.typography.labelSmall, color = DenzTextPrimary)
              }
            }
          }
        }

        // BOTTOM HUD: Left (Virtual Joystick) | Right (Attack & Skill Cluster)
        Row(
          modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom,
        ) {
          VirtualJoystick(
            onMove = { x, y ->
              controller.setJoystick(x, y)
              viewModel.handleJoystickInput(x, y)
            }
          )

          Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              ArenaActionButton("Elixir", DenzEmerald, Modifier.testTag("btn_use_elixir")) {
                viewModel.useElixir()
              }
              ArenaActionButton("Interact", DenzGold, Modifier.testTag("btn_arena_interact")) {
                controller.triggerInteract()
              }
              ArenaActionButton("Jump", DenzNeonCyan, Modifier.testTag("btn_arena_jump")) {
                controller.triggerJump()
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              ArenaActionButton("Nova", DenzNeonCyan, Modifier.testTag("btn_arena_skill")) {
                controller.triggerSkill()
              }
              ArenaActionButton("Defend", DenzElectricPurple, Modifier.testTag("btn_arena_defend")) {
                controller.triggerDefend()
              }
              Surface(
                shape = CircleShape,
                color = DenzCrimson.copy(alpha = 0.90f),
                border = BorderStroke(2.dp, Color.White.copy(alpha = 0.9f)),
                modifier =
                  Modifier.size(64.dp)
                    .testTag("btn_arena_attack")
                    .clickable { controller.triggerAttack() },
              ) {
                Column(
                  modifier = Modifier.fillMaxSize(),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center,
                ) {
                  Icon(Icons.Filled.FlashOn, contentDescription = "Serang", tint = Color.White, modifier = Modifier.size(22.dp))
                  Text("ATTACK", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
        }
      }
    }
  }
}

@Composable
private fun ArenaActionButton(
  label: String,
  accent: Color,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    shape = CircleShape,
    color = DenzDeepSpace.copy(alpha = 0.82f),
    border = BorderStroke(1.5.dp, accent),
    modifier = modifier.size(50.dp).clickable(onClick = onClick),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = accent,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun MetricTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = DenzDeepSpace.copy(alpha = 0.72f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = DenzTextMuted, maxLines = 1)
      Spacer(Modifier.height(2.dp))
      Text(
        value,
        style = MaterialTheme.typography.titleMedium,
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
