package com.example.mayar.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import com.example.mayar.model.Tempat
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

// Semua penyimpanan lokal (SharedPreferences) dikumpulkan di satu tempat.
object Prefs {
    private const val NAMA_FILE = "mayar_prefs"
    private const val KEY_RADIUS = "radius_meter"
    private const val KEY_FAVORIT = "favorit_json"
    private const val KEY_LAT = "lokasi_lat"
    private const val KEY_LON = "lokasi_lon"
    private const val KEY_TEMA = "app_theme_mode"

    private val gson = Gson()

    private fun prefs(ctx: Context) =
        ctx.getSharedPreferences(NAMA_FILE, Context.MODE_PRIVATE)

    // ----- Tema Mode Gelap/Terang -----
    fun ambilTema(ctx: Context): Int =
        prefs(ctx).getInt(KEY_TEMA, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)

    fun simpanTema(ctx: Context, mode: Int) {
        prefs(ctx).edit().putInt(KEY_TEMA, mode).apply()
    }

    // ----- Radius pencarian -----
    fun ambilRadius(ctx: Context): Int = prefs(ctx).getInt(KEY_RADIUS, 1000)

    fun simpanRadius(ctx: Context, meter: Int) {
        prefs(ctx).edit().putInt(KEY_RADIUS, meter).apply()
    }

    // ----- Favorit -----
    fun ambilFavorit(ctx: Context): List<Tempat> {
        val json = prefs(ctx).getString(KEY_FAVORIT, null) ?: return emptyList()
        return try {
            val tipe = object : TypeToken<List<Tempat>>() {}.type
            gson.fromJson<List<Tempat>>(json, tipe) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun idFavorit(ctx: Context): Set<Long> = ambilFavorit(ctx).map { it.id }.toSet()

    fun isFavorit(ctx: Context, id: Long): Boolean = id in idFavorit(ctx)

    /** Tambah/hapus favorit. Mengembalikan true kalau sekarang menjadi favorit. */
    fun toggleFavorit(ctx: Context, tempat: Tempat): Boolean {
        val daftar = ambilFavorit(ctx).toMutableList()
        val sudahAda = daftar.removeAll { it.id == tempat.id }
        if (!sudahAda) daftar.add(tempat.copy(jarakMeter = -1f))
        prefs(ctx).edit().putString(KEY_FAVORIT, gson.toJson(daftar)).apply()
        return !sudahAda
    }

    // ----- Lokasi terakhir (dipakai tab Favorit untuk menghitung jarak) -----
    fun simpanLokasi(ctx: Context, lat: Double, lon: Double) {
        prefs(ctx).edit()
            .putString(KEY_LAT, lat.toString())
            .putString(KEY_LON, lon.toString())
            .apply()
    }

    fun ambilLokasi(ctx: Context): Pair<Double, Double>? {
        val lat = prefs(ctx).getString(KEY_LAT, null)?.toDoubleOrNull() ?: return null
        val lon = prefs(ctx).getString(KEY_LON, null)?.toDoubleOrNull() ?: return null
        return Pair(lat, lon)
    }
}
