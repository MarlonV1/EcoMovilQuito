package com.grupo3.ecuamovil

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private lateinit var editNombre: EditText
    private lateinit var editTelefono: EditText
    private lateinit var editEmail: EditText
    private lateinit var editDireccion: EditText
    private lateinit var editFechaNacimiento: EditText
    private lateinit var editContactoEmergencia: EditText
    private lateinit var checkVehiculo: CheckBox
    private lateinit var editContrasena: EditText
    private lateinit var btnCrearCuenta: Button

    private lateinit var btnLoginTab: Button
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        editNombre = findViewById(R.id.editNombre)
        editTelefono = findViewById(R.id.editTelefono)
        editEmail = findViewById(R.id.editEmail)
        editDireccion = findViewById(R.id.editDireccion)
        editFechaNacimiento = findViewById(R.id.editFechaNacimiento)
        editContactoEmergencia = findViewById(R.id.editContactoEmergencia)
        checkVehiculo = findViewById(R.id.checkVehiculo)
        editContrasena = findViewById(R.id.editContrasena)
        btnCrearCuenta = findViewById(R.id.btnCrearCuenta)

        btnLoginTab = findViewById(R.id.btnLoginTab)
        btnLoginTab.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        btnCrearCuenta.setOnClickListener {
            val nombre = editNombre.text.toString().trim()
            val telefono = editTelefono.text.toString().trim()
            val correo = editEmail.text.toString().trim()
            val direccion = editDireccion.text.toString().trim()
            val fechaNacimiento = editFechaNacimiento.text.toString().trim()
            val contactoEmergencia = editContactoEmergencia.text.toString().trim()
            val contrasena = editContrasena.text.toString().trim()
            val tieneVehiculo = checkVehiculo.isChecked

            if (nombre.isEmpty() || telefono.isEmpty() || correo.isEmpty() || direccion.isEmpty() ||
                fechaNacimiento.isEmpty() || contactoEmergencia.isEmpty() || contrasena.isEmpty()) {
                Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
                Toast.makeText(this, "Correo no válido", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (contrasena.length < 6) {
                Toast.makeText(this, "La contraseña debe tener al menos 6 caracteres", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            registrarUsuario(nombre, telefono, correo, direccion, fechaNacimiento, contactoEmergencia, contrasena, tieneVehiculo)
        }
    }

    private fun registrarUsuario(nombre: String, telefono: String, correo: String, direccion: String,
                                 fechaNacimiento: String, contactoEmergencia: String,
                                 contrasena: String, tieneVehiculo: Boolean) {

        auth.createUserWithEmailAndPassword(correo, contrasena)
            .addOnSuccessListener { authResult ->
                val uid = authResult.user?.uid ?: return@addOnSuccessListener

                val datos = hashMapOf(
                    "nombre" to nombre,
                    "telefono" to telefono,
                    "correo" to correo,
                    "direccion" to direccion,
                    "fechaNacimiento" to fechaNacimiento,
                    "contactoEmergencia" to contactoEmergencia,
                    "tieneVehiculo" to tieneVehiculo,
                    "rol" to "usuario"
                )

                firestore.collection("usuarios").document(uid)
                    .set(datos)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Registro exitoso", Toast.LENGTH_SHORT).show()
                        startActivity(Intent(this, LoginActivity::class.java))
                        finish()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Error al guardar datos", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al registrar: ${it.message}", Toast.LENGTH_LONG).show()
            }
    }
}
