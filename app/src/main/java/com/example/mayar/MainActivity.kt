package com.example.mayar

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import com.example.mayar.data.Prefs
import com.example.mayar.ui.FavoritFragment
import com.example.mayar.ui.JelajahFragment
import com.example.mayar.ui.PengaturanFragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    // Fragment dibuat sekali supaya hasil pencarian tidak hilang saat pindah tab
    private val jelajahFragment = JelajahFragment()
    private val favoritFragment = FavoritFragment()
    private val pengaturanFragment = PengaturanFragment()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Terapkan tema yang tersimpan di Prefs
        AppCompatDelegate.setDefaultNightMode(Prefs.ambilTema(this))

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.menu_jelajah -> tampilkan(jelajahFragment)
                R.id.menu_favorit -> tampilkan(favoritFragment)
                R.id.menu_pengaturan -> tampilkan(pengaturanFragment)
                else -> return@setOnItemSelectedListener false
            }
            true
        }

        if (savedInstanceState == null) {
            bottomNav.selectedItemId = R.id.menu_jelajah
        }
    }

    private fun tampilkan(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}
