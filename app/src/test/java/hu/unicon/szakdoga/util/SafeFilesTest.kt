package hu.unicon.szakdoga.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SafeFilesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun pdfCacheFile_buildsDeterministicPathInsidePdfSubdir() {
        val cacheDir = tempFolder.newFolder("cache")
        val file = SafeFiles.pdfCacheFile(cacheDir, 501L)

        assertEquals("doc_501.pdf", file.name)
        assertTrue(file.canonicalPath.startsWith(File(cacheDir, "pdf").canonicalPath))
    }

    @Test(expected = SecurityException::class)
    fun requireInside_rejectsTraversalEscape() {
        val base = tempFolder.newFolder("cache")
        val escaped = File(base, "../shared_prefs/user_session_prefs.xml")
        SafeFiles.requireInside(base, escaped)
    }

    @Test
    fun resolveSafeChild_stripsPathTraversalAndSanitizesName() {
        val base = tempFolder.newFolder("cache")
        val resolved = SafeFiles.resolveSafeChild(base, "../../shared_prefs/evil.pdf")

        assertEquals(File(base, "evil.pdf").canonicalFile, resolved)
    }

    @Test(expected = IllegalArgumentException::class)
    fun resolveSafeChild_rejectsNullByte() {
        val base = tempFolder.newFolder("cache")
        SafeFiles.resolveSafeChild(base, "doc\u0000.pdf")
    }
}
