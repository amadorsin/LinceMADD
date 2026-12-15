package com.example.linceops

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Compara values/strings.xml (ES) con values-en/strings.xml (EN).
 * Si alguien agrega una clave solo en un idioma, este test falla y dice cuál falta.
 */
class StringsParidadTest {

    // Gradle corre los tests con el módulo app como carpeta de trabajo;
    // Android Studio a veces usa la raíz del proyecto. Se prueban ambas.
    private fun archivo(carpetaValues: String): File {
        val candidatos = listOf(
            "src/main/res/$carpetaValues/strings.xml",
            "app/src/main/res/$carpetaValues/strings.xml",
            "LinceOPS/app/src/main/res/$carpetaValues/strings.xml"
        ).map(::File)
        return candidatos.firstOrNull { it.exists() }
            ?: error("No se encontró $carpetaValues/strings.xml (carpeta actual: ${File(".").absolutePath})")
    }

    private val patronClave = Regex("""<(?:string|plurals|string-array)\s+name="([^"]+)"""")
    private val patronTexto = Regex("""<string\s+name="([^"]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
    private val patronFormato = Regex("""%(\d+\$)?[sdf]|%(\d+\$)?\.\d+f""")

    private fun claves(carpeta: String): List<String> =
        patronClave.findAll(archivo(carpeta).readText()).map { it.groupValues[1] }.toList()

    private fun textos(carpeta: String): Map<String, String> =
        patronTexto.findAll(archivo(carpeta).readText()).associate { it.groupValues[1] to it.groupValues[2] }

    @Test
    fun mismasClavesEnEspanolEIngles() {
        val es = claves("values").toSet()
        val en = claves("values-en").toSet()
        assertEquals("Claves que faltan en values-en", emptySet<String>(), es - en)
        assertEquals("Claves que faltan en values (ES)", emptySet<String>(), en - es)
    }

    @Test
    fun sinClavesDuplicadas() {
        listOf("values", "values-en").forEach { carpeta ->
            val duplicadas = claves(carpeta).groupingBy { it }.eachCount().filterValues { it > 1 }.keys
            assertEquals("Claves duplicadas en $carpeta", emptySet<String>(), duplicadas)
        }
    }

    @Test
    fun mismosParametrosDeFormato() {
        // Si ES tiene %1$s y EN no, getString(...) falla o muestra mal el dato
        val es = textos("values")
        val en = textos("values-en")
        val distintos = es.keys.intersect(en.keys).filter { clave ->
            patronFormato.findAll(es.getValue(clave)).map { it.value }.sorted().toList() !=
                patronFormato.findAll(en.getValue(clave)).map { it.value }.sorted().toList()
        }
        assertEquals("Parámetros %1\$s/%1\$d distintos entre ES y EN", emptyList<String>(), distintos)
    }

    @Test
    fun inglesSinTextoEnEspanol() {
        // Excepción: el selector de idioma muestra "Español" en su propio idioma
        val permitidas = setOf("perfil_idioma_es")
        val conEspanol = textos("values-en")
            .filterKeys { it !in permitidas }
            .filterValues { Regex("[ñÑáéíóúÁÉÍÓÚ¿¡]").containsMatchIn(it) }
            .keys
        assertTrue("Textos en español dentro de values-en: $conEspanol", conEspanol.isEmpty())
    }
}
