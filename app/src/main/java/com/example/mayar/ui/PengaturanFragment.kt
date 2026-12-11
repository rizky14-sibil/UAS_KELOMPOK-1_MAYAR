package com.example.mayar.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import com.example.mayar.R
import com.example.mayar.data.Prefs

class PengaturanFragment : Fragment() {

    private val opsiRadius = listOf(
        "500 m" to 500,
        "1 km" to 1000,
        "2 km" to 2000,
        "3 km" to 3000,
        "5 km" to 5000,
        "7 km" to 7000
    )
    private val opsiTema = listOf(
        "Ikuti Sistem" to AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
        "Mode Terang" to AppCompatDelegate.MODE_NIGHT_NO,
        "Mode Gelap" to AppCompatDelegate.MODE_NIGHT_YES
    )

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_pengaturan, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val ctx = requireContext()

        // Setup Radius
        val spinnerRadius = view.findViewById<Spinner>(R.id.spinnerRadius)
        val btnSimpan = view.findViewById<Button>(R.id.btnSimpan)

        spinnerRadius.adapter = ArrayAdapter(
            ctx, android.R.layout.simple_spinner_dropdown_item, opsiRadius.map { it.first }
        )
        val indeksRadius = opsiRadius.indexOfFirst { it.second == Prefs.ambilRadius(ctx) }
        spinnerRadius.setSelection(if (indeksRadius >= 0) indeksRadius else 1)

        btnSimpan.setOnClickListener {
            val meter = opsiRadius[spinnerRadius.selectedItemPosition].second
            Prefs.simpanRadius(ctx, meter)
            Toast.makeText(ctx, "Tersimpan. Buka tab Jelajah untuk melihat hasilnya.", Toast.LENGTH_SHORT).show()
        }

        // Setup Tema
        val spinnerTema = view.findViewById<Spinner>(R.id.spinnerTema)
        val btnSimpanTema = view.findViewById<Button>(R.id.btnSimpanTema)

        spinnerTema.adapter = ArrayAdapter(
            ctx, android.R.layout.simple_spinner_dropdown_item, opsiTema.map { it.first }
        )
        val temaSekarang = Prefs.ambilTema(ctx)
        val indeksTema = opsiTema.indexOfFirst { it.second == temaSekarang }
        spinnerTema.setSelection(if (indeksTema >= 0) indeksTema else 0)

        btnSimpanTema.setOnClickListener {
            val modeTema = opsiTema[spinnerTema.selectedItemPosition].second
            Prefs.simpanTema(ctx, modeTema)
            AppCompatDelegate.setDefaultNightMode(modeTema)
            Toast.makeText(ctx, "Tema diterapkan", Toast.LENGTH_SHORT).show()
        }
    }
}
