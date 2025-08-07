package com.grupo3.ecuamovil

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class PlanificarFragment : Fragment() {

    private lateinit var etOrigen: EditText
    private lateinit var etDestino: EditText
    private lateinit var rgTransportes: RadioGroup
    private lateinit var btnPlanificar: Button
    private lateinit var tvEstadoViaje: TextView
    private lateinit var contenedorAcciones: LinearLayout
    private lateinit var btnFinalizar: Button
    private lateinit var btnCancelar: Button

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private var idViaje: String? = null
    private var puntosAGanar: Int = 0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_planificar, container, false)

        // Firebase
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        // Referencias de UI
        etOrigen = view.findViewById(R.id.etOrigen)
        etDestino = view.findViewById(R.id.etDestino)
        rgTransportes = view.findViewById(R.id.rgTransportes)
        btnPlanificar = view.findViewById(R.id.btnPlanificar)
        tvEstadoViaje = view.findViewById(R.id.tvEstadoViaje)
        contenedorAcciones = view.findViewById(R.id.contenedorAcciones)
        btnFinalizar = view.findViewById(R.id.btnFinalizar)
        btnCancelar = view.findViewById(R.id.btnCancelar)

        btnPlanificar.setOnClickListener { planificarViaje() }
        btnFinalizar.setOnClickListener { finalizarViaje() }
        btnCancelar.setOnClickListener { cancelarViaje() }

        // Control del botón de retroceso físico → va al Dashboard
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    requireActivity().supportFragmentManager.beginTransaction()
                        .replace(R.id.fragmentContainer, DashboardFragment())
                        .commit()
                }
            })

        return view
    }

    private fun planificarViaje() {
        val origen = etOrigen.text.toString().trim()
        val destino = etDestino.text.toString().trim()
        val transporteId = rgTransportes.checkedRadioButtonId

        if (origen.isEmpty() || destino.isEmpty() || transporteId == -1) {
            Toast.makeText(requireContext(), "Completa todos los campos", Toast.LENGTH_SHORT).show()
            return
        }

        val transporte = when (transporteId) {
            R.id.rbAuto -> "Auto Privado"
            R.id.rbTransportePublico -> "Transporte Público"
            R.id.rbBici -> "BiciQ"
            R.id.rbCaminata -> "Caminata"
            else -> "Otro"
        }

        puntosAGanar = when (transporte) {
            "Auto Privado" -> 0
            "Transporte Público" -> 50
            "BiciQ" -> 100
            "Caminata" -> 150
            else -> 0
        }

        val uid = auth.currentUser?.uid ?: return
        val viaje = hashMapOf(
            "origen" to origen,
            "destino" to destino,
            "transporte" to transporte,
            "estado" to "en curso",
            "puntos" to puntosAGanar,
            "fecha" to FieldValue.serverTimestamp()
        )

        firestore.collection("usuarios").document(uid)
            .collection("viajes")
            .add(viaje)
            .addOnSuccessListener { document ->
                idViaje = document.id
                tvEstadoViaje.text = "Viajando..."
                contenedorAcciones.visibility = View.VISIBLE
                btnPlanificar.isEnabled = false
                Toast.makeText(requireContext(), "¡Viaje iniciado!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Error al guardar viaje", Toast.LENGTH_SHORT).show()
            }
    }

    private fun finalizarViaje() {
        val uid = auth.currentUser?.uid ?: return
        val id = idViaje ?: return

        firestore.collection("usuarios").document(uid)
            .collection("viajes").document(id)
            .update("estado", "finalizado")
            .addOnSuccessListener {
                sumarPuntos(uid)
                tvEstadoViaje.text = "¡Viaje finalizado!"
                contenedorAcciones.visibility = View.GONE
                btnPlanificar.isEnabled = true
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Error al finalizar viaje", Toast.LENGTH_SHORT).show()
            }
    }

    private fun cancelarViaje() {
        val uid = auth.currentUser?.uid ?: return
        val id = idViaje ?: return

        firestore.collection("usuarios").document(uid)
            .collection("viajes").document(id)
            .delete()
            .addOnSuccessListener {
                tvEstadoViaje.text = "Viaje cancelado"
                contenedorAcciones.visibility = View.GONE
                btnPlanificar.isEnabled = true
                Toast.makeText(requireContext(), "Viaje cancelado", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Error al cancelar", Toast.LENGTH_SHORT).show()
            }
    }

    private fun sumarPuntos(uid: String) {
        val userRef = firestore.collection("usuarios").document(uid)

        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(userRef)
            val puntosActuales = snapshot.getLong("puntos") ?: 0
            val nuevosPuntos = puntosActuales + puntosAGanar
            transaction.update(userRef, "puntos", nuevosPuntos)
        }.addOnSuccessListener {
            Toast.makeText(requireContext(), "Ganaste $puntosAGanar puntos", Toast.LENGTH_SHORT).show()
        }.addOnFailureListener {
            Toast.makeText(requireContext(), "No se pudieron guardar los puntos", Toast.LENGTH_SHORT).show()
        }
    }
}
