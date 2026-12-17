package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CriminalRecordEntity
import com.example.data.local.DataSourceEntity
import com.example.data.model.RecordType
import com.example.ui.DashboardStats
import com.example.ui.DocketFilterState
import com.example.ui.theme.LocalDocketColors

@Composable
fun DocketSearchBar(
  query: String,
  onQueryChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val focusManager = LocalFocusManager.current
  OutlinedTextField(
    value = query,
    onValueChange = onQueryChange,
    modifier = modifier
      .fillMaxWidth()
      .testTag("search_input"),
    placeholder = {
      Text(
        text = stringResource(R.string.search_placeholder),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    },
    leadingIcon = {
      Icon(
        imageVector = Icons.Default.Search,
        contentDescription = "Search records",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
    trailingIcon = {
      if (query.isNotEmpty()) {
        IconButton(
          onClick = { onQueryChange("") },
          modifier = Modifier.testTag("clear_search_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Clear search",
          )
        }
      }
    },
    singleLine = true,
    shape = RoundedCornerShape(14.dp),
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
    colors = OutlinedTextFieldDefaults.colors(
      focusedContainerColor = MaterialTheme.colorScheme.surface,
      unfocusedContainerColor = MaterialTheme.colorScheme.surface,
      focusedBorderColor = MaterialTheme.colorScheme.primary,
      unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    ),
  )
}

@Composable
fun StatsSummaryRow(
  stats: DashboardStats,
  modifier: Modifier = Modifier,
) {
  val docketColors = LocalDocketColors.current
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    StatMiniTile(
      label = "Warrants",
      value = stats.activeWarrants.toString(),
      accentBg = docketColors.warrantBg,
      accentFg = docketColors.warrantFg,
      modifier = Modifier.weight(1f),
    )
    StatMiniTile(
      label = "Investigations",
      value = stats.activeInvestigations.toString(),
      accentBg = docketColors.investigationBg,
      accentFg = docketColors.investigationFg,
      modifier = Modifier.weight(1f),
    )
    StatMiniTile(
      label = "High Alert",
      value = stats.highAlertCount.toString(),
      accentBg = MaterialTheme.colorScheme.primaryContainer,
      accentFg = MaterialTheme.colorScheme.onPrimaryContainer,
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun StatMiniTile(
  label: String,
  value: String,
  accentBg: androidx.compose.ui.graphics.Color,
  accentFg: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = accentBg,
      ) {
        Text(
          text = value,
          style = MaterialTheme.typography.titleMedium,
          color = accentFg,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun FilterChipsBar(
  filterState: DocketFilterState,
  sources: List<DataSourceEntity>,
  onToggleHighAlert: () -> Unit,
  onToggleBookmarked: () -> Unit,
  onSelectSource: (String?) -> Unit,
  onClearAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val hasActiveFilters = filterState.highAlertOnly ||
    filterState.bookmarkedOnly ||
    filterState.selectedSourceId != null ||
    filterState.searchQuery.isNotBlank()

  Row(
    modifier = modifier
      .fillMaxWidth()
      .horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    FilterChip(
      selected = filterState.highAlertOnly,
      onClick = onToggleHighAlert,
      label = { Text("High Alert") },
      leadingIcon = {
        Icon(
          imageVector = Icons.Default.Warning,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
      },
      modifier = Modifier.testTag("filter_high_alert_chip"),
      colors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onErrorContainer,
      ),
    )

    FilterChip(
      selected = filterState.bookmarkedOnly,
      onClick = onToggleBookmarked,
      label = { Text("Saved") },
      leadingIcon = {
        Icon(
          imageVector = Icons.Default.Bookmark,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
      },
      modifier = Modifier.testTag("filter_bookmarked_chip"),
    )

    sources.filter { it.isEnabled }.forEach { source ->
      val selected = filterState.selectedSourceId == source.id
      FilterChip(
        selected = selected,
        onClick = { onSelectSource(source.id) },
        label = {
          Text(
            text = source.name.substringBefore(" Open").substringBefore(" Field"),
            maxLines = 1,
          )
        },
        modifier = Modifier.testTag("filter_source_${source.id}"),
      )
    }

    AnimatedVisibility(visible = hasActiveFilters) {
      TextButton(
        onClick = onClearAll,
        modifier = Modifier.testTag("clear_filters_button"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
      ) {
        Text(stringResource(R.string.clear_filters))
      }
    }
  }
}

@Composable
fun CriminalRecordCard(
  record: CriminalRecordEntity,
  isSelected: Boolean = false,
  onClick: () -> Unit,
  onBookmarkToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val docketColors = LocalDocketColors.current
  val isWarrant = record.recordType == RecordType.ACTIVE_WARRANT.name
  val badgeBg = if (isWarrant) docketColors.warrantBg else docketColors.investigationBg
  val badgeFg = if (isWarrant) docketColors.warrantFg else docketColors.investigationFg
  val badgeLabel = if (isWarrant) "ACTIVE WARRANT" else "INVESTIGATION"

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("record_card_${record.id}")
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
      } else {
        MaterialTheme.colorScheme.surface
      },
    ),
    border = androidx.compose.foundation.BorderStroke(
      width = if (isSelected) 1.5.dp else 1.dp,
      color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Row(modifier = Modifier.fillMaxWidth()) {
      // Left vertical status rail
      Box(
        modifier = Modifier
          .width(5.dp)
          .height(148.dp)
          .background(badgeFg),
      )

      Column(
        modifier = Modifier
          .weight(1f)
          .padding(start = 12.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        // Header row: Badge + Case # + Bookmark
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = badgeBg,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = if (isWarrant) Icons.Default.Gavel else Icons.Default.Policy,
                  contentDescription = null,
                  tint = badgeFg,
                  modifier = Modifier.size(12.dp),
                )
                Text(
                  text = badgeLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = badgeFg,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
            Text(
              text = record.caseNumber,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          IconButton(
            onClick = onBookmarkToggle,
            modifier = Modifier.testTag("bookmark_button_${record.id}"),
          ) {
            Icon(
              imageVector = if (record.isBookmarked) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
              contentDescription = if (record.isBookmarked) "Remove bookmark" else "Bookmark record",
              tint = if (record.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
        }

        // Body row: Optional portrait thumbnail + Title & Summary
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.Top,
        ) {
          if (!record.imageUrl.isNullOrBlank()) {
            AsyncImage(
              model = record.imageUrl,
              contentDescription = "Subject photo for ${record.title}",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            )
          } else {
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = if (isWarrant) Icons.Default.Gavel else Icons.Outlined.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
              )
            }
          }

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = record.title,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = record.chargesOrSummary,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        // Footer: Jurisdiction + Caution/Date
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(end = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Default.LocationOn,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = record.jurisdiction,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (record.isHighAlert) {
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(badgeFg),
              )
            }
            if (record.publishedDate.isNotBlank()) {
              Text(
                text = record.publishedDate,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun ComplianceDisclaimerCard(modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Icon(
        imageVector = Icons.Default.Info,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = stringResource(R.string.disclaimer_banner),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
