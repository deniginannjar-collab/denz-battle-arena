package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.domain.model.CameraMode
import com.example.domain.model.GraphicsQuality
import com.example.domain.model.PlayerEntity
import com.example.domain.model.StudioMenu
import com.example.domain.model.StudioUiState
import com.example.domain.model.WorkspaceMode
import com.example.engine.ArenaWebAssetResolver
import com.example.ui.theme.DenzCrimson
import com.example.ui.theme.DenzDeepSpace
import com.example.ui.theme.DenzElectricPurple
import com.example.ui.theme.DenzEmerald
import com.example.ui.theme.DenzGlassBorder
import com.example.ui.theme.DenzGold
import com.example.ui.theme.DenzNavyDark
import com.example.ui.theme.DenzNavyElevated
import com.example.ui.theme.DenzNavySurface
import com.example.ui.theme.DenzNeonCyan
import com.example.ui.theme.DenzTextMuted
import com.example.ui.theme.DenzTextPrimary
import com.example.ui.theme.DenzTextSecondary
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun DenzGlassCard(
  modifier: Modifier = Modifier,
  borderColor: Color = DenzGlassBorder,
  content: @Composable ColumnScope.() -> Unit,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = DenzNavySurface.copy(alpha = 0.82f),
    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.65f)),
    tonalElevation = 4.dp,
  ) {
    Column(modifier = Modifier.padding(14.dp), content = content)
  }
}

@Composable
fun DenzStatusChip(
  text: String,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = color.copy(alpha = 0.16f),
    border = BorderStroke(1.dp, color.copy(alpha = 0.75f)),
  ) {
    Text(
      text = text,
      color = color,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      softWrap = false,
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
    )
  }
}

fun StudioMenu.icon(): ImageVector =
  when (this) {
    StudioMenu.DASHBOARD -> Icons.Filled.Dashboard
    StudioMenu.LOBBY -> Icons.Filled.Groups
    StudioMenu.BATTLE_ARENA -> Icons.Filled.SportsEsports
    StudioMenu.TIKTOK_CONNECT -> Icons.Filled.LiveTv
    StudioMenu.PLAYERS -> Icons.Filled.Groups
    StudioMenu.GIFT_CONTROL -> Icons.Filled.CardGiftcard
    StudioMenu.LEADERBOARD -> Icons.Filled.EmojiEvents
    StudioMenu.MATCH_HISTORY -> Icons.Filled.History
    StudioMenu.SETTINGS -> Icons.Filled.Settings
  }

@Composable
fun DenzBrandHeader(
  state: StudioUiState,
  onSwitchWorkspace: (WorkspaceMode) -> Unit,
  onOpenToolsMenu: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = Color(0xCC091411),
    border = BorderStroke(0.5.dp, DenzGlassBorder.copy(alpha = 0.4f)),
  ) {
    androidx.compose.foundation.layout.BoxWithConstraints(
      modifier = Modifier.fillMaxWidth(),
    ) {
      val isCompactWidth = maxWidth < 400.dp
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = if (isCompactWidth) 10.dp else 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          StudioCompassBadge(modifier = Modifier.size(if (isCompactWidth) 30.dp else 34.dp))
          Spacer(Modifier.width(if (isCompactWidth) 7.dp else 9.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "DENZ LIVE STUDIO",
              style = MaterialTheme.typography.titleMedium,
              fontSize = if (isCompactWidth) 14.sp else 16.sp,
              letterSpacing = 0.3.sp,
              color = DenzTextPrimary,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              softWrap = false,
            )
            Text(
              text = "DENZ BATTLE ARENA • MYSTIC FOREST",
              fontFamily = com.example.ui.theme.SpaceGroteskFontFamily,
              fontWeight = FontWeight.Medium,
              fontSize = if (isCompactWidth) 7.4.sp else 8.8.sp,
              lineHeight = if (isCompactWidth) 9.5.sp else 11.5.sp,
              letterSpacing = 0.sp,
              color = DenzTextSecondary,
              maxLines = 1,
              softWrap = false,
            )
          }
        }

        Spacer(Modifier.width(6.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(if (isCompactWidth) 5.dp else 7.dp),
        ) {
          val nextMode =
            if (state.workspaceMode == WorkspaceMode.HOST_STUDIO) WorkspaceMode.PLAYER_PORTAL
            else WorkspaceMode.HOST_STUDIO
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xC80D1B17),
            border = BorderStroke(
              1.dp,
              Brush.horizontalGradient(listOf(DenzGold.copy(alpha = 0.85f), DenzEmerald.copy(alpha = 0.65f))),
            ),
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("toggle_workspace_mode")
                .clickable { onSwitchWorkspace(nextMode) },
          ) {
            Text(
              text =
                if (state.workspaceMode == WorkspaceMode.HOST_STUDIO) "PLAYER WEB"
                else "HOST STUDIO",
              fontFamily = com.example.ui.theme.SpaceGroteskFontFamily,
              fontSize = if (isCompactWidth) 8.4.sp else 9.5.sp,
              letterSpacing = 0.2.sp,
              fontWeight = FontWeight.Bold,
              color = DenzTextPrimary,
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.padding(horizontal = if (isCompactWidth) 8.dp else 11.dp, vertical = 6.dp),
            )
          }

          val statusLabel = when (state.sessionStatus) {
            com.example.domain.model.SessionStatus.ACTIVE -> "LIVE"
            com.example.domain.model.SessionStatus.LOBBY -> "LOBBY"
            com.example.domain.model.SessionStatus.PAUSED -> "PAUSED"
            com.example.domain.model.SessionStatus.IDLE -> "STANDBY"
          }
          val statusColor = when (state.sessionStatus) {
            com.example.domain.model.SessionStatus.ACTIVE -> DenzEmerald
            com.example.domain.model.SessionStatus.LOBBY -> DenzNeonCyan
            com.example.domain.model.SessionStatus.PAUSED -> DenzGold
            com.example.domain.model.SessionStatus.IDLE -> Color(0xFFE6C275)
          }
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xC8141A15),
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.72f)),
            modifier = if (onOpenToolsMenu != null && state.workspaceMode == WorkspaceMode.HOST_STUDIO) {
              Modifier.minimumInteractiveComponentSize().clickable { onOpenToolsMenu() }
            } else {
              Modifier
            },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = if (isCompactWidth) 7.dp else 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Box(
                modifier = Modifier.size(6.dp).clip(CircleShape).background(statusColor)
              )
              Text(
                text = statusLabel,
                fontFamily = com.example.ui.theme.SpaceGroteskFontFamily,
                fontSize = if (isCompactWidth) 8.4.sp else 9.5.sp,
                letterSpacing = 0.2.sp,
                fontWeight = FontWeight.Bold,
                color = statusColor,
                maxLines = 1,
                softWrap = false,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun DenzStudioSidebar(
  currentMenu: StudioMenu,
  onSelectMenu: (StudioMenu) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.width(210.dp),
    color = DenzNavyDark.copy(alpha = 0.96f),
    border = BorderStroke(1.dp, DenzGlassBorder.copy(alpha = 0.5f)),
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = "STUDIO NAVIGATION",
        style = MaterialTheme.typography.labelSmall,
        color = DenzTextMuted,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      )
      StudioMenu.entries.filter { it != StudioMenu.LOBBY }.forEach { menu ->
        val selected = menu == currentMenu
        Surface(
          shape = RoundedCornerShape(12.dp),
          color =
            if (selected) DenzEmerald.copy(alpha = 0.16f)
            else Color.Transparent,
          border =
            if (selected) BorderStroke(1.dp, DenzGold.copy(alpha = 0.75f))
            else null,
          modifier =
            Modifier.fillMaxWidth()
              .testTag("menu_${menu.name.lowercase()}")
              .clickable { onSelectMenu(menu) },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = menu.icon(),
              contentDescription = menu.label,
              tint = if (selected) DenzEmerald else DenzTextSecondary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
              text = menu.label,
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
              color = if (selected) DenzTextPrimary else DenzTextSecondary,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }
    }
  }
}

@Composable
fun VirtualJoystick(
  onMove: (Float, Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val maxRadiusPx = remember(density) { with(density) { 36.dp.toPx() } }
  var knobOffset by remember { mutableStateOf(Offset.Zero) }
  var isDragging by remember { mutableStateOf(false) }

  Box(
    modifier =
      modifier
        .size(120.dp)
        .testTag("virtual_joystick")
        .clip(CircleShape)
        .background(Color.Black.copy(alpha = 0.28f))
        .pointerInput(maxRadiusPx) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val activePointerId = down.id
            val center = Offset(size.width / 2f, size.height / 2f)
            isDragging = true

            fun applyPosition(pos: Offset) {
              val delta = pos - center
              val dist = hypot(delta.x, delta.y)
              val clamped =
                if (dist > maxRadiusPx) {
                  Offset(delta.x / dist * maxRadiusPx, delta.y / dist * maxRadiusPx)
                } else {
                  delta
                }
              knobOffset = clamped
              onMove(
                (clamped.x / maxRadiusPx).coerceIn(-1f, 1f),
                (-clamped.y / maxRadiusPx).coerceIn(-1f, 1f),
              )
            }

            applyPosition(down.position)
            down.consume()

            while (true) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull { it.id == activePointerId } ?: break
              if (!change.pressed) {
                change.consume()
                break
              }
              applyPosition(change.position)
              change.consume()
            }

            isDragging = false
            knobOffset = Offset.Zero
            onMove(0f, 0f)
          }
        },
    contentAlignment = Alignment.Center,
  ) {
    // Uploaded joystick base ring has solid artwork in ~75.8% of its 2048x2048 canvas.
    Image(
      painter = painterResource(id = R.drawable.bg_hud_joystick_base),
      contentDescription = "Analog Joystick",
      contentScale = ContentScale.Fit,
      alpha = if (isDragging) 0.96f else 0.78f,
      modifier =
        Modifier.fillMaxSize()
          .graphicsLayer {
            scaleX = 1.32f
            scaleY = 1.32f
          },
    )

    // Tactical glass knob fallback (ic_hud_joystick_knob.png is not yet uploaded to res/drawable/).
    Box(
      modifier =
        Modifier.offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
          .size(44.dp)
          .clip(CircleShape)
          .background(
            Brush.radialGradient(
              listOf(
                Color.White.copy(alpha = if (isDragging) 0.62f else 0.44f),
                Color(0xFF1F2B28).copy(alpha = if (isDragging) 0.72f else 0.56f),
              )
            )
          )
          .border(
            width = if (isDragging) 1.8.dp else 1.2.dp,
            color = if (isDragging) DenzGold.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.72f),
            shape = CircleShape,
          ),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier =
          Modifier.size(10.dp)
            .clip(CircleShape)
            .background(if (isDragging) DenzGold else Color.White.copy(alpha = 0.85f))
      )
    }
  }
}

class ArenaWebController {
  internal var webView: WebView? = null

  fun setJoystick(x: Float, y: Float) {
    eval("window.DenzArena && window.DenzArena.setJoystick($x, $y)")
  }

  fun setCameraDistance(dist: Float) {
    eval("window.DenzArena && window.DenzArena.setCameraDistance($dist)")
  }

  fun triggerAttack() {
    eval("window.DenzArena && window.DenzArena.triggerAttack()")
  }

  fun triggerSkill() {
    eval("window.DenzArena && window.DenzArena.triggerSkill()")
  }

  fun triggerJump() {
    eval("window.DenzArena && window.DenzArena.triggerJump()")
  }

  fun triggerDefend() {
    eval("window.DenzArena && window.DenzArena.triggerDefend()")
  }

  fun triggerInteract() {
    eval("window.DenzArena && window.DenzArena.triggerInteract()")
  }

  fun setWeapon(weaponType: String) {
    val safeType = weaponType.replace("'", "")
    eval("window.DenzArena && window.DenzArena.setWeapon && window.DenzArena.setWeapon('$safeType')")
  }

  fun hideWeapon() {
    eval("window.DenzArena && window.DenzArena.hideWeapon && window.DenzArena.hideWeapon()")
  }

  fun triggerWeaponGameEvent(eventName: String) {
    val safeEvent = eventName.replace("'", "")
    eval("window.DenzArena && window.DenzArena.onGameEvent && window.DenzArena.onGameEvent('$safeEvent')")
  }

  fun triggerEmote() {
    eval("window.DenzArena && window.DenzArena.triggerEmote && window.DenzArena.triggerEmote()")
  }

  fun triggerRevive() {
    eval("window.DenzArena && window.DenzArena.triggerRevive && window.DenzArena.triggerRevive()")
  }

  fun triggerReload() {
    eval("window.DenzArena && window.DenzArena.triggerReload && window.DenzArena.triggerReload()")
  }

  fun triggerGrenade() {
    eval("window.DenzArena && window.DenzArena.triggerGrenade && window.DenzArena.triggerGrenade()")
  }

  fun toggleProne() {
    eval("window.DenzArena && window.DenzArena.toggleProne && window.DenzArena.toggleProne()")
  }

  fun toggleCrouchAim() {
    eval("window.DenzArena && window.DenzArena.toggleCrouchAim && window.DenzArena.toggleCrouchAim()")
  }

  fun setStance(stance: String) {
    val safeStance = stance.replace("'", "")
    eval("window.DenzArena && window.DenzArena.setStance && window.DenzArena.setStance('$safeStance')")
  }

  fun triggerMelee(style: String = "auto") {
    val safeStyle = style.replace("'", "")
    eval("window.DenzArena && window.DenzArena.triggerMelee && window.DenzArena.triggerMelee('$safeStyle')")
  }

  fun reloadArena(url: String = ArenaWebAssetResolver.THREE_BASE_URL) {
    webView?.post {
      webView?.loadUrl(url)
    }
  }

  internal fun eval(script: String) {
    webView?.post {
      webView?.evaluateJavascript(script, null)
    }
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Arena3DWebView(
  state: StudioUiState,
  controller: ArenaWebController,
  onBridgeEvent: (String, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val activePlayer: PlayerEntity =
    if (state.workspaceMode == WorkspaceMode.PLAYER_PORTAL && state.participantJoined) {
      state.participantPlayer
    } else {
      state.hostPlayer
    }

  val remotePlayersJson =
    remember(state.allPlayers, activePlayer.id) {
      val arr = JSONArray()
      state.allPlayers
        .filter { it.id != activePlayer.id }
        .forEach { p ->
          arr.put(
            JSONObject().apply {
              put("id", p.id)
              put("name", p.name)
              put("x", p.x.toDouble())
              put("z", p.z.toDouble())
              put("yaw", p.yaw.toDouble())
              put("gender", p.appearance.gender.name)
              put("accentHex", p.appearance.accentHex)
            }
          )
        }
      arr.toString()
    }

  val worldSyncJson =
    remember(state.arenaSummary, activePlayer.hp, activePlayer.maxHp) {
      JSONObject().apply {
        put("monsterHp", state.arenaSummary.monsterHp)
        put("bossActive", state.arenaSummary.bossActive)
        put("bossHp", state.arenaSummary.bossHp)
        put("portalActive", state.arenaSummary.portalActive)
        put("chestOpenedCount", state.arenaSummary.chestOpenedCount)
        put("hp", activePlayer.hp)
        put("maxHp", activePlayer.maxHp)
        put("isSabotaged", state.arenaSummary.playerSabotaged)
      }.toString()
    }

  val targetUrl = ArenaWebAssetResolver.THREE_BASE_URL

  var pageLoaded by remember { mutableStateOf(false) }
  var webErrorMessage by remember { mutableStateOf<String?>(null) }

  Box(modifier = modifier.fillMaxSize()) {
    AndroidView(
      modifier = Modifier.fillMaxSize().testTag("arena_webview_host"),
      factory = { context ->
        WebView(context).apply {
          layoutParams =
            android.view.ViewGroup.LayoutParams(
              android.view.ViewGroup.LayoutParams.MATCH_PARENT,
              android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            )
          setBackgroundColor(android.graphics.Color.parseColor("#060B1E"))
          setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
          settings.javaScriptEnabled = true
          settings.domStorageEnabled = true
          settings.allowFileAccess = true
          settings.useWideViewPort = true
          settings.loadWithOverviewMode = true
          settings.cacheMode = WebSettings.LOAD_DEFAULT
          isFocusable = true
          isFocusableInTouchMode = true

          addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            val newW = right - left
            val newH = bottom - top
            val oldW = oldRight - oldLeft
            val oldH = oldBottom - oldTop
            if (newW > 0 && newH > 0 && (newW != oldW || newH != oldH)) {
              post {
                evaluateJavascript("window.DenzArena && window.DenzArena.resize && window.DenzArena.resize()", null)
              }
            }
          }

          webChromeClient =
            object : android.webkit.WebChromeClient() {
              override fun onConsoleMessage(consoleMessage: android.webkit.ConsoleMessage): Boolean {
                android.util.Log.d(
                  "DenzArena3D",
                  "${consoleMessage.messageLevel()}: ${consoleMessage.message()} (${consoleMessage.lineNumber()})",
                )
                if (consoleMessage.messageLevel() == android.webkit.ConsoleMessage.MessageLevel.ERROR) {
                  val errMsg = "${consoleMessage.message()} (line ${consoleMessage.lineNumber()})"
                  onBridgeEvent("DIAG", JSONObject().put("message", errMsg).put("error", true).toString())
                }
                return true
              }
            }

          webViewClient =
            object : android.webkit.WebViewClient() {
              override fun shouldInterceptRequest(
                view: WebView?,
                request: android.webkit.WebResourceRequest?,
              ): android.webkit.WebResourceResponse? {
                return ArenaWebAssetResolver.resolve(context, request?.url)
                  ?: super.shouldInterceptRequest(view, request)
              }

              override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                pageLoaded = true
                view?.post {
                  view.requestLayout()
                  view.evaluateJavascript("window.DenzArena && window.DenzArena.resize && window.DenzArena.resize()", null)
                }
              }

              override fun onReceivedError(
                view: WebView?,
                request: android.webkit.WebResourceRequest?,
                error: android.webkit.WebResourceError?,
              ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                  val desc = error?.description?.toString() ?: "Gagal memuat aset 3D"
                  webErrorMessage = "WebView gagal memuat Arena 3D: $desc"
                  onBridgeEvent("DIAG", JSONObject().put("message", webErrorMessage).put("error", true).toString())
                }
              }

              override fun onRenderProcessGone(
                view: WebView?,
                detail: android.webkit.RenderProcessGoneDetail?,
              ): Boolean {
                webErrorMessage = "Renderer WebView terhenti. Ketuk Muat Ulang untuk memulai kembali."
                onBridgeEvent("DIAG", JSONObject().put("message", webErrorMessage).put("error", true).toString())
                return true
              }
            }

          addJavascriptInterface(
            object {
              @JavascriptInterface
              fun onArenaEvent(eventType: String, payloadJson: String) {
                post {
                  if (eventType == "READY") {
                    webErrorMessage = null
                  }
                  onBridgeEvent(eventType, payloadJson)
                }
              }
            },
            "AndroidArenaBridge",
          )
          loadUrl(targetUrl)
          controller.webView = this
        }
      },
      update = { wv ->
        controller.webView = wv
        wv.post {
          wv.evaluateJavascript("window.DenzArena && window.DenzArena.resize && window.DenzArena.resize()", null)
        }
      },
    )

    if (webErrorMessage != null) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = DenzDeepSpace.copy(alpha = 0.94f),
        border = BorderStroke(1.5.dp, DenzCrimson),
        modifier = Modifier.align(Alignment.Center).padding(24.dp).testTag("arena_error_card"),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = webErrorMessage ?: "Terjadi kesalahan rendering 3D",
            color = DenzTextPrimary,
            style = MaterialTheme.typography.bodyMedium,
          )
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = DenzNeonCyan,
            modifier =
              Modifier.testTag("btn_reload_arena")
                .clickable {
                  webErrorMessage = null
                  pageLoaded = false
                  controller.reloadArena(targetUrl)
                },
          ) {
            Text(
              text = "Muat Ulang Arena",
              color = DenzDeepSpace,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
          }
        }
      }
    }
  }

  LaunchedEffect(pageLoaded, state.cameraMode) {
    if (pageLoaded) {
      controller.eval("window.DenzArena && window.DenzArena.setCameraMode('${state.cameraMode.name}')")
    }
  }
  LaunchedEffect(pageLoaded, state.graphicsQuality) {
    if (pageLoaded) {
      controller.eval("window.DenzArena && window.DenzArena.setGraphicsQuality('${state.graphicsQuality.name}')")
    }
  }
  LaunchedEffect(pageLoaded, state.audioVolume, state.audioMuted) {
    if (pageLoaded) {
      controller.eval("window.DenzArena && window.DenzArena.setAudio(${state.audioVolume}, ${state.audioMuted})")
    }
  }
  LaunchedEffect(pageLoaded, activePlayer.name, activePlayer.appearance, state.selectedCharacter) {
    if (pageLoaded) {
      val safeName = activePlayer.name.replace("'", "")
      val modelFile = state.selectedCharacter.modelFileName.ifBlank { "soldier_sf.glb" }.replace("'", "")
      val fallbackFile = state.selectedCharacter.fallbackModelFileName.ifBlank { "hero_male.glb" }.replace("'", "")
      controller.eval(
        "window.DenzArena && window.DenzArena.setPlayerConfig('$safeName', '${activePlayer.appearance.gender.name}', '${activePlayer.appearance.accentHex}', '$modelFile', '$fallbackFile')"
      )
    }
  }
  LaunchedEffect(pageLoaded, remotePlayersJson) {
    if (pageLoaded) {
      controller.eval("window.DenzArena && window.DenzArena.setRemotePlayers(${JSONObject.quote(remotePlayersJson)})")
    }
  }
  LaunchedEffect(pageLoaded, worldSyncJson) {
    if (pageLoaded) {
      controller.eval("window.DenzArena && window.DenzArena.syncWorldState(${JSONObject.quote(worldSyncJson)})")
    }
  }
  LaunchedEffect(pageLoaded, state.arenaWeapon) {
    if (pageLoaded) {
      controller.setWeapon(state.arenaWeapon.wireId)
    }
  }
  LaunchedEffect(pageLoaded, state.stance) {
    if (pageLoaded) {
      controller.setStance(state.stance.wireId)
    }
  }
}
