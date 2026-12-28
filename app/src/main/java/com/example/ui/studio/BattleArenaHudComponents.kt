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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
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
        .size(76.dp)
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
        if (arenaSummary.tacticalGateActive && arenaSummary.tacticalGateId == 2) {
          drawWorldBlip(0f, -14f, DenzGold, 4.5f, isDiamond = true)
          drawWorldBlip(12f, 2f, DenzGold, 4.5f, isDiamond = true)
          drawWorldBlip(-12f, 4f, DenzGold, 4.5f, isDiamond = true)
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
        .width(174.dp)
        .height(28.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(Color.Black.copy(alpha = 0.44f))
        .border(0.9.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
        .testTag("arena_hud_compass"),
    contentAlignment = Alignment.Center,
  ) {
    // bg_hud_compass.png stores its solid horizontal tape at y=0.099..0.185 (8.6% height).
    // Align softly behind live yaw-synced degree ticks without duplicating text.
    Image(
      painter = painterResource(id = R.drawable.bg_hud_compass),
      contentDescription = "Kompas arah",
      contentScale = ContentScale.Crop,
      alpha = 0.20f,
      modifier =
        Modifier.fillMaxSize()
          .graphicsLayer {
            scaleX = 1.15f
            scaleY = 9.5f
            translationY = size.height * 3.4f
          },
    )

    // Live scrolling tick bar synchronized to Three.js yaw
    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
      val width = size.width
      val centerX = width / 2f
      val visibleSpanDeg = 110f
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
            isMajor -> DenzGold.copy(alpha = 0.90f)
            isMid -> Color.White.copy(alpha = 0.65f)
            else -> Color.White.copy(alpha = 0.30f)
          }
        val tickHeight = when {
          isMajor -> 6.5.dp.toPx()
          isMid -> 4.5.dp.toPx()
          else -> 2.5.dp.toPx()
        }
        drawLine(
          color = tickColor,
          start = Offset(offsetX, size.height - 1.5.dp.toPx() - tickHeight),
          end = Offset(offsetX, size.height - 1.5.dp.toPx()),
          strokeWidth = if (isMajor) 1.8f else 1.1f,
        )
      }

      // Gold center chevron marker
      val marker = Path().apply {
        moveTo(centerX, 5.dp.toPx())
        lineTo(centerX - 3.5.dp.toPx(), 1.dp.toPx())
        lineTo(centerX + 3.5.dp.toPx(), 1.dp.toPx())
        close()
      }
      drawPath(marker, color = DenzGold)
    }

    // Single clean live bearing readout (no redundant left/right labels)
    Text(
      text = "$cardinal ${headingDeg.roundToInt()}°",
      color = DenzGold,
      fontSize = 10.sp,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp),
    )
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
  backingColor: Color = Color.Black.copy(alpha = 0.35f),
  borderColor: Color = Color.White.copy(alpha = 0.28f),
  badgeText: String? = null,
  badgeColor: Color = DenzGold,
  badgeAlignment: Alignment = Alignment.BottomEnd,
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
        colorFilter = null,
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
        color = Color.Black.copy(alpha = 0.80f),
        border = BorderStroke(0.8.dp, badgeColor.copy(alpha = 0.90f)),
        modifier = Modifier.align(badgeAlignment),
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
        .width(54.dp)
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.width(50.dp)
          .height(26.dp)
          .clip(RoundedCornerShape(6.dp))
          .border(
            width = if (highlighted) 1.5.dp else 0.8.dp,
            color = if (highlighted) DenzGold else Color.Transparent,
            shape = RoundedCornerShape(6.dp),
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
        .size(80.dp)
        .clip(CircleShape)
        .background(
          if (isPressed) DenzCrimson.copy(alpha = 0.68f)
          else Color.Black.copy(alpha = 0.35f)
        )
        .border(
          width = if (isPressed) 2.2.dp else 1.6.dp,
          color = if (isPressed || autoFireEnabled) DenzGold else Color.White.copy(alpha = 0.68f),
          shape = CircleShape,
        )
        .testTag("btn_arena_attack")
        .pointerInput(Unit) {
          // Track only this finger's pointerId so simultaneous aim/joystick gestures never cancel Fire.
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val activeId = down.id
            down.consume()
            isPressed = true
            while (true) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull { it.id == activeId } ?: break
              if (!change.pressed) {
                change.consume()
                break
              }
              change.consume()
            }
            isPressed = false
          }
        },
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.ic_hud_fire),
      contentDescription = "Tembak",
      contentScale = ContentScale.Fit,
      colorFilter = null,
      modifier =
        Modifier.fillMaxSize()
          .padding(11.dp)
          .graphicsLayer {
            val s = if (isPressed) 0.92f else 1.0f
            scaleX = s
            scaleY = s
          },
    )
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
        .size(52.dp)
        .clickable(enabled = !onCooldown, onClick = onTrigger),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.size(52.dp)
          .clip(CircleShape)
          .background(Color.Black.copy(alpha = if (onCooldown) 0.58f else 0.35f))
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
        colorFilter = null,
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
fun TacticalActionPillButton(
  icon: ImageVector,
  label: String,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  subLabel: String? = null,
  active: Boolean = false,
  enabled: Boolean = true,
  accentColor: Color = DenzGold,
) {
  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .width(58.dp)
        .height(48.dp)
        .alpha(if (enabled) 1f else 0.45f)
        .clickable(enabled = enabled, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(9.dp),
      color = if (active) accentColor.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.46f),
      border = BorderStroke(
        width = if (active) 1.4.dp else 0.9.dp,
        color = if (active) accentColor else Color.White.copy(alpha = 0.28f),
      ),
      modifier = Modifier.width(56.dp).height(34.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) accentColor else Color.White.copy(alpha = 0.92f),
            modifier = Modifier.size(12.dp),
          )
          Text(
            text = label,
            color = if (active) accentColor else Color.White.copy(alpha = 0.92f),
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
          )
        }
        if (subLabel != null) {
          Text(
            text = subLabel,
            color = if (active) accentColor else DenzTextSecondary,
            fontSize = 7.2.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
          )
        }
      }
    }
  }
}

@Composable
fun TacticalGrenadeButton(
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
        .size(48.dp)
        .clickable(enabled = !onCooldown, onClick = onTrigger),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.size(44.dp)
          .clip(CircleShape)
          .background(Color.Black.copy(alpha = if (onCooldown) 0.58f else 0.40f))
          .border(
            width = 1.2.dp,
            color = if (onCooldown) DenzTextMuted.copy(alpha = 0.55f) else Color(0xFFFF8A2B).copy(alpha = 0.88f),
            shape = CircleShape,
          ),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.LocalFireDepartment,
          contentDescription = "Lempar Granat",
          tint = if (onCooldown) DenzTextMuted else Color(0xFFFFB24D),
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = if (onCooldown) "${cooldownRemainingSec.roundToInt().coerceAtLeast(1)}s" else "BOM",
          color = Color.White,
          fontSize = 7.5.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
      }

      if (onCooldown) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val stroke = 2.5.dp.toPx()
          drawArc(
            color = Color(0xFFFF8A2B),
            startAngle = -90f,
            sweepAngle = 360f * (1f - progress),
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = Size(size.width - stroke, size.height - stroke),
          )
        }
      }
    }
  }
}

@Composable
fun TacticalWeaponSlots(
  activeWeapon: ArenaWeaponType,
  onSelectWeapon: (ArenaWeaponType) -> Unit,
  modifier: Modifier = Modifier,
  vertical: Boolean = true,
) {
  val weapons =
    listOf(
      ArenaWeaponType.PISTOL,
      ArenaWeaponType.RIFLE,
      ArenaWeaponType.SHOTGUN,
      ArenaWeaponType.UNARMED,
    )

  val slotTouchWidth = if (vertical) 78.dp else 70.dp
  val slotVisualWidth = if (vertical) 76.dp else 68.dp

  val slotContent: @Composable (ArenaWeaponType) -> Unit = { weapon ->
    val isSelected = weapon == activeWeapon
    val slotLabel =
      when (weapon) {
        ArenaWeaponType.PISTOL -> "PISTOL"
        ArenaWeaponType.RIFLE -> "RIFLE"
        ArenaWeaponType.SHOTGUN -> "SHOTGUN"
        ArenaWeaponType.UNARMED -> "KOSONG"
      }

    Box(
      modifier =
        Modifier.minimumInteractiveComponentSize()
          .height(48.dp)
          .width(slotTouchWidth)
          .testTag("arena_weapon_slot_${weapon.wireId}")
          .clickable { onSelectWeapon(weapon) },
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier =
          Modifier.width(slotVisualWidth)
            .height(30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.35f)),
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
          colorFilter = null,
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
          text = slotLabel,
          fontSize = 8.8.sp,
          fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
          color = if (isSelected) DenzGold else Color.White.copy(alpha = 0.90f),
          maxLines = 1,
          softWrap = false,
        )
      }
    }
  }

  if (vertical) {
    Column(
      modifier = modifier,
      verticalArrangement = Arrangement.spacedBy(0.dp),
      horizontalAlignment = Alignment.End,
    ) {
      weapons.forEach { slotContent(it) }
    }
  } else {
    Row(
      modifier = modifier,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      weapons.forEach { slotContent(it) }
    }
  }
}

@Composable
fun ArenaSettingsDialog(
  state: StudioUiState,
  isParticipantMode: Boolean,
  onDismiss: () -> Unit,
  onCycleGraphics: () -> Unit,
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
            onClick = {
              onTriggerEmote()
              onDismiss()
            },
            border = BorderStroke(1.dp, DenzNeonCyan.copy(alpha = 0.7f)),
            modifier = Modifier.weight(1f).height(48.dp).testTag("btn_arena_emote"),
          ) {
            Text("Emote / Warmup", style = MaterialTheme.typography.labelSmall, color = DenzNeonCyan, maxLines = 1)
          }
        }

        if (isParticipantMode) {
          OutlinedButton(
            onClick = {
              onReconnect()
              onDismiss()
            },
            border = BorderStroke(1.dp, DenzGold),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_arena_reconnect"),
          ) {
            Text("Reconnect", style = MaterialTheme.typography.labelSmall, color = DenzGold, maxLines = 1)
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
