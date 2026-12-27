package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.ui.components.IntroVideoOverlay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.SessionStatus
import com.example.domain.model.StudioMenu
import com.example.domain.model.WorkspaceMode
import com.example.ui.StudioViewModel
import com.example.ui.components.DenzBrandHeader
import com.example.ui.components.DenzStudioSidebar
import com.example.ui.components.StudioForestBackgroundSlot
import com.example.ui.components.icon
import com.example.ui.player.PlayerPortalScreen
import com.example.ui.studio.BattleArenaScreen
import com.example.ui.studio.GiftControlScreen
import com.example.ui.studio.LeaderboardScreen
import com.example.ui.studio.MatchHistoryScreen
import com.example.ui.studio.PlayersScreen
import com.example.ui.studio.SettingsScreen
import com.example.ui.studio.StudioDashboardScreen
import com.example.ui.studio.StudioLobbyScreen
import com.example.ui.studio.TikTokConnectScreen
import com.example.ui.theme.DenzBronzeDark
import com.example.ui.theme.DenzDeepSpace
import com.example.ui.theme.DenzEmerald
import com.example.ui.theme.DenzForestGlass
import com.example.ui.theme.DenzGlassBorder
import com.example.ui.theme.DenzGold
import com.example.ui.theme.DenzLiveStudioTheme
import com.example.ui.theme.DenzNavyDark
import com.example.ui.theme.DenzNavySurface
import com.example.ui.theme.DenzTextPrimary
import com.example.ui.theme.DenzTextSecondary

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    WindowCompat.setDecorFitsSystemWindows(window, false)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val lp = window.attributes
      lp.layoutInDisplayCutoutMode =
        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
      window.attributes = lp
    }
    setContent {
      DenzLiveStudioTheme {
        DenzLiveStudioApp()
      }
    }
  }
}

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

private fun isRunningUnderRobolectric(): Boolean =
  Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

@Composable
fun DenzLiveStudioApp(
  viewModel: StudioViewModel = viewModel(),
  showIntroOnLaunch: Boolean = !isRunningUnderRobolectric(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  var showToolsDialog by remember { mutableStateOf(false) }
  var showIntroOverlay by rememberSaveable(showIntroOnLaunch) { mutableStateOf(showIntroOnLaunch) }

  LaunchedEffect(context) {
    viewModel.attachPreferences(context)
  }

  val isArenaActive =
    (state.workspaceMode == WorkspaceMode.HOST_STUDIO && state.currentMenu == StudioMenu.BATTLE_ARENA) ||
      (state.workspaceMode == WorkspaceMode.PLAYER_PORTAL && state.participantJoined && state.sessionStatus != SessionStatus.LOBBY)

  DisposableEffect(isArenaActive) {
    val activity = context.findActivity()
    if (activity != null) {
      val controller = WindowInsetsControllerCompat(activity.window, activity.window.decorView)
      if (isArenaActive) {
        controller.systemBarsBehavior =
          WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
      } else {
        controller.show(WindowInsetsCompat.Type.systemBars())
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
      }
    }
    onDispose { }
  }

  BackHandler(enabled = state.workspaceMode == WorkspaceMode.PLAYER_PORTAL || state.currentMenu != StudioMenu.DASHBOARD) {
    if (state.workspaceMode == WorkspaceMode.PLAYER_PORTAL) {
      viewModel.setWorkspaceMode(WorkspaceMode.HOST_STUDIO)
    } else if (state.currentMenu == StudioMenu.LOBBY) {
      viewModel.leaveLobby()
    } else if (state.currentMenu != StudioMenu.DASHBOARD) {
      viewModel.selectMenu(StudioMenu.DASHBOARD)
    }
  }

  if (showToolsDialog) {
    StudioSecondaryToolsDialog(
      currentMenu = state.currentMenu,
      onSelectMenu = { menu ->
        showToolsDialog = false
        viewModel.selectMenu(menu)
      },
      onDismiss = { showToolsDialog = false },
    )
  }

  val showDashboardForestBg =
    !isArenaActive &&
      state.workspaceMode == WorkspaceMode.HOST_STUDIO &&
      (state.currentMenu == StudioMenu.DASHBOARD || state.currentMenu == StudioMenu.LOBBY)

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = DenzDeepSpace,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
  ) { _ ->
    Box(
      modifier =
        Modifier.fillMaxSize()
          .let { base ->
            if (showDashboardForestBg) base
            else {
              base.background(
                Brush.verticalGradient(
                  listOf(DenzDeepSpace, DenzNavyDark, DenzDeepSpace)
                )
              )
            }
          }
    ) {
      if (showDashboardForestBg) {
        StudioForestBackgroundSlot(
          modifier = Modifier.fillMaxSize().testTag("studio_forest_bg_slot"),
        )
      }

      if (isArenaActive) {
        if (state.workspaceMode == WorkspaceMode.PLAYER_PORTAL) {
          PlayerPortalScreen(
            state = state,
            viewModel = viewModel,
            onExitArena = { viewModel.setWorkspaceMode(WorkspaceMode.HOST_STUDIO) },
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          BattleArenaScreen(
            state = state,
            viewModel = viewModel,
            onExitArena = { viewModel.selectMenu(StudioMenu.DASHBOARD) },
            modifier = Modifier.fillMaxSize(),
          )
        }
      } else {
        Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
          val showBrandHeader =
            !(state.workspaceMode == WorkspaceMode.HOST_STUDIO && state.currentMenu == StudioMenu.LOBBY)
          if (showBrandHeader) {
            DenzBrandHeader(
              state = state,
              onSwitchWorkspace = { mode -> viewModel.setWorkspaceMode(mode) },
              onOpenToolsMenu = { showToolsDialog = true },
            )
          }

          if (state.statusBannerMessage != null) {
            Surface(
              color = DenzBronzeDark.copy(alpha = 0.36f),
              border = BorderStroke(1.dp, DenzGold.copy(alpha = 0.65f)),
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp),
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(
                text = state.statusBannerMessage ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = DenzTextPrimary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              )
            }
          }

          if (state.workspaceMode == WorkspaceMode.PLAYER_PORTAL) {
            PlayerPortalScreen(
              state = state,
              viewModel = viewModel,
              onExitArena = { viewModel.setWorkspaceMode(WorkspaceMode.HOST_STUDIO) },
              modifier = Modifier.weight(1f).fillMaxWidth(),
            )
          } else {
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
              val isWide = maxWidth >= 680.dp
              if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                  DenzStudioSidebar(
                    currentMenu = state.currentMenu,
                    onSelectMenu = { viewModel.selectMenu(it) },
                    modifier = Modifier.fillMaxHeight(),
                  )
                  StudioContentRouter(
                    menu = state.currentMenu,
                    state = state,
                    viewModel = viewModel,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                  )
                }
              } else {
                Column(modifier = Modifier.fillMaxSize()) {
                  StudioContentRouter(
                    menu = state.currentMenu,
                    state = state,
                    viewModel = viewModel,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                  )
                  CompactStudioBottomMenuStrip(
                    currentMenu = state.currentMenu,
                    onSelectMenu = { viewModel.selectMenu(it) },
                  )
                }
              }
            }
          }
        }
      }

      if (showIntroOverlay) {
        IntroVideoOverlay(
          onFinished = { showIntroOverlay = false },
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }
}

@Composable
private fun StudioContentRouter(
  menu: StudioMenu,
  state: com.example.domain.model.StudioUiState,
  viewModel: StudioViewModel,
  modifier: Modifier = Modifier,
) {
  when (menu) {
    StudioMenu.DASHBOARD ->
      StudioDashboardScreen(
        state = state,
        viewModel = viewModel,
        onOpenArena = { viewModel.selectMenu(StudioMenu.BATTLE_ARENA) },
        showBackground = false,
        modifier = modifier,
      )
    StudioMenu.LOBBY ->
      StudioLobbyScreen(
        state = state,
        viewModel = viewModel,
        modifier = modifier,
      )
    StudioMenu.BATTLE_ARENA ->
      BattleArenaScreen(
        state = state,
        viewModel = viewModel,
        onExitArena = { viewModel.selectMenu(StudioMenu.DASHBOARD) },
        modifier = modifier,
      )
    StudioMenu.TIKTOK_CONNECT ->
      TikTokConnectScreen(state = state, viewModel = viewModel, modifier = modifier)
    StudioMenu.PLAYERS ->
      PlayersScreen(state = state, viewModel = viewModel, modifier = modifier)
    StudioMenu.GIFT_CONTROL ->
      GiftControlScreen(state = state, viewModel = viewModel, modifier = modifier)
    StudioMenu.LEADERBOARD ->
      LeaderboardScreen(state = state, modifier = modifier)
    StudioMenu.MATCH_HISTORY ->
      MatchHistoryScreen(state = state, modifier = modifier)
    StudioMenu.SETTINGS ->
      SettingsScreen(state = state, viewModel = viewModel, modifier = modifier)
  }
}

@Composable
private fun CompactStudioBottomMenuStrip(
  currentMenu: StudioMenu,
  onSelectMenu: (StudioMenu) -> Unit,
) {
  val primaryTabs = listOf(
    StudioMenu.DASHBOARD,
    StudioMenu.BATTLE_ARENA,
    StudioMenu.TIKTOK_CONNECT,
    StudioMenu.PLAYERS,
  )

  Surface(
    color = Color(0xEB07110E),
    border = BorderStroke(0.5.dp, DenzGlassBorder.copy(alpha = 0.4f)),
    modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      primaryTabs.forEach { menu ->
        val selected = menu == currentMenu
        Box(
          modifier =
            Modifier.weight(1f)
              .height(60.dp)
              .testTag("compact_menu_${menu.name.lowercase()}")
              .background(
                if (selected) {
                  Brush.verticalGradient(
                    listOf(Color(0x402DE39D), Color(0x142DE39D), Color.Transparent)
                  )
                } else {
                  Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                }
              )
              .clickable { onSelectMenu(menu) },
          contentAlignment = Alignment.Center,
        ) {
          if (selected) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .height(3.dp)
                  .align(Alignment.TopCenter)
                  .background(Color(0xFF39F5AD)),
            )
          }
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = menu.icon(),
              contentDescription = menu.label,
              tint = if (selected) Color(0xFF39F5AD) else Color(0xFF8FA39B),
              modifier = Modifier.size(21.dp),
            )
            Spacer(Modifier.height(3.dp))
            Text(
              text = menu.shortLabel,
              style = MaterialTheme.typography.labelSmall,
              fontSize = 11.sp,
              color = if (selected) Color(0xFF39F5AD) else Color(0xFF8FA39B),
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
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
private fun StudioSecondaryToolsDialog(
  currentMenu: StudioMenu,
  onSelectMenu: (StudioMenu) -> Unit,
  onDismiss: () -> Unit,
) {
  val secondaryMenus = listOf(
    StudioMenu.GIFT_CONTROL,
    StudioMenu.LEADERBOARD,
    StudioMenu.MATCH_HISTORY,
    StudioMenu.SETTINGS,
  )
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = DenzNavySurface,
    title = {
      Text("Menu Studio Lanjutan", color = DenzGold, style = MaterialTheme.typography.titleLarge)
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        secondaryMenus.forEach { menu ->
          val active = menu == currentMenu
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (active) DenzEmerald.copy(alpha = 0.16f) else DenzForestGlass,
            border = BorderStroke(1.dp, if (active) DenzEmerald else DenzGlassBorder),
            modifier =
              Modifier.fillMaxWidth()
                .testTag("tools_menu_${menu.name.lowercase()}")
                .clickable { onSelectMenu(menu) },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = menu.icon(),
                contentDescription = menu.label,
                tint = if (active) DenzEmerald else DenzGold,
                modifier = Modifier.size(20.dp),
              )
              Spacer(Modifier.width(10.dp))
              Text(
                text = menu.label,
                style = MaterialTheme.typography.bodyLarge,
                color = DenzTextPrimary,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Tutup", color = DenzGold)
      }
    },
  )
}
