package com.example.practica05.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.concurrent.TimeUnit

class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return Result.success()
        val dao = AppDatabase.obtener(applicationContext).registroPasosDao()
        val db = FirebaseFirestore.getInstance()

        return try {
            for (local in dao.pendientes(uid)) {
                val doc = db.collection("usuarios").document(uid)
                    .collection("pasos").document(local.fecha)

                val remoto = withTimeout(20_000) { doc.get().await() }
                val remotoActualizado = remoto.getLong("actualizadoEn") ?: 0L
                val remotoPasos = remoto.getLong("pasos")?.toInt()

                if (remoto.exists() && remotoPasos != null && remotoActualizado > local.actualizadoEn) {
                    // Conflicto: gana el dato más reciente (el de la nube)
                    dao.guardar(
                        local.copy(
                            pasos = remotoPasos,
                            actualizadoEn = remotoActualizado,
                            sincronizado = true
                        )
                    )
                } else {
                    // Gana el dato local: se sube a Firestore
                    val datos = mapOf(
                        "fecha" to local.fecha,
                        "pasos" to local.pasos,
                        "usuario" to local.usuario,
                        "actualizadoEn" to local.actualizadoEn
                    )
                    withTimeout(20_000) { doc.set(datos).await() }
                    dao.marcarSincronizado(local.id)
                }
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()   // sin red o error temporal: WorkManager reintenta solo
        }
    }

    companion object {
        // Programa la sincronización: espera internet y 5 s sin cambios (evita subir en cada paso)
        fun programar(context: Context) {
            val request = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setInitialDelay(5, TimeUnit.SECONDS)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context)
                .enqueueUniqueWork("sync_pasos", ExistingWorkPolicy.REPLACE, request)
        }
    }
}