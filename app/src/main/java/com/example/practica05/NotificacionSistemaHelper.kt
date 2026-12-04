package com.example.practica05

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object NotificacionSistemaHelper {

    const val CANAL_ID = "canal_sesion_practica05"
    private const val CANAL_NOMBRE = "Sesiones - Contador de pasos"
    private const val NOTIF_ID_LOGIN_EXITOSO = 1001

    fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CANAL_ID,
                CANAL_NOMBRE,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notificación en la barra de estado cuando inicia sesión un operador"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun mostrarNotificacionLoginExitoso(context: Context, operador: String) {
        crearCanal(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intentDetalle = Intent(context, DetalleOperacionActivity::class.java).apply {
            putExtra("EXTRA_OPERADOR_ID", operador)
            putExtra("EXTRA_TIMESTAMP", System.currentTimeMillis())
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intentDetalle,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificacion = NotificationCompat.Builder(context, CANAL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Sesión iniciada correctamente")
            .setContentText("Operador $operador autorizado en Contador de pasos.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_LOGIN_EXITOSO, notificacion)
    }
}
