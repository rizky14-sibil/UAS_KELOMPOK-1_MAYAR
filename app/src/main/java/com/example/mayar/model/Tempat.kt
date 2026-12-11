package com.example.mayar.model

data class Tempat(
    val id: Long,
    val nama: String,
    val kategori: String,
    val alamat: String,
    val latitude: Double,
    val longitude: Double,
    val jarakMeter: Float
)
