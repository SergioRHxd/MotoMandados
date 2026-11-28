package com.example.motomandados.data.repository

import com.example.motomandados.data.local.PedidoDao
import com.example.motomandados.data.model.EstadoPedido
import com.example.motomandados.data.model.Pedido
import kotlinx.coroutines.flow.Flow

class PedidoRepository(private val dao: PedidoDao) {
    val pedidos: Flow<List<Pedido>> = dao.observarTodos()

    suspend fun agregar(pedido: Pedido) = dao.insertar(pedido)

    suspend fun asignar(id: Int, repartidor: String) =
        dao.asignar(id, repartidor, EstadoPedido.ASIGNADO)

    suspend fun avanzar(pedido: Pedido) {
        val siguiente = pedido.estado.siguiente() ?: return
        dao.cambiarEstado(pedido.id, pedido.estado, siguiente)
    }
}
