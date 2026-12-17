package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.CriminalRecordEntity
import com.example.data.model.RecordType
import com.example.ui.DocketUiState
import com.example.ui.DocketViewModel
import com.example.ui.RecordTabScope
import com.example.ui.components.ComplianceDisclaimerCard
import com.example.ui.components.CriminalRecordCard
import com.example.ui.components.DocketSearchBar
import com.example.ui.components.FilterChipsBar
import com.example.ui.components.StatsSummaryRow

@Composable
fun RecordsFeedScreen(
  scope: RecordTabScope,
  uiState: DocketUiState,
  viewModel: DocketViewModel,
  onOpenDossier: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val scopedRecords = when (scope) {
    RecordTabScope.ALL -> uiState.records
    RecordTabScope.WARRANTS -> uiState.records.filter {
      it.recordType == RecordType.ACTIVE_WARRANT.name
    }
    RecordTabScope.INVESTIGATIONS -> uiState.records.filter {
      it.recordType == RecordType.ACTIVE_INVESTIGATION.name
    }
  }

  var selectedPaneRecordId by rememberSaveable(scope) { mutableStateOf<String?>(null) }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isTwoPane = maxWidth >= 820.dp

    if (isTwoPane) {
      val activeId = selectedPaneRecordId?.takeIf { id ->
        scopedRecords.any { it.id == id }
      } ?: scopedRecords.firstOrNull()?.id

      Row(modifier = Modifier.fillMaxSize()) {
        FeedListColumn(
          scope = scope,
          scopedRecords = scopedRecords,
          uiState = uiState,
          viewModel = viewModel,
          selectedRecordId = activeId,
          onSelectRecord = { selectedPaneRecordId = it },
          modifier = Modifier
            .weight(0.46f)
            .fillMaxHeight(),
        )
        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Box(
          modifier = Modifier
            .weight(0.54f)
            .fillMaxHeight(),
        ) {
          if (activeId != null) {
            DossierDetailScreen(
              recordId = activeId,
              viewModel = viewModel,
              showBackNavigation = false,
              onBack = {},
            )
          } else {
            EmptyPanePlaceholder()
          }
        }
      }
    } else {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
      ) {
        FeedListColumn(
          scope = scope,
          scopedRecords = scopedRecords,
          uiState = uiState,
          viewModel = viewModel,
          selectedRecordId = null,
          onSelectRecord = onOpenDossier,
          modifier = Modifier
            .fillMaxHeight()
            .widthIn(max = 640.dp)
            .fillMaxWidth(),
        )
      }
    }
  }
}

@Composable
private fun FeedListColumn(
  scope: RecordTabScope,
  scopedRecords: List<CriminalRecordEntity>,
  uiState: DocketUiState,
  viewModel: DocketViewModel,
  selectedRecordId: String?,
  onSelectRecord: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val titleText = when (scope) {
    RecordTabScope.ALL -> "Public Records Hub"
    RecordTabScope.WARRANTS -> "Active Warrants"
    RecordTabScope.INVESTIGATIONS -> "Active Investigations"
  }
  val subtitleText = when (scope) {
    RecordTabScope.ALL -> "Local & regional warrants and open investigations"
    RecordTabScope.WARRANTS -> "${uiState.stats.activeWarrants} active warrant notices cached locally"
    RecordTabScope.INVESTIGATIONS -> "${uiState.stats.activeInvestigations} active investigations & open incidents"
  }

  Column(modifier = modifier) {
    // Top Header Row
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = titleText,
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = subtitleText,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      IconButton(
        onClick = { viewModel.syncAllSources() },
        enabled = !uiState.syncState.isSyncing,
        modifier = Modifier.testTag("header_sync_button"),
      ) {
        if (uiState.syncState.isSyncing) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
          )
        } else {
          Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = "Refresh local databases",
          )
        }
      }
    }

    AnimatedVisibility(visible = uiState.syncState.isSyncing) {
      LinearProgressIndicator(
        modifier = Modifier
          .fillMaxWidth()
          .height(3.dp),
      )
    }

    // Status Banner
    AnimatedVisibility(visible = uiState.syncState.statusBanner != null) {
      uiState.syncState.statusBanner?.let { banner ->
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
          shape = RoundedCornerShape(10.dp),
          color = if (uiState.syncState.isError) {
            MaterialTheme.colorScheme.errorContainer
          } else {
            MaterialTheme.colorScheme.primaryContainer
          },
        ) {
          Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = banner,
              style = MaterialTheme.typography.bodySmall,
              color = if (uiState.syncState.isError) {
                MaterialTheme.colorScheme.onErrorContainer
              } else {
                MaterialTheme.colorScheme.onPrimaryContainer
              },
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = { viewModel.dismissStatusBanner() },
              modifier = Modifier.testTag("dismiss_banner_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Dismiss message",
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }
    }

    // Search + Filters
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      DocketSearchBar(
        query = uiState.filter.searchQuery,
        onQueryChange = viewModel::updateSearchQuery,
      )

      if (scope == RecordTabScope.ALL) {
        StatsSummaryRow(stats = uiState.stats)
      }

      FilterChipsBar(
        filterState = uiState.filter,
        sources = uiState.sources,
        onToggleHighAlert = viewModel::toggleHighAlertOnly,
        onToggleBookmarked = viewModel::toggleBookmarkedOnly,
        onSelectSource = viewModel::selectSourceFilter,
        onClearAll = viewModel::clearAllFilters,
      )
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    if (scopedRecords.isEmpty()) {
      EmptyFeedState(
        isSyncing = uiState.syncState.isSyncing,
        hasFilters = uiState.filter.searchQuery.isNotBlank() ||
          uiState.filter.highAlertOnly ||
          uiState.filter.bookmarkedOnly ||
          uiState.filter.selectedSourceId != null,
        scope = scope,
        onClearFilters = viewModel::clearAllFilters,
        onSyncNow = viewModel::syncAllSources,
      )
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .testTag("records_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(scopedRecords, key = { it.id }) { record ->
          CriminalRecordCard(
            record = record,
            isSelected = record.id == selectedRecordId,
            onClick = { onSelectRecord(record.id) },
            onBookmarkToggle = { viewModel.toggleBookmark(record.id, record.isBookmarked) },
          )
        }
        item {
          Spacer(modifier = Modifier.height(6.dp))
          ComplianceDisclaimerCard()
          Spacer(modifier = Modifier.height(12.dp))
        }
      }
    }
  }
}

@Composable
private fun EmptyFeedState(
  isSyncing: Boolean,
  hasFilters: Boolean,
  scope: RecordTabScope,
  onClearFilters: () -> Unit,
  onSyncNow: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Icon(
      imageVector = when {
        hasFilters -> Icons.Default.SearchOff
        scope == RecordTabScope.WARRANTS -> Icons.Default.Gavel
        else -> Icons.Default.Policy
      },
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(56.dp),
    )
    Spacer(modifier = Modifier.height(14.dp))
    Text(
      text = when {
        isSyncing -> "Gathering public records…"
        hasFilters -> "No matching records found"
        else -> "No cached records yet"
      },
      style = MaterialTheme.typography.titleLarge,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = when {
        isSyncing -> "Querying connected regional and municipal databases into local storage."
        hasFilters -> "Try broadening your search query or clearing active database filters."
        else -> "Sync connected local and regional criminal databases to populate offline search."
      },
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(18.dp))
    if (hasFilters) {
      OutlinedButton(
        onClick = onClearFilters,
        modifier = Modifier.testTag("empty_clear_filters_button"),
      ) {
        Text("Clear All Filters")
      }
    } else if (!isSyncing) {
      Button(
        onClick = onSyncNow,
        modifier = Modifier.testTag("empty_sync_button"),
      ) {
        Icon(
          imageVector = Icons.Default.Refresh,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text("Gather Databases")
      }
    }
  }
}

@Composable
private fun EmptyPanePlaceholder() {
  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = "Select a warrant or active investigation from the left pane to view its dossier.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(32.dp),
    )
  }
}
