package com.example.ui.studio

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ActivityKind
import com.example.domain.model.ArenaCharacterPreset
import com.example.domain.model.ArenaWeaponType
import com.example.domain.model.SessionStatus
import com.example.domain.model.StudioUiState
import com.example.domain.model.TikTokConnectionStatus
import com.example.domain.model.WorldRegion
import com.example.ui.StudioViewModel
import com.example.ui.components.DenzGlassCard
import com.example.ui.components.DenzStatusChip
import com.example.ui.components.StudioForestBackgroundSlot
import com.example.ui.theme.DenzBronzeBright
import com.example.ui.theme.DenzBronzeDark
import com.example.ui.theme.DenzCrimson
import com.example.ui.theme.DenzCrimsonDeep
import com.example.ui.theme.DenzDeepSpace
import com.example.ui.theme.DenzEmerald
import com.example.ui.theme.DenzEmeraldDeep
import com.example.ui.theme.DenzForestGlass
import com.example.ui.theme.DenzGlassBorder
import com.example.ui.theme.DenzGold
import com.example.ui.theme.DenzNavyDark
import com.example.ui.theme.DenzNavyElevated
import com.example.ui.theme.DenzTextMuted
import com.example.ui.theme.DenzTextPrimary
import com.example.ui.theme.DenzTextSecondary

@Composable
fun StudioDashboardScreen(
  state: StudioUiState,
  viewModel: StudioViewModel,
  onOpenArena: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize().background(DenzDeepSpace)) {
    // Background slot: automatically displays res/drawable/bg_studio_forest.* when placed
    StudioForestBackgroundSlot(
      modifier = Modifier.fillMaxSize().testTag("studio_forest_bg_slot"),
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // 1. Hero Studio Banner + 3 Status Chips
      item {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val isCompact = maxWidth < 380.dp
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = DenzForestGlass,
              border = BorderStroke(1.dp, DenzGold.copy(alpha = 0.6f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(
                  text = "PUSAT KENDALI STUDIO / LIVE CONTROL CENTER",
                  style = MaterialTheme.typography.titleMedium,
                  fontSize = if (isCompact) 11.2.sp else 13.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = DenzTextPrimary,
                  maxLines = 1,
                  softWrap = false,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                  text = "Bersama Menjelajah, Bersama Menang!",
                  style = MaterialTheme.typography.bodyMedium,
                  fontSize = if (isCompact) 11.sp else 12.sp,
                  color = DenzGold,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }

            // 3 Compact Status Pills (Pemain, TikTok, Dunia)
            val chipFont = if (isCompact) 8.2.sp else 9.2.sp
            val tikTokValue =
              if (state.tikTokStatus == TikTokConnectionStatus.NOT_CONNECTED) "OFFLINE"
              else "SIMULASI"
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              HeroStatusPill(
                icon = Icons.Filled.Groups,
                prefix = "PEMAIN:",
                value = "${state.onlineCount} AKTIF",
                accent = DenzEmerald,
                fontSize = chipFont,
                modifier = Modifier.weight(0.95f).testTag("status_pill_players"),
              )
              HeroStatusPill(
                icon = Icons.Filled.LiveTv,
                prefix = "TIKTOK:",
                value = tikTokValue,
                accent = DenzCrimson,
                fontSize = chipFont,
                modifier = Modifier.weight(0.98f).testTag("status_pill_tiktok"),
              )
              HeroStatusPill(
                icon = Icons.Filled.Public,
                prefix = "DUNIA:",
                value = "MYSTIC FOREST",
                accent = DenzEmerald,
                fontSize = chipFont,
                modifier = Modifier.weight(1.22f).testTag("status_pill_world"),
              )
            }
          }
        }
      }

      // Clean open space over bg_studio_forest slot
      item {
        Spacer(Modifier.height(34.dp))
      }

      // 2. Panel "PILIH KARAKTER" — minimalist dark-glass slots (no cartoon icons)
      item {
        CharacterSelectorPanel(
          selected = state.selectedCharacter,
          onSelect = { viewModel.selectCharacterPreset(it) },
          onCycle = { viewModel.cycleCharacterPreset(it) },
        )
      }

      // 3. Session & Arena Control Buttons
      item {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val isCompact = maxWidth < 380.dp
          val primaryBtnFont = if (isCompact) 12.sp else 13.sp
          val secondaryBtnFont = if (isCompact) 11.5.sp else 12.5.sp
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = { viewModel.startSession() },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = DenzEmeraldDeep,
                  contentColor = DenzTextPrimary,
                ),
                border = BorderStroke(1.2.dp, DenzEmerald.copy(alpha = 0.85f)),
                modifier = Modifier.weight(1f).height(48.dp).testTag("btn_start_session"),
              ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                  text = "START",
                  fontSize = primaryBtnFont,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  softWrap = false,
                )
              }

              OutlinedButton(
                onClick = { viewModel.pauseSession() },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                  containerColor = DenzBronzeDark.copy(alpha = 0.72f),
                  contentColor = DenzBronzeBright,
                ),
                border = BorderStroke(1.dp, DenzGold.copy(alpha = 0.8f)),
                modifier = Modifier.weight(1f).height(48.dp).testTag("btn_pause_event"),
              ) {
                Icon(Icons.Filled.Pause, contentDescription = null, tint = DenzBronzeBright, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                  text = if (state.sessionStatus == SessionStatus.PAUSED) "RESUME" else "PAUSE",
                  color = DenzBronzeBright,
                  fontSize = primaryBtnFont,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  softWrap = false,
                )
              }

              OutlinedButton(
                onClick = { viewModel.endSession() },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                  containerColor = DenzCrimsonDeep.copy(alpha = 0.82f),
                  contentColor = Color(0xFFFFB4B8),
                ),
                border = BorderStroke(1.dp, DenzCrimson.copy(alpha = 0.85f)),
                modifier = Modifier.weight(1f).height(48.dp).testTag("btn_end_session"),
              ) {
                Icon(Icons.Filled.Stop, contentDescription = null, tint = Color(0xFFFFB4B8), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                  text = "END",
                  color = Color(0xFFFFB4B8),
                  fontSize = primaryBtnFont,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = { viewModel.toggleSimulation() },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = if (state.simulationRunning) DenzEmeraldDeep else DenzNavyElevated.copy(alpha = 0.92f),
                  contentColor = if (state.simulationRunning) DenzEmerald else DenzTextPrimary,
                ),
                border = BorderStroke(1.dp, if (state.simulationRunning) DenzEmerald else DenzGlassBorder),
                modifier = Modifier.weight(1f).height(48.dp).testTag("btn_simulation_toggle"),
              ) {
                Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                  text = if (state.simulationRunning) "STOP SIMULASI" else "MODE SIMULASI",
                  fontSize = secondaryBtnFont,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  softWrap = false,
                )
              }

              Button(
                onClick = onOpenArena,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = DenzNavyElevated.copy(alpha = 0.94f),
                  contentColor = DenzBronzeBright,
                ),
                border = BorderStroke(1.dp, DenzGold.copy(alpha = 0.85f)),
                modifier = Modifier.weight(1f).height(48.dp).testTag("btn_open_arena_3d"),
              ) {
                Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = DenzGold, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                  text = "ARENA 3D",
                  color = DenzTextPrimary,
                  fontSize = secondaryBtnFont,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }
          }
        }
      }

      // 4. Panel "SENJATA AKTIF" — clean text-only modular slots
      item {
        ActiveWeaponPanel(
          activeWeapon = state.arenaWeapon,
          onSelectWeapon = { viewModel.setArenaWeapon(it) },
          onCycleWeapon = { viewModel.cycleArenaWeapon() },
        )
      }

      // 5. Expanded Full-Width Card "HOST AKTIF DI DUNIA" — clean letter initial avatar
      item {
        HostWorldSummaryCard(state = state)
      }

      // 6. Five Open-World Regions Overview
      item {
        DenzGlassCard(borderColor = DenzGold) {
          Text(
            text = "DUNIA PETUALANGAN (OPEN WORLD)",
            style = MaterialTheme.typography.labelSmall,
            color = DenzGold,
            fontWeight = FontWeight.Bold,
          )
          Spacer(Modifier.height(8.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(WorldRegion.entries) { region ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (region.isPlayableNow) DenzNavyElevated else DenzDeepSpace.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, if (region.isPlayableNow) DenzEmerald else DenzGlassBorder),
                modifier =
                  Modifier.width(210.dp)
                    .clickable { if (region.isPlayableNow) onOpenArena() },
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(region.title, style = MaterialTheme.typography.titleMedium, color = DenzTextPrimary)
                    DenzStatusChip(
                      text = if (region.isPlayableNow) "PLAYABLE" else "TAHAP LANJUT",
                      color = if (region.isPlayableNow) DenzEmerald else DenzTextMuted,
                    )
                  }
                  Spacer(Modifier.height(6.dp))
                  Text(
                    region.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DenzTextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }

      // 7. Live Events & Community Activity Feed
      item {
        DenzGlassCard(borderColor = DenzGold) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "AKTIVITAS KOMENTAR, GIFT & EVENT",
              style = MaterialTheme.typography.labelSmall,
              color = DenzGold,
              fontWeight = FontWeight.Bold,
            )
            if (state.simulationRunning) {
              DenzStatusChip(text = "SIMULATED STREAM", color = DenzEmerald)
            }
          }
          Spacer(Modifier.height(8.dp))

          if (state.activeEvents.isNotEmpty()) {
            state.activeEvents.forEach { evt ->
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = DenzBronzeDark.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, DenzGold),
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(evt.title, style = MaterialTheme.typography.titleMedium, color = DenzBronzeBright)
                    Text("Dari ${evt.sourceLabel}", style = MaterialTheme.typography.labelSmall, color = DenzTextSecondary)
                  }
                  DenzStatusChip(text = "${evt.remainingSeconds}s", color = DenzEmerald)
                }
              }
            }
          }

          state.activityFeed.take(8).forEach { act ->
            val badgeColor =
              when (act.kind) {
                ActivityKind.GIFT -> DenzGold
                ActivityKind.COMBAT -> DenzCrimson
                ActivityKind.COMMENT -> DenzEmerald
                ActivityKind.SYSTEM -> DenzEmerald
              }
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              verticalAlignment = Alignment.Top,
            ) {
              DenzStatusChip(text = act.timestampLabel, color = badgeColor)
              Spacer(Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(act.author, style = MaterialTheme.typography.labelMedium, color = DenzTextPrimary, fontWeight = FontWeight.Bold)
                Text(act.message, style = MaterialTheme.typography.bodyMedium, color = DenzTextSecondary)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HeroStatusPill(
  icon: ImageVector,
  prefix: String,
  value: String,
  accent: Color,
  fontSize: TextUnit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(9.dp),
    color = DenzForestGlass,
    border = BorderStroke(1.dp, DenzGlassBorder.copy(alpha = 0.72f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(12.dp),
      )
      Spacer(Modifier.width(4.dp))
      Text(
        text = buildAnnotatedString {
          withStyle(SpanStyle(color = DenzTextSecondary, fontWeight = FontWeight.SemiBold)) {
            append(prefix)
            append(" ")
          }
          withStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold)) {
            append(value)
          }
        },
        fontSize = fontSize,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

@Composable
private fun CharacterSelectorPanel(
  selected: ArenaCharacterPreset,
  onSelect: (ArenaCharacterPreset) -> Unit,
  onCycle: (Int) -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = DenzForestGlass,
    border = BorderStroke(1.dp, DenzGlassBorder.copy(alpha = 0.85f)),
    modifier = Modifier.fillMaxWidth().testTag("panel_select_character"),
  ) {
    Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "PILIH KARAKTER",
          style = MaterialTheme.typography.titleMedium,
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
          color = DenzTextPrimary,
          maxLines = 1,
          softWrap = false,
        )
        Text(
          text = "${selected.label.uppercase()} • AKTIF",
          style = MaterialTheme.typography.labelSmall,
          fontSize = 10.sp,
          color = DenzEmerald,
          maxLines = 1,
          softWrap = false,
        )
      }

      Spacer(Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = { onCycle(-1) },
          modifier = Modifier.testTag("btn_char_prev"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = "Karakter Sebelumnya",
            tint = DenzTextSecondary,
            modifier = Modifier.size(22.dp),
          )
        }

        BoxWithConstraints(modifier = Modifier.weight(1f)) {
          val compactCards = maxWidth < 260.dp
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compactCards) 4.dp else 7.dp),
          ) {
            ArenaCharacterPreset.entries.forEach { preset ->
              val isActive = preset.isAvailable && preset == selected
              Surface(
                shape = RoundedCornerShape(11.dp),
                color = if (isActive) Color(0xFF162B23) else Color(0xAA0A1411),
                border = BorderStroke(
                  width = if (isActive) 1.5.dp else 1.dp,
                  color = if (isActive) DenzBronzeBright else DenzGlassBorder.copy(alpha = 0.45f),
                ),
                modifier =
                  Modifier.weight(1f)
                    .height(70.dp)
                    .testTag("char_card_${preset.name.lowercase()}")
                    .clickable { onSelect(preset) },
              ) {
                Box(
                  modifier =
                    Modifier.fillMaxSize()
                      .background(
                        if (isActive) {
                          Brush.verticalGradient(listOf(Color(0x282DE39D), Color(0x000A1411)))
                        } else {
                          Brush.verticalGradient(listOf(Color(0x14000000), Color(0x00000000)))
                        }
                      )
                      .padding(horizontal = 4.dp, vertical = 6.dp),
                ) {
                  if (isActive) {
                    Box(
                      modifier =
                        Modifier.align(Alignment.TopEnd)
                          .size(16.dp)
                          .clip(CircleShape)
                          .background(DenzEmerald)
                          .testTag("char_check_${preset.name.lowercase()}"),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Aktif",
                        tint = DenzDeepSpace,
                        modifier = Modifier.size(11.dp),
                      )
                    }
                    Box(
                      modifier =
                        Modifier.align(Alignment.Center)
                          .padding(bottom = 12.dp)
                          .size(26.dp)
                          .clip(CircleShape)
                          .background(DenzNavyDark.copy(alpha = 0.85f))
                          .border(1.dp, DenzGold.copy(alpha = 0.7f), CircleShape),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = preset.label.first().toString(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = DenzBronzeBright,
                      )
                    }
                  } else {
                    Column(
                      modifier = Modifier.align(Alignment.Center).padding(bottom = 12.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Slot Kosong",
                        tint = DenzTextMuted,
                        modifier = Modifier.size(16.dp),
                      )
                      Text(
                        text = "Kosong",
                        fontSize = 7.5.sp,
                        color = DenzTextMuted,
                        maxLines = 1,
                        softWrap = false,
                      )
                    }
                  }

                  Text(
                    text = preset.label.uppercase(),
                    fontSize = if (compactCards) 7.5.sp else 8.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isActive) DenzBronzeBright else DenzTextSecondary,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.align(Alignment.BottomCenter),
                  )
                }
              }
            }
          }
        }

        IconButton(
          onClick = { onCycle(+1) },
          modifier = Modifier.testTag("btn_char_next"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Karakter Berikutnya",
            tint = DenzTextSecondary,
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun ActiveWeaponPanel(
  activeWeapon: ArenaWeaponType,
  onSelectWeapon: (ArenaWeaponType) -> Unit,
  onCycleWeapon: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = DenzForestGlass,
    border = BorderStroke(1.dp, DenzGlassBorder.copy(alpha = 0.85f)),
    modifier = Modifier.fillMaxWidth().testTag("panel_active_weapon"),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "SENJATA AKTIF",
          style = MaterialTheme.typography.titleMedium,
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
          color = DenzTextPrimary,
          maxLines = 1,
          softWrap = false,
        )
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = DenzBronzeDark.copy(alpha = 0.55f),
          border = BorderStroke(1.dp, DenzGold.copy(alpha = 0.7f)),
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .testTag("btn_cycle_weapon_panel")
              .clickable { onCycleWeapon() },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Filled.SwapHoriz, contentDescription = "Ganti Senjata", tint = DenzBronzeBright, modifier = Modifier.size(13.dp))
            Text(
              text = "GANTI",
              fontSize = 9.5.sp,
              fontWeight = FontWeight.Bold,
              color = DenzBronzeBright,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }

      Spacer(Modifier.height(8.dp))

      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isCompact = maxWidth < 330.dp
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 8.dp),
        ) {
          ArenaWeaponType.entries.forEach { weapon ->
            val selected = weapon == activeWeapon
            Surface(
              shape = RoundedCornerShape(11.dp),
              color = if (selected) Color(0xFF172C24) else Color(0xAA0A1411),
              border = BorderStroke(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) DenzBronzeBright else DenzGlassBorder.copy(alpha = 0.5f),
              ),
              modifier =
                Modifier.weight(1f)
                  .height(50.dp)
                  .testTag("weapon_card_${weapon.wireId}")
                  .clickable { onSelectWeapon(weapon) },
            ) {
              Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  if (selected) {
                    Box(
                      modifier =
                        Modifier.size(6.dp)
                          .clip(CircleShape)
                          .background(DenzEmerald),
                    )
                    Spacer(Modifier.width(5.dp))
                  }
                  Text(
                    text = weapon.label.uppercase(),
                    fontSize = if (isCompact) 9.sp else 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) DenzBronzeBright else DenzTextSecondary,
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
  }
}

@Composable
private fun HostWorldSummaryCard(
  state: StudioUiState,
) {
  val statusBadgeText =
    when (state.sessionStatus) {
      SessionStatus.IDLE -> "STATUS: READY"
      SessionStatus.ACTIVE -> "STATUS: LIVE"
      SessionStatus.PAUSED -> "STATUS: PAUSED"
    }
  val statusBadgeColor =
    when (state.sessionStatus) {
      SessionStatus.IDLE -> DenzEmerald
      SessionStatus.ACTIVE -> DenzEmerald
      SessionStatus.PAUSED -> DenzGold
    }
  val hostInitial =
    state.hostPlayer.name
      .trimStart('@')
      .firstOrNull()
      ?.uppercaseChar()
      ?.toString()
      ?: "D"

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = DenzForestGlass,
    border = BorderStroke(1.2.dp, DenzGold.copy(alpha = 0.85f)),
    modifier = Modifier.fillMaxWidth().testTag("card_host_active"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "HOST AKTIF DI DUNIA",
          style = MaterialTheme.typography.labelSmall,
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          color = DenzGold,
          maxLines = 1,
          softWrap = false,
        )
        DenzStatusChip(
          text = statusBadgeText,
          color = statusBadgeColor,
          modifier = Modifier.testTag("badge_host_status"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Clean neutral dark profile circle with gold/emerald border & letter initial
        Box(
          modifier =
            Modifier.size(58.dp)
              .clip(CircleShape)
              .background(
                Brush.radialGradient(listOf(Color(0xFF192B24), Color(0xFF0A1411)))
              )
              .border(1.5.dp, DenzBronzeBright, CircleShape)
              .border(3.dp, DenzEmerald.copy(alpha = 0.25f), CircleShape)
              .testTag("host_avatar_initial"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = hostInitial,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = DenzBronzeBright,
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = state.hostPlayer.name,
            style = MaterialTheme.typography.titleMedium,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = DenzTextPrimary,
            maxLines = 1,
            softWrap = false,
          )
          Text(
            text = "Lv ${state.hostPlayer.level} • XP ${state.hostPlayer.xp}",
            style = MaterialTheme.typography.labelMedium,
            fontSize = 12.sp,
            color = DenzBronzeBright,
            maxLines = 1,
            softWrap = false,
          )
          Spacer(Modifier.height(5.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            LinearProgressIndicator(
              progress = { state.hostPlayer.hp.toFloat() / state.hostPlayer.maxHp },
              color = DenzEmerald,
              trackColor = DenzDeepSpace,
              modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(4.dp)),
            )
            Text(
              text = "HP ${state.hostPlayer.hp}/${state.hostPlayer.maxHp}",
              style = MaterialTheme.typography.labelSmall,
              fontSize = 9.5.sp,
              color = DenzTextSecondary,
              maxLines = 1,
              softWrap = false,
            )
          }
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Pos: (${"%.1f".format(state.hostPlayer.x)}, ${"%.1f".format(state.hostPlayer.z)}) • ${state.selectedCharacter.label} / ${state.arenaWeapon.label}",
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = DenzTextMuted,
            maxLines = 1,
            softWrap = false,
          )
        }
      }
    }
  }
}
