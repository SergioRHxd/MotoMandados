package com.example.motomandados

import android.app.Application
import com.example.motomandados.data.auth.SesionRepository
import com.example.motomandados.data.local.AppDatabase
import com.example.motomandados.data.repository.PedidoRepository

// Punto único de creación de los repositorios
class MotoMandadosApp : Application() {
    val repository by lazy { PedidoRepository(AppDatabase.create(this).pedidoDao()) }
    val sesiones by lazy { SesionRepository() }
}
