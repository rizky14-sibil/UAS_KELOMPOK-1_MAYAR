package com.example.mayar.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mayar.DetailActivity
import com.example.mayar.R
import com.example.mayar.adapter.TempatAdapter
import com.example.mayar.data.Prefs
import com.example.mayar.data.TempatRepository
import com.example.mayar.model.Tempat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class JelajahFragment : Fragment() {

    private lateinit var tvStatus: TextView
    private lateinit var recycler: RecyclerView
    private lateinit var etCariNama: EditText
    private lateinit var spinnerKategori: Spinner
    private lateinit var spinnerUrut: Spinner
    private lateinit var btnMuat: Button
    private lateinit var adapter: TempatAdapter

    // Hasil disimpan di fragment supaya pindah tab tidak memuat ulang dari internet
    private var semuaHasil: List<Tempat> = emptyList()
    private var radiusTerakhir = -1
    private var pekerjaan: Job? = null

    private val daftarKategori = listOf("Semua", "Restoran", "Kafe", "Cepat Saji", "Food Court")
    private val daftarUrut = listOf("Terdekat", "Terjauh", "Nama (A-Z)", "Nama (Z-A)")

    private val mintaIzin = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { hasil ->
        val diberi = hasil[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                hasil[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (diberi) {
            ambilLokasi()
        } else {
            tvStatus.text = "Izin lokasi ditolak. Aktifkan di Pengaturan HP, lalu tekan Muat."
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_jelajah, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        tvStatus = view.findViewById(R.id.tvStatus)
        recycler = view.findViewById(R.id.recyclerTempat)
        etCariNama = view.findViewById(R.id.etCariNama)
        spinnerKategori = view.findViewById(R.id.spinnerKategori)
        spinnerUrut = view.findViewById(R.id.spinnerUrut)
        btnMuat = view.findViewById(R.id.btnMuat)

        adapter = TempatAdapter(
            context = requireContext(),
            daftar = emptyList(),
            onKlik = { tempat ->
                startActivity(DetailActivity.buatIntent(requireContext(), tempat))
            }
        )
        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter

        // Setup Spinner Kategori
        spinnerKategori.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_spinner_dropdown_item, daftarKategori
        )
        spinnerKategori.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, position: Int, id: Long) {
                terapkanFilter()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Setup Spinner Urut
        spinnerUrut.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_spinner_dropdown_item, daftarUrut
        )
        spinnerUrut.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, position: Int, id: Long) {
                terapkanFilter()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Setup TextWatcher pencarian nama
        etCariNama.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                terapkanFilter()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnMuat.setOnClickListener { mulai() }

        val radiusSekarang = Prefs.ambilRadius(requireContext())
        if (semuaHasil.isNotEmpty() && radiusTerakhir == radiusSekarang) {
            terapkanFilter()   // pakai hasil yang sudah ada
        } else {
            mulai()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::adapter.isInitialized) adapter.segarkan()   // bintang favorit mungkin berubah di layar detail
    }

    private fun mulai() {
        if (sudahAdaIzin()) {
            ambilLokasi()
        } else {
            mintaIzin.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun sudahAdaIzin(): Boolean =
        ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // izin sudah dicek di sudahAdaIzin()
    private fun ambilLokasi() {
        tvStatus.text = "Mencari lokasimu..."
        val klien = LocationServices.getFusedLocationProviderClient(requireActivity())

        klien.lastLocation.addOnSuccessListener { lokasi ->
            if (lokasi != null) {
                muatData(lokasi)
            } else {
                // Jika lastLocation null (mis. HP/emulator baru saja di-restart), minta lokasi perangkat saat ini
                klien.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    CancellationTokenSource().token
                ).addOnSuccessListener { baru ->
                    if (baru != null) {
                        muatData(baru)
                    } else {
                        gunakanLokasiTersimpanAtauGagal()
                    }
                }.addOnFailureListener {
                    gunakanLokasiTersimpanAtauGagal()
                }
            }
        }.addOnFailureListener {
            gunakanLokasiTersimpanAtauGagal()
        }
    }

    private fun gunakanLokasiTersimpanAtauGagal() {
        if (!isAdded || view == null) return
        val simpanan = Prefs.ambilLokasi(requireContext())
        if (simpanan != null) {
            val lokasiSimpanan = Location("prefs").apply {
                latitude = simpanan.first
                longitude = simpanan.second
            }
            muatData(lokasiSimpanan)
        } else {
            tvStatus.text = "Gagal mengambil lokasi GPS. Pastikan GPS HP aktif lalu tekan Muat."
        }
    }

    private fun muatData(lokasi: Location) {
        if (!isAdded || view == null) return
        val ctx = requireContext().applicationContext
        Prefs.simpanLokasi(ctx, lokasi.latitude, lokasi.longitude)
        val radius = Prefs.ambilRadius(ctx)

        tvStatus.text = "Mencari kuliner dalam radius ${formatRadius(radius)}..."
        pekerjaan?.cancel()
        pekerjaan = viewLifecycleOwner.lifecycleScope.launch {
            try {
                val hasil = TempatRepository.cariKuliner(lokasi.latitude, lokasi.longitude, radius)
                semuaHasil = hasil
                radiusTerakhir = radius
                if (hasil.isEmpty()) {
                    adapter.perbarui(emptyList())
                    tvStatus.text = "Belum ada data kuliner di radius ini. Coba perbesar radius di Pengaturan."
                } else {
                    terapkanFilter()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val pesanError = when {
                    e.message?.contains("504") == true || e.message?.contains("Gateway") == true ->
                        "Server publik sibuk (504). Tekan Muat untuk mencoba server alternatif."
                    e.message?.contains("timeout") == true || e.message?.contains("timed out") == true ->
                        "Koneksi lambat/timeout. Tekan Muat untuk mencoba lagi."
                    else ->
                        "Gagal memuat data (${e.message ?: "periksa internet"}). Tekan Muat."
                }
                tvStatus.text = pesanError
            }
        }
    }

    private fun terapkanFilter() {
        if (!::adapter.isInitialized || semuaHasil.isEmpty()) return

        val query = etCariNama.text.toString().trim().lowercase()
        val pilihanKategori = daftarKategori[spinnerKategori.selectedItemPosition]
        val pilihanUrut = spinnerUrut.selectedItemPosition

        var hasilFilter = semuaHasil

        // 1. Filter Kategori
        if (pilihanKategori != "Semua") {
            hasilFilter = hasilFilter.filter { it.kategori == pilihanKategori }
        }

        // 2. Filter Nama Teks (Search Bar)
        if (query.isNotEmpty()) {
            hasilFilter = hasilFilter.filter { it.nama.lowercase().contains(query) }
        }

        // 3. Sorting / Pengurutan
        hasilFilter = when (pilihanUrut) {
            1 -> hasilFilter.sortedByDescending { it.jarakMeter } // Terjauh
            2 -> hasilFilter.sortedBy { it.nama.lowercase() }     // Nama (A-Z)
            3 -> hasilFilter.sortedByDescending { it.nama.lowercase() } // Nama (Z-A)
            else -> hasilFilter.sortedBy { it.jarakMeter }         // Terdekat (Default)
        }

        adapter.perbarui(hasilFilter)
        tvStatus.text = "Radius ${formatRadius(radiusTerakhir)} • ${hasilFilter.size} tempat ditemukan"
    }

    private fun formatRadius(meter: Int): String =
        if (meter < 1000) "$meter m" else "${meter / 1000} km"
}
