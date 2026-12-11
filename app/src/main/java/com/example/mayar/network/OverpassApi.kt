package com.example.mayar.network

import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Url

interface OverpassApi {
    @GET
    suspend fun cari(
        @Url url: String,
        @Query(value = "data", encoded = true) query: String
    ): OverpassResponse

    @FormUrlEncoded
    @POST
    suspend fun cariPost(
        @Url url: String,
        @Field("data") query: String
    ): OverpassResponse
}
