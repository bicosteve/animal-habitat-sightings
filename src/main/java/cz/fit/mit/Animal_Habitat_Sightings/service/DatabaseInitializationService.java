package cz.fit.mit.Animal_Habitat_Sightings.service;

import cz.fit.mit.Animal_Habitat_Sightings.AnimalHabitatSightingsApplication;
import cz.fit.mit.Animal_Habitat_Sightings.repository.SightingImageRepository;
import cz.fit.mit.Animal_Habitat_Sightings.repository.SightingRepository;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;

@Service
public class DatabaseInitializationService {
    private final SightingRepository sightingRepository;
    private final SightingImageRepository sightingImageRepository;

    public DatabaseInitializationService(
            SightingRepository sightingRepository,
            SightingImageRepository sightingImageRepository) {
        this.sightingRepository = sightingRepository;
        this.sightingImageRepository = sightingImageRepository;
    }

    public void initializeSampleImages() throws Exception {

        String[][] images = {
                {"Elephant", "Elephant.jpg"},
                {"Gazelle", "Gazelle.jpg"},
                {"Lion", "Lion.jpg"},
                {"Tiger", "Tiger.jpg"}
        };

        try (Connection connection =
                     AnimalHabitatSightingsApplication.getConnection()) {

            Map<String, Long> sightingIds =
                    sightingRepository.getInitialSightingIds(connection);

            for (String[] image : images) {

                String animalName = image[0];
                String fileName = image[1];

                Long sightingId = sightingIds.get(animalName);

                if (sightingId == null) {
                    throw new SQLException(
                            "Initial sighting not found for " + animalName);
                }

                try (InputStream input =
                             getClass().getResourceAsStream(
                                     "/initial-images/" + fileName)) {

                    if (input == null) {
                        throw new IOException(
                                "Initial image not found: " + fileName);
                    }

                    byte[] imageData = input.readAllBytes();

                    sightingImageRepository.insertImage(
                            connection, sightingId, imageData);
                }
            }
        }
    }

    public void resetDatabase() throws Exception {
        Path scriptPath = Path.of("schemas", "reset-data.sql");

        if (!Files.exists(scriptPath)) {
            throw new IOException("Reset SQL script not found: " + scriptPath);
        }

        String sql = Files.readString(scriptPath);

        try (Connection connection = AnimalHabitatSightingsApplication.getConnection();
             Statement statement = connection.createStatement()) {

            String[] commands = sql.split(";");

            for (String command : commands) {
                String trimmed = command.trim();

                if (!trimmed.isEmpty()) {
                    statement.execute(trimmed);
                }
            }
        }
        initializeSampleImages();
    }
}
