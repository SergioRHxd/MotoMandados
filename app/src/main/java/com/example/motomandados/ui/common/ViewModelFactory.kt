package com.example.motomandados.ui.common

import com.example.motomandados.ui.admin.CuentaViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.motomandados.MotoMandadosApp
import com.example.motomandados.ui.admin.AdminViewModel
import com.example.motomandados.ui.admin.ClientesViewModel
import com.example.motomandados.ui.admin.HistorialViewModel
import com.example.motomandados.ui.admin.NuevoPedidoViewModel
import com.example.motomandados.ui.admin.EstadisticasViewModel
import com.example.motomandados.ui.admin.RepartidoresViewModel
import com.example.motomandados.ui.auth.LoginViewModel
import com.example.motomandados.ui.repartidor.RepartidorViewModel

private fun CreationExtras.app(): MotoMandadosApp =
    this[APPLICATION_KEY] as MotoMandadosApp

val AppViewModelFactory = viewModelFactory {
    initializer { LoginViewModel(app().sesiones) }
    initializer { AdminViewModel(app().repository, app().avisos, app().avisoFallido) }
    initializer { HistorialViewModel(app().repository) }
    initializer { ClientesViewModel(app().clientes) }
    initializer {
        NuevoPedidoViewModel(
            app().repository, app().clientes, app().avisos, app().alcance, app().avisoFallido
        )
    }
    initializer {
        RepartidoresViewModel(
            app().usuarios, app().repository, app().avisos, app().sesiones.uid.orEmpty()
        )
    }
    initializer { CuentaViewModel(app().usuarios, app().sesiones) }
    initializer { EstadisticasViewModel(app().repository) }
    initializer { RepartidorViewModel(app().repository, app().sesiones.uid.orEmpty()) }
}
