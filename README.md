# Animal Habitats and Sightings Management System

A Java web application for managing wildlife records and demonstrating the storage, processing, querying and presentation of spatial and multimedia data in Oracle Database.

This README describes the prerequisites, database setup and how to build and start the application. For the system architecture, database model, spatial and multimedia implementation, and external libraries, see [DOCUMENTATION.md](DOCUMENTATION.md). The running application also includes a user guide on its **Help** page.

## Requirements

- **JDK 17 or newer.** The Maven project is configured for Java 17 compatibility; development was carried out using JDK 21.
- Access to the course Oracle Database Enterprise Edition environment, with the Oracle Spatial and Oracle Multimedia / SQL-MM functionality used by the application.
- Oracle SQL Developer, or another Oracle SQL client, to create the database schema.
- Internet access for the first Maven build to download dependencies and for the browser to load Bootstrap, Leaflet and Leaflet-Geoman assets from their CDNs.

The Maven Wrapper is included, so a separate Maven installation is not required.

## 1. Create the database schema

This is a one-time step when setting up the application in a new database schema.

1. Open Oracle SQL Developer and connect to your assigned Oracle database account.
2. Open `schemas/01_schema.sql` from the project directory.
3. Execute the script **as a script**.

The script creates the application's tables, primary and foreign keys, regular indexes, spatial metadata registrations, spatial indexes and geometry-validation triggers.

Do not execute the reset script manually as part of the initial schema creation. The application runs `schemas/reset-data.sql` when **Reinitialize Database** is selected.

## 2. Build and start the application

Open a terminal in the project root directory, where `pom.xml` is located.

### Windows

In PowerShell or Command Prompt, run:

```powershell
.\mvnw.cmd spring-boot:run
```

### Linux

Make the Maven Wrapper executable, then start the application:

```bash
chmod +x mvnw
./mvnw spring-boot:run
```

Maven builds the application and downloads dependencies that are not already available locally. The first run may take longer.

When the application has started, open it in a browser:

[http://localhost:8080](http://localhost:8080)

The application uses port **8080** by default.

## 3. Configure the Oracle connection

1. Open the **Database** page from the navigation bar, or go directly to [http://localhost:8080/database](http://localhost:8080/database).
2. Enter the Oracle JDBC URL, database username and password.
3. Save the settings. The application tests the connection before accepting the credentials.

## 4. Load the initial data

After creating the schema and configuring the database connection:

1. Open the **Database** page.
2. Select **Reinitialize Database** and confirm the operation if prompted.
3. Wait for initialization to finish before leaving the page.

The application clears the existing project data and loads the sample animals, biomes, habitats, sightings, checkpoints and wildlife trails. It then loads the four sample sighting images from `src/main/resources/initial-images/` and generates the image descriptors used by Similar Image Search.

**Warning:** Reinitialization replaces the existing application data with the sample dataset. Records and images previously added through the application will be deleted.

Image processing takes approximately **10 seconds per image**. For the four initial images, allow around **40 seconds**, depending on database performance.

## Project files

- `pom.xml` — Maven project configuration, Java compatibility level and dependencies.
- `mvnw` and `mvnw.cmd` — Maven Wrapper scripts for Linux and Windows.
- `.mvn/wrapper/` — Maven Wrapper configuration.
- `schemas/01_schema.sql` — database schema creation script.
- `schemas/reset-data.sql` — sample-data reset script executed by the application.
- `src/main/java/` — Java application source code.
- `src/main/resources/templates/` — Thymeleaf pages.
- `src/main/resources/static/` — CSS and JavaScript assets.
- `src/main/resources/initial-images/` — four sample sighting images.
- `src/test/` — automated tests.

## Notes

- Create the database schema before using the application for the first time.
- Database credentials should be entered through the application's **Database** page. Do not include personal credentials or a populated `.env` file in the submitted project. `.env-example` contains example configuration names only.
- Run the application from the project root directory so that the initialization process can locate `schemas/reset-data.sql`.
- A prebuilt JAR is optional and is not required; the application can be built and started from the included Maven project and source code.
