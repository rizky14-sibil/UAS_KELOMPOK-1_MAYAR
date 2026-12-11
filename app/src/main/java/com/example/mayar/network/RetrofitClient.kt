package com.example.mayar.network

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    // Daftar server Overpass API publik alternatif untuk failover & request paralel cepat
    val endpoints = listOf(
        "https://overpass.openstreetmap.fr/api/interpreter",
        "https://overpass-api.de/api/interpreter",
        "https://lz4.overpass-api.de/api/interpreter",
        "https://z.overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter",
        "https://overpass.private.coffee/api/interpreter",
        "https://maps.mail.ru/osm/tools/overpass/api/interpreter"
    )

    val api: OverpassApi by lazy {
        val klien = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val permintaan = chain.request().newBuilder()
                    .header("User-Agent", "MAYARApp/1.0 (tugas kuliah)")
                    .header("Accept", "application/json")
                    .build()
                chain.proceed(permintaan)
            }
            .build()

        Retrofit.Builder()
            .baseUrl("https://overpass.openstreetmap.fr/")
            .client(klien)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OverpassApi::class.java)
    }
}
