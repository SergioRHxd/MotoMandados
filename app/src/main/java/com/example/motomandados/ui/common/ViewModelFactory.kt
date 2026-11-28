package com.example.motomandados.ui.common

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.motomandados.MotoMandadosApp
import com.example.motomandados.data.repository.PedidoRepository
import com.example.motomandados.ui.admin.AdminViewModel
import com.example.motomandados.ui.admin.NuevoPedidoViewModel
import com.example.motomandados.ui.repartidor.RepartidorViewModel
import androidx.lifecycle.viewmodel.CreationExtras

private fun CreationExtras.repository(): PedidoRepository =
    (this[APPLICATION_KEY] as MotoMandadosApp).repository

val AppViewModelFactory = viewModelFactory {
    initializer { AdminViewModel(repository()) }
    initializer { NuevoPedidoViewModel(repository()) }
    initializer { RepartidorViewModel(repository()) }
}
