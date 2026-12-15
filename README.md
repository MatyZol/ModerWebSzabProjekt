# Video Game Playthrough & Session Tracker API

Szigorúan **RESTful (Richardson Maturity Model Level 3 / HAL HATEOAS)** Web API videójáték-katalógus, felhasználókhoz kötött egyéni végigjátszások (**playthroughs**) és azok játékalkalmai (**play sessions**) kezelésére.

## Technológiai stack

- **Nyelv és keretrendszer:** Java 21, Spring Boot 3.4.5, Maven
- **Adatbázis és perzisztencia:** Beágyazott H2 adatbázis **fájl módban** (`jdbc:h2:file:./data/playthroughdb`), Spring Data JPA + Hibernate
- **HATEOAS / Hypermedia:** Spring HATEOAS, **HAL** (`application/hal+json`) formátum IANA link relációkkal és `vg:` CURIE névtérrel
- **Biztonság:** Spring Security – állapotmentes HTTP Basic hitelesítés, CORS (hitelesített kérésekre is), kétféle `Content-Security-Policy` fejléc
- **Dokumentáció:** `springdoc-openapi` (OpenAPI 3 JSON & YAML + interaktív Swagger UI)
- **Tesztelés:** JUnit 5 + Spring `MockMvc` integrációs tesztek (`ApiIntegrationTest`) és kész **Bruno** kollekció (`bruno/`)

---

## Gyors indítás és tesztelés

### 1. Indítás
- **IntelliJ IDEA-ból:** Nyisd meg a projektet, állíts be Java 21+ JDK-t, majd futtasd a `PlaythroughTrackerApplication` osztályt.
- **Parancssorból (Maven):**
  ```bash
  mvn spring-boot:run
  ```
Az alkalmazás a `http://localhost:8080` címen indul el. Első indításkor a `DataSeeder` (`CommandLineRunner`) automatikusan betölti a `src/main/resources/seed-data.json` mintaadatait (12 ismert videójáték, mindkét felhasználóhoz tartozó végigjátszások mind a 4 állapotban és játékalkalmak), ha az adatbázis még üres. Újraindítás után az adatok a `./data/playthroughdb.mv.db` fájlból megmaradnak.

### 2. Fontos URL-ek
- **HATEOAS belépési pont:** `http://localhost:8080/api/v1`
- **Interaktív Swagger UI:** `http://localhost:8080/swagger-ui/index.html`
- **OpenAPI specifikáció (YAML):** `http://localhost:8080/v3/api-docs.yaml`
- **OpenAPI specifikáció (JSON):** `http://localhost:8080/v3/api-docs`

### 3. Beégetett tesztfelhasználók (HTTP Basic)
Az alkalmazás két egyenrangú felhasználót támogat (admin szerepkör nélkül):

| Felhasználónév | Jelszó | Szerepkör | Jogosultság |
|---|---|---|---|
| `player1` | `player1pass` | `USER` | Közös katalógus olvasása/bővítése + kizárólag saját végigjátszások és sessionök kezelése |
| `player2` | `player2pass` | `USER` | Közös katalógus olvasása/bővítése + kizárólag saját végigjátszások és sessionök kezelése |

### 4. Automatikus integrációs tesztek futtatása
```bash
mvn test
```
A tesztek külön `test` profillal (`src/test/resources/application-test.yml`, memóriabeli H2 adatbázison) futnak, így nem módosítják a helyi `./data/playthroughdb.mv.db` fájlt.

---

## Hogyan teljesíti az API Roy Fielding REST architekturális kényszereit?

### 1. Client–Server (Kliens–Szerver szétválasztás)
A szerver kizárólag az adatkezelésért, üzleti logikáért, jogosultságért és szabványos HTTP reprezentációk előállításáért felel. Nem tartalmaz szerveroldali nézeteket (HTML sablonokat) — bármilyen HTTP kliens (Bruno, Swagger UI, SPA frontend, mobilapp) függetlenül csatlakozhat hozzá az API szerződésen (OpenAPI + HAL linkek) keresztül.

### 2. Stateless (Állapotmentesség)
A Spring Security **`SessionCreationPolicy.STATELESS`** beállítása garantálja, hogy a szerver **nem hoz létre és nem tárol szerveroldali munkamenetet (`HttpSession`, `JSESSIONID` süti)**. Minden védett kérés önmagában hordozza a hitelesítési adatokat (`Authorization: Basic ...`), a szűrési és lapozási paramétereket, valamint a gyorsítótár-feltételeket (`If-None-Match`). Ezt az `ApiIntegrationTest` is ellenőrzi (`Set-Cookie` fejléc hiánya).

### 3. Cacheable (Gyorsítótárazhatóság)
- **Minden `GET` (és `HEAD`) válasz tartalmaz megfelelő `Cache-Control` és `Vary` fejlécet:**
  - Belépési pont (`/api/v1`): `Cache-Control: max-age=300, public`, `Vary: Origin, Accept`
  - Közös játékkatalógus (`/api/v1/games`, `/api/v1/games/{gameId}`): `Cache-Control: max-age=60, public`, `Vary: Origin, Accept`
  - Privát, felhasználóhoz kötött erőforrások (`/api/v1/playthroughs/**`): `Cache-Control: no-cache, private`, `Vary: Origin, Accept, Authorization` — közös proxy nem gyorsítótárazhatja, a privát kliens pedig köteles újravalidálni a szervernél.
- **Feltételes `GET` (`ETag` + `Last-Modified` → `304 Not Modified`):**
  - Az egyedi erőforrások (`Game`, `Playthrough`, `PlaySession`) JPA `@Version` és másodperc-pontosságú `updatedAt` alapján erős `ETag` és `Last-Modified` fejléceket küldenek.
  - Ha a kliens elküldi az `If-None-Match` (vagy `If-Modified-Since`) fejlécet változatlan erőforrásra, a szerver **`304 Not Modified`** üres törzsű választ ad.

### 4. Uniform Interface (Egységes interfész)

#### 4a) Erőforrások azonosítása (7 különálló erőforrástípus, 3 összekapcsolt entitás)
Minden erőforrás főnévi, egyértelmű URI mintával azonosított (`Game` ← `Playthrough` ← `PlaySession`):

| # | Erőforrás típus | URI minta | Támogatott metódusok | Jogosultság |
|---|---|---|---|---|
| 1 | API Root (belépési pont) | `/api/v1` | `GET`, `HEAD`, `OPTIONS` | Nyilvános |
| 2 | Games Collection | `/api/v1/games` | `GET`, `HEAD`, `POST`, `OPTIONS` | `GET`/`HEAD`/`OPTIONS` nyilvános; `POST` hitelesített |
| 3 | Game Item | `/api/v1/games/{gameId}` | `GET`, `HEAD`, `PUT`, `OPTIONS` | `GET`/`HEAD`/`OPTIONS` nyilvános; `PUT` hitelesített |
| 4 | Playthroughs Collection | `/api/v1/playthroughs` | `GET`, `HEAD`, `POST`, `OPTIONS` | Hitelesített (csak saját elemek listázása) |
| 5 | Playthrough Item | `/api/v1/playthroughs/{playthroughId}` | `GET`, `HEAD`, `PUT`, `PATCH`, `DELETE`, `OPTIONS` | Csak tulajdonos (`403` másik usernek) |
| 6 | Play Sessions Collection | `/api/v1/playthroughs/{playthroughId}/sessions` | `GET`, `HEAD`, `POST`, `OPTIONS` | Csak tulajdonos (`403`); `POST` csak `PLAYING` állapotban (`409`) |
| 7 | Play Session Item | `/api/v1/playthroughs/{playthroughId}/sessions/{sessionId}` | `GET`, `HEAD`, `PUT`, `DELETE`, `OPTIONS` | Csak tulajdonos (`403` másik usernek) |

#### 4b) Erőforrások manipulálása reprezentációkon keresztül
- A kimenő reprezentációk **HAL JSON** (`application/hal+json`) és `application/json` formátumban érhetők el (`Accept` tartalomegyeztetéssel; nem támogatott típusra — pl. `Accept: application/xml` — **`406 Not Acceptable`** jár).
- `POST` és `PUT` kérések `application/json` törzset fogadnak; nem támogatott `Content-Type` esetén **`415 Unsupported Media Type`** jár.
- **`PATCH /api/v1/playthroughs/{playthroughId}`** szigorúan az **RFC 7396 (JSON Merge Patch)** szabvány szerint működik, kötelező **`Content-Type: application/merge-patch+json`** fejléccel (sima `application/json` esetén `415`):
  - A kihagyott mezők változatlanok maradnak.
  - Az opcionális mezők (`rating`, `notes`, `startedAt`, `completedAt`) explicit `null` értékkel törölhetők.
  - Kötelező mezők (`runTitle`, `status`, `difficulty`) `null`-ra állítása vagy érvénytelen/nem módosítható mezők küldése **`422 Unprocessable Content`** hibát ad.

#### 4c) Önmegmagyarázó üzenetek (Self-Descriptive Messages)
- A HTTP metódusok pontosan az **RFC 9110** szemantikát követik: `GET`/`HEAD`/`OPTIONS` biztonságosak és idempotensek; `PUT`/`DELETE` idempotensek; `POST` új erőforrást hoz létre `201 Created` + `Location` fejléccel; `DELETE` `204 No Content`-et ad; `OPTIONS` pontos `Allow` fejlécet ad vissza minden erőforráson.
- **Minden hibaválasz az RFC 9457 (Problem Details for HTTP APIs)** formátumot használja `Content-Type: application/problem+json` médiaformátummal (`type`, `title`, `status`, `detail`, `instance`, validációnál `errors` bővítéssel) — beleértve a Spring Security által adott `401` (`WWW-Authenticate: Basic`) és `403` válaszokat is.

#### 4d) HATEOAS – Richardson Maturity Model Level 3
A kliens egyetlen belépési pontról (`/api/v1`) indulva, kizárólag a HAL `_links` hivatkozásokat követve el tud navigálni minden kapcsolódó erőforráshoz és felfedezheti az elérhető műveleteket.

**Felhasznált IANA-regisztrált link relációk (11 db – a követelmény minimum 5):**
- `self` – az aktuális erőforrás kanonikus URI-ja
- `start` – vissza a gyökér belépési pontra (`/api/v1`)
- `describedBy` – az OpenAPI YAML specifikáció (`/v3/api-docs.yaml`)
- `collection` – egyedi elemről a szülő gyűjteményre
- `up` – hierarchiában eggyel feljebbi erőforrásra (pl. sessionök → végigjátszás, gyűjtemények → `/api/v1`)
- `related` – kapcsolódó entitás (végigjátszás → játék; játék → az adott játékhoz tartozó végigjátszások szűrve)
- `edit` – módosítható erőforrás URI-ja (`PUT`/`PATCH`)
- `search` – RFC 6570 URI-sablon (`templated: true`) szűréshez és lapozáshoz
- `first`, `prev`, `next`, `last` – lapozási navigáció a gyűjteményeken

**HAL CURIE névtér (`vg`):** a domain-specifikus relációkat (`vg:games`, `vg:playthroughs`, `vg:sessions`, `vg:log-session`) a `DefaultCurieProvider` automatikusan `vg:` prefixszel és `_links.curies` definícióval látja el.

**Állapotvezérelt dinamikus linkek:** egy végigjátszás válaszában a **`vg:log-session`** link **kizárólag `PLAYING` állapotban jelenik meg**. `BACKLOG`, `COMPLETED` vagy `DROPPED` állapotban hiányzik a link, és az új session felvételi kísérlet (`POST .../sessions`) **`409 Conflict`** RFC 9457 hibát ad.

### 5. Layered System (Rétegezett rendszer)
Az alkalmazás állapotmentessége, a szabványos `Cache-Control`, `ETag`, `Vary` és `Authorization` fejlécek, valamint a dinamikus `WebMvcLinkBuilder` URI-generálás lehetővé teszik, hogy a kliens és az API közé tetszőleges proxy, API gateway, terheléselosztó vagy gyorsítótár kerüljön a kliens kódjának módosítása nélkül.

### 6. Code-On-Demand (opcionális)
A REST szabvány szerint ez az egyetlen opcionális kényszer. Az API kizárólag strukturált adat-reprezentációkat (HAL JSON) küld, futtatható kliensoldali kódot (pl. JavaScriptet) nem továbbít — ezt az API válaszok legszigorúbb `Content-Security-Policy: default-src 'none'; frame-ancestors 'none'` fejléce is megerősíti.

---

## Biztonság (CORS és kétféle CSP)

- **CORS (`SecurityConfig.corsConfigurationSource`):** Minden végpontra és HTTP metódusra (`GET`, `HEAD`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS`) engedélyezve van `allowCredentials = true` és `allowedOriginPatterns = ["*"]` beállítással (így hitelesített `Authorization` fejléces cross-origin kérésekre is szabványosan működik), és kiteszi (`exposedHeaders`) a `Location`, `ETag`, `Last-Modified`, `Cache-Control`, `Allow`, `WWW-Authenticate` fejléceket.
- **Content-Security-Policy (CSP):** Két külön `@Order`-rel rangsorolt `SecurityFilterChain` gondoskodik róla, hogy **minden HTTP válasz** megkapja a megfelelő CSP fejlécet:
  - **Swagger UI & OpenAPI (`/swagger-ui/**`, `/v3/api-docs*`):** megengedőbb policy (`script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; ...`), hogy a Swagger UI interaktív felülete működjön.
  - **API végpontok (`/api/**` és hibaválaszok):** szigorú policy (`default-src 'none'; frame-ancestors 'none'`).

---

## Bruno tesztgyűjtemény használata

1. Indítsd el a Spring Boot alkalmazást (`http://localhost:8080`).
2. Nyisd meg a **Bruno** alkalmazást → **Open Collection** → válaszd ki a projekt **`bruno/`** mappáját.
3. A jobb felső sarokban válaszd ki a **`local`** környezetet (`environments/local.bru`).
4. Futtasd a kéréseket mappánként vagy sorrendben (`01-discovery` → `05-errors-and-security`):
   - A `03-playthroughs/03-get-playthrough-save-etag.bru` automatikusan elmenti az `ETag`-et a `playthroughEtag` környezeti változóba, így a rögtön utána lévő `04-conditional-get-304.bru` azonnal demonstrálja a **`304 Not Modified`** választ!
   - A `05-create-playthrough.bru` automatikusan elmenti az új azonosítót (`createdPlaythroughId`), így a `06-patch`, `07-put` és `08-delete` kérések egy kattintással egymás után futtathatók.
   - A `05-errors-and-security/` mappa egyesével bemutatja a `401`, `403` (`player2` → `player1`), `404`, `406`, `409`, `415`, `422`, `400` hibákat (mind RFC 9457) és a hitelesített CORS preflight kérést.
