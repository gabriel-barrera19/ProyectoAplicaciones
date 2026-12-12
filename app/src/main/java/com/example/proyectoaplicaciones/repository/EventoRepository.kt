package com.example.proyectoaplicaciones.repository

import com.example.proyectoaplicaciones.data.local.EventoDao
import com.example.proyectoaplicaciones.data.local.EventoEntity
import com.example.proyectoaplicaciones.data.local.AsistenciaDao
import com.example.proyectoaplicaciones.data.local.AsistenciaEntity
import com.example.proyectoaplicaciones.data.local.ActivacionDao
import com.example.proyectoaplicaciones.data.local.ActivacionEntity
import kotlinx.coroutines.flow.Flow

/**
 * Repositorio de eventos, asistencias y activaciones.
 *
 * Actúa como intermediario entre el ViewModel
 * y los DAO de Room.
 */
class EventoRepository(
    private val eventoDao: EventoDao,
    private val asistenciaDao: AsistenciaDao,
    private val activacionDao: ActivacionDao
) {

    // -----------------------------------------
    // OPERACIONES DE EVENTOS
    // -----------------------------------------

    fun obtenerTodos(): Flow<List<EventoEntity>> {
        return eventoDao.obtenerTodos()
    }

    suspend fun obtenerPorId(id: Int): EventoEntity? {
        return eventoDao.obtenerPorId(id)
    }

    fun obtenerPorOrganizacion(
        organizacionId: Int
    ): Flow<List<EventoEntity>> {
        return eventoDao.obtenerPorOrganizacion(organizacionId)
    }

    suspend fun insertar(evento: EventoEntity): Long {
        return eventoDao.insertar(evento)
    }

    suspend fun actualizar(evento: EventoEntity) {
        eventoDao.actualizar(evento)
    }

    suspend fun eliminar(evento: EventoEntity) {
        eventoDao.eliminar(evento)
    }

    // -----------------------------------------
    // OPERACIONES DE ASISTENCIAS
    // -----------------------------------------

    suspend fun confirmarAsistencia(
        eventoId: Int,
        usuarioCorreo: String
    ): Long {
        val asistencia = AsistenciaEntity(
            eventoId = eventoId,
            usuarioCorreo = usuarioCorreo
        )

        return asistenciaDao.confirmar(asistencia)
    }

    fun obtenerAsistenciasPorUsuario(
        usuarioCorreo: String
    ): Flow<List<AsistenciaEntity>> {
        return asistenciaDao.obtenerPorUsuario(usuarioCorreo)
    }

    suspend fun yaConfirmoAsistencia(
        eventoId: Int,
        usuarioCorreo: String
    ): Boolean {
        return asistenciaDao.yaConfirmo(eventoId, usuarioCorreo)
    }

    // -----------------------------------------
    // OPERACIONES DE ACTIVACIONES
    // -----------------------------------------

    suspend fun guardarActivacion(
        activacion: ActivacionEntity
    ): Long {
        return activacionDao.guardar(activacion)
    }

    suspend fun actualizarActivacion(
        activacion: ActivacionEntity
    ) {
        activacionDao.actualizar(activacion)
    }

    fun obtenerActivacionPorEvento(
        eventoId: Int
    ): Flow<ActivacionEntity?> {
        return activacionDao.obtenerPorEvento(eventoId)
    }

    fun obtenerTodasLasActivaciones(): Flow<List<ActivacionEntity>> {
        return activacionDao.obtenerTodas()
    }
}