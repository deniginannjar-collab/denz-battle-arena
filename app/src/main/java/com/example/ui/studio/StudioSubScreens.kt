package com.example.ui.studio

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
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
import com.example.domain.model.GraphicsQuality
import com.example.domain.model.PlayerConnectionState
import com.example.domain.model.SimCheckStatus
import com.example.domain.model.StudioUiState
import com.example.ui.StudioViewModel
import com.example.ui.components.DenzGlassCard
import com.example.ui.components.DenzStatusChip
import com.example.ui.components.GlbInspectorDialog
import com.example.ui.theme.DenzCrimson
import com.example.ui.theme.DenzDeepSpace
import com.example.ui.theme.DenzElectricPurple
import com.example.ui.theme.DenzEmerald
import com.example.ui.theme.DenzGold
import com.example.ui.theme.DenzNeonCyan
import com.example.ui.theme.DenzTextMuted
import com.example.ui.theme.DenzTextPrimary
import com.example.ui.theme.DenzTextSecondary

@Composable
fun TikTokConnectScreen(
  state: StudioUiState,
  viewModel: StudioViewModel,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize().padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DenzGlassCard(borderColor = DenzCrimson) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("TIKTOK LIVE ADAPTER", style = MaterialTheme.typography.headlineMedium, color = DenzTextPrimary)
          DenzStatusChip(text = state.tikTokStatus.label, color = DenzCrimson)
        }
        Spacer(Modifier.height(8.dp))
        Text(
          "Belum ada kredensial/endpoint TikTok LIVE resmi yang terhubung. Aplikasi tidak memalsukan koneksi LIVE. Gunakan Simulation Mode untuk menguji komentar, gift, dan event arena secara lokal.",
          style = MaterialTheme.typography.bodyMedium,
          color = DenzTextSecondary,
        )
        Spacer(Modifier.height(10.dp))
        Text("Pemisahan Transport:", style = MaterialTheme.typography.labelMedium, color = DenzNeonCyan)
        Text(
          "• Jalur Komentar & Gift: Event Adapter (WebSocket/SSE terautentikasi)\n• Jalur Video Broadcast (RTMP): ${state.rtmpStatus}",
          style = MaterialTheme.typography.bodyMedium,
          color = DenzTextSecondary,
        )
        Spacer(Modifier.height(12.dp))
        Button(
          onClick = { viewModel.toggleSimulation() },
          colors = ButtonDefaults.buttonColors(containerColor = DenzEmerald, contentColor = DenzDeepSpace),
          modifier = Modifier.fillMaxWidth().testTag("tiktok_sim_toggle"),
        ) {
          Icon(Icons.Filled.Science, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(if (state.simulationRunning) "Hentikan Simulation Stream" else "Jalankan Simulation Mode Lokal")
        }
      }
    }
  }
}

@Composable
fun PlayersScreen(
  state: StudioUiState,
  viewModel: StudioViewModel,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize().padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      DenzGlassCard(borderColor = DenzNeonCyan) {
        Text("DAFTAR PEMAIN (${state.allPlayers.size})", style = MaterialTheme.typography.headlineMedium, color = DenzTextPrimary)
        Text(
          "Host adalah pemain aktif di dunia game. Nama pengguna yang belum ditautkan ke akun TikTok terverifikasi ditandai sebagai unverified.",
          style = MaterialTheme.typography.bodyMedium,
          color = DenzTextSecondary,
        )
      }
    }

    items(state.allPlayers, key = { it.id }) { player ->
      val statusColor =
        when (player.connectionState) {
          PlayerConnectionState.ONLINE -> DenzEmerald
          PlayerConnectionState.RECONNECTING -> DenzGold
          PlayerConnectionState.OFFLINE -> DenzCrimson
        }
      DenzGlassCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(player.name, style = MaterialTheme.typography.titleMedium, color = DenzTextPrimary)
              if (player.isHost) DenzStatusChip("HOST", DenzNeonCyan)
              if (player.isDummy) DenzStatusChip("SIM", DenzElectricPurple)
              if (!player.isVerifiedTikTok) DenzStatusChip("UNVERIFIED", DenzTextMuted)
            }
            Spacer(Modifier.height(4.dp))
            Text(
              "Lv ${player.level} • HP ${player.hp}/${player.maxHp} • ${player.appearance.gender.label} • ${player.appearance.weaponType}",
              style = MaterialTheme.typography.bodyMedium,
              color = DenzTextSecondary,
            )
            Text(
              "Pos (${"%.1f".format(player.x)}, ${"%.1f".format(player.z)}) • Region: ${player.region.title}",
              style = MaterialTheme.typography.labelSmall,
              color = DenzTextMuted,
            )
          }

          Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DenzStatusChip(player.connectionState.label, statusColor)
            if (!player.isHost) {
              OutlinedButton(
                onClick = { viewModel.simulateDisconnectReconnect(player.id) },
                border = BorderStroke(1.dp, DenzNeonCyan),
              ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Test Reconnect", tint = DenzNeonCyan)
                Spacer(Modifier.width(4.dp))
                Text("Test Reconnect", color = DenzNeonCyan, style = MaterialTheme.typography.labelSmall)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun GiftControlScreen(
  state: StudioUiState,
  viewModel: StudioViewModel,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize().padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      DenzGlassCard(borderColor = DenzGold) {
        Text("GIFT CONTROL & FAIR PLAY", style = MaterialTheme.typography.headlineMedium, color = DenzTextPrimary)
        Text(
          "Gift memicu event seru di arena, namun pemain gratis tetap dapat memperoleh XP, item, membuka peti, dan menyelesaikan seluruh misi.",
          style = MaterialTheme.typography.bodyMedium,
          color = DenzTextSecondary,
        )
      }
    }

    items(state.giftRules, key = { it.id }) { rule ->
      DenzGlassCard(borderColor = DenzElectricPurple) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(rule.eventType.label, style = MaterialTheme.typography.titleMedium, color = DenzGold)
            Text(rule.eventType.effectSummary, style = MaterialTheme.typography.bodyMedium, color = DenzTextSecondary)
            Spacer(Modifier.height(4.dp))
            Text(
              "Nilai: ${rule.coinThreshold} Koin • Cooldown: ${rule.cooldownSeconds}s",
              style = MaterialTheme.typography.labelMedium,
              color = DenzNeonCyan,
            )
          }
          Switch(
            checked = rule.enabled,
            onCheckedChange = { checked ->
              viewModel.updateGiftRule(rule.id, rule.coinThreshold, rule.cooldownSeconds, checked)
            },
          )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = { viewModel.triggerSimulatedGift(rule.eventType, "HostTest") },
            colors = ButtonDefaults.buttonColors(containerColor = DenzElectricPurple, contentColor = DenzTextPrimary),
            modifier = Modifier.weight(1f).testTag("sim_gift_${rule.id}"),
          ) {
            Text("Simulasikan Gift")
          }
          OutlinedButton(
            onClick = {
              viewModel.updateGiftRule(rule.id, rule.coinThreshold + 10, rule.cooldownSeconds + 5, rule.enabled)
            },
            border = BorderStroke(1.dp, DenzNeonCyan),
          ) {
            Text("+10 Koin / +5s", color = DenzNeonCyan)
          }
        }
      }
    }
  }
}

@Composable
fun LeaderboardScreen(
  state: StudioUiState,
  modifier: Modifier = Modifier,
) {
  val achievers = state.allPlayers.sortedByDescending { it.achievementScore }
  val supporters = state.allPlayers.filter { it.giftPoints > 0 }.sortedByDescending { it.giftPoints }

  LazyColumn(
    modifier = modifier.fillMaxSize().padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DenzGlassCard(borderColor = DenzNeonCyan) {
        Text("PLAYER ACHIEVEMENT LEADERBOARD", style = MaterialTheme.typography.titleLarge, color = DenzNeonCyan)
        Text("Prestasi permainan murni (XP, level, misi) — terpisah dari dukungan gift.", style = MaterialTheme.typography.bodyMedium, color = DenzTextSecondary)
        Spacer(Modifier.height(8.dp))
        achievers.forEachIndexed { idx, p ->
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("#${idx + 1} ${p.name} (Lv ${p.level})", style = MaterialTheme.typography.bodyLarge, color = DenzTextPrimary)
            Text("${p.achievementScore} XP", style = MaterialTheme.typography.labelMedium, color = DenzEmerald)
          }
        }
      }
    }

    item {
      DenzGlassCard(borderColor = DenzGold) {
        Text("SUPPORTER LEADERBOARD", style = MaterialTheme.typography.titleLarge, color = DenzGold)
        Text("Dukungan gift tercatat terpisah dari peringkat prestasi gameplay.", style = MaterialTheme.typography.bodyMedium, color = DenzTextSecondary)
        Spacer(Modifier.height(8.dp))
        if (supporters.isEmpty()) {
          Text("Belum ada gift tercatat. Jalankan Simulation Mode atau Gift Control untuk menguji.", style = MaterialTheme.typography.bodyMedium, color = DenzTextMuted)
        } else {
          supporters.forEachIndexed { idx, p ->
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("#${idx + 1} ${p.name}", style = MaterialTheme.typography.bodyLarge, color = DenzTextPrimary)
              Text("${p.giftPoints} pts", style = MaterialTheme.typography.labelMedium, color = DenzGold)
            }
          }
        }
      }
    }
  }
}

@Composable
fun MatchHistoryScreen(
  state: StudioUiState,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize().padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      DenzGlassCard(borderColor = DenzNeonCyan) {
        Text("MATCH HISTORY", style = MaterialTheme.typography.headlineMedium, color = DenzTextPrimary)
        Text("Riwayat sesi permainan & hasil akhir.", style = MaterialTheme.typography.bodyMedium, color = DenzTextSecondary)
      }
    }
    items(state.matchHistory, key = { it.id }) { item ->
      DenzGlassCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Sesi ${item.sessionCode} • ${item.region.title}", style = MaterialTheme.typography.titleMedium, color = DenzTextPrimary)
          if (item.isSimulated) DenzStatusChip("SIMULATION", DenzEmerald)
        }
        Spacer(Modifier.height(6.dp))
        Text(
          "Durasi: ${item.durationLabel} • Pemain: ${item.playerCount} • Top Player: ${item.topAchiever} • Top Supporter: ${item.topSupporter}",
          style = MaterialTheme.typography.bodyMedium,
          color = DenzTextSecondary,
        )
      }
    }
  }
}

@Composable
fun SettingsScreen(
  state: StudioUiState,
  viewModel: StudioViewModel,
  modifier: Modifier = Modifier,
) {
  var showGlbInspector by remember { mutableStateOf(false) }

  if (showGlbInspector) {
    GlbInspectorDialog(onDismiss = { showGlbInspector = false })
  }

  LazyColumn(
    modifier = modifier.fillMaxSize().padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DenzGlassCard(borderColor = DenzNeonCyan) {
        Text("PENGATURAN GRAFIS & AUDIO", style = MaterialTheme.typography.headlineMedium, color = DenzTextPrimary)
        Spacer(Modifier.height(8.dp))
        Text("Kualitas Grafis 3D", style = MaterialTheme.typography.labelMedium, color = DenzNeonCyan)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          GraphicsQuality.entries.forEach { quality ->
            val selected = state.graphicsQuality == quality
            OutlinedButton(
              onClick = { viewModel.setGraphicsQuality(quality) },
              border = BorderStroke(1.dp, if (selected) DenzNeonCyan else DenzTextMuted),
              modifier = Modifier.weight(1f),
            ) {
              Text(quality.label, color = if (selected) DenzNeonCyan else DenzTextSecondary)
            }
          }
        }

        Spacer(Modifier.height(14.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              if (state.audioMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
              contentDescription = "Audio",
              tint = DenzNeonCyan,
            )
            Spacer(Modifier.width(8.dp))
            Text("Audio Arena (${(state.audioVolume * 100).toInt()}%)", style = MaterialTheme.typography.bodyLarge, color = DenzTextPrimary)
          }
          Switch(checked = !state.audioMuted, onCheckedChange = { viewModel.toggleMute() })
        }
        Slider(
          value = state.audioVolume,
          onValueChange = { viewModel.setAudioVolume(it) },
          colors = SliderDefaults.colors(thumbColor = DenzNeonCyan, activeTrackColor = DenzNeonCyan),
        )
      }
    }

    item {
      DenzGlassCard(borderColor = DenzEmerald) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("SIMULATION VERIFICATION SUITE", style = MaterialTheme.typography.titleLarge, color = DenzEmerald)
            Text("Uji SIM-01 s.d. SIM-14 secara lokal tanpa request eksternal.", style = MaterialTheme.typography.bodyMedium, color = DenzTextSecondary)
          }
          Button(
            onClick = { viewModel.runFullVerificationSuite() },
            colors = ButtonDefaults.buttonColors(containerColor = DenzEmerald, contentColor = DenzDeepSpace),
            modifier = Modifier.testTag("btn_run_sim_suite"),
          ) {
            Text("Uji Semua")
          }
        }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = { viewModel.resetSimulation() }, border = BorderStroke(1.dp, DenzGold)) {
            Text("Reset Simulation", color = DenzGold)
          }
        }
        Spacer(Modifier.height(10.dp))

        state.simVerifications.forEach { item ->
          val iconColor =
            when (item.status) {
              SimCheckStatus.PASS -> DenzEmerald
              SimCheckStatus.FAIL -> DenzCrimson
              SimCheckStatus.PENDING -> DenzTextMuted
            }
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = if (item.status == SimCheckStatus.FAIL) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle,
              contentDescription = item.status.name,
              tint = iconColor,
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("${item.code}: ${item.title}", style = MaterialTheme.typography.labelMedium, color = DenzTextPrimary, fontWeight = FontWeight.Bold)
              Text(item.detail, style = MaterialTheme.typography.labelSmall, color = DenzTextSecondary)
            }
            DenzStatusChip(item.status.name, iconColor)
          }
        }
      }
    }

    item {
      DenzGlassCard(borderColor = DenzGold) {
        Text("INSPEKTOR STRUKTUR .GLB (SEMENTARA)", style = MaterialTheme.typography.titleMedium, color = DenzGold)
        Spacer(Modifier.height(4.dp))
        Text(
          "Baca seluruh file .glb di assets/models/ (daftar animasi + durasi, bone/joint, mesh, material, vertex & triangles) dan salin hasilnya.",
          style = MaterialTheme.typography.bodyMedium,
          color = DenzTextSecondary,
        )
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
          onClick = { showGlbInspector = true },
          border = BorderStroke(1.dp, DenzGold),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_open_glb_inspector_settings"),
        ) {
          Icon(Icons.Filled.DataObject, contentDescription = null, tint = DenzGold)
          Spacer(Modifier.width(8.dp))
          Text("Buka Data Struktur .GLB", color = DenzGold)
        }
      }
    }
  }
}
