package com.example.linceops.model

/** [nombre] es el nombre propio de la ciudad: no se traduce (igual en ES y EN). */
enum class CodigoOficina(val nombre: String) {
    SCL("Santiago"),
    PUX("Puerto Varas"),
    PUQ("Punta Arenas");

    companion object {
        fun fromApi(valor: String?): CodigoOficina =
            entries.firstOrNull { it.name.equals(valor, ignoreCase = true) } ?: SCL
    }
}

/**
 * Solo códigos: el nombre visible ("Español" / "Spanish") lo pone la pantalla con
 * nombreIdioma() y strings.xml, según el idioma del teléfono.
 */
enum class CodigoIdioma {
    ES,
    EN,
    PT,
    DE,
    FR;

    companion object {
        fun fromApi(valor: String?): CodigoIdioma? =
            entries.firstOrNull { it.name.equals(valor, ignoreCase = true) }

        /**
         * Nombres en español que guardaban las versiones anteriores en Pasajero.idioma.
         * Se usan solo para LEER datos antiguos de Room, nunca para mostrar.
         */
        private val NOMBRES_ANTIGUOS = mapOf(
            "español" to ES, "espanol" to ES,
            "inglés" to EN, "ingles" to EN,
            "portugués" to PT, "portugues" to PT,
            "alemán" to DE, "aleman" to DE,
            "francés" to FR, "frances" to FR
        )

        /**
         * Lee el idioma guardado de un pasajero: hoy es el código ("EN"); en datos
         * antiguos puede ser el nombre en español ("Inglés"). Devuelve null si no se reconoce.
         */
        fun desdeGuardado(valor: String?): CodigoIdioma? {
            val limpio = valor?.trim() ?: return null
            return fromApi(limpio) ?: NOMBRES_ANTIGUOS[limpio.lowercase()]
        }
    }
}

/** El nombre visible lo resuelve nombreTipo() con strings.xml. */
enum class TipoServicio(val srv: CodigoSrv) {
    TRANSFER(CodigoSrv.TR),
    GUIDED_SERVICE(CodigoSrv.GS),
    EXCURSION(CodigoSrv.EX);

    companion object {
        fun fromApi(valor: String?): TipoServicio =
            entries.firstOrNull { it.name.equals(valor, ignoreCase = true) } ?: TRANSFER
    }
}

enum class CodigoSrv {
    TR,
    GS,
    EX;

    companion object {
        fun fromApi(valor: String?): CodigoSrv =
            entries.firstOrNull { it.name.equals(valor, ignoreCase = true) } ?: TR
    }
}

/** SrvStatus y BkgStatus en Tourplan */
enum class EstadoTourplan {
    CF, // Confirmado
    RQ, // En solicitud
    WL, // Lista de espera
    XX; // Cancelado

    companion object {
        fun fromApi(valor: String?): EstadoTourplan =
            entries.firstOrNull { it.name.equals(valor, ignoreCase = true) } ?: RQ
    }
}

/** StatusPL de asignación del staff en Southbound */
enum class StatusPL {
    CF, // Confirmado
    RQ, // En solicitud
    DL, // Eliminado
    CX; // Cancelado

    companion object {
        fun fromApi(valor: String?): StatusPL? =
            entries.firstOrNull { it.name.equals(valor, ignoreCase = true) }
    }
}

/** El nombre visible lo resuelve nombreTipoVehiculo() con strings.xml. */
enum class TipoVehiculo {
    SEDAN,
    VAN,
    MINIBUS,
    BUS;

    companion object {
        fun fromApi(valor: String?): TipoVehiculo? =
            entries.firstOrNull { it.name.equals(valor, ignoreCase = true) }
    }
}