package com.example.linceops.viewmodel

import com.example.linceops.R
import com.example.linceops.data.local.EstadoSyncHito
import com.example.linceops.data.local.HitoPendienteEntity
import com.example.linceops.fakes.FakeHitoPendienteDao
import com.example.linceops.fakes.FakeBackendApi
import com.example.linceops.fakes.FakeSouthboundApi
import com.example.linceops.fakes.FakeServicioDao
import com.example.linceops.fakes.MainDispatcherRule
import com.example.linceops.model.Conductor
import com.example.linceops.model.EstadoServicio
import com.example.linceops.model.InfoVuelo
import com.example.linceops.model.InformeCierre
import com.example.linceops.model.Marcaje
import com.example.linceops.model.ParticipacionServicio
import com.example.linceops.model.Servicio
import com.example.linceops.network.BackendRetrofitClient
import com.example.linceops.network.dto.AuthResponseDto
import com.example.linceops.network.dto.BloqueoCalendarioDto
import com.example.linceops.network.dto.GeocercaDto
import com.example.linceops.network.dto.HitoDto
import com.example.linceops.network.dto.IncidenciaDto
import com.example.linceops.network.dto.ResumenDto
import com.example.linceops.network.dto.ServicioDto
import com.example.linceops.network.dto.PersonaRefDto
import com.example.linceops.network.dto.OficinaDto
import com.example.linceops.network.dto.AsignacionDto
import com.example.linceops.repository.ServiceRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI

class ServiceViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var dao: FakeServicioDao
    private lateinit var hitoDao: FakeHitoPendienteDao
    private lateinit var backend: FakeBackendApi
    private lateinit var southbound: FakeSouthboundApi
    private lateinit var viewModel: ServiceViewModel
    private var syncCalls = 0
    private val tokensGuardados = mutableListOf<String?>()
    private var proxyOriginal: ProxySelector? = null

    private object ProxySinSalida : ProxySelector() {
        override fun select(uri: URI?): List<Proxy> =
            listOf(Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", 1)))

        override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) = Unit
    }

    @Before
    fun setUp() {
        proxyOriginal = ProxySelector.getDefault()
        ProxySelector.setDefault(ProxySinSalida)
        dao = FakeServicioDao()
        hitoDao = FakeHitoPendienteDao()
        backend = FakeBackendApi()
        southbound = FakeSouthboundApi()
        syncCalls = 0
        tokensGuardados.clear()
        val repository = ServiceRepository(
            dao = dao,
            hitoPendienteDao = hitoDao,
            backendApi = backend,
            southboundApi = southbound
        )
        viewModel = ServiceViewModel(
            dao = dao,
            hitoPendienteDao = hitoDao,
            onProgramarSync = { syncCalls++ },
            onGuardarToken = { tokensGuardados.add(it) },
            repository = repository
        )
    }

    @After
    fun tearDown() {
        ProxySelector.setDefault(proxyOriginal)
        BackendRetrofitClient.jwtToken = null
    }

    private fun esperar(timeoutMs: Long = 5_000, condicion: () -> Boolean) {
        val limite = System.currentTimeMillis() + timeoutMs
        while (!condicion() && System.currentTimeMillis() < limite) {
            Thread.sleep(10)
        }
        assertTrue("Condición no alcanzada en $timeoutMs ms", condicion())
    }

    private fun hito(clave: String, estado: String, error: String? = null) =
        HitoPendienteEntity(
            claveIdempotencia = clave,
            servicioId = "100",
            usuarioId = "20",
            tipo = "CHECK_IN",
            latitud = -41.47,
            longitud = -72.94,
            timestampIso = "2026-11-20T09:00:00",
            pickup = "Hotel",
            oficina = "SCL",
            horaPickupIso = null,
            estadoSync = estado,
            ultimoError = error
        )

    private fun servicioPrueba(id: String) = Servicio(
        id = id,
        titulo = "Traslado $id",
        origenDestino = "Hotel -> Aeropuerto",
        fecha = "2026-11-20",
        hora = "09:00",
        pickup = "Hotel",
        estado = EstadoServicio.PENDIENTE,
        pasajeros = 2,
        participaciones = listOf()
    )

    private fun servicioAsignado(
        id: String = "100",
        estado: EstadoServicio = EstadoServicio.PENDIENTE,
        checkIn: Marcaje? = null
    ) = servicioPrueba(id).copy(
        estado = estado,
        participaciones = listOf(
            ParticipacionServicio(usuarioId = "20", estado = estado, checkIn = checkIn)
        )
    )

    private fun servicioDto(id: Int = 100) = ServicioDto(
        id = id,
        codigo = "SRV$id",
        fecha = "2026-11-20",
        horaPickup = "09:00",
        descripcion = "Detalle remoto $id",
        pickup = "Hotel",
        dropoff = "Aeropuerto",
        oficina = OficinaDto(codigo = "SCL"),
        asignacion = AsignacionDto(statusPL = "CF"),
        transportista = PersonaRefDto(id = 20)
    )

    @Test
    fun iniciarSesion_correoValido_modoLocal() = runBlocking {
        viewModel.iniciarSesion("driver@linceops.cl")

        assertNull(viewModel.uiState.value.errorLogin)
        assertNotNull(viewModel.uiState.value.usuarioLogueado)
        assertTrue(viewModel.uiState.value.usuarioLogueado is Conductor)
        assertEquals("20", viewModel.uiState.value.usuarioLogueado?.id)
    }

    @Test
    fun iniciarSesion_correoInvalido_muestraErrorLogin() = runBlocking {
        viewModel.iniciarSesion("nadie@linceops.cl")

        assertNull(viewModel.uiState.value.usuarioLogueado)
        assertEquals(
            "Ingresa un correo de prueba válido.",
            viewModel.uiState.value.errorLogin
        )
    }

    @Test
    fun constructorConRepositorioPorDefectoInicializaFlujosYServiceUiState() = runBlocking {
        val daoLocal = FakeServicioDao()
        val pendientes = FakeHitoPendienteDao()
        pendientes.insertarOActualizar(hito("default-constructor", EstadoSyncHito.PENDIENTE))

        val viewModelPorDefecto = ServiceViewModel(
            dao = daoLocal,
            hitoPendienteDao = pendientes
        )

        esperar {
            viewModelPorDefecto.uiState.value.hitosPendientesSync == 1
        }
        assertTrue(ServiceUiState(isLoading = true).isLoading)
        assertNull(viewModelPorDefecto.uiState.value.usuarioLogueado)
        viewModelPorDefecto.sincronizarAhora()
        viewModelPorDefecto.cerrarSesion()
        assertNull(viewModelPorDefecto.uiState.value.usuarioLogueado)
    }

    @Test
    fun cerrarSesion_limpiaUsuarioTokenYNotifica() = runBlocking {
        viewModel.iniciarSesion("driver@linceops.cl")
        BackendRetrofitClient.jwtToken = "jwt-de-prueba"

        viewModel.cerrarSesion()

        assertNull(viewModel.uiState.value.usuarioLogueado)
        assertNull(BackendRetrofitClient.jwtToken)
        assertEquals(listOf<String?>(null), tokensGuardados)
        assertNull(viewModel.uiState.value.errorLogin)
    }

    @Test
    fun filtrarPorFecha_aceptaDdMmAaaaYyyy() = runBlocking {
        viewModel.filtrarPorFecha("20/11/2026")

        assertNull(viewModel.uiState.value.error)
        assertEquals("20/11/2026", viewModel.uiState.value.filtroFecha)

        viewModel.filtrarPorFecha("2026-11-20")

        assertNull(viewModel.uiState.value.error)
        assertEquals("2026-11-20", viewModel.uiState.value.filtroFecha)
    }

    @Test
    fun filtrarPorFecha_rechazaFechasInvalidas() = runBlocking {
        viewModel.filtrarPorFecha("32/13/2026")

        assertEquals(
            "Usa una fecha válida (dd/MM/yyyy o yyyy-MM-dd).",
            viewModel.uiState.value.error
        )
        assertNull(viewModel.uiState.value.filtroFecha)

        viewModel.filtrarPorFecha("abc")

        assertEquals(
            "Usa una fecha válida (dd/MM/yyyy o yyyy-MM-dd).",
            viewModel.uiState.value.error
        )
        assertNull(viewModel.uiState.value.filtroFecha)
    }

    @Test
    fun filtrarPorFecha_vaciaLimpiaElFiltro() = runBlocking {
        viewModel.filtrarPorFecha("20/11/2026")
        viewModel.filtrarPorFecha("   ")

        assertNull(viewModel.uiState.value.filtroFecha)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun filtros_estadoOficinaStatusPL_limpiar() = runBlocking {
        viewModel.filtrarPorEstado(EstadoServicio.CONFIRMADO)
        assertEquals(EstadoServicio.CONFIRMADO, viewModel.uiState.value.filtroEstado)

        viewModel.filtrarPorOficina("PUQ")
        assertEquals("PUQ", viewModel.uiState.value.filtroOficina)

        viewModel.filtrarPorStatusPL("CF")
        assertEquals("CF", viewModel.uiState.value.filtroStatusPL)

        viewModel.limpiarFiltros()

        assertNull(viewModel.uiState.value.filtroEstado)
        assertNull(viewModel.uiState.value.filtroFecha)
        assertNull(viewModel.uiState.value.filtroOficina)
        assertNull(viewModel.uiState.value.filtroStatusPL)
        assertNull(viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.mensaje)
    }

    @Test
    fun crearNuevoServicio_persisteYMuestraMensaje() = runBlocking {
        viewModel.crearNuevoServicio(
            titulo = "Tour Frutillar",
            origenDestino = "Puerto Varas -> Frutillar",
            fecha = "2026-11-20",
            hora = "09:00",
            tipo = "GUIDED_SERVICE",
            pasajeros = 3
        )

        val creado = dao.snapshot().single()
        assertEquals("Tour Frutillar", creado.titulo)
        assertEquals("Puerto Varas -> Frutillar", creado.origenDestino)
        assertEquals(3, creado.pasajeros)
        assertEquals(EstadoServicio.PENDIENTE, creado.estado)
        assertEquals("Servicio creado exitosamente", viewModel.uiState.value.mensaje)
    }

    @Test
    fun crearServicioLocalPersisteAsignacionesYEstadoConfirmadoEnRoom() = runBlocking {
        viewModel.crearNuevoServicio(
            titulo = "Traslado local",
            origenDestino = "Hotel -> Aeropuerto",
            fecha = "20/11/2026",
            hora = "09:00",
            tipo = "TRANSFER",
            pasajeros = 2,
            pickup = "Hotel",
            dropoff = "Aeropuerto",
            vehiculo = "Van QA",
            conductorId = "20",
            guiaId = "12",
            observaciones = "Servicio de prueba",
            confirmarDirecto = true
        )

        val creado = dao.snapshot().single()
        assertTrue(creado.id.isNotBlank())
        assertEquals("2026-11-20", creado.fecha)
        assertEquals("Hotel", creado.pickup)
        assertEquals("Aeropuerto", creado.dropoff)
        assertEquals("Van QA", creado.vehiculo)
        assertEquals("Servicio de prueba", creado.observaciones)
        assertEquals(EstadoServicio.CONFIRMADO, creado.estado)
        assertEquals(listOf("20", "12"), creado.participaciones.map { it.usuarioId })
        assertTrue(creado.participaciones.all { it.estado == EstadoServicio.CONFIRMADO })
        assertEquals(creado, dao.snapshot().single())
    }

    @Test
    fun crearServicioLocalAplicaDefaultsMantieneFechaInvalidaYEvitaAsignacionDuplicada() = runBlocking {
        viewModel.crearNuevoServicio(
            titulo = "Servicio sin datos opcionales",
            origenDestino = "A -> B",
            fecha = "31/13/2026",
            hora = "10:00",
            tipo = "GUIDED_SERVICE",
            pasajeros = 1,
            pickup = " ",
            vehiculo = "",
            conductorId = "20",
            guiaId = "20",
            observaciones = "  Nota  "
        )

        val creado = dao.snapshot().single()
        assertEquals("31/13/2026", creado.fecha)
        assertEquals("", creado.pickup)
        assertEquals("", creado.vehiculo)
        assertEquals("  Nota  ", creado.observaciones)
        assertEquals(EstadoServicio.PENDIENTE, creado.estado)
        assertEquals(listOf("20"), creado.participaciones.map { it.usuarioId })
        assertEquals(EstadoServicio.PENDIENTE, creado.participaciones.single().estado)
    }

    @Test
    fun obtenerServicio_loEncuentraTrasCargarServicios() = runBlocking {
        viewModel.iniciarSesion("admin@linceops.cl")
        dao.guardarServicio(servicioPrueba("777"))

        viewModel.cargarServicios()
        esperar { viewModel.uiState.value.serviciosTotales.any { it.id == "777" } }

        assertEquals("777", viewModel.obtenerServicio("777")?.id)
        assertNull(viewModel.obtenerServicio("000"))
    }

    @Test
    fun filtrosDeServiciosCubrenEstadoFechaOficinaYStatusPL() = runBlocking {
        southbound.servicios = listOf(
            servicioDto(id = 100),
            servicioDto(id = 101).copy(
                fecha = "2026-11-21",
                oficina = OficinaDto(codigo = "PUX"),
                asignacion = AsignacionDto(statusPL = "RQ")
            )
        )
        viewModel.iniciarSesion("driver@linceops.cl")
        esperar { viewModel.uiState.value.serviciosTotales.size == 2 }

        viewModel.filtrarPorFecha("20/11/2026")
        esperar { viewModel.uiState.value.servicios.size == 1 }
        assertEquals("100", viewModel.uiState.value.servicios.single().id)
        assertEquals("2026-11-20", southbound.ultimaConsultaServicios?.fechaDesde)

        viewModel.limpiarFiltros()
        viewModel.filtrarPorOficina("SCL")
        esperar { viewModel.uiState.value.servicios.size == 1 }
        assertEquals("100", viewModel.uiState.value.servicios.single().id)

        viewModel.limpiarFiltros()
        viewModel.filtrarPorStatusPL("CF")
        esperar { viewModel.uiState.value.servicios.size == 1 }
        assertEquals("100", viewModel.uiState.value.servicios.single().id)

        viewModel.limpiarFiltros()
        viewModel.filtrarPorEstado(EstadoServicio.CONFIRMADO)
        esperar { viewModel.uiState.value.servicios.size == 1 }
        assertEquals("100", viewModel.uiState.value.servicios.single().id)
    }

    @Test
    fun cargarServiciosSinUsuarioLimpiaListaYFallbackOfflineMuestraAviso() = runBlocking {
        dao.guardarServicio(servicioPrueba("local"))
        viewModel.cargarServicios()
        assertTrue(viewModel.uiState.value.servicios.isEmpty())
        assertTrue(viewModel.uiState.value.serviciosTotales.isEmpty())
        assertFalse(viewModel.uiState.value.isLoading)

        viewModel.iniciarSesion("driver@linceops.cl")
        southbound.excepcionServicios = IOException("sin red")
        viewModel.cargarServicios()

        esperar {
            viewModel.uiState.value.mensajeRes == R.string.app_modo_offline &&
                viewModel.uiState.value.error == null &&
                // Sin número: el contador en vivo es el recuadro de Marcaje
                viewModel.uiState.value.mensajeArg == null
        }
    }

    @Test
    fun flujoOffline_actualizaContadoresYError() = runBlocking {
        hitoDao.insertarOActualizar(hito("pendiente", EstadoSyncHito.PENDIENTE))
        hitoDao.insertarOActualizar(hito("sincronizando", EstadoSyncHito.SINCRONIZANDO))
        hitoDao.insertarOActualizar(
            hito("error", EstadoSyncHito.ERROR_VALIDACION, "Fuera de geocerca (150m)")
        )

        esperar {
            val estado = viewModel.uiState.value
            estado.hitosPendientesSync == 2 &&
                    estado.sincronizandoOffline &&
                    estado.errorSyncOffline == "Fuera de geocerca (150m)"
        }
    }

    @Test
    fun rollbackOfflineConSesionRefrescaListaDeServicios() = runBlocking {
        southbound.servicios = listOf(servicioDto())
        viewModel.iniciarSesion("driver@linceops.cl")
        esperar { viewModel.uiState.value.serviciosTotales.any { it.id == "100" } }
        val llamadasAntesDelRollback = southbound.llamadasServicios

        hitoDao.insertarOActualizar(hito("rollback", EstadoSyncHito.PENDIENTE))
        esperar { viewModel.uiState.value.hitosPendientesSync == 1 }
        hitoDao.actualizarEstado(
            clave = "rollback",
            estado = EstadoSyncHito.ERROR_VALIDACION,
            intentos = 1,
            error = "Validación de geocerca"
        )

        esperar {
            viewModel.uiState.value.errorSyncOffline == "Validación de geocerca" &&
                    southbound.llamadasServicios > llamadasAntesDelRollback
        }
        assertTrue(viewModel.uiState.value.servicios.any { it.id == "100" })
    }

    @Test
    fun sincronizarAhora_invocaProgramarSync() = runBlocking {
        viewModel.sincronizarAhora()
        assertEquals(1, syncCalls)
    }

    @Test
    fun descartarErrorSync_limpiaErroresDeValidacion() = runBlocking {
        hitoDao.insertarOActualizar(hito("pendiente", EstadoSyncHito.PENDIENTE))
        hitoDao.insertarOActualizar(
            hito("error", EstadoSyncHito.ERROR_VALIDACION, "Fuera de geocerca (150m)")
        )
        esperar { viewModel.uiState.value.errorSyncOffline != null }

        viewModel.descartarErrorSync()

        esperar {
            viewModel.uiState.value.errorSyncOffline == null &&
                    viewModel.uiState.value.hitosPendientesSync == 1
        }
        assertEquals(1, hitoDao.estado.value.size)
        assertEquals("pendiente", hitoDao.estado.value.first().claveIdempotencia)
    }

    @Test
    fun cambiarEstadoServicio_sinSesion_muestraError() = runBlocking {
        viewModel.cambiarEstadoServicio("100", EstadoServicio.CONFIRMADO)

        assertEquals("Primero debes iniciar sesión.", viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.mensaje)
    }

    @Test
    fun accionesEftSinSesionActualizanErrorSinMarcarCarga() = runBlocking {
        viewModel.registrarBitacora("100", "Ruta", "Descripción")
        assertEquals("Primero debes iniciar sesión.", viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isLoading)

        viewModel.actualizarVuelo("100", "10:00", retrasado = false)
        assertEquals("Primero debes iniciar sesión.", viewModel.uiState.value.error)

        viewModel.registrarAvisoCorreo(
            "100", "qa@example.test", "Asunto", "Resumen"
        )
        assertEquals("Primero debes iniciar sesión.", viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.mensaje)
    }

    @Test
    fun cambiarEstadoServicio_conSesionYServicioInexistentePublicaErrorRepository() = runBlocking {
        viewModel.iniciarSesion("driver@linceops.cl")

        viewModel.cambiarEstadoServicio("no-existe", EstadoServicio.CONFIRMADO)

        assertEquals("El servicio no existe.", viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.mensaje)
    }

    @Test
    fun reasignarServicio_sinSesionNoModificaServiciosNiMensajes() = runBlocking {
        dao.guardarServicio(servicioPrueba("100"))

        viewModel.reasignarServicio("100")

        assertEquals(EstadoServicio.PENDIENTE, dao.snapshot().single().estado)
        assertNull(viewModel.uiState.value.mensaje)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun limpiarMensajes_limpiaTodosLosCampos() = runBlocking {
        viewModel.iniciarSesion("credencial-invalida")
        viewModel.filtrarPorFecha("abc")

        assertNotNull(viewModel.uiState.value.errorLogin)
        assertNotNull(viewModel.uiState.value.error)

        viewModel.limpiarMensajes()

        assertNull(viewModel.uiState.value.mensaje)
        assertNull(viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.errorLogin)
    }

    @Test
    fun iniciarSesionBackend_driverCargaDatosGuardaTokenYProgramaPendientes() = runBlocking {
        backend.respuestaLogin = {
            retrofit2.Response.success(AuthResponseDto("jwt-driver", "20", "Driver", "CONDUCTOR"))
        }
        backend.respuestaObtenerMisBloqueos = {
            retrofit2.Response.success(listOf(BloqueoCalendarioDto(1, "2026-11-20", "Libre")))
        }
        backend.respuestaObtenerGeocercas = {
            retrofit2.Response.success(listOf(GeocercaDto(id = 1, puntoReferencia = "Hotel")))
        }
        southbound.servicios = listOf(servicioDto())
        hitoDao.insertarOActualizar(hito("pendiente", EstadoSyncHito.PENDIENTE))

        viewModel.iniciarSesion("driver@linceops.cl", "secreto")

        assertTrue(viewModel.uiState.value.usuarioLogueado is Conductor)
        assertEquals(listOf("100"), viewModel.uiState.value.servicios.map { it.id })
        assertEquals(listOf("20/11/2026"), viewModel.uiState.value.diasBloqueados)
        assertEquals("Hotel", viewModel.uiState.value.geocercas.single().puntoReferencia)
        assertEquals(listOf<String?>("jwt-driver"), tokensGuardados)
        assertEquals(1, syncCalls)
        assertEquals(1, southbound.llamadasServicios)
    }

    @Test
    fun iniciarSesionBackend_adminCargaCoordinacion() = runBlocking {
        backend.respuestaLogin = {
            retrofit2.Response.success(AuthResponseDto("jwt-admin", "A301", "Admin", "ADMINISTRADOR"))
        }
        backend.respuestaObtenerGeocercas = {
            retrofit2.Response.success(listOf(GeocercaDto(id = 7)))
        }
        backend.respuestaObtenerMisBloqueos = {
            retrofit2.Response.success(emptyList())
        }
        southbound.resumen = ResumenDto(totalServicios = 8)
        southbound.guias = listOf(com.example.linceops.network.dto.GuiaDto(id = 12))
        southbound.transportistas = listOf(com.example.linceops.network.dto.TransportistaDto(id = 20))
        backend.respuestaObtenerTodosLosHitos = {
            retrofit2.Response.success(listOf(HitoDto(id = 3)))
        }
        backend.respuestaObtenerTodasLasIncidencias = {
            retrofit2.Response.success(listOf(IncidenciaDto(id = 4)))
        }

        viewModel.iniciarSesion("admin@linceops.cl", "secreto")

        assertEquals("A301", viewModel.uiState.value.usuarioLogueado?.id)
        assertEquals(8, viewModel.uiState.value.resumenOperativo?.totalServicios)
        assertEquals(12, viewModel.uiState.value.guiasSouthbound.single().id)
        assertEquals(20, viewModel.uiState.value.transportistasSouthbound.single().id)
        assertEquals(3L, viewModel.uiState.value.hitosCoordinacion.single().id)
        assertEquals(4L, viewModel.uiState.value.incidenciasCoordinacion.single().id)
        assertEquals(listOf<String?>("jwt-admin"), tokensGuardados)
        assertEquals(1, southbound.llamadasServicios)
    }

    @Test
    fun iniciarSesionBackend_fallidoExponeErrorLogin() = runBlocking {
        backend.respuestaLogin = { com.example.linceops.fakes.respuestaError(401, "Credenciales inválidas") }

        viewModel.iniciarSesion("driver@linceops.cl", "incorrecta")

        assertNull(viewModel.uiState.value.usuarioLogueado)
        assertEquals("Credenciales inválidas", viewModel.uiState.value.errorLogin)
        assertTrue(tokensGuardados.isEmpty())
    }

    @Test
    fun bloquearYDesbloquearFecha_actualizanEstadoYErrores() = runBlocking {
        viewModel.bloquearFecha("21/11/2026", "Descanso")
        assertEquals(listOf("21/11/2026"), viewModel.uiState.value.diasBloqueados)
        assertEquals(
            "Fecha 21/11/2026 bloqueada en el servidor.",
            viewModel.uiState.value.mensaje
        )
        assertNull(viewModel.uiState.value.error)

        viewModel.desbloquearFecha("21/11/2026")
        assertTrue(viewModel.uiState.value.diasBloqueados.isEmpty())
        assertEquals(
            "Fecha 21/11/2026 desbloqueada en el servidor.",
            viewModel.uiState.value.mensaje
        )

        backend.respuestaBloquearFecha = { com.example.linceops.fakes.respuestaError(400, "Fecha ocupada") }
        viewModel.bloquearFecha("22/11/2026")
        assertEquals("Fecha ocupada", viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.mensaje)

        backend.respuestaDesbloquearFecha = { com.example.linceops.fakes.respuestaError(404, "No existe") }
        viewModel.desbloquearFecha("21/11/2026")
        assertEquals("No existe", viewModel.uiState.value.error)
    }

    @Test
    fun cargarBloqueosGeocercasYCoordinacion() = runBlocking {
        backend.respuestaObtenerMisBloqueos = {
            retrofit2.Response.success(
                listOf(
                    BloqueoCalendarioDto(1, "2026-11-20", "A"),
                    BloqueoCalendarioDto(2, null, "B")
                )
            )
        }
        backend.respuestaObtenerGeocercas = {
            retrofit2.Response.success(listOf(GeocercaDto(id = 5)))
        }
        southbound.resumen = ResumenDto(totalServicios = 2)
        backend.respuestaObtenerTodosLosHitos = {
            retrofit2.Response.success(listOf(HitoDto(id = 6)))
        }
        backend.respuestaObtenerTodasLasIncidencias = {
            retrofit2.Response.success(listOf(IncidenciaDto(id = 7)))
        }

        viewModel.iniciarSesion("admin@linceops.cl")
        viewModel.cargarBloqueos()
        viewModel.cargarGeocercas()
        viewModel.cargarDatosCoordinacion()

        assertEquals(listOf("20/11/2026"), viewModel.uiState.value.diasBloqueados)
        assertEquals(5L, viewModel.uiState.value.geocercas.single().id)
        assertEquals(2, viewModel.uiState.value.resumenOperativo?.totalServicios)
        assertEquals(6L, viewModel.uiState.value.hitosCoordinacion.single().id)
        assertEquals(7L, viewModel.uiState.value.incidenciasCoordinacion.single().id)
    }

    @Test
    fun cargarBloqueosYGeocercasManejaDatosMalformadosYFallos() = runBlocking {
        viewModel.cargarBloqueos()
        assertTrue(viewModel.uiState.value.diasBloqueados.isEmpty())

        viewModel.iniciarSesion("admin@linceops.cl")
        backend.respuestaObtenerMisBloqueos = {
            retrofit2.Response.success(
                listOf(BloqueoCalendarioDto(1, "fecha-malformada", "x"))
            )
        }
        viewModel.cargarBloqueos()
        assertEquals(listOf("fecha-malformada"), viewModel.uiState.value.diasBloqueados)

        backend.respuestaObtenerGeocercas = { com.example.linceops.fakes.respuestaError(500) }
        viewModel.cargarGeocercas()
        assertTrue(viewModel.uiState.value.geocercas.isEmpty())

        backend.respuestaObtenerMisBloqueos = { throw IOException("offline") }
        viewModel.cargarBloqueos()
        assertEquals(listOf("fecha-malformada"), viewModel.uiState.value.diasBloqueados)
    }

    @Test
    fun cargarDatosCoordinacionConErroresNoReemplazaEstado() = runBlocking {
        southbound.codigoResumen = 500
        southbound.codigoGuias = 500
        southbound.codigoTransportistas = 500
        backend.respuestaObtenerTodosLosHitos = { com.example.linceops.fakes.respuestaError(500) }
        backend.respuestaObtenerTodasLasIncidencias = { throw IOException("offline") }

        viewModel.cargarDatosCoordinacion()

        assertNull(viewModel.uiState.value.resumenOperativo)
        assertTrue(viewModel.uiState.value.guiasSouthbound.isEmpty())
        assertTrue(viewModel.uiState.value.transportistasSouthbound.isEmpty())
        assertTrue(viewModel.uiState.value.hitosCoordinacion.isEmpty())
        assertTrue(viewModel.uiState.value.incidenciasCoordinacion.isEmpty())
    }

    @Test
    fun refrescarDetalleActualizaServiciosEnEstado() = runBlocking {
        dao.guardarServicio(servicioAsignado())
        viewModel.iniciarSesion("driver@linceops.cl")
        assertEquals("100", viewModel.uiState.value.servicios.single().id)

        southbound.detalleServicio = servicioDto()
        viewModel.refrescarDetalleServicio("100")

        assertEquals("Detalle remoto 100", viewModel.uiState.value.servicios.single().titulo)
        assertEquals("Detalle remoto 100", viewModel.uiState.value.serviciosTotales.single().titulo)
    }

    @Test
    fun confirmarYRechazarServicioActualizanMensajeOnline() = runBlocking {
        dao.guardarServicio(servicioAsignado())
        viewModel.iniciarSesion("driver@linceops.cl")

        viewModel.confirmarServicio("100")
        assertEquals(EstadoServicio.CONFIRMADO, dao.snapshot().single().participaciones.single().estado)
        assertEquals("CONFIRMADO", backend.llamadasConfirmacion.last().estado)

        dao.guardarServicio(servicioAsignado(id = "101"))
        viewModel.cargarServicios()
        viewModel.rechazarServicio("101", "No puedo")
        assertEquals(EstadoServicio.RECHAZADO, dao.snapshot().first { it.id == "101" }.participaciones.single().estado)
        assertEquals("RECHAZADO", backend.llamadasConfirmacion.last().estado)
    }

    @Test
    fun registrarCheckInYCheckOutOnlineNoProgramaSync() = runBlocking {
        dao.guardarServicio(servicioAsignado(estado = EstadoServicio.CONFIRMADO))
        viewModel.iniciarSesion("driver@linceops.cl")

        viewModel.registrarCheckIn("100", -41.47, -72.94)
        assertEquals(R.string.marcaje_estado_sincronizado, viewModel.uiState.value.mensajeRes)
        assertEquals("CHECK_IN", backend.llamadasMarcaje.last().tipo)
        assertEquals(EstadoServicio.EN_CURSO, dao.snapshot().single().participaciones.single().estado)
        assertEquals(0, syncCalls)

        dao.guardarServicio(
            servicioAsignado(
                estado = EstadoServicio.EN_CURSO,
                checkIn = Marcaje(1_000L, -41.47, -72.94)
            )
        )
        viewModel.cargarServicios()
        viewModel.registrarCheckOut("100", -41.47, -72.94)
        assertEquals("CHECK_OUT", backend.llamadasMarcaje.last().tipo)
        assertEquals(0, syncCalls)
    }

    @Test
    fun registrarCheckInOfflineEncolaYProgramaSync() = runBlocking {
        dao.guardarServicio(servicioAsignado(estado = EstadoServicio.CONFIRMADO))
        backend.respuestaRegistrarMarcaje = { _, _, _, _ ->
            com.example.linceops.fakes.respuestaError(500)
        }
        viewModel.iniciarSesion("driver@linceops.cl")

        viewModel.registrarCheckIn("100", -41.47, -72.94)

        assertEquals(R.string.marcaje_estado_cola, viewModel.uiState.value.mensajeRes)
        assertEquals(1, syncCalls)
        assertEquals("100_20_CHECK_IN", hitoDao.estado.value.single().claveIdempotencia)
        assertEquals(EstadoServicio.EN_CURSO, dao.snapshot().single().participaciones.single().estado)
    }

    @Test
    fun registrarCheckIn_fueraDeGeocerca_muestraTextoTraducido() = runBlocking {
        dao.guardarServicio(servicioAsignado(estado = EstadoServicio.CONFIRMADO))
        backend.respuestaRegistrarMarcaje = { _, _, _, _ ->
            com.example.linceops.fakes.respuestaError(
                400,
                "Estás fuera de la geocerca permitida.",
                codigoError = "FUERA_DE_GEOCERCA"
            )
        }
        viewModel.iniciarSesion("driver@linceops.cl")

        viewModel.registrarCheckIn("100", -41.47, -72.94)

        assertEquals(R.string.marcaje_rechazo_geocerca, viewModel.uiState.value.errorRes)
        assertNull(viewModel.uiState.value.error)
        assertEquals(0, syncCalls)
    }

    @Test
    fun registrarCheckOutOfflineEncolaYProgramaSync() = runBlocking {
        dao.guardarServicio(
            servicioAsignado(
                estado = EstadoServicio.EN_CURSO,
                checkIn = Marcaje(1_000L, -41.47, -72.94)
            )
        )
        backend.respuestaRegistrarMarcaje = { _, _, _, _ ->
            com.example.linceops.fakes.respuestaError(500)
        }
        viewModel.iniciarSesion("driver@linceops.cl")

        viewModel.registrarCheckOut("100", -41.47, -72.94)

        assertEquals(R.string.marcaje_estado_cola, viewModel.uiState.value.mensajeRes)
        assertEquals(1, syncCalls)
        assertEquals("100_20_CHECK_OUT", hitoDao.estado.value.single().claveIdempotencia)
        assertEquals(EstadoServicio.FINALIZADO, dao.snapshot().single().participaciones.single().estado)
    }

    @Test
    fun checkOutConInforme_guardaInformeEnBitacoraYFinaliza() = runBlocking {
        dao.guardarServicio(
            servicioAsignado(
                estado = EstadoServicio.EN_CURSO,
                checkIn = Marcaje(1_000L, -41.47, -72.94)
            )
        )
        viewModel.iniciarSesion("driver@linceops.cl")

        viewModel.registrarCheckOutConInforme("100", -41.47, -72.94, "Viaje sin incidentes.")

        val guardado = dao.snapshot().single()
        val informe = guardado.bitacoras.single()
        assertEquals(InformeCierre.CATEGORIA, informe.categoria)
        assertEquals("Viaje sin incidentes.", informe.descripcion)
        assertEquals(EstadoServicio.FINALIZADO, guardado.participaciones.single().estado)
        assertEquals("CHECK_OUT", backend.llamadasMarcaje.last().tipo)
    }

    @Test
    fun checkOutConInforme_rechazadoPorServidor_conservaElInforme() = runBlocking {
        dao.guardarServicio(
            servicioAsignado(
                estado = EstadoServicio.EN_CURSO,
                checkIn = Marcaje(1_000L, -41.47, -72.94)
            )
        )
        backend.respuestaRegistrarMarcaje = { _, _, _, _ ->
            com.example.linceops.fakes.respuestaError(
                400,
                "Estás fuera de la geocerca permitida.",
                codigoError = "FUERA_DE_GEOCERCA"
            )
        }
        viewModel.iniciarSesion("driver@linceops.cl")

        viewModel.registrarCheckOutConInforme("100", -41.47, -72.94, "Viaje sin incidentes.")

        val guardado = dao.snapshot().single()
        assertEquals(InformeCierre.CATEGORIA, guardado.bitacoras.single().categoria)
        assertEquals(EstadoServicio.EN_CURSO, guardado.participaciones.single().estado)
        assertEquals(R.string.marcaje_rechazo_geocerca, viewModel.uiState.value.errorRes)
    }

    @Test
    fun reasignarServicioActualizaMensajeEstadoYError() = runBlocking {
        dao.guardarServicio(servicioAsignado(estado = EstadoServicio.RECHAZADO))
        viewModel.iniciarSesion("admin@linceops.cl")

        viewModel.reasignarServicio("100")
        assertEquals(EstadoServicio.CONFIRMADO, dao.snapshot().single().estado)

        viewModel.reasignarServicio("999")
        assertEquals("El servicio no existe.", viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.mensaje)
    }

    @Test
    fun accionesEftActualizanHistorialRoomYUiStateEnExitoYError() = runBlocking {
        dao.guardarServicio(
            servicioAsignado(estado = EstadoServicio.CONFIRMADO).copy(
                infoVuelo = InfoVuelo(
                    codigoVuelo = "LA-123",
                    horaOriginal = "09:00"
                )
            )
        )
        viewModel.iniciarSesion("driver@linceops.cl")

        viewModel.registrarBitacora(
            servicioId = "100",
            categoria = "Ruta",
            descripcion = "Grupo embarcado"
        )
        assertEquals("Bitácora registrada localmente.", viewModel.uiState.value.mensaje)
        assertNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(
            "Grupo embarcado",
            viewModel.obtenerServicio("100")?.bitacoras?.single()?.descripcion
        )

        viewModel.registrarBitacora("100", " ", "Descripción vacía")
        assertEquals(
            "La categoría y la descripción de la bitácora son obligatorias.",
            viewModel.uiState.value.error
        )
        assertNull(viewModel.uiState.value.mensaje)
        assertEquals(1, viewModel.obtenerServicio("100")?.bitacoras?.size)

        viewModel.actualizarVuelo(
            servicioId = "100",
            horaActualizada = "10:45",
            retrasado = true,
            motivoRetraso = "Clima"
        )
        assertEquals("Información de vuelo actualizada localmente.", viewModel.uiState.value.mensaje)
        assertEquals("10:45", viewModel.obtenerServicio("100")?.infoVuelo?.horaActualizada)
        assertEquals("Clima", viewModel.obtenerServicio("100")?.infoVuelo?.motivoRetraso)

        viewModel.actualizarVuelo("100", "11:00", retrasado = false)
        assertEquals("LA-123", viewModel.obtenerServicio("100")?.infoVuelo?.codigoVuelo)
        assertEquals("11:00", viewModel.obtenerServicio("100")?.infoVuelo?.horaActualizada)
        assertNull(viewModel.obtenerServicio("100")?.infoVuelo?.motivoRetraso)

        viewModel.actualizarVuelo(
            servicioId = "100",
            horaActualizada = "11:00",
            retrasado = true,
            motivoRetraso = " "
        )
        assertEquals("Indica el motivo del retraso del vuelo.", viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.mensaje)
        assertEquals("11:00", viewModel.obtenerServicio("100")?.infoVuelo?.horaActualizada)

        viewModel.registrarAvisoCorreo(
            servicioId = "100",
            destinatarioFicticio = "pasajero@example.test",
            asunto = "Vuelo actualizado",
            resumen = "Nuevo horario 10:45"
        )
        assertEquals("Aviso de correo registrado localmente.", viewModel.uiState.value.mensaje)
        assertEquals(
            "pasajero@example.test",
            viewModel.obtenerServicio("100")?.avisosCorreo?.single()?.destinatarioFicticio
        )

        viewModel.registrarAvisoCorreo("100", "destinatario-inválido", "Asunto", "Resumen")
        assertEquals(
            "El destinatario del aviso debe tener formato de correo válido.",
            viewModel.uiState.value.error
        )
        assertNull(viewModel.uiState.value.mensaje)
        assertEquals(1, viewModel.obtenerServicio("100")?.avisosCorreo?.size)
    }

    @Test
    fun operacionEftAgregaServicioActualizadoATotalesSiNoEstabaEnMemoria() = runBlocking {
        viewModel.iniciarSesion("admin@linceops.cl")
        assertTrue(viewModel.uiState.value.serviciosTotales.isEmpty())
        dao.guardarServicio(
            servicioPrueba("local-no-cargado").copy(
                infoVuelo = InfoVuelo("LA-500", "09:00")
            )
        )

        viewModel.actualizarVuelo(
            servicioId = "local-no-cargado",
            horaActualizada = "09:45",
            retrasado = false
        )

        assertEquals(
            "Información de vuelo actualizada localmente.",
            viewModel.uiState.value.mensaje
        )
        assertEquals("local-no-cargado", viewModel.uiState.value.serviciosTotales.single().id)
        assertEquals("09:45", viewModel.obtenerServicio("local-no-cargado")?.infoVuelo?.horaActualizada)
        assertTrue(viewModel.uiState.value.servicios.isEmpty())
    }
}
