# Animal Habitats and Sightings Management System

## 1. Project overview

The Animal Habitats and Sightings Management System is a Java client-server web application developed to demonstrate how spatial, multimedia and relational data can be stored, processed, queried and presented using Oracle Database.

The application manages animal records and five types of spatial entities: habitats, biomes, sightings, checkpoints and wildlife trails. It provides forms for creating and editing spatial geometries, map visualization, spatial analysis, sighting image management and content-based image search.

This file describes the system design and implementation. Installation and startup instructions are in [README.md](README.md). Instructions for end users are available from the application's **Help** page.

## 2. System architecture

The application uses a three-layer client-server architecture:

1. **Presentation layer:** A web browser displays server-rendered Thymeleaf pages. Bootstrap provides the page layout and components. Leaflet displays maps, while Leaflet-Geoman provides geometry drawing and editing controls.
2. **Application layer:** Spring Boot hosts the web application. Spring MVC controllers handle HTTP requests and form submissions, service classes coordinate application operations, and repository classes execute SQL using JDBC. GeometryBinder converts submitted geometry fields into Oracle `JGeometry` objects. PolygonGeometryMapper prepares polygon coordinates for display and editing on Leaflet maps.
3. **Database layer:** Oracle Database stores relational records, spatial geometries, image objects and SQL/MM Still Image descriptors. The application connects to Oracle using JDBC and the Oracle spatial and multimedia libraries.

The application is started with Spring Boot and uses its embedded web server. The default HTTP port is `8080`.

### Main source-code packages

| Package | Responsibility |
|---|---|
| `config` | Database connection configuration and web configuration. |
| `controller` | HTTP endpoints, form handling, validation and page navigation. |
| `model` | Domain objects and form models. |
| `repository` | SQL statements, JDBC operations and Oracle Spatial/Multimedia access. |
| `service` | Application operations and coordination between controllers and repositories. |

JavaScript and CSS resources are in `src/main/resources/static/`; Thymeleaf templates are in `src/main/resources/templates/`.

## 3. Data model

The database contains six main relational/spatial entity tables and a related image table.

| Table / entity | Data stored | Spatial representation / relationships |
|---|---|---|
| `ANIMALS` | Animal name and description. | Relational entity referenced by habitats and sightings. |
| `HABITATS` | Habitat name, associated animal and geometry. | Polygon (`SDO_GTYPE = 2003`); each habitat references an animal. |
| `BIOMES` | Biome name, description and geometry. | Polygon (`SDO_GTYPE = 2003`). Spatial relationships with habitats and sightings are queried from their geometries. |
| `SIGHTINGS` | Animal, observation date, notes and geometry. | Point (`SDO_GTYPE = 2001`); each sighting references an animal and can have an associated image. |
| `CHECKPOINTS` | Name, type, description and geometry. | Point (`SDO_GTYPE = 2001`). |
| `WILDLIFE_TRAILS` | Trail name, description and geometry. | Line (`SDO_GTYPE = 2002`). |
| `SIGHTING_IMAGES` | Image object and SQL/MM Still Image data and descriptors. | Stores zero or one image per sighting; `SIGHTING_ID` is both the table primary key and a foreign key to `SIGHTINGS`. |

The five spatial entity types are habitats, biomes, sightings, checkpoints and wildlife trails. Animal records provide relational information for habitats and sightings. The relationship between spatial objects such as a sighting and a biome is derived from their geometries with spatial queries rather than stored as a separate relationship table.

## 4. Oracle Spatial implementation

### 4.1 Geometry model and coordinate system

Spatial data is stored in Oracle as `MDSYS.SDO_GEOMETRY` using WGS 84 / EPSG:4326 (`SDO_SRID = 4326`). Coordinates represent longitude and latitude.

The geometry types used by the application are:

- `2001` — two-dimensional point, used by sightings and checkpoints.
- `2002` — two-dimensional line, used by wildlife trails.
- `2003` — two-dimensional polygon, used by habitats and biomes.

The schema registers the geometry columns in `USER_SDO_GEOM_METADATA` before creating the spatial indexes. It creates spatial indexes for all five spatial tables. Before-insert/update triggers check that geometries are present, use the expected geometry type and SRID, and pass Oracle geometry validation.

On the client side, users create and edit point, line and polygon geometries with the map controls in the relevant forms. The application converts submitted geometry fields to `JGeometry` for database storage and converts stored polygons to Leaflet coordinates when they are displayed in edit forms.

### 4.2 Spatial operators

The application uses the following Oracle Spatial operators for topological and proximity queries:

- **`SDO_RELATE`** — evaluates spatial relationships between geometries. The application uses `mask=ANYINTERACT` to find intersecting habitat/biome and trail/habitat pairs, and `mask=INSIDE` to find sightings or checkpoints inside habitats.
- **`SDO_CONTAINS`** — determines which biome polygon contains a sighting point. This relationship is calculated when needed from the current geometries.
- **`SDO_WITHIN_DISTANCE`** — finds sightings within a user-specified distance of a selected wildlife trail.

### 4.3 Spatial analysis functions

The Analysis page and detail views use Oracle Spatial functions, including:

- **`SDO_GEOM.SDO_AREA`** — calculates the area of habitats and biomes in square metres.
- **`SDO_GEOM.SDO_LENGTH`** — calculates polygon perimeters and wildlife trail lengths in metres.
- **`SDO_GEOM.SDO_CENTROID`** — calculates polygon centroid locations for habitat and biome details.
- **`SDO_GEOM.SDO_DISTANCE`** — calculates distances between selected features and distances from a selected biome to all habitats. The latter results are ordered from nearest to farthest.
- **`SDO_GEOM.SDO_POINTONSURFACE`** — obtains representative points from geometries for map and list presentation.

The map displays the stored spatial entities. It is intended for visualization and navigation; geometry creation and editing are performed in the individual entity forms.

## 5. Oracle Multimedia implementation

### 5.1 Image storage and management

Images are associated with sightings and stored in the `SIGHTING_IMAGES` table using Oracle `ORDSYS.ORDImage` objects. The application accepts PNG and JPEG image uploads.

The user interface supports:

- Uploading an image when creating a sighting.
- Replacing the image when editing a sighting.
- Displaying the stored image on the sighting detail page.
- Rotating an image and saving the transformation in the database.
- Cropping an image and saving the result in the database.
- Removing an image without deleting the associated sighting.

Image rotation and cropping are performed by Oracle Multimedia on the database server through `ORDImage.process()` operations. The image is stored independently from the SQL/MM descriptors used for image search.

### 5.2 SQL/MM Still Image and content-based image retrieval

For each stored image, the application creates an `ORDSYS.SI_StillImage` object from the image content and generates feature descriptors:

- `SI_AverageColor`
- `SI_ColorHistogram`
- `SI_PositionalColor`
- `SI_Texture`

The Similar Image Search functionality uses `SI_MkFtrList` and `SI_ScoreByFtrList` to compare feature descriptors and return sightings with similar images. After an image is modified, the application attempts to regenerate its descriptors so that image search can use the updated image content.

## 6. Database initialization

The database setup is split into schema creation and data initialization:

1. `schemas/01_schema.sql` creates the tables, constraints, regular and spatial indexes, spatial metadata and geometry-validation triggers. It is executed manually in Oracle SQL Developer when preparing a new database schema.
2. The **Reinitialize Database** action on the application's Database page executes `schemas/reset-data.sql`. This script removes the existing application records and inserts the initial relational and spatial sample data.
3. After the SQL script has run, the application loads four sample images from `src/main/resources/initial-images/` and generates their SQL/MM Still Image descriptors.

Reinitialization replaces the current application dataset with the initial sample dataset. User-created records and images are deleted by this operation.

## 7. External libraries and components

The project uses the following external frameworks, libraries and browser components. These external libraries/components were approved for use in the project by the course instructor.

### Java and server-side dependencies

| Library / component | Version | Purpose |
|---|---|---|
| Spring Boot | `4.1.2` | Application framework and embedded web application runtime. |
| Spring MVC / WebMVC | Managed by Spring Boot | HTTP request handling and controller layer. |
| Spring JDBC | Managed by Spring Boot | Database access through JDBC. |
| Spring Validation | Managed by Spring Boot | Validation of submitted forms. |
| Thymeleaf | Managed by Spring Boot | Server-side HTML template rendering. |
| Spring Boot DevTools | Managed by Spring Boot | Optional development-time application restart support. |
| Oracle JDBC drivers (`ojdbc17`, `ojdbc11`) | As declared in `pom.xml` | JDBC connectivity to Oracle Database. |
| Oracle Spatial Java API (`sdoapi`) | `23.26` | `JGeometry` support for Oracle Spatial geometries. |
| Oracle Multimedia Java library (`ordim`) | `12.2.0.1.0` | Java access to Oracle `ORDImage` objects. |
| Lombok | Managed by Spring Boot | Compile-time Java boilerplate reduction, as configured in Maven. |
| Spring Boot test starters | Managed by Spring Boot | Test support for JDBC, Thymeleaf and WebMVC components. |
| Spring Boot dotenv integration (`springboot4-dotenv`) | `5.1.0` | Optional loading of local development settings from a `.env` file. |

### Browser-side libraries

| Library | Version | Purpose |
|---|---:|---|
| Bootstrap | 5.3.3 | Responsive layout and interface components. |
| Leaflet | 1.9.4 | Interactive map display. |
| Leaflet-Geoman Free | 2.18.3 | Drawing and editing map geometries. |

Bootstrap is loaded from jsDelivr and Leaflet/Leaflet-Geoman are loaded from unpkg in the HTML templates.

The Maven dependency and version configuration is maintained in `pom.xml`.

## 8. Running and using the application

The complete setup and startup procedure is documented in [README.md](README.md). In summary:

1. Execute `schemas/01_schema.sql` in the course Oracle Database schema.
2. Start the application with the Maven Wrapper.
3. Open `http://localhost:8080` and configure the Oracle JDBC URL, username and password on the Database page.
4. Select **Reinitialize Database** to load the sample data and images.
5. Use the navigation menu to manage records, view spatial data, perform analysis and access the in-app Help page.

The in-app Help page provides end-user instructions for record management, image operations, spatial analysis and database initialization.
