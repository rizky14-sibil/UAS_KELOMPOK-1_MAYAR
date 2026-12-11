package com.example.mayar.util

import android.location.Location

fun hitungJarak(
    latAwal: Double, lonAwal: Double,
    latTujuan: Double, lonTujuan: Double
): Float {
    val hasil = FloatArray(1)
    Location.distanceBetween(latAwal, lonAwal, latTujuan, lonTujuan, hasil)
    return hasil[0]
}

fun formatJarak(meter: Float): String = when {
    meter < 0 -> "-"
    meter < 1000 -> "${meter.toInt()} m"
    else -> String.format("%.1f km", meter / 1000)
}
