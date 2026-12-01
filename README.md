# Animal Habitats and Sightings Management System

A Java web application for managing wildlife data in an Oracle Database. It supports relational records, spatial data, interactive maps, spatial analysis and image management.

This README explains the prerequisites, database setup and how to start the application.

## Main features

- Management of animals, habitats, biomes, sightings, checkpoints and wildlife trails.
- Creation and editing of spatial geometries on interactive maps.
- Spatial calculations and searches using Oracle Spatial.
- Sighting image upload, replacement, rotation, removal and similar-image search using Oracle Multimedia.

## Requirements

- **Java Development Kit (JDK) 21**.
- Oracle SQL Developer (or another compatible Oracle SQL client) to create the database schema.

The project includes the Maven Wrapper (`mvnw` and `mvnw.cmd`), so a separate Maven installation is not required.

## 1. Create the database schema

This is a one-time step when setting up the application in a new database schema.

1. Open Oracle SQL Developer and connect to your Oracle database account.
2. Open `schemas/01_schema.sql` from the project directory.
3. Execute the file **as a script**.

The script creates the application's tables, constraints, spatial metadata registrations, spatial indexes and geometry-validation triggers.

The application loads its initial records through the **Reinitialize Database** function. Do not run `schemas/02_data.sql` as part of the normal setup process.

## 2. Start the application

Open a terminal in the project root directory, where `pom.xml` is located.

### Windows

In PowerShell or Command Prompt, run:

```powershell
.\mvnw.cmd spring-boot:run
```

### Linux

Make the Maven Wrapper executable (this is safe to run even if it is already executable), then start the application:

```bash
chmod +x mvnw
./mvnw spring-boot:run
```

Maven will build the application and download any dependencies that are not already available locally. The first run may take longer.

When the application has started, open it in a browser:

[http://localhost:8080](http://localhost:8080)

The application uses port **8080** by default.

## 3. Configure the database connection

1. In the application, open the **Database** page from the navigation bar, or go directly to [http://localhost:8080/database](http://localhost:8080/database).
2. Enter the Oracle JDBC URL, database username and password.
3. Save the settings. The application tests the connection before accepting the credentials.

Use the JDBC URL supplied for your Oracle account; it depends on the database environment.

## 4. Load the initial data

After creating the schema and configuring the database connection:

1. Open the **Database** page.
2. Select **Reinitialize Database** and confirm the operation if prompted.
3. Wait for the initialization to finish before leaving the page.

The application clears the existing project data and loads the initial dataset: animals, biomes, habitats, sightings, checkpoints and wildlife trails. It also loads the four sample sighting images and generates the image metadata used by the similar-image search.

**Warning:** Reinitialization replaces the existing application data with the sample dataset. Records and images previously added through the application will be deleted.

Image processing takes approximately **10 seconds per image**. For the four initial images, allow around **40 seconds**, depending on database performance.

## Project files

- `pom.xml` — Maven project configuration and dependencies.
- `mvnw` and `mvnw.cmd` — Maven Wrapper scripts for Linux and Windows.
- `.mvn/wrapper/` — Maven Wrapper configuration.
- `schemas/01_schema.sql` — database schema creation script.
- `schemas/reset-data.sql` — initial data reset script used by the application's reinitialization process.
- `schemas/03_queries.sql` — example and verification SQL queries.
- `src/` — application source code and resources.

## Notes

- The database schema must be created before using the application for the first time.
- Database credentials should be entered through the application's **Database** page.
- Run the application from the project root directory so that the initialization process can locate the SQL files in `schemas/`.
