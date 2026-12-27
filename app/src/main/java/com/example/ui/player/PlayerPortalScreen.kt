package com.example.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ArenaCharacterPreset
import com.example.domain.model.ArenaWeaponType
import com.example.domain.model.CharacterAppearance
import com.example.domain.model.StudioUiState
import com.example.ui.StudioViewModel
import com.example.ui.components.DenzGlassCard
import com.example.ui.studio.BattleArenaScreen
import com.example.ui.theme.DenzBronzeBright
import com.example.ui.theme.DenzDeepSpace
import com.example.ui.theme.DenzEmerald
import com.example.ui.theme.DenzGlassBorder
import com.example.ui.theme.DenzGold
import com.example.ui.theme.DenzNavyDark
import com.example.ui.theme.DenzTextMuted
import com.example.ui.theme.DenzTextPrimary
import com.example.ui.theme.DenzTextSecondary

import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.domain.model.PlayerConnectionState
import com.example.domain.model.SessionStatus
import com.example.ui.components.DenzStatusChip

@Composable
fun PlayerPortalScreen(
  state: StudioUiState,
  viewModel: StudioViewModel,
  onExitArena: () -> Unit,
  modifier: Modifier = Modifier,
) {
  when {
    !state.participantJoined -> {
      PlayerJoinLobby(state = state, viewModel = viewModel, modifier = modifier)
    }
    state.sessionStatus == SessionStatus.LOBBY -> {
      PlayerLobbyWaitingView(
        state = state,
        viewModel = viewModel,
        onExitLobby = onExitArena,
        modifier = modifier,
      )
    }
    else -> {
      BattleArenaScreen(
        state = state,
        viewModel = viewModel,
        onExitArena = onExitArena,
        isParticipantMode = true,
        modifier = modifier,
      )
    }
  }
}

@Composable
private fun PlayerLobbyWaitingView(
  state: StudioUiState,
  viewModel: StudioViewModel,
  onExitLobby: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val playerReady = state.participantPlayer.isReady
  LazyColumn(
    modifier = modifier.fillMaxSize().padding(14.dp).testTag("player_lobby_waiting_screen"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DenzGlassCard(borderColor = if (playerReady) DenzEmerald else DenzGold) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "LOBBI MATCH • ${state.sessionCode}",
              style = MaterialTheme.typography.titleLarge,
              color = DenzGold,
            )
            Text(
              text = "Menunggu Host (${state.hostPlayer.name}) menekan START MATCH...",
              style = MaterialTheme.typography.bodyMedium,
              color = DenzTextSecondary,
            )
          }
          Spacer(Modifier.width(8.dp))
          DenzStatusChip(
            text = "${state.readyPlayerCount}/${state.lobbyPlayers.size} READY",
            color = if (state.allLobbyPlayersReady) DenzEmerald else DenzGold,
          )
        }

        Spacer(Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = { viewModel.togglePlayerReady(state.participantPlayer.id) },
            colors =
              ButtonDefaults.buttonColors(
                containerColor = if (playerReady) DenzNavyDark else DenzEmerald,
                contentColor = if (playerReady) DenzEmerald else DenzDeepSpace,
              ),
            border = if (playerReady) BorderStroke(1.dp, DenzEmerald) else null,
            modifier =
              Modifier.weight(1f)
                .height(48.dp)
                .minimumInteractiveComponentSize()
                .testTag("btn_player_ready_toggle"),
          ) {
            Icon(
              imageVector = if (playerReady) Icons.Filled.CheckCircle else Icons.Filled.HourglassTop,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = if (playerReady) "BATAL READY" else "SIAP MAIN (READY)",
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              softWrap = false,
            )
          }

          OutlinedButton(
            onClick = onExitLobby,
            border = BorderStroke(1.dp, DenzGlassBorder),
            modifier = Modifier.height(48.dp).minimumInteractiveComponentSize().testTag("btn_player_exit_lobby"),
          ) {
            Text("Studio", color = DenzTextPrimary, maxLines = 1, softWrap = false)
          }
        }
      }
    }

    item {
      DenzGlassCard(borderColor = DenzGlassBorder) {
        Text("DAFTAR PEMAIN DI LOBBI", style = MaterialTheme.typography.titleMedium, color = DenzTextPrimary)
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          state.lobbyPlayers.forEach { p ->
            val online = p.connectionState == PlayerConnectionState.ONLINE
            val chipColor = if (p.isReady && online) DenzEmerald else DenzGold
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = DenzNavyDark,
              border = BorderStroke(1.dp, chipColor.copy(alpha = 0.55f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = if (p.isHost) "${p.name} (HOST)" else p.name,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Bold,
                  color = DenzTextPrimary,
                  modifier = Modifier.weight(1f),
                )
                DenzStatusChip(
                  text = if (p.isReady && online) "READY" else "BELUM READY",
                  color = chipColor,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PlayerJoinLobby(
  state: StudioUiState,
  viewModel: StudioViewModel,
  modifier: Modifier = Modifier,
) {
  var username by remember { mutableStateOf(state.participantPlayer.name) }
  var sessionCode by remember { mutableStateOf(state.sessionCode) }
  var selectedPreset by remember(state.selectedCharacter) { mutableStateOf(state.selectedCharacter) }
  var selectedWeapon by remember(state.arenaWeapon) { mutableStateOf(state.arenaWeapon) }

  LazyColumn(
    modifier = modifier.fillMaxSize().padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DenzGlassCard(borderColor = DenzEmerald) {
        Text("DENZ ADVENTURE PLAYER", style = MaterialTheme.typography.headlineMedium, color = DenzEmerald)
        Text("Join Now & Play Together — Masuk langsung ke Mystic Forest bersama Host.", style = MaterialTheme.typography.bodyMedium, color = DenzTextSecondary)
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
          value = username,
          onValueChange = { username = it },
          label = { Text("Username Pemain") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("player_username_input"),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
          value = sessionCode,
          onValueChange = { sessionCode = it },
          label = { Text("Kode Sesi Host (Dari Bio TikTok)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("player_session_input"),
        )
        Spacer(Modifier.height(6.dp))
        Text(
          "Catatan keamanan: Nama yang diketik sendiri berstatus Unverified hingga ditautkan ke akun resmi.",
          style = MaterialTheme.typography.labelSmall,
          color = DenzTextMuted,
        )
      }
    }

    item {
      DenzGlassCard(borderColor = DenzGold) {
        Text("PILIH KARAKTER & LOADOUT AWAL", style = MaterialTheme.typography.titleLarge, color = DenzGold)
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ArenaCharacterPreset.entries.forEach { preset ->
            val isAvailable = preset.isAvailable
            val selected = isAvailable && selectedPreset == preset
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (selected) DenzEmerald.copy(alpha = 0.2f) else DenzDeepSpace,
              border = BorderStroke(1.2.dp, if (selected) DenzBronzeBright else DenzGlassBorder.copy(alpha = 0.45f)),
              modifier = Modifier.weight(1f).height(64.dp).clickable(enabled = isAvailable) {
                viewModel.selectCharacterPreset(preset)
                selectedPreset = preset
              },
            ) {
              Column(
                modifier = Modifier.fillMaxSize().padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
              ) {
                Icon(
                  imageVector = if (selected) Icons.Filled.Check else Icons.Filled.Add,
                  contentDescription = if (selected) "Aktif" else "Slot Kosong",
                  tint = if (selected) DenzEmerald else DenzTextMuted,
                  modifier = Modifier.size(16.dp),
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    text = preset.label.uppercase(),
                    fontSize = 8.2.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) DenzBronzeBright else DenzTextSecondary,
                    maxLines = 1,
                    softWrap = false,
                  )
                  if (!isAvailable) {
                    Text(
                      text = "KOSONG",
                      fontSize = 6.2.sp,
                      color = DenzTextMuted,
                      maxLines = 1,
                      softWrap = false,
                    )
                  }
                }
              }
            }
          }
        }

        Spacer(Modifier.height(10.dp))
        Text("Senjata Awal", style = MaterialTheme.typography.labelMedium, color = DenzTextSecondary)
        Spacer(Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ArenaWeaponType.entries.forEach { weapon ->
            val selected = selectedWeapon == weapon
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (selected) DenzGold.copy(alpha = 0.22f) else DenzNavyDark,
              border = BorderStroke(1.dp, if (selected) DenzGold else DenzGlassBorder),
              modifier = Modifier.weight(1f).clickable {
                selectedWeapon = weapon
                viewModel.setArenaWeapon(weapon)
              },
            ) {
              Box(
                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = weapon.label.uppercase(),
                  style = MaterialTheme.typography.labelSmall,
                  color = if (selected) DenzBronzeBright else DenzTextPrimary,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }
          }
        }

        Spacer(Modifier.height(14.dp))
        Button(
          onClick = {
            viewModel.joinParticipantSession(
              rawName = username,
              sessionCodeInput = sessionCode,
              appearance =
                CharacterAppearance(
                  gender = selectedPreset.gender,
                  armorStyle = selectedPreset.armorStyle,
                  weaponType = selectedWeapon.label,
                  accentHex = selectedPreset.accentHex,
                ),
            )
          },
          colors = ButtonDefaults.buttonColors(containerColor = DenzEmerald, contentColor = DenzDeepSpace),
          modifier = Modifier.fillMaxWidth().testTag("btn_join_arena"),
        ) {
          Icon(Icons.Filled.SportsEsports, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Masuk ke Mystic Forest 3D", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
      }
    }
  }
}
