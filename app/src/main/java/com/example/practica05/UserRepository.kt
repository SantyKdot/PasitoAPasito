package com.example.practica05

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

data class Usuario(
    val uid: String = "",
    val nombre: String = "",
    val correo: String = ""
)

class UserRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    // Convierte el nombre de usuario en el correo interno que usa Firebase
    fun usuarioACorreo(usuario: String): String =
        "${usuario.trim().lowercase().replace(" ", "")}@pasitoapp.com"

    // Registrar: crea la cuenta y guarda el perfil en Firestore
    suspend fun registrar(nombre: String, correo: String, password: String): Result<Unit> =
        try {
            val res = auth.createUserWithEmailAndPassword(correo, password).await()
            val uid = res.user!!.uid
            db.collection("usuarios").document(uid)
                .set(Usuario(uid, nombre, correo)).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }

    // Iniciar sesión
    suspend fun login(correo: String, password: String): Result<Unit> =
        try {
            auth.signInWithEmailAndPassword(correo, password).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }

    fun cerrarSesion() = auth.signOut()

    fun hayUsuarioActivo() = auth.currentUser != null

    // Leer todos los usuarios (se actualiza en tiempo real)
    fun escucharUsuarios(onCambio: (List<Usuario>) -> Unit) {
        db.collection("usuarios").addSnapshotListener { snap, _ ->
            val lista = snap?.toObjects(Usuario::class.java) ?: emptyList()
            onCambio(lista)
        }
    }
}