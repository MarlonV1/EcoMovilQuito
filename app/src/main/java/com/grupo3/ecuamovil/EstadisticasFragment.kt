package com.grupo3.ecuamovil

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.utils.ColorTemplate
import com.github.mikephil.charting.components.Description
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class EstadisticasFragment : Fragment() {

    private lateinit var lineChart: LineChart
    private lateinit var pieChart: PieChart
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private lateinit var txtViajes: TextView
    private lateinit var txtCo2: TextView
    private lateinit var txtDias: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_estadisticas, container, false)

        // Firebase
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        // Flecha atrás personalizada
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    requireActivity().supportFragmentManager.beginTransaction()
                        .replace(R.id.fragmentContainer, DashboardFragment())
                        .commit()
                }
            })

        // Referencias a vistas
        lineChart = view.findViewById(R.id.lineChart)
        pieChart = view.findViewById(R.id.pieChart)
        txtViajes = view.findViewById(R.id.txtViajes)
        txtCo2 = view.findViewById(R.id.txtCo2)
        txtDias = view.findViewById(R.id.txtDias)

        // Cargar datos reales del usuario desde Firebase
        cargarDatosDesdeFirebase()

        return view
    }

    private fun cargarDatosDesdeFirebase() {
        val uid = auth.currentUser?.uid ?: return
        val viajesRef = firestore.collection("usuarios")
            .document(uid)
            .collection("viajes")

        viajesRef.get().addOnSuccessListener { result ->
            val viajesPorTipo = mutableMapOf<String, Int>()
            val viajesPorMes = mutableMapOf<String, Int>()
            val fechasUnicas = mutableSetOf<String>()

            var viajesFinalizados = 0
            var co2Ahorrado = 0.0

            for (doc in result) {
                val estado = doc.getString("estado") ?: ""
                if (estado != "finalizado") continue

                viajesFinalizados++

                val tipo = doc.getString("transporte") ?: "Otro"
                val timestamp = doc.getTimestamp("fecha")
                val fechaStr = timestamp?.toDate()?.toString() ?: ""

                // === CO2 estimado por transporte ===
                co2Ahorrado += when (tipo) {
                    "BiciQ" -> 0.3
                    "Caminata" -> 0.5
                    "Transporte Público" -> 0.1
                    "Carpooling" -> 0.2
                    else -> 0.0
                }

                // === Contar por tipo de transporte ===
                viajesPorTipo[tipo] = (viajesPorTipo[tipo] ?: 0) + 1

                // === Contar por mes ===
                val mes = try {
                    fechaStr.substring(5, 7)
                } catch (e: Exception) {
                    "??"
                }

                val nombreMes = mapOf(
                    "01" to "Ene", "02" to "Feb", "03" to "Mar", "04" to "Abr",
                    "05" to "May", "06" to "Jun", "07" to "Jul", "08" to "Ago",
                    "09" to "Sep", "10" to "Oct", "11" to "Nov", "12" to "Dic"
                )[mes] ?: mes

                viajesPorMes[nombreMes] = (viajesPorMes[nombreMes] ?: 0) + 1

                if (fechaStr.isNotBlank()) {
                    fechasUnicas.add(fechaStr.substring(0, 10)) // yyyy-MM-dd
                }
            }

            // === Actualizar vistas ===
            txtViajes.text = "Viajes realizados: $viajesFinalizados"
            txtCo2.text = "CO2 ahorrado: ${"%.1f".format(co2Ahorrado)} kg"
            txtDias.text = "Días activos: ${fechasUnicas.size}"

            actualizarPieChart(viajesPorTipo)
            actualizarLineChart(viajesPorMes)
        }
    }

    private fun actualizarPieChart(viajesPorTipo: Map<String, Int>) {
        val entries = viajesPorTipo.map { (tipo, cantidad) ->
            PieEntry(cantidad.toFloat(), tipo)
        }

        val pieDataSet = PieDataSet(entries, "")
        pieDataSet.colors = ColorTemplate.MATERIAL_COLORS.toList()
        pieDataSet.valueTextColor = Color.WHITE
        pieDataSet.valueTextSize = 14f

        pieChart.data = PieData(pieDataSet)
        pieChart.centerText = "Este mes"
        pieChart.setCenterTextSize(16f)
        pieChart.setEntryLabelColor(Color.BLACK)
        pieChart.description.isEnabled = false
        pieChart.animateY(1000)
        pieChart.invalidate()
    }

    private fun actualizarLineChart(viajesPorMes: Map<String, Int>) {
        val mesesOrdenados = listOf("Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic")
        val entries = ArrayList<Entry>()

        mesesOrdenados.forEachIndexed { index, mes ->
            val cantidad = viajesPorMes[mes] ?: 0
            entries.add(Entry(index.toFloat(), cantidad.toFloat()))
        }

        val lineDataSet = LineDataSet(entries, "Viajes por mes")
        lineDataSet.color = Color.BLUE
        lineDataSet.setCircleColor(Color.BLUE)
        lineDataSet.circleRadius = 5f
        lineDataSet.valueTextSize = 10f

        lineChart.data = LineData(lineDataSet)

        val desc = Description()
        desc.text = "Historial de viajes"
        desc.textSize = 12f
        lineChart.description = desc
        lineChart.xAxis.valueFormatter = IndexAxisValueFormatter(mesesOrdenados)
        lineChart.axisRight.isEnabled = false
        lineChart.animateX(1500)
        lineChart.invalidate()
    }
}
