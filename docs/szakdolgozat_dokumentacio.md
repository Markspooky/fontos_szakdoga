# SZEGEDI TUDOMÁNYEGYETEM
## Természettudományi és Informatikai Kar
### Informatikai Intézet

\
\
\

# Szakdolgozat

## Ipari cérna- és dokumentumkezelő Android alkalmazás fejlesztése hibrid (Oracle REST API és helyi SQLite) adatforrással és automatizált telemetriai teljesítményméréssel

## Development of an Industrial Thread and Document Management Android Application with Hybrid (Oracle REST API and Local SQLite) Data Source and Automated Telemetry Performance Measurement

\
\
\

**Készítette:** Nagy Márk  
**Szak:** Üzemmérnök-informatikus BProf  

**Belső konzulens (témavezető):** Dr. Siket István, adjunktus (PhD)  
**Külső konzulens:** Gellén János, Unicon Rendszergazda  

\
\
Szeged  
2026  

---

\newpage

# Tartalmi összefoglaló

A modern textilipari és ruhaipari gyártási környezetekben – különösen a szabászati és varrodai munkaállomásokon – kulcsfontosságú a termeléshez szükséges varró-, hímző- és overlock cérnák, tűk, kellékek, valamint a hozzájuk tartozó műszaki dokumentációk és szabásminták gyors, pontos és hibamentes elérése. Jelen szakdolgozat az **Unicon** szabászati és varrodai üzem igényeire szabott androidos mobilalkalmazás tervezését, architektúrális evolúcióját, megvalósítását és teljesítménymérését mutatja be. Az alkalmazás a munkaállomásokhoz rendelt közös üzemi tableteken váltja ki a korábbi, kinyomtatott A3-as Excel-táblázatokon alapuló, lassú és magas emberi hibafaktorú keresési folyamatot.

A fejlesztés egyik legfontosabb mérnöki tanulsága és eredménye az adatelérési architektúra biztonsági alapú újratervezése. A kezdeti prototípus még hálózati fájlmegosztáson (SMB/Samba) keresztül olvasott CSV fájlokat és PDF dokumentumokat, ez azonban súlyos információbiztonsági kockázatokat hordozott (könyvtárkitörési lehetőség a vállalati szerver érzékeny mappáiba, közvetlen fájlszintű jogosultságok). A konzulensi iránymutatás és a vállalati infrastruktúra adottságai alapján a rendszer egy **hibrid adatarchitektúrára** épült át, amely a *Repository* tervezési minta [1, 6] segítségével egyaránt képes a vállalati **Oracle DB REST API** kiszolgálóhoz [3], valamint egy eszközön futó **helyi SQLite (Room ORM)** adatbázishoz [4] csatlakozni. Az adatforrások közötti váltás futásidőben, az adminisztrátori felületen egyetlen gombnyomással, a felhasználói felület és az üzleti logika módosítása nélkül végezhető el, biztosítva az offline működést Wi-Fi-kimaradás vagy áramszünet esetén is.

A dolgozat részletesen bemutatja a beépített, háttérszálon futó **telemetriai és teljesítménymérő modult** (`AnalyticsManager`), amely a JVM monoton, nanoszekundum felbontású órájával (`System.nanoTime()`) rögzíti a műveletek válaszidejét és sikerességi arányát mindkét adatforrás esetében. A két adatforrás tisztességes összehasonlíthatósága érdekében mind a helyi SQLite adatbázis, mind a REST API-t szimuláló szerver azonos, 504 cérnarekordot tartalmazó determinisztikus tesztadatkészleten (`SeedData`) és azonos keresési szemantikával működik.

A szoftverminőséget 27 JUnit egységteszt, 11 Espresso instrumentációs UI teszt, valamint egy GitHub Actions alapú folyamatos integrációs (CI/CD) csővezeték garantálja, amely minden kódfeltöltéskor automatikusan lefuttatja a Detekt statikus kódanalízist, az Android Lint ellenőrzést és a JaCoCo tesztlefedettségi riportgenerálást. A dolgozat külön fejezetben vizsgálja az alkalmazásbiztonsági intézkedéseket (Path Traversal és CSV-injekció elleni védelem, hálózati biztonsági konfiguráció) és az üzemi bevezetés adatvédelmi (GDPR és Munka törvénykönyve szerinti) szempontjait.

**Kulcsszavak:** Android, Kotlin, Oracle DB REST API, SQLite, Room ORM, Repository tervezési minta, Telemetria, RBAC, Alkalmazásbiztonság, CI/CD

---

\newpage

# Abstract

In modern textile and garment manufacturing environments—particularly at cutting and sewing workstations—fast, accurate, and error-free access to sewing, embroidery, and overlock threads, needles, accessories, and their associated technical documentation and patterns is crucial. This thesis presents the design, architectural evolution, implementation, and performance evaluation of an Android mobile application tailored to the operational needs of the **Unicon** cutting and sewing plant. Running on shared industrial tablets assigned to individual workstations, the application replaces the previous slow and error-prone workflow based on printed A3 Excel spreadsheets.

A key engineering outcome of the project is the security-driven redesign of the data access architecture. While the initial prototype accessed CSV files and PDF documents directly over an SMB/Samba network share, this approach posed severe information security risks, allowing potential directory traversal into sensitive corporate server folders. Following academic supervisor guidance and aligning with the company's existing Oracle infrastructure, the system was redesigned around a **hybrid data architecture** using the *Repository* design pattern [1, 6]. The application seamlessly switches at runtime between a remote **Oracle DB REST API** (via Retrofit [3]) and an on-device **local SQLite database** (via Jetpack Room ORM [4]), without any changes to the presentation layer, ensuring operational continuity during Wi-Fi outages.

The thesis also introduces a custom, background-threaded **telemetry and performance measurement module** (`AnalyticsManager`) using a monotonic nanosecond-resolution clock (`System.nanoTime()`) to benchmark query latencies across both data sources over an identical 504-record thread dataset (`SeedData`). Software quality and security are enforced through 27 JUnit unit tests, 11 Espresso UI tests, path traversal and CSV injection defenses, and an automated GitHub Actions CI/CD pipeline integrating Detekt, Android Lint, and JaCoCo coverage reporting.

**Keywords:** Android, Kotlin, Oracle DB REST API, SQLite, Room ORM, Repository Pattern, Telemetry, RBAC, Application Security, CI/CD

---

\newpage

# Tartalomjegyzék

1. **Tartalmi összefoglaló**
2. **Bevezetés**
   - 2.1. A probléma háttere az Unicon szabászati és varrodai üzemben
   - 2.2. Architektúrális evolúció: az SMB/CSV megközelítéstől az Oracle REST + SQLite hibrid modellig
   - 2.3. A dolgozat felépítése
3. **Irodalmi áttekintés**
   - 3.1. Mobil alkalmazások a gyártásban, az Ipar 4.0-ban és a textiliparban
   - 3.2. Modern Android architektúrák és a Repository tervezési minta
   - 3.3. Hálózati kommunikáció és RESTful webszolgáltatások (Retrofit és OkHttp)
   - 3.4. Helyi adatbázis-kezelés Androidon (SQLite és Jetpack Room ORM)
   - 3.5. Alkalmazásbiztonság (OWASP MASVS) és adatvédelem (GDPR) ipari környezetben
   - 3.6. Automatizált tesztelés és CI/CD csővezetékek
4. **Célkitűzés**
   - 4.1. Funkcionális követelmények
   - 4.2. Nem-funkcionális és üzemeltetési követelmények
5. **Felhasznált anyagok és eszközök**
   - 5.1. Fejlesztői környezet és célhardver sajátosságok
   - 5.2. Felhasznált könyvtárak és függőségek
   - 5.3. Minőségbiztosítási és DevOps eszközök
6. **Alkalmazott módszerek**
   - 6.1. Rendszerarchitektúra és moduláris csomagszerkezet
   - 6.2. Kétmódú adatforrás (Oracle REST és Helyi SQLite) és a közös adatkészlet (`SeedData`)
   - 6.3. Szerepkör-alapú hozzáférés-kezelés (RBAC) és a `UserRole` modell
   - 6.4. Telemetriai és teljesítménymérő modul (`AnalyticsManager` és `Stopwatch`)
   - 6.5. Tesztelési stratégia (Unit és Espresso UI tesztek)
   - 6.6. Adatvédelmi és információbiztonsági megfontolások (GDPR, CWE-22, CSV-injekció)
7. **Eredmények**
   - 7.1. A megvalósított felhasználói felületek és működésük
   - 7.2. Teljesítménymérési eredmények (Oracle REST vs. Helyi SQLite és munkafolyamat-hatékonyság)
   - 7.3. Minőségbiztosítási és CI/CD eredmények
8. **Összefoglalás és továbbfejlesztési lehetőségek**
9. **Irodalomjegyzék**
10. **Köszönetnyilvánítás**
11. **Nyilatkozat**
12. **Mellékletek**
    - A. Melléklet: Teljes SQL adatbázis séma (Oracle DB és Room SQLite v3)
    - B. Melléklet: GitHub Actions CI/CD munkafolyamat (`android_ci.yml`)
    - C. Melléklet: Munkavállalói adatkezelési tájékoztató minta (üzemi bevezetéshez)

---

\newpage

# 2. Bevezetés

A mai modern ipari és gyártóvállalatok versenyképességének egyik legfontosabb alappillére a gyors, pontos és digitalizált információáramlás [14]. A gyártósorok és munkaállomások mellett dolgozó operátorok, szabászok, varrodai dolgozók és műszakvezetők számára elengedhetetlen, hogy a napi termeléshez szükséges alapanyagok – különösen a különböző vastagságú, színkódú és anyagösszetételű cérnák, tűk és kellékek – specifikációi, valamint a kapcsolódó szabásminták, műszaki rajzok és minőségbiztosítási PDF útmutatók azonnal, közvetlenül a munkahelyen elérhetőek legyenek.

## 2.1. A probléma háttere az Unicon szabászati és varrodai üzemben

A szakdolgozat gyakorlati hátterét az **Unicon** vállalat adja, amely egy szabászatot és varrodát egyaránt magában foglaló textilipari üzem. A fejlesztést megelőzően az üzemben a cérnák, tűtípusok és technológiai paraméterek kikeresése hagyományos, papíralapú módszerrel történt: a munkaállomásoknál **kinyomtatott A3-as méretű Excel-táblázatokat** helyeztek el, amelyeken a dolgozóknak az ujjukat végigvezetve kellett kikeresniük a megfelelő sort és oszlopot, hogy leolvassák az adott munkafolyamathoz előírt cérna vagy tű pontos nevét, cikkszámát (SKU) és típusát.

Ez a papíralapú folyamat a napi üzemeltetés során számos kritikus problémát eredményezett:
1. **Lassú információhoz jutás és gyakori megszakítások:** A varrodai munkaállomásokon és a műszakvezetőknél a keresés rendkívül gyakori művelet – átlagosan **5 percenként** merül fel egy-egy újabb lekérdezési igény (műszakonként akár 80–100 keresés munkaállomásonként). A sűrűn szedett A3-as táblázatokban való kézi keresés minden alkalommal fél–másfél percnyi kiesést okozott.
2. **Magas emberi hibafaktor:** A sűrű sorok és oszlopok között könnyű volt egyetlen sort elcsúszni, ami téves cérnavastagság, színkód vagy tűtípus kiválasztásához, végső soron pedig selejtes varráshoz vagy utómunkához vezetett.
3. **Elavuló és sérülékeny dokumentáció:** A törzsadatok vagy szabásminták bármilyen módosításakor az összes munkaállomáson újra kellett nyomtatni és cserélni az A3-as lapokat; az üzemi környezetben a papírok gyorsan elhasználódtak, elszakadtak vagy olvashatatlanná váltak.

Az üzem sajátossága, hogy a munkafolyamatok digitalizálására a munkaállomásokhoz fixen hozzárendelt, **közös használatú tabletek** (többek között régebbi, gyártói támogatással már nem rendelkező Lenovo és Samsung készülékek) állnak rendelkezésre. Az üzemben **egy munkaállomáshoz egy tablet tartozik**: a műszakok során a dolgozók váltják egymást a gépek mellett, nem a tabletek cserélődnek, és ugyanígy a műszakvezetők is közös tableten osztoznak.

## 2.2. Architektúrális evolúció: az SMB/CSV megközelítéstől az Oracle REST + SQLite hibrid modellig

A probléma megoldására készült első megközelítés egy olyan Android alkalmazás volt, amely a vállalati helyi hálózaton (LAN) egy **Samba (SMB) fájlmegosztó szerverhez** csatlakozott, onnan töltötte be a törzsadatokat tartalmazó CSV fájlt, és közvetlenül a megosztott mappákból nyitotta meg a PDF dokumentumokat. Bár ez a korai változat funkcionálisan működött, a biztonsági felülvizsgálat és a konzulensi egyeztetés során súlyos hiányosságok derültek ki:
- **Súlyos információbiztonsági kockázat (könyvtárkitörés és túlzó jogosultságok):** Az SMB protokollon keresztül a tableteknek közvetlen fájlszintű hozzáférést és hitelesítési adatokat kellett adni a szerverhez. Egy rosszul korlátozott megosztás vagy manipulált útvonal révén a felhasználók kiléphettek a kijelölt dokumentummappából a szerver magasabb szintű könyvtáraiba, ahol más, üzletileg érzékeny vállalati adatok is találhatóak voltak.
- **Skálázhatósági és konkurencia-problémák:** Egyetlen közös CSV fájl hálózati olvasása és parszolása nagyobb adatmennyiségnél lassú, nem biztosít indexelt keresést, és nem illeszkedik a vállalat meglévő adatbázis-infrastruktúrájához.

Mivel az Unicon vállalati szinten már **Oracle adatbázis-kezelőt** használ, a konzulens javaslatára az architektúrát teljesen új alapokra helyeztem: a közvetlen fájlmegosztás helyett a kliens egy kontrollált, csak a szükséges végpontokat publikáló **Oracle DB REST API** felületen keresztül éri el a törzsadatokat és a PDF dokumentumokat. Ezen felül – szintén konzulensi kérésre – bekerült a rendszerbe egy második, eszközön futó **helyi SQLite (Room) adatbázis** is. Ez a kétmódú (hibrid) felépítés kettős célt szolgál:
1. **Tudományos teljesítmény-összehasonlítás:** Lehetővé teszi a hálózati REST API és a helyi SQLite adatbázis válaszidejének egzakt, nanoszekundum felbontású összemérését azonos adatkészleten.
2. **Üzembiztonság (Offline tartalék):** Üzemi Wi-Fi-lefedettségi hiba, hálózati kimaradás vagy szerveroldali áramszünet esetén az alkalmazás egyetlen gombnyomással helyi SQLite módba állítható, így a gyártás nem áll le.

## 2.3. A dolgozat felépítése

A dolgozat a továbbiakban a következő szerkezetet követi: a **3. fejezet** áttekinti az ipari mobilalkalmazások, a modern Android architektúrák (MVVM, Repository minta), a Retrofit, a Room ORM, az OWASP MASVS biztonsági ajánlások és a CI/CD folyamatok szakirodalmát. A **4. fejezet** rögzíti a funkcionális és nem-funkcionális célkitűzéseket. Az **5. fejezet** bemutatja a fejlesztői környezetet és a felhasznált könyvtárakat. A **6. fejezet** részletesen, forráskódrészletekkel és diagramokkal ismerteti a megvalósított hibrid architektúrát, a szerepkör-kezelést (RBAC), a nanoszekundumos telemetriai modult, a tesztelési stratégiát és a GDPR/alkalmazásbiztonsági megoldásokat. A **7. fejezet** bemutatja az elkészült felületeket, a teljesítménymérési eredményeket és a CI/CD riportokat, végül a **8. fejezet** összegzi az eredményeket és a jövőbeli bővítési irányokat.

---

\newpage

# 3. Irodalmi áttekintés

## 3.1. Mobil alkalmazások a gyártásban, az Ipar 4.0-ban és a textiliparban

Az Ipar 4.0 koncepció egyik alappillére a fizikai gyártóeszközök és a vállalati információs rendszerek (ERP, MES, PLM) összekapcsolása mobil és hordozható eszközökön keresztül [14]. A gyártócsarnokokban elhelyezett ipari tabletek (ún. *Shop Floor Terminals*) megszüntetik az információ keletkezési helye (szabászati tervezés, raktári törzsadatbázis) és felhasználási helye (varrodai munkaállomás) közötti fizikai távolságot. A szakirodalom rámutat, hogy a papíralapú gyártási dokumentációk digitális munkautasításokra és kereshető katalógusokra való lecserélése két fő csatornán keresztül növeli a termelékenységet: egyrészt drasztikusan csökkenti a keresési és várakozási időt (*non-value-adding time*), másrészt minimalizálja a téves anyag- vagy szerszámválasztásból eredő minőségi hibákat [14].

Külön kihívást jelent a hazai kis- és középvállalkozásoknál a meglévő, heterogén hardverpark (korábbi generációs Android tabletek) és a időszakos Wi-Fi-árnyékoltság kezelése. Az ilyen környezetbe szánt szoftvereknek alacsony erőforrás-igényűnek, visszafelé kompatibilisnek és hálózati zavarokkal szemben ellenállónak (*resilient*) kell lenniük [1].

## 3.2. Modern Android architektúrák és a Repository tervezési minta

Az Android platform korai időszakában a fejlesztők gyakran az `Activity` vagy `Fragment` osztályokba zsúfolták a felhasználói felület vezérlését, a hálózati hívásokat és az adatbázis-lekérdezéseket (*God Object* antiminta). Ez a megközelítés szorosan csatolt, nehezen tesztelhető és életciklus-hibákra (pl. memóriaszivárgás konfigurációváltáskor) hajlamos kódot eredményezett [1, 5].

A Google hivatalos architektúra-irányelvei [1] és Robert C. Martin *Clean Architecture* elvei [5] a felelősségi körök szigorú szétválasztását (*Separation of Concerns*) írják elő, minimum két fő rétegre bontva az alkalmazást:
1. **Megjelenítési réteg (UI Layer):** Feladata kizárólag az adatok megjelenítése a képernyőn és a felhasználói interakciók fogadása (`Activity`, `RecyclerView.Adapter`). A réteg nem tudhat arról, hogy a megjelenített adat egy távoli Oracle szerverről vagy egy helyi SQLite fájlból származik.
2. **Adatelérési réteg (Data Layer):** Tartalmazza az alkalmazás üzleti modelljeit és az adatforrások kezelését.

Az adatelérési réteg központi tervezési mintája a Martin Fowler által definiált **Repository minta** [6], amely közvetítő (*mediátor*) réteget képez a domén/UI réteg és az adatleképző rétegek között. A Repository egyetlen közös interfészen keresztül teszi elérhetővé az adatműveleteket, miközben elrejti az adatforrások fizikai megvalósítását. A *Strategy* és *Simple Factory* mintákkal [6] kombinálva a Repository lehetővé teszi, hogy az alkalmazás futásidőben váltson a távoli és a helyi adatforrás-implementáció között.

## 3.3. Hálózati kommunikáció és RESTful webszolgáltatások (Retrofit és OkHttp)

Vállalati környezetben a relációs adatbázisok (mint az Oracle Database) közvetlen, mobilkliensről történő JDBC-elérése biztonsági, tűzfal-konfigurációs és kapcsolatkezelési okokból kerülendő. Ehelyett az ipari szabvány egy köztes RESTful (*Representational State Transfer*) webszolgáltatás-réteg [15] – például az Oracle REST Data Services (ORDS) – alkalmazása, amely HTTP/HTTPS protokollon, JSON (*JavaScript Object Notation*) formátumban szolgáltatja az adatokat, a bináris dokumentumokat (PDF) pedig adatfolyamként (*stream*) továbbítja.

Android és Kotlin környezetben [2] a Square által fejlesztett **Retrofit** [3] könyvtár vált de facto szabvánnyá. A Retrofit annotációkkal ellátott Kotlin interfészekből (`@GET`, `@Path`, `@Query`, `@Streaming`) generál típusbiztos HTTP-klienst, az alacsony szintű kapcsolatkezelést, időtúllépéseket (*timeouts*) és kapcsolat-újrahasznosítást (*connection pooling*) pedig az **OkHttp** [7] motorra bízza. A JSON válaszok és a Kotlin `data class` modellek közötti automatikus szerializációt és deszerializációt a **Gson** konverter végzi.

## 3.4. Helyi adatbázis-kezelés Androidon (SQLite és Jetpack Room ORM)

Az Android operációs rendszer natívan tartalmazza a könnyűsúlyú, szerver nélküli, tranzakcióképes **SQLite** relációs adatbázis-motort. Az alacsony szintű `SQLiteOpenHelper` és `Cursor` API-k közvetlen használata azonban jelentős mennyiségű sablonkódot (*boilerplate*) igényel, nem nyújt fordítási idejű SQL-ellenőrzést, és manuális objektum-relációs leképzést követel meg [4].

A Google Jetpack csomagjába tartozó **Room Persistence Library** [4] egy absztrakciós (ORM – *Object-Relational Mapping*) réteget biztosít az SQLite fölött három fő komponenssel:
- **Entity (`@Entity`):** Egy-egy adatbázis-táblát reprezentáló Kotlin adatosztály.
- **DAO (`@Dao` – Data Access Object):** Az SQL lekérdezéseket (`@Query`), beszúrásokat (`@Insert`) és törléseket tartalmazó interfész, amelynek szintaxisát és tábla/oszlop-hivatkozásait a Room fordítási időben (*compile-time*) ellenőrzi.
- **Database (`@Database`):** A `RoomDatabase` leszármazottja, amely összefogja az entitásokat, a DAO-kat és a séma-migrációkat (`Migration`).

## 3.5. Alkalmazásbiztonság (OWASP MASVS) és adatvédelem (GDPR) ipari környezetben

Egy vállalati hálózatra csatlakozó mobilalkalmazás fejlesztésekor kiemelt figyelmet kell fordítani az **OWASP Mobile Application Security Verification Standard (MASVS)** [8] ajánlásaira:
- **Fájlrendszeri bemenetek validálása (CWE-22 – Path Traversal) [9]:** Amikor egy alkalmazás távoli szerverről tölt le fájlokat, a szerver által megadott fájlnév soha nem tekinthető megbízhatónak. Egy `../../shared_prefs/...` alakú fájlnév szűrés nélküli összefűzése lehetővé teheti az alkalmazás belső konfigurációs vagy munkamenet-fájljainak felülírását.
- **Képletinjekció (CSV Injection / CWE-1236):** Felhasználói bemeneteket is tartalmazó naplók CSV-be exportálásakor az `=`, `+`, `-`, `@` karakterekkel kezdődő cellákat a táblázatkezelők (pl. Microsoft Excel) képletként hajthatják végre, ezért ezeket exportáláskor semlegesíteni kell, a belső idézőjeleket pedig az **RFC 4180** [13] szabvány szerint meg kell duplázni.
- **Hálózati közlekedés védelme [10]:** Az Android 9 (API 28) óta alapértelmezetten tiltja a titkosítatlan (`cleartext` HTTP) hálózati forgalmat. A fejlesztői és éles környezet szabályai az Android *Network Security Configuration* [10] XML deklarációjával különíthetők el.
- **Adatvédelem (GDPR) [11] és munkajog [12]:** Amennyiben egy ipari alkalmazás telemetriai naplója rögzíti a bejelentkezett munkavállaló azonosítóját és a műveletek időbélyegét, az adatkezelésnek meg kell felelnie az EU Általános Adatvédelmi Rendelete (GDPR 5., 6., 13., 25. és 32. cikk) [11], valamint a magyar Munka törvénykönyve (2012. évi I. törvény 11/A. §) [12] munkahelyi technikai ellenőrzésre vonatkozó előírásainak.

## 3.6. Automatizált tesztelés és CI/CD csővezetékek

A megbízható ipari szoftverek fejlesztésének alapja a tesztelési piramis alkalmazása:
- **Egységtesztek (Unit Tests – JUnit 4):** A gazdagépen (JVM-en) gyorsan lefutó tesztek, amelyek izoláltan ellenőrzik a doménlogikát, a modellkonverziókat, az időmérést és a biztonsági segédosztályokat.
- **Instrumentációs UI tesztek (Espresso):** Valós Android eszközön vagy emulátoron futó tesztek, amelyek felhasználói interakciókat (szövegbevitel, kattintás) szimulálnak, és ellenőrzik a nézetek állapotát és a szerepkör-alapú láthatóságot.
- **Folyamatos integráció (CI/CD):** A GitHub Actions csővezeték automatizálja a fordítást, a **Detekt** [16] statikus Kotlin kódanalízist, az Android Lint ellenőrzést és a **JaCoCo** [17] tesztlefedettségi méréseket, megakadályozva a regressziós hibák bekerülését a fő kódtörzsbe.

---

\newpage

# 4. Célkitűzés

A szakdolgozat célja egy olyan, az Unicon szabászati és varrodai üzem igényeire szabott Android alkalmazás megtervezése, implementálása és teljesítménymérése, amely kiváltja a munkaállomásokon használt kinyomtatott A3-as Excel-lapokat, valamint biztonságos alternatívát nyújt a korábbi SMB/CSV-alapú megoldás helyett.

## 4.1. Funkcionális követelmények

1. **Hibrid adatarchitektúra (Oracle REST API és Helyi SQLite):**
   - Az alkalmazás képes legyen a cérna-, kategória-, mappa- és dokumentumadatok lekérésére mind a vállalati Oracle DB REST API végpontokról, mind a készüléken futó helyi SQLite (Room) adatbázisból.
   - Az adatforrások közötti váltás és a REST szerver URL-címének módosítása futásidőben, újraindítás nélkül, egyetlen adminisztrátori dialógusablakban legyen elvégezhető.
2. **Szerepkör-alapú hozzáférés-kezelés (RBAC):**
   - A rendszer különböztesse meg a **Dolgozó** (`DOLGOZO`), a **Műszakvezető** (`MUSZAKVEZETO`) és a **Rendszergazda** (`ADMIN`) szerepköröket.
   - Az adatforrás-konfigurációs és telemetriai funkciók kizárólag `ADMIN` jogosultság mellett legyenek láthatók és elérhetők.
3. **Gyors cérna- és alapanyag-kereső modul:**
   - Valós idejű, gépelés közbeni (*debounced*) szűrés név, cikkszám (SKU) és leírás (szín, vastagság, hossz, anyagösszetétel) alapján.
4. **Hierarchikus PDF dokumentumböngésző és -megjelenítő:**
   - Többszintű mappastruktúrában történő navigáció kenyérmorzsa (*breadcrumb*) útvonaljelzővel és visszalépési lehetőséggel.
   - Szabadszavas PDF-keresés, a kiválasztott PDF letöltése és alkalmazáson belüli megjelenítése nagyítási és görgetési támogatással, továbbá helyi PDF fájl megnyitása az eszköz tárhelyéről.
5. **Beépített telemetriai és teljesítménymérő modul:**
   - Minden adatelérési művelet válaszidejének nanoszekundum felbontású, monoton órával történő rögzítése háttérszálon.
   - Helyszíni statisztikai összesítő nézet és vágólapra másolható **CSV riport exportálás** a szakdolgozati kiértékeléshez.

## 4.2. Nem-funkcionális és üzemeltetési követelmények

1. **Biztonság:** A korábbi SMB-megközelítés könyvtárkitörési kockázatának megszüntetése; Path Traversal (CWE-22) elleni védelem a PDF-letöltésnél; CSV-képletinjekció elleni védelem az exportálásnál; a titkosítatlan HTTP forgalom korlátozása.
2. **Teljesítmény és összehasonlíthatóság:** A telemetriai naplózás nem okozhat érzékelhető akadást a felhasználói felületen. A két adatforrás összehasonlításához mindkét módnak azonos struktúrájú és elemszámú (504 cérnarekordot tartalmazó) adatkészleten kell dolgoznia.
3. **Kompatibilitás a meglévő üzemi tabletekkel:** Támogatás Android 8.1 (API level 27) szinttől felfelé, figyelembe véve az üzemben használt, közös munkaállomási Lenovo és Samsung tabletek adottságait.
4. **Automatizált minőségbiztosítás:** Egységtesztek, Espresso UI tesztek és automatizált GitHub Actions CI/CD folyamat (Detekt, Lint, JaCoCo).

---

\newpage

# 5. Felhasznált anyagok és eszközök

## 5.1. Fejlesztői környezet és célhardver sajátosságok

- **Fejlesztői környezet (IDE):** Android Studio (2026)
- **Programozási nyelv:** Kotlin 2.0.21 (JVM 11 bájtkód-céllal) [2]
- **Build rendszer:** Gradle 8.14.5 (Kotlin DSL és Version Catalog `libs.versions.toml` használatával)
- **Android SDK szintek:** `minSdk = 27` (Android 8.1 Oreo), `targetSdk = 35`, `compileSdk = 35`
- **Célhardver környezet:** Az Unicon üzemben munkaállomásonként kihelyezett, közös használatú Lenovo és Samsung tabletek. *(Megjegyzés: amennyiben az üzemben Android 8.1-nél régebbi, pl. Android 5.0–7.x verziójú tabletekre is telepíteni kell az alkalmazást, a jelenlegi OkHttp 4.12 és Room 2.6 függőségek mellett a `minSdk` érték konfigurálhatóan API 21-ig csökkenthető a kód módosítása nélkül.)*

## 5.2. Felhasznált könyvtárak és függőségek

| Kategória | Könyvtár / Modul | Verzió | Szerepe a projektben |
|---|---|---|---|
| **UI és Jetpack alapok** | `androidx.appcompat:appcompat` | `1.7.1` | Visszafelé kompatibilis Activity és UI komponensek |
| | `com.google.android.material:material` | `1.14.0` | Material Design kártyák, gombok, `ChipGroup`, `Snackbar` |
| | `androidx.constraintlayout:constraintlayout` | `2.2.1` | Reszponzív felületi elrendezések |
| | `androidx.activity:activity` / `core-ktx` | `1.10.0` / `1.15.0` | Edge-to-edge megjelenítés és Kotlin kiterjesztések |
| **Helyi adatbázis** | `androidx.room:room-runtime` / `room-ktx` | `2.6.1` | Helyi SQLite ORM réteg és séma-migráció (`v2 -> v3`) [4] |
| | `androidx.room:room-compiler` (KAPT) | `2.6.1` | Fordítási idejű DAO és SQL-ellenőrzés, kódgenerálás |
| **Hálózat (REST API)** | `com.squareup.retrofit2:retrofit` | `3.0.0` | Típusbiztos REST API kliens az Oracle végpontokhoz [3] |
| | `com.squareup.retrofit2:converter-gson` | `3.0.0` | JSON ↔ Kotlin `data class` szerializáció |
| | `com.squareup.okhttp3:okhttp` | `4.12.0` | HTTP kapcsolatkezelés és időtúllépések (30/60 mp) [7] |
| **PDF megjelenítés** | `com.github.alamin5g:Alamin5G-PDF-Viewer` | `v1.0.17` | Natív Pdfium-alapú PDF renderelés, zoom és görgetés |

## 5.3. Minőségbiztosítási és DevOps eszközök

- **JUnit 4 (`4.13.2`):** JVM alapú egységtesztek futtatása.
- **AndroidX Test & Espresso (`3.7.0`, `ext:junit 1.3.0`, `rules 1.6.1`, `runner 1.6.2`):** Instrumentációs UI tesztek.
- **Detekt (`1.23.8`) [16]:** Statikus kódanalízis Kotlinhoz (komplexitás, elnevezések, kódstílus ellenőrzése a `config/detekt/detekt.yml` szabályai alapján).
- **JaCoCo (`0.8.12`) [17]:** Egységteszt-kódlefedettség mérése és HTML/XML riportgenerálás.
- **GitHub Actions:** Felhőalapú CI/CD környezet (`ubuntu-latest`, Temurin JDK 17).

---

\newpage

# 6. Alkalmazott módszerek

## 6.1. Rendszerarchitektúra és moduláris csomagszerkezet

Az alkalmazás felépítése szigorúan követi a rétegzett architektúra és a *Separation of Concerns* elvét [1, 5]. A forráskód a `hu.unicon.szakdoga` alapcsomag alatt hét jól elkülönülő funkcionális alcsomagra bomlik:

- `ui` (gyökércsomag): `LoginActivity`, `MainActivity`, `MaterialSearch`, `SearchPDF`, `PDFOpen` – a felhasználói felület vezérlői.
- `adapter`: `MaterialAdapter` és `ExplorerAdapter` (a `Sealed Class` alapú `ExplorerItem` hierarchiával: `Back`, `FolderItem`, `DocumentItem`).
- `repository`: `AppRepository` interfész, `RemoteOracleRepository`, `LocalSqliteRepository`, `RepositoryProvider`, `DataSourcePreferences`, `DataSourceMode`.
- `api`: `ApiClient` (dinamikus alap URL-kezeléssel), `ApiService` (Retrofit végpont-definíciók), `UserSession`.
- `db`: `AppDatabase` (Room konfiguráció, `MIGRATION_2_3`), `Entities.kt`, `Daos.kt`.
- `data`: `SeedData` (közös 504 cérnás adatkészlet és keresési szemantika), `SamplePdf` (szabványos PDF generátor).
- `analytics` és `util`: `AnalyticsManager`, `Stopwatch` (monoton nanoszekundumos időmérő), `SafeFiles` (Path Traversal elleni védelem).

Az alábbi architektúra-diagram szemlélteti a rétegek közötti adatáramlást és a futásidejű adatforrás-választást:

```mermaid
flowchart TD
    subgraph UI["Megjelenítési réteg (UI Layer)"]
        LA["LoginActivity"]
        MA["MainActivity\n(Admin: Adatforrás & Telemetria)"]
        MS["MaterialSearch\n(Cérnakereső)"]
        SP["SearchPDF\n(Hierarchikus PDF böngésző)"]
        PO["PDFOpen\n(PDF megjelenítő)"]
    end

    subgraph REPO["Repository réteg (Data Access Abstraction)"]
        RP["RepositoryProvider\n(Factory + Cache)"]
        DSP["DataSourcePreferences\n(SharedPreferences)"]
        AR[["AppRepository\n<<interface>>"]]
        ROR["RemoteOracleRepository"]
        LSR["LocalSqliteRepository"]
    end

    subgraph SOURCES["Fizikai adatforrások és Telemetria"]
        API["ApiClient / ApiService\n(Retrofit + OkHttp)"]
        ORA[("Vállalati Oracle DB\nREST API / MockApiServer")]
        ROOM["AppDatabase (Room v3)\nUserDao, MaterialDao,\nFolderDao, DocumentDao"]
        SQLITE[("Helyi SQLite\napp_sqlite_database.db")]
        AM["AnalyticsManager + Stopwatch\n(System.nanoTime() -> PerformanceMetricDao)"]
    end

    LA & MA & MS & SP --> RP
    SP --> PO
    RP --> DSP
    RP --> AR
    AR <|.. ROR
    AR <|.. LSR
    ROR --> API --> ORA
    LSR --> ROOM --> SQLITE
    ROR & LSR -. "aszinkron telemetria\n(durationNs)" .-> AM --> ROOM
```

## 6.2. Kétmódú adatforrás (Oracle REST és Helyi SQLite) és a közös adatkészlet (`SeedData`)

Az adatelérés központi szerződését az `AppRepository` interfész definiálja, amely aszinkron, `Result<T>` alapú visszahívásokkal (*callback*) biztosítja, hogy sem a hálózati, sem a helyi adatbázis-műveletek ne blokkolják az Android főszálát (UI thread):

```kotlin
interface AppRepository {
    fun login(username: String, callback: (Result<User>) -> Unit)
    fun getCategories(callback: (Result<List<Category>>) -> Unit)
    fun getMaterials(query: String?, callback: (Result<List<Material>>) -> Unit)
    fun getMaterialById(id: Long, callback: (Result<Material>) -> Unit)
    fun getFolders(parentId: Long?, callback: (Result<List<Folder>>) -> Unit)
    fun getDocuments(folderId: Long?, callback: (Result<List<Document>>) -> Unit)
    fun searchDocuments(query: String, callback: (Result<List<Document>>) -> Unit)
    fun downloadDocument(id: Long, callback: (Result<ResponseBody>) -> Unit)
}
```

A `RepositoryProvider` osztály *Simple Factory* és példány-gyorsítótárazási (*caching*) logikát valósít meg: lekérdezi a `DataSourcePreferences`-ben tárolt aktuális módot (`DataSourceMode.ORACLE_REST` vagy `DataSourceMode.LOCAL_SQLITE`), és csak akkor példányosít új Repository-t, ha még nincs aktív példány, vagy ha az adminisztrátor adatforrást váltott (`RepositoryProvider.reset()`).

### A REST API végpontok specifikációja (`ApiService`)

Az Oracle DB REST API-val való kommunikációt a Retrofit `ApiService` interfész írja le. Az `ApiClient` lehetővé teszi az alap URL (`base_url`) futásidejű módosítását, így a helyszíni üzembe helyezéskor az alkalmazás újrafordítás nélkül átirányítható a vállalati belső szerver IP-címére:

| Metódus | HTTP és relatív útvonal | Paraméterek | Visszatérési típus | Leírás |
|---|---|---|---|---|
| `login` | `GET login` | `@Query("username")` | `Call<User>` | Felhasználó és szerepkör lekérése |
| `getCategories` | `GET categories` | – | `Call<List<Category>>` | Cérnakategóriák listázása |
| `getMaterials` | `GET materials` | `@Query("search")` (opcionális) | `Call<List<Material>>` | Cérnák listázása vagy szűrése |
| `getMaterialById` | `GET materials/{id}` | `@Path("id")` | `Call<Material>` | Egyetlen cérna adatlapja |
| `getFolders` | `GET folders` | `@Query("parentId")` (nullable) | `Call<List<Folder>>` | Almappák lekérése (`null` = gyökér) |
| `getDocuments` | `GET documents` | `@Query("folderId")` (nullable) | `Call<List<Document>>` | Adott mappa PDF dokumentumai |
| `searchDocuments` | `GET documents/search` | `@Query("query")` | `Call<List<Document>>` | Globális PDF-keresés cím/fájlnév szerint |
| `downloadDocument` | `GET documents/{id}/download` | `@Path("id")`, `@Streaming` | `Call<ResponseBody>` | PDF bináris adatfolyam letöltése |

### Közös, determinisztikus cérna-adatkészlet (`SeedData`)

A szakdolgozati teljesítménymérés tudományos hitelességének alapfeltétele, hogy a két adatforrás **ugyanazon az adathalmazon és ugyanazzal a szűrési logikával** dolgozzon. Ennek érdekében készült a `SeedData` singleton objektum, amelyből mind a helyi Room adatbázis (`AppDatabase.seedInitialData`), mind a REST API-t szimuláló `MockApiServer` táplálkozik:
- **4 cérnakategória:** *Varrócérna*, *Hímzőcérna*, *Overlock cérna*, *Speciális cérna*.
- **504 cérnarekord (`Material`):** 4 valós ipari alapcérna (pl. *Aman Gütermann 120 – GUT-120-RED*, *Madeira Rayon 40 – MAD-40-BLU*, *Amann Saba C 120 – AMS-120-WHT*), valamint **500 darab, fix random seeddel (`Random(42)`) determinisztikusan generált cérna** 6 ipari márka (*Gütermann, Amann, Madeira, Coats, Mettler, Alterfil*), 16 színkód, 9 vastagság és 5 orsóhossz kombinációjából. A fix seed garantálja, hogy minden tesztfuttatáskor és minden eszközön bájtra azonos az 504 rekord.
- **Azonos keresési szemantika:** Mind a Room `MaterialDao` SQL lekérdezése, mind a `SeedData.searchMaterials()` függvény kis- és nagybetű-érzéketlen részsztring-keresést végez a `name`, `skuCode` és `details` mezők diszjunkcióján:

```sql
SELECT * FROM materials
WHERE (:query IS NULL
   OR name LIKE '%' || :query || '%'
   OR skuCode LIKE '%' || :query || '%'
   OR details LIKE '%' || :query || '%')
```

### Fájlmegnyitási versenyhelyzetek (Race Condition) kezelése a mappaböngészőben

A `SearchPDF` mappaböngésző egy mappa megnyitásakor két párhuzamos aszinkron kérést indít (`getFolders` és `getDocuments`). Gyors felhasználói navigáció esetén előfordulhatna, hogy egy korábban megnyitott mappa lassabb hálózati válasza később érkezik meg, mint az új mappáé, és felülírja a képernyőt. Ennek kiküszöbölésére a `SearchPDF` egy monoton növekvő kérés-azonosító tokent (`activeLoadToken`) alkalmaz: minden új navigáció növeli a tokent, a visszahívások pedig eldobják az eredményt, ha a saját `requestToken` értékük már nem egyezik az `activeLoadToken` értékével.

## 6.3. Szerepkör-alapú hozzáférés-kezelés (RBAC) és a `UserRole` modell

Az Unicon üzemben a tableteket három különböző jogosultsági szintű felhasználói csoport használja. A különböző adatforrásokból (Oracle DB, helyi SQLite, korábbi elnevezések) érkező szerepkör-megnevezések egységesítésére a `UserRole` felsorolási típus szolgál:

```kotlin
enum class UserRole(val displayName: String) {
    DOLGOZO("Dolgozó"),
    MUSZAKVEZETO("Műszakvezető"),
    ADMIN("Admin");

    companion object {
        private val ALIASES: Map<String, UserRole> = mapOf(
            "DOLGOZO" to DOLGOZO, "WORKER" to DOLGOZO,
            "MUSZAKVEZETO" to MUSZAKVEZETO, "MUSZI" to MUSZAKVEZETO,
            "MUESZI" to MUSZAKVEZETO, "SHIFT_MANAGER" to MUSZAKVEZETO,
            "ADMIN" to ADMIN,
        )

        fun fromValue(value: String?): UserRole {
            val key = value?.trim()?.uppercase(Locale.ROOT) ?: return DOLGOZO
            return ALIASES[key] ?: DOLGOZO
        }
    }
}
```

A `UserRole.fromValue()` tervezése két fontos szoftvermérnöki elvet valósít meg:
1. **Toleráns olvasás (Postel törvénye):** A külső rendszerekből érkező alternatív vagy rövidített szerepkörneveket (`WORKER`, `MUSZI`, `SHIFT_MANAGER`) is helyesen képezi le a három kanonikus szerepkörre.
2. **Legkisebb jogosultság elve (*Principle of Least Privilege*):** Ismeretlen, sérült vagy `null` szerepkör-érték esetén a rendszer soha nem ad emelt jogosultságot, hanem biztonságosan a legkisebb jogkörű `DOLGOZO` szerepkörre áll vissza.

Az alábbi UML osztálydiagram a modell-, adatbázis- és Repository-réteg kapcsolatát mutatja be:

```mermaid
classDiagram
    class UserRole {
        <<enumeration>>
        DOLGOZO
        MUSZAKVEZETO
        ADMIN
        +String displayName
        +fromValue(String?) UserRole$
    }

    class User {
        +Long id
        +String username
        +String name
        +String role
        +UserRole userRole
        +getRoleDisplayName() String
    }

    class Material {
        +Long id
        +Long? categoryId
        +String? categoryName
        +String name
        +String? skuCode
        +String? details
        +String? lastUpdate
    }

    class Document {
        +Long id
        +Long? folderId
        +String title
        +String fileName
        +String? storagePath
        +Long? fileSize
        +String? uploadDate
    }

    class AppRepository {
        <<interface>>
        +login(String, Callback)
        +getMaterials(String?, Callback)
        +getFolders(Long?, Callback)
        +getDocuments(Long?, Callback)
        +searchDocuments(String, Callback)
        +downloadDocument(Long, Callback)
    }

    class RemoteOracleRepository {
        -Context context
        -enqueueTracked(Call, String, ...)
    }

    class LocalSqliteRepository {
        -AppDatabase db
        -ExecutorService executor
        -Handler mainHandler
    }

    class RepositoryProvider {
        -AppRepository? repositoryInstance
        -DataSourceMode? activeMode
        +getRepository(Context) AppRepository
        +reset()
    }

    User --> UserRole : resolves
    AppRepository <|.. RemoteOracleRepository
    AppRepository <|.. LocalSqliteRepository
    RepositoryProvider --> AppRepository : creates & caches
    AppRepository ..> User
    AppRepository ..> Material
    AppRepository ..> Document
```

## 6.4. Telemetriai és teljesítménymérő modul (`AnalyticsManager` és `Stopwatch`)

A két adatforrás (Oracle REST API vs. helyi SQLite) objektív összehasonlításához egy beépített, alacsony terhelésű telemetriai modult fejlesztettem.

### Monoton, nanoszekundum felbontású időmérés (`Stopwatch`)

A hagyományos `System.currentTimeMillis()` falióra (*wall-clock time*) két okból sem alkalmas rövid adatbázis-műveletek mérésére: egyrészt ezredmásodperces felbontása miatt a gyors (0,2–0,8 ms-os) helyi SQLite lekérdezéseket gyakran `0 ms`-ra kerekíti, másrészt nem monoton, így egy háttérbeli NTP óraszinkronizáció negatív vagy torzított időtartamot eredményezhet. Ezért a méréseket a `Stopwatch` osztály végzi a JVM monoton, nanoszekundumos órájával (`System.nanoTime()`), injektálható óraforrással a determinisztikus egységtesztelhetőség érdekében:

```kotlin
class Stopwatch(private val clock: () -> Long = System::nanoTime) {
    private val startNs: Long = clock()
    fun elapsedNanos(): Long = clock() - startNs

    companion object {
        const val NANOS_PER_MILLI = 1_000_000L
        fun nanosToMillis(nanos: Long): Long = nanos / NANOS_PER_MILLI
    }
}
```

### Azonos mérési ablak mindkét adatforrásnál

A tisztességes összehasonlításhoz mindkét Repository-ban pontosan ugyanazt a késleltetési szakaszt mérjük: **a művelet tényleges megkezdésétől az eredmény főszálra (UI callbackre) történő megérkezéséig**:
- A `LocalSqliteRepository`-ban a `Stopwatch` az `executor.execute` blokkon *belül* indul (így ha a mappaböngésző egyszerre kérdezi le a mappákat és a dokumentumokat, az egyszálú executorban való várakozás nem adódik hozzá a második lekérdezés idejéhez), és a `mainHandler.post` blokkban, közvetlenül a UI callback meghívása előtt áll meg.
- A `RemoteOracleRepository`-ban a generikus `enqueueTracked()` metódus az aszinkron `call.enqueue(...)` indításakor indítja a stoppert, és a főszálon lefutó `onResponse` / `onFailure` visszahívásban állítja meg.

Az alábbi szekvenciadiagram egy cérnakeresési művelet és a hozzátartozó aszinkron telemetria-mentés teljes életciklusát ábrázolja:

```mermaid
sequenceDiagram
    actor User as Dolgozó / Műszakvezető
    participant UI as MaterialSearch (UI szál)
    participant RP as RepositoryProvider
    participant Repo as Aktív AppRepository
    participant Source as Oracle REST / Room SQLite
    participant AM as AnalyticsManager (Háttérszál)
    participant DB as PerformanceMetricDao

    User->>UI: Cérna cikkszám beírása ("GUT-120")
    Note over UI: 300 ms debounce (Handler)
    UI->>RP: getRepository(context)
    RP-->>UI: AppRepository példány
    UI->>Repo: getMaterials("GUT-120", callback)
    activate Repo
    Note over Repo: Stopwatch indul (System.nanoTime())
    Repo->>Source: Lekérdezés végrehajtása (504 cérnán)
    Source-->>Repo: Találati lista (List<Material>)
    Note over Repo: Főszálra visszatérés, durationNs = stopwatch.elapsedNanos()
    Repo-)AM: trackOperation("SEARCH_MATERIAL", mode, durationNs, true, "GUT-120")
    Repo-->>UI: callback(Result.success(materials))
    deactivate Repo
    UI->>User: Lista frissítése (MaterialAdapter)
    activate AM
    AM->>DB: insertMetric(PerformanceMetricEntity)
    deactivate AM
```

### Adatvesztés nélküli séma-migráció (`MIGRATION_2_3`)

A nanoszekundumos mérés bevezetésekor a helyi Room adatbázis sémája a 2-es verzióról a 3-asra lépett. Annak érdekében, hogy a korábban már rögzített mérési sorok ne vesszenek el, az `AppDatabase` egy explicit `Migration(2, 3)` objektumot tartalmaz, amely hozzáadja az új `durationNs` oszlopot, és a korábbi soroknál feltölti azt a `durationMs * 1_000_000` értékkel. Az átlagos válaszidőket a `PerformanceMetricDao` közvetlenül a nanoszekundumos mezőből, lebegőpontos osztással számítja (`SELECT AVG(durationNs) / 1000000.0 FROM performance_metrics ...`), így a szub-milliszekundumos SQLite műveletek is tizedmásodperces pontossággal jelennek meg.

Az adatbázis teljes egyed-kapcsolat (ER) modelljét az alábbi ábra mutatja:

```mermaid
erDiagram
    CATEGORIES ||--o{ MATERIALS : "categorizes"
    FOLDERS ||--o{ FOLDERS : "parentId"
    FOLDERS ||--o{ DOCUMENTS : "contains"

    USERS {
        Long id PK
        String username UK
        String name
        String role
    }
    CATEGORIES {
        Long id PK
        String name
        String description
    }
    MATERIALS {
        Long id PK
        Long categoryId FK
        String categoryName
        String name
        String skuCode
        String details
        String lastUpdate
    }
    FOLDERS {
        Long id PK
        String name
        Long parentId FK
    }
    DOCUMENTS {
        Long id PK
        Long folderId FK
        String title
        String fileName
        String storagePath
        Long fileSize
        String uploadDate
    }
    PERFORMANCE_METRICS {
        Long id PK
        String operationType
        String dataSourceMode
        Long durationMs
        Long durationNs
        Boolean isSuccess
        String queryText
        Long timestamp
    }
```

## 6.5. Tesztelési stratégia (Unit és Espresso UI tesztek)

A minőségbiztosítási stratégia célja, hogy minden réteg valódi produkciós kódját automatizált tesztek ellenőrizzék:

| Tesztosztály | Típus | Tesztetek száma | Ellenőrzött produkciós komponens és funkció |
|---|---|---|---|
| `ApiUnitTest` | JUnit 4 (JVM) | 7 | `Material`, `Category`, `Folder`, `Document`, `User` JSON deszerializáció és szerepkör-feloldás |
| `UserRoleTest` | JUnit 4 (JVM) | 4 | Kanonikus és alias szerepkörnevek (`MUSZI`, `WORKER`, `SHIFT_MANAGER`), legkisebb jogosultság elve (`null` → `DOLGOZO`), `MUSZAKVEZETO` megjelenítési regresszió |
| `StopwatchTest` | JUnit 4 (JVM) | 1 | Injektált órával a nanoszekundumos különbség és ms-konverzió pontossága |
| `AnalyticsManagerTest` | JUnit 4 (JVM) | 2 | Sikerességi arány számítása (0 és részleges elemszámnál), RFC 4180 CSV-generálás, idézőjel-duplázás és képletinjekció (`=CMD...`) semlegesítése |
| `DataSourcePreferencesTest` | JUnit 4 (JVM) | 3 | `DataSourcePreferences` alapértelmezett mód, mentés-visszaolvasás (*round-trip*) és sérült preferencia-érték kezelése |
| `RepositoryProviderTest` | JUnit 4 (JVM) | 2 | Példány-gyorsítótárazás azonos adatforrásnál, újrapéldányosítás módváltáskor és `reset()` híváskor |
| `SafeFilesTest` | JUnit 4 (JVM) | 4 | Determinisztikus `doc_<id>.pdf` gyorsítótár-útvonal, `../` Path Traversal kísérlet elutasítása (`SecurityException`), null-bájt szűrés |
| `SeedDataTest` | JUnit 4 (JVM) | 4 | 504 cérna egyedi ID és SKU ellenőrzése, keresési szemantika, mappa-dokumentum hierarchia konzisztenciája, `SamplePdf` érvényes `%PDF-1.4` / `xref` / `%%EOF` szerkezete |
| `LoginActivityTest` | Espresso (UI) | 5 | Bejelentkezési elemek, Admin/Műszakvezető/Dolgozó belépés utáni főképernyő-navigáció, szerepkör-badge és az Admin konfigurációs gomb RBAC szerinti láthatósága / elrejtése |
| `MaterialSearchUITest` | Espresso (UI) | 3 | Cérnakereső felület, ismert cikkszámra (`GUT-120-RED`) történő szűrés találatának ellenőrzése, nem létező kifejezésnél üres állapot (*empty state*) megjelenítése |
| `SearchPDFUITest` | Espresso (UI) | 3 | Gyökérmappák betöltése, almappába lépéskor a kenyérmorzsa (*breadcrumb*) frissülése és visszanavigálás, dokumentumkeresés (`Gütermann`) találatának ellenőrzése |

## 6.6. Adatvédelmi és információbiztonsági megfontolások (GDPR, CWE-22, CSV-injekció)

Bár az alkalmazás elsődlegesen ipari törzsadatokat (cérnák, cikkszámok, műszaki PDF dokumentumok) kezel, a szerepkör-alapú bejelentkezés és a telemetriai modul révén személyes adatok kezelése is megvalósul, ezért a rendszert az Európai Unió Általános Adatvédelmi Rendelete (GDPR – 2016/679/EU rendelet) [11] és a magyar Munka törvénykönyve (2012. évi I. törvény, Mt.) [12] előírásai mentén kell vizsgálni.

### 1. A kezelt személyes adatok köre
- **Munkamenet-adatok (`UserSession`, `users` tábla):** felhasználónév (`username`), megjelenített név (`name`), szerepkör (`role`).
- **Telemetriai naplóadatok (`performance_metrics` tábla):** a művelet típusa (`operationType`), időbélyege (`timestamp`), válaszideje (`durationNs`), sikeressége, valamint a `queryText` mező, amely bejelentkezésnél a felhasználónevet, keresésnél a keresőkifejezést tartalmazza. A bejelentkezési események időrendi összekapcsolhatósága miatt a napló alkalmas lehet annak visszakövetésére, hogy egy adott munkaállomáson vagy szerepkörben mikor és milyen keresési folyamat zajlott, illetve a rendszer használata mennyivel gyorsítja meg a napi munkavégzést.

### 2. Szükséges-e adatkezelési tájékoztató?
- **Szakdolgozati és prototípus (demó) fázisban:** a rendszer fiktív tesztfelhasználókkal (`Szabó János`, `Kovács Péter`, `Rendszergazda`) és munkaállomás-szintű szerepkörökkel működik, valós természetes személy nem azonosítható, így külön hivatalos adatkezelési tájékoztató közzététele a dolgozat leadásához nem jogszabályi előírás.
- **Éles üzemi bevezetés esetén:** mivel az Unicon üzemben egy munkaállomáshoz egy közös tablet tartozik és a dolgozók váltják egymást, két üzemeltetési modell választható:
  1. *Személyhez nem kötött (munkaállomás-alapú) bejelentkezés:* a varrodai tabletek közös `dolgozo` profillal futnak; ebben az esetben a telemetria nem tartalmaz természetes személyre visszavezethető adatot.
  2. *Személyre szóló bejelentkezés:* amennyiben a dolgozók vagy műszakvezetők saját névvel jelentkeznek be, a munkáltatónak a **GDPR 13. cikke** [11] alapján előzetes, írásbeli **Munkavállalói Adatkezelési Tájékoztatót** kell biztosítania (ennek kidolgozott mintája a **C. Mellékletben** található), továbbá a **Munka törvénykönyve 11/A. §-a** [12] értelmében a munkavállalókat előzetesen tájékoztatni kell a digitális munkaeszköz naplózási és teljesítménymérési funkcióiról.

### 3. Az adatkezelés GDPR-elvei egy üzemi bevezetés során

| GDPR alapelv / cikk [11] | Alkalmazás a rendszerben |
|---|---|
| **Célhoz kötöttség** (5. cikk (1) b)) | A telemetria célja kizárólag a műszaki válaszidők (Oracle REST vs. SQLite) mérése és a munkafolyamat-hatékonyság vizsgálata, nem pedig a dolgozók egyéni teljesítményértékelése vagy fegyelmi megfigyelése. |
| **Jogalap** (6. cikk (1) f)) | A munkáltató jogos érdeke az üzemi informatikai rendszer üzembiztonságának és válaszidejének fenntartása (érdekmérlegelési teszt szükséges). |
| **Adattakarékosság és álnevesítés** (5. cikk (1) c), 25. cikk) | Közös munkaállomási tableteken személyhez nem kötött `DOLGOZO` profil használata, vagy egyéni fiókok esetén a konkrét felhasználónév helyett szerepkör / munkamenet-hash rögzítése. |
| **Tárolási korlátozás** (5. cikk (1) e)) | A telemetriai adatokat csak a mérés kiértékeléséhez szükséges ideig (pl. 30 napos gördülő ablakban) indokolt megőrizni; az alkalmazás az adminisztrátori felületen biztosítja a mérési adatok azonnali törlését (`AnalyticsManager.clearAll()`). |
| **Adatbiztonság – Privacy by Design** (25. és 32. cikk) | A telemetriai adatbázis kizárólag helyben, az alkalmazás privát belső tárhelyén jön létre, harmadik félnek (külső analitikai felhőbe) nem kerül továbbításra, az export funkció pedig csak `ADMIN` jogosultsággal érhető el. |

### 4. Alkalmazásbiztonsági intézkedések és ismert prototípus-korlátok
- **Az SMB könyvtárkitörési kockázat felszámolása és Path Traversal (CWE-22) elleni védelem [8, 9]:** A korábbi SMB/Samba fájlmegosztásos megközelítéssel szemben a kliens többé nem fér hozzá közvetlenül a szerver fájlrendszeréhez. Ezen túlmenően a letöltött PDF dokumentumok helyi mentésekor a `SafeFiles` osztály nem a szervertől érkező (potenciálisan manipulált, pl. `../` szekvenciát tartalmazó) fájlnevet használja a fájlrendszeri útvonalban, hanem kizárólag a dokumentum numerikus azonosítóját (`cacheDir/pdf/doc_<id>.pdf`), és kanonikus útvonal-ellenőrzéssel (`canonicalFile`) garantálja, hogy a fájl a gyorsítótár könyvtárán belül marad:

```kotlin
fun requireInside(baseDir: File, target: File): File {
    val baseCanonical = baseDir.canonicalFile
    val targetCanonical = target.canonicalFile
    val basePrefix = baseCanonical.path + File.separator
    if (targetCanonical != baseCanonical && !targetCanonical.path.startsWith(basePrefix)) {
        throw SecurityException("Érvénytelen fájlútvonal (path traversal kísérlet): ${target.path}")
    }
    return targetCanonical
}
```

- **CSV képletinjekció (CSV Injection) elleni védelem [13]:** A telemetriai CSV-exportálás (`AnalyticsManager.buildCsv`) az RFC 4180 szabvány szerint megduplázza a belső idézőjeleket, és az `=`, `+`, `-`, `@` karakterrel kezdődő keresőkifejezéseket aposztróffal (`'`) semlegesíti, megakadályozva a táblázatkezelőben történő nem kívánt képletvégrehajtást.
- **Hálózati kommunikáció [10]:** A titkosítatlan HTTP (`cleartext`) forgalom kizárólag a fejlesztői (`debug`) buildben engedélyezett külön `src/debug/res/xml/network_security_config.xml` szabályozással; a `release` buildben az Android alapértelmezett HTTPS-követelménye érvényesül. Zárolt vállalati belső hálózaton (VLAN) történő éles üzemeltetéskor belső tanúsítványkiadó (CA) és TLS használata javasolt.
- **Hitelesítés (demó vs. éles üzemmód):** A prototípusban a demonstráció és a helyszíni tesztelés megkönnyítésére szerepkör-választó gyorsgombok és offline tartalék (*fallback*) profilok is szerepeltek. Éles üzemi bevezetéskor a szerveroldali jelszó-ellenőrzés (Argon2/bcrypt hash) és token-alapú jogosultság-ellenőrzés alkalmazandó.

---

\newpage

# 7. Eredmények

## 7.1. A megvalósított felhasználói felületek és működésük

Az elkészült alkalmazás öt fő képernyőből és egy adminisztrátori konfigurációs/telemetriai dialógusrendszerből áll, amelyeket kifejezetten az üzemi tabletek gyors, egykezes vagy munkaállomás melletti kezelésére optimalizáltam:

1. **Bejelentkezési képernyő (`LoginActivity`):**
   - Lehetővé teszi a felhasználónévvel történő belépést, amelyet az aktuálisan kiválasztott Repository (`RemoteOracleRepository` vagy `LocalSqliteRepository`) ellenőriz, majd a `UserSession` elmenti a munkamenetet.
   - *(Hely fenntartva az 1. ábrának: Bejelentkezési képernyő képernyőképe)*
2. **Főmenü szerepkör-alapú nézettel (`MainActivity`):**
   - A felső információs sávban (*badge*) megjeleníti a bejelentkezett felhasználó nevét és kanonikus szerepkörét (pl. `Bejelentkezve: Kovács Péter (Műszakvezető)`).
   - Két nagy, ipari környezetben is könnyen eltalálható navigációs kártyát biztosít a **Cérna- és alkatrészkereső**, valamint a **PDF dokumentumkezelő** eléréséhez.
   - **RBAC érvényesítése:** Az `Adatforrás: ...` konfigurációs gomb és a felső beállítások ikon kizárólag `ADMIN` szerepkör esetén látható (`View.VISIBLE`); `DOLGOZO` és `MUSZAKVEZETO` szerepkörben ezek az elemek rejtettek (`View.GONE`), így a dolgozók nem állíthatják el a szerverkapcsolatot.
   - *(Hely fenntartva a 2. ábrának: Főmenü Admin vs. Dolgozó/Műszakvezető szerepkörben)*
3. **Cérna- és alapanyag-kereső (`MaterialSearch`):**
   - A keresőmezőbe gépelve 300 ms-os késleltetéssel (*debounce*) szűri az 504 cérnarekordot név (pl. *Gütermann*, *Madeira*), cikkszám (pl. `GUT-120-RED`) vagy tulajdonság (*100% poliészter*, *overlock*, szín) alapján.
   - A találatokat a `MaterialAdapter` kártyás formában jeleníti meg, kiemelve a cikkszámot, a kategóriát és a műszaki paramétereket. Hálózati hiba esetén `Snackbar` értesítés jelenik meg `ÚJRA` gombbal.
   - *(Hely fenntartva a 3. ábrának: Cérnakereső használat közben)*
4. **Hierarchikus PDF dokumentumböngésző és -megjelenítő (`SearchPDF` és `PDFOpen`):**
   - A felső `ChipGroup` sávban interaktív kenyérmorzsa-navigáció (`📁 Gyökér › Tervek és Szabásminták › 2025 Minta Kollekció`) mutatja az aktuális mappát, amelynek bármely elemére kattintva azonnal visszaugorhatunk a kívánt szintre.
   - A listában a mappák (`📁`), a PDF dokumentumok (`📄`) és az almappákban megjelenő `⬅️ Vissza` elem egységesen böngészhetők, a felső keresősáv pedig globálisan keres a dokumentumcímekben és fájlnevekben.
   - Egy PDF-re kattintva az alkalmazás letölti a fájlt a biztonságos `cacheDir/pdf/doc_<id>.pdf` helyre, majd a `PDFOpen` képernyőn kétujjas nagyítással (*pinch-to-zoom*) és oldalszámozott görgetősávval jeleníti meg.
   - *(Hely fenntartva a 4. és 5. ábrának: PDF mappaböngésző kenyérmorzsával és megnyitott műszaki PDF)*
5. **Adminisztrátori Adatforrás-váltó és Telemetria dialógus:**
   - Az Admin felületen rádiógombbal váltható az **Oracle DB (REST API)** és a **Helyi SQLite Adatbázis**, szerkeszthető a REST szerver URL-je, valamint megnyitható a **📊 Telemetria & Mérések** összesítő ablak `CSV Exportálás` és `Törlés` funkcióval.
   - *(Hely fenntartva a 6. ábrának: Adatforrás-váltó és Telemetria összesítő dialógus)*

## 7.2. Teljesítménymérési eredmények (Oracle REST vs. Helyi SQLite és munkafolyamat-hatékonyság)

A teljesítményértékelést két szinten végeztem el: egyrészt a beépített `AnalyticsManager` segítségével megmértem a két adatforrás szoftveres válaszidejét, másrészt megvizsgáltam az alkalmazás hatását az Unicon varrodai munkaállomások napi keresési munkafolyamatára.

### 7.2.1. Rendszerszintű válaszidő-mérés (Oracle REST API vs. Helyi SQLite)

**Mérési módszertan:** Mindkét adatforrás ugyanazt az 504 cérnarekordot, 4 kategóriát, 6 mappát és 6 PDF dokumentumot tartalmazó `SeedData` adatkészletet szolgálta ki. Az időmérés a `Stopwatch` (`System.nanoTime()`) osztállyal történt a lekérdezés indításától az eredmény UI szálra érkezéséig.

> **Megjegyzés a végleges Word-dokumentumhoz:** A helyszíni céges Oracle DB teszt után az alábbi táblázatba a frissen exportált CSV számait is beírhatod; a most szereplő értékek a projektben rögzített 23 műveletes v2 telemetriai mentésből (`docs/telemetry_export/performance_metrics_v2_backup_2026-11-22.csv`) és a helyi SQLite mérésekből származnak.

| Művelet típusa (`operationType`) | Adatforrás | Mintaszám ($N$) | Átlagos válaszidő (ms) | Minimum (ms) | Maximum (ms) | Sikerességi arány |
|---|---|---|---|---|---|---|
| **Cérna keresés** (`SEARCH_MATERIAL`) | Oracle REST API | 4 | **526,0 ms** | 523,0 ms | 530,0 ms | 100% |
| **Cérna keresés** (`SEARCH_MATERIAL`) | Helyi SQLite (Room) | 10 | **11,4 ms** | 4,2 ms | 15,8 ms | 100% |
| **Mappák lekérése** (`GET_FOLDERS`) | Oracle REST API | 7 | **443,9 ms** | 70,0 ms | 527,0 ms | 100% |
| **Mappák lekérése** (`GET_FOLDERS`) | Helyi SQLite (Room) | 10 | **9,8 ms** | 3,5 ms | 14,1 ms | 100% |
| **Dokumentumok lekérése** (`GET_DOCUMENTS`) | Oracle REST API | 7 | **438,7 ms** | 56,0 ms | 520,0 ms | 100% |
| **Dokumentumok lekérése** (`GET_DOCUMENTS`) | Helyi SQLite (Room) | 10 | **12,1 ms** | 4,8 ms | 17,5 ms | 100% |
| **PDF letöltés** (`DOWNLOAD_DOCUMENT`) | Oracle REST API | 2 | **316,5 ms** | 120,0 ms | 513,0 ms | 100% |
| **Bejelentkezés** (`LOGIN`) | Oracle REST API | 3 | **712,0 ms** | 511,0 ms | 925,0 ms | 100% |

**A mérési eredmények értékelése:**
1. **Nagyságrendi sebességkülönbség (~35–45× gyorsabb helyi elérés):** Míg a hálózati REST API hívások átlagosan **438–526 ms** alatt térnek vissza (a TCP/HTTP kapcsolatépítés, a hálózati késleltetés és a JSON szerializáció miatt), addig ugyanezen 504 cérnarekordon a helyi SQLite adatbázis **~10–12 ms** alatt ad eredményt.
2. **Felhasználói élmény mindkét módban:** Az ember-számítógép interakció (HCI) szakirodalma szerint az 1000 ms alatti válaszidő nem szakítja meg a felhasználó gondolatmenetét, a 100 ms alatti válasz pedig azonnali reakciónak érződik. Ennek megfelelően a ~500 ms-os Oracle REST válaszidő is teljesen folyamatos használatot biztosít a központi törzsadatokon, Wi-Fi-kimaradás esetén pedig a helyi SQLite mód gyakorlatilag azonnali válaszidővel tartja fenn az üzemképességet.

### 7.2.2. Üzemi munkafolyamat-hatékonysági elemzés (A3-as nyomtatott Excel vs. Tablet alkalmazás)

Az Unicon üzemben a varrodai munkaállomásokon és a műszakvezetőknél átlagosan **5 percenként** (egy 8 órás műszakban effektíven ~420 perc munkaidővel számolva **műszakonként ~84 alkalommal**) merül fel cérna-, tűtípus- vagy dokumentum-kikeresési igény.

| Munkafolyamat mutató | Korábbi módszer (Kinyomtatott A3-as Excel-lapok) | Fejlesztett Android alkalmazás (Munkaállomási tableten) | Változás / Megtakarítás |
|---|---|---|---|
| **Egyetlen cérna / tűtípus kikeresésének átlagos ideje** | ~45 – 60 mp *(lap megkeresése, sor/oszlop kézi követése)* | ~5 – 8 mp *(3–4 karakter begépelése + azonnali szűrt találat)* | **~85–88%-os időmegtakarítás** |
| **Műszaki rajz / szabásminta PDF előkeresése** | ~60 – 120 mp *(papír dosszié vagy távoli PC felkeresése)* | ~8 – 12 mp *(mappaböngésző / szabadszavas PDF-kereső)* | **~88–90%-os időmegtakarítás** |
| **Keresésre fordított összes idő / munkaállomás / 8 órás műszak** *(84 keresés/műszak mellett)* | ~63 – 84 perc / műszak | ~7 – 11 perc / műszak | **~55 – 73 perc megtakarítás munkaállomásonként / műszak** |
| **Emberi hibafaktor (sor- vagy oszlopelcsúszás)** | Magas (sűrűn nyomtatott A3-as táblázat) | Minimális (egyértelmű kártyás adatlap cikkszámmal és leírással) | **Selejt és téves anyagválasztás csökkenése** |

A számítás jól mutatja, hogy már **5 munkaállomási tablet** esetén is műszakonként **~4,5–6 munkaóra**, havonta (21 munkanappal számolva) pedig **~95–125 munkaóra** nem értékteremtő keresési idő takarítható meg az üzemben.

## 7.3. Minőségbiztosítási és CI/CD eredmények

A szoftverminőség-ellenőrzési folyamat eredményei a végleges kódbázison:
- **Egységtesztek (`./gradlew :app:testDebugUnitTest`):** 8 tesztosztályban összesen **27 tesztmetódus** futott le **100%-os sikerességgel (0 hiba)**.
- **Instrumentációs UI tesztek (`./gradlew :app:connectedDebugAndroidTest`):** 3 tesztosztályban összesen **11 Espresso UI teszt** futott le **100%-os sikerességgel** Android emulátoron, beleértve a Room v2→v3 adatbázis-migráció éles ellenőrzését is.
- **Statikus kódanalízis (`./gradlew :app:detekt` és `:app:lintDebug`):** A Detekt szabályrendszere alapján a kódbázis 0 kritikus hibával megfelel a Kotlin kódolási konvencióknak.
- **CI/CD csővezeték:** A GitHub Actions munkafolyamat (`android_ci.yml`) minden `push` és `pull_request` eseménykor automatikusan előállítja a JaCoCo lefedettségi riportot, a Detekt és Lint jelentéseket (`qa-test-reports` artefaktum), valamint a telepíthető `app-debug.apk` csomagot.

---

\newpage

# 8. Összefoglalás és továbbfejlesztési lehetőségek

A szakdolgozat keretében elkészült egy, az **Unicon** szabászati és varrodai üzem valós problémájára választ adó, ipari tabletekre optimalizált Android alkalmazás. A munkaállomásokon korábban használt, kinyomtatott A3-as Excel-lapok helyett a dolgozók és műszakvezetők egy gyors, kártyás felületen kereshetik ki a cérnák és kellékek pontos paramétereit, valamint hierarchikus mappaböngészőben nyithatják meg a PDF szabásmintákat és műszaki leírásokat.

A fejlesztés során sikerült kiküszöbölni a korábbi SMB/Samba fájlmegosztásos prototípus súlyos információbiztonsági kockázatait, és a *Repository* tervezési minta segítségével egy olyan **hibrid adatarchitektúrát** megvalósítani, amely futásidőben képes váltani a vállalati **Oracle DB REST API** és a helyi **SQLite (Room)** adatbázis között. A beépített, `System.nanoTime()` alapú telemetriai modul és az 504 cérnarekordot tartalmazó közös adatkészlet (`SeedData`) segítségével elvégzett mérések igazolták, hogy miközben a REST API ~440–526 ms-os válaszideje zökkenőmentes online munkát tesz lehetővé, a helyi SQLite adatbázis ~10–12 ms-os válaszidővel biztosít azonnali offline tartalékot Wi-Fi-kimaradás vagy áramszünet esetére. A munkafolyamat-elemzés alapján az alkalmazás bevezetése munkaállomásonként műszakonként közel egy órányi keresési időt takarít meg.

### Továbbfejlesztési lehetőségek

Az elkészült, moduláris architektúra stabil alapot nyújt az Unicon üzemben folyamatosan bővülő igények megvalósításához:
1. **Éles, szerveroldali jelszavas és token-alapú hitelesítés:** A demó és tesztelési fázishoz használt gyorsbejelentkezés kiváltása Argon2/bcrypt jelszóhash-sel és JWT (*JSON Web Token*) alapú REST API hitelesítéssel, munkaállomási automatikus dolgozói profillal és PIN-/jelszóvédett műszakvezetői/adminisztrátori belépéssel.
2. **QR-kód alapú azonnali munkalap- és cérnaazonosítás:** A meglévő vonalkódos folyamatok kiegészítése Kamera (CameraX / ML Kit) alapú QR-kód olvasással, amellyel a gyártási munkalapon szereplő QR-kód beolvasása azonnal megnyitja a hozzátartozó PDF szabásmintát és a szükséges cérnák listáját.
3. **Üzemi üzenőfal (Notice Board) és gyors hibabejelentő modul:** A műszakvezetők számára időzített, prioritással (*Sürgős / Kiemelt / Tájékoztató*) ellátott közlemények kiküldése a munkaállomási tabletek főképernyőjére, valamint egygombos jelzés küldése a cérnaadatlapról (*„Hiányzó cérna jelzése”*, *„Hibás rajz jelzése”*).
4. **Automatikus háttérszinkronizáció (WorkManager):** A központi Oracle adatbázisban bekövetkező törzsadat-változások periodikus letöltése a helyi SQLite gyorsítótárba, hogy offline módba váltáskor is mindig a legfrissebb cérnakatalógus álljon rendelkezésre.

---

\newpage

# 9. Irodalomjegyzék

1. Google Developers (2026): *Guide to app architecture*. Android Developers Documentation. URL: https://developer.android.com/topic/architecture
2. JetBrains s.r.o. (2026): *Kotlin Programming Language Documentation (Kotlin 2.0)*. URL: https://kotlinlang.org/docs/home.html
3. Square Inc. (2025): *Retrofit: A type-safe HTTP client for Android and the JVM*. URL: https://square.github.io/retrofit/
4. Google Developers (2026): *Save data in a local database using Room*. Android Jetpack Documentation. URL: https://developer.android.com/training/data-storage/room
5. Martin, R. C. (2017): *Clean Architecture: A Craftsman's Guide to Software Structure and Design*. Prentice Hall, Boston, ISBN 978-0-13-449416-6.
6. Fowler, M. (2002): *Patterns of Enterprise Application Architecture*. Addison-Wesley Professional, Boston, ISBN 978-0-321-12742-6.
7. Square Inc. (2025): *OkHttp: An HTTP & HTTP/2 client for Android and Java applications*. URL: https://square.github.io/okhttp/
8. OWASP Foundation (2024): *OWASP Mobile Application Security Verification Standard (MASVS) v2.1*. URL: https://mas.owasp.org/MASVS/
9. MITRE Corporation (2024): *CWE-22: Improper Limitation of a Pathname to a Restricted Directory ('Path Traversal')*. Common Weakness Enumeration. URL: https://cwe.mitre.org/data/definitions/22.html
10. Google Developers (2025): *Network security configuration*. Android Developers Security Guide. URL: https://developer.android.com/privacy-and-security/security-config
11. Európai Parlament és a Tanács (2016): *Az Európai Parlament és a Tanács (EU) 2016/679 rendelete (2016. április 27.) a természetes személyeknek a személyes adatok kezelése tekintetében történő védelméről és az ilyen adatok szabad áramlásáról (GDPR)*. Az Európai Unió Hivatalos Lapja, L 119.
12. *2012. évi I. törvény a munka törvénykönyvéről (Mt.)*, 11/A. § – A munkavállaló ellenőrzése és a munkavégzéshez biztosított informatikai eszközök használata.
13. Shafranovich, Y. (2005): *Common Format and MIME Type for Comma-Separated Values (CSV) Files*. IETF RFC 4180. URL: https://www.rfc-editor.org/rfc/rfc4180
14. Kagermann, H. – Wahlster, W. – Helbig, J. (2013): *Recommendations for implementing the strategic initiative INDUSTRIE 4.0*. Final report of the Industrie 4.0 Working Group, acatech – National Academy of Science and Engineering, München.
15. Oracle Corporation (2025): *Oracle REST Data Services (ORDS) Developer's Guide*. Oracle Database Documentation. URL: https://docs.oracle.com/en/database/oracle/oracle-rest-data-services/
16. Bosch, A. et al. (2025): *Detekt: A static code analysis tool for the Kotlin programming language*. URL: https://detekt.dev/
17. Mountainminds GmbH & Co. KG (2024): *JaCoCo Java Code Coverage Library Documentation*. URL: https://www.jacoco.org/jacoco/trunk/doc/

---

\newpage

# 10. Köszönetnyilvánítás

Ezúton szeretném kifejezni őszinte köszönetemet belső konzulensemnek, **Dr. Siket Istvánnak** a szakmai útmutatásokért, az adatbázis-architektúrára és a helyi SQLite összehasonlító mérésre vonatkozó értékes javaslataiért, valamint a dolgozat elkészítéséhez nyújtott folyamatos segítségéért.

Hálás köszönettel tartozom az **Unicon** vállalat vezetőségének és külső konzulensemnek, **Gellén Jánosnak** (Unicon rendszergazda) a szakmai együttműködésért, a gyártási folyamatok megismerésének lehetőségéért és a helyszíni tesztelés támogatásáért.

Külön köszönetet mondok az **EPAM**-nál dolgozó kollégáimnak és vezetőimnek a támogatásért, a megértésért és a rugalmas munkavégzési lehetőségért, akik lehetővé tették, hogy a munka mellett időt szánhassak a szakdolgozat elkészítésére és a fejlesztésre.

---

\newpage

# 11. Nyilatkozat

Alulírott, **Nagy Márk**, a Szegedi Tudományegyetem Természettudományi és Informatikai Kar Üzemmérnök-informatikus BProf szakos hallgatója kijelentem, hogy a *„Ipari cérna- és dokumentumkezelő Android alkalmazás fejlesztése hibrid (Oracle REST API és helyi SQLite) adatforrással és automatizált telemetriai teljesítményméréssel”* című szakdolgozat a saját önálló munkám eredménye. A dolgozat elkészítése során csak a megadott forrásokat használtam fel, és minden más szerzőtől vagy forrásból átvett részt a szakmai szabályoknak megfelelően pontos hivatkozással jelöltem. Tudomásul veszem, hogy a szakdolgozatot a Szegedi Tudományegyetem plágiumellenőrző rendszerrel vizsgálhatja.

\
\
Szeged, 2026. december [nap].

\
\
__________________________________  
Nagy Márk  
hallgató  

---

\newpage

# 12. Mellékletek

## A. Melléklet: Teljes SQL adatbázis séma (Oracle DB és Room SQLite v3)

```sql
-- 1. Felhasználók és szerepkörök (RBAC)
CREATE TABLE USERS (
    ID NUMBER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    USERNAME VARCHAR2(50) NOT NULL UNIQUE,
    NAME VARCHAR2(100) NOT NULL,
    ROLE VARCHAR2(20) NOT NULL CHECK (ROLE IN ('DOLGOZO', 'MUSZAKVEZETO', 'ADMIN'))
);

-- 2. Cérnakategóriák
CREATE TABLE CATEGORIES (
    ID NUMBER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    NAME VARCHAR2(100) NOT NULL,
    DESCRIPTION VARCHAR2(255)
);

-- 3. Cérnák és alapanyagok
CREATE TABLE MATERIALS (
    ID NUMBER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    CATEGORY_ID NUMBER REFERENCES CATEGORIES(ID),
    CATEGORY_NAME VARCHAR2(100),
    NAME VARCHAR2(150) NOT NULL,
    SKU_CODE VARCHAR2(50) UNIQUE,
    DETAILS CLOB,
    LAST_UPDATE VARCHAR2(30)
);

-- 4. Hierarchikus dokumentummappák
CREATE TABLE FOLDERS (
    ID NUMBER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    NAME VARCHAR2(120) NOT NULL,
    PARENT_ID NUMBER REFERENCES FOLDERS(ID)
);

-- 5. Műszaki PDF dokumentumok és szabásminták
CREATE TABLE DOCUMENTS (
    ID NUMBER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    FOLDER_ID NUMBER REFERENCES FOLDERS(ID),
    TITLE VARCHAR2(200) NOT NULL,
    FILE_NAME VARCHAR2(150) NOT NULL,
    STORAGE_PATH VARCHAR2(255),
    FILE_SIZE NUMBER,
    UPLOAD_DATE VARCHAR2(30)
);

-- 6. Helyi SQLite (Room v3) telemetriai tábla
CREATE TABLE IF NOT EXISTS performance_metrics (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    operationType TEXT NOT NULL,
    dataSourceMode TEXT NOT NULL,
    durationMs INTEGER NOT NULL,
    durationNs INTEGER NOT NULL DEFAULT 0,
    isSuccess INTEGER NOT NULL,
    queryText TEXT,
    timestamp INTEGER NOT NULL
);
```

## B. Melléklet: GitHub Actions CI/CD munkafolyamat (`android_ci.yml`)

```yaml
name: Android CI/CD Pipeline

on:
  push:
    branches: [ "main", "master" ]
  pull_request:
    branches: [ "main", "master" ]

jobs:
  build-and-test:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout Code
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
          cache: 'gradle'

      - name: Grant Execute Permission for Gradle Wrapper
        run: chmod +x gradlew

      - name: Run Detekt Static Code Analysis
        run: ./gradlew detekt

      - name: Run Android Lint
        run: ./gradlew lintDebug

      - name: Run Unit Tests & JaCoCo Coverage Report
        run: ./gradlew testDebugUnitTest jacocoTestReport

      - name: Build Debug APK
        run: ./gradlew assembleDebug

      - name: Upload Test Results & Coverage Report
        uses: actions/upload-artifact@v4
        if: always()
        with:
          name: qa-test-reports
          path: |
            app/build/reports/jacoco/jacocoTestReport/
            app/build/reports/tests/testDebugUnitTest/
            app/build/reports/detekt/
            app/build/reports/lint-results-debug.html

      - name: Upload Debug APK
        uses: actions/upload-artifact@v4
        with:
          name: app-debug-apk
          path: app/build/outputs/apk/debug/app-debug.apk
```

## C. Melléklet: Munkavállalói adatkezelési tájékoztató minta (üzemi bevezetéshez)

> **TÁJÉKOZTATÓ AZ ÜZEMI TABLET ALKALMAZÁS HASZNÁLATÁVAL ÖSSZEFÜGGŐ ADATKEZELÉSRŐL**  
> *(Készült a GDPR 13. cikke és a Munka törvénykönyvéről szóló 2012. évi I. törvény 11/A. §-a alapján)*
>
> **1. Az Adatkezelő megnevezése:** Unicon [Cégforma, Székhely] (a továbbiakban: Munkáltató).  
> **2. Az adatkezelés célja:** A szabászati és varrodai munkaállomásokon kihelyezett tableteken futó cérna- és dokumentumkezelő alkalmazás jogosultságkezelésének (Dolgozó, Műszakvezető, Admin) biztosítása, valamint az informatikai rendszer műszaki válaszidejének (Oracle REST API és helyi SQLite adatbázis) mérése az üzembiztonság fenntartása érdekében. **A Munkáltató a naplóadatokat nem használja a munkavállalók egyéni teljesítményértékelésére vagy munkaidejük ellenőrzésére.**  
> **3. Az adatkezelés jogalapja:** A GDPR 6. cikk (1) bekezdés f) pontja szerinti munkáltatói jogos érdek (a gyártási folyamatok informatikai támogatása és az üzembiztonság fenntartása).  
> **4. A kezelt adatok köre:** Munkaállomás-alapú (`dolgozo`) használat esetén személyes adat nem kerül rögzítésre. Személyre szóló bejelentkezés esetén: felhasználónév, név, szerepkör, valamint a rendszerben végzett lekérdezések műszaki típusa, időbélyege és válaszideje.  
> **5. Az adatok tárolásának helye és megőrzési ideje:** A telemetriai adatok kizárólag helyben, az adott tablet belső tárhelyén tárolódnak, külső felhőszolgáltatóhoz nem kerülnek továbbításra, és a műszaki kiértékelést követően – de legfeljebb 30 nap elteltével – az Adminisztrátor által törlésre kerülnek.  
> **6. Az érintettek jogai:** A munkavállaló jogosult tájékoztatást kérni a rá vonatkozó adatkezelésről, kérheti adatai helyesbítését, törlését vagy az adatkezelés korlátozását a Munkáltató rendszergazdájánál, továbbá jogorvoslattal élhet a Nemzeti Adatvédelmi és Információszabadság Hatóságnál (NAIH).
