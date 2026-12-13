package com.example.proyectoaplicaciones.data.remote

import com.google.gson.annotations.SerializedName

data class EventoMongoDto(

    @SerializedName("id")
    val id: String? = null,

    val nombre: String? = null,
    val tipo: String? = null,
    val descripcion: String? = null,

    val fechaInicio: String? = null,
    val fechaTermino: String? = null,
    val horario: String? = null,

    val ubicacion: String? = null,
    val comuna: String? = null,
    val region: String? = null,

    val organizacionId: Int? = null,

    val publicoObjetivo: String? = null,
    val publicoEsperado: String? = null,
    val cantidadEstimadaAsistentes: Int? = null,

    val condicionesParticipacion: String? = null,
    val requisitos: String? = null,

    val costosReferenciales: String? = null,
    val espaciosDisponibles: String? = null,

    val observaciones: String? = null
)