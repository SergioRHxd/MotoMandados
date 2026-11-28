package com.example.motomandados.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.motomandados.data.model.Pedido

@Database(entities = [Pedido::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pedidoDao(): PedidoDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "motomandados.db")
                .addCallback(DatosDePrueba)
                .build()
    }

    // Pedidos de ejemplo, solo al crear la base. Quitar antes de entregar al cliente.
    private object DatosDePrueba : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            val sql = "INSERT INTO pedidos " +
                "(tipo, cliente, direccion, telefono, detalle, estado, repartidor) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)"
            listOf(
                arrayOf<Any?>("COMIDA", "Familia Ruiz", "Priv. del Sol 8", "3344550021",
                    "Orden de tacos, 3 refrescos", "ENTREGADO", "Beto"),
                arrayOf<Any?>("PAGO_SERVICIO", "Don Beto", "Av. Reforma 12", "3322213632",
                    "Pago CFE, recibo en la mesa", "EN_CAMINO", "Chuy"),
                arrayOf<Any?>("ABARROTES", "Ma. Elena", "Calle Hidalgo 45", "3311229087",
                    "2 kg tortilla, leche, huevo", "SIN_ASIGNAR", null)
            ).forEach { db.execSQL(sql, it) }
        }
    }
}
