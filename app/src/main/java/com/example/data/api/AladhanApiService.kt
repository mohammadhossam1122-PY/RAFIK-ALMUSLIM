package com.example.data.api

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface AladhanApiService {

    /**
     * Fetch prayer times by geographic coordinates (latitude & longitude).
     * @param latitude user latitude
     * @param longitude user longitude
     * @param method calculation method ID (e.g. 4 for Umm Al-Qura, 5 for Egypt, 3 for MWL)
     */
    @GET("v1/timings")
    suspend fun getTimings(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int = 4
    ): Response<AladhanResponse>

    /**
     * Fetch prayer times by city and country.
     */
    @GET("v1/timingsByCity")
    suspend fun getTimingsByCity(
        @Query("city") city: String,
        @Query("country") country: String = "",
        @Query("method") method: Int = 4
    ): Response<AladhanResponse>
}
