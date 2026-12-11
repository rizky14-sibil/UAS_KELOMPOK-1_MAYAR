package com.example.mayar.data

import com.example.mayar.model.Tempat
import com.example.mayar.network.OverpassResponse
import com.example.mayar.network.RetrofitClient
import com.example.mayar.util.hitungJarak
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

object TempatRepository {

    private var memoryCache: List<Tempat> = emptyList()

    private val NAMA_GENERIK_TIDAK_VALID = setOf(
        "restoran", "restaurant", "warung", "warung makan", "kantin", "cafe", "kafe",
        "food court", "rumah makan", "rm", "-", "?", "no name", "untitled", "toko",
        "kuliner", "makanan", "minuman", "food", "drink"
    )

    /** Ambil tempat kuliner di sekitar (lat, lon) dari OpenStreetMap secara paralel & super cepat. */
    suspend fun cariKuliner(lat: Double, lon: Double, radiusMeter: Int): List<Tempat> =
        withContext(Dispatchers.IO) {
            // Filter Overpass: ambil 200 kandidat tempat aktif (abaikan disused, abandoned, closed, demolished)
            val saring = "[\"amenity\"~\"^(restaurant|cafe|fast_food|food_court)\$\"][\"disused\"!~\".\"][\"abandoned\"!~\".\"][\"closed\"!~\".\"][\"demolished\"!~\".\"]"
            val query = "[out:json][timeout:15];(" +
                    "node$saring(around:$radiusMeter,$lat,$lon);" +
                    "way$saring(around:$radiusMeter,$lat,$lon);" +
                    ");out body center qt 200;"

            var respons: OverpassResponse? = null

            // Panggil 3 endpoint server teratas secara paralel via POST & GET
            coroutineScope {
                val deferreds = RetrofitClient.endpoints.take(3).map { endpoint ->
                    async {
                        try {
                            RetrofitClient.api.cariPost(endpoint, query)
                        } catch (_: Exception) {
                            try {
                                RetrofitClient.api.cari(endpoint, query)
                            } catch (_: Exception) {
                                null
                            }
                        }
                    }
                }

                for (deferred in deferreds) {
                    val res = deferred.await()
                    if (res != null && !res.elements.isNullOrEmpty()) {
                        respons = res
                        break
                    } else if (res != null && respons == null) {
                        respons = res
                    }
                }
            }

            // Jika 3 server teratas tidak merespons, coba server alternatif sisa
            if (respons == null) {
                for (endpoint in RetrofitClient.endpoints.drop(3)) {
                    try {
                        val res = RetrofitClient.api.cariPost(endpoint, query)
                        if (res != null) {
                            respons = res
                            if (!res.elements.isNullOrEmpty()) break
                        }
                    } catch (_: Exception) {
                        // abaikan & coba berikutnya
                    }
                }
            }

            val elementsList = respons?.elements
            if (elementsList == null) {
                if (memoryCache.isNotEmpty()) {
                    return@withContext memoryCache
                }
                throw Exception("Server Overpass tidak merespons. Periksa koneksi internet.")
            }

            val hasil = elementsList
                .mapNotNull { e ->
                    val tags = e.tags ?: return@mapNotNull null
                    val nama = tags["name"]?.trim().orEmpty()
                    if (nama.isEmpty() || nama.length < 2) return@mapNotNull null

                    // 1. Abaikan nama generik / tidak jelas (seperti hanya "Restoran", "Warung", "-", "?")
                    if (NAMA_GENERIK_TIDAK_VALID.contains(nama.lowercase())) {
                        return@mapNotNull null
                    }

                    // 2. Filter tempat yang sudah tidak beroperasi, tutup permanen, tidak ditemukan, atau tidak aktif
                    val note = tags["note"]?.lowercase().orEmpty()
                    val fixme = tags["fixme"]?.lowercase().orEmpty()
                    val description = tags["description"]?.lowercase().orEmpty()
                    val openingHours = tags["opening_hours"]?.lowercase().orEmpty()
                    val operationalStatus = tags["operational_status"]?.lowercase().orEmpty()

                    if (tags["disused"] != null ||
                        tags["abandoned"] != null ||
                        tags["closed"] == "yes" ||
                        tags["demolished"] != null ||
                        tags["construction"] != null ||
                        tags["proposed"] != null ||
                        tags["end_date"] != null ||
                        tags["disused:amenity"] != null ||
                        tags["abandoned:amenity"] != null ||
                        tags["was:amenity"] != null ||
                        tags["old_amenity"] != null ||
                        tags["access"] == "no" ||
                        tags["access"] == "private" ||
                        tags["historic"] != null ||
                        operationalStatus == "closed" ||
                        operationalStatus == "out_of_service" ||
                        openingHours == "off" ||
                        openingHours == "closed" ||
                        note.contains("tutup") || note.contains("closed") || note.contains("tidak ada") || note.contains("demolished") || note.contains("pindah") ||
                        fixme.contains("tutup") || fixme.contains("closed") || fixme.contains("tidak ada") || fixme.contains("demolished") ||
                        description.contains("tutup") || description.contains("closed") || description.contains("tidak ada")
                    ) {
                        return@mapNotNull null
                    }

                    val latTempat = e.lat ?: e.center?.lat ?: return@mapNotNull null
                    val lonTempat = e.lon ?: e.center?.lon ?: return@mapNotNull null
                    val idAsli = e.id ?: return@mapNotNull null

                    Tempat(
                        id = if (e.type != "node") -idAsli else idAsli,
                        nama = nama,
                        kategori = deteksiKategori(tags, nama),
                        alamat = buatAlamat(tags),
                        latitude = latTempat,
                        longitude = lonTempat,
                        jarakMeter = hitungJarak(lat, lon, latTempat, lonTempat)
                    )
                }
                .sortedBy { it.jarakMeter }
                .take(100)

            if (hasil.isNotEmpty()) {
                memoryCache = hasil
            }
            hasil
        }

    /** Memetakan kategori dengan cerdas berdasarkan amenity, brand, name, dan jenis makanan (cuisine). */
    private fun deteksiKategori(tags: Map<String, String>, nama: String): String {
        val amenity = tags["amenity"]?.lowercase().orEmpty()
        val cuisine = tags["cuisine"]?.lowercase().orEmpty()
        val brand = tags["brand"]?.lowercase().orEmpty()
        val nameLower = nama.lowercase()

        // 1. Cepat Saji (Franchise & Fast Food Brands + fast_food amenity/cuisine)
        val fastFoodKeywords = listOf(
            "kfc", "mcdonald", "mcd", "pizza hut", "phd", "hokben", "hoka hoka bento",
            "richeese", "burger king", "domino", "a&w", "cfc", "yoshinoya", "subway",
            "d'cost", "solaria", "mie gacoan", "wizzmie", "rocket chicken", "sabana",
            "kebab", "fried chicken", "bento", "dunkin", "j.co", "shihlin", "marugame",
            "waroeng steak", "d'kriuk", "lazatto", "burger", "fast_food", "chicken"
        )
        val isFastFoodBrand = fastFoodKeywords.any { brand.contains(it) || nameLower.contains(it) }
        val isFastFoodCuisine = cuisine.contains("burger") || cuisine.contains("fast_food") || cuisine.contains("pizza")

        if (amenity == "fast_food" || isFastFoodBrand || isFastFoodCuisine) {
            return "Cepat Saji"
        }

        // 2. Kafe (Coffee shop, Cafe, Boba, Esteh, Mixue, Kedai Kopi)
        val cafeKeywords = listOf(
            "starbucks", "kopi kenangan", "janji jiwa", "point coffee", "mixue",
            "chatime", "haus", "kopi lain hati", "excelso", "fore coffee", "esteh",
            "tomoro", "jiwa tea", "tea", "boba", "coffee", "kafe", "cafe", "warkop",
            "kedai kopi", "espresso", "roastery", "ice cream"
        )
        val isCafeBrand = cafeKeywords.any { brand.contains(it) || nameLower.contains(it) }
        val isCafeCuisine = cuisine.contains("coffee") || cuisine.contains("tea") || cuisine.contains("ice_cream")

        if (amenity == "cafe" || amenity == "ice_cream" || isCafeBrand || isCafeCuisine) {
            return "Kafe"
        }

        // 3. Food Court / Pujasera / Kantin
        val foodCourtKeywords = listOf(
            "food court", "foodcourt", "pujasera", "kantin", "canteen", "food market",
            "food hall", "food center", "bazaar kuliner"
        )
        val isFoodCourtName = foodCourtKeywords.any { nameLower.contains(it) }

        if (amenity == "food_court" || isFoodCourtName) {
            return "Food Court"
        }

        // 4. Restoran (Default untuk tempat makan umum/warung)
        return "Restoran"
    }

    private fun buatAlamat(tags: Map<String, String>): String {
        tags["addr:full"]?.let { return it }
        val jalan = tags["addr:street"]
        val nomor = tags["addr:housenumber"]
        val kota = tags["addr:city"]
        val bagian = listOfNotNull(
            jalan?.let { if (nomor != null) "$it No. $nomor" else it },
            kota
        )
        return if (bagian.isEmpty()) "Alamat belum tersedia" else bagian.joinToString(", ")
    }
}
