package com.example.proyectoaplicaciones.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivacionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(activacion: ActivacionEntity): Long

    @Update
    suspend fun actualizar(activacion: ActivacionEntity)

    @Query(
        "SELECT * FROM activaciones WHERE eventoId = :eventoId LIMIT 1"
    )
    fun obtenerPorEvento(eventoId: Int): Flow<ActivacionEntity?>

    @Query("SELECT * FROM activaciones")
    fun obtenerTodas(): Flow<List<ActivacionEntity>>
}