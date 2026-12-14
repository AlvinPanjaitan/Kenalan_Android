package com.kenalan.app.data.remote.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

@Serializable
data class NominatimAddressDto(
    val amenity: String? = null,
    val building: String? = null,
    val road: String? = null,
    val neighbourhood: String? = null,
    val suburb: String? = null,
    val village: String? = null,
    @SerialName("city_district") val cityDistrict: String? = null,
    val city: String? = null
)

@Serializable
data class NominatimResponse(
    val name: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    val address: NominatimAddressDto? = null
)

interface NominatimApiService {
    @GET("reverse")
    suspend fun reverseGeocode(
        @Query("lat") latitude: Double,
        @Query("lon") longitude: Double,
        @Query("format") format: String = "jsonv2",
        @Query("accept-language") language: String = "id"
    ): NominatimResponse
}
