package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.example.ui.theme.DenzBronzeBright
import com.example.ui.theme.DenzDeepSpace
import com.example.ui.theme.DenzEmerald
import com.example.ui.theme.DenzGold
import com.example.ui.theme.DenzNavyDark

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
 * Background slot for the Studio Dashboard:
 * Automatically loads `res/drawable/bg_studio_forest.*` when present,
 * otherwise renders a clean dark forest gradient ready for the asset drop-in.
 */
@Composable
fun StudioForestBackgroundSlot(modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val forestBgResId = remember(context) {
    context.resources.getIdentifier("bg_studio_forest", "drawable", context.packageName)
  }

  Box(
    modifier =
      modifier.background(
        Brush.verticalGradient(
          listOf(
            Color(0xFF0E2019),
            Color(0xFF142A21),
            Color(0xFF0B1713),
            DenzDeepSpace,
          )
        )
      )
  ) {
    if (forestBgResId != 0) {
      Image(
        painter = painterResource(id = forestBgResId),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      // Subtle ambient radial glow until bg_studio_forest image is added to res/drawable/
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0x2AE2BA78), Color(0x142DE39D), Color.Transparent),
            center = Offset(w * 0.5f, h * 0.22f),
            radius = w * 0.78f,
          ),
          radius = w * 0.78f,
          center = Offset(w * 0.5f, h * 0.22f),
        )
      }
    }

    // Dark glass readability scrim fading smoothly into DenzDeepSpace
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(
                Color(0x55091310),
                Color(0x880B1713),
                DenzNavyDark.copy(alpha = 0.88f),
                DenzDeepSpace,
              )
            )
          )
    )
  }
}
