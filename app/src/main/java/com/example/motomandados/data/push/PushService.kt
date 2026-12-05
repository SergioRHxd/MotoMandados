package com.example.motomandados.data.push

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.motomandados.MotoMandadosApp
import com.example.motomandados.R
import com.example.motomandados.ui.activity.MainActivity
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

// Con la app cerrada o en segundo plano el sistema muestra el aviso solo;
// con la app abierta llega aquí y se muestra a mano
class PushService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        val uid = (application as MotoMandadosApp).sesiones.uid ?: return
        Notificaciones.guardarToken(uid, token)
    }

    override fun onMessageReceived(mensaje: RemoteMessage) {
        val aviso = mensaje.notification ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val abrir = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notificacion = NotificationCompat.Builder(this, Notificaciones.CANAL)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setColor(ContextCompat.getColor(this, R.color.rojo))
            .setContentTitle(aviso.title)
            .setContentText(aviso.body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(abrir)
            .build()
        getSystemService(android.app.NotificationManager::class.java)
            .notify(System.currentTimeMillis().toInt(), notificacion)
    }
}
