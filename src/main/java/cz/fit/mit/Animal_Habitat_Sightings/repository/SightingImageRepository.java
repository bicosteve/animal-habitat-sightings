package cz.fit.mit.Animal_Habitat_Sightings.repository;

import oracle.jdbc.internal.OraclePreparedStatement;
import oracle.jdbc.internal.OracleResultSet;
import oracle.ord.im.OrdImage;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

@Repository
public class SightingImageRepository {
    private static final Logger LOGGER =
            Logger.getLogger(SightingImageRepository.class.getName());

    /**
     * Stores the image for a sighting and then populates its Oracle Multimedia
     * SQL/MM Still Image feature descriptors.
     *
     * <p>The work is split into two transactions on purpose:
     * <ol>
     *   <li>The ORDImage (the actual photo) is stored and committed first, so
     *       the photo is always saved.</li>
     *   <li>The {@code SI_StillImage} + feature columns (average colour, colour
     *       histogram, positional colour, texture) are then derived from the
     *       stored image. If that step fails -- which can happen for valid but
     *       awkward images -- it is rolled back and logged, leaving those
     *       columns NULL, but the photo from step 1 is untouched.</li>
     * </ol>
     *
     * @return {@code true} if the still-image feature descriptors were
     *         populated; {@code false} if the photo was stored but the
     *         descriptors could not be (the photo still displays normally).
     */
    public boolean insertImage(Connection connection, long sightingId, byte[] imageData) throws Exception {
        storeOrdImage(connection, sightingId, imageData);
        return populateStillImageFeatures(connection, sightingId);
    }

    // Updates images
    public boolean updateImage(Connection connection, long sightingId, byte[] imageData) throws Exception {
        storeOrdImage(connection, sightingId, imageData);
        return populateStillImageFeatures(connection, sightingId);
    }

    /**
     * Writes the ORDImage LOB in a single transaction.
     *
     * <p>The write-back (INSERT init -> SELECT ... FOR UPDATE ->
     * loadDataFromByteArray -> UPDATE) must run as one transaction. Under JDBC
     * auto-commit each statement commits on its own, which releases the FOR
     * UPDATE lock early and leaves the LOB locator populated with incomplete
     * bytes -- the image is then stored corrupt (broken on display) without
     * raising an error. We therefore switch auto-commit off for the duration
     * and commit once at the end.
     */
    private void storeOrdImage(Connection connection, long sightingId, byte[] imageData) throws Exception {
        boolean previousAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);

        try {
            String checkSql = """
                SELECT 1
                FROM sighting_images
                WHERE sighting_id = ?
                FOR UPDATE
                """;

            boolean imageExists;

            try (PreparedStatement stmt = connection.prepareStatement(checkSql)) {
                stmt.setLong(1, sightingId);

                try (ResultSet rs = stmt.executeQuery()) {
                    imageExists = rs.next();
                }
            }

            if (!imageExists) {
                String insertSql = """
                    INSERT INTO sighting_images (sighting_id, image)
                    VALUES (?, ORDSYS.ORDImage.init())
                    """;

                try (PreparedStatement stmt = connection.prepareStatement(insertSql)) {
                    stmt.setLong(1, sightingId);
                    stmt.executeUpdate();
                }
            }

            String selectSql = """
                    SELECT image
                    FROM sighting_images
                    WHERE sighting_id = ?
                    FOR UPDATE
                    """;

            try (PreparedStatement stmt = connection.prepareStatement(selectSql)) {
                stmt.setLong(1, sightingId);

                try (ResultSet resultSet = stmt.executeQuery()) {

                    if (!resultSet.next()) {
                        throw new SQLException("Sighting image record not found.");
                    }

                    OracleResultSet rset = (OracleResultSet) resultSet;

                    OrdImage image = (OrdImage) rset.getORAData(
                            1, OrdImage.getORADataFactory());

                    image.loadDataFromByteArray(imageData);
                    image.setProperties();

                    String updateSql = """
                            UPDATE sighting_images
                            SET image = ?
                            WHERE sighting_id = ?
                            """;

                    try (PreparedStatement updateStmt =
                                 connection.prepareStatement(updateSql)) {

                        OraclePreparedStatement oracleStmt =
                                (OraclePreparedStatement) updateStmt;

                        oracleStmt.setORAData(1, image);
                        oracleStmt.setLong(2, sightingId);
                        oracleStmt.executeUpdate();
                    }
                }
            }

            connection.commit();
        } catch (Exception ex) {
            connection.rollback();
            throw ex;
        } finally {
            connection.setAutoCommit(previousAutoCommit);
        }
    }

    // Rotates the stored Image and regenerates its SI data
    public boolean rotateImage(Connection connection, long sightingId, int degrees) throws Exception {
        if (degrees != 90 && degrees != 180 && degrees != 270) {
            throw new IllegalArgumentException("Invalid rotation angle.");
        }

        boolean previousAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);

        try {
            String selectSql = """
                SELECT image
                FROM sighting_images
                WHERE sighting_id = ?
                FOR UPDATE
                """;

            try (PreparedStatement statement =
                         connection.prepareStatement(selectSql)) {

                statement.setLong(1, sightingId);

                try (ResultSet resultSet = statement.executeQuery()) {

                    if (!resultSet.next()) {
                        throw new SQLException("No image found for this sighting.");
                    }

                    OracleResultSet oracleResultSet =
                            (OracleResultSet) resultSet;

                    OrdImage image = (OrdImage) oracleResultSet.getORAData(
                            1, OrdImage.getORADataFactory());

                    if (image == null || image.getContentLength() <= 0) {
                        throw new SQLException("The stored image is empty.");
                    }

                    // Positive angles rotate clockwise.
                    image.process("rotate=\"" + degrees + ".0\"");

                    String updateSql = """
                        UPDATE sighting_images
                        SET image = ?,
                            image_si = NULL,
                            image_ac = NULL,
                            image_ch = NULL,
                            image_pc = NULL,
                            image_tx = NULL
                        WHERE sighting_id = ?
                        """;

                    try (PreparedStatement updateStatement =
                                 connection.prepareStatement(updateSql)) {

                        OraclePreparedStatement oracleStatement =
                                (OraclePreparedStatement) updateStatement;

                        oracleStatement.setORAData(1, image);
                        oracleStatement.setLong(2, sightingId);
                        oracleStatement.executeUpdate();
                    }
                }
            }

            connection.commit();

        } catch (Exception e) {
            connection.rollback();
            throw e;

        } finally {
            connection.setAutoCommit(previousAutoCommit);
        }

        // Regenerates SI data
        return populateStillImageFeatures(connection, sightingId);
    }


    public boolean cropImage(Connection connection, long sightingId,
                             double x, double y, double width, double height) throws Exception {
        if (!isFraction(x) || !isFraction(y) || !isFraction(width) || !isFraction(height)) {
            throw new IllegalArgumentException("Crop box values must be between 0.0 and 1.0.");
        }
        if (width <= 0.0 || height <= 0.0) {
            throw new IllegalArgumentException("Crop box must have a positive width and height.");
        }
        if (x + width > 1.0 || y + height > 1.0) {
            throw new IllegalArgumentException("Crop box runs outside the image bounds.");
        }

        boolean previousAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);

        try {
            String selectSql = """
                    SELECT image
                    FROM sighting_images
                    WHERE sighting_id = ?
                    FOR UPDATE
                    """;

            try (PreparedStatement statement =
                         connection.prepareStatement(selectSql)) {

                statement.setLong(1, sightingId);

                try (ResultSet resultSet = statement.executeQuery()) {

                    if (!resultSet.next()) {
                        throw new SQLException("No image found for this sighting.");
                    }

                    OracleResultSet oracleResultSet =
                            (OracleResultSet) resultSet;

                    OrdImage image = (OrdImage) oracleResultSet.getORAData(
                            1, OrdImage.getORADataFactory());

                    if (image == null || image.getContentLength() <= 0) {
                        throw new SQLException("The stored image is empty.");
                    }

                    // The database owns the real dimensions; fractions are
                    // resolved against the image's own pixel size here.
                    int imageWidth = image.getWidth();
                    int imageHeight = image.getHeight();

                    int originX = (int) Math.round(x * imageWidth);
                    int originY = (int) Math.round(y * imageHeight);
                    int cutWidth = (int) Math.round(width * imageWidth);
                    int cutHeight = (int) Math.round(height * imageHeight);

                    // A valid fractional box can still round to an empty pixel
                    // box on a small image; Oracle's cut operator rejects that.
                    if (cutWidth < 1 || cutHeight < 1) {
                        throw new SQLException("Crop box is too small for this image.");
                    }

                    // cut=originX originY width height, in image pixels.
                    // The four values are space-separated INTEGERs with no
                    // surrounding quotes -- quoting them makes Oracle fail to
                    // tokenise the rectangle (ORA-29400 / IMG-00505).
                    image.process("cut=" + originX + " " + originY + " "
                            + cutWidth + " " + cutHeight);

                    String updateSql = """
                            UPDATE sighting_images
                            SET image = ?,
                                image_si = NULL,
                                image_ac = NULL,
                                image_ch = NULL,
                                image_pc = NULL,
                                image_tx = NULL
                            WHERE sighting_id = ?
                            """;

                    try (PreparedStatement updateStatement =
                                 connection.prepareStatement(updateSql)) {

                        OraclePreparedStatement oracleStatement =
                                (OraclePreparedStatement) updateStatement;

                        oracleStatement.setORAData(1, image);
                        oracleStatement.setLong(2, sightingId);
                        oracleStatement.executeUpdate();
                    }
                }
            }

            connection.commit();

        } catch (Exception e) {
            connection.rollback();
            throw e;

        } finally {
            connection.setAutoCommit(previousAutoCommit);
        }

        // Regenerates SI data
        return populateStillImageFeatures(connection, sightingId);
    }

    private static boolean isFraction(double value) {
        return value >= 0.0 && value <= 1.0;
    }

    public List<Map<String, Object>> getSightingsWithImages(Connection connection)
            throws SQLException {

        List<Map<String, Object>> results = new ArrayList<>();

        String sql = """
            SELECT si.sighting_id, a.animal_name
            FROM sighting_images si
            JOIN sightings s ON s.sighting_id = si.sighting_id
            JOIN animals a ON a.animal_id = s.animal_id
            WHERE si.image_si IS NOT NULL
              AND si.image_ac IS NOT NULL
              AND si.image_ch IS NOT NULL
              AND si.image_pc IS NOT NULL
              AND si.image_tx IS NOT NULL
            ORDER BY si.sighting_id DESC
            """;

        try (PreparedStatement stmt = connection.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Map<String, Object> sighting = new HashMap<>();
                sighting.put("sightingId", rs.getLong("sighting_id"));
                sighting.put("animalName", rs.getString("animal_name"));
                results.add(sighting);
            }
        }

        return results;
    }

    /**
     * Populates the SQL/MM Still Image columns from the already-stored
     * ORDImage, in its own transaction.
     *
     * <p>Per the Oracle Multimedia convention, {@code image_si} is built from
     * the image's BLOB content ({@code ORDSYS.ORDImage.getContent}), and the
     * four feature descriptors are derived from that {@code SI_StillImage}.
     * Because the features depend on {@code image_si}, they are set in a second
     * statement after it exists.
     *
     * @return {@code true} on success; {@code false} if extraction failed (the
     *         columns are left NULL and the photo is unaffected).
     */
    private boolean populateStillImageFeatures(Connection connection, long sightingId) {
        boolean previousAutoCommit = true;

        try {
            previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            // 1. Create SI_StillImage
            String stillImageSql = """
            UPDATE sighting_images si
            SET si.image_si = SI_StillImage(si.image.getContent())
            WHERE si.sighting_id = ?
            """;

            try (PreparedStatement statement =
                         connection.prepareStatement(stillImageSql)) {

                statement.setLong(1, sightingId);
                statement.executeUpdate();
            }

            // 2. Initialize and cache image features
            String initializeFeaturesSql = """
            DECLARE
                v_image SI_StillImage;
            BEGIN
                SELECT image_si
                INTO v_image
                FROM sighting_images
                WHERE sighting_id = ?
                FOR UPDATE;

                v_image.SI_InitFeatures();

                UPDATE sighting_images
                SET image_si = v_image
                WHERE sighting_id = ?;
            END;
            """;

            try (PreparedStatement statement =
                         connection.prepareStatement(initializeFeaturesSql)) {

                statement.setLong(1, sightingId);
                statement.setLong(2, sightingId);
                statement.execute();
            }

            // 3. Generate feature descriptors
            String featuresSql = """
            UPDATE sighting_images si
            SET
                si.image_ac = SI_AverageColor(si.image_si),
                si.image_ch = SI_ColorHistogram(si.image_si),
                si.image_pc = SI_PositionalColor(si.image_si),
                si.image_tx = SI_Texture(si.image_si)
            WHERE si.sighting_id = ?
            """;

            try (PreparedStatement statement =
                         connection.prepareStatement(featuresSql)) {

                statement.setLong(1, sightingId);
                statement.executeUpdate();
            }

            connection.commit();
            return true;

        } catch (Exception e) {
            try {
                connection.rollback();
            } catch (SQLException rollbackException) {
                rollbackException.printStackTrace();
            }

            e.printStackTrace();
            return false;

        } finally {
            try {
                connection.setAutoCommit(previousAutoCommit);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    public Map<String, Object> getImage(Connection connection, long sightingId) throws Exception {
        String sql = """
            SELECT image
            FROM sighting_images
            WHERE sighting_id = ?
            """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, sightingId);

            try (ResultSet resultSet = stmt.executeQuery()) {
                if (resultSet.next()) {
                    OracleResultSet rset = (OracleResultSet) resultSet;

                    OrdImage image = (OrdImage) rset.getORAData(
                            1, OrdImage.getORADataFactory());

                    if (image == null || image.getContentLength() == 0) {
                        return null;
                    }

                    byte[] imageData = image.getDataInByteArray();

                    Map<String, Object> result = new HashMap<>();
                    result.put("imageData", imageData);
                    result.put("mimeType", image.getMimeType());

                    return result;
                }
            }
        }
        return null;
    }

    public List<Map<String, Object>> searchSimilarImages(Connection connection, long sourceSightingId) throws SQLException {
        List<Map<String, Object>> results = new ArrayList<>();

        String sql = """
                SELECT
                    target.sighting_id,
                    a.animal_name,
                    SI_ScoreByFtrList(
                        SI_MkFtrList(
                            source.image_ac, 0.25,
                            source.image_ch, 0.25,
                            source.image_pc, 0.25,
                            source.image_tx, 0.25
                        ),
                        target.image_si
                    ) AS match_score
                FROM sighting_images source
                JOIN sighting_images target
                    ON target.image_si IS NOT NULL
                JOIN sightings s
                    ON s.sighting_id = target.sighting_id
                JOIN animals a
                    ON a.animal_id = s.animal_id
                WHERE source.sighting_id = ?
                  AND source.image_ac IS NOT NULL
                  AND source.image_ch IS NOT NULL
                  AND source.image_pc IS NOT NULL
                  AND source.image_tx IS NOT NULL
                  AND target.sighting_id <> source.sighting_id
                ORDER BY match_score ASC
                """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, sourceSightingId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> match = new HashMap<>();
                    match.put("sightingId", rs.getLong("sighting_id"));
                    match.put("matchScore", rs.getDouble("match_score"));
                    match.put("animalName", rs.getString("animal_name"));

                    results.add(match);
                }
            }
        }

        return results;
    }

    // Deletes the image and its SQL/MM descriptors without deleting the sighting.
    public boolean deleteImage(Connection connection, long sightingId) throws SQLException {
        String sql = """
            DELETE FROM sighting_images
            WHERE sighting_id = ?
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, sightingId);
            return statement.executeUpdate() > 0;
        }
    }
}
