package com.example.practica05

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.practica05.data.AppDatabase
import com.example.practica05.data.Preferencias
import com.example.practica05.data.RegistroPasos
import com.example.practica05.data.SyncWorker
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.time.LocalDate
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import com.example.practica05.data.FotoPerfil
import com.example.practica05.data.FotoWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
class DetalleOperacionActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var tvReporte: TextView
    private lateinit var btnCerrarRegresar: Button
    private lateinit var tvContadorPasos: TextView
    private lateinit var tvEstadoSensor: TextView
    private lateinit var btnReiniciarPasos: Button
    private lateinit var btnSumarPaso: Button
    private lateinit var tvMeta: TextView
    private lateinit var btnCambiarMeta: Button

    private lateinit var ivPerfil: ImageView

    private val selectorFoto = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val idUsuario = uid
        if (uri != null && idUsuario != null) {
            lifecycleScope.launch {
                val ok = withContext(Dispatchers.IO) {
                    FotoPerfil.guardarReducida(applicationContext, uri, idUsuario)
                }
                if (ok) {
                    prefs.marcarFotoPendiente(idUsuario, true)
                    mostrarFoto()
                    FotoWorker.programar(applicationContext)
                } else {
                    Toast.makeText(this@DetalleOperacionActivity, "No se pudo usar esa imagen", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private lateinit var sensorManager: SensorManager
    private var sensorPasos: Sensor? = null

    // Room (datos) y DataStore (preferencias)
    private val dao by lazy { AppDatabase.obtener(this).registroPasosDao() }
    private val prefs by lazy { Preferencias(applicationContext) }
    private var uid: String? = null
    private var operador = "DESCONOCIDO"
    private val fechaHoy: String = LocalDate.now().toString()   // yyyy-MM-dd
    private var meta = 6000

    private var pasosCargados = 0
    private var cargado = false
    private var ultimoGuardado = -1

    private var ultimoTotal = 0f
    private var base: Float? = null
    private var manuales = 0

    private val permisoActividadLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) registrarSensor()
        else tvEstadoSensor.text = "Permiso denegado. Usa el botón +1 paso."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detalle_operacion)

        tvReporte = findViewById(R.id.tvReporte)
        btnCerrarRegresar = findViewById(R.id.btnCerrarRegresar)
        tvContadorPasos = findViewById(R.id.tvContadorPasos)
        tvEstadoSensor = findViewById(R.id.tvEstadoSensor)
        btnReiniciarPasos = findViewById(R.id.btnReiniciarPasos)
        btnSumarPaso = findViewById(R.id.btnSumarPaso)
        tvMeta = findViewById(R.id.tvMeta)
        btnCambiarMeta = findViewById(R.id.btnCambiarMeta)
        ivPerfil = findViewById(R.id.ivPerfil)

        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        sensorPasos = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

        operador = intent.getStringExtra("EXTRA_OPERADOR_ID") ?: "DESCONOCIDO"
        val timestamp = intent.getLongExtra("EXTRA_TIMESTAMP", 0L)
        val hiloActual = if (Thread.currentThread() == Looper.getMainLooper().thread) "main" else Thread.currentThread().name

        tvReporte.text = """
            [SESIÓN DESPACHADA]
            • Operador: $operador
            • Timestamp de Envío: $timestamp ms
            • Hilo de Ejecución: $hiloActual
        """.trimIndent()

        uid = FirebaseAuth.getInstance().currentUser?.uid

        // Sube lo que haya quedado pendiente de antes
        SyncWorker.programar(applicationContext)

        FotoWorker.programar(applicationContext)
        mostrarFoto()
        ivPerfil.setOnClickListener {
            selectorFoto.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        // Cargar los pasos que ya se guardaron hoy para este usuario
        lifecycleScope.launch {
            uid?.let { pasosCargados = dao.obtenerDelDia(it, fechaHoy)?.pasos ?: 0 }
            cargado = true
            actualizarPantalla()
        }

        // Meta diaria desde DataStore (se actualiza sola al cambiarla)
        lifecycleScope.launch {
            prefs.metaDiaria.collect {
                meta = it
                actualizarPantalla()
            }
        }

        btnSumarPaso.setOnClickListener {
            manuales++
            actualizarPantalla()
        }

        btnReiniciarPasos.setOnClickListener {
            pasosCargados = 0
            base = ultimoTotal
            manuales = 0
            actualizarPantalla()
        }

        btnCambiarMeta.setOnClickListener { mostrarDialogoMeta() }

        btnCerrarRegresar.setOnClickListener { finish() }

        actualizarPantalla()
    }

    private fun mostrarDialogoMeta() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(meta.toString())
        }
        AlertDialog.Builder(this)
            .setTitle("Meta diaria de pasos")
            .setView(input)
            .setPositiveButton("Guardar") { _, _ ->
                val nueva = input.text.toString().toIntOrNull()
                if (nueva != null && nueva > 0) {
                    lifecycleScope.launch { prefs.guardarMeta(nueva) }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    private fun mostrarFoto() {
        val idUsuario = uid ?: return
        lifecycleScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                FotoPerfil.cargar(applicationContext, idUsuario)
            }
            if (bitmap != null) {
                ivPerfil.scaleType = ImageView.ScaleType.CENTER_CROP
                ivPerfil.setImageBitmap(bitmap)
            }
        }
    }
    override fun onResume() {
        super.onResume()
        pedirPermisoYRegistrar()
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    private fun pedirPermisoYRegistrar() {
        if (sensorPasos == null) {
            tvEstadoSensor.text = "Este dispositivo no tiene sensor de pasos. Usa +1 paso."
            return
        }
        val necesitaPermiso = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val concedido = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED

        if (necesitaPermiso && !concedido) {
            permisoActividadLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        } else {
            registrarSensor()
        }
    }

    private fun registrarSensor() {
        sensorManager.registerListener(this, sensorPasos, SensorManager.SENSOR_DELAY_UI)
        tvEstadoSensor.text = "Sensor de pasos activo"
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_STEP_COUNTER) {
            ultimoTotal = event.values[0]
            if (base == null) base = ultimoTotal
            actualizarPantalla()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun pasosActuales(): Int =
        pasosCargados + (ultimoTotal - (base ?: ultimoTotal)).toInt() + manuales

    private fun actualizarPantalla() {
        val total = pasosActuales()
        tvContadorPasos.text = total.toString()
        val porcentaje = if (meta > 0) (total * 100 / meta).coerceAtMost(100) else 0
        tvMeta.text = "Meta diaria: $meta pasos ($porcentaje%)"
        guardarEnRoom(total)
    }

    // Guarda en la base local (sin internet); queda pendiente de sincronizar
    private fun guardarEnRoom(total: Int) {
        val idUsuario = uid ?: return
        if (!cargado || total == ultimoGuardado) return
        ultimoGuardado = total

        lifecycleScope.launch {
            dao.guardar(
                RegistroPasos(
                    uid = idUsuario,
                    usuario = operador,
                    fecha = fechaHoy,
                    pasos = total,
                    actualizadoEn = System.currentTimeMillis(),
                    sincronizado = false
                )
            )
            SyncWorker.programar(applicationContext)
        }
    }
}