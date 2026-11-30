package hu.unicon.szakdoga.util

import java.io.File

/**
 * Fájlrendszer-biztonsági segédfüggvények (path traversal – CWE-22 elleni védelem).
 */
object SafeFiles {
    private const val PDF_SUBDIR = "pdf"

    /**
     * Biztonságos ideiglenes PDF fájlnév előállítása: a szerver által küldött `fileName`
     * SOHA nem kerül az útvonalba, kizárólag a dokumentum numerikus azonosítója (`doc_<id>.pdf`).
     */
    fun pdfCacheFile(cacheDir: File, documentId: Long): File {
        val dir = File(cacheDir, PDF_SUBDIR)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val target = File(dir, "doc_$documentId.pdf")
        return requireInside(dir, target)
    }

    /**
     * Védelmi háló: kanonikus útvonal-ellenőrzéssel garantálja, hogy [target] valóban
     * a [baseDir] könyvtáron belül helyezkedik el (pl. `..` vagy symlink nem vezet ki belőle).
     */
    fun requireInside(baseDir: File, target: File): File {
        val baseCanonical = baseDir.canonicalFile
        val targetCanonical = target.canonicalFile
        val basePrefix = baseCanonical.path + File.separator
        if (targetCanonical != baseCanonical && !targetCanonical.path.startsWith(basePrefix)) {
            throw SecurityException("Érvénytelen fájlútvonal (path traversal kísérlet): ${target.path}")
        }
        return targetCanonical
    }

    /**
     * Tetszőleges (pl. szervertől kapott) fájlnév megtisztítása és biztonságos feloldása [baseDir] alatt.
     */
    fun resolveSafeChild(baseDir: File, untrustedFileName: String): File {
        require(!untrustedFileName.contains('\u0000')) { "Null byte a fájlnévben" }
        val leafName = File(untrustedFileName).name
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('.')
        require(leafName.isNotEmpty() && leafName != "." && leafName != "..") {
            "Érvénytelen fájlnév: $untrustedFileName"
        }
        return requireInside(baseDir, File(baseDir, leafName))
    }
}
