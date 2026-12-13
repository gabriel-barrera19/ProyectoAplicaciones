package com.example.proyectoaplicaciones.data.remote

import com.google.gson.annotations.SerializedName

// Datos que Android enviará al backend.
data class ConfirmarAsistenciaRequest(
    val eventoId: String,
    val usuarioCorreo: String
)

// Respuesta que recibiremos al confirmar.
data class AsistenciaMongoDto(
    @SerializedName("id")
    val id: String? = null,

    val eventoId: String? = null,
    val usuarioCorreo: String? = null,
    val fechaConfirmacion: String? = null,
    val estado: String? = null
)

// Respuesta del endpoint de verificación.
data class VerificarAsistenciaDto(
    val confirmada: Boolean = false
)