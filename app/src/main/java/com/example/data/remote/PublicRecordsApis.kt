package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

@JsonClass(generateAdapter = true)
data class FbiWantedResponse(
  val total: Int = 0,
  val page: Int = 1,
  val items: List<FbiWantedItem> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class FbiWantedItem(
  val uid: String = "",
  val title: String? = null,
  val description: String? = null,
  val caution: String? = null,
  val details: String? = null,
  @Json(name = "reward_text") val rewardText: String? = null,
  @Json(name = "poster_classification") val posterClassification: String? = null,
  @Json(name = "person_classification") val personClassification: String? = null,
  val subjects: List<String>? = null,
  @Json(name = "field_offices") val fieldOffices: List<String>? = null,
  @Json(name = "dates_of_birth_used") val datesOfBirthUsed: List<String>? = null,
  @Json(name = "place_of_birth") val placeOfBirth: String? = null,
  val eyes: String? = null,
  val hair: String? = null,
  val sex: String? = null,
  val race: String? = null,
  val nationality: String? = null,
  @Json(name = "height_min") val heightMin: Int? = null,
  @Json(name = "height_max") val heightMax: Int? = null,
  @Json(name = "weight_min") val weightMin: Int? = null,
  @Json(name = "weight_max") val weightMax: Int? = null,
  @Json(name = "scars_and_marks") val scarsAndMarks: String? = null,
  val aliases: List<String>? = null,
  val images: List<FbiImage>? = null,
  val url: String? = null,
  val publication: String? = null,
)

@JsonClass(generateAdapter = true)
data class FbiImage(
  val caption: String? = null,
  val original: String? = null,
  val large: String? = null,
  val thumb: String? = null,
)

interface FbiWantedApi {
  @GET("wanted/v1/list")
  suspend fun listWanted(
    @Query("page") page: Int = 1,
    @Query("pageSize") pageSize: Int = 40,
    @Query("field_offices") fieldOffices: String? = null,
    @Query("title") title: String? = null,
  ): FbiWantedResponse
}

@JsonClass(generateAdapter = true)
data class InterpolRedResponse(
  val total: Int = 0,
  @Json(name = "_embedded") val embedded: InterpolEmbedded? = null,
)

@JsonClass(generateAdapter = true)
data class InterpolEmbedded(
  val notices: List<InterpolNoticeSummary> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class InterpolNoticeSummary(
  val forename: String? = null,
  val name: String? = null,
  @Json(name = "date_of_birth") val dateOfBirth: String? = null,
  @Json(name = "entity_id") val entityId: String = "",
  val nationalities: List<String>? = null,
  @Json(name = "_links") val links: InterpolLinks? = null,
)

@JsonClass(generateAdapter = true)
data class InterpolLinks(
  val self: InterpolHref? = null,
  val images: InterpolHref? = null,
  val thumbnail: InterpolHref? = null,
)

@JsonClass(generateAdapter = true)
data class InterpolHref(
  val href: String? = null,
)

@JsonClass(generateAdapter = true)
data class InterpolNoticeDetail(
  @Json(name = "entity_id") val entityId: String = "",
  val forename: String? = null,
  val name: String? = null,
  @Json(name = "date_of_birth") val dateOfBirth: String? = null,
  val nationalities: List<String>? = null,
  @Json(name = "sex_id") val sexId: String? = null,
  val height: Double? = null,
  val weight: Double? = null,
  @Json(name = "eyes_colors_id") val eyesColorsId: List<String>? = null,
  @Json(name = "hairs_id") val hairsId: List<String>? = null,
  @Json(name = "place_of_birth") val placeOfBirth: String? = null,
  @Json(name = "country_of_birth_id") val countryOfBirthId: String? = null,
  @Json(name = "distinguishing_marks") val distinguishingMarks: String? = null,
  @Json(name = "arrest_warrants") val arrestWarrants: List<InterpolArrestWarrant>? = null,
  @Json(name = "_links") val links: InterpolLinks? = null,
)

@JsonClass(generateAdapter = true)
data class InterpolArrestWarrant(
  @Json(name = "issuing_country_id") val issuingCountryId: String? = null,
  val charge: String? = null,
  @Json(name = "charge_translation") val chargeTranslation: String? = null,
)

interface InterpolApi {
  @GET("notices/v1/red")
  suspend fun listRedNotices(
    @Query("page") page: Int = 1,
    @Query("resultPerPage") resultPerPage: Int = 30,
    @Query("freeText") freeText: String? = null,
  ): InterpolRedResponse

  @GET("notices/v1/red/{entityId}")
  suspend fun getNoticeDetail(
    @Path("entityId") entityId: String,
  ): InterpolNoticeDetail
}

interface DynamicOpenDataApi {
  @GET
  suspend fun fetchRawJson(@Url url: String): ResponseBody
}
