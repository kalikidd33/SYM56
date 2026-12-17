package com.example.data.repository

import com.example.data.local.CriminalRecordDao
import com.example.data.local.CriminalRecordEntity
import com.example.data.local.DataSourceDao
import com.example.data.local.DataSourceEntity
import com.example.data.model.SourceKind
import com.example.data.remote.NetworkClient
import com.example.data.remote.RecordMappers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import java.util.UUID

data class SyncSummary(
  val totalSynced: Int,
  val succeededSources: Int,
  val failedMessages: List<String>,
)

class CriminalDatabaseRepository(
  private val recordDao: CriminalRecordDao,
  private val sourceDao: DataSourceDao,
) {

  val allRecords: Flow<List<CriminalRecordEntity>> = recordDao.observeAllRecords()
  val allSources: Flow<List<DataSourceEntity>> = sourceDao.observeAllSources()

  fun observeRecord(recordId: String): Flow<CriminalRecordEntity?> =
    recordDao.observeRecordById(recordId)

  suspend fun ensureDefaultSourcesSeeded() {
    val defaults = listOf(
      DataSourceEntity(
        id = "fbi_wanted",
        name = "FBI Field Office Feed",
        jurisdictionLabel = "Regional US Field Offices",
        sourceKind = SourceKind.FBI_WANTED.name,
        endpointUrl = "https://api.fbi.gov/wanted/v1/list",
        regionFilter = "all",
        isEnabled = true,
        isBuiltIn = true,
      ),
      DataSourceEntity(
        id = "chicago_pd_open",
        name = "Chicago PD Open Incidents",
        jurisdictionLabel = "Chicago, IL • Municipal Open Data",
        sourceKind = SourceKind.SOCRATA_CHICAGO.name,
        endpointUrl = "https://data.cityofchicago.org/resource/ijzp-q8t2.json?\$where=arrest=false&\$order=date%20DESC&\$limit=40",
        regionFilter = "all",
        isEnabled = true,
        isBuiltIn = true,
      ),
      DataSourceEntity(
        id = "austin_pd_open",
        name = "Austin PD Crime Reports",
        jurisdictionLabel = "Austin, TX • Municipal Open Data",
        sourceKind = SourceKind.SOCRATA_AUSTIN.name,
        endpointUrl = "https://data.austintexas.gov/resource/fdj4-gpfu.json?\$order=occ_date%20DESC&\$limit=40",
        regionFilter = "all",
        isEnabled = true,
        isBuiltIn = true,
      ),
      DataSourceEntity(
        id = "interpol_red",
        name = "INTERPOL Red Notices",
        jurisdictionLabel = "International Arrest Warrants",
        sourceKind = SourceKind.INTERPOL_RED.name,
        endpointUrl = "https://ws-public.interpol.int/notices/v1/red",
        regionFilter = "all",
        isEnabled = true,
        isBuiltIn = true,
      ),
    )
    sourceDao.insertIfMissing(defaults)
  }

  suspend fun syncAllEnabledSources(): SyncSummary = coroutineScope {
    ensureDefaultSourcesSeeded()
    val enabled = sourceDao.getEnabledSources()
    if (enabled.isEmpty()) {
      return@coroutineScope SyncSummary(0, 0, listOf("No databases enabled. Enable at least one source in Databases."))
    }

    val outcomes = enabled.map { source ->
      async { syncSourceInternal(source) }
    }.awaitAll()

    val succeeded = outcomes.count { it.isSuccess }
    val total = outcomes.sumOf { it.getOrDefault(0) }
    val failures = outcomes.mapNotNull { res -> res.exceptionOrNull()?.message }
    SyncSummary(totalSynced = total, succeededSources = succeeded, failedMessages = failures)
  }

  suspend fun syncSingleSource(sourceId: String): Result<Int> {
    ensureDefaultSourcesSeeded()
    val source = sourceDao.getSourceById(sourceId)
      ?: return Result.failure(IllegalStateException("Source not found"))
    return syncSourceInternal(source)
  }

  private suspend fun syncSourceInternal(source: DataSourceEntity): Result<Int> {
    val now = System.currentTimeMillis()
    return try {
      val records: List<CriminalRecordEntity> = when (SourceKind.valueOf(source.sourceKind)) {
        SourceKind.FBI_WANTED -> {
          val fieldOfficeParam = source.regionFilter.takeIf { it.isNotBlank() && it != "all" }
          val response = NetworkClient.fbiWantedApi.listWanted(
            page = 1,
            pageSize = 40,
            fieldOffices = fieldOfficeParam,
          )
          response.items
            .filter { it.uid.isNotBlank() }
            .map { RecordMappers.fromFbiItem(it, source) }
        }

        SourceKind.INTERPOL_RED -> {
          val response = NetworkClient.interpolApi.listRedNotices(page = 1, resultPerPage = 30)
          response.embedded?.notices.orEmpty()
            .filter { it.entityId.isNotBlank() }
            .map { RecordMappers.fromInterpolSummary(it, source) }
        }

        SourceKind.SOCRATA_CHICAGO -> {
          val raw = NetworkClient.dynamicOpenDataApi.fetchRawJson(source.endpointUrl).string()
          RecordMappers.fromChicagoSocrataJson(raw, source)
        }

        SourceKind.SOCRATA_AUSTIN -> {
          val raw = NetworkClient.dynamicOpenDataApi.fetchRawJson(source.endpointUrl).string()
          RecordMappers.fromAustinSocrataJson(raw, source)
        }

        SourceKind.CUSTOM_SOCRATA -> {
          val raw = NetworkClient.dynamicOpenDataApi.fetchRawJson(source.endpointUrl).string()
          RecordMappers.fromCustomJson(raw, source)
        }
      }

      if (records.isNotEmpty()) {
        recordDao.upsertPreservingAnnotations(records)
      }
      val totalInDb = recordDao.countBySourceId(source.id)
      sourceDao.updateSyncResult(
        id = source.id,
        syncMillis = now,
        status = "Synced ${records.size} records",
        count = totalInDb,
      )
      Result.success(records.size)
    } catch (e: Exception) {
      val msg = "${source.name}: ${e.localizedMessage ?: "Network error"}"
      val existingCount = recordDao.countBySourceId(source.id)
      sourceDao.updateSyncResult(
        id = source.id,
        syncMillis = now,
        status = "Sync error: ${e.localizedMessage ?: "Connection failed"}",
        count = existingCount,
      )
      Result.failure(Exception(msg, e))
    }
  }

  suspend fun enrichInterpolDetailIfNeeded(recordId: String) {
    if (!recordId.startsWith("interpol_")) return
    val existing = recordDao.getRecordById(recordId) ?: return
    if (!existing.chargesOrSummary.contains("Open dossier to load full warrant charges")) return
    val entityId = recordId.removePrefix("interpol_")
    try {
      val detail = NetworkClient.interpolApi.getNoticeDetail(entityId)
      val enriched = RecordMappers.mergeInterpolDetail(existing, detail)
      recordDao.upsertPreservingAnnotations(listOf(enriched))
    } catch (_: Exception) {
      // Keep cached summary if offline or rate-limited
    }
  }

  suspend fun toggleBookmark(recordId: String, bookmarked: Boolean) {
    recordDao.setBookmarked(recordId, bookmarked)
  }

  suspend fun saveAnalystNote(recordId: String, note: String) {
    recordDao.setAnalystNote(recordId, note.trim())
  }

  suspend fun setSourceEnabled(sourceId: String, enabled: Boolean) {
    sourceDao.setEnabled(sourceId, enabled)
  }

  suspend fun setFbiRegionFilter(regionCode: String) {
    sourceDao.setRegionFilter("fbi_wanted", regionCode)
    val fbiSource = sourceDao.getSourceById("fbi_wanted")
    if (fbiSource != null && fbiSource.isEnabled) {
      syncSourceInternal(fbiSource)
    }
  }

  suspend fun addCustomLocalSource(
    name: String,
    jurisdictionLabel: String,
    endpointUrl: String,
  ): Result<DataSourceEntity> {
    val cleanUrl = endpointUrl.trim()
    if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
      return Result.failure(IllegalArgumentException("Endpoint URL must start with https:// or http://"))
    }
    val source = DataSourceEntity(
      id = "custom_${UUID.randomUUID().toString().take(8)}",
      name = name.trim(),
      jurisdictionLabel = jurisdictionLabel.trim().ifBlank { "Local Open-Data Portal" },
      sourceKind = SourceKind.CUSTOM_SOCRATA.name,
      endpointUrl = cleanUrl,
      isEnabled = true,
      isBuiltIn = false,
      lastSyncStatus = "Connecting…",
    )
    sourceDao.upsertSource(source)
    syncSourceInternal(source)
    return Result.success(source)
  }

  suspend fun deleteCustomSource(sourceId: String) {
    recordDao.deleteBySourceId(sourceId)
    sourceDao.deleteCustomSource(sourceId)
  }
}
