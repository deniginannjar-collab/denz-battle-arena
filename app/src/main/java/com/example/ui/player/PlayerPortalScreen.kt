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

@Composable
fun PlayerPortalScreen(
  state: StudioUiState,
  viewModel: StudioViewModel,
  onExitArena: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (!state.participantJoined) {
    PlayerJoinLobby(state = state, viewModel = viewModel, modifier = modifier)
  } else {
    BattleArenaScreen(
      state = state,
      viewModel = viewModel,
      onExitArena = onExitArena,
      isParticipantMode = true,
      modifier = modifier,
    )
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
