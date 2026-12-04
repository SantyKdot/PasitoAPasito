package com.example.practica05

import android.app.Dialog
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment

class SesionDenegadaDialogFragment(
    private val detalleError: String? = null,
    private val onConfirmar: () -> Unit = {},
    private val onCancelar: () -> Unit = {}
) : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val mensaje = if (!detalleError.isNullOrBlank()) {
            "No se pudo iniciar sesión ($detalleError). INTENTE DE NUEVO"
        } else {
            "No se pudo iniciar sesión. INTENTE DE NUEVO"
        }

        return AlertDialog.Builder(requireContext())
            .setTitle("Sesión Denegada")
            .setMessage(mensaje)
            .setIcon(android.R.drawable.ic_dialog_alert)
            .setPositiveButton("Confirmar") { _, _ -> onConfirmar() }
            .setNegativeButton("Cancelar") { _, _ -> onCancelar() }
            .create()
    }
}
