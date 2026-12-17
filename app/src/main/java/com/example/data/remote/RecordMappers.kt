package com.example.data.remote

import com.example.data.local.CriminalRecordEntity
import com.example.data.local.DataSourceEntity
import com.example.data.model.RecordType
import org.json.JSONArray
import org.json.JSONObject

object RecordMappers {

  fun stripHtml(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return raw
      .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
      .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n\n")
      .replace(Regex("<[^>]+>"), " ")
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")
      .replace("&quot;", "\"")
      .replace("&#39;", "'")
      .replace("&nbsp;", " ")
      .replace(Regex("[ \\t]+"), " ")
      .replace(Regex("\\n{3,}"), "\n\n")
      .trim()
  }

  fun fromFbiItem(item: FbiWantedItem, source: DataSourceEntity): CriminalRecordEntity {
    val poster = item.posterClassification?.lowercase().orEmpty()
    val subjectsLower = item.subjects.orEmpty().joinToString(" ").lowercase()
    val isInvestigation =
      poster.contains("seeking") ||
        poster.contains("unknown") ||
        poster.contains("vicap") ||
        poster.contains("ecap") ||
        poster.contains("missing") ||
        poster.contains("assistance") ||
        subjectsLower.contains("seeking information") ||
        subjectsLower.contains("missing")

    val recordType = if (isInvestigation) {
      RecordType.ACTIVE_INVESTIGATION.name
    } else {
      RecordType.ACTIVE_WARRANT.name
    }

    val fieldOfficeList = item.fieldOffices.orEmpty()
      .filter { it.isNotBlank() }
      .joinToString(", ") { formatFieldOffice(it) }
    val jurisdiction = if (fieldOfficeList.isNotBlank()) {
      "FBI • $fieldOfficeList"
    } else {
      "FBI • National / Multi-Regional"
    }

    val cautionText = stripHtml(item.caution)
    val reward = stripHtml(item.rewardText)
    val isHighAlert = cautionText.isNotBlank() ||
      poster.contains("ten") ||
      reward.isNotBlank()

    val descriptors = buildList {
      item.sex?.takeIf { it.isNotBlank() }?.let { add("Sex: $it") }
      item.race?.takeIf { it.isNotBlank() }?.let { add("Race: $it") }
      item.eyes?.takeIf { it.isNotBlank() }?.let { add("Eyes: $it") }
      item.hair?.takeIf { it.isNotBlank() }?.let { add("Hair: $it") }
      if (item.heightMin != null || item.heightMax != null) {
        val h = listOfNotNull(item.heightMin, item.heightMax).distinct().joinToString("-")
        add("Height: $h in")
      }
      if (item.weightMin != null || item.weightMax != null) {
        val w = listOfNotNull(item.weightMin, item.weightMax).distinct().joinToString("-")
        add("Weight: $w lbs")
      }
      item.datesOfBirthUsed?.takeIf { it.isNotEmpty() }?.let {
        add("DOB: ${it.joinToString(", ")}")
      }
      item.nationality?.takeIf { it.isNotBlank() }?.let { add("Nationality: $it") }
      item.scarsAndMarks?.takeIf { it.isNotBlank() }?.let { add("Marks: ${stripHtml(it)}") }
    }.joinToString(" • ")

    val image = item.images?.firstOrNull()?.let { it.large ?: it.original ?: it.thumb }
    val shortCase = "FBI-${item.uid.take(8).uppercase()}"
    val summary = stripHtml(item.description).ifBlank {
      item.subjects?.joinToString(" • ").orEmpty().ifBlank { "Active federal public notice" }
    }

    return CriminalRecordEntity(
      id = "fbi_${item.uid}",
      recordType = recordType,
      caseNumber = shortCase,
      title = item.title?.trim().orEmpty().ifBlank { "Unnamed Notice" },
      chargesOrSummary = summary,
      details = stripHtml(item.details).ifBlank { summary },
      cautionNotice = cautionText,
      isHighAlert = isHighAlert,
      rewardText = reward,
      jurisdiction = jurisdiction,
      locationText = item.placeOfBirth?.takeIf { it.isNotBlank() } ?: fieldOfficeList.ifBlank { "Regional" },
      sourceId = source.id,
      sourceName = source.name,
      publishedDate = item.publication?.take(10).orEmpty(),
      physicalDescriptors = descriptors,
      aliases = item.aliases.orEmpty().filter { it.isNotBlank() }.joinToString(", "),
      imageUrl = image,
      externalUrl = item.url,
    )
  }

  fun fromInterpolSummary(item: InterpolNoticeSummary, source: DataSourceEntity): CriminalRecordEntity {
    val fullName = listOfNotNull(item.forename?.trim(), item.name?.trim())
      .filter { it.isNotBlank() }
      .joinToString(" ")
      .ifBlank { "Subject ${item.entityId}" }

    val nationalities = item.nationalities.orEmpty().joinToString(", ").ifBlank { "International" }
    val thumb = item.links?.thumbnail?.href

    return CriminalRecordEntity(
      id = "interpol_${item.entityId}",
      recordType = RecordType.ACTIVE_WARRANT.name,
      caseNumber = "INT-${item.entityId}",
      title = fullName,
      chargesOrSummary = "Active INTERPOL Red Notice arrest warrant ($nationalities). Open dossier to load full warrant charges.",
      details = "Issued via INTERPOL Red Notices public database. Entity ID: ${item.entityId}.",
      cautionNotice = "Active International Arrest Warrant",
      isHighAlert = true,
      rewardText = "",
      jurisdiction = "INTERPOL • $nationalities",
      locationText = nationalities,
      sourceId = source.id,
      sourceName = source.name,
      publishedDate = item.entityId.substringBefore("/", ""),
      physicalDescriptors = item.dateOfBirth?.let { "DOB: $it" }.orEmpty(),
      aliases = "",
      imageUrl = thumb,
      externalUrl = "https://www.interpol.int/How-we-work/Notices/Red-Notices/View-Red-Notices#${item.entityId}",
    )
  }

  fun mergeInterpolDetail(
    existing: CriminalRecordEntity,
    detail: InterpolNoticeDetail,
  ): CriminalRecordEntity {
    val warrantText = detail.arrestWarrants.orEmpty().joinToString("\n\n") { w ->
      val country = w.issuingCountryId ?: "Unknown Jurisdiction"
      val charge = w.chargeTranslation?.takeIf { it.isNotBlank() } ?: w.charge.orEmpty()
      "Issuing Authority ($country): $charge"
    }
    val summary = detail.arrestWarrants?.firstOrNull()?.let { w ->
      val charge = w.chargeTranslation?.takeIf { it.isNotBlank() } ?: w.charge.orEmpty()
      "Warrant (${w.issuingCountryId ?: "INTL"}): $charge"
    } ?: existing.chargesOrSummary

    val descriptors = buildList {
      detail.dateOfBirth?.takeIf { it.isNotBlank() }?.let { add("DOB: $it") }
      detail.sexId?.takeIf { it.isNotBlank() }?.let { add("Sex: $it") }
      detail.height?.let { add("Height: ${it}m") }
      detail.weight?.let { add("Weight: ${it}kg") }
      detail.eyesColorsId?.takeIf { it.isNotEmpty() }?.let { add("Eyes: ${it.joinToString()}") }
      detail.hairsId?.takeIf { it.isNotEmpty() }?.let { add("Hair: ${it.joinToString()}") }
      detail.placeOfBirth?.takeIf { it.isNotBlank() }?.let { add("Birthplace: $it") }
      detail.distinguishingMarks?.takeIf { it.isNotBlank() }?.let { add("Marks: $it") }
    }.joinToString(" • ")

    return existing.copy(
      chargesOrSummary = summary,
      details = warrantText.ifBlank { existing.details },
      physicalDescriptors = descriptors.ifBlank { existing.physicalDescriptors },
      locationText = detail.placeOfBirth?.takeIf { it.isNotBlank() } ?: existing.locationText,
      imageUrl = detail.links?.thumbnail?.href ?: existing.imageUrl,
    )
  }

  fun fromChicagoSocrataJson(rawJson: String, source: DataSourceEntity): List<CriminalRecordEntity> {
    val array = JSONArray(rawJson)
    val results = ArrayList<CriminalRecordEntity>(array.length())
    for (i in 0 until array.length()) {
      val obj = array.optJSONObject(i) ?: continue
      val caseNumber = obj.optString("case_number").ifBlank { obj.optString("id", "CHI-$i") }
      val primaryType = obj.optString("primary_type", "INCIDENT").trim()
      val description = obj.optString("description", "").trim()
      val block = obj.optString("block", "Chicago, IL").trim()
      val locationDesc = obj.optString("location_description", "").trim()
      val district = obj.optString("district", "").trim()
      val beat = obj.optString("beat", "").trim()
      val date = obj.optString("date", "").take(10)
      val domestic = obj.optBoolean("domestic", false)
      val arrest = obj.optBoolean("arrest", false)

      val title = if (description.isNotBlank()) "$primaryType — $description" else primaryType
      val isHigh = primaryType.contains("HOMICIDE", ignoreCase = true) ||
        primaryType.contains("ROBBERY", ignoreCase = true) ||
        primaryType.contains("BATTERY", ignoreCase = true) ||
        primaryType.contains("WEAPONS", ignoreCase = true) ||
        primaryType.contains("ASSAULT", ignoreCase = true)

      val jurisdiction = buildString {
        append("Chicago, IL")
        if (district.isNotBlank()) append(" • District $district")
        if (beat.isNotBlank()) append(" / Beat $beat")
      }

      val details = buildString {
        append("Chicago PD Open Incident Report (No arrest recorded at time of export).\n")
        append("Case RD#: $caseNumber\n")
        append("Offense: $primaryType ($description)\n")
        if (locationDesc.isNotBlank()) append("Premise: $locationDesc\n")
        append("Location Block: $block\n")
        if (domestic) append("Domestic-related flag: Yes\n")
        append("Arrest Made: ${if (arrest) "Yes" else "Pending / Open Investigation"}")
      }

      results.add(
        CriminalRecordEntity(
          id = "chi_$caseNumber",
          recordType = RecordType.ACTIVE_INVESTIGATION.name,
          caseNumber = caseNumber,
          title = title,
          chargesOrSummary = "$primaryType at $block${if (locationDesc.isNotBlank()) " ($locationDesc)" else ""}",
          details = details,
          cautionNotice = if (isHigh) "High-Priority Open Offense" else "",
          isHighAlert = isHigh,
          rewardText = "",
          jurisdiction = jurisdiction,
          locationText = block,
          sourceId = source.id,
          sourceName = source.name,
          publishedDate = date,
          physicalDescriptors = "IUCR: ${obj.optString("iucr", "N/A")} • FBI Code: ${obj.optString("fbi_code", "N/A")}",
          aliases = "",
          imageUrl = null,
          externalUrl = "https://data.cityofchicago.org/d/ijzp-q8t2",
        )
      )
    }
    return results
  }

  fun fromAustinSocrataJson(rawJson: String, source: DataSourceEntity): List<CriminalRecordEntity> {
    val array = JSONArray(rawJson)
    val results = ArrayList<CriminalRecordEntity>(array.length())
    for (i in 0 until array.length()) {
      val obj = array.optJSONObject(i) ?: continue
      val reportNumber = obj.optString("incident_report_number").ifBlank { "AUS-$i" }
      val crimeType = obj.optString("crime_type", "PUBLIC INCIDENT").trim()
      val location = obj.optString("address", "").ifBlank { obj.optString("location", "Austin, TX") }.trim()
      val locationType = obj.optString("location_type", "").trim()
      val sector = obj.optString("sector", "").trim()
      val occDate = obj.optString("occ_date_time", "").ifBlank { obj.optString("occ_date", "") }.take(10)
      val familyViolence = obj.optString("family_violence", "N")
      val clearance = obj.optString("clearance_status", "").trim()

      val isHigh = crimeType.contains("ASSAULT", ignoreCase = true) ||
        crimeType.contains("ROBBERY", ignoreCase = true) ||
        crimeType.contains("HOMICIDE", ignoreCase = true) ||
        crimeType.contains("WEAPON", ignoreCase = true) ||
        crimeType.contains("BURGLARY", ignoreCase = true)

      val recordType = if (clearance.contains("WARRANT", ignoreCase = true)) {
        RecordType.ACTIVE_WARRANT.name
      } else {
        RecordType.ACTIVE_INVESTIGATION.name
      }

      val jurisdiction = buildString {
        append("Austin, TX")
        if (sector.isNotBlank()) append(" • Sector $sector")
      }

      val details = buildString {
        append("Austin Police Department Open Incident Record.\n")
        append("Report #: $reportNumber\n")
        append("Offense: $crimeType\n")
        if (locationType.isNotBlank()) append("Premise: $locationType\n")
        if (clearance.isNotBlank()) append("Clearance Status: $clearance\n")
        append("Family Violence Indicator: $familyViolence")
      }

      results.add(
        CriminalRecordEntity(
          id = "aus_$reportNumber",
          recordType = recordType,
          caseNumber = reportNumber,
          title = crimeType,
          chargesOrSummary = "$crimeType near $location",
          details = details,
          cautionNotice = if (isHigh) "Priority Incident Investigation" else "",
          isHighAlert = isHigh,
          rewardText = "",
          jurisdiction = jurisdiction,
          locationText = location,
          sourceId = source.id,
          sourceName = source.name,
          publishedDate = occDate,
          physicalDescriptors = "UCR Code: ${obj.optString("ucr_code", "N/A")}",
          aliases = "",
          imageUrl = null,
          externalUrl = "https://data.austintexas.gov/d/fdj4-gpfu",
        )
      )
    }
    return results
  }

  fun fromCustomJson(rawJson: String, source: DataSourceEntity): List<CriminalRecordEntity> {
    val trimmed = rawJson.trim()
    val array: JSONArray = when {
      trimmed.startsWith("[") -> JSONArray(trimmed)
      trimmed.startsWith("{") -> {
        val root = JSONObject(trimmed)
        root.optJSONArray("items")
          ?: root.optJSONArray("results")
          ?: root.optJSONArray("records")
          ?: root.optJSONArray("data")
          ?: root.optJSONArray("features")
          ?: JSONArray()
      }
      else -> JSONArray()
    }

    val results = ArrayList<CriminalRecordEntity>(array.length())
    for (i in 0 until array.length()) {
      val rawObj = array.optJSONObject(i) ?: continue
      val obj = rawObj.optJSONObject("attributes") ?: rawObj.optJSONObject("properties") ?: rawObj

      val caseId = firstNonBlank(
        obj,
        "warrant_number", "case_number", "incident_report_number", "incident_number", "docket_number", "id", "uid"
      ).ifBlank { "REC-${i + 1}" }

      val title = firstNonBlank(
        obj,
        "title", "name", "subject_name", "defendant", "offense", "crime_type", "primary_type", "charge"
      ).ifBlank { "Local Record $caseId" }

      val summary = firstNonBlank(
        obj,
        "charge", "charges", "description", "offense_description", "crime_type", "primary_type", "summary"
      ).ifBlank { title }

      val location = firstNonBlank(
        obj,
        "location", "block", "address", "city", "jurisdiction", "county"
      ).ifBlank { source.jurisdictionLabel }

      val date = firstNonBlank(
        obj,
        "date", "issue_date", "warrant_date", "occ_date", "published", "updated_on"
      ).take(10)

      val statusText = firstNonBlank(obj, "status", "warrant_status", "type", "category")
      val combined = "$title $summary $statusText".lowercase()
      val isWarrant = combined.contains("warrant") ||
        combined.contains("fugitive") ||
        combined.contains("wanted")

      val details = buildString {
        val keys = obj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          val v = obj.opt(k)?.toString().orEmpty()
          if (v.isNotBlank() && v != "null" && !v.startsWith("{")) {
            append("${k.replace('_', ' ')}: $v\n")
          }
        }
      }.trim()

      results.add(
        CriminalRecordEntity(
          id = "custom_${source.id}_$caseId",
          recordType = if (isWarrant) RecordType.ACTIVE_WARRANT.name else RecordType.ACTIVE_INVESTIGATION.name,
          caseNumber = caseId,
          title = title,
          chargesOrSummary = summary,
          details = details.ifBlank { summary },
          cautionNotice = if (isWarrant) "Active Local Warrant" else "",
          isHighAlert = isWarrant,
          rewardText = "",
          jurisdiction = source.jurisdictionLabel,
          locationText = location,
          sourceId = source.id,
          sourceName = source.name,
          publishedDate = date,
          physicalDescriptors = "",
          aliases = "",
          imageUrl = null,
          externalUrl = source.endpointUrl,
        )
      )
    }
    return results
  }

  private fun firstNonBlank(obj: JSONObject, vararg keys: String): String {
    for (key in keys) {
      val v = obj.optString(key, "").trim()
      if (v.isNotBlank() && v != "null") return v
    }
    return ""
  }

  private fun formatFieldOffice(raw: String): String {
    return when (raw.lowercase()) {
      "newyork" -> "New York"
      "losangeles" -> "Los Angeles"
      "sanfrancisco" -> "San Francisco"
      "washingtondc" -> "Washington D.C."
      else -> raw.replaceFirstChar { it.uppercase() }
    }
  }
}
