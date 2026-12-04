package com.example.practica05.data

import android.content.Context
import android.util.Log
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
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class FotoWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return Result.success()
        val prefs = Preferencias(applicationContext)
        if (!prefs.fotoPendiente(uid)) return Result.success()

        val archivo = FotoPerfil.archivo(applicationContext, uid)
        if (!archivo.exists()) return Result.success()

        return try {
            val cuerpo = archivo.asRequestBody("image/jpeg".toMediaType())
            val parte = MultipartBody.Part.createFormData("file", archivo.name, cuerpo)
            val preset = "pasito_perfiles".toRequestBody("text/plain".toMediaType())

            val respuesta = CloudinaryClient.api.subir(parte, preset)
            val url = respuesta.secureUrl ?: return Result.retry()

            withTimeout(20_000) {
                FirebaseFirestore.getInstance().collection("usuarios").document(uid)
                    .set(mapOf("fotoUrl" to url), SetOptions.merge()).await()
            }
            prefs.marcarFotoPendiente(uid, false)
            Result.success()
        } catch (e: Exception) {
            Log.e("FotoWorker", "No se pudo subir la foto", e)
            Result.retry()
        }
    }

    companion object {
        fun programar(context: Context) {
            val request = OneTimeWorkRequestBuilder<FotoWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context)
                .enqueueUniqueWork("sync_foto", ExistingWorkPolicy.REPLACE, request)
        }
    }
}