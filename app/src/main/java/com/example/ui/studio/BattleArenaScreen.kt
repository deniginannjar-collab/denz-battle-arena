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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.ArenaWeaponType
import com.example.domain.model.CameraMode
import com.example.domain.model.GraphicsQuality
import com.example.domain.model.RendererEngine
import com.example.domain.model.StudioUiState
import com.example.ui.StudioViewModel
import com.example.ui.components.Arena3DWebView
import com.example.ui.components.ArenaWebController
import com.example.ui.components.DenzGlassCard
import com.example.ui.components.DenzStatusChip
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

              var camZoomPreset by remember { mutableIntStateOf(1) }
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
                ArenaActionButton("Emote", DenzElectricPurple, Modifier.testTag("btn_arena_emote")) {
                  controller.triggerEmote()
                }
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
