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
        // Repartidores, y el admin que activó el modo repartidor
        val registro = usuarios.whereIn("rol", listOf(Rol.REPARTIDOR.name, Rol.ADMIN.name))
            .addSnapshotListener { resultado, error ->
                if (error != null) close(error)
                else if (resultado != null) trySend(
                    resultado.documents.filter {
                        it.getString("rol") == Rol.REPARTIDOR.name || it.getBoolean("conRuta") == true
                    }.map {
                        Cuenta(
                            id = it.id,
                            nombre = it.getString("nombre").orEmpty(),
                            usuario = it.getString("usuario").orEmpty(),
                            activo = it.getBoolean("activo") == true,
                            telefono = it.getString("telefono").orEmpty(),
                            admin = it.getString("rol") == Rol.ADMIN.name,
                            conRuta = it.getBoolean("conRuta") == true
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

    fun cambiarDatos(id: String, nombre: String, telefono: String) {
        usuarios.document(id).update(mapOf("nombre" to nombre, "telefono" to telefono))
            .addOnFailureListener { alFallar() }
    }

    // Perfil de una cuenta, sea admin o repartidor
    fun perfil(uid: String): Flow<Cuenta?> = callbackFlow {
        val registro = usuarios.document(uid).addSnapshotListener { doc, error ->
            if (error != null) close(error)
            else if (doc != null) trySend(
                if (!doc.exists()) null
                else Cuenta(
                    id = doc.id,
                    nombre = doc.getString("nombre").orEmpty(),
                    usuario = doc.getString("usuario").orEmpty(),
                    activo = doc.getBoolean("activo") == true,
                    telefono = doc.getString("telefono").orEmpty(),
                    admin = doc.getString("rol") == Rol.ADMIN.name,
                    conRuta = doc.getBoolean("conRuta") == true
                )
            )
        }
        awaitClose { registro.remove() }
    }

    // El admin aparece como repartidor asignable
    fun activarRuta(uid: String) {
        usuarios.document(uid).update("conRuta", true).addOnFailureListener { alFallar() }
    }

    private companion object {
        const val APP_ALTAS = "altas"
    }
}
