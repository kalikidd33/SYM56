package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CriminalRecordDao {

  @Query(
    """
    SELECT * FROM criminal_records
    ORDER BY isBookmarked DESC, isHighAlert DESC, syncedAtMillis DESC, title ASC
    """
  )
  fun observeAllRecords(): Flow<List<CriminalRecordEntity>>

  @Query("SELECT * FROM criminal_records WHERE id = :recordId LIMIT 1")
  fun observeRecordById(recordId: String): Flow<CriminalRecordEntity?>

  @Query("SELECT * FROM criminal_records WHERE id = :recordId LIMIT 1")
  suspend fun getRecordById(recordId: String): CriminalRecordEntity?

  @Query("SELECT id, isBookmarked, analystNote FROM criminal_records WHERE isBookmarked = 1 OR analystNote != ''")
  suspend fun getUserAnnotations(): List<UserAnnotationRow>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(records: List<CriminalRecordEntity>)

  @Transaction
  suspend fun upsertPreservingAnnotations(records: List<CriminalRecordEntity>) {
    if (records.isEmpty()) return
    val annotations = getUserAnnotations().associateBy { it.id }
    val merged = records.map { record ->
      val saved = annotations[record.id]
      if (saved != null) {
        record.copy(
          isBookmarked = saved.isBookmarked,
          analystNote = saved.analystNote,
        )
      } else {
        record
      }
    }
    upsertAll(merged)
  }

  @Query("UPDATE criminal_records SET isBookmarked = :bookmarked WHERE id = :recordId")
  suspend fun setBookmarked(recordId: String, bookmarked: Boolean)

  @Query("UPDATE criminal_records SET analystNote = :note WHERE id = :recordId")
  suspend fun setAnalystNote(recordId: String, note: String)

  @Query("DELETE FROM criminal_records WHERE sourceId = :sourceId")
  suspend fun deleteBySourceId(sourceId: String)

  @Query("SELECT COUNT(*) FROM criminal_records WHERE sourceId = :sourceId")
  suspend fun countBySourceId(sourceId: String): Int
}

data class UserAnnotationRow(
  val id: String,
  val isBookmarked: Boolean,
  val analystNote: String,
)

@Dao
interface DataSourceDao {

  @Query("SELECT * FROM data_sources ORDER BY isBuiltIn DESC, name ASC")
  fun observeAllSources(): Flow<List<DataSourceEntity>>

  @Query("SELECT * FROM data_sources WHERE isEnabled = 1 ORDER BY isBuiltIn DESC, name ASC")
  suspend fun getEnabledSources(): List<DataSourceEntity>

  @Query("SELECT * FROM data_sources WHERE id = :id LIMIT 1")
  suspend fun getSourceById(id: String): DataSourceEntity?

  @Query("SELECT COUNT(*) FROM data_sources")
  suspend fun countSources(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSource(source: DataSourceEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertIfMissing(sources: List<DataSourceEntity>)

  @Query("UPDATE data_sources SET isEnabled = :enabled WHERE id = :id")
  suspend fun setEnabled(id: String, enabled: Boolean)

  @Query("UPDATE data_sources SET regionFilter = :regionFilter WHERE id = :id")
  suspend fun setRegionFilter(id: String, regionFilter: String)

  @Query(
    """
    UPDATE data_sources
    SET lastSyncMillis = :syncMillis, lastSyncStatus = :status, recordCount = :count
    WHERE id = :id
    """
  )
  suspend fun updateSyncResult(id: String, syncMillis: Long, status: String, count: Int)

  @Query("DELETE FROM data_sources WHERE id = :id AND isBuiltIn = 0")
  suspend fun deleteCustomSource(id: String)
}
