package pszerszenowicz.csv;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import pszerszenowicz.position.GeoPosition;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ReferenceCsvImporter {

    private static final String LATITUDE_COLUMN = "Latitude";
    private static final String LONGITUDE_COLUMN = "Longitude";
    private static final CSVFormat FORMAT = CSVFormat.DEFAULT.builder()
            .setDelimiter(';')
            .setHeader()
            .setSkipHeaderRecord(true)
            .setTrim(true)
            .get();

    public List<GeoPosition> read(Path path) throws IOException {
        List<GeoPosition> positions = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            // Niektóre pliki UTF-8 z Windows zaczynają się od znacznika BOM.
            reader.mark(1);
            if (reader.read() != '\uFEFF') {
                reader.reset();
            }

            try (CSVParser parser = FORMAT.parse(reader)) {
                if (!parser.getHeaderNames().containsAll(
                        List.of(LATITUDE_COLUMN, LONGITUDE_COLUMN))) {
                    throw new IOException(
                            "Plik referencyjny musi zawierać kolumny Latitude i Longitude. "
                                    + "Odczytane nagłówki: " + parser.getHeaderNames()
                    );
                }

                for (CSVRecord record : parser) {
                    double latitude = parseCoordinate(record.get(LATITUDE_COLUMN));
                    double longitude = parseCoordinate(record.get(LONGITUDE_COLUMN));
                    positions.add(new GeoPosition(latitude, longitude));
                }
            }
        }

        return positions;
    }

    private double parseCoordinate(String value) {
        return Double.parseDouble(value.replace(',', '.'));
    }
}