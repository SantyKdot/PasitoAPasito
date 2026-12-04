package com.example.practica05

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import kotlinx.coroutines.launch

class RegistroActivity : AppCompatActivity() {

    private lateinit var etNuevoUsuario: TextInputEditText
    private lateinit var etNuevaContrasena: TextInputEditText
    private lateinit var btnGuardarRegistro: Button
    private lateinit var tvEstadoRegistro: TextView

    private val repo = UserRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_registro)

        etNuevoUsuario = findViewById(R.id.etNuevoUsuario)
        etNuevaContrasena = findViewById(R.id.etNuevaContrasena)
        btnGuardarRegistro = findViewById(R.id.btnGuardarRegistro)
        tvEstadoRegistro = findViewById(R.id.tvEstadoRegistro)

        btnGuardarRegistro.setOnClickListener {
            val usuario = etNuevoUsuario.text?.toString()?.trim() ?: ""
            val contrasena = etNuevaContrasena.text?.toString()?.trim() ?: ""

            if (usuario.isEmpty() || contrasena.isEmpty()) {
                Toast.makeText(this, "Ingresa un nombre de usuario y contraseña", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            registrarUsuario(usuario, contrasena)
        }
    }

    private fun registrarUsuario(usuario: String, contrasena: String) {
        if (contrasena.length < 6) {
            Toast.makeText(this, "La contraseña debe tener mínimo 6 caracteres", Toast.LENGTH_SHORT).show()
            return
        }

        btnGuardarRegistro.isEnabled = false
        tvEstadoRegistro.text = "Consola: Guardando usuario en Firebase..."

        val correo = repo.usuarioACorreo(usuario)

        lifecycleScope.launch {
            repo.registrar(usuario, correo, contrasena)
                .onSuccess {
                    tvEstadoRegistro.text = "Consola: Usuario registrado ($usuario)"
                    Toast.makeText(this@RegistroActivity, "Usuario registrado", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .onFailure { e ->
                    val msg = when (e) {
                        is FirebaseAuthUserCollisionException -> "Ese usuario ya existe"
                        is FirebaseNetworkException -> "Sin conexión a internet"
                        else -> e.localizedMessage ?: "No se pudo completar el registro"
                    }
                    tvEstadoRegistro.text = "Consola: Error - $msg"
                    Toast.makeText(this@RegistroActivity, msg, Toast.LENGTH_SHORT).show()
                }
            btnGuardarRegistro.isEnabled = true
        }
    }
}
