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
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.StudioMenu
import com.example.domain.model.WorkspaceMode
import com.example.ui.StudioViewModel
import com.example.ui.components.DenzBrandHeader
import com.example.ui.components.DenzStudioSidebar
import com.example.ui.components.icon
import com.example.ui.player.PlayerPortalScreen
import com.example.ui.studio.BattleArenaScreen
import com.example.ui.studio.GiftControlScreen
import com.example.ui.studio.LeaderboardScreen
import com.example.ui.studio.MatchHistoryScreen
import com.example.ui.studio.PlayersScreen
import com.example.ui.studio.SettingsScreen
import com.example.ui.studio.StudioDashboardScreen
import com.example.ui.studio.TikTokConnectScreen
import com.example.ui.theme.DenzDeepSpace
import com.example.ui.theme.DenzElectricPurple
import com.example.ui.theme.DenzGlassBorder
import com.example.ui.theme.DenzLiveStudioTheme
import com.example.ui.theme.DenzNavyDark
import com.example.ui.theme.DenzNeonCyan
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

@Composable
fun DenzLiveStudioApp(viewModel: StudioViewModel = viewModel()) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current

  val isArenaActive =
    (state.workspaceMode == WorkspaceMode.HOST_STUDIO && state.currentMenu == StudioMenu.BATTLE_ARENA) ||
      (state.workspaceMode == WorkspaceMode.PLAYER_PORTAL && state.participantJoined)

  // Toggle Android Immersive Fullscreen and orientation when entering/exiting Battle Arena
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
    } else if (state.currentMenu != StudioMenu.DASHBOARD) {
      viewModel.selectMenu(StudioMenu.DASHBOARD)
    }
  }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = DenzDeepSpace,
    contentWindowInsets = if (isArenaActive) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
  ) { innerPadding ->
    Box(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .background(
            Brush.verticalGradient(
              listOf(DenzDeepSpace, DenzNavyDark, DenzDeepSpace)
            )
          )
    ) {
      if (isArenaActive) {
        // Full-bleed Battle Arena / Player 3D view without Studio header or sidebar obstructing play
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
        Column(modifier = Modifier.fillMaxSize()) {
          DenzBrandHeader(
            state = state,
            onSwitchWorkspace = { mode -> viewModel.setWorkspaceMode(mode) },
          )

          if (state.statusBannerMessage != null) {
            Surface(
              color = DenzElectricPurple.copy(alpha = 0.25f),
              border = BorderStroke(1.dp, DenzNeonCyan.copy(alpha = 0.55f)),
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(
                text = state.statusBannerMessage ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = DenzTextPrimary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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
  Surface(
    color = DenzNavyDark.copy(alpha = 0.96f),
    border = BorderStroke(1.dp, DenzGlassBorder.copy(alpha = 0.55f)),
    modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
  ) {
    LazyRow(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      items(StudioMenu.entries) { menu ->
        val selected = menu == currentMenu
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (selected) DenzNeonCyan.copy(alpha = 0.18f) else DenzDeepSpace.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, if (selected) DenzNeonCyan else DenzGlassBorder.copy(alpha = 0.4f)),
          modifier =
            Modifier.height(48.dp)
              .testTag("compact_menu_${menu.name.lowercase()}")
              .clickable { onSelectMenu(menu) },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = menu.icon(),
              contentDescription = menu.label,
              tint = if (selected) DenzNeonCyan else DenzTextSecondary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = menu.shortLabel,
              style = MaterialTheme.typography.labelMedium,
              color = if (selected) DenzNeonCyan else DenzTextSecondary,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            )
          }
        }
      }
    }
  }
}
