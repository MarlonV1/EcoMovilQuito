    package com.grupo3.ecuamovil

    import android.os.Bundle
    import android.view.LayoutInflater
    import android.view.View
    import android.view.ViewGroup
    import android.widget.ProgressBar
    import android.widget.TextView
    import android.widget.LinearLayout
    import androidx.fragment.app.Fragment
    import com.google.firebase.auth.FirebaseAuth
    import com.google.firebase.firestore.FirebaseFirestore
    import java.text.SimpleDateFormat
    import java.util.*
   import android.widget.ImageView

    class DashboardFragment : Fragment() {

        private lateinit var tvSaludo: TextView
        private lateinit var tvPuntos: TextView
        private lateinit var progresoPuntos: ProgressBar
        private lateinit var tvMeta: TextView
        private lateinit var tvDiaSemana: TextView
        private lateinit var tvFechaCompleta: TextView
        private lateinit var contenedorHoraPico: LinearLayout

        private lateinit var auth: FirebaseAuth
        private lateinit var firestore: FirebaseFirestore

        private val maxPuntos = 1500

        override fun onCreateView(
            inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
        ): View? {
            val view = inflater.inflate(R.layout.fragment_dashboard, container, false)

            // Firebase
            auth = FirebaseAuth.getInstance()
            firestore = FirebaseFirestore.getInstance()

            // Referencias
            tvSaludo = view.findViewById(R.id.tvSaludo)
            tvPuntos = view.findViewById(R.id.tvPuntos)
            progresoPuntos = view.findViewById(R.id.progresoPuntos)
            tvMeta = view.findViewById(R.id.tvMeta)
            tvDiaSemana = view.findViewById(R.id.tvDiaSemana)
            tvFechaCompleta = view.findViewById(R.id.tvFechaCompleta)
            contenedorHoraPico = view.findViewById(R.id.contenedorHoraPico)

            // Funciones
            mostrarSaludo()
            cargarDatosUsuario()
            mostrarFechaActual()
            verificarHoraPico()

            return view
        }

        private fun mostrarSaludo() {
            val hora = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val saludo = when (hora) {
                in 0..11 -> "Buenos días"
                in 12..17 -> "Buenas tardes"
                else -> "Buenas noches"
            }

            val user = auth.currentUser
            val uid = user?.uid ?: return

            firestore.collection("usuarios").document(uid).get()
                .addOnSuccessListener { document ->
                    val nombre = document.getString("nombre") ?: "Usuario"
                    tvSaludo.text = "$saludo, $nombre 👋"
                }
        }

        private fun cargarDatosUsuario() {
            val uid = auth.currentUser?.uid ?: return
            firestore.collection("usuarios").document(uid).get()
                .addOnSuccessListener { document ->
                    val puntos = (document.getLong("puntos") ?: 0).toInt()
                    tvPuntos.text = "$puntos puntos"
                    progresoPuntos.progress = puntos
                    val restante = maxPuntos - puntos
                    tvMeta.text = "Te faltan $restante puntos para recompensas premium"
                }
        }

        private fun mostrarFechaActual() {
            val calendar = Calendar.getInstance()
            val diaSemana = SimpleDateFormat("EEEE", Locale("es", "ES")).format(calendar.time)
            val fechaCompleta = SimpleDateFormat("d 'de' MMMM 'de' yyyy", Locale("es", "ES")).format(calendar.time)

            tvDiaSemana.text = diaSemana.replaceFirstChar { it.uppercase() }
            tvFechaCompleta.text = fechaCompleta
        }
        private fun verificarHoraPico() {
            val hora = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

            contenedorHoraPico.visibility = View.VISIBLE

            val tvTitulo = contenedorHoraPico.findViewById<TextView>(R.id.tvHoraPicoTitulo)
            val tvMensaje = contenedorHoraPico.findViewById<TextView>(R.id.tvHoraPicoMensaje)
            val iconTrafico = contenedorHoraPico.findViewById<ImageView>(R.id.iconTrafico) // Dale un ID al ImageView

            // Hora pico: 6-9 AM y 17-19 PM
            val esHoraPico = hora in 6..9 || hora in 17..19 || hora in 11..13

            if (esHoraPico) {
                // HORA PICO
                tvTitulo.text = "Hora pico"
                tvTitulo.setTextColor(resources.getColor(android.R.color.holo_red_dark, null))
                tvMensaje.text = "Tráfico elevado"
                iconTrafico.setImageResource(R.drawable.ic_warning_red) // ⚠️ Warning
                contenedorHoraPico.setBackgroundColor(resources.getColor(android.R.color.holo_red_light, null))
            } else {
                // TRÁFICO NORMAL
                tvTitulo.text = "Tráfico normal"
                tvTitulo.setTextColor(resources.getColor(android.R.color.holo_green_dark, null))
                tvMensaje.text = "Condiciones óptimas"
                iconTrafico.setImageResource(R.drawable.ic_check) // ✓ Check
                contenedorHoraPico.setBackgroundColor(resources.getColor(android.R.color.holo_green_light, null))
            }
        }
    }
