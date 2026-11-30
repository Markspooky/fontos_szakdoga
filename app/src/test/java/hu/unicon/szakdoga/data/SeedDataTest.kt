package hu.unicon.szakdoga.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedDataTest {

    @Test
    fun materials_containsBasePlus500GeneratedThreads_withUniqueIdsAndSkus() {
        assertEquals(4 + SeedData.GENERATED_MATERIAL_COUNT, SeedData.materials.size)

        val ids = SeedData.materials.map { it.id }.toSet()
        val skus = SeedData.materials.mapNotNull { it.skuCode }.toSet()
        assertEquals(SeedData.materials.size, ids.size)
        assertEquals(SeedData.materials.size, skus.size)
    }

    @Test
    fun searchMaterials_matchesByNameSkuAndDetails_caseInsensitive() {
        val bySku = SeedData.searchMaterials("gut-120-red")
        assertTrue(bySku.any { it.id == 101L })

        val byBrand = SeedData.searchMaterials("Gütermann")
        assertTrue(byBrand.size >= 2)

        assertEquals(SeedData.materials.size, SeedData.searchMaterials(null).size)
        assertEquals(SeedData.materials.size, SeedData.searchMaterials("   ").size)
    }

    @Test
    fun folderAndDocumentHierarchy_isConsistent() {
        val folderIds = SeedData.folders.map { it.id }.toSet()
        SeedData.folders.mapNotNull { it.parentId }.forEach { parentId ->
            assertTrue("Ismeretlen parentId: $parentId", parentId in folderIds)
        }
        SeedData.documents.mapNotNull { it.folderId }.forEach { folderId ->
            assertTrue("Ismeretlen folderId: $folderId", folderId in folderIds)
        }
        assertTrue(SeedData.foldersByParent(null).isNotEmpty())
        assertTrue(SeedData.searchDocuments("Gütermann").isNotEmpty())
    }

    @Test
    fun samplePdf_generatesValidPdfHeaderAndFooter() {
        val bytes = SamplePdf.bytes("Teszt Cérna Specifikáció (Árvíztűrő)")
        val ascii = String(bytes, Charsets.US_ASCII)

        assertTrue(ascii.startsWith("%PDF-1.4\n"))
        assertTrue(ascii.contains("xref\n"))
        assertTrue(ascii.trimEnd().endsWith("%%EOF"))
        assertNotNull(SeedData.findUser("muszi"))
    }
}
