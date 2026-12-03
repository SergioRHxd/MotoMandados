package com.example.motomandados.data.push

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

// Pide al Worker de Cloudflare que envíe la notificación al repartidor
class Avisos(private val auth: FirebaseAuth = FirebaseAuth.getInstance()) {

    suspend fun pedidoAsignado(pedidoId: String) {
        if (URL_AVISOS.isBlank()) return
        val token = auth.currentUser?.getIdToken(false)?.await()?.token ?: return
        withContext(Dispatchers.IO) {
            val conexion = URL(URL_AVISOS).openConnection() as HttpURLConnection
            try {
                conexion.requestMethod = "POST"
                conexion.connectTimeout = 10_000
                conexion.readTimeout = 10_000
                conexion.doOutput = true
                conexion.setRequestProperty("Authorization", "Bearer $token")
                conexion.setRequestProperty("Content-Type", "application/json")
                conexion.outputStream.use { it.write("""{"pedidoId":"$pedidoId"}""".toByteArray()) }
                val codigo = conexion.responseCode
                val flujo = if (codigo < 400) conexion.inputStream else conexion.errorStream
                val cuerpo = flujo?.bufferedReader()?.use { it.readText() }
                Log.d("Avisos", "Worker respondió $codigo $cuerpo")
            } finally {
                conexion.disconnect()
            }
        }
    }

    companion object {
        // Dirección del Worker, p. ej. "https://avisos.tu-usuario.workers.dev"
        const val URL_AVISOS = "https://white-heart-b0f0.sergio-rodriguez8447.workers.dev/"
    }
}