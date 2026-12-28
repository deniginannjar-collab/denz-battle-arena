package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DenzBronzeBright
import com.example.ui.theme.DenzDeepSpace
import com.example.ui.theme.DenzEmerald
import com.example.ui.theme.DenzGold

@Composable
fun StudioCompassBadge(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val r = size.minDimension * 0.44f

    drawCircle(
      brush = Brush.linearGradient(listOf(DenzBronzeBright, DenzGold, Color(0xFF7A5B2F))),
      radius = r,
      center = Offset(cx, cy),
      style = Stroke(width = r * 0.16f),
    )

    val pointLen = r * 1.12f
    val points = listOf(
      Offset(cx, cy - pointLen) to Offset(cx, cy - r * 0.65f),
      Offset(cx, cy + pointLen) to Offset(cx, cy + r * 0.65f),
      Offset(cx - pointLen, cy) to Offset(cx - r * 0.65f, cy),
      Offset(cx + pointLen, cy) to Offset(cx + r * 0.65f, cy),
    )
    points.forEach { (start, end) ->
      drawLine(
        color = DenzBronzeBright,
        start = start,
        end = end,
        strokeWidth = r * 0.16f,
        cap = StrokeCap.Round,
      )
    }

    drawCircle(
      color = Color(0xFF0B1915),
      radius = r * 0.72f,
      center = Offset(cx, cy),
    )

    val tri = Path().apply {
      moveTo(cx - r * 0.24f, cy - r * 0.34f)
      lineTo(cx + r * 0.42f, cy)
      lineTo(cx - r * 0.24f, cy + r * 0.34f)
      close()
    }
    drawPath(
      path = tri,
      brush = Brush.linearGradient(listOf(DenzEmerald, Color(0xFF159B6A))),
    )
  }
}

/**
 * Full-screen forest backdrop for the Studio Dashboard:
 * Renders R.drawable.bg_studio_forest with ContentScale.Crop and a thin dark
 * transparent scrim so foreground glass cards, text, and controls stay legible.
 */
@Composable
fun StudioForestBackgroundSlot(modifier: Modifier = Modifier) {
  Box(modifier = modifier.background(DenzDeepSpace)) {
    Image(
      painter = painterResource(id = R.drawable.bg_studio_forest),
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )

    // Thin dark transparent readability overlay across full screen height
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(
                Color(0x5207100D),
                Color(0x2E08120F),
                Color(0x5608130F),
                Color(0x7807100D),
              )
            )
          )
    )
  }
}

fun characterAccentColor(preset: com.example.domain.model.ArenaCharacterPreset): Color =
  when (preset) {
    com.example.domain.model.ArenaCharacterPreset.SOLDIER -> DenzEmerald
    com.example.domain.model.ArenaCharacterPreset.EXPLORER -> DenzGold
    com.example.domain.model.ArenaCharacterPreset.KNIGHT -> Color(0xFF60A5FA)
    com.example.domain.model.ArenaCharacterPreset.SCOUT -> Color(0xFF38BDF8)
    com.example.domain.model.ArenaCharacterPreset.MEDIC -> Color(0xFFF472B6)
  }

fun characterPortraitColorFilter(
  preset: com.example.domain.model.ArenaCharacterPreset,
): androidx.compose.ui.graphics.ColorFilter? =
  when (preset) {
    com.example.domain.model.ArenaCharacterPreset.SOLDIER -> null
    com.example.domain.model.ArenaCharacterPreset.EXPLORER ->
      androidx.compose.ui.graphics.ColorFilter.colorMatrix(
        androidx.compose.ui.graphics.ColorMatrix(
          floatArrayOf(
            1.10f, 0.08f, 0.0f, 0f, 12f,
            0.04f, 0.98f, 0.0f, 0f, 4f,
            0.0f, 0.0f, 0.80f, 0f, -8f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      )
    com.example.domain.model.ArenaCharacterPreset.KNIGHT ->
      androidx.compose.ui.graphics.ColorFilter.colorMatrix(
        androidx.compose.ui.graphics.ColorMatrix(
          floatArrayOf(
            0.88f, 0.04f, 0.12f, 0f, 2f,
            0.04f, 0.96f, 0.10f, 0f, 6f,
            0.06f, 0.12f, 1.16f, 0f, 14f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      )
    com.example.domain.model.ArenaCharacterPreset.SCOUT ->
      androidx.compose.ui.graphics.ColorFilter.colorMatrix(
        androidx.compose.ui.graphics.ColorMatrix(
          floatArrayOf(
            0.82f, 0.0f, 0.06f, 0f, -6f,
            0.04f, 1.02f, 0.12f, 0f, 4f,
            0.0f, 0.12f, 1.18f, 0f, 16f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      )
    com.example.domain.model.ArenaCharacterPreset.MEDIC ->
      androidx.compose.ui.graphics.ColorFilter.colorMatrix(
        androidx.compose.ui.graphics.ColorMatrix(
          floatArrayOf(
            1.08f, 0.04f, 0.08f, 0f, 10f,
            0.02f, 0.92f, 0.08f, 0f, 0f,
            0.06f, 0.02f, 1.06f, 0f, 12f,
            0f, 0f, 0f, 1f, 0f,
          )
        )
      )
  }

/**
 * Cropped head-and-shoulders portrait from the real R.drawable.hero_soldier_full asset.
 */
@Composable
fun SoldierBustPortrait(
  contentDescription: String?,
  modifier: Modifier = Modifier,
) {
  CharacterPresetBustPortrait(
    preset = com.example.domain.model.ArenaCharacterPreset.SOLDIER,
    contentDescription = contentDescription,
    modifier = modifier,
  )
}

@Composable
fun CharacterPresetBustPortrait(
  preset: com.example.domain.model.ArenaCharacterPreset,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  dimmed: Boolean = false,
) {
  val accent = characterAccentColor(preset)
  Box(
    modifier = modifier.background(Color(0xFF10211C)),
    contentAlignment = Alignment.TopCenter,
  ) {
    Image(
      painter = painterResource(id = R.drawable.hero_soldier_full),
      contentDescription = contentDescription,
      contentScale = ContentScale.Crop,
      alignment = Alignment.TopCenter,
      colorFilter = characterPortraitColorFilter(preset),
      alpha = if (dimmed) 0.78f else 1.0f,
      modifier =
        Modifier.fillMaxSize()
          .graphicsLayer {
            scaleX = 2.05f
            scaleY = 2.05f
            transformOrigin = TransformOrigin(0.5f, 0.08f)
          },
    )
    // Subtle top rim tint matching each character role accent
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(
                accent.copy(alpha = if (dimmed) 0.10f else 0.22f),
                Color.Transparent,
                Color(0xBB060D0B),
              )
            )
          ),
    )
  }
}

/**
 * Compact dark-glass HUD card framed with subtle gold corner brackets.
 */
@Composable
fun DenzGoldCornerCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 14.dp,
  backgroundColor: Color = Color(0xCC0B1713),
  borderColor: Color = DenzGold.copy(alpha = 0.42f),
  cornerAccentColor: Color = DenzBronzeBright,
  content: @Composable BoxScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  Box(
    modifier =
      modifier
        .clip(shape)
        .background(backgroundColor)
        .drawBehind {
          val cr = cornerRadius.toPx()
          drawRoundRect(
            color = borderColor,
            cornerRadius = CornerRadius(cr, cr),
            style = Stroke(width = 1.dp.toPx()),
          )
        }
        .drawWithContent {
          drawContent()
          val stroke = 2.dp.toPx()
          val arm = 12.dp.toPx()
          val inset = 1.dp.toPx()
          val w = size.width
          val h = size.height
          // Top-left bracket
          drawLine(cornerAccentColor, Offset(inset, inset + arm), Offset(inset, inset), stroke, cap = StrokeCap.Round)
          drawLine(cornerAccentColor, Offset(inset, inset), Offset(inset + arm, inset), stroke, cap = StrokeCap.Round)
          // Top-right bracket
          drawLine(cornerAccentColor, Offset(w - inset - arm, inset), Offset(w - inset, inset), stroke, cap = StrokeCap.Round)
          drawLine(cornerAccentColor, Offset(w - inset, inset), Offset(w - inset, inset + arm), stroke, cap = StrokeCap.Round)
          // Bottom-left bracket
          drawLine(cornerAccentColor, Offset(inset, h - inset - arm), Offset(inset, h - inset), stroke, cap = StrokeCap.Round)
          drawLine(cornerAccentColor, Offset(inset, h - inset), Offset(inset + arm, h - inset), stroke, cap = StrokeCap.Round)
          // Bottom-right bracket
          drawLine(cornerAccentColor, Offset(w - inset - arm, h - inset), Offset(w - inset, h - inset), stroke, cap = StrokeCap.Round)
          drawLine(cornerAccentColor, Offset(w - inset, h - inset), Offset(w - inset, h - inset - arm), stroke, cap = StrokeCap.Round)
        },
    content = content,
  )
}

/**
 * Crisp minimal joystick icon drawn in Canvas for the MODE SIMULASI button.
 */
@Composable
fun MiniJoystickIcon(
  tint: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val stroke = (w * 0.11f).coerceAtLeast(1.2f)
    // Ball head
    drawCircle(color = tint, radius = w * 0.17f, center = Offset(cx, h * 0.28f))
    // Stick
    drawLine(color = tint, start = Offset(cx, h * 0.42f), end = Offset(cx, h * 0.72f), strokeWidth = stroke, cap = StrokeCap.Round)
    // Base dome
    drawRoundRect(
      color = tint,
      topLeft = Offset(w * 0.16f, h * 0.68f),
      size = Size(w * 0.68f, h * 0.20f),
      cornerRadius = CornerRadius(h * 0.08f, h * 0.08f),
    )
  }
}

/**
 * Clean stylized mini QR preview for the KODE SESI & GABUNG card.
 */
@Composable
fun DenzMiniQrPreview(
  seed: String,
  modifier: Modifier = Modifier,
  foreground: Color = Color(0xFFD5E3DA),
  background: Color = Color(0xFF0A1411),
) {
  Canvas(
    modifier =
      modifier
        .clip(RoundedCornerShape(6.dp))
        .background(background),
  ) {
    val grid = 9
    val pad = size.minDimension * 0.1f
    val cell = (size.minDimension - pad * 2f) / grid
    val hash = seed.hashCode()

    fun drawFinder(col: Int, row: Int) {
      drawRect(
        color = foreground,
        topLeft = Offset(pad + col * cell, pad + row * cell),
        size = Size(cell * 3f, cell * 3f),
        style = Stroke(width = (cell * 0.55f).coerceAtLeast(1f)),
      )
      drawRect(
        color = foreground,
        topLeft = Offset(pad + (col + 1) * cell, pad + (row + 1) * cell),
        size = Size(cell, cell),
      )
    }

    drawFinder(0, 0)
    drawFinder(grid - 3, 0)
    drawFinder(0, grid - 3)

    for (r in 0 until grid) {
      for (c in 0 until grid) {
        val inFinder =
          (r < 3 && c < 3) ||
            (r < 3 && c >= grid - 3) ||
            (r >= grid - 3 && c < 3)
        if (inFinder) continue
        val bit = ((hash ushr ((r * 3 + c) % 24)) xor (r * 7 + c * 11)) and 1
        if (bit == 1) {
          drawRect(
            color = foreground,
            topLeft = Offset(pad + c * cell + cell * 0.1f, pad + r * cell + cell * 0.1f),
            size = Size(cell * 0.8f, cell * 0.8f),
          )
        }
      }
    }
  }
}
