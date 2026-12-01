package com.example.linceops.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.linceops.model.Servicio
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Construye y dispara correos nativos de aviso operativo hacia coordinación
 * mediante [Intent.ACTION_SENDTO] sin exponer credenciales ni datos sensibles.
 */
object EmailAvisoHelper {

    const val DESTINATARIO_COORDINACION = "coordinacion.demo@linceops.test"

    data class DatosAvisoOperativo(
        val referenciaServicio: String,
        val tituloServicio: String = "",
        val fechaServicio: String = "",
        val horaProgramada: String = "",
        val pickup: String = "",
        val oficina: String = "",
        val codigoVuelo: String,
        val estadoVuelo: String = "En horario",
        val horaNuevaORetraso: String,
        val ultimoReporteBitacora: String
    )

    sealed class ResultadoEnvio {
        data object Iniciado : ResultadoEnvio()
        data class SinClienteCorreo(val mensaje: String) : ResultadoEnvio()
    }

    /**
     * Construye [DatosAvisoOperativo] directamente desde un [Servicio] del dominio
     * combinándolo con los datos operativos de vuelo y bitácora.
     */
    fun crearDatosDesdeServicio(
        servicio: Servicio,
        codigoVuelo: String,
        horaNuevaORetraso: String,
        ultimoReporteBitacora: String,
        estadoVuelo: String = "En horario"
    ): DatosAvisoOperativo {
        val referencia = servicio.reservaId.ifBlank { servicio.id }
        val bitacoraEfectiva = ultimoReporteBitacora.ifBlank {
            servicio.observaciones.ifBlank { "Sin reportes registrados en bitácora" }
        }
        return DatosAvisoOperativo(
            referenciaServicio = referencia,
            tituloServicio = servicio.titulo,
            fechaServicio = servicio.fecha,
            horaProgramada = servicio.hora,
            pickup = servicio.pickup,
            oficina = "${servicio.oficina.name} (${servicio.oficina.nombre})",
            codigoVuelo = codigoVuelo,
            estadoVuelo = estadoVuelo,
            horaNuevaORetraso = horaNuevaORetraso,
            ultimoReporteBitacora = bitacoraEfectiva
        )
    }

    /**
     * Genera un asunto estructurado con la referencia del servicio, código de vuelo
     * y novedad horaria/retraso.
     */
    fun construirAsunto(datos: DatosAvisoOperativo): String {
        val ref = datos.referenciaServicio.trim().ifEmpty { "SIN-REF" }
        val vuelo = datos.codigoVuelo.trim().ifEmpty { "SIN-VUELO" }
        val novedad = datos.horaNuevaORetraso.trim().ifEmpty { "Actualización operativa" }
        return "[LinceOPS] Aviso Servicio $ref | Vuelo $vuelo | $novedad"
    }

    /**
     * Genera el cuerpo estructurado del correo operativo con todos los antecedentes
     * requeridos para coordinación.
     */
    fun construirCuerpo(datos: DatosAvisoOperativo): String {
        val ref = datos.referenciaServicio.trim().ifEmpty { "No especificada" }
        val vuelo = datos.codigoVuelo.trim().ifEmpty { "No informado" }
        val estado = datos.estadoVuelo.trim().ifEmpty { "Sin información" }
        val horaNueva = datos.horaNuevaORetraso.trim().ifEmpty { "Sin cambios reportados" }
        val bitacora = datos.ultimoReporteBitacora.trim().ifEmpty { "Sin reporte en bitácora" }

        return buildString {
            appendLine("Estimado equipo de Coordinación,")
            appendLine()
            appendLine("Se informa actualización operativa del siguiente servicio:")
            appendLine()
            appendLine("=== DETALLE DEL SERVICIO ===")
            appendLine("Referencia: $ref")
            if (datos.tituloServicio.isNotBlank()) {
                appendLine("Servicio: ${datos.tituloServicio.trim()}")
            }
            if (datos.oficina.isNotBlank()) {
                appendLine("Oficina: ${datos.oficina.trim()}")
            }
            if (datos.fechaServicio.isNotBlank() || datos.horaProgramada.isNotBlank()) {
                val fechaHora = listOf(datos.fechaServicio.trim(), datos.horaProgramada.trim())
                    .filter { it.isNotEmpty() }
                    .joinToString(" ")
                appendLine("Programación original: $fechaHora")
            }
            if (datos.pickup.isNotBlank()) {
                appendLine("Punto de encuentro (Pickup): ${datos.pickup.trim()}")
            }
            appendLine()
            appendLine("=== ESTADO DE VUELO Y HORARIO ===")
            appendLine("Código de vuelo: $vuelo")
            appendLine("Estado del vuelo: $estado")
            appendLine("Hora nueva / Retraso: $horaNueva")
            appendLine()
            appendLine("=== ÚLTIMO REPORTE DE BITÁCORA ===")
            appendLine(bitacora)
            appendLine()
            append("Enviado desde LinceOPS.")
        }
    }

    /**
     * Construye la cadena URI `mailto:` codificada en UTF-8 para [Intent.ACTION_SENDTO].
     * Implementado con [URLEncoder] para permitir pruebas unitarias puras en JVM.
     */
    fun construirMailtoUriString(
        datos: DatosAvisoOperativo,
        destinatario: String = DESTINATARIO_COORDINACION
    ): String {
        val asuntoCodificado = codificarComponenteUri(construirAsunto(datos))
        val cuerpoCodificado = codificarComponenteUri(construirCuerpo(datos))
        return "mailto:$destinatario?subject=$asuntoCodificado&body=$cuerpoCodificado"
    }

    /**
     * Construye el [Intent] nativo [Intent.ACTION_SENDTO] listo para lanzar.
     */
    fun crearIntentCorreo(
        datos: DatosAvisoOperativo,
        destinatario: String = DESTINATARIO_COORDINACION
    ): Intent {
        val mailtoUri = Uri.parse(construirMailtoUriString(datos, destinatario))
        return Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(destinatario))
            putExtra(Intent.EXTRA_SUBJECT, construirAsunto(datos))
            putExtra(Intent.EXTRA_TEXT, construirCuerpo(datos))
        }
    }

    /**
     * Abre el cliente de correo nativo del dispositivo manejando de forma segura
     * [ActivityNotFoundException] cuando no existe una app de correo instalada.
     */
    fun enviarAvisoOperativo(
        context: Context,
        datos: DatosAvisoOperativo,
        destinatario: String = DESTINATARIO_COORDINACION
    ): ResultadoEnvio {
        val intent = crearIntentCorreo(datos, destinatario)
        if (LocaleHelper.buscarActivity(context) == null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            ResultadoEnvio.Iniciado
        } catch (_: ActivityNotFoundException) {
            ResultadoEnvio.SinClienteCorreo(
                "No se encontró una aplicación de correo instalada en el dispositivo."
            )
        }
    }

    /**
     * Sobrecarga directa para invocar desde pantallas que trabajan con [Servicio].
     */
    fun enviarAvisoServicio(
        context: Context,
        servicio: Servicio,
        codigoVuelo: String,
        horaNuevaORetraso: String,
        ultimoReporteBitacora: String,
        estadoVuelo: String = "En horario",
        destinatario: String = DESTINATARIO_COORDINACION
    ): ResultadoEnvio {
        val datos = crearDatosDesdeServicio(
            servicio = servicio,
            codigoVuelo = codigoVuelo,
            horaNuevaORetraso = horaNuevaORetraso,
            ultimoReporteBitacora = ultimoReporteBitacora,
            estadoVuelo = estadoVuelo
        )
        return enviarAvisoOperativo(context, datos, destinatario)
    }

    private fun codificarComponenteUri(valor: String): String =
        URLEncoder.encode(valor, StandardCharsets.UTF_8.name()).replace("+", "%20")
}