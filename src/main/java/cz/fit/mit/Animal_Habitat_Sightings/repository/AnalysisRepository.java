package cz.fit.mit.Animal_Habitat_Sightings.repository;

import oracle.spatial.geometry.JGeometry;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Read-only spatial analysis queries that span several tables: area and
 * perimeter of the polygon entities (habitats, biomes) and the shortest
 * distance between any two geometries regardless of their type.
 */
@Repository
public class AnalysisRepository {

    /** Tolerance (in the layer's units) passed to the SDO_GEOM functions. */
    private static final double TOLERANCE = 0.05;

    /**
     * Area (SQ_M) and perimeter (M) of every habitat and every biome, each
     * with its polygon geometry and centroid so the map can draw the shape
     * and place a label. Each row carries {@code type} ("Habitat"/"Biome"),
     * {@code name}, {@code area}, {@code perimeter}, {@code geometry}
     * ({@link JGeometry} polygon) and {@code centroid} ({@link JGeometry}
     * point), ordered by type then name.
     */
    public List<Map<String, Object>> getAreaAndPerimeter(Connection connection)
            throws SQLException {

        String sql = """
            SELECT 'Habitat' AS type, habitat_name AS name,
                   SDO_GEOM.SDO_AREA(geom, ?, 'unit=SQ_M') AS area,
                   SDO_GEOM.SDO_LENGTH(geom, ?, 'unit=M') AS perimeter
            FROM habitats
            UNION ALL
            SELECT 'Biome' AS type, biome_name AS name,
                   SDO_GEOM.SDO_AREA(geom, ?, 'unit=SQ_M') AS area,
                   SDO_GEOM.SDO_LENGTH(geom, ?, 'unit=M') AS perimeter
            FROM biomes
            ORDER BY type, name
            """;

        List<Map<String, Object>> rows = new ArrayList<>();

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setDouble(1, TOLERANCE);
            stmt.setDouble(2, TOLERANCE);
            stmt.setDouble(3, TOLERANCE);
            stmt.setDouble(4, TOLERANCE);

            try (ResultSet rset = stmt.executeQuery()) {
                while (rset.next()) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("type", rset.getString("type"));
                    row.put("name", rset.getString("name"));
                    row.put("area", rset.getDouble("area"));
                    row.put("perimeter", rset.getDouble("perimeter"));
                    rows.add(row);
                }
            }
        }

        return rows;
    }

    /**
     * Shortest distance (in metres) between any two geometries, identified by
     * their table and primary-key column (supplied by the service from a
     * fixed whitelist, never from user input) and their ids. Returns
     * {@code null} if either geometry cannot be found.
     */
    public Double getDistance(Connection connection,
                              String fromTable, String fromPk, long fromId,
                              String toTable, String toPk, long toId) throws SQLException {

        String sql = "SELECT SDO_GEOM.SDO_DISTANCE(a.geom, b.geom, ?, 'unit=M') AS distance "
                + "FROM " + fromTable + " a, " + toTable + " b "
                + "WHERE a." + fromPk + " = ? AND b." + toPk + " = ?";

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setDouble(1, TOLERANCE);
            stmt.setLong(2, fromId);
            stmt.setLong(3, toId);

            try (ResultSet rset = stmt.executeQuery()) {
                if (rset.next()) {
                    return rset.getDouble("distance");
                }
            }
        }

        return null;
    }

    /**
     * Returns a selected feature's own geometry plus a single representative
     * point (centroid for a polygon, a point on the surface/line otherwise) so
     * the map can draw the feature and anchor the connecting distance line.
     * The map carries {@code geometry} ({@link JGeometry}) and
     * {@code point} ({@link JGeometry} point), or is empty if not found. The
     * table and primary-key names come from the service whitelist.
     */
    public Map<String, Object> getFeatureForMap(Connection connection,
                                                String table, String pk, String nameColumn,
                                                long id) throws SQLException {

        // SDO_POINTONSURFACE works for polygons, lines and points, giving a
        // representative point for any geometry type.
        String sql = "SELECT " + nameColumn + " AS name, geom, "
                + "SDO_GEOM.SDO_POINTONSURFACE(geom, ?) AS rep_point "
                + "FROM " + table + " WHERE " + pk + " = ?";

        Map<String, Object> feature = new HashMap<>();

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setDouble(1, TOLERANCE);
            stmt.setLong(2, id);

            try (ResultSet rset = stmt.executeQuery()) {
                if (rset.next()) {
                    feature.put("name", rset.getString("name"));

                    Struct geomObj = (Struct) rset.getObject("geom");
                    feature.put("geometry", geomObj != null ? JGeometry.loadJS(geomObj) : null);

                    Struct pointObj = (Struct) rset.getObject("rep_point");
                    feature.put("point", pointObj != null ? JGeometry.loadJS(pointObj) : null);
                }
            }
        }

        return feature;
    }

    public List<Map<String, Object>> getAllSpatialFeatures(Connection connection)
            throws SQLException {

        List<Map<String, Object>> features = new ArrayList<>();

        appendSpatialFeatures(connection, features,
                "habitat", "habitats", "habitat_id", "habitat_name");

        appendSpatialFeatures(connection, features,
                "biome", "biomes", "biome_id", "biome_name");

        appendSpatialFeatures(connection, features,
                "checkpoint", "checkpoints", "checkpoint_id", "checkpoint_name");

        appendSpatialFeatures(connection, features,
                "trail", "wildlife_trails", "trail_id", "trail_name");

        appendSpatialFeatures(connection, features,
                "sighting", "sightings", "sighting_id",
                "COALESCE(NULLIF(TRIM(notes), ''), 'Sighting #' || TO_CHAR(sighting_id))");

        return features;
    }

    private void appendSpatialFeatures(Connection connection, List<Map<String, Object>> features, String type,
            String table, String idColumn, String nameExpression) throws SQLException {
        String sql = "SELECT " + idColumn + " AS feature_id, "
                + nameExpression + " AS feature_name, geom "
                + "FROM " + table + " WHERE geom IS NOT NULL";

        try (PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Struct geomObject = (Struct) rs.getObject("geom");

                Map<String, Object> feature = new HashMap<>();
                feature.put("type", type);
                feature.put("id", rs.getLong("feature_id"));
                feature.put("name", rs.getString("feature_name"));
                feature.put("geometry", geomObject != null
                        ? JGeometry.loadJS(geomObject) : null);

                features.add(feature);
            }
        }
    }
}
