package com.example.motomandados.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.motomandados.data.model.EstadoPedido
import com.example.motomandados.data.model.Pedido
import kotlinx.coroutines.flow.Flow

@Dao
interface PedidoDao {
    @Query("SELECT * FROM pedidos ORDER BY id DESC")
    fun observarTodos(): Flow<List<Pedido>>

    @Insert
    suspend fun insertar(pedido: Pedido)

    @Query("UPDATE pedidos SET repartidor = :repartidor, estado = :estado WHERE id = :id")
    suspend fun asignar(id: Int, repartidor: String, estado: EstadoPedido)

    // Solo cambia si el pedido sigue en el estado esperado (evita saltos por doble toque)
    @Query("UPDATE pedidos SET estado = :nuevo WHERE id = :id AND estado = :actual")
    suspend fun cambiarEstado(id: Int, actual: EstadoPedido, nuevo: EstadoPedido)
}
