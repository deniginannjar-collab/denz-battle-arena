package com.example.ui.studio

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.domain.model.ArenaWeaponType
import com.example.domain.model.ArenaWorldSummary
import com.example.domain.model.GraphicsQuality
import com.example.domain.model.InventoryItem
import com.example.domain.model.PlayerEntity
import com.example.domain.model.RendererEngine
import com.example.domain.model.StudioUiState
import com.example.ui.theme.DenzCrimson
import com.example.ui.theme.DenzDeepSpace
import com.example.ui.theme.DenzEmerald
import com.example.ui.theme.DenzGlassBorder
import com.example.ui.theme.DenzGold
import com.example.ui.theme.DenzNavyElevated
import com.example.ui.theme.DenzNeonCyan
import com.example.ui.theme.DenzTextMuted
import com.example.ui.theme.DenzTextPrimary
import com.example.ui.theme.DenzTextSecondary
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun yawToHeadingDegrees(yawRadians: Float): Float {
  val raw = Math.toDegrees(PI - yawRadians.toDouble())
  val wrapped = (((raw % 360.0) + 360.0) % 360.0).toFloat()
  return if (wrapped >= 359.99f || wrapped < 0.001f) 0f else wrapped
}

internal fun headingCardinal(degrees: Float): String {
  val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
  val idx = (((degrees + 22.5f) / 45f).toInt()) % 8
  return dirs[idx]
}

@Composable
fun TacticalRadarMiniMap(
  activePlayer: PlayerEntity,
  allPlayers: List<PlayerEntity>,
  arenaSummary: ArenaWorldSummary,
  modifier: Modifier = Modifier,
) {
  val headingDeg = yawToHeadingDegrees(activePlayer.yaw)
  val maxRange = 22f

  Box(
    modifier =
      modifier
        .size(86.dp)
        .testTag("arena_hud_radar"),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .clip(CircleShape)
          .background(Color.Black.copy(alpha = 0.44f))
          .border(1.dp, DenzGold.copy(alpha = 0.45f), CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      // bg_hud_radar.png solid circular artwork spans roughly x=0.113..0.887, y=0.086..0.887
      Image(
        painter = painterResource(id = R.drawable.bg_hud_radar),
        contentDescription = "Radar mini-map",
        contentScale = ContentScale.Fit,
        alpha = 0.88f,
        modifier =
          Modifier.fillMaxSize()
            .graphicsLayer {
              scaleX = 1.29f
              scaleY = 1.29f
              translationY = size.height * 0.015f
            },
      )

      Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = size.minDimension / 2f

        // Rotate world markers into player-forward radar space (player always faces UP).
        val cosH = cos(Math.toRadians(headingDeg.toDouble())).toFloat()
        val sinH = sin(Math.toRadians(headingDeg.toDouble())).toFloat()

        fun drawWorldBlip(wx: Float, wz: Float, color: Color, blipRadius: Float, isDiamond: Boolean = false) {
          val dx = wx - activePlayer.x
          val dz = wz - activePlayer.z
          // East = +dx, North = -dz
          val east = dx
          val north = -dz
          val relX = east * cosH - north * sinH
          val relY = -(east * sinH + north * cosH)
          val dist = hypot(relX, relY)
          val norm = (dist / maxRange).coerceAtMost(0.92f)
          val scale = if (dist > 0.001f) (norm * radius) / dist else 0f
          val px = cx + relX * scale
          val py = cy + relY * scale

          if (isDiamond) {
            val path = Path().apply {
              moveTo(px, py - blipRadius * 1.3f)
              lineTo(px + blipRadius * 1.3f, py)
              lineTo(px, py + blipRadius * 1.3f)
              lineTo(px - blipRadius * 1.3f, py)
              close()
            }
            drawPath(path, color = color)
          } else {
            drawCircle(color = Color.Black.copy(alpha = 0.55f), radius = blipRadius + 1.5f, center = Offset(px, py))
            drawCircle(color = color, radius = blipRadius, center = Offset(px, py))
          }
        }

        // World threats (monster / boss)
        if (arenaSummary.monsterHp > 0) {
          drawWorldBlip(0f, -4f, DenzCrimson, 4.2f)
        }
        if (arenaSummary.bossActive && arenaSummary.bossHp > 0) {
          drawWorldBlip(0f, -12f, Color(0xFFFF6D00), 5.2f, isDiamond = true)
        }

        // Teammates / remote players
        allPlayers
          .filter { it.id != activePlayer.id }
          .forEach { other ->
            val lowHp = other.maxHp > 0 && (other.hp.toFloat() / other.maxHp) < 0.35f
            val dotColor = if (lowHp) DenzCrimson else DenzNeonCyan
            drawWorldBlip(other.x, other.z, dotColor, if (lowHp) 4.4f else 3.6f)
          }

        // Center player arrow (always pointing up)
        val arrow = Path().apply {
          moveTo(cx, cy - 6.5f)
          lineTo(cx + 4.8f, cy + 5.2f)
          lineTo(cx, cy + 2.6f)
          lineTo(cx - 4.8f, cy + 5.2f)
          close()
        }
        drawPath(arrow, color = DenzEmerald)
      }
    }

    // Compact live bearing + online badge tucked cleanly on bottom rim
    Surface(
      shape = RoundedCornerShape(8.dp),
      color = Color.Black.copy(alpha = 0.65f),
      border = BorderStroke(0.8.dp, DenzGold.copy(alpha = 0.5f)),
      modifier = Modifier.align(Alignment.BottomCenter),
    ) {
      Text(
        text = "${headingCardinal(headingDeg)} ${headingDeg.roundToInt()}°",
        color = DenzGold,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
      )
    }
  }
}

@Composable
fun TacticalCompassStrip(
  yawRadians: Float,
  modifier: Modifier = Modifier,
) {
  val headingDeg = yawToHeadingDegrees(yawRadians)
  val cardinal = headingCardinal(headingDeg)

  Box(
    modifier =
      modifier
        .width(232.dp)
        .height(34.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(Color.Black.copy(alpha = 0.44f))
        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
        .testTag("arena_hud_compass"),
    contentAlignment = Alignment.Center,
  ) {
    // bg_hud_compass.png stores its solid horizontal tape at y=0.099..0.185 (8.6% height).
    // Align & crop softly behind our live yaw-synced compass ticks for authentic texture.
    Image(
      painter = painterResource(id = R.drawable.bg_hud_compass),
      contentDescription = "Kompas arah",
      contentScale = ContentScale.Crop,
      alpha = 0.26f,
      modifier =
        Modifier.fillMaxSize()
          .graphicsLayer {
            scaleX = 1.18f
            scaleY = 9.5f
            translationY = size.height * 3.4f
          },
    )

    // Live scrolling tick bar synchronized to Three.js yaw
    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
      val width = size.width
      val centerX = width / 2f
      val visibleSpanDeg = 120f
      val pxPerDeg = width / visibleSpanDeg

      val startDeg = (headingDeg - visibleSpanDeg / 2f).toInt() - 5
      val endDeg = (headingDeg + visibleSpanDeg / 2f).toInt() + 5
      for (d in startDeg..endDeg) {
        if (d % 5 != 0) continue
        val offsetX = centerX + (d - headingDeg) * pxPerDeg
        if (offsetX < 0f || offsetX > width) continue
        val isMajor = d % 45 == 0
        val isMid = d % 15 == 0
        val tickColor =
          when {
            isMajor -> DenzGold.copy(alpha = 0.92f)
            isMid -> Color.White.copy(alpha = 0.72f)
            else -> Color.White.copy(alpha = 0.34f)
          }
        val tickHeight = when {
          isMajor -> 8.dp.toPx()
          isMid -> 5.5.dp.toPx()
          else -> 3.dp.toPx()
        }
        drawLine(
          color = tickColor,
          start = Offset(offsetX, size.height - 2.dp.toPx() - tickHeight),
          end = Offset(offsetX, size.height - 2.dp.toPx()),
          strokeWidth = if (isMajor) 2f else 1.2f,
        )
      }

      // Gold center chevron marker
      val marker = Path().apply {
        moveTo(centerX, 6.dp.toPx())
        lineTo(centerX - 4.dp.toPx(), 1.dp.toPx())
        lineTo(centerX + 4.dp.toPx(), 1.dp.toPx())
        close()
      }
      drawPath(marker, color = DenzGold)
    }

    Row(
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      val leftDeg = ((headingDeg - 45f + 360f) % 360f)
      val rightDeg = ((headingDeg + 45f) % 360f)
      Text(
        text = headingCardinal(leftDeg),
        color = Color.White.copy(alpha = 0.55f),
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
      )
      Text(
        text = "$cardinal ${headingDeg.roundToInt()}°",
        color = DenzGold,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = headingCardinal(rightDeg),
        color = Color.White.copy(alpha = 0.55f),
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
      )
    }
  }
}

@Composable
fun TacticalHudIconButton(
  @DrawableRes iconRes: Int,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  visualSize: Dp = 44.dp,
  iconScale: Float = 1.0f,
  backingColor: Color = Color.Black.copy(alpha = 0.44f),
  borderColor: Color = Color.White.copy(alpha = 0.28f),
  badgeText: String? = null,
  badgeColor: Color = DenzGold,
  enabled: Boolean = true,
  highlighted: Boolean = false,
) {
  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(maxOf(48.dp, visualSize))
        .alpha(if (enabled) 1f else 0.45f)
        .clickable(enabled = enabled, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.size(visualSize)
          .clip(CircleShape)
          .background(if (highlighted) DenzEmerald.copy(alpha = 0.28f) else backingColor)
          .border(
            width = if (highlighted) 1.6.dp else 1.dp,
            color = if (highlighted) DenzEmerald else borderColor,
            shape = CircleShape,
          ),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(id = iconRes),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier =
          Modifier.fillMaxSize()
            .padding(7.dp)
            .graphicsLayer {
              scaleX = iconScale
              scaleY = iconScale
            },
      )
    }

    if (badgeText != null) {
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color.Black.copy(alpha = 0.78f),
        border = BorderStroke(0.8.dp, badgeColor.copy(alpha = 0.85f)),
        modifier = Modifier.align(Alignment.BottomEnd),
      ) {
        Text(
          text = badgeText,
          color = badgeColor,
          fontSize = 8.5.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
        )
      }
    }
  }
}

@Composable
fun TacticalHudControlButton(
  @DrawableRes assetRes: Int,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  highlighted: Boolean = false,
) {
  // btn_control_pause.png & btn_control_end.png carry baked text inside bbox ~(0.068,0.202)-(0.932,0.797).
  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .height(48.dp)
        .width(66.dp)
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.width(62.dp)
          .height(30.dp)
          .clip(RoundedCornerShape(7.dp))
          .border(
            width = if (highlighted) 1.5.dp else 0.8.dp,
            color = if (highlighted) DenzGold else Color.Transparent,
            shape = RoundedCornerShape(7.dp),
          ),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(id = assetRes),
        contentDescription = contentDescription,
        contentScale = ContentScale.FillBounds,
        modifier =
          Modifier.fillMaxSize()
            .graphicsLayer {
              scaleX = 1.15f
              scaleY = 1.56f
            },
      )
    }
  }
}

@Composable
fun TacticalFireButton(
  activeWeapon: ArenaWeaponType,
  autoFireEnabled: Boolean,
  onFire: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isPressed by remember { mutableStateOf(false) }
  val latestOnFire by rememberUpdatedState(onFire)
  val fireIntervalMs =
    when (activeWeapon) {
      ArenaWeaponType.RIFLE -> 165L
      ArenaWeaponType.PISTOL -> 290L
      ArenaWeaponType.SHOTGUN -> 540L
      ArenaWeaponType.UNARMED -> 380L
    }

  LaunchedEffect(isPressed, autoFireEnabled, fireIntervalMs) {
    if (isPressed || autoFireEnabled) {
      if (autoFireEnabled && !isPressed) {
        delay(fireIntervalMs)
      }
      while (isPressed || autoFireEnabled) {
        latestOnFire()
        delay(fireIntervalMs)
      }
    }
  }

  Box(
    modifier =
      modifier
        .size(72.dp)
        .clip(CircleShape)
        .background(
          if (isPressed) DenzCrimson.copy(alpha = 0.72f)
          else Color(0xFF220A0D).copy(alpha = 0.62f)
        )
        .border(
          width = if (isPressed) 2.2.dp else 1.5.dp,
          color = if (isPressed || autoFireEnabled) DenzGold else Color.White.copy(alpha = 0.65f),
          shape = CircleShape,
        )
        .testTag("btn_arena_attack")
        .pointerInput(Unit) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            down.consume()
            isPressed = true
            waitForUpOrCancellation()
            isPressed = false
          }
        },
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.ic_hud_fire),
      contentDescription = "Tembak",
      contentScale = ContentScale.Fit,
      modifier =
        Modifier.fillMaxSize()
          .padding(10.dp)
          .graphicsLayer {
            val s = if (isPressed) 0.92f else 1.0f
            scaleX = s
            scaleY = s
          },
    )
    if (autoFireEnabled) {
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = DenzCrimson.copy(alpha = 0.9f),
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp),
      ) {
        Text(
          text = "AUTO",
          color = Color.White,
          fontSize = 8.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp),
        )
      }
    }
  }
}

@Composable
fun TacticalNovaButton(
  cooldownRemainingSec: Float,
  totalCooldownSec: Float,
  onTrigger: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val onCooldown = cooldownRemainingSec > 0.05f
  val progress = (cooldownRemainingSec / totalCooldownSec).coerceIn(0f, 1f)

  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(54.dp)
        .clickable(enabled = !onCooldown, onClick = onTrigger),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.size(50.dp)
          .clip(CircleShape)
          .background(Color.Black.copy(alpha = if (onCooldown) 0.62f else 0.44f))
          .border(
            width = 1.4.dp,
            color = if (onCooldown) DenzTextMuted.copy(alpha = 0.6f) else DenzNeonCyan.copy(alpha = 0.85f),
            shape = CircleShape,
          ),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(id = R.drawable.ic_hud_nova),
        contentDescription = "Skill Nova",
        contentScale = ContentScale.Fit,
        alpha = if (onCooldown) 0.35f else 0.95f,
        modifier = Modifier.fillMaxSize().padding(8.dp),
      )

      if (onCooldown) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val stroke = 3.dp.toPx()
          drawArc(
            color = DenzNeonCyan,
            startAngle = -90f,
            sweepAngle = 360f * (1f - progress),
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = Size(size.width - stroke, size.height - stroke),
          )
        }
        Text(
          text = "${cooldownRemainingSec.roundToInt().coerceAtLeast(1)}s",
          color = Color.White,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
fun TacticalWeaponSlots(
  activeWeapon: ArenaWeaponType,
  onSelectWeapon: (ArenaWeaponType) -> Unit,
  modifier: Modifier = Modifier,
) {
  val weapons =
    listOf(
      ArenaWeaponType.PISTOL,
      ArenaWeaponType.RIFLE,
      ArenaWeaponType.SHOTGUN,
      ArenaWeaponType.UNARMED,
    )

  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    weapons.forEach { weapon ->
      val isSelected = weapon == activeWeapon
      val shortLabel =
        when (weapon) {
          ArenaWeaponType.PISTOL -> "PISTOL"
          ArenaWeaponType.RIFLE -> "RIFLE"
          ArenaWeaponType.SHOTGUN -> "SHOTGN"
          ArenaWeaponType.UNARMED -> "KOSONG"
        }

      Box(
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .height(48.dp)
            .width(62.dp)
            .testTag("arena_weapon_slot_${weapon.wireId}")
            .clickable { onSelectWeapon(weapon) },
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier =
            Modifier.width(60.dp)
              .height(28.dp)
              .clip(RoundedCornerShape(6.dp))
              .background(Color.Black.copy(alpha = 0.25f)),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            painter =
              painterResource(
                id =
                  if (isSelected) R.drawable.bg_slot_weapon_active
                  else R.drawable.bg_slot_weapon_inactive
              ),
            contentDescription = "Slot ${weapon.label}",
            contentScale = ContentScale.FillBounds,
            modifier =
              Modifier.fillMaxSize()
                .graphicsLayer {
                  if (isSelected) {
                    scaleX = 1.25f
                    scaleY = 1.98f
                  } else {
                    scaleX = 1.48f
                    scaleY = 1.52f
                  }
                },
          )
          Text(
            text = shortLabel,
            fontSize = 8.5.sp,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (isSelected) DenzGold else Color.White.copy(alpha = 0.85f),
            maxLines = 1,
            softWrap = false,
          )
        }
      }
    }
  }
}

@Composable
fun ArenaSettingsDialog(
  state: StudioUiState,
  isParticipantMode: Boolean,
  onDismiss: () -> Unit,
  onCycleGraphics: () -> Unit,
  onToggleEngine: () -> Unit,
  onTriggerEmote: () -> Unit,
  onSetVolume: (Float) -> Unit,
  onToggleMute: (Boolean) -> Unit,
  onReconnect: () -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = DenzDeepSpace.copy(alpha = 0.94f),
      border = BorderStroke(1.2.dp, DenzGold.copy(alpha = 0.65f)),
      modifier = Modifier.widthIn(min = 300.dp, max = 380.dp).testTag("arena_settings_dialog"),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "PENGATURAN ARENA",
          style = MaterialTheme.typography.titleMedium,
          color = DenzGold,
          fontWeight = FontWeight.Bold,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onCycleGraphics,
            border = BorderStroke(1.dp, DenzGold.copy(alpha = 0.7f)),
            modifier = Modifier.weight(1f).height(48.dp).testTag("arena_graphics_cycle"),
          ) {
            Text(
              "GFX: ${state.graphicsQuality.label}",
              style = MaterialTheme.typography.labelSmall,
              color = DenzGold,
              maxLines = 1,
            )
          }

          OutlinedButton(
            onClick = onToggleEngine,
            border = BorderStroke(1.dp, if (state.rendererEngine == RendererEngine.THREE_POC) DenzEmerald else DenzNeonCyan),
            modifier = Modifier.weight(1f).height(48.dp).testTag("arena_engine_toggle"),
          ) {
            Text(
              state.rendererEngine.label,
              style = MaterialTheme.typography.labelSmall,
              color = if (state.rendererEngine == RendererEngine.THREE_POC) DenzEmerald else DenzNeonCyan,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = {
              onTriggerEmote()
              onDismiss()
            },
            border = BorderStroke(1.dp, DenzNeonCyan.copy(alpha = 0.7f)),
            modifier = Modifier.weight(1f).height(48.dp).testTag("btn_arena_emote"),
          ) {
            Text("Emote / Warmup", style = MaterialTheme.typography.labelSmall, color = DenzNeonCyan, maxLines = 1)
          }

          if (isParticipantMode) {
            OutlinedButton(
              onClick = {
                onReconnect()
                onDismiss()
              },
              border = BorderStroke(1.dp, DenzGold),
              modifier = Modifier.weight(1f).height(48.dp).testTag("btn_arena_reconnect"),
            ) {
              Text("Reconnect", style = MaterialTheme.typography.labelSmall, color = DenzGold, maxLines = 1)
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Audio SFX", style = MaterialTheme.typography.labelMedium, color = DenzTextPrimary)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(if (state.audioMuted) "MUTE" else "${(state.audioVolume * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = DenzTextSecondary)
              Switch(
                checked = !state.audioMuted,
                onCheckedChange = { onToggleMute(!it) },
                colors = SwitchDefaults.colors(checkedTrackColor = DenzEmerald),
              )
            }
          }
          Slider(
            value = state.audioVolume,
            onValueChange = onSetVolume,
            enabled = !state.audioMuted,
            colors = SliderDefaults.colors(thumbColor = DenzGold, activeTrackColor = DenzEmerald),
          )
        }

        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(containerColor = DenzEmerald, contentColor = DenzDeepSpace),
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Text("Tutup", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
fun ArenaBackpackDialog(
  inventory: List<InventoryItem>,
  onUseElixir: () -> Unit,
  onDismiss: () -> Unit,
) {
  val elixir = inventory.firstOrNull { it.id == "pot_hp" }
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = DenzDeepSpace.copy(alpha = 0.94f),
      border = BorderStroke(1.2.dp, DenzEmerald.copy(alpha = 0.65f)),
      modifier = Modifier.widthIn(min = 290.dp, max = 360.dp).testTag("arena_backpack_dialog"),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "TAS & LOGISTIK",
          style = MaterialTheme.typography.titleMedium,
          color = DenzEmerald,
          fontWeight = FontWeight.Bold,
        )

        if (inventory.isEmpty()) {
          Text("Tas masih kosong.", style = MaterialTheme.typography.bodySmall, color = DenzTextMuted)
        } else {
          inventory.forEach { item ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = DenzNavyElevated.copy(alpha = 0.85f),
              border = BorderStroke(0.8.dp, DenzGlassBorder.copy(alpha = 0.55f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(item.name, style = MaterialTheme.typography.bodyMedium, color = DenzTextPrimary, fontWeight = FontWeight.SemiBold)
                  Text(item.category, style = MaterialTheme.typography.labelSmall, color = DenzTextSecondary)
                }
                Text("x${item.quantity}", style = MaterialTheme.typography.titleSmall, color = DenzGold, fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        Spacer(Modifier.height(2.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = onUseElixir,
            enabled = (elixir?.quantity ?: 0) > 0,
            colors = ButtonDefaults.buttonColors(containerColor = DenzEmerald, contentColor = DenzDeepSpace),
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Text("Gunakan Elixir", fontWeight = FontWeight.Bold, maxLines = 1)
          }
          OutlinedButton(
            onClick = onDismiss,
            border = BorderStroke(1.dp, DenzGlassBorder),
            modifier = Modifier.height(48.dp),
          ) {
            Text("Tutup", color = DenzTextSecondary)
          }
        }
      }
    }
  }
}

@Composable
fun ArenaEndMatchDialog(
  onBackToStudio: () -> Unit,
  onEndSession: () -> Unit,
  onDismiss: () -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = DenzDeepSpace.copy(alpha = 0.95f),
      border = BorderStroke(1.2.dp, DenzCrimson.copy(alpha = 0.72f)),
      modifier = Modifier.widthIn(min = 280.dp, max = 350.dp).testTag("arena_end_dialog"),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Keluar dari Arena 3D?",
          style = MaterialTheme.typography.titleMedium,
          color = DenzTextPrimary,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Pilih kembali ke Studio tanpa menghentikan sesi, atau akhiri sesi sekarang.",
          style = MaterialTheme.typography.bodySmall,
          color = DenzTextSecondary,
        )
        Button(
          onClick = {
            onDismiss()
            onBackToStudio()
          },
          colors = ButtonDefaults.buttonColors(containerColor = DenzEmerald, contentColor = DenzDeepSpace),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_confirm_back_studio"),
        ) {
          Text("Kembali ke Studio", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
          onClick = {
            onDismiss()
            onEndSession()
          },
          border = BorderStroke(1.dp, DenzCrimson),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_confirm_end_session"),
        ) {
          Text("Akhiri Sesi", color = DenzCrimson, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
          onClick = onDismiss,
          border = BorderStroke(1.dp, DenzGlassBorder),
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Text("Batal", color = DenzTextSecondary)
        }
      }
    }
  }
}
