package com.example.motomandados.data.auth

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

enum class Rol { ADMIN, REPARTIDOR }

data class Sesion(val uid: String, val nombre: String, val rol: Rol)

class CuentaNoAutorizada : Exception()

class SesionRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    val haySesion: Boolean get() = auth.currentUser != null
    val uid: String? get() = auth.currentUser?.uid

    // El usuario se guarda en Auth como correo interno
    suspend fun entrar(usuario: String, contrasena: String): Sesion {
        val correo = "${usuario.trim().lowercase()}@motomandados.local"
        auth.signInWithEmailAndPassword(correo, contrasena).await()
        return cargar()
    }

    // Lee rol y estado de la cuenta; sin documento válido se cierra la sesión
    suspend fun cargar(): Sesion {
        val uid = auth.currentUser?.uid ?: throw CuentaNoAutorizada()
        val doc = db.collection("usuarios").document(uid).get().await()
        val rol = Rol.entries.firstOrNull { it.name == doc.getString("rol") }
        if (rol == null || doc.getBoolean("activo") != true) {
            salir()
            throw CuentaNoAutorizada()
        }
        return Sesion(uid, doc.getString("nombre").orEmpty(), rol)
    }

    // Confirma la contraseña actual antes de cambiarla
    suspend fun cambiarClave(actual: String, nueva: String) {
        val usuario = auth.currentUser ?: throw CuentaNoAutorizada()
        usuario.reauthenticate(EmailAuthProvider.getCredential(usuario.email.orEmpty(), actual)).await()
        usuario.updatePassword(nueva).await()
    }

    fun salir() = auth.signOut()
}
