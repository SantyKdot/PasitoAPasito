package com.example.practica05

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.example.practica05.data.Preferencias
import kotlinx.coroutines.flow.first
class MainActivity : AppCompatActivity() {

    private lateinit var etOperador: TextInputEditText
    private lateinit var etContrasena: TextInputEditText
    private lateinit var btnNavegar: Button
    private lateinit var btnIrRegistro: Button
    private lateinit var tvConsola: TextView

    private val repo = UserRepository()
    private val prefs by lazy { Preferencias(applicationContext) }
    private val permisoNotificacionesLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            tvConsola.text = "Consola: Permiso de notificaciones concedido."
        } else {
            tvConsola.text = "Consola: Permiso de notificaciones denegado en barra de estado."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        NotificacionSistemaHelper.crearCanal(this)
        solicitarPermisoNotificacionesSiAplica()

        etOperador = findViewById(R.id.etOperador)
        etContrasena = findViewById(R.id.etContrasena)
        btnNavegar = findViewById(R.id.btnNavegar)
        btnIrRegistro = findViewById(R.id.btnIrRegistro)
        tvConsola = findViewById(R.id.tvConsola)

        tvConsola.text = "Consola: Esperando operador..."

        btnNavegar.setOnClickListener {
            val operador = etOperador.text?.toString()?.trim() ?: ""
            val contrasena = etContrasena.text?.toString()?.trim() ?: ""

            if (operador.isEmpty() || contrasena.isEmpty()) {
                Toast.makeText(this, "Ingresa usuario y contraseña", Toast.LENGTH_SHORT).show()
                mostrarDialogoSesionDenegada("Faltan usuario o contraseña")
                return@setOnClickListener
            }

            autenticarOperador(operador, contrasena)
        }

        btnIrRegistro.setOnClickListener {
            tvConsola.text = "Consola: Abriendo pantalla de registro..."
            startActivity(Intent(this, RegistroActivity::class.java))
        }
    }

    private fun solicitarPermisoNotificacionesSiAplica() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val yaConcedido = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!yaConcedido) {
                permisoNotificacionesLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun autenticarOperador(operador: String, contrasena: String) {
        btnNavegar.isEnabled = false
        btnIrRegistro.isEnabled = false
        tvConsola.text = "Consola: Consultando base de datos..."

        val correo = repo.usuarioACorreo(operador)

        lifecycleScope.launch {
            repo.login(correo, contrasena)
                .onSuccess {
                    prefs.guardarUltimoUsuario(operador)
                    tvConsola.text = "Consola: Operador $operador autorizado. Despachando vista..."

                    // TIPO 4: Notificación en la barra de estado al iniciar sesión
                    NotificacionSistemaHelper.mostrarNotificacionLoginExitoso(
                        this@MainActivity,
                        operador
                    )

                    val transicionIntent = Intent(this@MainActivity, DetalleOperacionActivity::class.java).apply {
                        putExtra("EXTRA_OPERADOR_ID", operador)
                        putExtra("EXTRA_TIMESTAMP", System.currentTimeMillis())
                    }
                    startActivity(transicionIntent)
                }
                .onFailure { e ->
                    val errorMsg = when (e) {
                        is FirebaseNetworkException -> "Sin conexión a internet"
                        is FirebaseAuthInvalidCredentialsException,
                        is FirebaseAuthInvalidUserException -> "Usuario o contraseña incorrectos"
                        else -> e.localizedMessage ?: "No se pudo iniciar sesión"
                    }
                    tvConsola.text = "Consola: Error - $errorMsg"
                    Toast.makeText(this@MainActivity, errorMsg, Toast.LENGTH_SHORT).show()

                    // TIPO 3: Decisión crítica modal cuando no se inicia sesión
                    mostrarDialogoSesionDenegada(errorMsg)
                }

            btnNavegar.isEnabled = true
            btnIrRegistro.isEnabled = true
        }
    }

    private fun mostrarDialogoSesionDenegada(detalle: String? = null) {
        if (supportFragmentManager.isStateSaved) return

        SesionDenegadaDialogFragment(
            detalleError = detalle,
            onConfirmar = {
                etContrasena.text?.clear()
                etContrasena.requestFocus()
                tvConsola.text = "Consola: Reintento confirmado. Ingresa tus datos nuevamente."
            },
            onCancelar = {
                tvConsola.text = "Consola: Alerta de sesión denegada cerrada."
            }
        ).show(supportFragmentManager, "DialogSesionDenegada")
    }

    override fun onResume() {
        super.onResume()
        etOperador.text?.clear()
        etContrasena.text?.clear()
        lifecycleScope.launch { etOperador.setText(prefs.ultimoUsuario.first()) }
        btnNavegar.isEnabled = true
        btnIrRegistro.isEnabled = true
        tvConsola.text = "Consola: Esperando operador..."
    }
}
