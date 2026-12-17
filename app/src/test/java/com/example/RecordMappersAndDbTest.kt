package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.DataSourceEntity
import com.example.data.model.RecordType
import com.example.data.model.SourceKind
import com.example.data.remote.FbiWantedItem
import com.example.data.remote.RecordMappers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RecordMappersAndDbTest {

  private lateinit var db: AppDatabase

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun fbiMapperClassifiesFugitivesAsWarrantsAndSeekingInfoAsInvestigations() {
    val source = DataSourceEntity(
      id = "fbi_wanted",
      name = "FBI Field Office Feed",
      jurisdictionLabel = "Regional US Field Offices",
      sourceKind = SourceKind.FBI_WANTED.name,
      endpointUrl = "https://api.fbi.gov/wanted/v1/list",
    )

    val fugitive = FbiWantedItem(
      uid = "abc1234567",
      title = "DOE, JOHN",
      description = "Unlawful Flight to Avoid Prosecution",
      caution = "<p>Armed and dangerous</p>",
      posterClassification = "ten",
      fieldOffices = listOf("miami"),
    )
    val seekingInfo = FbiWantedItem(
      uid = "xyz9876543",
      title = "BANK ROBBERY SUSPECT",
      description = "Seeking public assistance identifying suspect",
      posterClassification = "seeking-information",
      fieldOffices = listOf("chicago"),
    )

    val mappedWarrant = RecordMappers.fromFbiItem(fugitive, source)
    val mappedInv = RecordMappers.fromFbiItem(seekingInfo, source)

    assertEquals(RecordType.ACTIVE_WARRANT.name, mappedWarrant.recordType)
    assertTrue(mappedWarrant.isHighAlert)
    assertEquals("Armed and dangerous", mappedWarrant.cautionNotice)

    assertEquals(RecordType.ACTIVE_INVESTIGATION.name, mappedInv.recordType)
    assertTrue(mappedInv.jurisdiction.contains("Chicago"))
  }

  @Test
  fun chicagoAndCustomMappersParseJsonCorrectly() {
    val chiSource = DataSourceEntity(
      id = "chicago_pd_open",
      name = "Chicago PD Open Incidents",
      jurisdictionLabel = "Chicago, IL",
      sourceKind = SourceKind.SOCRATA_CHICAGO.name,
      endpointUrl = "https://data.cityofchicago.org/resource/ijzp-q8t2.json",
    )
    val chiJson = """
      [
        {
          "case_number": "JH123456",
          "primary_type": "ROBBERY",
          "description": "ARMED - HANDGUN",
          "block": "012XX S STATE ST",
          "district": "001",
          "beat": "0131",
          "date": "2026-11-10T14:20:00.000",
          "arrest": false
        }
      ]
    """.trimIndent()

    val chiRecords = RecordMappers.fromChicagoSocrataJson(chiJson, chiSource)
    assertEquals(1, chiRecords.size)
    assertEquals(RecordType.ACTIVE_INVESTIGATION.name, chiRecords[0].recordType)
    assertEquals("JH123456", chiRecords[0].caseNumber)
    assertTrue(chiRecords[0].isHighAlert)

    val customSource = DataSourceEntity(
      id = "custom_1",
      name = "County Warrants",
      jurisdictionLabel = "Travis County, TX",
      sourceKind = SourceKind.CUSTOM_SOCRATA.name,
      endpointUrl = "https://example.org/warrants.json",
    )
    val customJson = """
      [
        {
          "warrant_number": "W-2026-991",
          "name": "SMITH, ALEX",
          "charge": "Felony Bench Warrant - Grand Theft",
          "city": "Austin, TX",
          "status": "Active Warrant"
        }
      ]
    """.trimIndent()

    val customRecords = RecordMappers.fromCustomJson(customJson, customSource)
    assertEquals(1, customRecords.size)
    assertEquals(RecordType.ACTIVE_WARRANT.name, customRecords[0].recordType)
    assertEquals("W-2026-991", customRecords[0].caseNumber)
  }

  @Test
  fun upsertPreservesBookmarksAndAnalystNotesAcrossResync() = runBlocking {
    val source = DataSourceEntity(
      id = "fbi_wanted",
      name = "FBI Field Office Feed",
      jurisdictionLabel = "National",
      sourceKind = SourceKind.FBI_WANTED.name,
      endpointUrl = "https://api.fbi.gov/wanted/v1/list",
    )
    val item = FbiWantedItem(uid = "uid001", title = "TEST SUBJECT", description = "Initial")
    val initialRecord = RecordMappers.fromFbiItem(item, source)

    val dao = db.criminalRecordDao()
    dao.upsertPreservingAnnotations(listOf(initialRecord))
    dao.setBookmarked(initialRecord.id, true)
    dao.setAnalystNote(initialRecord.id, "Verified local docket cross-ref")

    val refreshedItem = item.copy(description = "Updated description from server")
    val refreshedRecord = RecordMappers.fromFbiItem(refreshedItem, source)
    dao.upsertPreservingAnnotations(listOf(refreshedRecord))

    val stored = dao.observeAllRecords().first().single()
    assertTrue(stored.isBookmarked)
    assertEquals("Verified local docket cross-ref", stored.analystNote)
    assertEquals("Updated description from server", stored.chargesOrSummary)
  }
}
