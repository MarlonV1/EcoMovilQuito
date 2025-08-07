package com.grupo3.ecuamovil

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RecompensasFragment : Fragment() {

    private lateinit var tvNivel: TextView
    private lateinit var tvProgresoTexto: TextView
    private lateinit var tvPuntos: TextView
    private lateinit var progresoPuntos: ProgressBar

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private lateinit var btnCanjearAlmuerzo: Button
    private lateinit var btnCanjearDescuento: Button

    private lateinit var btnCanjearCafe: Button

    private var puntosActuales = 0
    private val maxPuntos = 1500

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_recompensas, container, false)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        // Vistas
        tvNivel = view.findViewById(R.id.tvNivelRecompensa)
        tvProgresoTexto = view.findViewById(R.id.tvProgresoTexto)
        progresoPuntos = view.findViewById(R.id.progresoRecompensas)
        tvPuntos = TextView(requireContext()).apply { textSize = 16f }

        // Botones de canje
        btnCanjearAlmuerzo = view.findViewById(R.id.btnCanjearAlmuerzo)
        btnCanjearDescuento = view.findViewById(R.id.btnCanjearDescuento)
        btnCanjearCafe = view.findViewById(R.id.btnCanjearCafe)

        btnCanjearAlmuerzo.setOnClickListener { canjearRecompensa("almuerzo", 500) }
        btnCanjearDescuento.setOnClickListener { canjearRecompensa("descuento", 800) }
        btnCanjearCafe.setOnClickListener { canjearRecompensa("cafe", 150) }

        // Flecha de regresar
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    requireActivity().supportFragmentManager.beginTransaction()
                        .replace(R.id.fragmentContainer, DashboardFragment())
                        .commit()
                }
            })

        cargarDatosUsuario()

        return view
    }

    private fun cargarDatosUsuario() {
        val uid = auth.currentUser?.uid ?: return
        firestore.collection("usuarios").document(uid).get()
            .addOnSuccessListener { document ->
                puntosActuales = (document.getLong("puntos") ?: 0).toInt()
                progresoPuntos.progress = puntosActuales
                tvPuntos.text = "$puntosActuales / $maxPuntos puntos"

                val restante = maxPuntos - puntosActuales
                tvProgresoTexto.text = "Te faltan $restante puntos para desbloquear recompensas premium"

                val nivel = when {
                    puntosActuales >= 1500 -> "Nivel Oro"
                    puntosActuales >= 1000 -> "Nivel Plata"
                    else -> "Nivel Bronce"
                }
                tvNivel.text = nivel
            }
    }

    private fun canjearRecompensa(tipo: String, costo: Int) {
        val uid = auth.currentUser?.uid ?: return

        if (puntosActuales < costo) {
            Toast.makeText(requireContext(), "No tienes suficientes puntos", Toast.LENGTH_SHORT).show()
            return
        }

        val userRef = firestore.collection("usuarios").document(uid)
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(userRef)
            val puntosDB = (snapshot.getLong("puntos") ?: 0).toInt()
            if (puntosDB >= costo) {
                transaction.update(userRef, "puntos", puntosDB - costo)
            } else {
                throw Exception("Puntos insuficientes")
            }
        }.addOnSuccessListener {
            puntosActuales -= costo
            progresoPuntos.progress = puntosActuales
            tvProgresoTexto.text = "Te faltan ${maxPuntos - puntosActuales} puntos para recompensas premium"
            mostrarCodigoQR(tipo)
        }.addOnFailureListener {
            Toast.makeText(requireContext(), "Error al canjear", Toast.LENGTH_SHORT).show()
        }
    }

    private fun mostrarCodigoQR(tipo: String) {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("¡Recompensa Canjeada!")

        val imageView = ImageView(requireContext())
        imageView.setImageResource(R.drawable.qr_placeholder) // Asegúrate de tener esta imagen

        builder.setView(imageView)
        builder.setMessage(
            when (tipo) {
                "almuerzo" -> "Presenta este código en restaurantes aliados (La Mariscal)."
                "descuento" -> "Presenta este código en tiendas Marathon Sports."
                else -> "Presenta este código para tu recompensa."
            }
        )
        builder.setPositiveButton("Aceptar", null)
        builder.show()
    }
}
