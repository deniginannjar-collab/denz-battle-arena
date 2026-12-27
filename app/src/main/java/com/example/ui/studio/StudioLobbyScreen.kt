package com.example.ui.studio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.ArenaCharacterPreset
import com.example.domain.model.PlayerConnectionState
import com.example.domain.model.PlayerEntity
import com.example.domain.model.StudioUiState
import com.example.domain.model.TikTokConnectionStatus
import com.example.domain.model.WorkspaceMode
import com.example.ui.StudioViewModel
import com.example.ui.components.DenzGoldCornerCard
import com.example.ui.components.DenzStatusChip
import com.example.ui.components.characterPortraitColorFilter
import com.example.ui.theme.DenzBronzeBright
import com.example.ui.theme.DenzCrimson
import com.example.ui.theme.DenzDeepSpace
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
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun StudioLobbyScreen(
  state: StudioUiState,
  viewModel: StudioViewModel,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var showRoomSettings by remember { mutableStateOf(false) }

  val lobbyPlayers = state.lobbyPlayers
  val readyCount = state.readyPlayerCount
  val totalCount = lobbyPlayers.size
  val canHostStart = state.workspaceMode == WorkspaceMode.HOST_STUDIO && state.allLobbyPlayersReady

  fun copyRoomCode() {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Denz Arena Room Code", state.sessionCode))
    Toast.makeText(context, "Kode room ${state.sessionCode} disalin", Toast.LENGTH_SHORT).show()
  }

  fun shareInviteLink() {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Denz Arena Invite Link", state.joinUrl))
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(
        Intent.EXTRA_TEXT,
        "Gabung ke DENZ BATTLE ARENA (Mystic Forest)! Kode Room: ${state.sessionCode} • Link: ${state.joinUrl}",
      )
    }
    runCatching {
      context.startActivity(Intent.createChooser(shareIntent, "Bagikan Link Room"))
    }.onFailure {
      Toast.makeText(context, "Tautan & kode ${state.sessionCode} disalin ke clipboard", Toast.LENGTH_SHORT).show()
    }
  }

  if (showRoomSettings) {
    RoomSettingsDialog(
      state = state,
      onSelectCapacity = { viewModel.setRoomCapacity(it) },
      onRegenerateCode = { viewModel.regenerateRoomCode() },
      onReadyAllQueue = { viewModel.setAllQueuePlayersReady(true) },
      onDismiss = { showRoomSettings = false },
    )
  }

  Column(
    modifier = modifier.fillMaxSize().testTag("studio_lobby_screen"),
  ) {
    // Dedicated Top Header Bar: "DENZ BATTLE ARENA - LOBBY PERMAINAN"
    Surface(
      color = Color(0xE007130F),
      border = BorderStroke(0.6.dp, DenzGlassBorder.copy(alpha = 0.45f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = { viewModel.leaveLobby() },
          modifier = Modifier.testTag("btn_lobby_back"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Kembali ke Studio",
            tint = DenzTextPrimary,
          )
        }
        Text(
          text = "DENZ BATTLE ARENA - LOBBY PERMAINAN",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 14.5.sp,
          letterSpacing = 0.3.sp,
          color = DenzTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
      }
    }

    BoxWithConstraints(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentAlignment = Alignment.TopCenter,
    ) {
      val isWide = maxWidth >= 680.dp
      val stageHeight =
        when {
          isWide -> 260.dp
          maxHeight < 660.dp -> 158.dp
          else -> 198.dp
        }

      if (isWide) {
        Row(
          modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Column(
            modifier = Modifier.weight(1.05f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            RoomInfoBannerCard(
              state = state,
              playerCount = totalCount,
              onCopyCode = ::copyRoomCode,
            )
            MysticForestLobbyStage(
              state = state,
              stageHeight = stageHeight,
              onToggleHostReady = { viewModel.togglePlayerReady(state.hostPlayer.id) },
              onTogglePlayerReady = { id -> viewModel.togglePlayerReady(id) },
              onTapEmptySlot = ::shareInviteLink,
              modifier = Modifier.fillMaxWidth().weight(1f),
            )
          }

          Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            LobbyPlayersAndLoadoutCard(
              state = state,
              lobbyPlayers = lobbyPlayers,
              readyCount = readyCount,
              onToggleReady = { id -> viewModel.togglePlayerReady(id) },
              onInvite = ::shareInviteLink,
              onSelectWeapon = { viewModel.setArenaWeapon(it) },
              onCycleWeapon = { avail -> viewModel.cycleAvailableArenaWeapon(avail) },
              modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            LobbyBottomActionRow(
              canHostStart = canHostStart,
              readyCount = readyCount,
              totalCount = totalCount,
              onStartMatch = { viewModel.startMatchFromLobby() },
              onOpenRoomSettings = { showRoomSettings = true },
              onReturn = { viewModel.leaveLobby() },
            )
            LobbyTikTokStatusRow(state = state)
          }
        }
      } else {
        Column(
          modifier = Modifier.fillMaxSize().widthIn(max = 620.dp).padding(horizontal = 10.dp, vertical = 6.dp),
          verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          RoomInfoBannerCard(
            state = state,
            playerCount = totalCount,
            onCopyCode = ::copyRoomCode,
          )

          MysticForestLobbyStage(
            state = state,
            stageHeight = stageHeight,
            onToggleHostReady = { viewModel.togglePlayerReady(state.hostPlayer.id) },
            onTogglePlayerReady = { id -> viewModel.togglePlayerReady(id) },
            onTapEmptySlot = ::shareInviteLink,
            modifier = Modifier.fillMaxWidth(),
          )

          LobbyPlayersAndLoadoutCard(
            state = state,
            lobbyPlayers = lobbyPlayers,
            readyCount = readyCount,
            onToggleReady = { id -> viewModel.togglePlayerReady(id) },
            onInvite = ::shareInviteLink,
            onSelectWeapon = { viewModel.setArenaWeapon(it) },
            onCycleWeapon = { avail -> viewModel.cycleAvailableArenaWeapon(avail) },
            modifier = Modifier.weight(1f).heightIn(min = 165.dp).fillMaxWidth(),
          )

          LobbyBottomActionRow(
            canHostStart = canHostStart,
            readyCount = readyCount,
            totalCount = totalCount,
            onStartMatch = { viewModel.startMatchFromLobby() },
            onOpenRoomSettings = { showRoomSettings = true },
            onReturn = { viewModel.leaveLobby() },
          )

          LobbyTikTokStatusRow(state = state)
        }
      }
    }
  }
}

@Composable
private fun RoomInfoBannerCard(
  state: StudioUiState,
  playerCount: Int,
  onCopyCode: () -> Unit,
) {
  DenzGoldCornerCard(
    cornerRadius = 12.dp,
    backgroundColor = Color(0xCC0A1914),
    borderColor = DenzNeonCyan.copy(alpha = 0.5f),
    cornerAccentColor = DenzBronzeBright,
    modifier = Modifier.fillMaxWidth().testTag("lobby_room_info_card"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          Text(
            text = "KODE ROOM:",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            color = DenzTextPrimary,
            maxLines = 1,
            softWrap = false,
          )
          Text(
            text = state.sessionCode,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            color = DenzGold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.testTag("lobby_room_code_text"),
          )
          Surface(
            shape = RoundedCornerShape(7.dp),
            color = Color(0x66163027),
            border = BorderStroke(1.dp, DenzTextSecondary.copy(alpha = 0.5f)),
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("btn_lobby_copy_code")
                .clickable { onCopyCode() },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = "Salin Kode Room",
                tint = DenzTextPrimary,
                modifier = Modifier.size(12.dp),
              )
              Text(
                text = "SALIN",
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = DenzTextPrimary,
                maxLines = 1,
                softWrap = false,
              )
            }
          }
        }

        Text(
          text = "KAPASITAS: $playerCount / ${state.roomCapacity} PEMAIN",
          fontFamily = SpaceGroteskFontFamily,
          fontSize = 10.5.sp,
          fontWeight = FontWeight.Medium,
          color = DenzTextSecondary,
          maxLines = 1,
          softWrap = false,
          modifier = Modifier.testTag("lobby_capacity_label"),
        )
      }

      Spacer(Modifier.width(8.dp))

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = if (state.allLobbyPlayersReady) "SEMUA SIAP" else "MENUNGGU PEMAIN",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 11.sp,
          color = if (state.allLobbyPlayersReady) DenzEmerald else DenzTextPrimary,
          maxLines = 1,
          softWrap = false,
        )
        Text(
          text = if (state.allLobbyPlayersReady) "(READY)" else "(WAITING)",
          fontFamily = SpaceGroteskFontFamily,
          fontSize = 9.5.sp,
          fontWeight = FontWeight.Medium,
          color = if (state.allLobbyPlayersReady) DenzEmerald else DenzTextSecondary,
          maxLines = 1,
          softWrap = false,
        )
      }
    }
  }
}

@Composable
private fun MysticForestLobbyStage(
  state: StudioUiState,
  stageHeight: androidx.compose.ui.unit.Dp,
  onToggleHostReady: () -> Unit,
  onTogglePlayerReady: (String) -> Unit,
  onTapEmptySlot: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val nonHostPlayers = state.lobbyPlayers.filter { !it.isHost }
  // 4 flanking slots surrounding the center Host pedestal: outer-left, inner-left, inner-right, outer-right
  val slot2OuterLeft = nonHostPlayers.getOrNull(2)
  val slot0InnerLeft = nonHostPlayers.getOrNull(0)
  val slot1InnerRight = nonHostPlayers.getOrNull(1)
  val slot3OuterRight = nonHostPlayers.getOrNull(3)

  Box(
    modifier =
      modifier
        .height(stageHeight)
        .clip(RoundedCornerShape(14.dp))
        .border(1.dp, DenzNeonCyan.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
        .testTag("lobby_arena_stage"),
  ) {
    Image(
      painter = painterResource(id = R.drawable.bg_studio_forest),
      contentDescription = "Arena Mystic Forest",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )

    // Subtle top/bottom vignette to frame silhouettes and glowing rune rings clearly
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(
                Color(0x5506100C),
                Color(0x14081410),
                Color(0x7006100C),
              )
            )
          ),
    )

    // Glowing Mystic Forest ground rune rings (center Host + 4 participant pedestals)
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height

      fun drawRunePedestal(cx: Float, cy: Float, rx: Float, ry: Float, active: Boolean, color: Color) {
        drawOval(
          brush =
            Brush.radialGradient(
              colors =
                if (active) listOf(color.copy(alpha = 0.42f), color.copy(alpha = 0.14f), Color.Transparent)
                else listOf(Color(0x28567E71), Color.Transparent),
              center = Offset(cx, cy),
              radius = rx * 1.4f,
            ),
          topLeft = Offset(cx - rx * 1.3f, cy - ry * 1.3f),
          size = Size(rx * 2.6f, ry * 2.6f),
        )
        drawOval(
          color = if (active) color.copy(alpha = 0.85f) else Color(0x6689A89D),
          topLeft = Offset(cx - rx, cy - ry),
          size = Size(rx * 2f, ry * 2f),
          style =
            if (active) Stroke(width = 2.2f)
            else Stroke(width = 1.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)),
        )
      }

      drawRunePedestal(w * 0.11f, h * 0.67f, w * 0.08f, h * 0.055f, slot2OuterLeft != null, DenzNeonCyan)
      drawRunePedestal(w * 0.29f, h * 0.72f, w * 0.085f, h * 0.06f, slot0InnerLeft != null, DenzNeonCyan)
      drawRunePedestal(w * 0.50f, h * 0.76f, w * 0.125f, h * 0.075f, true, DenzGold)
      drawRunePedestal(w * 0.71f, h * 0.72f, w * 0.085f, h * 0.06f, slot1InnerRight != null, DenzNeonCyan)
      drawRunePedestal(w * 0.89f, h * 0.67f, w * 0.08f, h * 0.055f, slot3OuterRight != null, DenzNeonCyan)
    }

    // Center Host Character Label at top ("SOLDIER")
    Surface(
      shape = RoundedCornerShape(7.dp),
      color = Color(0xD60C1915),
      border = BorderStroke(1.dp, DenzGlassBorder.copy(alpha = 0.8f)),
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
    ) {
      Text(
        text = state.selectedCharacter.label.uppercase(),
        fontFamily = SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        color = DenzTextPrimary,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
      )
    }

    // 5 Pedestal Slots Row aligned across Mystic Forest arena clearing
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 6.dp),
      verticalAlignment = Alignment.Bottom,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      FlankingPedestalSlot(
        slotIndex = 3,
        player = slot2OuterLeft,
        topPad = 24.dp,
        bottomPad = 14.dp,
        onToggleReady = { slot2OuterLeft?.let { onTogglePlayerReady(it.id) } },
        onTapEmpty = onTapEmptySlot,
        modifier = Modifier.weight(0.92f).fillMaxHeight(),
      )
      FlankingPedestalSlot(
        slotIndex = 1,
        player = slot0InnerLeft,
        topPad = 18.dp,
        bottomPad = 6.dp,
        onToggleReady = { slot0InnerLeft?.let { onTogglePlayerReady(it.id) } },
        onTapEmpty = onTapEmptySlot,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      HostCenterPedestalSlot(
        host = state.hostPlayer,
        characterPreset = state.selectedCharacter,
        onToggleReady = onToggleHostReady,
        modifier = Modifier.weight(1.22f).fillMaxHeight(),
      )
      FlankingPedestalSlot(
        slotIndex = 2,
        player = slot1InnerRight,
        topPad = 18.dp,
        bottomPad = 6.dp,
        onToggleReady = { slot1InnerRight?.let { onTogglePlayerReady(it.id) } },
        onTapEmpty = onTapEmptySlot,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      )
      FlankingPedestalSlot(
        slotIndex = 4,
        player = slot3OuterRight,
        topPad = 24.dp,
        bottomPad = 14.dp,
        onToggleReady = { slot3OuterRight?.let { onTogglePlayerReady(it.id) } },
        onTapEmpty = onTapEmptySlot,
        modifier = Modifier.weight(0.92f).fillMaxHeight(),
      )
    }
  }
}

@Composable
private fun HostCenterPedestalSlot(
  host: PlayerEntity,
  characterPreset: ArenaCharacterPreset,
  onToggleReady: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .padding(top = 20.dp)
        .testTag("lobby_stage_slot_host")
        .clickable { onToggleReady() },
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Bottom,
  ) {
    Image(
      painter = painterResource(id = R.drawable.hero_soldier_full),
      contentDescription = "Host ${host.name} (${characterPreset.label})",
      contentScale = ContentScale.Fit,
      colorFilter = characterPortraitColorFilter(characterPreset),
      modifier = Modifier.weight(1f).fillMaxWidth(),
    )
    Surface(
      shape = RoundedCornerShape(7.dp),
      color = Color(0xDF101E19),
      border = BorderStroke(1.dp, if (host.isReady) DenzGold else DenzGold.copy(alpha = 0.65f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.WorkspacePremium,
          contentDescription = "Host",
          tint = DenzGold,
          modifier = Modifier.size(11.dp),
        )
        Text(
          text = "HOST: ${host.name}",
          fontFamily = SpaceGroteskFontFamily,
          fontSize = 8.sp,
          fontWeight = FontWeight.Bold,
          color = DenzBronzeBright,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    Text(
      text = if (host.isReady) "[READY]" else "[BELUM READY]",
      style =
        TextStyle(
          fontFamily = SpaceGroteskFontFamily,
          fontSize = 8.2.sp,
          fontWeight = FontWeight.Bold,
          color = if (host.isReady) DenzEmerald else DenzGold,
          shadow = Shadow(color = Color.Black, offset = Offset(0f, 1f), blurRadius = 4f),
        ),
      maxLines = 1,
      softWrap = false,
    )
  }
}

@Composable
private fun FlankingPedestalSlot(
  slotIndex: Int,
  player: PlayerEntity?,
  topPad: androidx.compose.ui.unit.Dp,
  bottomPad: androidx.compose.ui.unit.Dp,
  onToggleReady: () -> Unit,
  onTapEmpty: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .padding(top = topPad, bottom = bottomPad)
        .testTag("lobby_stage_slot_$slotIndex")
        .clickable { if (player != null) onToggleReady() else onTapEmpty() },
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Bottom,
  ) {
    if (player != null) {
      val tintColor =
        when (player.id.hashCode() and 3) {
          0 -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.85f) })
          1 -> ColorFilter.tint(Color(0x3038BDF8), androidx.compose.ui.graphics.BlendMode.SrcAtop)
          2 -> ColorFilter.tint(Color(0x30D6A962), androidx.compose.ui.graphics.BlendMode.SrcAtop)
          else -> ColorFilter.tint(Color(0x30A855F7), androidx.compose.ui.graphics.BlendMode.SrcAtop)
        }
      Image(
        painter = painterResource(id = R.drawable.hero_soldier_full),
        contentDescription = "Peserta ${player.name}",
        contentScale = ContentScale.Fit,
        colorFilter = tintColor,
        modifier = Modifier.weight(1f).fillMaxWidth().alpha(0.92f),
      )
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color(0xDC0C1814),
        border = BorderStroke(0.8.dp, if (player.isReady) DenzEmerald.copy(alpha = 0.7f) else DenzGlassBorder),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = "PESERTA:",
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 6.2.sp,
            color = DenzTextMuted,
            maxLines = 1,
            softWrap = false,
          )
          Text(
            text = player.name,
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 7.2.sp,
            fontWeight = FontWeight.Bold,
            color = DenzTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      val statusLabel =
        when {
          player.connectionState != PlayerConnectionState.ONLINE -> "[${player.connectionState.label.uppercase()}]"
          player.isReady -> "[READY]"
          else -> "[MENUNGGU]"
        }
      val statusColor =
        when {
          player.connectionState != PlayerConnectionState.ONLINE -> DenzCrimson
          player.isReady -> DenzEmerald
          else -> DenzGold
        }
      Text(
        text = statusLabel,
        style =
          TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 7.6.sp,
            fontWeight = FontWeight.Bold,
            color = statusColor,
            shadow = Shadow(color = Color.Black, offset = Offset(0f, 1f), blurRadius = 3f),
          ),
        maxLines = 1,
        softWrap = false,
      )
    } else {
      // Empty pedestal slot matching remaining capacity (no hardcoded fake player names)
      Box(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
      ) {
        Box(
          modifier =
            Modifier.size(34.dp)
              .clip(CircleShape)
              .background(Color(0x5512261F))
              .border(1.dp, Color(0x6680A699), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "Slot Peserta Kosong",
            tint = Color(0xFFB4CCC2),
            modifier = Modifier.size(16.dp),
          )
        }
      }
      Spacer(Modifier.height(3.dp))
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color(0xAA0C1814),
        border = BorderStroke(0.7.dp, Color(0x66567268)),
      ) {
        Text(
          text = "SLOT KOSONG",
          fontFamily = SpaceGroteskFontFamily,
          fontSize = 6.5.sp,
          fontWeight = FontWeight.Bold,
          color = DenzTextMuted,
          maxLines = 1,
          softWrap = false,
          modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
        )
      }
    }
  }
}

@Composable
private fun LobbyPlayersAndLoadoutCard(
  state: StudioUiState,
  lobbyPlayers: List<PlayerEntity>,
  readyCount: Int,
  onToggleReady: (String) -> Unit,
  onInvite: () -> Unit,
  onSelectWeapon: (com.example.domain.model.ArenaWeaponType) -> Unit,
  onCycleWeapon: (List<com.example.domain.model.ArenaWeaponType>) -> Unit,
  modifier: Modifier = Modifier,
) {
  DenzGoldCornerCard(
    cornerRadius = 14.dp,
    backgroundColor = Color(0xCC091612),
    borderColor = DenzGlassBorder.copy(alpha = 0.72f),
    cornerAccentColor = DenzBronzeBright,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "DAFTAR PEMAIN & STATUS",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 11.5.sp,
          letterSpacing = 0.3.sp,
          color = DenzTextPrimary,
          maxLines = 1,
          softWrap = false,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          DenzStatusChip(
            text = "$readyCount/${lobbyPlayers.size} READY",
            color = if (state.allLobbyPlayersReady) DenzEmerald else DenzGold,
            modifier = Modifier.testTag("lobby_ready_counter"),
          )
        }
      }

      // Bounded Scrollable Player List so rows 5..N scroll cleanly without overlapping LOADOUT SENJATA AKTIF
      LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth().testTag("lobby_player_list"),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        contentPadding = PaddingValues(bottom = 2.dp),
      ) {
        items(lobbyPlayers, key = { it.id }) { player ->
          LobbyPlayerCompactRow(
            player = player,
            onToggleReady = { onToggleReady(player.id) },
          )
        }

        item(key = "invite_spectator_action") {
          Surface(
            shape = RoundedCornerShape(9.dp),
            color = Color(0x4416342A),
            border = BorderStroke(1.dp, DenzGold.copy(alpha = 0.72f)),
            modifier =
              Modifier.fillMaxWidth()
                .height(48.dp)
                .testTag("btn_lobby_invite")
                .clickable { onInvite() },
          ) {
            Row(
              modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Share,
                contentDescription = "Undang Penonton atau Bagikan Link",
                tint = DenzGold,
                modifier = Modifier.size(15.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "+ UNDANG PENONTON / BAGIKAN LINK",
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = DenzBronzeBright,
                maxLines = 1,
                softWrap = false,
              )
            }
          }
        }
      }

      // Separated Loadout Senjata Aktif section (never overlapped by scrolled player rows)
      Column(
        modifier = Modifier.fillMaxWidth().testTag("panel_lobby_weapon_loadout"),
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "LOADOUT SENJATA AKTIF",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 0.3.sp,
            color = DenzTextPrimary,
            maxLines = 1,
            softWrap = false,
          )
          if (state.arenaWeapon == com.example.domain.model.ArenaWeaponType.UNARMED) {
            Text(
              text = "TANGAN KOSONG",
              fontFamily = SpaceGroteskFontFamily,
              fontSize = 8.5.sp,
              fontWeight = FontWeight.Bold,
              color = DenzGold,
            )
          }
        }
        WeaponLoadoutCardsRow(
          activeWeapon = state.arenaWeapon,
          onSelectWeapon = onSelectWeapon,
          onCycleWeapon = onCycleWeapon,
          showCycleButton = false,
          cardHeight = 56.dp,
        )
      }
    }
  }
}

@Composable
private fun LobbyPlayerCompactRow(
  player: PlayerEntity,
  onToggleReady: () -> Unit,
) {
  val isOnline = player.connectionState == PlayerConnectionState.ONLINE
  val statusColor =
    when {
      !isOnline -> DenzCrimson
      player.isReady -> DenzEmerald
      else -> DenzGold
    }
  val roleLabel =
    when {
      player.isHost -> "Host"
      player.isDummy -> "Antrean"
      else -> "Peserta"
    }
  val statusLabel =
    when {
      !isOnline -> player.connectionState.label.uppercase()
      player.isReady -> "READY"
      else -> "MENUNGGU"
    }
  val actionTag = if (player.isHost) "btn_lobby_ready_host" else "btn_lobby_ready_${player.id}"

  Surface(
    shape = RoundedCornerShape(9.dp),
    color = Color(0xCC0D1C17),
    border = BorderStroke(1.dp, statusColor.copy(alpha = if (player.isReady) 0.55f else 0.38f)),
    modifier = Modifier.fillMaxWidth().testTag("lobby_player_row_${player.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f).padding(vertical = 8.dp),
      ) {
        Icon(
          imageVector = if (player.isHost) Icons.Filled.WorkspacePremium else Icons.Filled.Person,
          contentDescription = roleLabel,
          tint = if (player.isHost) DenzGold else DenzTextSecondary,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = "${player.name} ($roleLabel) - ",
          fontFamily = SpaceGroteskFontFamily,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.Medium,
          color = DenzTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false),
        )
        Text(
          text = statusLabel,
          fontFamily = SpaceGroteskFontFamily,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.Bold,
          color = statusColor,
          maxLines = 1,
          softWrap = false,
          modifier = Modifier.testTag("lobby_status_${player.id}"),
        )
      }

      // 48.dp touch target Ready toggle / checkmark button
      IconButton(
        onClick = onToggleReady,
        enabled = isOnline,
        modifier = Modifier.testTag(actionTag),
      ) {
        Icon(
          imageVector = if (player.isReady && isOnline) Icons.Filled.Check else Icons.Filled.HourglassTop,
          contentDescription = if (player.isReady) "Batalkan Ready ${player.name}" else "Tandai Ready ${player.name}",
          tint = statusColor,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun LobbyBottomActionRow(
  canHostStart: Boolean,
  readyCount: Int,
  totalCount: Int,
  onStartMatch: () -> Unit,
  onOpenRoomSettings: () -> Unit,
  onReturn: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Button(
      onClick = onStartMatch,
      enabled = canHostStart,
      shape = RoundedCornerShape(10.dp),
      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = DenzEmerald,
          contentColor = DenzDeepSpace,
          disabledContainerColor = DenzNavyElevated,
          disabledContentColor = DenzTextMuted,
        ),
      modifier = Modifier.weight(1.75f).height(52.dp).testTag("btn_lobby_start_match"),
    ) {
      Icon(
        imageVector = if (canHostStart) Icons.Filled.PlayArrow else Icons.Filled.HourglassTop,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(5.dp))
      Column(horizontalAlignment = Alignment.Start) {
        Text(
          text = "MULAI PERTANDINGAN (START MATCH)",
          fontFamily = SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 9.5.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            if (canHostStart) "Semua Pemain Siap! ($readyCount/$totalCount)"
            else "Menunggu Siap ($readyCount/$totalCount)",
          fontFamily = SpaceGroteskFontFamily,
          fontSize = 8.5.sp,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          softWrap = false,
        )
      }
    }

    OutlinedButton(
      onClick = onOpenRoomSettings,
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, DenzGlassBorder.copy(alpha = 0.8f)),
      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
      modifier = Modifier.weight(0.95f).height(52.dp).testTag("btn_lobby_room_settings"),
    ) {
      Text(
        text = "PENGATURAN\nROOM",
        fontFamily = SpaceGroteskFontFamily,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        color = DenzTextPrimary,
        textAlign = TextAlign.Center,
        lineHeight = 11.sp,
      )
    }

    OutlinedButton(
      onClick = onReturn,
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, DenzGlassBorder.copy(alpha = 0.8f)),
      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
      modifier = Modifier.height(52.dp).testTag("btn_lobby_return"),
    ) {
      Text(
        text = "KEMBALI",
        fontFamily = SpaceGroteskFontFamily,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Bold,
        color = DenzTextPrimary,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

@Composable
private fun LobbyTikTokStatusRow(state: StudioUiState) {
  val isSim = state.tikTokStatus == TikTokConnectionStatus.SIMULATION_ONLY || state.simulationRunning
  val dotColor = if (isSim) DenzGold else DenzTextMuted
  val label =
    when {
      isSim -> "TIKTOK LIVE: SIMULASI LOKAL (OPSIONAL) • Antrean Simulasi: ${state.dummyPlayers.size}"
      else -> "TIKTOK LIVE: BELUM TERHUBUNG (OPSIONAL) • Komentar/gift resmi nonaktif"
    }
  Surface(
    shape = RoundedCornerShape(9.dp),
    color = Color(0xB8081410),
    border = BorderStroke(0.8.dp, DenzGlassBorder.copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth().testTag("lobby_tiktok_status_bar"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      Box(
        modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor),
      )
      Text(
        text = label,
        fontFamily = SpaceGroteskFontFamily,
        fontSize = 9.2.sp,
        color = DenzTextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun RoomSettingsDialog(
  state: StudioUiState,
  onSelectCapacity: (Int) -> Unit,
  onRegenerateCode: () -> Unit,
  onReadyAllQueue: () -> Unit,
  onDismiss: () -> Unit,
) {
  val capacities = listOf(4, 6, 8, 10)
  val hasUnreadySimQueue =
    state.lobbyPlayers.any { it.isDummy && !it.isReady && it.connectionState == PlayerConnectionState.ONLINE }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = DenzNavySurface,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Filled.Settings, contentDescription = null, tint = DenzGold)
        Text("Pengaturan Room Lobby", color = DenzGold, style = MaterialTheme.typography.titleLarge)
      }
    },
    text = {
      Column(
        modifier = Modifier.testTag("dialog_room_settings"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Kapasitas Maksimal Pemain",
          style = MaterialTheme.typography.labelLarge,
          color = DenzTextPrimary,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          capacities.forEach { cap ->
            val selected = state.roomCapacity == cap
            Surface(
              shape = RoundedCornerShape(9.dp),
              color = if (selected) DenzEmerald.copy(alpha = 0.22f) else DenzNavyDark,
              border = BorderStroke(1.dp, if (selected) DenzEmerald else DenzGlassBorder),
              modifier =
                Modifier.weight(1f)
                  .height(48.dp)
                  .testTag("btn_room_cap_$cap")
                  .clickable { onSelectCapacity(cap) },
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = "$cap",
                  fontFamily = SpaceGroteskFontFamily,
                  fontWeight = FontWeight.Bold,
                  color = if (selected) DenzEmerald else DenzTextPrimary,
                )
              }
            }
          }
        }

        OutlinedButton(
          onClick = onRegenerateCode,
          border = BorderStroke(1.dp, DenzGold.copy(alpha = 0.7f)),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_room_regen_code"),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = null, tint = DenzGold, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Buat Kode Room Baru (${state.sessionCode})", color = DenzBronzeBright, maxLines = 1, softWrap = false)
        }

        if (hasUnreadySimQueue) {
          Button(
            onClick = onReadyAllQueue,
            colors = ButtonDefaults.buttonColors(containerColor = DenzEmerald, contentColor = DenzDeepSpace),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_lobby_ready_all_queue"),
          ) {
            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Siapkan Antrean Simulasi", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
