package com.example.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.CharacterAppearance
import com.example.domain.model.CharacterGender
import com.example.domain.model.StudioUiState
import com.example.ui.StudioViewModel
import com.example.ui.components.DenzGlassCard
import com.example.ui.studio.BattleArenaScreen
import com.example.ui.theme.DenzDeepSpace
import com.example.ui.theme.DenzElectricPurple
import com.example.ui.theme.DenzNeonCyan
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
  var selectedGender by remember { mutableStateOf(state.participantPlayer.appearance.gender) }
  var selectedArmor by remember { mutableStateOf(state.participantPlayer.appearance.armorStyle) }
  var selectedWeapon by remember { mutableStateOf(state.participantPlayer.appearance.weaponType) }

  LazyColumn(
    modifier = modifier.fillMaxSize().padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DenzGlassCard(borderColor = DenzNeonCyan) {
        Text("DENZ ADVENTURE PLAYER", style = MaterialTheme.typography.headlineMedium, color = DenzNeonCyan)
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
          label = { Text("Kode Sesi Host (Default: ${state.sessionCode})") },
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
      DenzGlassCard(borderColor = DenzElectricPurple) {
        Text("PILIH KARAKTER 3D REALISTIS", style = MaterialTheme.typography.titleLarge, color = DenzElectricPurple)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          CharacterGender.entries.forEach { g ->
            val selected = selectedGender == g
            OutlinedButton(
              onClick = { selectedGender = g },
              border = BorderStroke(1.dp, if (selected) DenzNeonCyan else DenzTextMuted),
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Filled.Person, contentDescription = null, tint = if (selected) DenzNeonCyan else DenzTextSecondary)
              Spacer(Modifier.width(6.dp))
              Text(g.label, color = if (selected) DenzNeonCyan else DenzTextSecondary)
            }
          }
        }

        Spacer(Modifier.height(10.dp))
        Text("Armor & Pakaian", style = MaterialTheme.typography.labelMedium, color = DenzTextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("Aegis Navy", "Crimson Ranger", "Shadow Plate").forEach { armor ->
            val selected = selectedArmor == armor
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (selected) DenzNeonCyan.copy(alpha = 0.2f) else DenzDeepSpace,
              border = BorderStroke(1.dp, if (selected) DenzNeonCyan else DenzTextMuted),
              modifier = Modifier.weight(1f).clickable { selectedArmor = armor },
            ) {
              Text(
                armor,
                style = MaterialTheme.typography.labelSmall,
                color = DenzTextPrimary,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
        }

        Spacer(Modifier.height(10.dp))
        Text("Senjata", style = MaterialTheme.typography.labelMedium, color = DenzTextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("Neon Blade", "Arcane Spear", "Runic Axe").forEach { weapon ->
            val selected = selectedWeapon == weapon
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (selected) DenzElectricPurple.copy(alpha = 0.24f) else DenzDeepSpace,
              border = BorderStroke(1.dp, if (selected) DenzElectricPurple else DenzTextMuted),
              modifier = Modifier.weight(1f).clickable { selectedWeapon = weapon },
            ) {
              Text(
                weapon,
                style = MaterialTheme.typography.labelSmall,
                color = DenzTextPrimary,
                modifier = Modifier.padding(10.dp),
              )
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
                  gender = selectedGender,
                  armorStyle = selectedArmor,
                  weaponType = selectedWeapon,
                  accentHex = if (selectedGender == CharacterGender.FEMALE) "#9D4EDD" else "#00E5FF",
                ),
            )
          },
          colors = ButtonDefaults.buttonColors(containerColor = DenzNeonCyan, contentColor = DenzDeepSpace),
          modifier = Modifier.fillMaxWidth().testTag("btn_join_arena"),
        ) {
          Icon(Icons.Filled.SportsEsports, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Masuk ke Mystic Forest 3D")
        }
      }
    }
  }
}
