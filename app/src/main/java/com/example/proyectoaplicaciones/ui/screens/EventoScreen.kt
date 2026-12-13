package com.example.proyectoaplicaciones.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.proyectoaplicaciones.data.local.EventoEntity
import com.example.proyectoaplicaciones.data.local.OrganizacionEntity
import com.example.proyectoaplicaciones.model.UsuarioLocal
import com.example.proyectoaplicaciones.viewmodel.EventoViewModel
import com.example.proyectoaplicaciones.viewmodel.OrganizacionViewModel
import kotlinx.coroutines.flow.collect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventoScreen(
    eventoViewModel: EventoViewModel,
    organizacionViewModel: OrganizacionViewModel,
    usuario: UsuarioLocal,
    alVolver: () -> Unit,
    alVerOportunidades: () -> Unit,
    alVerOrganizaciones: () -> Unit,
    alVerContactos: () -> Unit,
    alCerrarSesion: () -> Unit
) {
    val eventos by eventoViewModel.eventos.collectAsState()
    val organizaciones by organizacionViewModel.organizaciones.collectAsState()
    val estadoFormulario by eventoViewModel.estado.collectAsState()

    // Eventos obtenidos desde MongoDB Atlas.
    val eventosMongo by eventoViewModel.eventosMongo.collectAsState()
    val cargandoMongo by eventoViewModel.cargandoMongo.collectAsState()
    val errorMongo by eventoViewModel.errorMongo.collectAsState()

    // Asistencias remotas guardadas en MongoDB para el usuario actual.
    val eventosConfirmadosMongo by eventoViewModel.eventosConfirmadosMongo.collectAsState()
    val cargandoAsistenciasMongo by eventoViewModel.cargandoAsistenciasMongo.collectAsState()
    var mostrarConfirmadosMongo by remember { mutableStateOf(false) }
    var eventoMongoParaCancelar by remember { mutableStateOf<Pair<String, String>?>(null) }

    // Permiso de Android 17 para acceder a la red local.
    val context = LocalContext.current

    val permisoRedLocalLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            eventoViewModel.cargarEventosMongo()
            if (usuario.rol.equals("GESTION_ACTIVACIONES", ignoreCase = true)) {
                eventoViewModel.cargarAsistenciasMongo(usuario.correo)
            }
        } else {
            android.widget.Toast.makeText(
                context,
                "Debes permitir el acceso a la red local para consultar MongoDB.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    val esEjecutivo =
        usuario.rol.equals("EJECUTIVO_COMERCIAL", ignoreCase = true)

    val esSupervisor =
        usuario.rol.equals("SUPERVISOR_COMERCIAL", ignoreCase = true)

    val esGestionActivaciones =
        usuario.rol.equals("GESTION_ACTIVACIONES", ignoreCase = true)

    // Eventos confirmados por el usuario de activaciones.
    val eventosConfirmadosFlow = remember(usuario.correo) {
        eventoViewModel.obtenerEventosConfirmados(usuario.correo)
    }

    val eventosConfirmados by eventosConfirmadosFlow.collectAsState(
        initial = emptyList()
    )

    val idsConfirmados = eventosConfirmados.map { it.id }.toSet()

    // Se excluyen de disponibles los eventos ya confirmados.
    val eventosDisponibles = if (esGestionActivaciones) {
        eventos.filterNot { it.id in idsConfirmados }
    } else {
        eventos
    }

    var mostrarConfirmados by remember {
        mutableStateOf(false)
    }

    var mostrarFormulario by remember {
        mutableStateOf(false)
    }

    var eventoEditando by remember {
        mutableStateOf<EventoEntity?>(null)
    }

    var eventoSeleccionado by remember {
        mutableStateOf<EventoEntity?>(null)
    }

    var eventoEliminar by remember {
        mutableStateOf<EventoEntity?>(null)
    }

    var mensajeDialogo by remember {
        mutableStateOf<String?>(null)
    }

    val mostrandoDetalle =
        (esSupervisor || esGestionActivaciones) &&
                eventoSeleccionado != null

    val listaEventos = when {
        esGestionActivaciones && mostrarConfirmados ->
            eventosConfirmados

        esGestionActivaciones ->
            eventosDisponibles

        else ->
            eventos
    }

    LaunchedEffect(eventoViewModel) {
        eventoViewModel.mensaje.collect { mensaje ->
            if (mensaje != null) {
                mensajeDialogo = mensaje

                if (mensaje.contains("correctamente", ignoreCase = true)) {
                    mostrarFormulario = false
                    eventoEditando = null
                }

                eventoViewModel.limpiarMensaje()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when {
                            mostrandoDetalle ->
                                "Detalle del evento"

                            mostrarFormulario && eventoEditando != null ->
                                "Editar evento"

                            mostrarFormulario ->
                                "Nuevo evento"

                            esGestionActivaciones ->
                                "Gestión de activaciones"

                            esSupervisor ->
                                "Consultar eventos"

                            else ->
                                "Gestión de eventos"
                        }
                    )
                },
                navigationIcon = {
                    MenuAplicacion(
                        usuario = usuario,
                        alIrMenuPrincipal = alVolver,
                        alVerOportunidades = alVerOportunidades,
                        alVerOrganizaciones = alVerOrganizaciones,
                        alVerContactos = alVerContactos,
                        alAbrirLectorQR = null,
                        alCerrarSesion = alCerrarSesion,
                        mostrarOportunidades = true
                    )
                }
            )
        },
        floatingActionButton = {
            if (esEjecutivo && !mostrarFormulario) {
                FloatingActionButton(
                    onClick = {
                        eventoEditando = null
                        eventoViewModel.prepararNuevoEvento()
                        mostrarFormulario = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Nuevo evento"
                    )
                }
            }
        }
    ) { padding ->

        when {

            // FORMULARIO: exclusivo del Ejecutivo Comercial.
            mostrarFormulario && esEjecutivo -> {
                FormularioEvento(
                    estado = estadoFormulario,
                    viewModel = eventoViewModel,
                    organizaciones = organizaciones,
                    alCancelar = {
                        mostrarFormulario = false
                        eventoEditando = null
                    },
                    alGuardar = {
                        eventoViewModel.guardarEvento()
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                )
            }

            // DETALLE COMPLETO DEL EVENTO.
            mostrandoDetalle -> {
                val evento = eventoSeleccionado!!

                val organizacion = organizaciones.find {
                    it.id == evento.organizacionId
                }

                val yaConfirmado = evento.id in idsConfirmados

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {

                    OutlinedButton(
                        onClick = {
                            eventoSeleccionado = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Volver al listado")
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {

                            Text(
                                text = evento.nombre,
                                style = MaterialTheme.typography.headlineSmall
                            )

                            Text(
                                text = "Identificador: ${evento.id}",
                                style = MaterialTheme.typography.bodySmall
                            )

                            Text(
                                "Información general",
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text("Tipo: ${evento.tipo}")

                            Text(
                                "Descripción: ${
                                    evento.descripcion.ifBlank {
                                        "Sin descripción registrada"
                                    }
                                }"
                            )

                            Text(
                                "Organización responsable: ${
                                    organizacion?.nombre
                                        ?: "Sin organización asignada"
                                }"
                            )

                            HorizontalDivider()

                            Text(
                                "Fechas y horario",
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text("Fecha de inicio: ${evento.fechaInicio}")
                            Text("Fecha de término: ${evento.fechaTermino}")

                            Text(
                                "Horario: ${
                                    evento.horario.ifBlank {
                                        "No especificado"
                                    }
                                }"
                            )

                            HorizontalDivider()

                            Text(
                                "Ubicación",
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text("Dirección o recinto: ${evento.ubicacion}")
                            Text("Comuna: ${evento.comuna}")
                            Text("Región: ${evento.region}")

                            HorizontalDivider()

                            Text(
                                "Información del público",
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text(
                                "Público objetivo: ${
                                    evento.publicoObjetivo.ifBlank {
                                        "No especificado"
                                    }
                                }"
                            )

                            Text(
                                "Público esperado: ${
                                    evento.publicoEsperado.ifBlank {
                                        "No especificado"
                                    }
                                }"
                            )

                            Text(
                                "Cantidad estimada de asistentes: ${
                                    evento.cantidadEstimadaAsistentes?.toString()
                                        ?: "No especificada"
                                }"
                            )

                            HorizontalDivider()

                            Text(
                                "Condiciones de participación",
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text(
                                "Condiciones: ${
                                    evento.condicionesParticipacion.ifBlank {
                                        "No especificadas"
                                    }
                                }"
                            )

                            Text(
                                "Requisitos: ${
                                    evento.requisitos.ifBlank {
                                        "No especificados"
                                    }
                                }"
                            )

                            Text(
                                "Costos referenciales: ${
                                    evento.costosReferenciales.ifBlank {
                                        "No especificados"
                                    }
                                }"
                            )

                            Text(
                                "Espacios disponibles: ${
                                    evento.espaciosDisponibles.ifBlank {
                                        "No especificados"
                                    }
                                }"
                            )

                            HorizontalDivider()

                            Text(
                                "Observaciones",
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text(
                                evento.observaciones.ifBlank {
                                    "Sin observaciones registradas"
                                }
                            )
                        }
                    }

                    // CONFIRMACIÓN DE ASISTENCIA.
                    // Solo aparece para Gestión de Activaciones.
                    if (esGestionActivaciones) {

                        if (yaConfirmado) {
                            Text(
                                text = "Ya confirmaste tu asistencia a este evento.",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.titleMedium
                            )
                        } else {
                            Button(
                                onClick = {
                                    eventoViewModel.confirmarAsistencia(
                                        eventoId = evento.id,
                                        usuarioCorreo = usuario.correo
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Confirmar asistencia")
                            }
                        }
                    }

                    // FORMULARIO DE GESTIÓN DE ACTIVACIONES.
                    // Solo se habilita después de confirmar la asistencia.
                    if (esGestionActivaciones && yaConfirmado) {
                        FormularioActivacion(
                            evento = evento,
                            viewModel = eventoViewModel
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            eventoSeleccionado = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Volver al listado")
                    }
                }
            }

            // LISTADO DE EVENTOS.
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {

                    // -------------------------------------------------
                    // EVENTOS OBTENIDOS DESDE MONGODB ATLAS
                    // -------------------------------------------------
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Eventos desde MongoDB Atlas",
                                style = MaterialTheme.typography.titleMedium
                            )

                            Button(
                                onClick = {
                                    if (
                                        Build.VERSION.SDK_INT >= 37 &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.ACCESS_LOCAL_NETWORK
                                        ) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        permisoRedLocalLauncher.launch(
                                            Manifest.permission.ACCESS_LOCAL_NETWORK
                                        )
                                    } else {
                                        eventoViewModel.cargarEventosMongo()
                                        if (esGestionActivaciones) {
                                            eventoViewModel.cargarAsistenciasMongo(usuario.correo)
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !cargandoMongo
                            ) {
                                Text(
                                    if (cargandoMongo) "Cargando eventos..."
                                    else "Mostrar eventos de MongoDB"
                                )
                            }

                            if (cargandoMongo) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }

                            errorMongo?.let { error ->
                                Text(
                                    text = error,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            if (!cargandoMongo && errorMongo == null && eventosMongo.isEmpty()) {
                                Text("Presiona el botón para consultar los eventos.")
                            }

                            if (eventosMongo.isNotEmpty()) {
                                if (esGestionActivaciones) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (!mostrarConfirmadosMongo) {
                                            Button(
                                                onClick = { mostrarConfirmadosMongo = false },
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Todos los eventos") }
                                        } else {
                                            OutlinedButton(
                                                onClick = { mostrarConfirmadosMongo = false },
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Todos los eventos") }
                                        }

                                        if (mostrarConfirmadosMongo) {
                                            Button(
                                                onClick = { mostrarConfirmadosMongo = true },
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Mis confirmados (${eventosConfirmadosMongo.size})") }
                                        } else {
                                            OutlinedButton(
                                                onClick = { mostrarConfirmadosMongo = true },
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Mis confirmados (${eventosConfirmadosMongo.size})") }
                                        }
                                    }
                                    if (cargandoAsistenciasMongo) {
                                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    }
                                }

                                val eventosMongoVisibles = if (esGestionActivaciones && mostrarConfirmadosMongo) {
                                    eventosMongo.filter { it.id != null && it.id in eventosConfirmadosMongo }
                                } else {
                                    eventosMongo
                                }

                                Text(
                                    text = if (esGestionActivaciones && mostrarConfirmadosMongo) {
                                        "Eventos confirmados en MongoDB: ${eventosMongoVisibles.size}"
                                    } else {
                                        "Eventos encontrados: ${eventosMongoVisibles.size}"
                                    },
                                    style = MaterialTheme.typography.titleSmall
                                )

                                if (eventosMongoVisibles.isEmpty()) {
                                    Text(
                                        if (esGestionActivaciones && mostrarConfirmadosMongo) {
                                            "Todavía no tienes eventos de MongoDB confirmados."
                                        } else {
                                            "No hay eventos para mostrar."
                                        }
                                    )
                                } else {
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 360.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(
                                            items = eventosMongoVisibles,
                                            key = { it.id ?: it.nombre.orEmpty() }
                                        ) { evento ->
                                            val eventoIdMongo = evento.id.orEmpty()
                                            val yaConfirmadoMongo = eventoIdMongo.isNotBlank() &&
                                                    eventoIdMongo in eventosConfirmadosMongo

                                            Card(
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = CardDefaults.cardColors(
                                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                                )
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = evento.nombre ?: "Evento sin nombre",
                                                        style = MaterialTheme.typography.titleSmall
                                                    )
                                                    Text("Tipo: ${evento.tipo ?: "No especificado"}")
                                                    Text("Descripción: ${evento.descripcion ?: "Sin descripción"}")
                                                    Text("Fecha de inicio: ${evento.fechaInicio ?: "No especificada"}")
                                                    Text("Fecha de término: ${evento.fechaTermino ?: "No especificada"}")
                                                    Text("Horario: ${evento.horario ?: "No especificado"}")
                                                    Text("Ubicación: ${evento.ubicacion ?: "No especificada"}")
                                                    Text("Comuna: ${evento.comuna ?: "No especificada"}")
                                                    Text("Región: ${evento.region ?: "No especificada"}")

                                                    if (esGestionActivaciones) {
                                                        if (yaConfirmadoMongo) {
                                                            Text(
                                                                text = "Asistencia confirmada",
                                                                color = MaterialTheme.colorScheme.primary,
                                                                style = MaterialTheme.typography.labelLarge
                                                            )
                                                            OutlinedButton(
                                                                onClick = {
                                                                    eventoMongoParaCancelar = Pair(
                                                                        eventoIdMongo,
                                                                        evento.nombre ?: "este evento"
                                                                    )
                                                                },
                                                                modifier = Modifier.fillMaxWidth(),
                                                                enabled = !cargandoAsistenciasMongo
                                                            ) {
                                                                Text("Deshacer asistencia")
                                                            }
                                                        } else {
                                                            Button(
                                                                onClick = {
                                                                    eventoViewModel.confirmarAsistenciaMongo(
                                                                        eventoId = eventoIdMongo,
                                                                        usuarioCorreo = usuario.correo
                                                                    )
                                                                },
                                                                modifier = Modifier.fillMaxWidth(),
                                                                enabled = eventoIdMongo.isNotBlank() && !cargandoAsistenciasMongo
                                                            ) {
                                                                Text("Confirmar asistencia")
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // PESTAÑAS DEL PERFIL GESTIÓN DE ACTIVACIONES.
                    if (esGestionActivaciones) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = 16.dp,
                                    vertical = 12.dp
                                ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {

                            Button(
                                onClick = {
                                    mostrarConfirmados = false
                                },
                                modifier = Modifier.weight(1f),
                                colors = if (!mostrarConfirmados) {
                                    ButtonDefaults.buttonColors()
                                } else {
                                    ButtonDefaults.outlinedButtonColors()
                                }
                            ) {
                                Text("Eventos disponibles")
                            }

                            OutlinedButton(
                                onClick = {
                                    mostrarConfirmados = true
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    "Mis eventos confirmados (${eventosConfirmados.size})"
                                )
                            }
                        }
                    }

                    if (listaEventos.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                when {
                                    esGestionActivaciones && mostrarConfirmados ->
                                        "Todavía no has confirmado asistencia a ningún evento."

                                    esGestionActivaciones ->
                                        "No hay eventos disponibles para confirmar."

                                    else ->
                                        "No hay eventos registrados."
                                }
                            )
                        }
                    } else {

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {

                            item {
                                Text(
                                    text = when {
                                        esGestionActivaciones && mostrarConfirmados ->
                                            "Eventos a los que confirmaste asistencia"

                                        esGestionActivaciones ->
                                            "Selecciona un evento para revisar sus detalles y confirmar tu asistencia"

                                        esSupervisor ->
                                            "Listado de eventos para supervisión"

                                        else ->
                                            "Eventos registrados"
                                    },
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            items(
                                items = listaEventos,
                                key = { it.id }
                            ) { evento ->

                                val organizacion = organizaciones.find {
                                    it.id == evento.organizacionId
                                }

                                Card(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {

                                        Text(
                                            text = evento.nombre,
                                            style = MaterialTheme.typography.titleMedium
                                        )

                                        Text("Tipo: ${evento.tipo}")
                                        Text("Inicio: ${evento.fechaInicio}")
                                        Text("Término: ${evento.fechaTermino}")
                                        Text("Ubicación: ${evento.ubicacion}")
                                        Text("Comuna: ${evento.comuna}")

                                        Text(
                                            "Organización: ${
                                                organizacion?.nombre
                                                    ?: "Sin organización asignada"
                                            }"
                                        )

                                        // Supervisor y Gestión de Activaciones
                                        // pueden consultar el detalle completo.
                                        if (esSupervisor || esGestionActivaciones) {
                                            Button(
                                                onClick = {
                                                    eventoSeleccionado = evento
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("Ver detalle completo")
                                            }
                                        }

                                        // Solo Ejecutivo puede editar o eliminar.
                                        if (esEjecutivo) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {

                                                IconButton(
                                                    onClick = {
                                                        eventoEditando = evento
                                                        eventoViewModel.iniciarEdicion(evento)
                                                        mostrarFormulario = true
                                                    }
                                                ) {
                                                    Icon(
                                                        Icons.Default.Edit,
                                                        contentDescription = "Editar evento"
                                                    )
                                                }

                                                IconButton(
                                                    onClick = {
                                                        eventoEliminar = evento
                                                    }
                                                ) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = "Eliminar evento"
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // DIÁLOGO PARA ELIMINAR EVENTOS.
    eventoEliminar?.let { evento ->
        AlertDialog(
            onDismissRequest = {
                eventoEliminar = null
            },
            title = {
                Text("Eliminar evento")
            },
            text = {
                Text("¿Deseas eliminar el evento ${evento.nombre}?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        eventoViewModel.eliminarEvento(evento)
                        eventoEliminar = null
                    }
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        eventoEliminar = null
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    // DIÁLOGO PARA CONFIRMAR LA CANCELACIÓN DE ASISTENCIA EN MONGODB.
    eventoMongoParaCancelar?.let { (eventoId, nombreEvento) ->
        AlertDialog(
            onDismissRequest = {
                eventoMongoParaCancelar = null
            },
            title = {
                Text("Deshacer asistencia")
            },
            text = {
                Text("¿Estás seguro de que deseas cancelar tu asistencia a $nombreEvento?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        eventoViewModel.cancelarAsistenciaMongo(
                            eventoId = eventoId,
                            usuarioCorreo = usuario.correo
                        )
                        eventoMongoParaCancelar = null
                    }
                ) {
                    Text("Sí, cancelar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        eventoMongoParaCancelar = null
                    }
                ) {
                    Text("No, volver")
                }
            }
        )
    }

    // DIÁLOGO DE MENSAJES.
    mensajeDialogo?.let { mensaje ->
        AlertDialog(
            onDismissRequest = {
                mensajeDialogo = null
            },
            title = {
                Text("Eventos")
            },
            text = {
                Text(mensaje)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        mensajeDialogo = null
                    }
                ) {
                    Text("Aceptar")
                }
            }
        )
    }
}

// FORMULARIO ORIGINAL DE EVENTOS.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FormularioEvento(
    estado: com.example.proyectoaplicaciones.model.EventoUiState,
    viewModel: EventoViewModel,
    organizaciones: List<OrganizacionEntity>,
    alCancelar: () -> Unit,
    alGuardar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var desplegarOrganizaciones by remember {
        mutableStateOf(false)
    }

    val organizacionSeleccionada = organizaciones.find {
        it.id == estado.organizacionId
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            if (estado.esEdicion) {
                "Modificar información del evento"
            } else {
                "Registrar nuevo evento"
            },
            style = MaterialTheme.typography.titleLarge
        )

        OutlinedTextField(
            value = estado.nombre,
            onValueChange = viewModel::onNombreChange,
            label = { Text("Nombre del evento *") },
            isError = estado.errores.nombre != null,
            supportingText = {
                estado.errores.nombre?.let { Text(it) }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = estado.tipo,
            onValueChange = viewModel::onTipoChange,
            label = { Text("Tipo de evento *") },
            isError = estado.errores.tipo != null,
            supportingText = {
                estado.errores.tipo?.let { Text(it) }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = estado.descripcion,
            onValueChange = viewModel::onDescripcionChange,
            label = { Text("Descripción") },
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            "Organización responsable",
            style = MaterialTheme.typography.titleSmall
        )

        ExposedDropdownMenuBox(
            expanded = desplegarOrganizaciones,
            onExpandedChange = {
                desplegarOrganizaciones = !desplegarOrganizaciones
            }
        ) {

            OutlinedTextField(
                value = organizacionSeleccionada?.nombre
                    ?: "Sin organización asignada",
                onValueChange = {},
                readOnly = true,
                label = {
                    Text("Seleccionar organización")
                },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(
                        expanded = desplegarOrganizaciones
                    )
                },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )

            ExposedDropdownMenu(
                expanded = desplegarOrganizaciones,
                onDismissRequest = {
                    desplegarOrganizaciones = false
                }
            ) {

                DropdownMenuItem(
                    text = {
                        Text("Sin organización asignada")
                    },
                    onClick = {
                        viewModel.onOrganizacionChange(null)
                        desplegarOrganizaciones = false
                    }
                )

                organizaciones.forEach { organizacion ->
                    DropdownMenuItem(
                        text = {
                            Text(organizacion.nombre)
                        },
                        onClick = {
                            viewModel.onOrganizacionChange(organizacion.id)
                            desplegarOrganizaciones = false
                        }
                    )
                }
            }
        }

        Text(
            "Fechas y horario",
            style = MaterialTheme.typography.titleSmall
        )

        OutlinedTextField(
            value = estado.fechaInicio,
            onValueChange = viewModel::onFechaInicioChange,
            label = {
                Text("Fecha de inicio * (DD/MM/AAAA)")
            },
            isError = estado.errores.fechaInicio != null ||
                    estado.errores.fechas != null,
            supportingText = {
                estado.errores.fechaInicio?.let {
                    Text(it)
                } ?: estado.errores.fechas?.let {
                    Text(it)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = estado.fechaTermino,
            onValueChange = viewModel::onFechaTerminoChange,
            label = {
                Text("Fecha de término * (DD/MM/AAAA)")
            },
            isError = estado.errores.fechaTermino != null ||
                    estado.errores.fechas != null,
            supportingText = {
                estado.errores.fechaTermino?.let {
                    Text(it)
                } ?: estado.errores.fechas?.let {
                    Text(it)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = estado.horario,
            onValueChange = viewModel::onHorarioChange,
            label = {
                Text("Horario")
            },
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            "Ubicación",
            style = MaterialTheme.typography.titleSmall
        )

        OutlinedTextField(
            value = estado.ubicacion,
            onValueChange = viewModel::onUbicacionChange,
            label = {
                Text("Dirección o ubicación *")
            },
            isError = estado.errores.ubicacion != null,
            supportingText = {
                estado.errores.ubicacion?.let { Text(it) }
            },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estado.comuna,
            onValueChange = viewModel::onComunaChange,
            label = {
                Text("Comuna *")
            },
            isError = estado.errores.comuna != null,
            supportingText = {
                estado.errores.comuna?.let { Text(it) }
            },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estado.region,
            onValueChange = viewModel::onRegionChange,
            label = {
                Text("Región *")
            },
            isError = estado.errores.region != null,
            supportingText = {
                estado.errores.region?.let { Text(it) }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            "Información del público",
            style = MaterialTheme.typography.titleSmall
        )

        OutlinedTextField(
            value = estado.publicoObjetivo,
            onValueChange = viewModel::onPublicoObjetivoChange,
            label = {
                Text("Público objetivo")
            },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estado.publicoEsperado,
            onValueChange = viewModel::onPublicoEsperadoChange,
            label = {
                Text("Público esperado")
            },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estado.cantidadEstimadaAsistentes,
            onValueChange = viewModel::onCantidadAsistentesChange,
            label = {
                Text("Cantidad estimada de asistentes")
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Text(
            "Condiciones de participación",
            style = MaterialTheme.typography.titleSmall
        )

        OutlinedTextField(
            value = estado.condicionesParticipacion,
            onValueChange = viewModel::onCondicionesChange,
            label = {
                Text("Condiciones")
            },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estado.requisitos,
            onValueChange = viewModel::onRequisitosChange,
            label = {
                Text("Requisitos")
            },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estado.costosReferenciales,
            onValueChange = viewModel::onCostosChange,
            label = {
                Text("Costos referenciales")
            },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estado.espaciosDisponibles,
            onValueChange = viewModel::onEspaciosChange,
            label = {
                Text("Espacios disponibles")
            },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estado.observaciones,
            onValueChange = viewModel::onObservacionesChange,
            label = {
                Text("Observaciones")
            },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            OutlinedButton(
                onClick = alCancelar,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancelar")
            }

            Button(
                onClick = alGuardar,
                modifier = Modifier.weight(1f)
            ) {
                Text("Guardar")
            }
        }
    }
}

@Composable
private fun FormularioActivacion(
    evento: EventoEntity,
    viewModel: EventoViewModel
) {
    val activacionFlow = remember(evento.id) {
        viewModel.obtenerActivacionPorEvento(evento.id)
    }
    val activacion by activacionFlow.collectAsState(initial = null)

    var responsable by remember(evento.id) {
        mutableStateOf("")
    }
    var resultado by remember(evento.id) {
        mutableStateOf("")
    }
    var observacionesResultado by remember(evento.id) {
        mutableStateOf("")
    }
    var proximasAcciones by remember(evento.id) {
        mutableStateOf("")
    }

    // Carga en el formulario la información guardada previamente.
    LaunchedEffect(activacion) {
        responsable = activacion?.responsable.orEmpty()
        resultado = activacion?.resultado.orEmpty()
        observacionesResultado = activacion?.observacionesResultado.orEmpty()
        proximasAcciones = activacion?.proximasAcciones.orEmpty()
    }

    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Gestión de la activación",
                style = MaterialTheme.typography.titleLarge
            )

            Text(
                text = "Registra quién estará a cargo y el resultado de la participación.",
                style = MaterialTheme.typography.bodyMedium
            )

            OutlinedTextField(
                value = responsable,
                onValueChange = { responsable = it },
                label = { Text("Responsable *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = resultado,
                onValueChange = { resultado = it },
                label = { Text("Resultado de la activación") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            OutlinedTextField(
                value = observacionesResultado,
                onValueChange = { observacionesResultado = it },
                label = { Text("Observaciones del resultado") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            OutlinedTextField(
                value = proximasAcciones,
                onValueChange = { proximasAcciones = it },
                label = { Text("Próximas acciones") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            Button(
                onClick = {
                    viewModel.guardarActivacion(
                        eventoId = evento.id,
                        responsable = responsable,
                        resultado = resultado,
                        observacionesResultado = observacionesResultado,
                        proximasAcciones = proximasAcciones
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = responsable.isNotBlank()
            ) {
                Text(
                    if (activacion == null) {
                        "Guardar gestión de activación"
                    } else {
                        "Actualizar gestión de activación"
                    }
                )
            }

            Text(
                text = "* Campo obligatorio",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
