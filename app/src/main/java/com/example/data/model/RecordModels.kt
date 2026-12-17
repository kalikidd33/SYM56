package com.example.data.model

enum class RecordType(val label: String) {
  ACTIVE_WARRANT("Active Warrant"),
  ACTIVE_INVESTIGATION("Active Investigation"),
}

enum class SourceKind {
  FBI_WANTED,
  SOCRATA_CHICAGO,
  SOCRATA_AUSTIN,
  INTERPOL_RED,
  CUSTOM_SOCRATA,
}

data class FbiFieldOfficeOption(
  val code: String,
  val displayName: String,
)

val FBI_FIELD_OFFICES = listOf(
  FbiFieldOfficeOption("all", "All Regional Offices"),
  FbiFieldOfficeOption("newyork", "New York"),
  FbiFieldOfficeOption("losangeles", "Los Angeles"),
  FbiFieldOfficeOption("chicago", "Chicago"),
  FbiFieldOfficeOption("miami", "Miami"),
  FbiFieldOfficeOption("houston", "Houston"),
  FbiFieldOfficeOption("dallas", "Dallas"),
  FbiFieldOfficeOption("atlanta", "Atlanta"),
  FbiFieldOfficeOption("seattle", "Seattle"),
  FbiFieldOfficeOption("phoenix", "Phoenix"),
  FbiFieldOfficeOption("denver", "Denver"),
  FbiFieldOfficeOption("boston", "Boston"),
  FbiFieldOfficeOption("washingtondc", "Washington D.C."),
  FbiFieldOfficeOption("sanfrancisco", "San Francisco"),
  FbiFieldOfficeOption("philadelphia", "Philadelphia"),
  FbiFieldOfficeOption("detroit", "Detroit"),
)
