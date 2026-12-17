package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DataSourceEntity
import com.example.data.model.FBI_FIELD_OFFICES
import com.example.data.model.SourceKind
import com.example.ui.DocketUiState
import com.example.ui.DocketViewModel
import com.example.ui.components.ComplianceDisclaimerCard
import com.example.ui.theme.LocalDocketColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DatabasesScreen(
  uiState: DocketUiState,
  viewModel: DocketViewModel,
  modifier: Modifier = Modifier,
) {
  var showAddDialog by remember { mutableStateOf(false) }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 760.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        DispatchHeroHeader(
          totalCached = uiState.stats.totalRecords,
          enabledSources = uiState.sources.count { it.isEnabled },
          isSyncing = uiState.syncState.isSyncing,
          onSyncAll = { viewModel.syncAllSources() },
        )
      }

      // FBI Regional Field Office Selector
      val fbiSource = uiState.sources.firstOrNull { it.sourceKind == SourceKind.FBI_WANTED.name }
      if (fbiSource != null) {
        item {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Public,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Regional FBI Field Office Focus",
                  style = MaterialTheme.typography.titleMedium,
                )
              }
              Text(
                text = "Target regional criminal & investigation notices near a specific metro office.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FBI_FIELD_OFFICES.forEach { option ->
                  FilterChip(
                    selected = fbiSource.regionFilter == option.code,
                    onClick = { viewModel.updateFbiRegionFilter(option.code) },
                    label = { Text(option.displayName) },
                    modifier = Modifier.testTag("region_chip_${option.code}"),
                  )
                }
              }
            }
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Connected Databases",
            style = MaterialTheme.typography.titleLarge,
          )
          OutlinedButton(
            onClick = { showAddDialog = true },
            modifier = Modifier.testTag("add_source_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Local Portal")
          }
        }
      }

      items(uiState.sources, key = { it.id }) { source ->
        DatabaseSourceCard(
          source = source,
          isSyncing = uiState.syncState.isSyncing,
          onToggleEnabled = { enabled -> viewModel.setSourceEnabled(source.id, enabled) },
          onSyncNow = { viewModel.syncSingleSource(source.id) },
          onDeleteCustom = { viewModel.deleteCustomSource(source.id) },
        )
      }

      item {
        ComplianceDisclaimerCard()
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }

  if (showAddDialog) {
    AddCustomSourceDialog(
      onDismiss = { showAddDialog = false },
      onConfirm = { name, jurisdiction, url, onError ->
        viewModel.addCustomSource(name, jurisdiction, url) { result ->
          if (result.isSuccess) {
            showAddDialog = false
          } else {
            onError(result.exceptionOrNull()?.message ?: "Failed to add source")
          }
        }
      },
    )
  }
}

@Composable
private fun DispatchHeroHeader(
  totalCached: Int,
  enabledSources: Int,
  isSyncing: Boolean,
  onSyncAll: () -> Unit,
) {
  val docketColors = LocalDocketColors.current
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(176.dp)
      .clip(RoundedCornerShape(18.dp)),
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_dispatch_banner),
      contentDescription = "Data gathering network illustration",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              docketColors.bannerScrim.copy(alpha = 0.55f),
              docketColors.bannerScrim.copy(alpha = 0.92f),
            ),
          ),
        ),
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(16.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Default.Hub,
          contentDescription = null,
          tint = Color(0xFFFBBF24),
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = "LOCAL DATABASE AGGREGATOR",
          style = MaterialTheme.typography.labelMedium,
          color = Color(0xFFFBBF24),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "$totalCached Cached Records",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
          )
          Text(
            text = "$enabledSources active public feeds ready for offline search",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFCBD5E1),
          )
        }

        Button(
          onClick = onSyncAll,
          enabled = !isSyncing,
          modifier = Modifier.testTag("sync_all_button"),
        ) {
          if (isSyncing) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Icon(
              imageVector = Icons.Default.Sync,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (isSyncing) "Gathering…" else "Sync All")
        }
      }
    }
  }
}

@Composable
private fun DatabaseSourceCard(
  source: DataSourceEntity,
  isSyncing: Boolean,
  onToggleEnabled: (Boolean) -> Unit,
  onSyncNow: () -> Unit,
  onDeleteCustom: () -> Unit,
) {
  val docketColors = LocalDocketColors.current
  val hasError = source.lastSyncStatus.startsWith("Sync error", ignoreCase = true)

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = source.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = source.jurisdictionLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = source.isEnabled,
          onCheckedChange = onToggleEnabled,
          modifier = Modifier.testTag("source_switch_${source.id}"),
        )
      }

      Text(
        text = source.endpointUrl,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (hasError) MaterialTheme.colorScheme.errorContainer else docketColors.syncedBg,
          ) {
            Text(
              text = source.lastSyncStatus,
              style = MaterialTheme.typography.labelSmall,
              color = if (hasError) MaterialTheme.colorScheme.onErrorContainer else docketColors.syncedFg,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          val timeText = if (source.lastSyncMillis > 0L) {
            SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(source.lastSyncMillis))
          } else {
            "Never synced"
          }
          Text(
            text = "${source.recordCount} cached • $timeText",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          if (!source.isBuiltIn) {
            IconButton(
              onClick = onDeleteCustom,
              modifier = Modifier.testTag("delete_source_${source.id}"),
            ) {
              Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Remove custom database",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
          IconButton(
            onClick = onSyncNow,
            enabled = !isSyncing && source.isEnabled,
            modifier = Modifier.testTag("sync_source_${source.id}"),
          ) {
            Icon(
              imageVector = Icons.Default.Refresh,
              contentDescription = "Sync ${source.name}",
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AddCustomSourceDialog(
  onDismiss: () -> Unit,
  onConfirm: (name: String, jurisdiction: String, url: String, onError: (String) -> Unit) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var jurisdiction by remember { mutableStateOf("") }
  var url by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Connect Local Database Feed") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Enter a municipal Socrata SODA (.json) or public county warrant/incident JSON endpoint URL.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Database Name") },
          placeholder = { Text("e.g. Seattle PD Open Incidents") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_source_name_input"),
        )
        OutlinedTextField(
          value = jurisdiction,
          onValueChange = { jurisdiction = it },
          label = { Text("City / County Jurisdiction") },
          placeholder = { Text("e.g. King County, WA") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_source_jurisdiction_input"),
        )
        OutlinedTextField(
          value = url,
          onValueChange = {
            url = it
            errorText = null
          },
          label = { Text("JSON API Endpoint URL") },
          placeholder = { Text("https://data.seattle.gov/resource/tazs-3rd5.json") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_source_url_input"),
        )
        if (errorText != null) {
          Text(
            text = errorText.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.isBlank() || url.isBlank()) {
            errorText = "Database name and endpoint URL are required."
          } else {
            onConfirm(name, jurisdiction, url) { err -> errorText = err }
          }
        },
        modifier = Modifier.testTag("confirm_add_source_button"),
      ) {
        Text("Connect & Sync")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}
