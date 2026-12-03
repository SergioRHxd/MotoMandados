package com.example.motomandados.data.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

object Notificaciones {
    const val CANAL = "pedidos"

    // Canal con prioridad alta para que el aviso suene aunque la app esté cerrada
    fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val canal = NotificationChannel(CANAL, "Pedidos nuevos", NotificationManager.IMPORTANCE_HIGH)
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    // Guarda el token de este teléfono en el perfil del repartidor
    suspend fun registrarToken(uid: String) {
        val token = FirebaseMessaging.getInstance().token.await()
        guardarToken(uid, token).await()
    }

    // Al salir, este teléfono deja de recibir avisos de la cuenta.
    // Con límite de tiempo para no bloquear la salida sin conexión.
    suspend fun quitarToken(uid: String) {
        intentar {
            FirebaseFirestore.getInstance().collection("usuarios").document(uid)
                .update("fcmToken", FieldValue.delete()).await()
        }
        intentar { FirebaseMessaging.getInstance().deleteToken().await() }
    }

    private suspend fun intentar(accion: suspend () -> Unit) {
        try {
            withTimeoutOrNull(3_000) { accion() }
        } catch (e: Exception) {
            Log.w("Avisos", "No se pudo quitar el token", e)
        }
    }

    fun guardarToken(uid: String, token: String) =
        FirebaseFirestore.getInstance().collection("usuarios").document(uid)
            .update("fcmToken", token)
}
