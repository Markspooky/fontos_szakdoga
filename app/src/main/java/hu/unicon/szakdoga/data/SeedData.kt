package hu.unicon.szakdoga.data

import hu.unicon.szakdoga.model.Announcement
import hu.unicon.szakdoga.model.AnnouncementPriority
import hu.unicon.szakdoga.model.Category
import hu.unicon.szakdoga.model.CreateAnnouncementRequest
import hu.unicon.szakdoga.model.Document
import hu.unicon.szakdoga.model.Folder
import hu.unicon.szakdoga.model.Material
import hu.unicon.szakdoga.model.Ticket
import hu.unicon.szakdoga.model.TicketCategory
import hu.unicon.szakdoga.model.TicketStatus
import hu.unicon.szakdoga.model.User
import hu.unicon.szakdoga.model.UserRole
import java.util.Locale
import kotlin.random.Random

/**
 * Közös, determinisztikus tesztadatkészlet (cérnák, mappák, dokumentumok, felhasználók).
 *
 * Ugyanezt az adatkészletet használja a helyi SQLite (Room) seed és a MockApiServer (REST),
 * így a két adatforrás válaszideje AZONOS adatokon, AZONOS keresési szemantikával hasonlítható össze.
 * A generált cérnák fix seed-del ([GENERATOR_SEED]) készülnek, így minden futtatáskor ugyanazok.
 */
object SeedData {

    const val GENERATED_MATERIAL_COUNT = 500
    private const val GENERATED_ID_START = 1001L
    private const val GENERATOR_SEED = 42

    // ---------------------------------------------------------------- Felhasználók

    val users: List<User> = listOf(
        User(1, "dolgozo", "Szabó János", UserRole.DOLGOZO.name),
        User(2, "muszakvezeto", "Kovács Péter", UserRole.MUSZAKVEZETO.name),
        User(3, "admin", "Rendszergazda", UserRole.ADMIN.name),
    )

    private val usernameAliases = mapOf(
        "worker" to "dolgozo",
        "muszi" to "muszakvezeto",
        "mueszi" to "muszakvezeto",
    )

    /** Felhasználó keresése felhasználónév (vagy ismert alias) alapján, kis-/nagybetű érzéketlenül. */
    fun findUser(username: String): User? {
        val key = username.trim().lowercase(Locale.ROOT)
        val canonical = usernameAliases[key] ?: key
        return users.firstOrNull { it.username == canonical }
    }

    // ---------------------------------------------------------------- Kategóriák

    val categories: List<Category> = listOf(
        Category(1, "Varrócérna", "Általános varrócérnák poliészter és pamut alapanyagból"),
        Category(2, "Hímzőcérna", "Fényes viszkóz és poliészter hímzőcérnák"),
        Category(3, "Overlock cérna", "Szegőcérnák overlock és fedőzős gépekhez"),
        Category(4, "Speciális cérna", "Gombvarró, farmer- és technikai cérnák"),
    )

    // ---------------------------------------------------------------- Cérnák

    private val baseMaterials: List<Material> = listOf(
        Material(101, 1, "Varrócérna", "Aman Gütermann 120", "GUT-120-RED", "Piros varrócérna, 1000m orsó, 100% poliészter", "2025-02-15"),
        Material(102, 1, "Varrócérna", "Aman Gütermann 100", "GUT-100-BLK", "Fekete varrócérna, 500m orsó, erősített szál", "2025-02-15"),
        Material(103, 2, "Hímzőcérna", "Madeira Rayon 40", "MAD-40-BLU", "Kék hímzőcérna, 1000m, viszkóz hímzőszál", "2025-02-15"),
        Material(104, 3, "Overlock cérna", "Amann Saba C 120", "AMS-120-WHT", "Fehér overlock cérna, 5000m kúpos orsó, core-spun", "2025-02-15"),
    )

    private data class Brand(val name: String, val code: String, val line: String)

    private val brands = listOf(
        Brand("Gütermann", "GUT", "Mara"),
        Brand("Amann", "AMN", "Serafil"),
        Brand("Madeira", "MAD", "Polyneon"),
        Brand("Coats", "COA", "Epic"),
        Brand("Mettler", "MET", "Seralon"),
        Brand("Alterfil", "ALT", "S"),
    )

    private val colors = listOf(
        "Fehér" to "WHT", "Fekete" to "BLK", "Piros" to "RED", "Kék" to "BLU", "Zöld" to "GRN",
        "Sárga" to "YEL", "Szürke" to "GRY", "Bézs" to "BEI", "Barna" to "BRN", "Lila" to "PUR",
        "Narancs" to "ORA", "Rózsaszín" to "PNK", "Bordó" to "BOR", "Sötétkék" to "NAV",
        "Ezüst" to "SLV", "Arany" to "GLD",
    )

    private val thicknesses = listOf(20, 30, 40, 50, 75, 80, 100, 120, 150)
    private val lengthsMeter = listOf(200, 500, 1000, 2500, 5000)
    private val compositions = listOf(
        "100% poliészter", "100% pamut", "viszkóz hímzőszál", "poliamid", "core-spun poliészter/pamut",
    )

    private fun generateMaterials(): List<Material> {
        val random = Random(GENERATOR_SEED)
        return (0 until GENERATED_MATERIAL_COUNT).map { index ->
            val brand = brands[random.nextInt(brands.size)]
            val (colorName, colorCode) = colors[random.nextInt(colors.size)]
            val thickness = thicknesses[random.nextInt(thicknesses.size)]
            val length = lengthsMeter[random.nextInt(lengthsMeter.size)]
            val composition = compositions[random.nextInt(compositions.size)]
            val category = categories[random.nextInt(categories.size)]
            val month = random.nextInt(1, 13)
            val day = random.nextInt(1, 29)
            val serial = String.format(Locale.ROOT, "%04d", index + 1)

            Material(
                id = GENERATED_ID_START + index,
                categoryId = category.id,
                categoryName = category.name,
                name = "${brand.name} ${brand.line} $thickness – $colorName",
                skuCode = "${brand.code}-$thickness-$colorCode-$serial",
                details = "$colorName ${category.name.lowercase(Locale.ROOT)}, ${length}m orsó, $composition",
                lastUpdate = String.format(Locale.ROOT, "2025-%02d-%02d", month, day),
            )
        }
    }

    val materials: List<Material> = baseMaterials + generateMaterials()

    /**
     * Közös keresési szemantika: a keresett szöveg (kis-/nagybetű érzéketlenül) szerepel a névben,
     * a cikkszámban vagy a leírásban. Megegyezik a [hu.unicon.szakdoga.db.MaterialDao.getMaterials] LIKE-feltételével.
     */
    fun searchMaterials(query: String?): List<Material> {
        if (query.isNullOrBlank()) return materials
        val q = query.trim().lowercase(Locale.ROOT)
        return materials.filter { m ->
            m.name.lowercase(Locale.ROOT).contains(q) ||
                (m.skuCode?.lowercase(Locale.ROOT)?.contains(q) ?: false) ||
                (m.details?.lowercase(Locale.ROOT)?.contains(q) ?: false)
        }
    }

    // ---------------------------------------------------------------- Mappák és dokumentumok

    val folders: List<Folder> = listOf(
        Folder(1, "Tervek és Szabásminták", null),
        Folder(2, "Műszaki Dokumentációk", null),
        Folder(3, "Minőségbiztosítás", null),
        Folder(10, "2025 Minta Kollekció", 1),
        Folder(20, "Cérna Adatlapok", 2),
        Folder(21, "Varrógép Kézikönyvek", 2),
    )

    val documents: List<Document> = listOf(
        Document(500, null, "Üzemi Varrási Útmutató", "uzemi_varrasi_utmutato.pdf", "/pdf/uzemi_varrasi_utmutato.pdf", 81920, "2025-01-20"),
        Document(501, 20, "Cérna Specifikáció - Gütermann", "cerna_specifikacio.pdf", "/pdf/cerna_specifikacio.pdf", 102400, "2025-02-10"),
        Document(502, 10, "Kabát Szabásminta Terv", "kabat_szabasminta.pdf", "/pdf/kabat_szabasminta.pdf", 204800, "2025-02-12"),
        Document(503, 3, "Varrási Minőségi Előírás 2026", "varrasi_minosegi_eloiras_2026.pdf", "/pdf/minoseg_2026.pdf", 153600, "2026-01-05"),
        Document(504, 20, "Overlock Cérna Adatlap - Amann Saba", "overlock_adatlap.pdf", "/pdf/overlock_adatlap.pdf", 92160, "2025-03-01"),
        Document(505, 21, "Ipari Varrógép Karbantartási Kézikönyv", "varrogep_kezikonyv.pdf", "/pdf/varrogep_kezikonyv.pdf", 512000, "2025-04-18"),
    )

    /** Közös mappa-szűrés: `parentId == null` → gyökérmappák. Megegyezik a FolderDao szemantikájával. */
    fun foldersByParent(parentId: Long?): List<Folder> = folders.filter { it.parentId == parentId }

    /** Közös dokumentum-szűrés: `folderId == null` → gyökérben lévő dokumentumok. */
    fun documentsByFolder(folderId: Long?): List<Document> = documents.filter { it.folderId == folderId }

    /** Közös dokumentumkeresés cím vagy fájlnév alapján (kis-/nagybetű érzéketlen). */
    fun searchDocuments(query: String): List<Document> {
        val q = query.trim().lowercase(Locale.ROOT)
        return documents.filter {
            it.title.lowercase(Locale.ROOT).contains(q) || it.fileName.lowercase(Locale.ROOT).contains(q)
        }
    }

    // ---------------------------------------------------------------- Üzemi üzenőfal (Notice Board)

    fun defaultAnnouncements(nowMillis: Long = System.currentTimeMillis()): List<Announcement> = listOf(
        Announcement(
            id = 1L,
            title = "3-as szabászasztal karbantartás",
            content = "A délelőtti műszakban a 3-as automata szabászgép kalibrálása zajlik. Kérjük a munkalapokat a 2-es asztalra irányítani.",
            priority = AnnouncementPriority.HIGH.name,
            authorName = "Kovács Péter",
            createdAt = nowMillis - 2 * CreateAnnouncementRequest.MILLIS_PER_HOUR,
            expiresAt = nowMillis + 24 * CreateAnnouncementRequest.MILLIS_PER_HOUR,
        ),
        Announcement(
            id = 2L,
            title = "Új Gütermann Mara cérnaszállítmány a raktárban",
            content = "Beérkeztek az őszi-téli kollekció GUT-120 és AMS-120 sorozatú orsói. Cikkszám alapján kereshetők a katalógusban.",
            priority = AnnouncementPriority.NORMAL.name,
            authorName = "Rendszergazda",
            createdAt = nowMillis - 12 * CreateAnnouncementRequest.MILLIS_PER_HOUR,
            expiresAt = null,
        ),
    )

    // ---------------------------------------------------------------- Hibabejelentések (Ticket System)

    fun defaultTickets(nowMillis: Long = System.currentTimeMillis()): List<Ticket> = listOf(
        Ticket(
            id = 1L,
            title = "Készlethiány: Aman Gütermann 120",
            description = "A 2-es varrósoron már csak 3 orsó piros varrócérna maradt a délutáni műszakra.",
            category = TicketCategory.MATERIAL_SHORTAGE.name,
            status = TicketStatus.OPEN.name,
            reporterName = "Szabó János",
            relatedItemRef = "SKU: GUT-120-RED • Aman Gütermann 120",
            handledBy = null,
            createdAt = nowMillis - 3 * CreateAnnouncementRequest.MILLIS_PER_HOUR,
            updatedAt = nowMillis - 3 * CreateAnnouncementRequest.MILLIS_PER_HOUR,
        ),
        Ticket(
            id = 2L,
            title = "Dokumentáció észrevétel: Kabát Szabásminta Terv",
            description = "Az XL-es ujjhossz tűrésértéke a 2. oldalon eltér a papíralapú gyártási laptól.",
            category = TicketCategory.DOC_ISSUE.name,
            status = TicketStatus.IN_PROGRESS.name,
            reporterName = "Szabó János",
            relatedItemRef = "PDF: Kabát Szabásminta Terv",
            handledBy = "Kovács Péter",
            createdAt = nowMillis - 7 * CreateAnnouncementRequest.MILLIS_PER_HOUR,
            updatedAt = nowMillis - CreateAnnouncementRequest.MILLIS_PER_HOUR,
        ),
    )
}

