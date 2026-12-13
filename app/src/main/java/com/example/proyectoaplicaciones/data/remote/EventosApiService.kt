package com.example.proyectoaplicaciones.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface EventosApiService {

    // Obtener todos los eventos de MongoDB.
    @GET("api/eventos")
    suspend fun obtenerEventos(): List<EventoMongoDto>

    // Confirmar asistencia a un evento.
    @POST("api/asistencias")
    suspend fun confirmarAsistencia(
        @Body solicitud: ConfirmarAsistenciaRequest
    ): AsistenciaMongoDto

    // Obtener las asistencias de un usuario.
    @GET("api/asistencias/usuario/{correo}")
    suspend fun obtenerAsistenciasUsuario(
        @Path("correo") correo: String
    ): List<AsistenciaMongoDto>

    // Verificar si un usuario confirmó un evento.
    @GET("api/asistencias/evento/{eventoId}/usuario/{correo}")
    suspend fun verificarAsistencia(
        @Path("eventoId") eventoId: String,
        @Path("correo") correo: String
    ): VerificarAsistenciaDto

    // Cancelar asistencia a un evento.
    @DELETE("api/asistencias/evento/{eventoId}/usuario/{correo}")
    suspend fun cancelarAsistencia(
        @Path("eventoId") eventoId: String,
        @Path("correo") correo: String
    ): Response<Unit>
}