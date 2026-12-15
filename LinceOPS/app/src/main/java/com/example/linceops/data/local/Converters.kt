package com.example.linceops.data.local

import androidx.room.TypeConverter
import com.example.linceops.model.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.google.gson.JsonElement
import com.google.gson.JsonParser
class Converters {
    private val gson = Gson()

    @TypeConverter fun fromEstadoServicio(value: EstadoServicio): String = value.name
    @TypeConverter fun toEstadoServicio(value: String): EstadoServicio = enumValueOf(value)

    @TypeConverter fun fromCodigoOficina(value: CodigoOficina): String = value.name
    @TypeConverter fun toCodigoOficina(value: String): CodigoOficina = CodigoOficina.fromApi(value)

    @TypeConverter fun fromTipoServicio(value: TipoServicio): String = value.name
    @TypeConverter fun toTipoServicio(value: String): TipoServicio = TipoServicio.fromApi(value)

    @TypeConverter fun fromCodigoSrv(value: CodigoSrv): String = value.name
    @TypeConverter fun toCodigoSrv(value: String): CodigoSrv = CodigoSrv.fromApi(value)

    @TypeConverter fun fromEstadoTourplan(value: EstadoTourplan): String = value.name
    @TypeConverter fun toEstadoTourplan(value: String): EstadoTourplan = EstadoTourplan.fromApi(value)

    @TypeConverter fun fromStatusPL(value: StatusPL?): String? = value?.name
    @TypeConverter fun toStatusPL(value: String?): StatusPL? = StatusPL.fromApi(value)

    @TypeConverter fun fromCodigoIdioma(value: CodigoIdioma?): String? = value?.name
    @TypeConverter fun toCodigoIdioma(value: String?): CodigoIdioma? = CodigoIdioma.fromApi(value)

    @TypeConverter fun fromTipoVehiculo(value: TipoVehiculo?): String? = value?.name
    @TypeConverter fun toTipoVehiculo(value: String?): TipoVehiculo? = TipoVehiculo.fromApi(value)

    @TypeConverter fun fromStringList(value: List<String>): String = gson.toJson(value)
    @TypeConverter fun toStringList(value: String): List<String> {
        val type = object : TypeToken<List<String>>() {}.type
        return gson.fromJson(value, type)
    }

    @TypeConverter fun fromPasajeroList(value: List<Pasajero>): String = gson.toJson(value)
    @TypeConverter fun toPasajeroList(value: String): List<Pasajero> {
        val type = object : TypeToken<List<Pasajero>>() {}.type
        return gson.fromJson(marcarDemoSiFalta(JsonParser.parseString(value)), type)
    }

    @TypeConverter fun fromParticipacionList(value: List<ParticipacionServicio>): String = gson.toJson(value)
    @TypeConverter fun toParticipacionList(value: String): List<ParticipacionServicio> {
        val type = object : TypeToken<List<ParticipacionServicio>>() {}.type
        return gson.fromJson(value, type)
    }

    @TypeConverter fun fromBitacoraList(value: List<RegistroBitacora>): String = gson.toJson(value)
    @TypeConverter fun toBitacoraList(value: String?): List<RegistroBitacora> {
        if (value.isNullOrBlank()) return emptyList()
        val type = object : TypeToken<List<RegistroBitacora>>() {}.type
        return gson.fromJson(value, type) ?: emptyList()
    }

    @TypeConverter fun fromInfoVuelo(value: InfoVuelo?): String? = value?.let { gson.toJson(it) }
    @TypeConverter fun toInfoVuelo(value: String?): InfoVuelo? {
        if (value.isNullOrBlank()) return null
        return gson.fromJson(marcarDemoSiFalta(JsonParser.parseString(value)), InfoVuelo::class.java)
    }

    @TypeConverter fun fromAvisoCorreoList(value: List<RegistroAvisoCorreo>): String = gson.toJson(value)
    @TypeConverter fun toAvisoCorreoList(value: String?): List<RegistroAvisoCorreo> {
        if (value.isNullOrBlank()) return emptyList()
        val type = object : TypeToken<List<RegistroAvisoCorreo>>() {}.type
        return gson.fromJson(value, type) ?: emptyList()
    }

    /**
     * Gson no usa los valores por defecto de Kotlin: si el JSON guardado antes de
     * existir `esDemo` no trae el campo, quedaría en false. Esos datos solo pudo
     * generarlos la app (Southbound no envía nombres), así que se marcan como demo.
     */
    private fun marcarDemoSiFalta(elemento: JsonElement): JsonElement {
        when {
            elemento.isJsonArray -> elemento.asJsonArray.forEach { marcarDemoSiFalta(it) }
            elemento.isJsonObject -> {
                val objeto = elemento.asJsonObject
                if (!objeto.has(CAMPO_DEMO)) objeto.addProperty(CAMPO_DEMO, true)
            }
        }
        return elemento
    }

    private companion object {
        const val CAMPO_DEMO = "esDemo"
    }
}