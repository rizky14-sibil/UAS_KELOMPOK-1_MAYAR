package com.example.mayar.network

// Dibuat nullable semua: Gson tidak memeriksa null-safety Kotlin.
data class OverpassResponse(
    val elements: List<OverpassElement>? = null
)

data class OverpassElement(
    val type: String? = null,
    val id: Long? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    val center: Center? = null,
    val tags: Map<String, String>? = null
)

data class Center(
    val lat: Double? = null,
    val lon: Double? = null
)
