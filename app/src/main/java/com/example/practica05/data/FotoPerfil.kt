package com.example.practica05.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File

object FotoPerfil {

    fun archivo(context: Context, uid: String) = File(context.filesDir, "perfil_$uid.jpg")

    // Lee la imagen elegida, la reduce a máx. 512 px y la guarda como JPEG
    fun guardarReducida(context: Context, uri: Uri, uid: String): Boolean {
        return try {
            val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, medidas)
            }
            var muestra = 1
            while (medidas.outWidth / muestra > 1024 || medidas.outHeight / muestra > 1024) muestra *= 2

            val opciones = BitmapFactory.Options().apply { inSampleSize = muestra }
            val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opciones)
            } ?: return false

            val escala = 512f / maxOf(bitmap.width, bitmap.height)
            val final = if (escala < 1f) {
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * escala).toInt(),
                    (bitmap.height * escala).toInt(),
                    true
                )
            } else bitmap

            archivo(context, uid).outputStream().use {
                final.compress(Bitmap.CompressFormat.JPEG, 85, it)
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    fun cargar(context: Context, uid: String): Bitmap? {
        val f = archivo(context, uid)
        return if (f.exists()) BitmapFactory.decodeFile(f.path) else null
    }
}