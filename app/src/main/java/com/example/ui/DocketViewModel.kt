package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.CriminalRecordEntity
import com.example.data.local.DataSourceEntity
import com.example.data.model.RecordType
import com.example.data.repository.CriminalDatabaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RecordTabScope {
  ALL,
  WARRANTS,
  INVESTIGATIONS,
}

data class DocketFilterState(
  val searchQuery: String = "",
  val highAlertOnly: Boolean = false,
  val bookmarkedOnly: Boolean = false,
  val selectedSourceId: String? = null,
)

data class DashboardStats(
  val totalRecords: Int = 0,
  val activeWarrants: Int = 0,
  val activeInvestigations: Int = 0,
  val highAlertCount: Int = 0,
  val bookmarkedCount: Int = 0,
)

data class SyncUiState(
  val isSyncing: Boolean = false,
  val statusBanner: String? = null,
  val isError: Boolean = false,
  val lastCompletedMillis: Long = 0L,
)

data class DocketUiState(
  val records: List<CriminalRecordEntity> = emptyList(),
  val sources: List<DataSourceEntity> = emptyList(),
  val stats: DashboardStats = DashboardStats(),
  val filter: DocketFilterState = DocketFilterState(),
  val syncState: SyncUiState = SyncUiState(),
)

class DocketViewModel(application: Application) : AndroidViewModel(application) {

  private val repository: CriminalDatabaseRepository by lazy {
    val db = AppDatabase.getInstance(application)
    CriminalDatabaseRepository(db.criminalRecordDao(), db.dataSourceDao())
  }

  private val filterState = MutableStateFlow(DocketFilterState())
  private val syncState = MutableStateFlow(SyncUiState())

  val uiState: StateFlow<DocketUiState> = combine(
    repository.allRecords,
    repository.allSources,
    filterState,
    syncState,
  ) { allRecords, sources, filter, sync ->
    val stats = DashboardStats(
      totalRecords = allRecords.size,
      activeWarrants = allRecords.count { it.recordType == RecordType.ACTIVE_WARRANT.name },
      activeInvestigations = allRecords.count { it.recordType == RecordType.ACTIVE_INVESTIGATION.name },
      highAlertCount = allRecords.count { it.isHighAlert },
      bookmarkedCount = allRecords.count { it.isBookmarked },
    )

    val q = filter.searchQuery.trim().lowercase()
    val filtered = allRecords.filter { rec ->
      val matchesHigh = !filter.highAlertOnly || rec.isHighAlert
      val matchesBookmark = !filter.bookmarkedOnly || rec.isBookmarked
      val matchesSource = filter.selectedSourceId == null || rec.sourceId == filter.selectedSourceId
      val matchesQuery = q.isEmpty() ||
        rec.title.lowercase().contains(q) ||
        rec.caseNumber.lowercase().contains(q) ||
        rec.chargesOrSummary.lowercase().contains(q) ||
        rec.jurisdiction.lowercase().contains(q) ||
        rec.locationText.lowercase().contains(q) ||
        rec.aliases.lowercase().contains(q) ||
        rec.sourceName.lowercase().contains(q)
      matchesHigh && matchesBookmark && matchesSource && matchesQuery
    }

    DocketUiState(
      records = filtered,
      sources = sources,
      stats = stats,
      filter = filter,
      syncState = sync,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = DocketUiState(),
  )

  init {
    viewModelScope.launch {
      repository.ensureDefaultSourcesSeeded()
      syncAllSources()
    }
  }

  fun observeRecord(recordId: String) = repository.observeRecord(recordId)

  fun loadDossierDetailsIfNeeded(recordId: String) {
    viewModelScope.launch {
      repository.enrichInterpolDetailIfNeeded(recordId)
    }
  }

  fun updateSearchQuery(query: String) {
    filterState.update { it.copy(searchQuery = query) }
  }

  fun toggleHighAlertOnly() {
    filterState.update { it.copy(highAlertOnly = !it.highAlertOnly) }
  }

  fun toggleBookmarkedOnly() {
    filterState.update { it.copy(bookmarkedOnly = !it.bookmarkedOnly) }
  }

  fun selectSourceFilter(sourceId: String?) {
    filterState.update {
      val next = if (it.selectedSourceId == sourceId) null else sourceId
      it.copy(selectedSourceId = next)
    }
  }

  fun clearAllFilters() {
    filterState.value = DocketFilterState()
  }

  fun syncAllSources() {
    if (syncState.value.isSyncing) return
    viewModelScope.launch {
      syncState.update { it.copy(isSyncing = true, statusBanner = null, isError = false) }
      val result = repository.syncAllEnabledSources()
      val banner = when {
        result.succeededSources > 0 && result.failedMessages.isEmpty() ->
          "Gathered ${result.totalSynced} records across ${result.succeededSources} public databases."
        result.succeededSources > 0 ->
          "Gathered ${result.totalSynced} records (${result.failedMessages.size} source error)."
        else ->
          result.failedMessages.firstOrNull() ?: "Unable to reach remote databases. Showing local cache."
      }
      syncState.value = SyncUiState(
        isSyncing = false,
        statusBanner = banner,
        isError = result.succeededSources == 0,
        lastCompletedMillis = System.currentTimeMillis(),
      )
    }
  }

  fun syncSingleSource(sourceId: String) {
    viewModelScope.launch {
      syncState.update { it.copy(isSyncing = true, statusBanner = null) }
      val res = repository.syncSingleSource(sourceId)
      syncState.value = if (res.isSuccess) {
        SyncUiState(
          isSyncing = false,
          statusBanner = "Synced ${res.getOrDefault(0)} records from database.",
          isError = false,
          lastCompletedMillis = System.currentTimeMillis(),
        )
      } else {
        SyncUiState(
          isSyncing = false,
          statusBanner = res.exceptionOrNull()?.message ?: "Sync failed.",
          isError = true,
          lastCompletedMillis = System.currentTimeMillis(),
        )
      }
    }
  }

  fun dismissStatusBanner() {
    syncState.update { it.copy(statusBanner = null) }
  }

  fun toggleBookmark(recordId: String, current: Boolean) {
    viewModelScope.launch {
      repository.toggleBookmark(recordId, !current)
    }
  }

  fun saveAnalystNote(recordId: String, note: String) {
    viewModelScope.launch {
      repository.saveAnalystNote(recordId, note)
    }
  }

  fun setSourceEnabled(sourceId: String, enabled: Boolean) {
    viewModelScope.launch {
      repository.setSourceEnabled(sourceId, enabled)
    }
  }

  fun updateFbiRegionFilter(regionCode: String) {
    viewModelScope.launch {
      syncState.update { it.copy(isSyncing = true) }
      repository.setFbiRegionFilter(regionCode)
      syncState.update {
        it.copy(
          isSyncing = false,
          statusBanner = "Updated FBI regional field office filter.",
          isError = false,
        )
      }
    }
  }

  fun addCustomSource(
    name: String,
    jurisdiction: String,
    endpointUrl: String,
    onResult: (Result<Unit>) -> Unit,
  ) {
    viewModelScope.launch {
      syncState.update { it.copy(isSyncing = true) }
      val res = repository.addCustomLocalSource(name, jurisdiction, endpointUrl)
      syncState.update { it.copy(isSyncing = false) }
      onResult(res.map { Unit })
    }
  }

  fun deleteCustomSource(sourceId: String) {
    viewModelScope.launch {
      repository.deleteCustomSource(sourceId)
    }
  }
}
