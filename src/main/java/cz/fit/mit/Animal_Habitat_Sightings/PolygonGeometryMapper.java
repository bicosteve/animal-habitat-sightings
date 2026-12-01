package cz.fit.mit.Animal_Habitat_Sightings;

import oracle.spatial.geometry.JGeometry;

public class PolygonGeometryMapper {
    private PolygonGeometryMapper() {
    }

    // Converts an Oracle SDO polygon into nested Leaflet coordinates:
    public static String toLeafletJson(JGeometry geometry) {
        if (geometry == null
                || geometry.getDimensions() != 2
                || geometry.getType() != 3) {
            return null;
        }

        int[] elemInfo = geometry.getElemInfo();
        double[] ordinates = geometry.getOrdinatesArray();

        if (elemInfo == null || ordinates == null
                || elemInfo.length < 3 || elemInfo.length % 3 != 0) {
            return null;
        }

        StringBuilder json = new StringBuilder("[");

        for (int i = 0; i < elemInfo.length; i += 3) {

            int start = elemInfo[i] - 1;

            int end = i + 3 < elemInfo.length
                    ? elemInfo[i + 3] - 1
                    : ordinates.length;

            int elementType = elemInfo[i + 1];
            int interpretation = elemInfo[i + 2];

            if ((elementType != 1003 && elementType != 2003)
                    || interpretation != 1
                    || start < 0
                    || end > ordinates.length
                    || end - start < 6
                    || (end - start) % 2 != 0) {
                return null;
            }

            if (i > 0) {
                json.append(",");
            }

            json.append("[");

            for (int j = start; j < end; j += 2) {

                if (j > start) {
                    json.append(",");
                }

                // Oracle stores longitude, latitude.
                // Leaflet expects latitude, longitude.
                json.append("[")
                        .append(ordinates[j + 1])
                        .append(",")
                        .append(ordinates[j])
                        .append("]");
            }

            json.append("]");
        }

        return json.append("]").toString();
    }
}
