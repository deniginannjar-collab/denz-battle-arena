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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.ui.components.CharacterPresetBustPortrait
import com.example.ui.components.DenzGlassCard
import com.example.ui.components.DenzStatusChip
import com.example.ui.components.MiniJoystickIcon
import com.example.ui.components.SoldierBustPortrait
import com.example.ui.components.StudioForestBackgroundSlot
import com.example.ui.components.characterAccentColor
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke

private val StatusCyanAccent = Color(0xFF4FD8F7)
private val StatusCoralAccent = Color(0xFFFF6B72)

private fun thumbnailBrightnessContrastFilter(
  contrast: Float = 1.12f,
  brightness: Float = 14f,
): ColorFilter {
  val translate = (1f - contrast) * 128f + brightness
  val matrix =
    ColorMatrix(
      floatArrayOf(
        contrast, 0f, 0f, 0f, translate,
        0f, contrast, 0f, 0f, translate,
        0f, 0f, contrast, 0f, translate,
        0f, 0f, 0f, 1f, 0f,
      )
    )
  return ColorFilter.colorMatrix(matrix)
}

@Composable
fun StudioDashboardScreen(
  state: StudioUiState,
  viewModel: StudioViewModel,
  onOpenArena: () -> Unit,
  showBackground: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var capturedSoldierThumb by remember { mutableStateOf(StudioPreviewThumbnailCache.soldierPortrait) }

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

    Column(modifier = Modifier.fillMaxSize()) {
      // FIXED TOP AREA (Never scrolls): 1. Banner + 3 Status Pills + 2. Hero Soldier Showcase
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp).padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val isCompact = maxWidth < 380.dp
          Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = Color(0xC20C1814),
              border = BorderStroke(1.dp, DenzGlassBorder.copy(alpha = 0.58f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)) {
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

        val soldierHeight = (dashboardHeight * 0.34f).coerceIn(170.dp, 250.dp)
        StudioCharacterPreviewStage(
          preset = state.selectedCharacter,
          celebrationTrigger = state.characterCelebrationTrigger,
          stageHeight = soldierHeight,
          activeWeapon = state.arenaWeapon,
          onCharacterThumbnailReady = { readyPreset, bmp ->
            if (readyPreset == ArenaCharacterPreset.SOLDIER) {
              capturedSoldierThumb = bmp
            }
          },
        )
      }

      // SCROLLABLE LOWER CONTROLS (Hero stays completely stationary above)
      LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth().testTag("studio_dashboard_list"),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        // 1. Panel "PILIH KARAKTER" using bg_panel_pilih_karakter
        item {
          CharacterSelectorPanel(
            selected = state.selectedCharacter,
            activeThumbnail = capturedSoldierThumb,
            onSelect = { viewModel.selectCharacterPreset(it) },
            onCycle = { viewModel.cycleCharacterPreset(it) },
          )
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
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              // START — modular asset R.drawable.btn_control_start (icon + text baked in)
              AssetControlButton(
                drawableRes = R.drawable.btn_control_start,
                contentLabel = "START",
                testTag = "btn_start_session",
                onClick = { viewModel.startSession() },
                modifier = Modifier.weight(1f),
              )

              // PAUSE — modular asset R.drawable.btn_control_pause (icon + text baked in)
              AssetControlButton(
                drawableRes = R.drawable.btn_control_pause,
                contentLabel = if (state.sessionStatus == SessionStatus.PAUSED) "RESUME" else "PAUSE",
                testTag = "btn_pause_event",
                onClick = { viewModel.pauseSession() },
                modifier = Modifier.weight(1f),
              )

              // END — modular asset R.drawable.btn_control_end (icon + text baked in)
              AssetControlButton(
                drawableRes = R.drawable.btn_control_end,
                contentLabel = "END",
                testTag = "btn_end_session",
                onClick = { viewModel.endSession() },
                modifier = Modifier.weight(1f),
              )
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

      // 4. Panel "SENJATA AKTIF" — 1 horizontal row: cached 2D/GLB thumbnails (pistol, rifle), SLOT KOSONG (shotgun), GANTI
      item {
        ActiveWeaponPanel(
          activeWeapon = state.arenaWeapon,
          onSelectWeapon = { viewModel.setArenaWeapon(it) },
          onCycleWeapon = { available -> viewModel.cycleAvailableArenaWeapon(available) },
        )
      }

      // 5. Bottom 2 Side-by-Side Cards (50% : 50%): HOST AKTIF DI DUNIA & ANTREAN PEMAIN
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
          HostWorldSummaryCard(
            state = state,
            activeThumbnail = capturedSoldierThumb,
            modifier = Modifier.weight(1f),
          )
          PlayerQueueCard(
            state = state,
            onInvite = {
              val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
              cm?.setPrimaryClip(ClipData.newPlainText("DENZ Invite Link", state.joinUrl))
              Toast.makeText(context, "Undangan sesi ${state.sessionCode} disalin", Toast.LENGTH_SHORT).show()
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
private fun AssetControlButton(
  drawableRes: Int,
  contentLabel: String,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  // PNG solid bbox: x=(0.068..0.932), y=(0.202..0.797) -> zoom cleanly inside 48.dp touch target
  Box(
    modifier =
      modifier
        .height(48.dp)
        .clip(RoundedCornerShape(10.dp))
        .testTag(testTag)
        .semantics {
          contentDescription = contentLabel
          role = Role.Button
        }
        .clickable { onClick() },
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = drawableRes),
      contentDescription = null,
      contentScale = ContentScale.FillBounds,
      modifier =
        Modifier.fillMaxWidth()
          .height(40.dp)
          .graphicsLayer {
            scaleX = 1.15f
            scaleY = 1.56f
          },
    )
  }
}

@Composable
private fun CharacterSelectorPanel(
  selected: ArenaCharacterPreset,
  activeThumbnail: androidx.compose.ui.graphics.ImageBitmap?,
  onSelect: (ArenaCharacterPreset) -> Unit,
  onCycle: (Int) -> Unit,
) {
  // bg_panel_pilih_karakter.png (2688x1512): solid panel bbox=(0.039,0.249)-(0.961,0.753)
  // Title "PILIH KARAKTER" and glowing cyan arrows "<" ">" are baked into the artwork.
  BoxWithConstraints(
    modifier = Modifier.fillMaxWidth().testTag("panel_select_character"),
  ) {
    val panelWidth = maxWidth
    val visiblePanelHeight = (panelWidth * 0.34f).coerceIn(106.dp, 146.dp)
    val fullImageHeight = visiblePanelHeight * 1.92f
    val cardsTopPad = visiblePanelHeight * 0.28f
    val cardsBottomPad = visiblePanelHeight * 0.11f
    val arrowTouchWidth = (panelWidth * 0.115f).coerceAtLeast(36.dp)
    val cardsSidePad = (panelWidth * 0.125f)

    Box(
      modifier = Modifier.fillMaxWidth().height(visiblePanelHeight),
      contentAlignment = Alignment.Center,
    ) {
      // Unbounded height lets soft outer corner glow render naturally without inflating vertical space
      Image(
        painter = painterResource(id = R.drawable.bg_panel_pilih_karakter),
        contentDescription = "Panel Pilih Karakter",
        contentScale = ContentScale.FillBounds,
        modifier =
          Modifier.fillMaxWidth()
            .wrapContentHeight(unbounded = true)
            .height(fullImageHeight),
      )

      // Transparent tap areas aligned directly over the baked cyan "<" and ">" arrows
      Box(
        modifier =
          Modifier.align(Alignment.CenterStart)
            .width(arrowTouchWidth)
            .height(48.dp)
            .semantics {
              contentDescription = "Karakter Sebelumnya"
              role = Role.Button
            }
            .testTag("btn_char_prev")
            .clickable { onCycle(-1) },
      )
      Box(
        modifier =
          Modifier.align(Alignment.CenterEnd)
            .width(arrowTouchWidth)
            .height(48.dp)
            .semantics {
              contentDescription = "Karakter Berikutnya"
              role = Role.Button
            }
            .testTag("btn_char_next")
            .clickable { onCycle(+1) },
      )

      // 4 character cards positioned cleanly inside the painted slot frame
      Row(
        modifier =
          Modifier.fillMaxSize()
            .padding(
              start = cardsSidePad,
              end = cardsSidePad,
              top = cardsTopPad,
              bottom = cardsBottomPad,
            ),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val compactCards = panelWidth < 370.dp
        ArenaCharacterPreset.entries.forEach { preset ->
          val isAvailable = preset.isAvailable
          val isSelected = isAvailable && preset == selected
          val presetAccent = characterAccentColor(preset)
          Box(
            modifier =
              Modifier.weight(1f)
                .fillMaxSize()
                .clip(RoundedCornerShape(9.dp))
                .testTag("char_card_${preset.name.lowercase()}")
                .clickable(enabled = isAvailable) { onSelect(preset) },
          ) {
            if (isAvailable) {
              // Active/available slot uses bg_card_gold_corners + thumbnail
              Image(
                painter = painterResource(id = R.drawable.bg_card_gold_corners),
                contentDescription = "Bingkai Karakter ${preset.label}",
                contentScale = ContentScale.FillBounds,
                modifier =
                  Modifier.fillMaxSize()
                    .graphicsLayer {
                      scaleX = 1.17f
                      scaleY = 1.37f
                    },
              )

              val portraitLiftFilter = remember { thumbnailBrightnessContrastFilter(contrast = 1.08f, brightness = 10f) }
              Box(
                modifier =
                  Modifier.fillMaxSize()
                    .padding(4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                      Brush.verticalGradient(
                        listOf(Color(0xFF395048), Color(0xFF23352F))
                      )
                    )
                    .testTag("char_thumb_${preset.name.lowercase()}"),
                contentAlignment = Alignment.Center,
              ) {
                // Soft rim-light halo behind character silhouette (no dark scrim over portrait)
                Box(
                  modifier =
                    Modifier.fillMaxSize()
                      .background(
                        Brush.radialGradient(
                          listOf(Color(0x66A9E4CE), Color(0x1E69A590), Color.Transparent)
                        )
                      ),
                )
                if (activeThumbnail != null && isSelected) {
                  Image(
                    bitmap = activeThumbnail,
                    contentDescription = "Thumbnail 3D ${preset.label} (${preset.modelFileName})",
                    contentScale = ContentScale.Crop,
                    colorFilter = portraitLiftFilter,
                    modifier = Modifier.fillMaxSize(),
                  )
                } else {
                  // Sleek bright tactical stand-in while live 3D thumbnail snapshot renders
                  Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = "Preview ${preset.label}",
                    tint = Color(0xFFBDF2DF),
                    modifier = Modifier.size(28.dp).padding(bottom = 10.dp),
                  )
                }
              }

              Box(
                modifier =
                  Modifier.fillMaxSize()
                    .border(
                      width = 1.2.dp,
                      brush = Brush.linearGradient(listOf(DenzBronzeBright, presetAccent, DenzBronzeBright)),
                      shape = RoundedCornerShape(9.dp),
                    ),
              )

              if (isSelected) {
                Box(
                  modifier =
                    Modifier.align(Alignment.TopEnd)
                      .padding(2.dp)
                      .size(15.dp)
                      .clip(CircleShape)
                      .background(DenzEmerald)
                      .testTag("char_check_${preset.name.lowercase()}"),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Aktif",
                    tint = Color(0xFF07140F),
                    modifier = Modifier.size(10.dp),
                  )
                }
              }

              Text(
                text = preset.label.uppercase(),
                style =
                  androidx.compose.ui.text.TextStyle(
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = if (compactCards) 7.0.sp else 8.1.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    shadow = Shadow(color = Color(0xE6040A08), offset = Offset(0f, 1.5f), blurRadius = 4f),
                  ),
                maxLines = 1,
                softWrap = false,
                modifier =
                  Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp),
              )
            } else {
              // Empty/locked slot uses bg_card_karakter_inactive + "+" icon + label + KOSONG
              Image(
                painter = painterResource(id = R.drawable.bg_card_karakter_inactive),
                contentDescription = "Slot ${preset.label} kosong",
                contentScale = ContentScale.FillBounds,
                modifier =
                  Modifier.fillMaxSize()
                    .graphicsLayer {
                      scaleX = 1.21f
                      scaleY = 1.21f
                      alpha = 0.85f
                    },
              )
              Column(
                modifier =
                  Modifier.fillMaxSize()
                    .padding(horizontal = 2.dp, vertical = 4.dp)
                    .testTag("char_empty_${preset.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
              ) {
                Spacer(Modifier.height(2.dp))
                Icon(
                  imageVector = Icons.Filled.Add,
                  contentDescription = "Slot Kosong",
                  tint = Color(0xFF9EB0AA),
                  modifier = Modifier.size(16.dp),
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    text = preset.label.uppercase(),
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = if (compactCards) 6.6.sp else 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFB8C7C1),
                    maxLines = 1,
                    softWrap = false,
                  )
                  Text(
                    text = "KOSONG",
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 5.8.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF7D918A),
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
private fun ActiveWeaponPanel(
  activeWeapon: ArenaWeaponType,
  onSelectWeapon: (ArenaWeaponType) -> Unit,
  onCycleWeapon: (List<ArenaWeaponType>) -> Unit,
) {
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

      WeaponLoadoutCardsRow(
        activeWeapon = activeWeapon,
        onSelectWeapon = onSelectWeapon,
        onCycleWeapon = onCycleWeapon,
        showCycleButton = true,
      )
    }
  }
}

@Composable
internal fun WeaponLoadoutCardsRow(
  activeWeapon: ArenaWeaponType,
  onSelectWeapon: (ArenaWeaponType) -> Unit,
  onCycleWeapon: (List<ArenaWeaponType>) -> Unit,
  showCycleButton: Boolean = true,
  cardHeight: androidx.compose.ui.unit.Dp = 64.dp,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val primaryWeapons = listOf(
    ArenaWeaponType.PISTOL,
    ArenaWeaponType.RIFLE,
    ArenaWeaponType.SHOTGUN,
  )
  val modelPathsByWeapon =
    remember(context) {
      primaryWeapons.associateWith { resolveWeaponModelAssetPath(context, it) }
    }
  val availableWeapons =
    remember(modelPathsByWeapon) {
      primaryWeapons.filter { modelPathsByWeapon[it] != null }
    }

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    primaryWeapons.forEach { weapon ->
      val hasModel = modelPathsByWeapon[weapon] != null
      val selected = hasModel && weapon == activeWeapon
      val cachedThumb = if (hasModel) StudioPreviewThumbnailCache.getWeaponThumbnail(weapon.wireId) else null

      Box(
        modifier =
          Modifier.weight(1f)
            .height(cardHeight)
            .clip(RoundedCornerShape(10.dp))
            .semantics {
              contentDescription =
                if (hasModel) "Slot senjata ${weapon.label}"
                else "Slot senjata ${weapon.label} kosong"
              role = Role.Button
            }
            .testTag("weapon_card_${weapon.wireId}")
            .clickable(enabled = hasModel) { onSelectWeapon(weapon) },
      ) {
        if (hasModel) {
          if (selected) {
            Image(
              painter = painterResource(id = R.drawable.bg_card_gold_corners),
              contentDescription = null,
              contentScale = ContentScale.FillBounds,
              modifier =
                Modifier.fillMaxSize()
                  .graphicsLayer {
                    scaleX = 1.17f
                    scaleY = 1.37f
                  },
            )
          }

          val weaponLiftFilter = remember { thumbnailBrightnessContrastFilter(contrast = 1.12f, brightness = 16f) }
          Box(
            modifier =
              Modifier.fillMaxSize()
                .padding(if (selected) 3.dp else 0.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                  Brush.verticalGradient(
                    if (selected) listOf(Color(0xFF3E564E), Color(0xFF283B35))
                    else listOf(Color(0xFF334942), Color(0xFF20302B))
                  )
                )
                .border(
                  width = if (selected) 1.4.dp else 1.dp,
                  color = if (selected) DenzBronzeBright else Color(0xFF566E64),
                  shape = RoundedCornerShape(8.dp),
                )
                .testTag("weapon_thumb_${weapon.wireId}"),
            contentAlignment = Alignment.Center,
          ) {
            // Soft silver-emerald radial rim light behind the weapon (no dark scrim/tint overlay)
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.radialGradient(
                      colors =
                        if (selected) {
                          listOf(Color(0x88D7F2E7), Color(0x3888C2AE), Color.Transparent)
                        } else {
                          listOf(Color(0x70BDDCD1), Color(0x2878A897), Color.Transparent)
                        }
                    )
                  ),
            )
            if (cachedThumb != null) {
              Image(
                bitmap = cachedThumb,
                contentDescription = "Preview 3D ${weapon.label}",
                contentScale = ContentScale.Crop,
                colorFilter = weaponLiftFilter,
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              WeaponOfflineVectorPreview(
                weapon = weapon,
                highlighted = selected,
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 10.dp),
              )
            }
          }

          if (selected) {
            Box(
              modifier =
                Modifier.align(Alignment.TopEnd)
                  .padding(4.dp)
                  .size(15.dp)
                  .clip(CircleShape)
                  .background(DenzEmerald)
                  .testTag("weapon_check_${weapon.wireId}"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Senjata Aktif",
                tint = Color(0xFF07140F),
                modifier = Modifier.size(10.dp),
              )
            }
          }
        } else {
          // Empty folder slot (e.g. shotgun/ with .gitkeep only) — matches empty character slots
          Image(
            painter = painterResource(id = R.drawable.bg_card_karakter_inactive),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier =
              Modifier.fillMaxSize()
                .graphicsLayer {
                  scaleX = 1.21f
                  scaleY = 1.21f
                  alpha = 0.85f
                },
          )
          Column(
            modifier =
              Modifier.fillMaxSize()
                .border(1.dp, Color(0xFF33433C), RoundedCornerShape(10.dp))
                .padding(horizontal = 4.dp, vertical = 6.dp)
                .testTag("weapon_empty_${weapon.wireId}"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.FolderOpen,
              contentDescription = "Slot Kosong",
              tint = Color(0xFF9EB0AA),
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = "SLOT KOSONG",
              fontFamily = SpaceGroteskFontFamily,
              fontSize = 6.8.sp,
              fontWeight = FontWeight.Bold,
              color = Color(0xFF96ABA4),
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }
    }

    if (showCycleButton) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xB80A1512),
        border = BorderStroke(1.dp, Color(0xFF495A52)),
        modifier =
          Modifier.width(56.dp)
            .height(cardHeight)
            .testTag("btn_cycle_weapon_panel")
            .clickable { onCycleWeapon(availableWeapons) },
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
            modifier = Modifier.size(17.dp),
          )
          Spacer(Modifier.height(2.dp))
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

@Composable
private fun WeaponOfflineVectorPreview(
  weapon: ArenaWeaponType,
  highlighted: Boolean,
  modifier: Modifier = Modifier,
) {
  val bodyColor = if (highlighted) Color(0xFFEFF6F3) else Color(0xFFD5E4DF)
  val detailColor = if (highlighted) Color(0xFF9EB5AD) else Color(0xFF839C93)
  val rimOutlineColor = Color(0x99FFFFFF)
  val accentColor = if (highlighted) DenzGold else Color(0xFF6EF5C4)
  androidx.compose.foundation.Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(Color(0x55E2F5EE), accentColor.copy(alpha = 0.24f), Color.Transparent),
          center = Offset(w * 0.5f, h * 0.5f),
          radius = maxOf(w, h) * 0.56f,
        ),
      radius = maxOf(w, h) * 0.56f,
      center = Offset(w * 0.5f, h * 0.5f),
    )
    if (weapon == ArenaWeaponType.PISTOL) {
      // Tactical pistol side profile with bright rim outline so slide, barrel & grip pop
      drawRoundRect(
        color = rimOutlineColor,
        topLeft = Offset(w * 0.15f, h * 0.21f),
        size = Size(w * 0.68f, h * 0.25f),
        cornerRadius = CornerRadius(5f, 5f),
        style = Stroke(width = 1.6f),
      )
      drawRoundRect(
        color = bodyColor,
        topLeft = Offset(w * 0.16f, h * 0.22f),
        size = Size(w * 0.66f, h * 0.23f),
        cornerRadius = CornerRadius(4f, 4f),
      )
      // Muzzle tip & upper slide serration highlight
      drawRect(
        color = accentColor,
        topLeft = Offset(w * 0.20f, h * 0.24f),
        size = Size(w * 0.52f, h * 0.055f),
      )
      drawRect(
        color = detailColor,
        topLeft = Offset(w * 0.78f, h * 0.25f),
        size = Size(w * 0.06f, h * 0.14f),
      )
      val grip = Path().apply {
        moveTo(w * 0.24f, h * 0.44f)
        lineTo(w * 0.42f, h * 0.44f)
        lineTo(w * 0.36f, h * 0.86f)
        lineTo(w * 0.17f, h * 0.86f)
        close()
      }
      drawPath(grip, color = bodyColor.copy(alpha = 0.94f))
      drawPath(grip, color = rimOutlineColor, style = Stroke(width = 1.2f))
      drawArc(
        color = accentColor,
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.41f, h * 0.41f),
        size = Size(w * 0.16f, h * 0.19f),
        style = Stroke(width = 2.4f),
      )
    } else {
      // Tactical rifle HK416 side profile with bright rim outline across stock, receiver, barrel, grip & mag
      drawRoundRect(
        color = bodyColor.copy(alpha = 0.92f),
        topLeft = Offset(w * 0.06f, h * 0.36f),
        size = Size(w * 0.20f, h * 0.24f),
        cornerRadius = CornerRadius(3f, 3f),
      )
      drawRoundRect(
        color = rimOutlineColor,
        topLeft = Offset(w * 0.245f, h * 0.335f),
        size = Size(w * 0.47f, h * 0.21f),
        cornerRadius = CornerRadius(4f, 4f),
        style = Stroke(width = 1.5f),
      )
      drawRoundRect(
        color = bodyColor,
        topLeft = Offset(w * 0.25f, h * 0.34f),
        size = Size(w * 0.46f, h * 0.20f),
        cornerRadius = CornerRadius(3f, 3f),
      )
      drawRect(
        color = detailColor,
        topLeft = Offset(w * 0.28f, h * 0.39f),
        size = Size(w * 0.38f, h * 0.05f),
      )
      drawRect(
        color = accentColor,
        topLeft = Offset(w * 0.36f, h * 0.22f),
        size = Size(w * 0.16f, h * 0.11f),
      )
      drawRoundRect(
        color = bodyColor,
        topLeft = Offset(w * 0.70f, h * 0.40f),
        size = Size(w * 0.25f, h * 0.085f),
        cornerRadius = CornerRadius(2f, 2f),
      )
      val mag = Path().apply {
        moveTo(w * 0.46f, h * 0.54f)
        lineTo(w * 0.56f, h * 0.54f)
        lineTo(w * 0.61f, h * 0.86f)
        lineTo(w * 0.50f, h * 0.88f)
        close()
      }
      drawPath(mag, color = accentColor)
      drawPath(mag, color = rimOutlineColor, style = Stroke(width = 1.1f))
      val grip = Path().apply {
        moveTo(w * 0.29f, h * 0.54f)
        lineTo(w * 0.37f, h * 0.54f)
        lineTo(w * 0.33f, h * 0.78f)
        lineTo(w * 0.25f, h * 0.78f)
        close()
      }
      drawPath(grip, color = bodyColor.copy(alpha = 0.90f))
      drawPath(grip, color = rimOutlineColor, style = Stroke(width = 1.1f))
    }
  }
}

@Composable
private fun GoldCornersAssetCard(
  modifier: Modifier = Modifier,
  content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
  // bg_card_gold_corners.png (2304x1728): solid bbox=(0.073,0.134)-(0.927,0.865)
  Box(
    modifier = modifier.height(106.dp).clip(RoundedCornerShape(10.dp)),
  ) {
    Image(
      painter = painterResource(id = R.drawable.bg_card_gold_corners),
      contentDescription = null,
      contentScale = ContentScale.FillBounds,
      modifier =
        Modifier.fillMaxSize()
          .graphicsLayer {
            scaleX = 1.17f
            scaleY = 1.37f
          },
    )
    content()
  }
}

@Composable
private fun HostWorldSummaryCard(
  state: StudioUiState,
  activeThumbnail: androidx.compose.ui.graphics.ImageBitmap?,
  modifier: Modifier = Modifier,
) {
  GoldCornersAssetCard(
    modifier = modifier.testTag("card_host_active"),
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 11.dp, vertical = 10.dp),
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

        Box(
          modifier =
            Modifier.size(44.dp)
              .clip(CircleShape)
              .background(
                Brush.radialGradient(
                  listOf(Color(0xFF476359), Color(0xFF233630))
                )
              )
              .border(1.4.dp, characterAccentColor(state.selectedCharacter), CircleShape)
              .testTag("host_avatar_photo"),
          contentAlignment = Alignment.Center,
        ) {
          if (activeThumbnail != null) {
            Image(
              bitmap = activeThumbnail,
              contentDescription = "Foto Profil Host",
              contentScale = ContentScale.Crop,
              colorFilter = thumbnailBrightnessContrastFilter(contrast = 1.08f, brightness = 10f),
              modifier = Modifier.fillMaxSize(),
            )
          } else {
            Icon(
              imageVector = Icons.Filled.Person,
              contentDescription = "Foto Profil Host",
              tint = Color(0xFFBDF2DF),
              modifier = Modifier.size(24.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PlayerQueueCard(
  state: StudioUiState,
  onInvite: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val waitingCount =
    state.dummyPlayers.size + if (state.participantJoined) 1 else 0
  val queueSubtitle =
    if (waitingCount > 0) "$waitingCount pemain di arena"
    else "Belum ada pemain lain"

  GoldCornersAssetCard(
    modifier = modifier.testTag("card_player_queue"),
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = "ANTREAN PEMAIN",
          fontFamily = SpaceGroteskFontFamily,
          fontSize = 8.4.sp,
          fontWeight = FontWeight.Bold,
          color = DenzGold,
          maxLines = 1,
          softWrap = false,
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = queueSubtitle,
          fontFamily = SpaceGroteskFontFamily,
          fontSize = 9.sp,
          color = DenzTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      // Modular R.drawable.btn_invite_player ("+ UNDANG PEMAIN / INVITE" baked in)
      // Solid bbox=(0.095,0.320)-(0.904,0.679)
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .semantics {
              contentDescription = "UNDANG PEMAIN / INVITE"
              role = Role.Button
            }
            .testTag("btn_invite_player")
            .clickable { onInvite() },
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(id = R.drawable.btn_invite_player),
          contentDescription = null,
          contentScale = ContentScale.FillBounds,
          modifier =
            Modifier.fillMaxWidth()
              .height(34.dp)
              .graphicsLayer {
                scaleX = 1.24f
                scaleY = 1.85f
              },
        )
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
