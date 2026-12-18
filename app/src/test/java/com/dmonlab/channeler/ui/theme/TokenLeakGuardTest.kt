package com.dmonlab.channeler.ui.theme

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guard that keeps literal colour values and remote font loading out of screens and
 * shared components. Token files and a small set of media/vector/captcha exceptions are
 * allow-listed.
 */
class TokenLeakGuardTest {

    private val literalColorRegex = Regex("""Color\(0x[0-9A-Fa-f]+\)|Color\.(White|Black|Red|Green|Blue|Gray|Yellow|Cyan|Magenta)""")

    private fun uiSourceFiles(): List<File> {
        val root = listOf(
            File("src/main/java/com/dmonlab/channeler/ui"),
            File("app/src/main/java/com/dmonlab/channeler/ui"),
        ).firstOrNull { it.isDirectory } ?: error("UI source root not found")
        return root.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
    }

    @Test
    fun literalColorsStayInTokenLayerAndListedLegacyExceptions() {
        val allowedRelative = listOf(
            "theme/",
            "media/",
            "thread/ThreadHeaderIcons.kt",
            "thread/AttachmentPreview.kt",
            "components/ReadIndicator.kt",
            "components/CommentText.kt",
            "post/CaptchaHost.kt",
            "post/CaptchaChallengePage.kt",
            "post/CaptchaDialog.kt",
            "catalog/CatalogThreadCard.kt",
        )
        val violations = uiSourceFiles().mapNotNull { file ->
            val path = file.invariantSeparatorsPath
            if (allowedRelative.any { path.contains(it) }) return@mapNotNull null
            file.readLines().mapIndexedNotNull { index, line ->
                if (literalColorRegex.containsMatchIn(line)) {
                    "$path:${index + 1}: ${line.trim()}"
                } else {
                    null
                }
            }
        }.flatten()
        assertTrue("Literal colors found outside tokens:\n${violations.joinToString("\n")}", violations.isEmpty())
    }

    @Test
    fun noRemoteFontLoadingInUiSources() {
        val forbidden = listOf("googlefonts", "FontProvider", "GoogleFont", "downloadableFonts", "fonts.gstatic")
        val violations = uiSourceFiles().mapNotNull { file ->
            val text = file.readText()
            val hit = forbidden.firstOrNull { text.contains(it, ignoreCase = true) }
            if (hit != null) "${file.invariantSeparatorsPath}: $hit" else null
        }
        assertTrue("Remote font references found: $violations", violations.isEmpty())
    }
}
