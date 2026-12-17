package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "criminal_records")
data class CriminalRecordEntity(
  @PrimaryKey val id: String,
  val recordType: String,
  val caseNumber: String,
  val title: String,
  val chargesOrSummary: String,
  val details: String,
  val cautionNotice: String,
  val isHighAlert: Boolean,
  val rewardText: String,
  val jurisdiction: String,
  val locationText: String,
  val sourceId: String,
  val sourceName: String,
  val publishedDate: String,
  val physicalDescriptors: String,
  val aliases: String,
  val imageUrl: String?,
  val externalUrl: String?,
  val isBookmarked: Boolean = false,
  val analystNote: String = "",
  val syncedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "data_sources")
data class DataSourceEntity(
  @PrimaryKey val id: String,
  val name: String,
  val jurisdictionLabel: String,
  val sourceKind: String,
  val endpointUrl: String,
  val regionFilter: String = "all",
  val isEnabled: Boolean = true,
  val isBuiltIn: Boolean = true,
  val lastSyncMillis: Long = 0L,
  val lastSyncStatus: String = "Not synced yet",
  val recordCount: Int = 0,
)
