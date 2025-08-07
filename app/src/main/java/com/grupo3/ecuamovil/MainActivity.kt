package com.grupo3.ecuamovil

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNavigationView: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bottomNavigationView = findViewById(R.id.bottomNavigationView)

        // Cargar fragmento inicial
        loadFragment(DashboardFragment())

        // Manejo de clics del menú
        bottomNavigationView.setOnItemSelectedListener { item ->
            val fragment = when (item.itemId) {
                R.id.nav_planificar -> PlanificarFragment()
                R.id.nav_carpooling -> CarpoolingFragment()
                R.id.nav_estadisticas -> EstadisticasFragment()
                R.id.nav_recompensas -> RecompensasFragment()
                else -> null
            }

            fragment?.let { loadFragment(it) }
            fragment != null
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}
