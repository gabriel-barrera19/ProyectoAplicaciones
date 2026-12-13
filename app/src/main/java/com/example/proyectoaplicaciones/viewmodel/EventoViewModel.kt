package com.example.proyectoaplicaciones.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyectoaplicaciones.data.local.EventoEntity
import com.example.proyectoaplicaciones.data.local.ActivacionEntity
import com.example.proyectoaplicaciones.data.remote.EventoMongoDto
import com.example.proyectoaplicaciones.data.remote.AsistenciaMongoDto
import com.example.proyectoaplicaciones.data.remote.EventosMongoRepository
import com.example.proyectoaplicaciones.model.EventoErrores
import com.example.proyectoaplicaciones.model.EventoUiState
import com.example.proyectoaplicaciones.repository.EventoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * ViewModel del módulo de eventos.
 * Gestiona eventos locales de Room y eventos remotos de MongoDB,
 * además de formularios, asistencias y activaciones.
 */
class EventoViewModel(
    private val repository: EventoRepository
) : ViewModel() {

    // -------------------------------------------------
    // EVENTOS REMOTOS DE MONGODB
    // -------------------------------------------------

    private val eventosMongoRepository = EventosMongoRepository()

    // Lista de eventos obtenidos desde MongoDB.
    private val _eventosMongo =
        MutableStateFlow<List<EventoMongoDto>>(emptyList())

    val eventosMongo: StateFlow<List<EventoMongoDto>> =
        _eventosMongo.asStateFlow()

    // Estado de carga de la consulta remota.
    private val _cargandoMongo = MutableStateFlow(false)

    val cargandoMongo: StateFlow<Boolean> =
        _cargandoMongo.asStateFlow()

    // Mensaje de error de la consulta remota.
    private val _errorMongo = MutableStateFlow<String?>(null)

    val errorMongo: StateFlow<String?> =
        _errorMongo.asStateFlow()

    // Consulta los eventos almacenados en MongoDB Atlas.
    fun cargarEventosMongo() {
        viewModelScope.launch {
            _cargandoMongo.value = true
            _errorMongo.value = null

            try {
                _eventosMongo.value =
                    eventosMongoRepository.obtenerEventos()
            } catch (e: Exception) {
                android.util.Log.e(
                    "EVENTOS_MONGO",
                    "Error al consultar MongoDB",
                    e
                )

                _errorMongo.value =
                    "No se pudieron cargar los eventos: " +
                            (e.localizedMessage ?: "Error desconocido")
            } finally {
                _cargandoMongo.value = false
            }
        }
    }

    // Limpia el mensaje de error de MongoDB.
    fun limpiarErrorMongo() {
        _errorMongo.value = null
    }

    // -------------------------------------------------
    // ASISTENCIAS REMOTAS DE MONGODB
    // -------------------------------------------------

    // Asistencias confirmadas por el usuario.
    private val _asistenciasMongo =
        MutableStateFlow<List<AsistenciaMongoDto>>(emptyList())

    val asistenciasMongo: StateFlow<List<AsistenciaMongoDto>> =
        _asistenciasMongo.asStateFlow()

    // Identificadores de eventos MongoDB ya confirmados.
    private val _eventosConfirmadosMongo =
        MutableStateFlow<Set<String>>(emptySet())

    val eventosConfirmadosMongo: StateFlow<Set<String>> =
        _eventosConfirmadosMongo.asStateFlow()

    // Estado de carga de las asistencias.
    private val _cargandoAsistenciasMongo =
        MutableStateFlow(false)

    val cargandoAsistenciasMongo: StateFlow<Boolean> =
        _cargandoAsistenciasMongo.asStateFlow()

    // Consultar las asistencias de un usuario en MongoDB.
    fun cargarAsistenciasMongo(usuarioCorreo: String) {
        viewModelScope.launch {
            _cargandoAsistenciasMongo.value = true

            try {
                val resultado =
                    eventosMongoRepository.obtenerAsistenciasUsuario(
                        usuarioCorreo
                    )

                _asistenciasMongo.value = resultado

                _eventosConfirmadosMongo.value = resultado
                    .filter { it.estado == "CONFIRMADA" }
                    .mapNotNull { it.eventoId }
                    .toSet()

            } catch (e: Exception) {
                android.util.Log.e(
                    "ASISTENCIAS_MONGO",
                    "Error al consultar asistencias",
                    e
                )

                _mensaje.value =
                    "No se pudieron consultar las asistencias."
            } finally {
                _cargandoAsistenciasMongo.value = false
            }
        }
    }

    // Confirmar asistencia a un evento de MongoDB.
    fun confirmarAsistenciaMongo(
        eventoId: String,
        usuarioCorreo: String
    ) {
        if (eventoId.isBlank() || usuarioCorreo.isBlank()) {
            _mensaje.value =
                "Faltan datos para confirmar la asistencia."
            return
        }

        viewModelScope.launch {
            try {
                if (eventoId in _eventosConfirmadosMongo.value) {
                    _mensaje.value =
                        "Ya confirmaste tu asistencia a este evento."
                    return@launch
                }

                eventosMongoRepository.confirmarAsistencia(
                    eventoId = eventoId,
                    usuarioCorreo = usuarioCorreo
                )

                _mensaje.value =
                    "Asistencia confirmada correctamente."

                // Actualizar las confirmaciones después de registrar.
                cargarAsistenciasMongo(usuarioCorreo)

            } catch (e: Exception) {
                android.util.Log.e(
                    "ASISTENCIAS_MONGO",
                    "Error al confirmar asistencia",
                    e
                )

                _mensaje.value =
                    "No se pudo confirmar la asistencia: " +
                            (e.localizedMessage ?: "Error desconocido")
            }
        }
    }

    // Cancelar asistencia a un evento de MongoDB.
    // El registro se elimina en Atlas y luego se actualiza el estado local.
    fun cancelarAsistenciaMongo(
        eventoId: String,
        usuarioCorreo: String
    ) {
        if (eventoId.isBlank() || usuarioCorreo.isBlank()) {
            _mensaje.value =
                "Faltan datos para cancelar la asistencia."
            return
        }

        viewModelScope.launch {
            try {
                val eliminada = eventosMongoRepository.cancelarAsistencia(
                    eventoId = eventoId,
                    usuarioCorreo = usuarioCorreo
                )

                if (eliminada) {
                    _mensaje.value =
                        "Asistencia cancelada correctamente."
                    cargarAsistenciasMongo(usuarioCorreo)
                } else {
                    _mensaje.value =
                        "No se encontró una asistencia para cancelar."
                    cargarAsistenciasMongo(usuarioCorreo)
                }
            } catch (e: Exception) {
                android.util.Log.e(
                    "ASISTENCIAS_MONGO",
                    "Error al cancelar asistencia",
                    e
                )

                _mensaje.value =
                    "No se pudo cancelar la asistencia: " +
                            (e.localizedMessage ?: "Error desconocido")
            }
        }
    }

    // -------------------------------------------------
    // EVENTOS LOCALES DE ROOM
    // -------------------------------------------------

    // Estado privado del formulario.
    private val _estado = MutableStateFlow(EventoUiState())

    // Estado público observado por la interfaz.
    val estado: StateFlow<EventoUiState> =
        _estado.asStateFlow()

    // Lista observable de eventos almacenados en Room.
    val eventos: StateFlow<List<EventoEntity>> =
        repository.obtenerTodos().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Mensajes para informar el resultado de las operaciones.
    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    // ID del evento que se está editando.
    private var idEventoEditando: Int? = null

    // Actualiza el nombre y limpia su error.
    fun onNombreChange(valor: String) {
        _estado.update {
            it.copy(
                nombre = valor,
                errores = it.errores.copy(nombre = null)
            )
        }
    }

    fun onTipoChange(valor: String) {
        _estado.update {
            it.copy(
                tipo = valor,
                errores = it.errores.copy(tipo = null)
            )
        }
    }

    fun onDescripcionChange(valor: String) {
        _estado.update {
            it.copy(descripcion = valor)
        }
    }

    fun onFechaInicioChange(valor: String) {
        _estado.update {
            it.copy(
                fechaInicio = valor,
                errores = it.errores.copy(
                    fechaInicio = null,
                    fechas = null
                )
            )
        }
    }

    fun onFechaTerminoChange(valor: String) {
        _estado.update {
            it.copy(
                fechaTermino = valor,
                errores = it.errores.copy(
                    fechaTermino = null,
                    fechas = null
                )
            )
        }
    }

    fun onHorarioChange(valor: String) {
        _estado.update {
            it.copy(horario = valor)
        }
    }

    fun onUbicacionChange(valor: String) {
        _estado.update {
            it.copy(
                ubicacion = valor,
                errores = it.errores.copy(ubicacion = null)
            )
        }
    }

    fun onComunaChange(valor: String) {
        _estado.update {
            it.copy(
                comuna = valor,
                errores = it.errores.copy(comuna = null)
            )
        }
    }

    fun onRegionChange(valor: String) {
        _estado.update {
            it.copy(
                region = valor,
                errores = it.errores.copy(region = null)
            )
        }
    }

    fun onOrganizacionChange(valor: Int?) {
        _estado.update {
            it.copy(organizacionId = valor)
        }
    }

    fun onPublicoObjetivoChange(valor: String) {
        _estado.update {
            it.copy(publicoObjetivo = valor)
        }
    }

    fun onPublicoEsperadoChange(valor: String) {
        _estado.update {
            it.copy(publicoEsperado = valor)
        }
    }

    fun onCantidadAsistentesChange(valor: String) {
        _estado.update {
            it.copy(
                cantidadEstimadaAsistentes =
                    valor.filter(Char::isDigit)
            )
        }
    }

    fun onCondicionesChange(valor: String) {
        _estado.update {
            it.copy(condicionesParticipacion = valor)
        }
    }

    fun onRequisitosChange(valor: String) {
        _estado.update {
            it.copy(requisitos = valor)
        }
    }

    fun onCostosChange(valor: String) {
        _estado.update {
            it.copy(costosReferenciales = valor)
        }
    }

    fun onEspaciosChange(valor: String) {
        _estado.update {
            it.copy(espaciosDisponibles = valor)
        }
    }

    fun onObservacionesChange(valor: String) {
        _estado.update {
            it.copy(observaciones = valor)
        }
    }

    // Prepara el formulario para registrar un evento nuevo.
    fun prepararNuevoEvento() {
        idEventoEditando = null
        _estado.value = EventoUiState()
    }

    // Carga un evento existente para editarlo.
    fun iniciarEdicion(evento: EventoEntity) {
        idEventoEditando = evento.id

        _estado.value = EventoUiState(
            nombre = evento.nombre,
            tipo = evento.tipo,
            descripcion = evento.descripcion,
            fechaInicio = evento.fechaInicio,
            fechaTermino = evento.fechaTermino,
            horario = evento.horario,
            ubicacion = evento.ubicacion,
            comuna = evento.comuna,
            region = evento.region,
            organizacionId = evento.organizacionId,
            publicoObjetivo = evento.publicoObjetivo,
            publicoEsperado = evento.publicoEsperado,
            cantidadEstimadaAsistentes =
                evento.cantidadEstimadaAsistentes?.toString() ?: "",
            condicionesParticipacion = evento.condicionesParticipacion,
            requisitos = evento.requisitos,
            costosReferenciales = evento.costosReferenciales,
            espaciosDisponibles = evento.espaciosDisponibles,
            observaciones = evento.observaciones,
            esEdicion = true
        )
    }

    // Valida los campos obligatorios.
    fun validarFormulario(): Boolean {
        val actual = _estado.value

        val errores = EventoErrores(
            nombre = if (actual.nombre.isBlank()) {
                "El nombre del evento es obligatorio."
            } else null,

            tipo = if (actual.tipo.isBlank()) {
                "Selecciona un tipo de evento."
            } else null,

            fechaInicio = if (actual.fechaInicio.isBlank()) {
                "La fecha de inicio es obligatoria."
            } else null,

            fechaTermino = if (actual.fechaTermino.isBlank()) {
                "La fecha de término es obligatoria."
            } else null,

            ubicacion = if (actual.ubicacion.isBlank()) {
                "La ubicación es obligatoria."
            } else null,

            comuna = if (actual.comuna.isBlank()) {
                "La comuna es obligatoria."
            } else null,

            region = if (actual.region.isBlank()) {
                "La región es obligatoria."
            } else null,

            fechas = if (
                actual.fechaInicio.isNotBlank() &&
                actual.fechaTermino.isNotBlank() &&
                actual.fechaTermino < actual.fechaInicio
            ) {
                "La fecha de término no puede ser anterior a la fecha de inicio."
            } else null
        )

        _estado.update {
            it.copy(errores = errores)
        }

        return listOf(
            errores.nombre,
            errores.tipo,
            errores.fechaInicio,
            errores.fechaTermino,
            errores.ubicacion,
            errores.comuna,
            errores.region,
            errores.fechas
        ).all { it == null }
    }

    // Construye la entidad a partir del formulario y la guarda.
    fun guardarEvento() {
        if (!validarFormulario()) return

        val actual = _estado.value
        val idActual = idEventoEditando

        val evento = EventoEntity(
            id = idActual ?: 0,
            nombre = actual.nombre.trim(),
            tipo = actual.tipo.trim(),
            descripcion = actual.descripcion.trim(),
            fechaInicio = actual.fechaInicio.trim(),
            fechaTermino = actual.fechaTermino.trim(),
            horario = actual.horario.trim(),
            ubicacion = actual.ubicacion.trim(),
            comuna = actual.comuna.trim(),
            region = actual.region.trim(),
            organizacionId = actual.organizacionId,
            publicoObjetivo = actual.publicoObjetivo.trim(),
            publicoEsperado = actual.publicoEsperado.trim(),
            cantidadEstimadaAsistentes =
                actual.cantidadEstimadaAsistentes.toIntOrNull(),
            condicionesParticipacion =
                actual.condicionesParticipacion.trim(),
            requisitos = actual.requisitos.trim(),
            costosReferenciales = actual.costosReferenciales.trim(),
            espaciosDisponibles = actual.espaciosDisponibles.trim(),
            observaciones = actual.observaciones.trim()
        )

        viewModelScope.launch {
            try {
                if (idActual == null) {
                    repository.insertar(evento)
                    _mensaje.value =
                        "Evento registrado correctamente."
                } else {
                    repository.actualizar(evento)
                    _mensaje.value =
                        "Evento actualizado correctamente."
                }

                prepararNuevoEvento()

            } catch (e: Exception) {
                _mensaje.value =
                    "Error al guardar el evento: " +
                            (e.localizedMessage ?: "error desconocido")
            }
        }
    }

    // Conserva el método anterior para EventoScreen.
    fun registrarEvento(evento: EventoEntity) {
        viewModelScope.launch {
            try {
                repository.insertar(evento)
                _mensaje.value =
                    "Evento registrado correctamente."
            } catch (e: Exception) {
                _mensaje.value =
                    "Error al registrar el evento."
            }
        }
    }

    // Conserva el método anterior para actualizar eventos.
    fun actualizarEvento(evento: EventoEntity) {
        viewModelScope.launch {
            try {
                repository.actualizar(evento)
                _mensaje.value =
                    "Evento actualizado correctamente."
            } catch (e: Exception) {
                _mensaje.value =
                    "Error al actualizar el evento."
            }
        }
    }

    // Elimina un evento.
    fun eliminarEvento(evento: EventoEntity) {
        viewModelScope.launch {
            try {
                repository.eliminar(evento)
                _mensaje.value =
                    "Evento eliminado correctamente."
            } catch (e: Exception) {
                _mensaje.value =
                    "Error al eliminar el evento."
            }
        }
    }

    // Consulta un evento por su identificador.
    suspend fun obtenerEvento(id: Int): EventoEntity? {
        return try {
            repository.obtenerPorId(id)
        } catch (e: Exception) {
            null
        }
    }

    // Consulta eventos asociados a una organización.
    fun obtenerEventosPorOrganizacion(organizacionId: Int) =
        repository.obtenerPorOrganizacion(organizacionId)

    // -------------------------------------------------
    // FUNCIONES DE ASISTENCIA DEL PERFIL DE ACTIVACIONES
    // ROOM - NO SE MODIFICAN
    // -------------------------------------------------

    // Confirma la asistencia de un usuario a un evento local.
    fun confirmarAsistencia(eventoId: Int, usuarioCorreo: String) {
        viewModelScope.launch {
            try {
                val yaConfirmo = repository.yaConfirmoAsistencia(
                    eventoId,
                    usuarioCorreo
                )

                if (yaConfirmo) {
                    _mensaje.value =
                        "Ya confirmaste tu asistencia a este evento."
                } else {
                    repository.confirmarAsistencia(
                        eventoId,
                        usuarioCorreo
                    )

                    _mensaje.value =
                        "Asistencia confirmada correctamente."
                }
            } catch (e: Exception) {
                _mensaje.value =
                    "Error al confirmar la asistencia."
            }
        }
    }

    // Obtiene eventos locales confirmados por un usuario.
    fun obtenerEventosConfirmados(
        usuarioCorreo: String
    ): Flow<List<EventoEntity>> {

        return combine(
            repository.obtenerTodos(),
            repository.obtenerAsistenciasPorUsuario(usuarioCorreo)
        ) { listaEventos, listaAsistencias ->

            val idsConfirmados = listaAsistencias
                .map { it.eventoId }
                .toSet()

            listaEventos.filter { evento ->
                evento.id in idsConfirmados
            }
        }
    }

    // -------------------------------------------------
    // FUNCIONES DE ACTIVACIÓN
    // PERFIL GESTIÓN DE ACTIVACIONES
    // -------------------------------------------------

    // Guarda la información de activación de un evento.
    fun guardarActivacion(
        eventoId: Int,
        responsable: String,
        resultado: String,
        observacionesResultado: String,
        proximasAcciones: String
    ) {
        viewModelScope.launch {
            try {
                if (responsable.isBlank()) {
                    _mensaje.value =
                        "Debes asignar un responsable."
                    return@launch
                }

                val activacion = ActivacionEntity(
                    eventoId = eventoId,
                    responsable = responsable.trim(),
                    resultado = resultado.trim(),
                    observacionesResultado =
                        observacionesResultado.trim(),
                    proximasAcciones = proximasAcciones.trim()
                )

                repository.guardarActivacion(activacion)

                _mensaje.value =
                    "Información de activación guardada correctamente."

            } catch (e: Exception) {
                _mensaje.value =
                    "Error al guardar la activación: " +
                            (e.localizedMessage ?: "error desconocido")
            }
        }
    }

    // Consulta la información de activación de un evento.
    fun obtenerActivacionPorEvento(
        eventoId: Int
    ): Flow<ActivacionEntity?> {
        return repository.obtenerActivacionPorEvento(eventoId)
    }

    // Limpia el mensaje mostrado en pantalla.
    fun limpiarMensaje() {
        _mensaje.value = null
    }
}
