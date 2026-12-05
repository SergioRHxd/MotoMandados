package com.example.motomandados.data.repository

import android.content.Context
import com.example.motomandados.data.auth.Rol
import com.example.motomandados.data.model.Cuenta
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class UsuarioRepository(
    private val context: Context,
    private val alFallar: () -> Unit,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val usuarios = db.collection("usuarios")

    fun cuentas(): Flow<List<Cuenta>> = callbackFlow {
        val registro = usuarios.whereEqualTo("rol", Rol.REPARTIDOR.name)
            .addSnapshotListener { resultado, error ->
                if (error != null) close(error)
                else if (resultado != null) trySend(
                    resultado.documents.map {
                        Cuenta(
                            id = it.id,
                            nombre = it.getString("nombre").orEmpty(),
                            usuario = it.getString("usuario").orEmpty(),
                            activo = it.getBoolean("activo") == true,
                            telefono = it.getString("telefono").orEmpty()
                        )
                    }
                )
            }
        awaitClose { registro.remove() }
    }

    // La cuenta se crea en una segunda instancia para no cerrar la sesión del admin
    suspend fun crear(nombre: String, usuario: String, contrasena: String, telefono: String) {
        val app = FirebaseApp.getApps(context).firstOrNull { it.name == APP_ALTAS }
            ?: FirebaseApp.initializeApp(context, FirebaseApp.getInstance().options, APP_ALTAS)
        val auth = FirebaseAuth.getInstance(app)
        try {
            val nuevo = auth
                .createUserWithEmailAndPassword("$usuario@motomandados.local", contrasena)
                .await().user ?: error("Cuenta sin usuario")
            try {
                usuarios.document(nuevo.uid).set(
                    mapOf(
                        "nombre" to nombre,
                        "usuario" to usuario,
                        "rol" to Rol.REPARTIDOR.name,
                        "activo" to true,
                        "telefono" to telefono
                    )
                ).await()
            } catch (e: Exception) {
                // Sin perfil la cuenta no sirve: se elimina para poder reintentar
                nuevo.delete().await()
                throw e
            }
        } finally {
            auth.signOut()
        }
    }

    fun cambiarAcceso(id: String, activo: Boolean) {
        usuarios.document(id).update("activo", activo).addOnFailureListener { alFallar() }
    }

    fun cambiarTelefono(id: String, telefono: String) {
        usuarios.document(id).update("telefono", telefono).addOnFailureListener { alFallar() }
    }

    private companion object {
        const val APP_ALTAS = "altas"
    }
}
