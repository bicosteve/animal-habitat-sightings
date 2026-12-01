-- Reset commands
DELETE FROM sighting_images;
DELETE FROM sightings;
DELETE FROM habitats;
DELETE FROM checkpoints;
DELETE FROM wildlife_trails;
DELETE FROM biomes;
DELETE FROM animals;

COMMIT;

-- Initial Data
-- Animals
INSERT INTO animals (animal_name, description)
VALUES ('Elephant', 'Large herbivorous mammal.');

INSERT INTO animals (animal_name, description)
VALUES ('Gazelle', 'Fast-running antelope.');

INSERT INTO animals (animal_name, description)
VALUES ('Lion', 'Large carnivorous mammal.');

INSERT INTO animals (animal_name, description)
VALUES ('Tiger', 'Solitary big cat.');

-- Biomes
INSERT INTO biomes (biome_name, description, geom)
VALUES (
           'Savanna',
           'Open grassland environment.',
           SDO_GEOMETRY(
                   2003, 4326, NULL,
                   SDO_ELEM_INFO_ARRAY(1, 1003, 1),
                   SDO_ORDINATE_ARRAY(
                           16.5780, 49.1830,
                           16.5930, 49.1805,
                           16.6120, 49.1820,
                           16.6320, 49.1805,
                           16.6510, 49.1850,
                           16.6550, 49.1990,
                           16.6460, 49.2100,
                           16.6200, 49.2110,
                           16.5820, 49.2140,
                           16.5780, 49.1830
                   )
           )
       );

INSERT INTO biomes (biome_name, description, geom)
VALUES (
           'Woodland',
           'Mixed woodland environment.',
           SDO_GEOMETRY(
                   2003, 4326, NULL,
                   SDO_ELEM_INFO_ARRAY(1, 1003, 1),
                   SDO_ORDINATE_ARRAY(
                           16.5820, 49.2140,
                           16.6200, 49.2110,
                           16.6460, 49.2100,
                           16.6550, 49.2200,
                           16.6500, 49.2390,
                           16.6330, 49.2450,
                           16.6100, 49.2430,
                           16.5790, 49.2400,
                           16.5760, 49.2290,
                           16.5820, 49.2140
                   )
           )
       );


-- Habitats
INSERT INTO habitats (habitat_name, animal_id, geom)
SELECT
    'Elephant Range',
    animal_id,
    SDO_GEOMETRY(
            2003, 4326, NULL,
            SDO_ELEM_INFO_ARRAY(1, 1003, 1, 19, 2003, 1),
            SDO_ORDINATE_ARRAY(
                -- Exterior ring
                    16.5850, 49.1870,
                    16.5910, 49.1845,
                    16.6040, 49.1850,
                    16.6140, 49.1900,
                    16.6125, 49.2020,
                    16.6060, 49.2100,
                    16.5900, 49.2080,
                    16.5835, 49.1970,
                    16.5850, 49.1870,

                -- Interior ring (hole)
                    16.5950, 49.1930,
                    16.5955, 49.1995,
                    16.6040, 49.1990,
                    16.6040, 49.1930,
                    16.5950, 49.1930
            )
    )
FROM animals
WHERE animal_name = 'Elephant';

INSERT INTO habitats (habitat_name, animal_id, geom)
SELECT
    'Gazelle Grassland',
    animal_id,
    SDO_GEOMETRY(
            2003, 4326, NULL,
            SDO_ELEM_INFO_ARRAY(1, 1003, 1),
            SDO_ORDINATE_ARRAY(
                    16.6190, 49.1870,
                    16.6300, 49.1835,
                    16.6430, 49.1850,
                    16.6490, 49.1930,
                    16.6460, 49.2030,
                    16.6340, 49.2080,
                    16.6190, 49.2020,
                    16.6190, 49.1870
            )
    )
FROM animals
WHERE animal_name = 'Gazelle';

INSERT INTO habitats (habitat_name, animal_id, geom)
SELECT
    'Lion Territory',
    animal_id,
    SDO_GEOMETRY(
            2003, 4326, NULL,
            SDO_ELEM_INFO_ARRAY(1, 1003, 1),
            SDO_ORDINATE_ARRAY(
                    16.5850, 49.2220,
                    16.5970, 49.2180,
                    16.6100, 49.2200,
                    16.6140, 49.2300,
                    16.6070, 49.2400,
                    16.5900, 49.2400,
                    16.5830, 49.2320,
                    16.5850, 49.2220
            )
    )
FROM animals
WHERE animal_name = 'Lion';

INSERT INTO habitats (habitat_name, animal_id, geom)
SELECT
    'Tiger Forest',
    animal_id,
    SDO_GEOMETRY(
            2003, 4326, NULL,
            SDO_ELEM_INFO_ARRAY(1, 1003, 1),
            SDO_ORDINATE_ARRAY(
                    16.6190, 49.2210,
                    16.6330, 49.2180,
                    16.6470, 49.2210,
                    16.6500, 49.2310,
                    16.6410, 49.2420,
                    16.6250, 49.2400,
                    16.6160, 49.2320,
                    16.6190, 49.2210
            )
    )
FROM animals
WHERE animal_name = 'Tiger';


-- Sightings
INSERT INTO sightings (animal_id, sighted_at, notes, geom)
SELECT
    animal_id,
    TIMESTAMP '2026-11-20 09:15:00',
    'Initial sighting: Elephant.',
    SDO_GEOMETRY(
            2001, 4326,
            SDO_POINT_TYPE(16.6070, 49.1980, NULL),
            NULL, NULL
    )
FROM animals
WHERE animal_name = 'Elephant';

INSERT INTO sightings (animal_id, sighted_at, notes, geom)
SELECT
    animal_id,
    TIMESTAMP '2026-11-21 11:30:00',
    'Initial sighting: Gazelle.',
    SDO_GEOMETRY(
            2001, 4326,
            SDO_POINT_TYPE(16.6320, 49.1960, NULL),
            NULL, NULL
    )
FROM animals
WHERE animal_name = 'Gazelle';

INSERT INTO sightings (animal_id, sighted_at, notes, geom)
SELECT
    animal_id,
    TIMESTAMP '2026-11-22 14:45:00',
    'Initial sighting: Lion.',
    SDO_GEOMETRY(
            2001, 4326,
            SDO_POINT_TYPE(16.5980, 49.2280, NULL),
            NULL, NULL
    )
FROM animals
WHERE animal_name = 'Lion';

INSERT INTO sightings (animal_id, sighted_at, notes, geom)
SELECT
    animal_id,
    TIMESTAMP '2026-11-23 08:20:00',
    'Initial sighting: Tiger.',
    SDO_GEOMETRY(
            2001, 4326,
            SDO_POINT_TYPE(16.6320, 49.2300, NULL),
            NULL, NULL
    )
FROM animals
WHERE animal_name = 'Tiger';

-- Checkpoints
INSERT INTO checkpoints (checkpoint_name, checkpoint_type, description, geom) VALUES (
           'Elephant Observation Point',
           'Observation',
           'Observation point overlooking the elephant range.',
           SDO_GEOMETRY(
                   2001, 4326,
                   SDO_POINT_TYPE(16.6080, 49.1880, NULL),
                   NULL, NULL
           )
       );

INSERT INTO checkpoints (checkpoint_name, checkpoint_type, description, geom)
VALUES (
           'Watering Station',
           'Water',
           'Water source between the savanna habitats.',
           SDO_GEOMETRY(
                   2001, 4326,
                   SDO_POINT_TYPE(16.6380, 49.2030, NULL),
                   NULL, NULL
           )
       );

INSERT INTO checkpoints (checkpoint_name, checkpoint_type, description, geom)
VALUES (
           'Woodland Lookout',
           'Observation',
           'Observation point near the woodland habitats.',
           SDO_GEOMETRY(
                   2001, 4326,
                   SDO_POINT_TYPE(16.6140, 49.2250, NULL),
                   NULL, NULL
           )
       );


-- Wildlife trails
INSERT INTO wildlife_trails (trail_name, description, geom)
VALUES (
           'Southern Savanna Trail',
           'Winding trail passing through the southern savanna area.',
           SDO_GEOMETRY(
                   2002, 4326, NULL,
                   SDO_ELEM_INFO_ARRAY(1, 2, 1),
                   SDO_ORDINATE_ARRAY(
                           16.5790, 49.1870,
                           16.5920, 49.1880,
                           16.6060, 49.1905,
                           16.6220, 49.1945,
                           16.6390, 49.2010,
                           16.6500, 49.2050
                   )
           )
       );

INSERT INTO wildlife_trails (trail_name, description, geom)
VALUES (
           'Northern Woodland Trail',
           'Winding trail connecting northern woodland areas.',
           SDO_GEOMETRY(
                   2002, 4326, NULL,
                   SDO_ELEM_INFO_ARRAY(1, 2, 1),
                   SDO_ORDINATE_ARRAY(
                           16.5800, 49.2220,
                           16.5960, 49.2240,
                           16.6120, 49.2270,
                           16.6300, 49.2300,
                           16.6400, 49.2360,
                           16.6510, 49.2370
                   )
           )
       );

COMMIT;