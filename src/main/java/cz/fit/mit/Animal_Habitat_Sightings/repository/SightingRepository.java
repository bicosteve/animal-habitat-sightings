package cz.fit.mit.Animal_Habitat_Sightings.repository;

import cz.fit.mit.Animal_Habitat_Sightings.model.Sighting;
import oracle.spatial.geometry.JGeometry;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class SightingRepository {
    public long insertSighting(Connection connection, Sighting sighting) throws Exception {
        String sql = """
                INSERT INTO sightings
                    (animal_id, sighted_at, notes, geom)
                VALUES (?, ?, ?, ?)
                """;

        try (PreparedStatement stmt = connection.prepareStatement(sql, new String[]{"SIGHTING_ID"})) {

            stmt.setLong(1, sighting.getAnimalId());

            if (sighting.getSightedAt() != null) {
                stmt.setTimestamp(2, Timestamp.valueOf(sighting.getSightedAt()));
            } else {
                stmt.setNull(2, Types.TIMESTAMP);
            }

            stmt.setString(3, sighting.getNotes());

            Struct obj = JGeometry.storeJS(connection, sighting.getGeom());
            stmt.setObject(4, obj);

            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }

        throw new SQLException("Creating sighting failed, no ID returned.");
    }

    public void updateSighting(Connection connection, Sighting sighting) throws Exception {
        String sql = """
            UPDATE sightings
            SET animal_id = ?,
                sighted_at = ?,
                notes = ?,
                geom = ?
            WHERE sighting_id = ?
            """;

        if (sighting.getGeom() == null) {
            throw new SQLException("Sighting geometry cannot be null.");
        }

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, sighting.getAnimalId());

            if (sighting.getSightedAt() != null) {
                stmt.setTimestamp(2,
                        Timestamp.valueOf(sighting.getSightedAt()));
            } else {
                stmt.setNull(2, Types.TIMESTAMP);
            }

            stmt.setString(3, sighting.getNotes());

            Struct obj = JGeometry.storeJS(
                    connection, sighting.getGeom());

            stmt.setObject(4, obj);
            stmt.setLong(5, sighting.getSightingId());

            stmt.executeUpdate();
        }
    }


    public List<Sighting> getAllSightings(Connection connection)
            throws SQLException {

        List<Sighting> sightings = new ArrayList<>();

        String sql = "SELECT * FROM sightings";

        try (PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rset = stmt.executeQuery()) {

            while (rset.next()) {
                Struct obj = (Struct) rset.getObject("geom");

                JGeometry geometry = obj != null
                        ? JGeometry.loadJS(obj)
                        : null;

                Timestamp timestamp = rset.getTimestamp("sighted_at");

                Sighting sighting = new Sighting(
                        rset.getLong("sighting_id"),
                        rset.getLong("animal_id"),
                        timestamp != null ? timestamp.toLocalDateTime() : null,
                        rset.getString("notes"),
                        geometry
                );

                sightings.add(sighting);
            }
        }

        return sightings;
    }

    /**
     * Returns one row per sighting for the list page, joined to the animal name
     * and flagged with whether an image exists. The point coordinates are
     * extracted from the geometry for display.
     */
    public List<Map<String, Object>> getAllSightingsForList(Connection connection) throws SQLException {
        List<Map<String, Object>> rows = new ArrayList<>();

        String sql = """
                SELECT s.sighting_id, s.animal_id, a.animal_name, s.sighted_at, 
                       s.notes,SDO_GEOM.SDO_POINTONSURFACE(s.geom, 0.05) AS point_location,
                       CASE WHEN EXISTS (
                           SELECT 1 FROM sighting_images i
                           WHERE i.sighting_id = s.sighting_id
                       ) THEN 1 ELSE 0 END AS has_image
                FROM sightings s
                JOIN animals a ON s.animal_id = a.animal_id
                ORDER BY s.sighted_at DESC
                """;

        try (PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rset = stmt.executeQuery()) {

            while (rset.next()) {
                double[] coordinates = getPointCoordinates(rset);

                Timestamp timestamp = rset.getTimestamp("sighted_at");

                Map<String, Object> row = new HashMap<>();
                row.put("sightingId", rset.getLong("sighting_id"));
                row.put("animalId", rset.getLong("animal_id"));
                row.put("animalName", rset.getString("animal_name"));
                row.put("sightedAt", timestamp != null ? timestamp.toLocalDateTime() : null);
                row.put("notes", rset.getString("notes"));
                row.put("hasImage", rset.getInt("has_image") == 1);

                if (coordinates != null && coordinates.length >= 2) {
                    row.put("longitude", coordinates[0]);
                    row.put("latitude", coordinates[1]);
                }

                rows.add(row);
            }
        }

        return rows;
    }

    public Map<String, Object> getSightingDetails(Connection connection, long sightingId) throws SQLException {
        String sql = """
                SELECT s.sighting_id, s.animal_id, a.animal_name, s.sighted_at, s.notes,
                       SDO_GEOM.SDO_POINTONSURFACE(s.geom, 0.05) AS point_location,
                       CASE WHEN EXISTS (
                           SELECT 1 FROM sighting_images i
                           WHERE i.sighting_id = s.sighting_id
                       ) THEN 1 ELSE 0 END AS has_image
                FROM sightings s
                JOIN animals a ON s.animal_id = a.animal_id
                WHERE s.sighting_id = ?
                """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, sightingId);

            try (ResultSet rset = stmt.executeQuery()) {
                if (rset.next()) {
                    double[] coordinates = getPointCoordinates(rset);
                    Timestamp timestamp = rset.getTimestamp("sighted_at");

                    Map<String, Object> details = new HashMap<>();

                    details.put("sightingId", rset.getLong("sighting_id"));
                    details.put("animalId", rset.getLong("animal_id"));
                    details.put("animalName", rset.getString("animal_name"));
                    details.put("sightedAt", timestamp != null ? timestamp.toLocalDateTime() : null);
                    details.put("notes", rset.getString("notes"));
                    details.put("hasImage", rset.getInt("has_image") == 1);

                    if (coordinates != null && coordinates.length >= 2) {
                        details.put("longitude", coordinates[0]);
                        details.put("latitude", coordinates[1]);
                    }

                    return details;
                }
            }
        }

        return null;
    }

    /**
     * Finds the biome(s) whose polygon contains this sighting's point.
     *
     * <p>A biome is a drawn landscape region (a polygon); a sighting is a
     * point. The relationship is purely spatial -- a sighting "is in" a biome
     * when its point falls within that biome's polygon. This is computed live
     * with {@code SDO_CONTAINS} rather than stored, so it stays correct even if
     * biome polygons are later added or edited.
     *
     * <p>Returns zero rows (point outside every biome), one row (the usual
     * case), or several rows (overlapping biomes). Each entry has
     * {@code biomeId} and {@code biomeName}.
     */
    public List<Map<String, Object>> getContainingBiomes(
            Connection connection, long sightingId) throws SQLException {

        List<Map<String, Object>> biomes = new ArrayList<>();

        String sql = """
                SELECT b.biome_id, b.biome_name
                FROM biomes b, sightings s
                WHERE s.sighting_id = ?
                  AND SDO_CONTAINS(b.geom, s.geom) = 'TRUE'
                ORDER BY b.biome_name
                """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, sightingId);

            try (ResultSet rset = stmt.executeQuery()) {
                while (rset.next()) {
                    Map<String, Object> biome = new HashMap<>();
                    biome.put("biomeId", rset.getLong("biome_id"));
                    biome.put("biomeName", rset.getString("biome_name"));
                    biomes.add(biome);
                }
            }
        }

        return biomes;
    }

    /**
     * Deletes the sighting and its image (if any) in one transaction.
     *
     * <p>The FK chain is {@code sightings &larr; sighting_images} (1:1, no
     * cascade in the schema), so we delete the image row first, then the
     * sighting. The whole thing is atomic -- either both rows go, or neither
     * does -- which also avoids an {@code ORA-02292} FK violation.
     */
    public void deleteSighting(Connection connection, long sightingId) throws SQLException {
        boolean previousAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);

        try {
            runUpdate(connection,
                    "DELETE FROM sighting_images WHERE sighting_id = ?", sightingId);
            runUpdate(connection,
                    "DELETE FROM sightings WHERE sighting_id = ?", sightingId);

            connection.commit();
        } catch (SQLException ex) {
            connection.rollback();
            throw ex;
        } finally {
            connection.setAutoCommit(previousAutoCommit);
        }
    }

    private void runUpdate(Connection connection, String sql, long sightingId)
            throws SQLException {

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, sightingId);
            stmt.executeUpdate();
        }
    }

    public Map<String, Long> getInitialSightingIds(Connection connection) throws SQLException {
        Map<String, Long> sightings = new HashMap<>();
        String sql = """
            SELECT a.animal_name, s.sighting_id
            FROM sightings s
            JOIN animals a ON a.animal_id = s.animal_id
            WHERE s.notes LIKE 'Initial sighting:%'
            """;

        try (PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                sightings.put(
                        rs.getString("animal_name"),
                        rs.getLong("sighting_id")
                );
            }
        }

        return sightings;
    }

    private double[] getPointCoordinates(ResultSet rset) throws SQLException {
        Struct pointObject = (Struct) rset.getObject("point_location");

        if (pointObject == null) {
            return null;
        }

        JGeometry point = JGeometry.loadJS(pointObject);
        return point != null ? point.getPoint() : null;
    }
}
