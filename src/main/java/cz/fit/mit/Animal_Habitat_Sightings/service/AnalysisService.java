package cz.fit.mit.Animal_Habitat_Sightings.service;

import cz.fit.mit.Animal_Habitat_Sightings.AnimalHabitatSightingsApplication;
import cz.fit.mit.Animal_Habitat_Sightings.repository.AnalysisRepository;
import oracle.spatial.geometry.JGeometry;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnalysisService {

    private final AnalysisRepository analysisRepository;

    public AnalysisService(AnalysisRepository analysisRepository) {
        this.analysisRepository = analysisRepository;
    }

    /** Immutable table + primary-key + name-column mapping for one entity type. */
    private record GeometrySource(String table, String pk, String nameColumn) {
    }

    /**
     * Whitelist of the entity types that carry a geometry. The table, primary
     * key, and name-column names come only from this map, never from request
     * data, so they are safe to splice into SQL.
     */
    private static final Map<String, GeometrySource> SOURCES = Map.of(
            "habitat",   new GeometrySource("habitats", "habitat_id", "habitat_name"),
            "biome",     new GeometrySource("biomes", "biome_id", "biome_name"),
            "checkpoint",new GeometrySource("checkpoints", "checkpoint_id", "checkpoint_name"),
            "trail",     new GeometrySource("wildlife_trails", "trail_id", "trail_name"),
            // Sightings have no name column; their notes are used as a label
            // and the service falls back to "Sighting #<id>" when blank.
            "sighting",  new GeometrySource("sightings", "sighting_id", "notes")
    );

    // Gets area and Perimeter of a geometry
    public List<Map<String, Object>> getAreaAndPerimeter() throws Exception {
        try (Connection conn = AnimalHabitatSightingsApplication.getConnection()) {
            return analysisRepository.getAreaAndPerimeter(conn);
        }
    }

    /**
     * Shortest distance (metres) between two selected entities, each given as
     * a type ("habitat"/"biome"/"checkpoint"/"trail") and id. Returns
     * {@code null} if a type is unknown or a geometry is missing.
     */
    public Double getDistance(String fromType, long fromId,
                              String toType, long toId) throws Exception {

        GeometrySource from = SOURCES.get(fromType);
        GeometrySource to = SOURCES.get(toType);
        if (from == null || to == null) {
            return null;
        }

        try (Connection conn = AnimalHabitatSightingsApplication.getConnection()) {
            return analysisRepository.getDistance(conn,
                    from.table(), from.pk(), fromId,
                    to.table(), to.pk(), toId);
        }
    }

    /**
     * A selected feature's map-ready geometry and representative point, or
     * {@code null} if the type is unknown or the feature does not exist. The
     * returned map carries {@code geometry} and {@code point} as plain maps.
     */
    public Map<String, Object> getFeatureForMap(String type, long id) throws Exception {
        GeometrySource source = SOURCES.get(type);
        if (source == null) {
            return null;
        }

        try (Connection conn = AnimalHabitatSightingsApplication.getConnection()) {
            Map<String, Object> feature = analysisRepository.getFeatureForMap(
                    conn, source.table(), source.pk(), source.nameColumn(), id);

            if (feature.isEmpty()) {
                return null;
            }

            Map<String, Object> out = new HashMap<>();
            out.put("type", type);
            out.put("id", id);
            out.put("name", feature.get("name"));
            out.put("geometry", convertGeometry((JGeometry) feature.get("geometry")));
            out.put("point", convertGeometry((JGeometry) feature.get("point")));
            return out;
        }
    }

    /**
     * A readable label for a feature. Sightings (and any feature without a
     * name of its own) fall back to "&lt;Type&gt; #&lt;id&gt;".
     */
    private String labelFor(String type, long id, String name) {
        if (name != null && !name.isBlank()) {
            return name;
        }
        return switch (type == null ? "" : type) {
            case "sighting" -> "Sighting #" + id;
            case "habitat" -> "Habitat #" + id;
            case "biome" -> "Biome #" + id;
            case "checkpoint" -> "Checkpoint #" + id;
            case "trail" -> "Trail #" + id;
            default -> type + " #" + id;
        };
    }

    /**
     * Converts an Oracle {@link JGeometry} to the plain gtype/srid/elemInfo/
     * ordinates map the map JavaScript consumes (mirrors HabitatService), or
     * {@code null} if the geometry is absent.
     */
    private Map<String, Object> convertGeometry(JGeometry geometry) {
        if (geometry == null) {
            return null;
        }

        double[] ordinates = geometry.getOrdinatesArray();

        if (geometry.isPoint()) {
            double[] point = geometry.getFirstPoint();

            if (point != null) {
                ordinates = point;
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("gtype", geometry.getDimensions() * 1000 + geometry.getType());
        data.put("srid", geometry.getSRID());
        data.put("elemInfo", geometry.getElemInfo());
        data.put("ordinates", ordinates);

        return data;
    }

    public List<Map<String, Object>> getAllSpatialFeatures() throws Exception {
        try (Connection conn = AnimalHabitatSightingsApplication.getConnection()) {

            List<Map<String, Object>> rows =
                    analysisRepository.getAllSpatialFeatures(conn);

            List<Map<String, Object>> result = new ArrayList<>();

            for (Map<String, Object> row : rows) {
                String type = (String) row.get("type");
                long id = ((Number) row.get("id")).longValue();

                Map<String, Object> feature = new HashMap<>();
                feature.put("type", type);
                feature.put("id", id);
                feature.put("name", labelFor(type, id, (String) row.get("name")));
                feature.put("geometry",
                        convertGeometry((JGeometry) row.get("geometry")));

                result.add(feature);
            }

            return result;
        }
    }
}
