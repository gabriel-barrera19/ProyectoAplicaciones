package com.example.proyectoaplicaciones.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AsistenciaDao {

    // Registrar una confirmación.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun confirmar(asistencia: AsistenciaEntity): Long

    // Consultar las asistencias de un usuario.
    @Query(
        "SELECT * FROM asistencias " +
                "WHERE usuarioCorreo = :correo"
    )
    fun obtenerPorUsuario(
        correo: String
    ): Flow<List<AsistenciaEntity>>

    // Comprobar si ya confirmó un evento.
    @Query(
        "SELECT EXISTS(" +
                "SELECT 1 FROM asistencias " +
                "WHERE eventoId = :eventoId " +
                "AND usuarioCorreo = :correo)"
    )
    suspend fun yaConfirmo(
        eventoId: Int,
        correo: String
    ): Boolean
}