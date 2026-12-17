package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.CriminalRecordEntity
import com.example.data.model.RecordType
import com.example.ui.DocketViewModel
import com.example.ui.components.ComplianceDisclaimerCard
import com.example.ui.theme.LocalDocketColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DossierDetailScreen(
  recordId: String,
  viewModel: DocketViewModel,
  showBackNavigation: Boolean,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val record by viewModel.observeRecord(recordId).collectAsStateWithLifecycle(initialValue = null)

  LaunchedEffect(recordId) {
    viewModel.loadDossierDetailsIfNeeded(recordId)
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = record?.caseNumber ?: "Case Dossier",
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            record?.sourceName?.let { src ->
              Text(
                text = src,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        },
        navigationIcon = {
          if (showBackNavigation) {
            IconButton(
              onClick = onBack,
              modifier = Modifier.testTag("dossier_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
              )
            }
          }
        },
        actions = {
          record?.let { item ->
            IconButton(
              onClick = { viewModel.toggleBookmark(item.id, item.isBookmarked) },
              modifier = Modifier.testTag("dossier_bookmark_button"),
            ) {
              Icon(
                imageVector = if (item.isBookmarked) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = if (item.isBookmarked) "Remove bookmark" else "Save dossier",
                tint = if (item.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
      )
    },
  ) { innerPadding ->
    val current = record
    if (current == null) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Select a warrant or investigation record to inspect details.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      DossierDetailBody(
        record = current,
        onSaveNote = { note -> viewModel.saveAnalystNote(current.id, note) },
        modifier = Modifier.padding(innerPadding),
      )
    }
  }
}

@Composable
fun DossierDetailBody(
  record: CriminalRecordEntity,
  onSaveNote: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val docketColors = LocalDocketColors.current
  val isWarrant = record.recordType == RecordType.ACTIVE_WARRANT.name
  val badgeBg = if (isWarrant) docketColors.warrantBg else docketColors.investigationBg
  val badgeFg = if (isWarrant) docketColors.warrantFg else docketColors.investigationFg

  var noteText by remember(record.id, record.analystNote) { mutableStateOf(record.analystNote) }
  var noteSavedRecently by remember { mutableStateOf(false) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Portrait / Hero Header Card
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surface,
      border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top,
      ) {
        if (!record.imageUrl.isNullOrBlank()) {
          AsyncImage(
            model = record.imageUrl,
            contentDescription = "Subject photograph for ${record.title}",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .size(92.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant),
          )
        } else {
          Box(
            modifier = Modifier
              .size(72.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(badgeBg),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (isWarrant) Icons.Default.Gavel else Icons.Default.Policy,
              contentDescription = null,
              tint = badgeFg,
              modifier = Modifier.size(32.dp),
            )
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = badgeBg,
          ) {
            Text(
              text = if (isWarrant) "ACTIVE WARRANT" else "ACTIVE INVESTIGATION",
              style = MaterialTheme.typography.labelSmall,
              color = badgeFg,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          Text(
            text = record.title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Case ID: ${record.caseNumber}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // Caution / Alert Callout
    if (record.cautionNotice.isNotBlank()) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = "Caution warning",
            tint = MaterialTheme.colorScheme.onErrorContainer,
          )
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Public Safety Caution",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
              text = record.cautionNotice,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
          }
        }
      }
    }

    // Reward Callout
    if (record.rewardText.isNotBlank()) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Default.MonetizationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
          )
          Text(
            text = record.rewardText,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
      }
    }

    // Metadata Grid
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surface,
      border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        MetadataRow(label = "Jurisdiction", value = record.jurisdiction)
        MetadataRow(label = "Location", value = record.locationText.ifBlank { "Unspecified" })
        MetadataRow(label = "Database Source", value = record.sourceName)
        if (record.publishedDate.isNotBlank()) {
          MetadataRow(label = "Record Date", value = record.publishedDate)
        }
        if (record.aliases.isNotBlank()) {
          MetadataRow(label = "Known Aliases", value = record.aliases)
        }
        if (record.physicalDescriptors.isNotBlank()) {
          MetadataRow(label = "Descriptors / Codes", value = record.physicalDescriptors)
        }
      }
    }

    // Charges & Narrative Details
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surface,
      border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Charges & Case Summary",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = record.chargesOrSummary,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (record.details.isNotBlank() && record.details != record.chargesOrSummary) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Extended Investigation Notes",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = record.details,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // Local Analyst Research Note (stored in Room)
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surface,
      border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Local Research Note",
          style = MaterialTheme.typography.titleMedium,
        )
        OutlinedTextField(
          value = noteText,
          onValueChange = {
            noteText = it
            noteSavedRecently = false
          },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("analyst_note_input"),
          placeholder = { Text("Add cross-references, local docket links, or verification notes…") },
          minLines = 3,
          shape = RoundedCornerShape(12.dp),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (noteSavedRecently) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = docketColors.syncedFg,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Saved to local database",
                style = MaterialTheme.typography.bodySmall,
                color = docketColors.syncedFg,
              )
            }
          } else {
            Spacer(modifier = Modifier.width(1.dp))
          }
          Button(
            onClick = {
              onSaveNote(noteText)
              noteSavedRecently = true
            },
            modifier = Modifier.testTag("save_note_button"),
          ) {
            Text("Save Note")
          }
        }
      }
    }

    // External Public Source Link
    if (!record.externalUrl.isNullOrBlank()) {
      OutlinedButton(
        onClick = {
          val intent = Intent(Intent.ACTION_VIEW, Uri.parse(record.externalUrl))
          context.startActivity(intent)
        },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("open_official_source_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.OpenInNew,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text("View Original Public Record")
      }
    }

    ComplianceDisclaimerCard()
    Spacer(modifier = Modifier.height(16.dp))
  }
}

@Composable
private fun MetadataRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.Top,
  ) {
    Row(
      modifier = Modifier.width(118.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (label == "Location") {
        Icon(
          imageVector = Icons.Default.LocationOn,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.tertiary,
          modifier = Modifier.size(14.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.weight(1f),
    )
  }
}
