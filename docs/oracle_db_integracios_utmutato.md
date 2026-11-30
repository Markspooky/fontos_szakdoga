# Vállalati Oracle DB és Android App Integrációs Útmutató (Helyszíni Teszteléshez)

Ez az útmutató lépésről lépésre leírja, hogyan kell az Android alkalmazást a cég belső hálózatán futó **Oracle adatbázisra** rákötni és letesztelni.

---

## 0. Mielőtt bemész a céghez – Készítsd elő a laptopot és a tabletet!

> [!CAUTION]
> **Nagyon fontos hálózati beállítás (Cleartext HTTP)!**
> Ha a cég belső REST szervere sima `http://` címen érhető el (pl. `http://192.168.1.50:8080/api/`), akkor az [app/src/debug/res/xml/network_security_config.xml](file:///C:/Users/MarkNagy/StudioProjects/fontos_szakdoga/app/src/debug/res/xml/network_security_config.xml) fájlban jelenleg **csak** a `10.0.2.2`, `127.0.0.1` és `localhost` van engedélyezve.
> A helyszíni teszthez a debug konfigurációban engedélyezd a cleartext forgalmat a belső IP-re (vagy a debug buildben ideiglenesen általánosan):
> ```xml
> <network-security-config>
>     <base-config cleartextTrafficPermitted="true" />
> </network-security-config>
> ```
> *(Ezt csak a `src/debug/res/xml/network_security_config.xml`-ben állítsd be, így a release build továbbra is biztonságos marad!)*

**Mit vigyél magaddal:**
1. Laptop Android Studióval (offline Gradle cache-sel, hogy internet nélkül is leforduljon az APK) + USB-kábel.
2. Egy előre lefordított `app-debug.apk` (`./gradlew :app:assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`).
3. Ez a dokumentum (benne van a pontos JSON-szerződés és az ORDS SQL szkriptek).

---

## 1. Hogyan beszélget az Android app az Oracle DB-vel?

Az Android alkalmazás **nem közvetlenül JDBC-vel** csatlakozik az Oracle adatbázishoz (mobilról ez biztonsági és architektúrális okból nem ajánlott), hanem **HTTP REST API-n (JSON)** keresztül ([`ApiService.kt`](file:///C:/Users/MarkNagy/StudioProjects/fontos_szakdoga/app/src/main/java/hu/unicon/szakdoga/api/ApiService.kt)).

A cégnél két eset lehetséges:
- **A) eset – Már van kész REST API / ORDS (Oracle REST Data Services) vagy köztes backend:** csak a végpontok URL-jét és a JSON mezőneveket kell egyeztetni.
- **B) eset – Csak „nyers” Oracle DB van (SQL*Plus / SQL Developer eléréssel):** két lehetőséged van:
  1. **Oracle ORDS** bekapcsolása a táblákra/lekérdezésekre (lásd 3. fejezet), **vagy**
  2. A saját laptopodon futtatod a projektben lévő [`MockApiServer`](file:///C:/Users/MarkNagy/StudioProjects/fontos_szakdoga/app/src/test/java/hu/unicon/szakdoga/MockApiServer.kt)-t úgy, hogy az JDBC-n keresztül a céges Oracle DB-ből olvas, a tablet pedig a laptopod IP-címére (`http://<laptop-IP>:8080/api/`) csatlakozik. **Helyszíni demónál ez a leggyorsabb „B-terv”**, ha a céges DBA nem akar azonnal ORDS-t konfigurálni!

---

## 2. Az Android app által elvárt REST API szerződés (Endpointok és JSON)

**Fontos:** A Retrofit/Gson **kis- és nagybetű érzékeny**! Az Oracle alapból `NAGYBETŰS` oszlopneveket ad vissza, ezért az SQL lekérdezésekben idézőjeles aliasokat (`AS "categoryId"`) kell használni, hogy pontosan egyezzenek az alábbi JSON mezőkkel.

| Funkció | HTTP | Útvonal (a Base URL után) | Válasz típusa |
|---|---|---|---|
| Bejelentkezés | `GET` | `login?username={username}` | Egyetlen `User` JSON objektum *(nem tömb!)* |
| Kategóriák | `GET` | `categories` | `List<Category>` JSON tömb |
| Cérnák listázása / keresése | `GET` | `materials` vagy `materials?search={szöveg}` | `List<Material>` JSON tömb |
| Egy cérna lekérése | `GET` | `materials/{id}` | Egyetlen `Material` JSON objektum |
| Mappák listázása | `GET` | `folders` vagy `folders?parentId={id}` | `List<Folder>` JSON tömb |
| Dokumentumok mappában | `GET` | `documents` vagy `documents?folderId={id}` | `List<Document>` JSON tömb |
| Dokumentum keresés | `GET` | `documents/search?query={szöveg}` | `List<Document>` JSON tömb |
| PDF fájl letöltése | `GET` | `documents/{id}/download` | Nyers PDF bináris (`application/pdf`) |

### Elvárt JSON struktúrák

**1. `GET login?username=admin`** → [`User.kt`](file:///C:/Users/MarkNagy/StudioProjects/fontos_szakdoga/app/src/main/java/hu/unicon/szakdoga/model/User.kt)
```json
{
  "id": 1,
  "username": "admin",
  "name": "Rendszergazda",
  "role": "ADMIN"
}
```
*(Elfogadott `role` értékek: `DOLGOZO` / `WORKER`, `MUSZAKVEZETO` / `MUSZI` / `SHIFT_MANAGER`, `ADMIN`.)*

**2. `GET materials?search=GUT`** → [`Material.kt`](file:///C:/Users/MarkNagy/StudioProjects/fontos_szakdoga/app/src/main/java/hu/unicon/szakdoga/model/Material.kt)
```json
[
  {
    "id": 101,
    "categoryId": 1,
    "categoryName": "Varrócérna",
    "name": "Aman Gütermann 120",
    "skuCode": "GUT-120-RED",
    "details": "Piros varrócérna, 1000m orsó, 100% poliészter",
    "lastUpdate": "2025-02-15"
  }
]
```

**3. `GET folders?parentId=1`** → [`Folder.kt`](file:///C:/Users/MarkNagy/StudioProjects/fontos_szakdoga/app/src/main/java/hu/unicon/szakdoga/model/Folder.kt)
```json
[
  {
    "id": 10,
    "name": "2025 Minta Kollekció",
    "parentId": 1
  }
]
```
*(Gyökérmappáknál a `parentId` értéke `null`.)*

**4. `GET documents?folderId=10` és `GET documents/search?query=cerna`** → [`Document.kt`](file:///C:/Users/MarkNagy/StudioProjects/fontos_szakdoga/app/src/main/java/hu/unicon/szakdoga/model/Document.kt)
```json
[
  {
    "id": 501,
    "folderId": 10,
    "title": "Cérna Specifikáció - Gütermann",
    "fileName": "cerna_specifikacio.pdf",
    "storagePath": "/pdf/cerna_specifikacio.pdf",
    "fileSize": 102400,
    "uploadDate": "2025-02-10"
  }
]
```

---

## 3. Ha a cégnél már meglévő táblák vannak – Nézet (VIEW) + ORDS

Ha a céges Oracle DB-ben mások a tábla- és oszlopnevek (pl. `CIKKEK`, `CIKK_KOD`, `MEGNEVEZES`), **nem kell az Android kódot átírni!** A DBA-val hozzatok létre egy **Oracle VIEW-t**, amely a céges oszlopokat az app által várt camelCase nevekre képezi le:

```sql
CREATE OR REPLACE VIEW V_APP_MATERIALS AS
SELECT
    CIKK_ID                         AS "id",
    KAT_ID                          AS "categoryId",
    KATEGORIA_NEV                   AS "categoryName",
    MEGNEVEZES                      AS "name",
    CIKK_SZAM                       AS "skuCode",
    LEIRAS                          AS "details",
    TO_CHAR(MOD_DATUM, 'YYYY-MM-DD') AS "lastUpdate"
FROM CEGES_CERNA_TABLA;
```

> [!WARNING]
> **Oracle ORDS `{"items": [...]}` csomagolás!**
> Az Oracle ORDS alapértelmezetten egy `{"items": [ ... ], "hasMore": false}` objektumba csomagolja a listákat, míg az Android app közvetlen JSON tömböt (`[ ... ]`) vár.
> - **Megoldás 1 (Oracle oldalon):** az ORDS handlerben `json/query` helyett `plsql/block` + `APEX_JSON` vagy `JSON_ARRAYAGG(...)` használata `Media Resource` (`application/json`) típussal:
>   ```sql
>   SELECT 'application/json',
>          NVL(
>            JSON_ARRAYAGG(
>              JSON_OBJECT(
>                'id' VALUE "id",
>                'categoryId' VALUE "categoryId",
>                'categoryName' VALUE "categoryName",
>                'name' VALUE "name",
>                'skuCode' VALUE "skuCode",
>                'details' VALUE "details",
>                'lastUpdate' VALUE "lastUpdate"
>              ) RETURNING CLOB
>            ),
>            TO_CLOB('[]')
>          )
>   FROM V_APP_MATERIALS
>   WHERE (:search IS NULL
>      OR LOWER("name") LIKE '%' || LOWER(:search) || '%'
>      OR LOWER("skuCode") LIKE '%' || LOWER(:search) || '%'
>      OR LOWER("details") LIKE '%' || LOWER(:search) || '%');
>   ```
> - **Megoldás 2 (Android oldalon, ha az ORDS-en nem lehet változtatni):** egy 5 soros wrapper osztály (`data class OrdsResponse<T>(val items: List<T>)`) az [`ApiService.kt`](file:///C:/Users/MarkNagy/StudioProjects/fontos_szakdoga/app/src/main/java/hu/unicon/szakdoga/api/ApiService.kt)-ben.

---

## 4. Lépésről lépésre a helyszínen (Checklist)

### 1. lépés – Hálózati kapcsolat ellenőrzése
1. Csatlakoztasd a tabletet (és a laptopot) a **céges belső Wi-Fi-re / VLAN-ra** (ahol az Oracle REST szerver elérhető).
2. A tablet böngészőjében (Chrome) nyisd meg a szerver egyik végpontját, pl.:
   `http://<SZERVER_IP>:<PORT>/api/materials`
3. Ha a böngészőben megjelenik a JSON tömb, a hálózat és a tűzfal rendben van.

### 2. lépés – Az alkalmazás átállítása a céges szerverre
1. Indítsd el az appot a tableten.
2. Jelentkezz be **Admin** szerepkörrel (gyorsgomb vagy `admin` felhasználónév).
3. A főképernyőn nyomd meg az **„Adatforrás: ...”** gombot (vagy a bal felső menü ikont).
4. Válaszd az **„Oracle DB (REST API)”** rádiógombot.
5. Írd be a céges szerver alap URL-jét, pl.:
   `http://192.168.10.25:8080/api/`
   *(A végére a `/` jelet az app automatikusan odateszi, ha lemaradna.)*
6. Nyomj a **Mentés** gombra.

### 3. lépés – Funkcionális és teljesítményteszt (Szakdolgozati mérés!)
Ez a legértékesebb rész a szakdolgozat **7.2-es fejezetéhez** – valós ipari környezetben mért adatok!

1. **Töröld a korábbi tesztméréseket:** Admin → *Adatforrás Beállítása* → *📊 Telemetria & Mérések* → **Törlés**.
2. **Oracle REST mérés (legalább 15–20 művelet):**
   - Lépj be a **Cérnakeresőbe**, keress rá 8–10 valós cikkszámra / cérnanévre.
   - Lépj be a **PDF keresőbe**, navigálj végig a mappákon, keress rá dokumentumokra, és nyiss meg 2–3 PDF-et.
3. **Helyi SQLite mérés (összehasonlítás):**
   - Állítsd át az adatforrást **Helyi SQLite Adatbázisra**.
   - Végezd el ugyanezeket a kereséseket és mappaböngészéseket (15–20 művelet).
4. **CSV exportálása:**
   - Admin → *📊 Telemetria & Mérések* → fotózd le / készíts képernyőképet az összesítő ablakról (ez mehet egyenesen a szakdolgozat 7.2 fejezetébe ábraként!).
   - Nyomd meg a **CSV Exportálás** gombot (a vágólapra másolja az összes nanoszekundumos mérést), illeszd be egy jegyzetbe / e-mailbe és küldd át magadnak.

---

## 5. Hibakeresés a helyszínen (Troubleshooting)

| Tünet | Valószínű ok | Megoldás |
|---|---|---|
| Azonnal *„Hiba az adatok lekérésekor”* (0–5 ms alatt) | `CLEARTEXT communication to ... not permitted` (Android tiltja a sima HTTP-t az adott IP-re) | A `src/debug/res/xml/network_security_config.xml`-ben állítsd be a `<base-config cleartextTrafficPermitted="true" />`-t, és telepítsd újra a debug APK-t. |
| 30 másodpercig tölt, majd hiba (`SocketTimeoutException`) | A tablet nem látja a szerver IP-t (másik alhálózat, vendég Wi-Fi, vagy a szerver tűzfala blokkolja a portot) | Ellenőrizd a tablet Chrome böngészőjéből az URL-t; kérj a rendszergazdától belső Wi-Fi hozzáférést vagy portnyitást. |
| *„Hiba az adatok lekérésekor”*, de a böngészőben jön JSON (`Expected BEGIN_ARRAY but was BEGIN_OBJECT`) | Az Oracle ORDS `{"items": [...]}` objektumba csomagolja a választ | Használd a 3. fejezetben leírt `JSON_ARRAYAGG` lekérdezést vagy az `OrdsResponse` wrappert. |
| A lista megjelenik, de a mezők üresek / `null`-ok | Az Oracle `NAGYBETŰS` mezőneveket adott vissza (`"NAME"` a `"name"` helyett) | Az SQL-ben tegyél idézőjeles kisbetűs aliast minden oszlopra: `AS "name"`, `AS "skuCode"`. |
| A PDF letöltődik, de *„Hiba a PDF megnyitásakor!”* | A `/documents/{id}/download` végpont nem nyers PDF binárist, hanem JSON-t (pl. base64-et) vagy HTML hibaoldalt adott vissza | A végpont `Content-Type: application/pdf` fejléccel közvetlenül a `BLOB` oszlop bájtjait adja vissza. |
