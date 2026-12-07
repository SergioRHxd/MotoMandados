package com.example.motomandados.data.repository

import com.example.motomandados.data.model.Lugar
import com.example.motomandados.data.model.Cliente
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

// Directorio de clientes; las escrituras quedan en cola sin conexión
class ClienteRepository(
    private val alFallar: () -> Unit,
    db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val clientes = db.collection("clientes")

    fun todos(): Flow<List<Cliente>> = callbackFlow {
        val registro = clientes.addSnapshotListener { resultado, error ->
            if (error != null) close(error)
            else if (resultado != null) trySend(
                resultado.documents.map {
                    Cliente(
                        id = it.id,
                        nombre = it.getString("nombre").orEmpty(),
                        telefono = it.getString("telefono").orEmpty(),
                        direccion = it.getString("direccion").orEmpty(),
                        referencias = it.getString("referencias").orEmpty(),
                        otros = (it.get("otros") as? List<*>).orEmpty().mapNotNull { dato ->
                            val lugar = dato as? Map<*, *> ?: return@mapNotNull null
                            Lugar(
                                direccion = lugar["direccion"] as? String ?: "",
                                referencias = lugar["referencias"] as? String ?: ""
                            )
                        }
                    )
                }.sortedBy { cliente -> cliente.nombre.lowercase() }
            )
        }
        awaitClose { registro.remove() }
    }

    // Sin id se crea; con id se actualiza
    fun guardar(cliente: Cliente) {
        val doc = if (cliente.id.isEmpty()) clientes.document() else clientes.document(cliente.id)
        doc.set(
            mapOf(
                "nombre" to cliente.nombre,
                "telefono" to cliente.telefono,
                "direccion" to cliente.direccion,
                "referencias" to cliente.referencias,
                "otros" to cliente.otros.map {
                    mapOf("direccion" to it.direccion, "referencias" to it.referencias)
                }
            )
        ).addOnFailureListener { alFallar() }
    }

    fun borrar(id: String) {
        clientes.document(id).delete().addOnFailureListener { alFallar() }
    }
}
