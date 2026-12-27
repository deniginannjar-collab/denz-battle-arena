package com.example.ui.components

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.util.Log
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.theme.DenzGold
import com.example.ui.theme.DenzTextPrimary
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream

private const val TAG = "DenzIntroVideo"
const val DEFAULT_INTRO_ASSET_PATH = "intro/denz_arena_intro.mp4"

private fun canOpenIntroAsset(context: Context, assetPath: String): Boolean =
  runCatching {
    context.assets.open(assetPath).use { true }
  }.getOrDefault(false)

private fun applyAspectFitTransform(
  textureView: TextureView,
  viewWidth: Int,
  viewHeight: Int,
  videoWidth: Int,
  videoHeight: Int,
) {
  if (viewWidth <= 0 || viewHeight <= 0 || videoWidth <= 0 || videoHeight <= 0) return
  val viewRatio = viewWidth.toFloat() / viewHeight.toFloat()
  val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
  var scaleX = 1f
  var scaleY = 1f
  if (videoRatio > viewRatio) {
    scaleY = viewRatio / videoRatio
  } else {
    scaleX = videoRatio / viewRatio
  }
  val matrix = Matrix()
  matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
  textureView.setTransform(matrix)
}

private fun configureDataSource(
  mediaPlayer: MediaPlayer,
  context: Context,
  assetPath: String,
) {
  try {
    context.assets.openFd(assetPath).use { afd ->
      mediaPlayer.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
      return
    }
  } catch (afdError: Exception) {
    Log.w(TAG, "openFd failed for $assetPath, falling back to cache stream", afdError)
  }

  val cacheFile = File(context.cacheDir, "denz_arena_intro_cache.mp4")
  context.assets.open(assetPath).use { input ->
    FileOutputStream(cacheFile).use { output ->
      input.copyTo(output)
    }
  }
  mediaPlayer.setDataSource(cacheFile.absolutePath)
}

@Composable
fun IntroVideoOverlay(
  onFinished: () -> Unit,
  modifier: Modifier = Modifier,
  assetPath: String = DEFAULT_INTRO_ASSET_PATH,
  fadeOutDurationMs: Int = 550,
) {
  val context = LocalContext.current
  val latestOnFinished by rememberUpdatedState(onFinished)

  val assetExists = remember(context, assetPath) {
    canOpenIntroAsset(context, assetPath)
  }

  var isVideoReady by remember { mutableStateOf(false) }
  var isFadingOut by remember { mutableStateOf(false) }
  var hasCompletedCallback by remember { mutableStateOf(false) }

  val mediaPlayerRef = remember { mutableStateOf<MediaPlayer?>(null) }
  val surfaceRef = remember { mutableStateOf<Surface?>(null) }

  fun releaseMedia() {
    runCatching {
      mediaPlayerRef.value?.apply {
        if (isPlaying) stop()
        reset()
        release()
      }
    }
    mediaPlayerRef.value = null
    runCatching { surfaceRef.value?.release() }
    surfaceRef.value = null
  }

  fun triggerFadeOut() {
    if (!isFadingOut) {
      isFadingOut = true
    }
  }

  // Safe immediate fallback if the intro MP4 asset does not exist or cannot be opened
  LaunchedEffect(assetExists) {
    if (!assetExists) {
      Log.w(TAG, "Intro video asset missing ($assetPath); skipping safely to main menu.")
      if (!hasCompletedCallback) {
        hasCompletedCallback = true
        latestOnFinished()
      }
    }
  }

  // Safety timeout if device decoder fails to invoke onPrepared within 3 seconds
  LaunchedEffect(assetExists, isVideoReady, isFadingOut) {
    if (assetExists && !isVideoReady && !isFadingOut) {
      delay(3000L)
      if (!isVideoReady && !isFadingOut) {
        Log.w(TAG, "Intro video prepare timed out; continuing cleanly to main menu.")
        triggerFadeOut()
      }
    }
  }

  // Smooth fade-out completion then dismiss overlay
  LaunchedEffect(isFadingOut) {
    if (isFadingOut) {
      runCatching {
        if (mediaPlayerRef.value?.isPlaying == true) {
          mediaPlayerRef.value?.pause()
        }
      }
      delay(fadeOutDurationMs.toLong() + 20L)
      releaseMedia()
      if (!hasCompletedCallback) {
        hasCompletedCallback = true
        latestOnFinished()
      }
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      releaseMedia()
    }
  }

  if (!assetExists) {
    return
  }

  val overlayAlpha by animateFloatAsState(
    targetValue = if (isFadingOut) 0f else 1f,
    animationSpec = tween(durationMillis = fadeOutDurationMs),
    label = "introFadeOutAlpha",
  )

  val introDescription = stringResource(id = R.string.intro_video_description)
  val skipLabel = stringResource(id = R.string.skip_intro)
  val brandLabel = stringResource(id = R.string.intro_loading_label)

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .alpha(overlayAlpha)
        .background(Color(0xFF04080C))
        .testTag("intro_video_overlay")
        .semantics { contentDescription = introDescription },
  ) {
    AndroidView(
      modifier = Modifier.fillMaxSize().testTag("intro_video_surface"),
      factory = { viewContext ->
        TextureView(viewContext).apply {
          isOpaque = true
          surfaceTextureListener =
            object : TextureView.SurfaceTextureListener {
              override fun onSurfaceTextureAvailable(
                surfaceTexture: SurfaceTexture,
                width: Int,
                height: Int,
              ) {
                if (isFadingOut) return
                try {
                  releaseMedia()
                  val renderSurface = Surface(surfaceTexture)
                  surfaceRef.value = renderSurface
                  val mp = MediaPlayer()
                  mediaPlayerRef.value = mp
                  configureDataSource(mp, viewContext, assetPath)
                  mp.setSurface(renderSurface)
                  mp.setOnVideoSizeChangedListener { _, vw, vh ->
                    applyAspectFitTransform(this@apply, this@apply.width, this@apply.height, vw, vh)
                  }
                  mp.setOnPreparedListener { prepared ->
                    if (isFadingOut) {
                      releaseMedia()
                      return@setOnPreparedListener
                    }
                    isVideoReady = true
                    applyAspectFitTransform(
                      this@apply,
                      this@apply.width,
                      this@apply.height,
                      prepared.videoWidth,
                      prepared.videoHeight,
                    )
                    runCatching { prepared.start() }
                      .onFailure { err ->
                        Log.e(TAG, "Intro playback start failed", err)
                        triggerFadeOut()
                      }
                  }
                  mp.setOnCompletionListener {
                    triggerFadeOut()
                  }
                  mp.setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "Intro MediaPlayer error what=$what extra=$extra")
                    triggerFadeOut()
                    true
                  }
                  mp.prepareAsync()
                } catch (e: Exception) {
                  Log.e(TAG, "Failed to initialize intro video ($assetPath)", e)
                  triggerFadeOut()
                }
              }

              override fun onSurfaceTextureSizeChanged(
                surfaceTexture: SurfaceTexture,
                width: Int,
                height: Int,
              ) {
                val mp = mediaPlayerRef.value ?: return
                if (isVideoReady) {
                  applyAspectFitTransform(this@apply, width, height, mp.videoWidth, mp.videoHeight)
                }
              }

              override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                releaseMedia()
                return true
              }

              override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
            }
        }
      },
    )

    // Subtle top/bottom vignette scrims so controls stay crisp over bright video frames
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(min = 92.dp)
          .align(Alignment.TopCenter)
          .background(
            Brush.verticalGradient(listOf(Color(0x9904080C), Color.Transparent))
          ),
    )

    Row(
      modifier =
        Modifier.fillMaxWidth()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 16.dp, vertical = 12.dp)
          .align(Alignment.TopCenter),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0x99091318),
        border = BorderStroke(1.dp, DenzGold.copy(alpha = 0.40f)),
      ) {
        Text(
          text = brandLabel,
          fontFamily = SpaceGroteskFontFamily,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.1.sp,
          color = DenzGold,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
      }

      Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xCC0C171C),
        border = BorderStroke(1.2.dp, DenzGold.copy(alpha = 0.85f)),
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .testTag("btn_skip_intro")
            .semantics {
              role = Role.Button
              contentDescription = "$skipLabel intro"
            }
            .clickable(enabled = !isFadingOut) {
              triggerFadeOut()
            },
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Text(
            text = skipLabel,
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = DenzTextPrimary,
          )
          Spacer(Modifier.width(6.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = DenzGold,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}
