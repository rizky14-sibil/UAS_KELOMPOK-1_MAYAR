package com.example.mayar

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.mayar.data.Prefs
import com.example.mayar.model.Tempat
import com.example.mayar.util.formatJarak

class DetailActivity : AppCompatActivity() {

    companion object {
        private const val EXTRA_ID = "id"
        private const val EXTRA_NAMA = "nama"
        private const val EXTRA_KATEGORI = "kategori"
        private const val EXTRA_ALAMAT = "alamat"
        private const val EXTRA_LAT = "lat"
        private const val EXTRA_LON = "lon"
        private const val EXTRA_JARAK = "jarak"

        fun buatIntent(context: Context, t: Tempat): Intent =
            Intent(context, DetailActivity::class.java).apply {
                putExtra(EXTRA_ID, t.id)
                putExtra(EXTRA_NAMA, t.nama)
                putExtra(EXTRA_KATEGORI, t.kategori)
                putExtra(EXTRA_ALAMAT, t.alamat)
                putExtra(EXTRA_LAT, t.latitude)
                putExtra(EXTRA_LON, t.longitude)
                putExtra(EXTRA_JARAK, t.jarakMeter)
            }
    }

    private lateinit var tempat: Tempat
    private lateinit var btnFavorit: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        tempat = Tempat(
            id = intent.getLongExtra(EXTRA_ID, 0L),
            nama = intent.getStringExtra(EXTRA_NAMA).orEmpty(),
            kategori = intent.getStringExtra(EXTRA_KATEGORI).orEmpty(),
            alamat = intent.getStringExtra(EXTRA_ALAMAT).orEmpty(),
            latitude = intent.getDoubleExtra(EXTRA_LAT, 0.0),
            longitude = intent.getDoubleExtra(EXTRA_LON, 0.0),
            jarakMeter = intent.getFloatExtra(EXTRA_JARAK, -1f)
        )

        findViewById<TextView>(R.id.tvNamaDetail).text = tempat.nama
        findViewById<TextView>(R.id.tvKategoriDetail).text = tempat.kategori
        findViewById<TextView>(R.id.tvAlamatDetail).text = tempat.alamat
        findViewById<TextView>(R.id.tvJarakDetail).text = "Jarak: ${formatJarak(tempat.jarakMeter)}"
        findViewById<TextView>(R.id.tvKoordinat).text =
            "Koordinat: ${tempat.latitude}, ${tempat.longitude}"

        btnFavorit = findViewById(R.id.btnFavoritDetail)
        perbaruiTombolFavorit()
        btnFavorit.setOnClickListener {
            val jadiFavorit = Prefs.toggleFavorit(this, tempat)
            perbaruiTombolFavorit()
            Toast.makeText(
                this,
                if (jadiFavorit) "Disimpan ke favorit" else "Dihapus dari favorit",
                Toast.LENGTH_SHORT
            ).show()
        }

        findViewById<Button>(R.id.btnMaps).setOnClickListener { bukaPeta() }
        findViewById<Button>(R.id.btnBagikan).setOnClickListener { bagikanTempat() }
        findViewById<Button>(R.id.btnKembali).setOnClickListener { finish() }
    }

    private fun perbaruiTombolFavorit() {
        btnFavorit.text =
            if (Prefs.isFavorit(this, tempat.id)) "★ Hapus dari favorit" else "☆ Simpan ke favorit"
    }

    private fun bukaPeta() {
        val lat = tempat.latitude
        val lon = tempat.longitude

        val opsi = arrayOf(
            "📍 Titik Lokasi Presisi (Dropped Pin)",
            "🚗 Navigasi Rute GPS (Petunjuk Arah)",
            "🔍 Cari Nama Tempat di Google Maps"
        )

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Buka Peta & Navigasi")
            .setItems(opsi) { _, which ->
                when (which) {
                    0 -> {
                        // Titik Presisi (Murni koordinat lat,lon tanpa teks nama agar Google Maps tidak mencocokkan ke toko tetangga)
                        val uri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lon")
                        bukaUri(uri)
                    }
                    1 -> {
                        // Navigasi Rute Langsung ke Titik Koordinat Presisi
                        val uriNav = Uri.parse("google.navigation:q=$lat,$lon")
                        val intentNav = Intent(Intent.ACTION_VIEW, uriNav).apply {
                            setPackage("com.google.android.apps.maps")
                        }
                        try {
                            startActivity(intentNav)
                        } catch (_: Exception) {
                            val webDir = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lon")
                            bukaUri(webDir)
                        }
                    }
                    2 -> {
                        // Cari berdasarkan Nama Tempat + Alamat di Google Maps
                        val queryCari = Uri.encode("${tempat.nama} ${tempat.alamat}")
                        val uriCari = Uri.parse("https://www.google.com/maps/search/?api=1&query=$queryCari")
                        bukaUri(uriCari)
                    }
                }
            }
            .show()
    }

    private fun bukaUri(uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW, uri)
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Tidak dapat membuka peta atau browser", Toast.LENGTH_SHORT).show()
        }
    }

    private fun bagikanTempat() {
        val lat = tempat.latitude
        val lon = tempat.longitude
        val pesan = """
            📍 Ayo mampir ke ${tempat.nama}!
            
            Kategori: ${tempat.kategori}
            Alamat: ${tempat.alamat}
            Jarak: ${formatJarak(tempat.jarakMeter)}
            
            📍 Titik Lokasi Presisi (Google Maps):
            https://www.google.com/maps/search/?api=1&query=$lat,$lon
            
            🚗 Rute Navigasi GPS:
            https://www.google.com/maps/dir/?api=1&destination=$lat,$lon
        """.trimIndent()

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, pesan)
        }
        startActivity(Intent.createChooser(intent, "Bagikan via"))
    }
}
