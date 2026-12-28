package com.example.ui.studio

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.domain.model.ArenaCharacterPreset
import com.example.engine.ArenaWebAssetResolver
import com.example.ui.components.characterAccentColor
import com.example.ui.components.characterPortraitColorFilter
import com.example.ui.theme.DenzGold
import com.example.ui.theme.SpaceGroteskFontFamily
import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.domain.model.ArenaWeaponType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

object StudioPreviewThumbnailCache {
  var soldierPortrait: ImageBitmap? = null
  private val weaponThumbnails = mutableStateMapOf<String, ImageBitmap>()

  fun getWeaponThumbnail(wireId: String): ImageBitmap? = weaponThumbnails[wireId]

  fun putWeaponThumbnail(wireId: String, bitmap: ImageBitmap) {
    weaponThumbnails[wireId] = bitmap
  }
}

fun resolveWeaponModelAssetPath(context: Context, weapon: ArenaWeaponType): String? {
  if (weapon == ArenaWeaponType.UNARMED) return null
  val folder = "models/weapons/${weapon.wireId}"
  val files = runCatching { context.assets.list(folder) }.getOrNull() ?: return null
  val glb =
    files.firstOrNull { name ->
      name.endsWith(".glb", ignoreCase = true) || name.endsWith(".gltf", ignoreCase = true)
    } ?: return null
  return "$folder/$glb"
}

/**
 * Top Studio character showcase stage layered over bg_studio_forest.jpg.
 *
 * - Always renders the instant Compose Image fallback (with hop/scale bounce, glowing ring,
 *   and character/emote badge when celebrationTrigger fires).
 * - Simultaneously mounts a lightweight transparent Three.js WebView that loads the mapped
 *   .glb character mesh statically (no player/avatar animations).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun StudioCharacterPreviewStage(
  preset: ArenaCharacterPreset,
  celebrationTrigger: Int,
  stageHeight: Dp,
  modifier: Modifier = Modifier,
  activeWeapon: ArenaWeaponType = ArenaWeaponType.PISTOL,
  onCharacterThumbnailReady: (ArenaCharacterPreset, androidx.compose.ui.graphics.ImageBitmap) -> Unit = { _, _ -> },
) {
  val accentColor = characterAccentColor(preset)
  val isPreviewMode = LocalInspectionMode.current
  val latestOnThumbnailReady by androidx.compose.runtime.rememberUpdatedState(onCharacterThumbnailReady)
  val latestPreset by androidx.compose.runtime.rememberUpdatedState(preset)
  val latestActiveWeapon by androidx.compose.runtime.rememberUpdatedState(activeWeapon)

  val hopOffsetDp = remember { Animatable(0f) }
  val bounceScale = remember { Animatable(1f) }
  val ringProgress = remember { Animatable(0f) }
  var showEmoteBadge by remember { mutableStateOf(false) }

  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var webPageLoaded by remember { mutableStateOf(false) }
  var web3DReadyModel by remember { mutableStateOf<String?>(null) }
  var web3DFailed by remember { mutableStateOf(false) }
  var didShowInitialLegacy by remember { mutableStateOf(false) }
  var web3DClipInfoText by remember { mutableStateOf<String?>(null) }
  var web3DR2BadgeText by remember { mutableStateOf<String?>(null) }

  val is3DActiveForPreset = !web3DFailed && web3DReadyModel != null
  val imageFallbackAlpha by animateFloatAsState(
    targetValue = if (is3DActiveForPreset) 0f else 1f,
    animationSpec = tween(durationMillis = 280),
    label = "hero_image_alpha",
  )
  val web3DAlpha by animateFloatAsState(
    targetValue = if (is3DActiveForPreset) 1f else 0f,
    animationSpec = tween(durationMillis = 280),
    label = "hero_3d_alpha",
  )

  // Trigger Compose celebration animation + emote badge on every character selection tap
  LaunchedEffect(celebrationTrigger) {
    if (celebrationTrigger <= 0) return@LaunchedEffect
    showEmoteBadge = true
    launch {
      hopOffsetDp.snapTo(0f)
      hopOffsetDp.animateTo(-18f, tween(130, easing = FastOutSlowInEasing))
      hopOffsetDp.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
    }
    launch {
      bounceScale.snapTo(1f)
      bounceScale.animateTo(1.075f, tween(120, easing = FastOutSlowInEasing))
      bounceScale.animateTo(0.975f, tween(110))
      bounceScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
    }
    launch {
      ringProgress.snapTo(0f)
      ringProgress.animateTo(1f, tween(780, easing = FastOutSlowInEasing))
      ringProgress.snapTo(0f)
    }
    delay(2400L)
    showEmoteBadge = false
  }

  // Forward selected character + celebration trigger to transparent Three.js studio preview
  // Urutan: tampilkan karakter lama (legacy SOLDIER) sebagai frame awal instan, lalu transisikan ke karakter terpilih.
  val context = androidx.compose.ui.platform.LocalContext.current
  LaunchedEffect(webPageLoaded, preset, celebrationTrigger) {
    if (!webPageLoaded || webViewRef == null || web3DFailed) return@LaunchedEffect
    val legacyModel = ArenaCharacterPreset.SOLDIER.modelFileName
    val legacyFallback = ArenaCharacterPreset.SOLDIER.fallbackModelFileName
    val targetModel = preset.modelFileName.ifBlank { legacyModel }
    val targetFallback = preset.fallbackModelFileName.ifBlank { legacyFallback }
    if (!didShowInitialLegacy) {
      didShowInitialLegacy = true
      if (preset != ArenaCharacterPreset.SOLDIER) {
        val legacyJs = buildString {
          append("window.DenzStudioPreview && window.DenzStudioPreview.loadCharacter(")
          append(JSONObject.quote(legacyModel)).append(", ")
          append(JSONObject.quote(legacyFallback)).append(", ")
          append(JSONObject.quote("")).append(", ")
          append(JSONObject.quote(ArenaCharacterPreset.SOLDIER.accentHex)).append(", false)")
        }
        webViewRef?.evaluateJavascript(legacyJs, null)
        delay(180L)
      }
    }

    val js = buildString {
      append("window.DenzStudioPreview && window.DenzStudioPreview.loadCharacter(")
      append(JSONObject.quote(targetModel)).append(", ")
      append(JSONObject.quote(targetFallback)).append(", ")
      append(JSONObject.quote("")).append(", ")
      append(JSONObject.quote(preset.accentHex)).append(", false)")
    }
    webViewRef?.evaluateJavascript(js, null)
  }

  // Auto-equip active weapon into the 3D preview right-hand socket whenever weapon or model changes
  fun dispatchWeaponEquip(view: WebView, weapon: ArenaWeaponType) {
    val assetPath = resolveWeaponModelAssetPath(context, weapon)
    val js = buildString {
      append("window.DenzStudioPreview && window.DenzStudioPreview.setWeapon && window.DenzStudioPreview.setWeapon(")
      append(JSONObject.quote(weapon.wireId)).append(", ")
      append(if (assetPath != null) JSONObject.quote(assetPath) else "null")
      append(")")
    }
    view.evaluateJavascript(js, null)
  }

  LaunchedEffect(webPageLoaded, activeWeapon, web3DReadyModel) {
    val view = webViewRef ?: return@LaunchedEffect
    if (!webPageLoaded || web3DFailed || web3DReadyModel == null) return@LaunchedEffect
    dispatchWeaponEquip(view, activeWeapon)
  }

  // Trigger one-shot offline 2D thumbnail rendering for populated weapon folders (cached, zero per-frame load)
  LaunchedEffect(webPageLoaded) {
    if (!webPageLoaded || webViewRef == null || web3DFailed) return@LaunchedEffect
    val pendingPayload = JSONArray()
    listOf(ArenaWeaponType.PISTOL, ArenaWeaponType.RIFLE, ArenaWeaponType.SHOTGUN).forEach { weapon ->
      if (StudioPreviewThumbnailCache.getWeaponThumbnail(weapon.wireId) == null) {
        val assetPath = resolveWeaponModelAssetPath(context, weapon)
        if (assetPath != null) {
          pendingPayload.put(
            JSONObject().apply {
              put("wireId", weapon.wireId)
              put("modelPath", assetPath)
            }
          )
        }
      }
    }
    if (pendingPayload.length() > 0) {
      webViewRef?.evaluateJavascript(
        "window.DenzStudioPreview && window.DenzStudioPreview.renderWeaponThumbnails && window.DenzStudioPreview.renderWeaponThumbnails($pendingPayload)",
        null,
      )
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      webViewRef?.apply {
        stopLoading()
        destroy()
      }
      webViewRef = null
    }
  }

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .height(stageHeight)
        .testTag("hero_soldier_fixed_stage"),
    contentAlignment = Alignment.BottomCenter,
  ) {
    // Celebration radial glow & expanding ring behind the character
    Canvas(
      modifier = Modifier.fillMaxSize().testTag("studio_celebration_ring"),
    ) {
      val rp = ringProgress.value
      val center = Offset(size.width * 0.5f, size.height * 0.72f)
      val baseR = size.minDimension * 0.24f

      // Soft idle ambient halo tuned to the selected character's accent color
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(accentColor.copy(alpha = if (rp > 0f) 0.26f else 0.12f), Color.Transparent),
            center = center,
            radius = baseR * 1.9f,
          ),
        radius = baseR * 1.9f,
        center = center,
      )

      if (rp > 0.01f && rp < 0.99f) {
        val expandedR = baseR * (0.9f + rp * 1.55f)
        drawCircle(
          color = accentColor.copy(alpha = (1f - rp) * 0.85f),
          radius = expandedR,
          center = center,
          style = Stroke(width = (3.5f - rp * 2.2f).dp.toPx()),
        )
        drawCircle(
          color = DenzGold.copy(alpha = (1f - rp) * 0.65f),
          radius = expandedR * 0.78f,
          center = center,
          style = Stroke(width = 1.6.dp.toPx()),
        )
      }
    }

    // Instant Compose Image preview (always visible before 3D WebGL is ready or as fallback)
    Image(
      painter = painterResource(id = R.drawable.hero_soldier_full),
      contentDescription = "Karakter Utama ${preset.label}",
      contentScale = ContentScale.Fit,
      colorFilter = characterPortraitColorFilter(preset),
      modifier =
        Modifier.fillMaxWidth()
          .height(stageHeight)
          .graphicsLayer {
            translationY = hopOffsetDp.value.dp.toPx()
            scaleX = bounceScale.value
            scaleY = bounceScale.value
            alpha = imageFallbackAlpha
          }
          .testTag("hero_soldier_full_image"),
    )

    // Transparent Three.js GLB preview layered smoothly on top once ready
    if (!isPreviewMode && !web3DFailed) {
      AndroidView(
        modifier =
          Modifier.fillMaxSize()
            .graphicsLayer { alpha = web3DAlpha }
            .testTag("studio_preview_3d_host"),
        factory = { ctx ->
          WebView(ctx).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            settings.mediaPlaybackRequiresUserGesture = false

            webViewClient =
              object : WebViewClient() {
                override fun shouldInterceptRequest(
                  view: WebView?,
                  request: WebResourceRequest?,
                ): WebResourceResponse? = ArenaWebAssetResolver.resolve(ctx, request?.url)

                override fun onPageFinished(view: WebView?, url: String?) {
                  super.onPageFinished(view, url)
                  webPageLoaded = true
                }

                override fun onRenderProcessGone(
                  view: WebView?,
                  detail: android.webkit.RenderProcessGoneDetail?,
                ): Boolean {
                  web3DFailed = true
                  web3DReadyModel = null
                  return true
                }
              }

            addJavascriptInterface(
              object {
                @JavascriptInterface
                fun onPreviewEvent(eventType: String, payloadJson: String) {
                  post {
                    val json = runCatching { JSONObject(payloadJson) }.getOrNull()
                    when (eventType) {
                      "R2_STATUS" -> {
                        val phase = json?.optString("phase").orEmpty()
                        val msg = json?.optString("message").orEmpty()
                        val source = json?.optString("source").orEmpty()
                        val fallbackUsed = json?.optBoolean("fallbackUsed", false) == true
                        val reason = json?.optString("reason").orEmpty()
                        web3DR2BadgeText =
                          when (phase) {
                            "LOADING_REMOTE" -> "R2 LOADING…"
                            "REMOTE_READY" -> "R2 OK"
                            "FALLBACK_LOCAL" -> "FALLBACK Knight"
                            else -> msg.take(28).ifBlank { null }
                          }
                        android.util.Log.d(
                          "DenzStudioPreview",
                          "R2_STATUS phase=$phase source=$source fallbackUsed=$fallbackUsed reason=$reason msg=$msg"
                        )
                      }
                      "READY" -> {
                        web3DFailed = false
                        val readyModel = json?.optString("model").orEmpty().ifBlank { latestPreset.modelFileName }
                        val isKayKit = json?.optBoolean("isKayKit", false) == true
                        val kaykitClipCount = json?.optInt("kaykitClipCount", 0) ?: 0
                        val activeClip = json?.optString("activeClip").orEmpty()
                        val kaykitStatus = json?.optString("kaykitClipStatus").orEmpty()
                        val poseMode = json?.optString("poseMode").orEmpty()
                        val remoteSource = json?.optString("remoteSource").orEmpty()
                        val fallbackUsed = json?.optBoolean("fallbackUsed", false) == true
                        web3DReadyModel = readyModel
                        web3DR2BadgeText =
                          when {
                            remoteSource == "R2_REMOTE" -> "R2 • ${poseMode.ifBlank { "REMOTE_CHAR_IDLE" }}"
                            fallbackUsed -> "FALLBACK • ${poseMode.ifBlank { "KAYKIT_IDLE" }}"
                            else -> null
                          }
                        web3DClipInfoText =
                          if (isKayKit || kaykitClipCount > 0 || remoteSource == "R2_REMOTE") {
                            if (kaykitClipCount > 0) {
                              "$kaykitClipCount klip • ${activeClip.ifBlank { "aktif" }}"
                            } else {
                              "Tidak ada klip tertanam di GLB"
                            }
                          } else {
                            null
                          }
                        android.util.Log.d(
                          "DenzStudioPreview",
                          "READY model=$readyModel poseMode=$poseMode remoteSource=$remoteSource fallbackUsed=$fallbackUsed isKayKit=$isKayKit kaykitClipCount=$kaykitClipCount activeClip=$activeClip kaykitStatus=$kaykitStatus weaponAttached=${json?.optBoolean("weaponAttached", false)} boneFoundName=${json?.optString("boneFoundName", "NONE")} weaponClipCount=${json?.optInt("weaponClipCount", 0)} socketMode=${json?.optString("weaponSocketMode", "NONE")}"
                        )
                        // Immediately flush currently selected weapon (handles Rifle/Pistol already selected at launch)
                        dispatchWeaponEquip(this@apply, latestActiveWeapon)
                      }
                      "WEAPON_EQUIPPED" -> {
                        android.util.Log.d(
                          "DenzStudioPreview",
                          "WEAPON_EQUIPPED type=${json?.optString("weaponType")} source=${json?.optString("source")} weaponAttached=${json?.optBoolean("weaponAttached", false)} boneFoundName=${json?.optString("boneFoundName", "NONE")} weaponClipCount=${json?.optInt("weaponClipCount", 0)} maxDim=${json?.optDouble("worldMaxDim", 0.0)}"
                        )
                      }
                      "THUMBNAIL" -> {
                        val dataUrl = json?.optString("dataUrl").orEmpty()
                        val commaIdx = dataUrl.indexOf(',')
                        if (commaIdx > 0 && commaIdx + 1 < dataUrl.length) {
                          runCatching {
                            val bytes = android.util.Base64.decode(dataUrl.substring(commaIdx + 1), android.util.Base64.DEFAULT)
                            val bmp = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            if (bmp != null) {
                              val img = bmp.asImageBitmap()
                              if (latestPreset == ArenaCharacterPreset.SOLDIER) {
                                StudioPreviewThumbnailCache.soldierPortrait = img
                              }
                              latestOnThumbnailReady(latestPreset, img)
                            }
                          }
                        }
                      }
                      "WEAPON_THUMBNAIL" -> {
                        val wireId = json?.optString("wireId").orEmpty()
                        val dataUrl = json?.optString("dataUrl").orEmpty()
                        val commaIdx = dataUrl.indexOf(',')
                        if (wireId.isNotBlank() && commaIdx > 0 && commaIdx + 1 < dataUrl.length) {
                          runCatching {
                            val bytes = android.util.Base64.decode(dataUrl.substring(commaIdx + 1), android.util.Base64.DEFAULT)
                            val bmp = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            if (bmp != null) {
                              StudioPreviewThumbnailCache.putWeaponThumbnail(wireId, bmp.asImageBitmap())
                            }
                          }
                        }
                      }
                      "ERROR" -> {
                        android.util.Log.w("DenzStudioPreview", "ERROR ${json?.optString("message")}")
                        web3DReadyModel = null
                      }
                    }
                  }
                }
              },
              "AndroidStudioPreviewBridge",
            )
            loadUrl(ArenaWebAssetResolver.STUDIO_PREVIEW_URL)
            webViewRef = this
          }
        },
        update = { wv -> webViewRef = wv },
      )
    }

    // Subtle bottom gradient blend so scrolling controls slide cleanly beneath the hero stage
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(26.dp)
          .align(Alignment.BottomCenter)
          .background(
            Brush.verticalGradient(
              listOf(Color.Transparent, Color(0xA608120F))
            )
          ),
    )

    // Character name & celebration emote badge popped cleanly on tap
    AnimatedVisibility(
      visible = showEmoteBadge,
      enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.85f),
      exit = fadeOut(tween(260)) + scaleOut(targetScale = 0.92f),
      modifier =
        Modifier.align(Alignment.TopCenter)
          .padding(top = 6.dp)
          .testTag("studio_celebration_badge"),
    ) {
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xE0091612),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.9f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(
            modifier = Modifier.size(6.dp).clip(CircleShape).background(accentColor),
          )
          Text(
            text = "${preset.label.uppercase()} • ${preset.celebrationLabel}",
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            softWrap = false,
          )
        }
      }
    }

    // Compact trigger pill to load remote R2 prone_forward.glb on demand (falls back to Knight.glb offline)
    if (!isPreviewMode && webPageLoaded && !web3DFailed) {
      Surface(
        onClick = {
          web3DR2BadgeText = "R2 LOADING…"
          val js = "window.DenzStudioPreview && window.DenzStudioPreview.loadRemoteCharacter && window.DenzStudioPreview.loadRemoteCharacter('prone_forward.glb', ${JSONObject.quote(preset.accentHex)})"
          webViewRef?.evaluateJavascript(js, null)
        },
        shape = RoundedCornerShape(999.dp),
        color = Color(0xB8091612),
        border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.65f)),
        modifier =
          Modifier.align(Alignment.TopEnd)
            .padding(top = 6.dp, end = 6.dp)
            .testTag("studio_preview_r2_button"),
      ) {
        Text(
          text = web3DR2BadgeText ?: "R2: prone_forward",
          fontFamily = SpaceGroteskFontFamily,
          fontSize = 8.sp,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          maxLines = 1,
          softWrap = false,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
    }

    // Tiny subtle mode indicator showing active character & mapped GLB source
    Surface(
      shape = RoundedCornerShape(999.dp),
      color = Color(0xB0091512),
      border = BorderStroke(0.7.dp, accentColor.copy(alpha = 0.55f)),
      modifier =
        Modifier.align(Alignment.BottomEnd)
          .padding(end = 4.dp, bottom = 6.dp)
          .alpha(0.92f)
          .testTag("studio_preview_model_chip"),
    ) {
      Text(
        text =
          if (is3DActiveForPreset) {
            val r2Suffix = web3DR2BadgeText?.let { " • $it" }.orEmpty()
            val clipSuffix = web3DClipInfoText?.let { " • $it" }.orEmpty()
            "${preset.label.uppercase()} • 3D$r2Suffix$clipSuffix"
          } else {
            preset.label.uppercase()
          },
        fontFamily = SpaceGroteskFontFamily,
        fontSize = 7.5.sp,
        fontWeight = FontWeight.Bold,
        color = accentColor,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
      )
    }
  }
}
