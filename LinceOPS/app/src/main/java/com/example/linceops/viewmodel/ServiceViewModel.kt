package com.example.linceops.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.linceops.R
import com.example.linceops.data.local.AvisoCambioDao
import com.example.linceops.data.local.EstadoSyncHito
import com.example.linceops.data.local.HitoPendienteDao
import com.example.linceops.data.local.ServicioDao
import com.example.linceops.model.EstadoServicio
import com.example.linceops.model.InformeCierre
import com.example.linceops.model.RolUsuario
import com.example.linceops.model.Servicio
import com.example.linceops.model.TipoServicio
import com.example.linceops.model.Usuario
import com.example.linceops.network.BackendRetrofitClient
import com.example.linceops.repository.MarcajeRechazadoException
import com.example.linceops.repository.ServiceRepository
import com.example.linceops.ui.screens.FiltroSupervision
import com.example.linceops.utils.textoRechazoMarcaje
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

class ServiceViewModel(
    private val dao: ServicioDao,
    private val hitoPendienteDao: HitoPendienteDao? = null,
    private val avisoCambioDao: AvisoCambioDao? = null,
    private val onProgramarSync: () -> Unit = {},
    private val onGuardarToken: (String?) -> Unit = {},
    private val repository: ServiceRepository = ServiceRepository(
        dao = dao,
        hitoPendienteDao = hitoPendienteDao,
        avisoCambioDao = avisoCambioDao
    )
) : ViewModel() {

    private val _uiState = MutableStateFlow(ServiceUiState())
    val uiState: StateFlow<ServiceUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.inicializarDatosSiVacio()
        }
        viewModelScope.launch {
            repository.observarHitosPendientes().collect { lista ->
                val pendientes = lista.count { it.estadoSync != EstadoSyncHito.ERROR_VALIDACION }
                val sincronizando = lista.any { it.estadoSync == EstadoSyncHito.SINCRONIZANDO }
                val errorRechazo = lista.firstOrNull { it.estadoSync == EstadoSyncHito.ERROR_VALIDACION }?.ultimoError

                val estadoPrevio = _uiState.value
                val huboRollbackOSync = (errorRechazo != null && errorRechazo != estadoPrevio.errorSyncOffline) ||
                        (estadoPrevio.hitosPendientesSync > 0 && pendientes < estadoPrevio.hitosPendientesSync)

                _uiState.value = estadoPrevio.copy(
                    hitosPendientesSync = pendientes,
                    sincronizandoOffline = sincronizando,
                    errorSyncOffline = errorRechazo
                )

                if (huboRollbackOSync && _uiState.value.usuarioLogueado != null) {
                    cargarServicios()
                }
            }
        }
        viewModelScope.launch {
            repository.observarAvisosSinLeer().collect { avisos ->
                _uiState.value = _uiState.value.copy(avisosSinLeer = avisos)
            }
        }
    }

    fun iniciarSesion(correo: String, password: String? = null) {
        if (!password.isNullOrBlank()) {
            viewModelScope.launch {
                repository.autenticarConBackend(correo, password).fold(
                    onSuccess = { usuario ->
                        onGuardarToken(BackendRetrofitClient.jwtToken)
                        _uiState.value = ServiceUiState(usuarioLogueado = usuario)
                        cargarServicios()
                        cargarBloqueos()
                        cargarGeocercas()
                        if (usuario.rol == RolUsuario.ADMINISTRADOR) {
                            cargarDatosCoordinacion()
                        }
                        if (repository.hayHitosPendientes()) {
                            onProgramarSync()
                        }
                    },
                    onFailure = { err ->
                        _uiState.value = ServiceUiState(errorLogin = err.message ?: "Error al iniciar sesión.")
                    }
                )
            }
            return
        }

        val usuario = repository.autenticar(correo)
        _uiState.value = if (usuario == null) {
            ServiceUiState(errorLogin = "Ingresa un correo de prueba válido.")
        } else {
            ServiceUiState(usuarioLogueado = usuario)
        }
        cargarServicios()
    }

    fun cargarGeocercas() {
        viewModelScope.launch {
            repository.obtenerGeocercas().onSuccess { lista ->
                _uiState.value = _uiState.value.copy(geocercas = lista)
            }
        }
    }

    fun cerrarSesion() {
        BackendRetrofitClient.jwtToken = null
        onGuardarToken(null)
        // Los avisos de cambio y la cola offline vienen de flujos de Room que solo
        // emiten cuando la tabla cambia. Si se reinician aquí, quedan vacíos hasta el
        // próximo cambio, aunque sigan en la base de datos. Por eso se conservan.
        val actual = _uiState.value
        _uiState.value = ServiceUiState(
            avisosSinLeer = actual.avisosSinLeer,
            hitosPendientesSync = actual.hitosPendientesSync,
            sincronizandoOffline = actual.sincronizandoOffline,
            errorSyncOffline = actual.errorSyncOffline
        )
    }

    fun cargarServicios() {
        val usuario = _uiState.value.usuarioLogueado
        if (usuario == null) {
            _uiState.value = _uiState.value.copy(servicios = emptyList(), isLoading = false)
            return
        }
        _uiState.value = _uiState.value.copy(isLoading = _uiState.value.serviciosTotales.isEmpty())
        viewModelScope.launch {
            val fechaIso = _uiState.value.filtroFecha?.let { convertirAFechaIso(it) }

            val (lista, esOffline) = repository.obtenerServicios(
                usuarioId = usuario.id,
                fechaDesde = fechaIso,
                fechaHasta = fechaIso,
                oficina = _uiState.value.filtroOficina,
                statusPL = _uiState.value.filtroStatusPL
            )

            val filtrados = lista.filter { servicio ->
                (_uiState.value.filtroEstado == null || servicio.estadoPara(usuario) == _uiState.value.filtroEstado) &&
                        (fechaIso == null || servicio.fecha == fechaIso) &&
                        (_uiState.value.filtroOficina == null || servicio.oficina.name.equals(_uiState.value.filtroOficina, ignoreCase = true)) &&
                        (_uiState.value.filtroStatusPL == null || servicio.statusPL?.name.equals(_uiState.value.filtroStatusPL, ignoreCase = true))
            }

            _uiState.value = _uiState.value.copy(
                servicios = filtrados,
                serviciosTotales = lista,
                isLoading = false,
                // Sin conexión NO es un error: es un aviso informativo con los marcajes en cola.
                // Si ya hay un mensaje pendiente (p. ej. "guardado sin conexión" del marcaje), no se pisa.
                error = null,
                errorRes = null,
                mensaje = null,
                mensajeRes = _uiState.value.mensajeRes
                    ?: if (esOffline) R.string.app_modo_offline else null,
                // El aviso de sin conexión ya no lleva el número de la cola: sería una foto
                // que no se actualiza. El contador en vivo es el recuadro de Marcaje.
                mensajeArg = if (_uiState.value.mensajeRes == null) null else _uiState.value.mensajeArg
            )
        }
    }

    fun cargarBloqueos() {
        if (_uiState.value.usuarioLogueado == null) return
        viewModelScope.launch {
            repository.obtenerMisBloqueos().onSuccess { lista ->
                val fechasLatam = lista.mapNotNull { dto ->
                    dto.fechaBloqueada?.let { convertirIsoALatam(it) }
                }
                _uiState.value = _uiState.value.copy(diasBloqueados = fechasLatam)
            }
        }
    }

    fun bloquearFecha(fechaLatam: String, motivo: String = "Día libre solicitado") {
        val fechaIso = convertirAFechaIso(fechaLatam)
        viewModelScope.launch {
            repository.bloquearFecha(fechaIso, motivo).fold(
                onSuccess = {
                    val actualizados = (_uiState.value.diasBloqueados + fechaLatam).distinct()
                    _uiState.value = _uiState.value.copy(
                        diasBloqueados = actualizados,
                        mensaje = "Fecha $fechaLatam bloqueada en el servidor.",
                        error = null
                    )
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(
                        error = err.message ?: "No se pudo bloquear la fecha.",
                        mensaje = null
                    )
                }
            )
        }
    }

    fun desbloquearFecha(fechaLatam: String) {
        val fechaIso = convertirAFechaIso(fechaLatam)
        viewModelScope.launch {
            repository.desbloquearFecha(fechaIso).fold(
                onSuccess = {
                    val actualizados = _uiState.value.diasBloqueados.filterNot { it == fechaLatam }
                    _uiState.value = _uiState.value.copy(
                        diasBloqueados = actualizados,
                        mensaje = "Fecha $fechaLatam desbloqueada en el servidor.",
                        error = null
                    )
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(
                        error = err.message ?: "No se pudo desbloquear la fecha.",
                        mensaje = null
                    )
                }
            )
        }
    }

    private fun convertirIsoALatam(fechaIso: String): String {
        return try {
            val entrada = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
            val salida = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT)
            val date = entrada.parse(fechaIso)
            if (date != null) salida.format(date) else fechaIso
        } catch (_: Exception) {
            fechaIso
        }
    }

    fun filtrarPorEstado(estado: EstadoServicio?) {
        _uiState.value = _uiState.value.copy(filtroEstado = estado, mensaje = null, error = null)
        cargarServicios()
    }

    fun filtrarPorFecha(fecha: String?) {
        val normalizada = fecha?.trim()?.takeIf { it.isNotEmpty() }
        if (normalizada != null && !fechaValida(normalizada)) {
            _uiState.value = _uiState.value.copy(error = "Usa una fecha válida (dd/MM/yyyy o yyyy-MM-dd).", mensaje = null)
            return
        }
        _uiState.value = _uiState.value.copy(filtroFecha = normalizada, error = null, mensaje = null)
        cargarServicios()
    }

    fun filtrarPorOficina(oficina: String?) {
        _uiState.value = _uiState.value.copy(filtroOficina = oficina, error = null, mensaje = null)
        cargarServicios()
    }

    fun filtrarPorStatusPL(statusPL: String?) {
        _uiState.value = _uiState.value.copy(filtroStatusPL = statusPL, error = null, mensaje = null)
        cargarServicios()
    }

    fun limpiarFiltros() {
        _uiState.value = _uiState.value.copy(
            filtroEstado = null,
            filtroFecha = null,
            filtroOficina = null,
            filtroStatusPL = null,
            error = null,
            mensaje = null
        )
        cargarServicios()
    }

    fun obtenerServicio(servicioId: String): Servicio? {
        return _uiState.value.serviciosTotales.find { it.id == servicioId }
            ?: _uiState.value.servicios.find { it.id == servicioId }
    }

    fun refrescarDetalleServicio(servicioId: String) {
        viewModelScope.launch {
            repository.refrescarServicioPorId(servicioId).onSuccess { actualizado ->
                _uiState.value = _uiState.value.copy(
                    serviciosTotales = _uiState.value.serviciosTotales.map {
                        if (it.id == actualizado.id) actualizado else it
                    },
                    servicios = _uiState.value.servicios.map {
                        if (it.id == actualizado.id) actualizado else it
                    }
                )
            }
        }
    }

    fun cargarDatosCoordinacion() {
        viewModelScope.launch {
            repository.obtenerResumenOperativo().onSuccess { resumen ->
                _uiState.value = _uiState.value.copy(resumenOperativo = resumen)
            }
            repository.obtenerGuiasActivos().onSuccess { guias ->
                _uiState.value = _uiState.value.copy(guiasSouthbound = guias)
            }
            repository.obtenerTransportistasActivos().onSuccess { transportistas ->
                _uiState.value = _uiState.value.copy(transportistasSouthbound = transportistas)
            }
            repository.obtenerTodosLosHitos().onSuccess { hitos ->
                _uiState.value = _uiState.value.copy(hitosCoordinacion = hitos)
            }
            repository.obtenerTodasLasIncidencias().onSuccess { incidencias ->
                _uiState.value = _uiState.value.copy(incidenciasCoordinacion = incidencias)
            }
        }
    }

    fun marcarAvisoLeido(id: Long) {
        viewModelScope.launch {
            repository.marcarAvisoLeido(id)
        }
    }

    /**
     * Lo usan las tarjetas KPI del Dashboard: quita fecha, oficina y status PL
     * y deja solo el estado pedido (null = todos), con una sola carga.
     */
    fun verServiciosDesdeDashboard(estado: EstadoServicio?) {
        _uiState.value = _uiState.value.copy(
            filtroEstado = estado,
            filtroFecha = null,
            filtroOficina = null,
            filtroStatusPL = null,
            error = null,
            mensaje = null
        )
        cargarServicios()
    }

    fun filtrarSupervision(filtro: FiltroSupervision) {
        _uiState.value = _uiState.value.copy(filtroSupervision = filtro)
    }

    fun cambiarEstadoServicio(
        servicioId: String,
        nuevoEstado: EstadoServicio,
        motivo: String = "",
        latitud: Double? = null,
        longitud: Double? = null,
        hayInternet: Boolean = true
    ) {
        val usuario = _uiState.value.usuarioLogueado
        if (usuario == null) {
            _uiState.value = _uiState.value.copy(error = "Primero debes iniciar sesión.", mensaje = null)
            return
        }

        viewModelScope.launch {
            repository.cambiarEstadoServicio(
                servicioId, usuario.id, nuevoEstado, motivo, latitud, longitud
            ).fold(
                onSuccess = {
                    val quedoPendiente = repository.hayHitosPendientes() || !hayInternet
                    if (quedoPendiente) {
                        onProgramarSync()
                    }
                    _uiState.value = _uiState.value.copy(
                        mensaje = null,
                        mensajeRes = if (quedoPendiente) {
                            R.string.marcaje_estado_cola
                        } else {
                            R.string.marcaje_estado_sincronizado
                        },
                        mensajeArg = null,
                        error = null,
                        errorRes = null
                    )
                    cargarServicios()
                },
                onFailure = {
                    // Rechazos conocidos del backend (geocerca, horario) se muestran traducidos
                    val textoRechazo = (it as? MarcajeRechazadoException)
                        ?.let { rechazo -> textoRechazoMarcaje(rechazo.codigo) }
                    _uiState.value = _uiState.value.copy(
                        error = if (textoRechazo != null) null else it.message,
                        errorRes = textoRechazo
                            ?: if (it.message == null) R.string.marcaje_error_guardar else null,
                        mensaje = null
                    )
                }
            )
        }
    }

    fun registrarBitacora(
        servicioId: String,
        categoria: String,
        descripcion: String,
        evidenciaSimulada: String? = null,
        estado: String = "REGISTRADO"
    ) {
        ejecutarOperacionHistorial("Bitácora registrada localmente.") { usuario ->
            repository.registrarBitacora(
                servicioId = servicioId,
                usuario = usuario,
                categoria = categoria,
                descripcion = descripcion,
                evidenciaSimulada = evidenciaSimulada,
                estado = estado
            )
        }
    }

    fun actualizarVuelo(
        servicioId: String,
        horaActualizada: String,
        retrasado: Boolean,
        motivoRetraso: String? = null,
        codigoVuelo: String? = null
    ) {
        ejecutarOperacionHistorial("Información de vuelo actualizada localmente.") { usuario ->
            repository.actualizarVuelo(
                servicioId = servicioId,
                usuario = usuario,
                horaActualizada = horaActualizada,
                retrasado = retrasado,
                motivoRetraso = motivoRetraso,
                codigoVuelo = codigoVuelo
            )
        }
    }

    fun registrarAvisoCorreo(
        servicioId: String,
        destinatarioFicticio: String,
        asunto: String,
        resumen: String
    ) {
        ejecutarOperacionHistorial("Aviso de correo registrado localmente.") { usuario ->
            repository.registrarAvisoCorreo(
                servicioId = servicioId,
                usuario = usuario,
                destinatarioFicticio = destinatarioFicticio,
                asunto = asunto,
                resumen = resumen
            )
        }
    }

    private fun ejecutarOperacionHistorial(
        mensajeExito: String,
        operacion: suspend (Usuario) -> Result<Servicio>
    ) {
        val usuario = _uiState.value.usuarioLogueado
        if (usuario == null) {
            _uiState.value = _uiState.value.copy(
                error = "Primero debes iniciar sesión.",
                mensaje = null,
                isLoading = false
            )
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true, error = null, mensaje = null)
        viewModelScope.launch {
            operacion(usuario).fold(
                onSuccess = { actualizado ->
                    val estadoActual = _uiState.value
                    val estabaEnTotales = estadoActual.serviciosTotales.any { it.id == actualizado.id }
                    _uiState.value = estadoActual.copy(
                        servicios = estadoActual.servicios.map {
                            if (it.id == actualizado.id) actualizado else it
                        },
                        serviciosTotales = if (estabaEnTotales) {
                            estadoActual.serviciosTotales.map {
                                if (it.id == actualizado.id) actualizado else it
                            }
                        } else {
                            estadoActual.serviciosTotales + actualizado
                        },
                        isLoading = false,
                        mensaje = mensajeExito,
                        error = null
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "No se pudo actualizar el historial del servicio.",
                        mensaje = null
                    )
                }
            )
        }
    }

    fun confirmarServicio(id: String) = cambiarEstadoServicio(id, EstadoServicio.CONFIRMADO)

    fun rechazarServicio(id: String, motivo: String) =
        cambiarEstadoServicio(id, EstadoServicio.RECHAZADO, motivo = motivo)

    fun registrarCheckIn(id: String, latitud: Double, longitud: Double, hayInternet: Boolean = true) =
        cambiarEstadoServicio(id, EstadoServicio.EN_CURSO, latitud = latitud, longitud = longitud, hayInternet = hayInternet)

    fun registrarCheckOut(id: String, latitud: Double, longitud: Double, hayInternet: Boolean = true) =
        cambiarEstadoServicio(id, EstadoServicio.FINALIZADO, latitud = latitud, longitud = longitud, hayInternet = hayInternet)

    /**
     * Check-out con informe de cierre. Orden: primero se guarda el informe en la bitácora
     * y recién después se registra el marcaje, así un rechazo del servidor no pierde el texto.
     * Se hace en secuencia (no en paralelo) porque ambas operaciones reescriben el mismo servicio en Room.
     */
    fun registrarCheckOutConInforme(
        id: String,
        latitud: Double,
        longitud: Double,
        informe: String,
        hayInternet: Boolean = true
    ) {
        val usuario = _uiState.value.usuarioLogueado
        if (usuario == null) {
            _uiState.value = _uiState.value.copy(error = "Primero debes iniciar sesión.", mensaje = null)
            return
        }
        viewModelScope.launch {
            repository.registrarBitacora(
                servicioId = id,
                usuario = usuario,
                categoria = InformeCierre.CATEGORIA,
                descripcion = informe
            ).fold(
                onSuccess = {
                    cambiarEstadoServicio(
                        id,
                        EstadoServicio.FINALIZADO,
                        latitud = latitud,
                        longitud = longitud,
                        hayInternet = hayInternet
                    )
                },
                onFailure = {
                    _uiState.value = _uiState.value.copy(
                        error = it.message,
                        errorRes = if (it.message == null) R.string.marcaje_error_guardar else null,
                        mensaje = null
                    )
                }
            )
        }
    }

    fun reasignarServicio(servicioId: String) {
        val usuario = _uiState.value.usuarioLogueado
        if (usuario == null) return

        viewModelScope.launch {
            repository.reasignarServicio(servicioId).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(mensaje = "Servicio reasignado a flota", error = null)
                    cargarServicios()
                },
                onFailure = {
                    _uiState.value = _uiState.value.copy(error = it.message, mensaje = null)
                }
            )
        }
    }

    fun sincronizarAhora() {
        onProgramarSync()
    }

    fun descartarErrorSync() {
        viewModelScope.launch {
            repository.limpiarErroresSync()
        }
    }

    fun limpiarMensajes() {
        _uiState.value = _uiState.value.copy(
            mensaje = null,
            error = null,
            mensajeRes = null,
            errorRes = null,
            mensajeArg = null,
            errorLogin = null
        )
    }

    private fun fechaValida(fecha: String): Boolean {
        val formatoIso = Regex("\\d{4}-\\d{2}-\\d{2}")
        val formatoLatam = Regex("\\d{2}/\\d{2}/\\d{4}")
        val patron = when {
            formatoIso.matches(fecha) -> "yyyy-MM-dd"
            formatoLatam.matches(fecha) -> "dd/MM/yyyy"
            else -> return false
        }
        val formato = SimpleDateFormat(patron, Locale.ROOT).apply { isLenient = false }
        val posicion = ParsePosition(0)
        return formato.parse(fecha, posicion) != null && posicion.index == fecha.length
    }

    private fun convertirAFechaIso(fecha: String): String {
        if (Regex("\\d{4}-\\d{2}-\\d{2}").matches(fecha)) return fecha
        return try {
            val entrada = SimpleDateFormat("dd/MM/yyyy", Locale.ROOT).apply { isLenient = false }
            val salida = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
            val date = entrada.parse(fecha)
            if (date != null) salida.format(date) else fecha
        } catch (_: Exception) {
            fecha
        }
    }

    fun crearNuevoServicio(
        titulo: String,
        origenDestino: String,
        fecha: String,
        hora: String,
        tipo: String,
        pasajeros: Int,
        pickup: String = "",
        dropoff: String = "",
        vehiculo: String = "",
        conductorId: String? = null,
        guiaId: String? = null,
        observaciones: String = "",
        confirmarDirecto: Boolean = false
    ) {
        val estadoInicial = if (confirmarDirecto) EstadoServicio.CONFIRMADO else EstadoServicio.PENDIENTE
        val participaciones = buildList {
            conductorId?.takeIf { it.isNotBlank() }?.let { id ->
                add(com.example.linceops.model.ParticipacionServicio(usuarioId = id, estado = estadoInicial))
            }
            guiaId?.takeIf { it.isNotBlank() && it != conductorId }?.let { id ->
                add(com.example.linceops.model.ParticipacionServicio(usuarioId = id, estado = estadoInicial))
            }
        }
        val nuevoServicio = Servicio(
            id = UUID.randomUUID().toString(),
            titulo = titulo,
            origenDestino = origenDestino,
            fecha = convertirAFechaIso(fecha),
            hora = hora,
            // "" = sin dato; la pantalla muestra "Por definir" / "To be defined".
            pickup = pickup.takeIf { it.isNotBlank() }.orEmpty(),
            dropoff = dropoff,
            vehiculo = vehiculo.takeIf { it.isNotBlank() }.orEmpty(),
            conductorId = conductorId?.takeIf { it.isNotBlank() },
            guiaId = guiaId?.takeIf { it.isNotBlank() },
            observaciones = observaciones,
            tipo = TipoServicio.fromApi(tipo),
            pasajeros = pasajeros,
            estado = estadoInicial,
            participaciones = participaciones
        )
        viewModelScope.launch {
            dao.guardarServicio(nuevoServicio)
            _uiState.value = _uiState.value.copy(mensaje = "Servicio creado exitosamente")
            cargarServicios()
        }
    }
}
