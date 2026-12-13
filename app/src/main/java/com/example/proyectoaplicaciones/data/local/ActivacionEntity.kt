package com.example.proyectoaplicaciones.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "activaciones",
    foreignKeys = [
        ForeignKey(
            entity = EventoEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventoId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["eventoId"], unique = true)
    ]
)
data class ActivacionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val eventoId: Int,

    val responsable: String = "",

    val resultado: String = "",

    val observacionesResultado: String = "",

    val proximasAcciones: String = ""
)