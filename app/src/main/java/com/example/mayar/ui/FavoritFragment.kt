package com.example.mayar.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mayar.DetailActivity
import com.example.mayar.R
import com.example.mayar.adapter.TempatAdapter
import com.example.mayar.data.Prefs
import com.example.mayar.util.hitungJarak

class FavoritFragment : Fragment() {

    private lateinit var recycler: RecyclerView
    private lateinit var tvKosong: TextView
    private lateinit var adapter: TempatAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_favorit, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        recycler = view.findViewById(R.id.recyclerFavorit)
        tvKosong = view.findViewById(R.id.tvKosong)

        adapter = TempatAdapter(
            context = requireContext(),
            daftar = emptyList(),
            onKlik = { tempat ->
                startActivity(DetailActivity.buatIntent(requireContext(), tempat))
            }
        )
        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        muatData()
    }

    private fun muatData() {
        if (!::adapter.isInitialized) return
        val ctx = requireContext()
        val lokasi = Prefs.ambilLokasi(ctx)
        var daftar = Prefs.ambilFavorit(ctx)

        if (lokasi != null) {
            daftar = daftar.map { t ->
                val j = hitungJarak(lokasi.first, lokasi.second, t.latitude, t.longitude)
                t.copy(jarakMeter = j)
            }.sortedBy { it.jarakMeter }
        }

        adapter.perbarui(daftar)
        tvKosong.visibility = if (daftar.isEmpty()) View.VISIBLE else View.GONE
    }
}
