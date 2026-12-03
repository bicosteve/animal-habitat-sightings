# Animal Habitats and Sightings Management System — Technical & System Overview

This document provides a technical overview of the application architecture, database integration, spatial functions, and multimedia capabilities for developers, evaluators, and system administrators.

---

## 1. System Architecture

- **Application Layer**: Built as a client-server web system using **Java 17+** (JDK 17 / 21) and **Spring Boot**:

- **Presentation Layer**: Responsive HTML5 user interface built with Bootstrap 5, Leaflet JS, and Leaflet Geoman for map drawing and geometry editing.
- **Application Layer**: Spring MVC controllers, domain models, validation binders, and service classes managing transaction boundaries.
- **Data Access Layer**: Direct JDBC repositories utilizing standard Oracle JDBC drivers, `oracle.spatial.geometry.JGeometry` mapping, and `oracle.ord.im.OrdImage` multimedia handling.
- **Database Server**: Oracle Database 19c/21c/23c Enterprise Edition providing Oracle Spatial (`MDSYS.SDO_GEOMETRY`) and Oracle Multimedia (`ORDSYS.ORDImage`, `ORDSYS.SI_StillImage`).

---

## 2. Oracle Spatial Design & Implementation

### 2.1 Coordinate System & Metadata
- **Spatial Reference System**: WGS 84 / EPSG:4326 (`SDO_SRID = 4326`), utilizing geodetic longitude/latitude coordinates.
- **Metadata Registration**: Registered in `USER_SDO_GEOM_METADATA` for all 5 spatial entity layers (`HABITATS`, `BIOMES`, `CHECKPOINTS`, `SIGHTINGS`, `WILDLIFE_TRAILS`).
- **Spatial Indexing**: 2D R-Tree domain indexes created with `INDEXTYPE IS MDSYS.SPATIAL_INDEX_V2`.
- **Integrity Enforcement**: `BEFORE INSERT OR UPDATE` PL/SQL triggers enforce geometry non-nullness, expected `SDO_GTYPE` (2001 point, 2002 line, 2003 polygon), SRID 4326, and geometry validity via `SDO_GEOM.VALIDATE_GEOMETRY_WITH_CONTEXT`.

### 2.2 Spatial Operators & Analysis
- **Topological Relationships**: `SDO_RELATE` with `mask=INSIDE` and `mask=ANYINTERACT` checks intersecting biomes, habitats containing checkpoints/sightings, and trails passing through habitats.
- **Spatial Containment & Proximity**: `SDO_CONTAINS` for sightings inside biomes; `SDO_WITHIN_DISTANCE` for sightings near wildlife trails.
- **Geodetic Calculations**:
  - `SDO_GEOM.SDO_AREA` calculates polygon areas in square metres/kilometres.
  - `SDO_GEOM.SDO_LENGTH` calculates line lengths and polygon perimeters in metres/kilometres.
  - `SDO_GEOM.SDO_CENTROID` calculates spatial polygon centroids.
  - `SDO_GEOM.SDO_DISTANCE` computes minimum distances between spatial entities.
  - `SDO_GEOM.SDO_POINTONSURFACE` derives representative point locations for spatial display.

---

## 3. Oracle Multimedia Design & Implementation

### 3.1 Image Storage & In-Database Processing
- **BLOB Storage**: Stored as `ORDSYS.ORDImage` objects in the `SIGHTING_IMAGES` table.
- **In-Database Image Transformations**:
  - **Rotation**: `ORDImage.process("rotate=90.0")` performs in-database pixel rotation.
  - **Cropping**: `ORDImage.process("cut=originX originY width height")` crops images on the Oracle database server.

### 3.2 Content-Based Image Retrieval (CBIR)
- **Feature Extraction**: Images are indexed using Oracle Multimedia SQL/MM Still Image features:
  - `SI_AverageColor`
  - `SI_ColorHistogram`
  - `SI_PositionalColor`
  - `SI_Texture`
- **Similarity Scoring**: `SI_ScoreByFtrList` and `SI_MkFtrList` calculate distance scores between a target photo and stored photos to return ranked similar sightings.

---

## 4. Operational Procedures

- **Web Help Section**: Users can access interactive user guidance directly within the running application at `/help`.
- **Runtime Credentials**: Database credentials can be configured dynamically without restarting or rebuilding the application at `/database`.
- **Data Reinitialization**: Database contents can be reset to the original sample dataset at `/database` using the "Reinitialize Database" button.
