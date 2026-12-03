# Animal Habitats and Sightings Management System

---

## 1. Introduction

A Java web application for managing wildlife data in an Oracle Database. It supports relational records, spatial data (`MDSYS.SDO_GEOMETRY`), interactive maps, spatial analysis, and multimedia image processing (`ORDSYS.ORDImage` and `ORDSYS.SI_StillImage`).

---

## 2. Requirements & Prerequisites

- **Java Development Kit (JDK) 17** or higher (e.g., JDK 17, JDK 21).
- Oracle Database (Enterprise Edition with Oracle Spatial and Oracle Multimedia features).
- Oracle SQL Client (e.g. Oracle SQL Developer or `sqlplus`) to execute the initial schema script.

The project includes the Maven Wrapper (`mvnw` and `mvnw.cmd`), so a standalone Maven installation is not required.

---

## 3. Database Schema Setup

Before starting the web application for the first time on a new database schema:

1. Open Oracle SQL Developer (or another SQL client) and connect to your Oracle database account.
2. Open `schemas/01_schema.sql` from the project repository.
3. Execute `schemas/01_schema.sql` **as a script**.

The script creates:
- Application tables (`animals`, `biomes`, `habitats`, `sightings`, `sighting_images`, `wildlife_trails`, `checkpoints`).
- Foreign keys, constraints, and indexes.
- Oracle Spatial metadata registrations in `user_sdo_geom_metadata` (SRID 4326).
- R-Tree spatial indexes (`MDSYS.SPATIAL_INDEX_V2`).
- `BEFORE INSERT OR UPDATE` geometry validation triggers.

The initial dataset and sample photos are loaded through the web application's **Reinitialize Database** function (see Section 6 below).

---

## 4. Starting the Application

Follow these steps to unpack and start the application:

1. **Unzip the archive**:
   ```bash
   unzip animal-habitat-sightings.zip
   ```
2. **Navigate into the project directory**:
   ```bash
   cd animal-habitat-sightings
   ```
3. **Execute the Maven Wrapper**:

   - **Linux / macOS**:
     ```bash
     chmod +x mvnw
     ./mvnw spring-boot:run
     ```

   - **Windows (PowerShell or Command Prompt)**:
     ```cmd
     .\mvnw.cmd spring-boot:run
     ```

Maven Wrapper will compile the source code, download any missing dependencies automatically, and start the embedded web server on port **8080** by default. No standalone Apache Maven installation is required.

When started, open your browser at:
**[http://localhost:8080](http://localhost:8080)**

#### Custom Server Port

If port 8080 is already in use on your system, you can specify a different port (e.g., 8081):

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments="--server.port=8081"
```

---

## 5. Configuring Database Credentials

1. In the application, navigate to the **Database** page from the top navigation bar (or go to `http://localhost:8080/database`).
2. Enter your Oracle JDBC connection URL (e.g., `jdbc:oracle:thin:@//gort.fit.vutbr.cz:1521/orclpdb`), database username, and password.
3. Select **Save Settings**. The application tests the connection before persisting credentials.
4. Credentials are stored in runtime configuration; no recompilation or application restart is necessary.

---

## 6. Loading / Reinitializing Sample Data

1. Open the **Database** page (`/database`).
2. Select **Reinitialize Database** and confirm when prompted.
3. The server executes `schemas/reset-data.sql`, clearing old data and loading sample records for all 6 entity types (animals, biomes, habitats, sightings, checkpoints, trails), along with 4 sample photos.
4. Oracle Multimedia then populates the `SI_StillImage` feature descriptors (`SI_AverageColor`, `SI_ColorHistogram`, `SI_PositionalColor`, `SI_Texture`) for image search. This process takes approximately 30–40 seconds.

---

## 7. Specification & Course Requirements Matrix

| Requirement | Implementation Details | Location in Code / Schema |
|---|---|---|
| **5+ Spatial Entity Types** | 1. **Habitats** (Polygon, 2003)<br>2. **Biomes** (Polygon, 2003)<br>3. **Sightings** (Point, 2001)<br>4. **Checkpoints** (Point, 2001)<br>5. **Wildlife Trails** (Line, 2002) | `schemas/01_schema.sql`<br>`src/main/java/.../model/`<br>`src/main/java/.../repository/` |
| **Interactive Map Control & Editing** | Full interactive map creation, dragging, and shape editing for Points, Lines, and Polygons using Leaflet and Leaflet Geoman. | `src/main/resources/static/js/geometry-draw.js`<br>`src/main/resources/templates/*-form.html` |
| **Primary Spatial Operator** | `SDO_RELATE` (with `mask=INSIDE` and `mask=ANYINTERACT`) for topological relationships between habitats, biomes, sightings, and checkpoints. | `HabitatRepository.java`<br>`BiomeRepository.java`<br>`CheckpointRepository.java` |
| **Additional Spatial Operators** | `SDO_CONTAINS` (sightings in biomes)<br>`SDO_WITHIN_DISTANCE` (sightings near wildlife trails) | `SightingRepository.java`<br>`WildlifeTrailRepository.java` |
| **Analytic & Spatial Functions (4+)** | 1. `SDO_GEOM.SDO_AREA` (Polygon area in m² / km²)<br>2. `SDO_GEOM.SDO_LENGTH` (Line/Perimeter length in m / km)<br>3. `SDO_GEOM.SDO_CENTROID` (Polygon centroid coordinates)<br>4. `SDO_GEOM.SDO_DISTANCE` (Distance between geometries)<br>5. `SDO_GEOM.SDO_POINTONSURFACE` (Representative point location) | `HabitatRepository.java`<br>`BiomeRepository.java`<br>`WildlifeTrailRepository.java`<br>`AnalysisRepository.java` |
| **Multimedia CRUD & Transformations** | `ORDSYS.ORDImage` BLOB storage with in-database server-side image processing operations:<br>- `ORDImage.process("rotate=...")`<br>- `ORDImage.process("cut=...")` (in-database crop) | `SightingImageRepository.java`<br>`SightingController.java` |
| **Content-Based Image Retrieval (CBIR)** | Image similarity search using Oracle Multimedia Still Image features (`SI_StillImage`):<br>- `SI_AverageColor`, `SI_ColorHistogram`, `SI_PositionalColor`, `SI_Texture`<br>- Querying with `SI_ScoreByFtrList` and `SI_MkFtrList` | `SightingImageRepository.java`<br>`/sightings/{id}/similar` |
| **Runtime Credentials Configuration** | Users can set/change Oracle JDBC URL, username, and password dynamically via the web GUI without recompiling. | `DatabaseController.java`<br>`DatabaseService.java`<br>`DatabaseConfig.java` |
| **Database Reinitialization** | One-click database reset and seed function available in the web GUI. | `DatabaseController.java`<br>`schemas/reset-data.sql` |
| **Graphical User Interface & Help** | Responsive Bootstrap 5 web interface with full interactive map editor and dedicated in-app Help section (`/help`). | `src/main/resources/templates/`<br>`/help` |
| **Platform Independence** | Standard Java 17+ Spring Boot app executable via Maven Wrapper on both Linux/macOS (`./mvnw`) and Windows (`mvnw.cmd`). | `mvnw`, `mvnw.cmd`, `pom.xml` |

---

## 8. Project File Structure

- `pom.xml` — Maven build configuration and project dependencies.
- `mvnw` / `mvnw.cmd` — Maven Wrapper scripts for Linux/macOS and Windows.
- `schemas/01_schema.sql` — Oracle DDL schema script (tables, metadata, R-Tree indexes, triggers).
- `schemas/reset-data.sql` — Initial sample dataset and image initialization script.
- `src/main/java/` — Java application source code (Controllers, Services, Repositories, Models).
  - `.../repository/` — JDBC repositories executing Oracle Spatial & Multimedia SQL queries.
  - `.../service/` — Business logic and transaction handling.
  - `.../controller/` — Spring MVC controllers and geometry binders.
- `src/main/resources/templates/` — Thymeleaf HTML templates (dashboard, forms, details, help).
- `src/main/resources/static/` — Static web assets (CSS styling, Leaflet JS, geometry drawing scripts).

---

## 9. Application Architecture & Data Flow

The application follows a clean 3-tier architecture: Presentation (Client Browser), Business Logic (Spring Boot), and Database Server (Oracle DB).

```
+-----------------------------------------------------------------------------------+
| 1. CLIENT BROWSER                                                                 |
|   - Leaflet JS Map / Leaflet Geoman (Geometry Drawing & Editing)                  |
|   - Crop / Rotate Controls & HTML Forms                                           |
+-----------------------------------------------------------------------------------+
                                         |  HTTP POST / GET
                                         v
+-----------------------------------------------------------------------------------+
| 2. SPRING BOOT APPLICATION SERVER                                                 |
|   a. Controller Layer: Form Binding & GeometryBinder.parse()                      |
|   b. Service Layer: Transaction Control & Connection State Machine                |
|   c. Repository Layer: JDBC Access & JGeometry / OrdImage Handling                |
+-----------------------------------------------------------------------------------+
                                         |  Oracle JDBC (SQL / PL/SQL)
                                         v
+-----------------------------------------------------------------------------------+
| 3. ORACLE DATABASE SERVER (Enterprise Edition)                                    |
|   a. Oracle Spatial (MDSYS.SDO_GEOMETRY): Triggers, R-Tree Indexes, SDO Operators  |
|   b. Oracle Multimedia (ORDSYS.ORDImage): In-DB Transformations (rotate, cut)     |
|   c. SQL/MM Still Image (ORDSYS.SI_StillImage): Feature Extractions & CBIR Search |
+-----------------------------------------------------------------------------------+
```

### 9.1 Spatial Geometry Creation & Storage Flow

```
[User draws shape on map]
          |
          v
[geometry-draw.js]
  - Calculates counter-clockwise orientation for outer rings (1003)
  - Formats CSV fields: sdo_gtype, sdo_srid (4326), sdo_elem_info, sdo_ordinates
          |
          v  HTTP POST submit
[GeometryBinder.parse()]
  - Validates CSV arrays & creates oracle.spatial.geometry.JGeometry
          |
          v
[Repository (e.g., HabitatRepository)]
  - Calls JGeometry.storeJS(connection, geom) -> converts to java.sql.Struct
  - Executes INSERT INTO habitats (..., geom) VALUES (..., ?)
          |
          v
[Oracle Database Server]
  - PL/SQL Trigger (e.g., TRG_HABITATS_VALIDATE_GEOM) validates SRID 4326, GTYPE 2003, and topology
  - R-Tree Spatial Index (IDX_HABITATS_GEOM) indexes geometry for SDO_RELATE queries
```

### 9.2 Multimedia Image Transformation & CBIR Search Flow

```
[User crops or rotates image on web GUI]
          |
          v  HTTP POST (sightingId, crop box fractions or rotation angle)
[SightingController / SightingService]
          |
          v
[SightingImageRepository]
  1. Starts JDBC Transaction & acquires Row Lock: SELECT image FROM sighting_images FOR UPDATE
  2. Reads image dimensions: image.getWidth(), image.getHeight()
  3. Executes Server-Side Transformation:
     - Rotate: image.process("rotate=90.0")
     - Crop:   image.process("cut=originX originY width height")
  4. Flushes updated LOB & nulls stale feature columns
  5. Commits Transaction
  6. Re-populates Still Image Features (SI_StillImage):
     - Derives SI_AverageColor, SI_ColorHistogram, SI_PositionalColor, SI_Texture
          |
          v
[Similar Image Search (CBIR)]
  - Executes SI_ScoreByFtrList with SI_MkFtrList across feature vectors
  - Returns ranked list of visually similar sightings
```
