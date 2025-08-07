package com.grupo3.ecuamovil

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.activity.OnBackPressedCallback
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class CarpoolingFragment : Fragment() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_carpooling, container, false)

        // Firebase
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        // Botón 1 (María González)
        view.findViewById<Button>(R.id.btnReservar1).setOnClickListener {
            realizarReserva(
                puntosGanados = 25,
                nombreConductor = "María González",
                ruta = "La Carolina → Centro Histórico",
                precio = 2.5,
                vehiculo = "Toyota Corolla 2020"
            )
        }

        // Botón 2 (Carlos Mendoza)
        view.findViewById<Button>(R.id.btnReservar2).setOnClickListener {
            realizarReserva(
                puntosGanados = 30,
                nombreConductor = "Carlos Mendoza",
                ruta = "Cumbayá → La Mariscal",
                precio = 3.0,
                vehiculo = "Chevrolet Sail 2019"
            )
        }

        // Flecha atrás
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

    private fun realizarReserva(
        puntosGanados: Int,
        nombreConductor: String,
        ruta: String,
        precio: Double,
        vehiculo: String
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            Toast.makeText(requireContext(), "Usuario no autenticado", Toast.LENGTH_SHORT).show()
            return
        }

        val reserva = hashMapOf(
            "idUsuario" to uid,
            "nombreConductor" to nombreConductor,
            "ruta" to ruta,
            "precio" to precio,
            "vehiculo" to vehiculo,
            "puntosGanados" to puntosGanados,
            "fechaReserva" to FieldValue.serverTimestamp()
        )

        firestore.collection("reservas")
            .add(reserva)
            .addOnSuccessListener {
                // Sumar puntos al usuario
                firestore.collection("usuarios").document(uid)
                    .update("puntos", FieldValue.increment(puntosGanados.toLong()))

                // Mostrar alerta
                AlertDialog.Builder(requireContext())
                    .setTitle("¡Reserva Exitosa!")
                    .setMessage("Has reservado el viaje con $nombreConductor.\n\n🎉 ¡Ganaste $puntosGanados puntos!")
                    .setPositiveButton("Aceptar", null)
                    .show()
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Error al guardar la reserva", Toast.LENGTH_SHORT).show()
            }
    }
}
