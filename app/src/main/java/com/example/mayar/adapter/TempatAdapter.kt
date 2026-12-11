package com.example.mayar.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mayar.R
import com.example.mayar.data.Prefs
import com.example.mayar.model.Tempat
import com.example.mayar.util.formatJarak

class TempatAdapter(
    private val context: Context,
    private var daftar: List<Tempat>,
    private val onKlik: (Tempat) -> Unit
) : RecyclerView.Adapter<TempatAdapter.VH>() {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val tvNama: TextView = v.findViewById(R.id.tvNama)
        val tvKategori: TextView = v.findViewById(R.id.tvKategori)
        val tvAlamat: TextView = v.findViewById(R.id.tvAlamat)
        val tvJarak: TextView = v.findViewById(R.id.tvJarak)
        val tvFavorit: TextView = v.findViewById(R.id.tvFavorit)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_tempat, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = daftar.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val t = daftar[position]
        holder.tvNama.text = t.nama
        holder.tvKategori.text = t.kategori
        holder.tvAlamat.text = t.alamat
        holder.tvJarak.text = formatJarak(t.jarakMeter)
        holder.tvFavorit.text = if (Prefs.isFavorit(context, t.id)) "★" else "☆"

        holder.itemView.setOnClickListener { onKlik(t) }
        holder.tvFavorit.setOnClickListener {
            Prefs.toggleFavorit(context, t)
            notifyItemChanged(position)
        }
    }

    fun perbarui(baru: List<Tempat>) {
        daftar = baru
        notifyDataSetChanged()
    }

    fun segarkan() {
        notifyDataSetChanged()
    }
}
