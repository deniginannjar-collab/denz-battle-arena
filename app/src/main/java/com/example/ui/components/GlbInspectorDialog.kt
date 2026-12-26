package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.GlbFileReport
import com.example.engine.GlbStructureInspector
import com.example.ui.theme.DenzDeepSpace
import com.example.ui.theme.DenzEmerald
import com.example.ui.theme.DenzGlassBorder
import com.example.ui.theme.DenzGold
import com.example.ui.theme.DenzNavyDark
import com.example.ui.theme.DenzNavyElevated
import com.example.ui.theme.DenzNeonCyan
import com.example.ui.theme.DenzTextPrimary
import com.example.ui.theme.DenzTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun GlbInspectorDialog(
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current

  var reloadTick by remember { mutableIntStateOf(0) }
  var isLoading by remember { mutableStateOf(true) }
  var reports by remember { mutableStateOf<List<GlbFileReport>>(emptyList()) }
  // -1 = Semua file, 0..n-1 = file spesifik
  var selectedIndex by remember { mutableIntStateOf(-1) }
  var copiedFeedback by remember { mutableStateOf(false) }

  LaunchedEffect(reloadTick) {
    isLoading = true
    val loaded = withContext(Dispatchers.IO) { GlbStructureInspector.inspectAll(context) }
    reports = loaded
    if (selectedIndex >= loaded.size) {
      selectedIndex = -1
    }
    isLoading = false
  }

  LaunchedEffect(copiedFeedback) {
    if (copiedFeedback) {
      delay(2200L)
      copiedFeedback = false
    }
  }

  val displayedText =
    remember(reports, selectedIndex) {
      if (selectedIndex in reports.indices) {
        reports[selectedIndex].toPlainText().trimEnd()
      } else {
        GlbStructureInspector.formatCombinedReport(reports)
      }
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = DenzNavyDark,
      border = BorderStroke(1.5.dp, DenzNeonCyan.copy(alpha = 0.75f)),
      modifier =
        Modifier.fillMaxWidth(0.95f)
          .widthIn(max = 760.dp)
          .fillMaxHeight(0.88f)
          .testTag("glb_inspector_dialog"),
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "INSPEKTOR STRUKTUR .GLB (SEMENTARA)",
              style = MaterialTheme.typography.titleMedium,
              color = DenzNeonCyan,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Animasi (index & durasi), bone/joint, mesh, material, vertex & triangles",
              style = MaterialTheme.typography.labelSmall,
              color = DenzTextSecondary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(
            onClick = { reloadTick++ },
            modifier = Modifier.testTag("btn_refresh_glb_data"),
          ) {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = "Muat Ulang Data GLB",
              tint = DenzGold,
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("btn_close_glb_inspector"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Tutup Inspektor GLB",
              tint = DenzTextPrimary,
              modifier = Modifier.size(20.dp),
            )
          }
        }

        // File selector chips (Semua + per .glb)
        if (!isLoading && reports.isNotEmpty()) {
          LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            item {
              GlbFilterChip(
                label = "Semua (${reports.size})",
                selected = selectedIndex == -1,
                onClick = { selectedIndex = -1 },
                modifier = Modifier.testTag("glb_filter_all"),
              )
            }
            itemsIndexed(reports) { idx, report ->
              GlbFilterChip(
                label = report.fileName,
                selected = selectedIndex == idx,
                onClick = { selectedIndex = idx },
                modifier = Modifier.testTag("glb_filter_item_$idx"),
              )
            }
          }
        }

        // Scrollable & selectable plain-text report box
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = DenzDeepSpace,
          border = BorderStroke(1.dp, DenzGlassBorder),
          modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
          if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                CircularProgressIndicator(color = DenzNeonCyan)
                Text(
                  text = "Membaca file .glb dari assets/models/...",
                  style = MaterialTheme.typography.bodyMedium,
                  color = DenzTextSecondary,
                )
              }
            }
          } else {
            val scrollState = rememberScrollState()
            SelectionContainer {
              Text(
                text = displayedText,
                color = DenzTextPrimary,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                modifier =
                  Modifier.fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(12.dp)
                    .testTag("glb_inspector_report_text"),
              )
            }
          }
        }

        // Action Bar: Copy + Close
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(
            onClick = {
              clipboard.setText(AnnotatedString(displayedText))
              copiedFeedback = true
            },
            enabled = !isLoading && displayedText.isNotBlank(),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = if (copiedFeedback) DenzEmerald else DenzNeonCyan,
                contentColor = DenzDeepSpace,
              ),
            modifier = Modifier.weight(1f).height(48.dp).testTag("btn_copy_glb_data"),
          ) {
            Icon(
              imageVector = if (copiedFeedback) Icons.Filled.Check else Icons.Filled.ContentCopy,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = if (copiedFeedback) "Data Tersalin!" else "Salin Data",
              fontWeight = FontWeight.Bold,
            )
          }

          OutlinedButton(
            onClick = onDismiss,
            border = BorderStroke(1.dp, DenzGlassBorder),
            modifier = Modifier.height(48.dp).testTag("btn_done_glb_inspector"),
          ) {
            Text("Tutup", color = DenzTextSecondary)
          }
        }
      }
    }
  }
}

@Composable
private fun GlbFilterChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = if (selected) DenzNeonCyan.copy(alpha = 0.2f) else DenzNavyElevated,
    border = BorderStroke(1.dp, if (selected) DenzNeonCyan else DenzGlassBorder),
    modifier = modifier.height(48.dp).clickable(onClick = onClick),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 12.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = if (selected) DenzNeonCyan else DenzTextSecondary,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        maxLines = 1,
      )
    }
  }
}
