package com.example.proyectoaplicaciones.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "asistencias",
    foreignKeys = [
        ForeignKey(
            entity = EventoEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(
            value = ["eventoId", "usuarioCorreo"],
            unique = true
        )
    ]
)
data class AsistenciaEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val eventoId: Int,

    val usuarioCorreo: String
)