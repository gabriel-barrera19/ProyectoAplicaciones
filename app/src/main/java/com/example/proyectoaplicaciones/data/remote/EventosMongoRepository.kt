package com.example.proyectoaplicaciones.data.remote

class EventosMongoRepository {

    private val api = RetrofitClient.eventosApi

    // Obtener todos los eventos de MongoDB.
    suspend fun obtenerEventos(): List<EventoMongoDto> {
        return api.obtenerEventos()
    }

    // Confirmar asistencia a un evento.
    suspend fun confirmarAsistencia(
        eventoId: String,
        usuarioCorreo: String
    ): AsistenciaMongoDto {

        val solicitud = ConfirmarAsistenciaRequest(
            eventoId = eventoId,
            usuarioCorreo = usuarioCorreo
        )

        return api.confirmarAsistencia(solicitud)
    }

    // Obtener todos los eventos confirmados por un usuario.
    suspend fun obtenerAsistenciasUsuario(
        usuarioCorreo: String
    ): List<AsistenciaMongoDto> {

        return api.obtenerAsistenciasUsuario(usuarioCorreo)
    }

    // Verificar si el usuario ya confirmó un evento.
    suspend fun verificarAsistencia(
        eventoId: String,
        usuarioCorreo: String
    ): Boolean {

        val respuesta = api.verificarAsistencia(
            eventoId = eventoId,
            correo = usuarioCorreo
        )

        return respuesta.confirmada
    }

    // Cancelar asistencia y eliminar el registro de MongoDB.
    suspend fun cancelarAsistencia(
        eventoId: String,
        usuarioCorreo: String
    ): Boolean {

        val respuesta = api.cancelarAsistencia(
            eventoId = eventoId,
            correo = usuarioCorreo
        )

        return when {
            respuesta.isSuccessful -> true

            respuesta.code() == 404 -> false

            else -> throw Exception(
                "Error al cancelar la asistencia. Código: ${respuesta.code()}"
            )
        }
    }
}