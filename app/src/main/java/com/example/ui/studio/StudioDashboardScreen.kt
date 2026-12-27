package com.example.ui.studio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.ActivityKind
import com.example.domain.model.ArenaCharacterPreset
import com.example.domain.model.ArenaWeaponType
import com.example.domain.model.SessionStatus
import com.example.domain.model.StudioMenu
import com.example.domain.model.StudioUiState
import com.example.domain.model.TikTokConnectionStatus
import com.example.domain.model.WorldRegion
import com.example.ui.StudioViewModel
import com.example.ui.components.DenzGlassCard
import com.example.ui.components.DenzGoldCornerCard
import com.example.ui.components.DenzMiniQrPreview
import com.example.ui.components.DenzStatusChip
import com.example.ui.components.MiniJoystickIcon
import com.example.ui.components.SoldierBustPortrait
import com.example.ui.components.StudioForestBackgroundSlot
import com.example.ui.components.icon
import com.example.ui.theme.DenzBronzeBright
import com.example.ui.theme.DenzCrimson
import com.example.ui.theme.DenzDeepSpace
import com.example.ui.theme.DenzEmerald
import com.example.ui.theme.DenzGlassBorder
import com.example.ui.theme.DenzGold
import com.example.ui.theme.DenzNavyElevated
import com.example.ui.theme.DenzTextMuted
import com.example.ui.theme.DenzTextPrimary
import com.example.ui.theme.DenzTextSecondary
import com.example.ui.theme.SpaceGroteskFontFamily

private val StatusCyanAccent = Color(0xFF4FD8F7)
private val StatusCoralAccent = Color(0xFFFF6B72)

@Composable
fun StudioDashboardScreen(
  state: StudioUiState,
  viewModel: StudioViewModel,
  onOpenArena: () -> Unit,
  showBackground: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current

  BoxWithConstraints(
    modifier =
      modifier.fillMaxSize().let { base ->
        if (showBackground) base.background(DenzDeepSpace) else base
      }
  ) {
    val dashboardHeight = maxHeight
    if (showBackground) {
      StudioForestBackgroundSlot(
        modifier = Modifier.fillMaxSize().testTag("studio_forest_bg_slot"),
      )
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize().testTag("studio_dashboard_list"),
      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      // 1. Banner + 3 Status Pills
      item {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val isCompact = maxWidth < 380.dp
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = Color(0xC20C1814),
              border = BorderStroke(1.dp, DenzGlassBorder.copy(alpha = 0.58f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)) {
                Text(
                  text = "PUSAT KENDALI STUDIO / LIVE CONTROL CENTER",
                  style = MaterialTheme.typography.titleMedium,
                  fontSize = if (isCompact) 11.sp else 13.sp,
                  fontWeight = FontWeight.Bold,
                  color = DenzTextPrimary,
                  maxLines = 1,
                  softWrap = false,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                  text = "Bersama Menjelajah, Bersama Menang!",
                  fontFamily = SpaceGroteskFontFamily,
                  fontWeight = FontWeight.Medium,
                  fontSize = if (isCompact) 10.5.sp else 12.sp,
                  color = DenzGold,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }

            // 3 Horizontal Status Pills: Pemain, TikTok, Dunia
            val chipFont = if (isCompact) 6.8.sp else 8.4.sp
            val tikTokValue =
              if (state.tikTokStatus == TikTokConnectionStatus.NOT_CONNECTED) "DISCONNECTED"
              else "SIMULASI"
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              HeroStatusPill(
                icon = Icons.Filled.Person,
                prefix = "PEMAIN:",
                value = "${state.onlineCount} AKTIF",
                accent = StatusCyanAccent,
                fontSize = chipFont,
                modifier = Modifier.weight(0.92f).testTag("status_pill_players"),
              )
              HeroStatusPill(
                icon = Icons.Filled.MusicNote,
                prefix = "TIKTOK:",
                value = tikTokValue,
                accent = StatusCoralAccent,
                fontSize = chipFont,
                modifier = Modifier.weight(1.22f).testTag("status_pill_tiktok"),
              )
              HeroStatusPill(
                icon = Icons.Filled.Public,
                prefix = "DUNIA:",
                value = "MYSTIC FOREST",
                accent = DenzEmerald,
                fontSize = chipFont,
                modifier = Modifier.weight(1.14f).testTag("status_pill_world"),
              )
            }
          }
        }
      }

      // 2. Hero Soldier Showcase (~32-35% height) + Floating Panel "PILIH KARAKTER"
      item {
        val soldierHeight = (dashboardHeight * 0.37f).coerceIn(220.dp, 310.dp)
        val bootOverlap = (soldierHeight * 0.17f).coerceIn(38.dp, 50.dp)
        Box(modifier = Modifier.fillMaxWidth()) {
          Image(
            painter = painterResource(id = R.drawable.hero_soldier_full),
            contentDescription = "Karakter Utama Soldier",
            contentScale = ContentScale.Fit,
            modifier =
              Modifier.align(Alignment.TopCenter)
                .height(soldierHeight)
                .testTag("hero_soldier_full_image"),
          )

          Box(
            modifier = Modifier.fillMaxWidth().padding(top = soldierHeight - bootOverlap),
          ) {
            CharacterSelectorPanel(
              selected = state.selectedCharacter,
              onSelect = { viewModel.selectCharacterPreset(it) },
              onCycle = { viewModel.cycleCharacterPreset(it) },
            )
          }
        }
      }

      // 3. Main Control Buttons (Row 1: START / PAUSE / END, Row 2: MODE SIMULASI / ARENA 3D)
      item {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val isCompact = maxWidth < 380.dp
          val primaryBtnFont = if (isCompact) 12.sp else 13.5.sp
          val secondaryBtnFont = if (isCompact) 11.2.sp else 12.5.sp
          Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
              // START — glowing emerald gradient with bright green border
              Box(
                modifier =
                  Modifier.weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                      Brush.horizontalGradient(
                        listOf(Color(0xD9196249), Color(0xE6288E68), Color(0xD9175841))
                      )
                    )
                    .border(1.4.dp, Color(0xFF4BFFB8), RoundedCornerShape(12.dp))
                    .testTag("btn_start_session")
                    .clickable { viewModel.startSession() },
                contentAlignment = Alignment.Center,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = "START",
                    color = Color.White,
                    fontSize = primaryBtnFont,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                  )
                }
              }

              // PAUSE — dark brown transparent with gold/brown border
              Button(
                onClick = { viewModel.pauseSession() },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = Color(0xC23D2B14),
                  contentColor = Color(0xFFEBD097),
                ),
                border = BorderStroke(1.2.dp, DenzGold.copy(alpha = 0.85f)),
                modifier = Modifier.weight(1f).height(48.dp).testTag("btn_pause_event"),
              ) {
                Icon(Icons.Filled.Pause, contentDescription = null, tint = Color(0xFFEBD097), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                  text = if (state.sessionStatus == SessionStatus.PAUSED) "RESUME" else "PAUSE",
                  color = Color(0xFFEBD097),
                  fontSize = primaryBtnFont,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  softWrap = false,
                )
              }

              // END — dark red transparent with red border
              Button(
                onClick = { viewModel.endSession() },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = Color(0xC24C181D),
                  contentColor = Color(0xFFFFB2B6),
                ),
                border = BorderStroke(1.2.dp, DenzCrimson.copy(alpha = 0.92f)),
                modifier = Modifier.weight(1f).height(48.dp).testTag("btn_end_session"),
              ) {
                Icon(Icons.Filled.Stop, contentDescription = null, tint = Color(0xFFFFB2B6), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                  text = "END",
                  color = Color(0xFFFFB2B6),
                  fontSize = primaryBtnFont,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
              // MODE SIMULASI — sleek dark with pale gold text & joystick icon
              Button(
                onClick = { viewModel.toggleSimulation() },
                shape = RoundedCornerShape(11.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = if (state.simulationRunning) Color(0xD9154735) else Color(0xCC0D1815),
                  contentColor = if (state.simulationRunning) DenzEmerald else Color(0xFFE6C88A),
                ),
                border = BorderStroke(
                  1.dp,
                  if (state.simulationRunning) DenzEmerald else Color(0xFF495A52),
                ),
                modifier = Modifier.weight(1f).height(48.dp).testTag("btn_simulation_toggle"),
              ) {
                MiniJoystickIcon(
                  tint = if (state.simulationRunning) DenzEmerald else Color(0xFFE6C88A),
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  text = if (state.simulationRunning) "STOP SIMULASI" else "MODE SIMULASI",
                  color = if (state.simulationRunning) DenzEmerald else Color(0xFFE6C88A),
                  fontSize = secondaryBtnFont,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  softWrap = false,
                )
              }

              // ARENA 3D — sleek dark with white text & gamepad icon
              Button(
                onClick = onOpenArena,
                shape = RoundedCornerShape(11.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = Color(0xCC0D1815),
                  contentColor = Color.White,
                ),
                border = BorderStroke(1.dp, Color(0xFF495A52)),
                modifier = Modifier.weight(1f).height(48.dp).testTag("btn_open_arena_3d"),
              ) {
                Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = Color(0xFFE2E9E5), modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                  text = "ARENA 3D",
                  color = Color.White,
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

      // 4. Panel "SENJATA AKTIF" — 1 horizontal row: PISTOL, RIFLE, SHOTGUN, GANTI
      item {
        ActiveWeaponPanel(
          activeWeapon = state.arenaWeapon,
          onSelectWeapon = { viewModel.setArenaWeapon(it) },
          onCycleWeapon = { viewModel.cycleArenaWeapon() },
        )
      }

      // 5. Bottom 2 Side-by-Side Cards (50% : 50%): HOST AKTIF DI DUNIA & KODE SESI & GABUNG
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          HostWorldSummaryCard(
            state = state,
            modifier = Modifier.weight(1f),
          )
          SessionJoinCard(
            sessionCode = state.sessionCode,
            joinUrl = state.joinUrl,
            onCopy = {
              val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
              cm?.setPrimaryClip(ClipData.newPlainText("DENZ Session Link", state.joinUrl))
              Toast.makeText(context, "Link sesi ${state.sessionCode} disalin", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.weight(1f),
          )
        }
      }

      // 6. Compact Quick-Access Studio Tools row (keeps Gift Control, Ranks, History, Settings 1-tap reachable)
      item {
        StudioQuickToolsRow(
          onSelectMenu = { viewModel.selectMenu(it) },
        )
      }

      // 7. Five Open-World Regions Overview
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

      // 8. Live Events & Community Activity Feed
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
                color = Color(0x405A4527),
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
    shape = RoundedCornerShape(8.dp),
    color = Color(0xCC0A1512),
    border = BorderStroke(0.9.dp, Color(0x666E8178)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(11.dp),
      )
      Spacer(Modifier.width(3.dp))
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
        fontFamily = SpaceGroteskFontFamily,
        fontSize = fontSize,
        letterSpacing = 0.sp,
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
    shape = RoundedCornerShape(15.dp),
    color = Color(0xC90D1A16),
    border = BorderStroke(1.dp, Color(0x88677E72)),
    modifier = Modifier.fillMaxWidth().testTag("panel_select_character"),
  ) {
    Column(modifier = Modifier.padding(top = 8.dp, bottom = 9.dp, start = 2.dp, end = 2.dp)) {
      Text(
        text = "PILIH KARAKTER",
        style = MaterialTheme.typography.titleMedium,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.4.sp,
        color = DenzTextPrimary,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.padding(horizontal = 12.dp),
      )

      Spacer(Modifier.height(6.dp))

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
            horizontalArrangement = Arrangement.spacedBy(if (compactCards) 4.dp else 6.dp),
          ) {
            ArenaCharacterPreset.entries.forEach { preset ->
              val isActive = preset.isAvailable && preset == selected
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isActive) Color(0xE6142820) else Color(0xB80A1512),
                border = BorderStroke(
                  width = if (isActive) 1.6.dp else 1.dp,
                  brush =
                    if (isActive) {
                      Brush.linearGradient(listOf(DenzBronzeBright, DenzEmerald, DenzBronzeBright))
                    } else {
                      Brush.linearGradient(listOf(Color(0x66495B52), Color(0x6634433C)))
                    },
                ),
                modifier =
                  Modifier.weight(1f)
                    .height(64.dp)
                    .testTag("char_card_${preset.name.lowercase()}")
                    .clickable { onSelect(preset) },
              ) {
                Box(modifier = Modifier.fillMaxSize()) {
                  if (isActive) {
                    SoldierBustPortrait(
                      contentDescription = preset.label,
                      modifier = Modifier.fillMaxSize(),
                    )
                    // Subtle bottom scrim for crisp label contrast
                    Box(
                      modifier =
                        Modifier.fillMaxSize()
                          .background(
                            Brush.verticalGradient(
                              listOf(Color.Transparent, Color(0x1808120F), Color(0xCC060D0B))
                            )
                          ),
                    )
                    Box(
                      modifier =
                        Modifier.align(Alignment.TopEnd)
                          .padding(3.dp)
                          .size(16.dp)
                          .clip(CircleShape)
                          .background(DenzEmerald)
                          .testTag("char_check_${preset.name.lowercase()}"),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Aktif",
                        tint = Color(0xFF07140F),
                        modifier = Modifier.size(11.dp),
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
                        tint = Color(0xFF6B8077),
                        modifier = Modifier.size(17.dp),
                      )
                    }
                  }

                  Text(
                    text = preset.label.uppercase(),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = if (compactCards) 7.4.sp else 8.4.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isActive) Color.White else DenzTextSecondary,
                    maxLines = 1,
                    softWrap = false,
                    modifier =
                      Modifier.align(Alignment.BottomCenter)
                        .padding(bottom = 4.dp),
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
  val primaryWeapons = listOf(
    ArenaWeaponType.PISTOL,
    ArenaWeaponType.RIFLE,
    ArenaWeaponType.SHOTGUN,
  )
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = Color(0xC90D1A16),
    border = BorderStroke(1.dp, Color(0x88677E72)),
    modifier = Modifier.fillMaxWidth().testTag("panel_active_weapon"),
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "SENJATA AKTIF",
          style = MaterialTheme.typography.titleMedium,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.4.sp,
          color = DenzTextPrimary,
          maxLines = 1,
          softWrap = false,
        )
        if (activeWeapon == ArenaWeaponType.UNARMED) {
          Text(
            text = "TANGAN KOSONG",
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = DenzGold,
            maxLines = 1,
            softWrap = false,
          )
        }
      }

      Spacer(Modifier.height(7.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        primaryWeapons.forEach { weapon ->
          val selected = weapon == activeWeapon
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (selected) Color(0xE622281C) else Color(0xB80A1512),
            border = BorderStroke(
              width = if (selected) 1.5.dp else 1.dp,
              color = if (selected) DenzBronzeBright else Color(0xFF3E4F47),
            ),
            modifier =
              Modifier.weight(1f)
                .height(48.dp)
                .testTag("weapon_card_${weapon.wireId}")
                .clickable { onSelectWeapon(weapon) },
          ) {
            Box(
              modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = weapon.label.uppercase(),
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) DenzBronzeBright else DenzTextSecondary,
                maxLines = 1,
                softWrap = false,
              )
            }
          }
        }

        // Small square gear button "GANTI" on the far right
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = Color(0xB80A1512),
          border = BorderStroke(1.dp, Color(0xFF495A52)),
          modifier =
            Modifier.width(56.dp)
              .height(48.dp)
              .testTag("btn_cycle_weapon_panel")
              .clickable { onCycleWeapon() },
        ) {
          Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Filled.Settings,
              contentDescription = "Ganti Senjata",
              tint = DenzTextSecondary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.height(1.dp))
            Text(
              text = "GANTI",
              fontFamily = SpaceGroteskFontFamily,
              fontSize = 7.8.sp,
              fontWeight = FontWeight.Bold,
              color = DenzTextSecondary,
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
private fun HostWorldSummaryCard(
  state: StudioUiState,
  modifier: Modifier = Modifier,
) {
  DenzGoldCornerCard(
    modifier = modifier.height(94.dp).testTag("card_host_active"),
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 9.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "HOST AKTIF DI DUNIA",
        fontFamily = SpaceGroteskFontFamily,
        fontSize = 8.4.sp,
        fontWeight = FontWeight.Bold,
        color = DenzGold,
        maxLines = 1,
        softWrap = false,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = state.hostPlayer.name,
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "Lv ${state.hostPlayer.level} • XP ${state.hostPlayer.xp}",
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 8.8.sp,
            color = DenzTextSecondary,
            maxLines = 1,
            softWrap = false,
          )
          Text(
            text = "Pos: (${"%.1f".format(state.hostPlayer.x)}, ${"%.1f".format(state.hostPlayer.z)})",
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 8.6.sp,
            color = DenzTextSecondary,
            maxLines = 1,
            softWrap = false,
          )
        }

        SoldierBustPortrait(
          contentDescription = "Foto Profil Host",
          modifier =
            Modifier.size(44.dp)
              .clip(CircleShape)
              .border(1.4.dp, DenzBronzeBright, CircleShape)
              .testTag("host_avatar_photo"),
        )
      }
    }
  }
}

@Composable
private fun SessionJoinCard(
  sessionCode: String,
  joinUrl: String,
  onCopy: () -> Unit,
  modifier: Modifier = Modifier,
) {
  DenzGoldCornerCard(
    modifier = modifier.height(94.dp).testTag("card_session_code"),
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 9.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "KODE SESI & GABUNG",
        fontFamily = SpaceGroteskFontFamily,
        fontSize = 8.4.sp,
        fontWeight = FontWeight.Bold,
        color = DenzGold,
        maxLines = 1,
        softWrap = false,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = Color(0xE60A1411),
          border = BorderStroke(1.dp, DenzGold.copy(alpha = 0.7f)),
          modifier = Modifier.weight(1f).height(44.dp),
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
              text = sessionCode,
              fontFamily = SpaceGroteskFontFamily,
              fontSize = 12.2.sp,
              fontWeight = FontWeight.Bold,
              color = DenzBronzeBright,
              maxLines = 1,
              softWrap = false,
            )
          }
        }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(8.dp))
              .testTag("copy_session_code")
              .clickable { onCopy() }
              .padding(horizontal = 2.dp, vertical = 2.dp),
        ) {
          DenzMiniQrPreview(
            seed = joinUrl,
            modifier = Modifier.size(30.dp).border(0.8.dp, Color(0xFF4F645B), RoundedCornerShape(6.dp)),
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = "Salin Link",
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 7.6.sp,
            fontWeight = FontWeight.Medium,
            color = DenzTextSecondary,
            maxLines = 1,
            softWrap = false,
          )
        }
      }
    }
  }
}

@Composable
private fun StudioQuickToolsRow(
  onSelectMenu: (StudioMenu) -> Unit,
) {
  val items = listOf(
    StudioMenu.GIFT_CONTROL,
    StudioMenu.LEADERBOARD,
    StudioMenu.MATCH_HISTORY,
    StudioMenu.SETTINGS,
  )
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    items.forEach { menu ->
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xB80B1613),
        border = BorderStroke(0.9.dp, DenzGlassBorder.copy(alpha = 0.5f)),
        modifier =
          Modifier.weight(1f)
            .height(48.dp)
            .testTag("quick_tool_${menu.name.lowercase()}")
            .clickable { onSelectMenu(menu) },
      ) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Icon(
            imageVector = menu.icon(),
            contentDescription = menu.label,
            tint = DenzGold,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = menu.shortLabel,
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 8.8.sp,
            color = DenzTextSecondary,
            maxLines = 1,
            softWrap = false,
          )
        }
      }
    }
  }
}
