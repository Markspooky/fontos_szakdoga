package hu.unicon.szakdoga.data

import java.text.Normalizer
import java.util.Locale

/**
 * Minimális, szabványos (érvényes xref táblával rendelkező) egyoldalas PDF generátor.
 *
 * A helyi SQLite mód és a MockApiServer is ezt adja vissza letöltéskor, így a PDF-megjelenítő
 * mindkét adatforrásnál ugyanazt a (megnyitható) fájlt kapja.
 */
object SamplePdf {

    private const val DEFAULT_TITLE = "Szakdolgozat Demo PDF Dokumentum"

    fun bytes(title: String = DEFAULT_TITLE): ByteArray {
        val text = escapePdfText(toAscii(title))
        val content = "BT /F1 18 Tf 50 780 Td ($text) Tj ET"

        val objects = listOf(
            "<< /Type /Catalog /Pages 2 0 R >>",
            "<< /Type /Pages /Count 1 /Kids [3 0 R] >>",
            "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>",
            "<< /Length ${content.length} >>\nstream\n$content\nendstream",
            "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
        )

        val sb = StringBuilder("%PDF-1.4\n")
        val offsets = objects.mapIndexed { index, body ->
            val offset = sb.length
            sb.append("${index + 1} 0 obj\n").append(body).append("\nendobj\n")
            offset
        }

        val xrefOffset = sb.length
        sb.append("xref\n0 ${objects.size + 1}\n")
        sb.append("0000000000 65535 f \n")
        offsets.forEach { sb.append(String.format(Locale.ROOT, "%010d 00000 n \n", it)) }
        sb.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\n")
        sb.append("startxref\n$xrefOffset\n%%EOF\n")

        // Csak ASCII karakterek → karakter-offset == bájt-offset, így az xref tábla pontos.
        return sb.toString().toByteArray(Charsets.US_ASCII)
    }

    /** Ékezetek eltávolítása (a beépített Helvetica font nem tartalmaz magyar ékezetes glifeket). */
    internal fun toAscii(input: String): String =
        Normalizer.normalize(input, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("[^\\x20-\\x7E]"), "?")

    internal fun escapePdfText(input: String): String =
        input.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
}
