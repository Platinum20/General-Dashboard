package com.platinum20.dashboard

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Il controllo automatico delle regole (revisione congrua 69): cerca nel codice i pezzi che le regole di Canvas
 * vietano e fa fallire la build se ne trova uno. Ogni pezzo ha il suo sostituto Canvas.
 */
class RegoleCanvasTest {
    private val forbidden = listOf(
        Regex("""\bLinearProgressIndicator\(""") to "ProgressLine",
        Regex("""\bCircularProgressIndicator\(""") to "LoadingPulse o PlaceholderList",
        Regex("""(?<![A-Za-z])Switch\(""") to "CanvasSwitch",
        Regex("""(?<![A-Za-z])Checkbox\(""") to "CanvasCheck",
        Regex("""\bRadioButton\(""") to "chip delle bolle",
        Regex("""\bElevatedCard\(""") to "CanvasCard",
        Regex("""\bFloatingActionButton\(""") to "il + della barra",
        Regex("""\bSnackbarHost\(""") to "CaptureFeedback.tell",
        Regex("""Text\("OK"\)""") to "Fatto",
        Regex("""Text\("Salva"\)""") to "Fatto o il verbo vero",
    )

    private fun sources(): List<File> {
        val roots = listOf(File("src/main/java"), File("app/src/main/java"))
        val root = roots.firstOrNull { it.isDirectory } ?: return emptyList()
        return root.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
    }

    @Test
    fun nessunPezzoVietato() {
        val files = sources()
        assertTrue("sorgenti non trovati", files.isNotEmpty())
        val hits = files.flatMap { f ->
            f.readLines().mapIndexedNotNull { i, line ->
                val code = line.substringBefore("//").trim()
                if (code.startsWith("*") || code.startsWith("/*") || code.startsWith("import ")) return@mapIndexedNotNull null
                forbidden.firstOrNull { it.first.containsMatchIn(code) }?.let { "${f.name}:${i + 1} → usa ${it.second}" }
            }
        }
        assertTrue("Pezzi fuori regola:\n" + hits.joinToString("\n"), hits.isEmpty())
    }
}
