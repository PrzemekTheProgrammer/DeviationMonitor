package pszerszenowicz.csv;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import pszerszenowicz.calibration.ReferenceSample;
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
    private static final String JAM_IND_COLUMN = "jamInd";

    private static final CSVFormat FORMAT = CSVFormat.DEFAULT.builder()
            .setDelimiter(';')
            .setHeader()
            .setSkipHeaderRecord(true)
            .setTrim(true)
            .get();

    public List<ReferenceSample> read(Path path) throws IOException {
        List<ReferenceSample> samples = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            reader.mark(1);
            if (reader.read() != '\uFEFF') {
                reader.reset();
            }

            try (CSVParser parser = FORMAT.parse(reader)) {
                List<String> requiredColumns =
                        List.of(LATITUDE_COLUMN, LONGITUDE_COLUMN, JAM_IND_COLUMN);

                if (!parser.getHeaderNames().containsAll(requiredColumns)) {
                    throw new IOException(
                            "Wymagane kolumny: " + requiredColumns
                                    + ". Odczytane kolumny: " + parser.getHeaderNames()
                    );
                }
                for (CSVRecord record : parser) {
                    String latitudeText = record.get(LATITUDE_COLUMN);
                    String longitudeText = record.get(LONGITUDE_COLUMN);

                    if (latitudeText.isBlank() && longitudeText.isBlank()) {
                        continue; // Brak pozycji, więc nie da się obliczyć odległości.
                    }

                    double latitude = parseCoordinate(record, LATITUDE_COLUMN);
                    double longitude = parseCoordinate(record, LONGITUDE_COLUMN);
                    Integer jamInd = parseJamInd(record);

                    samples.add(new ReferenceSample(
                            new GeoPosition(latitude, longitude), jamInd
                    ));
                }
            }
        }

        return samples;
    }

    private static double parseCoordinate(String value) {
        return Double.parseDouble(value.replace(',', '.'));
    }

    private static double parseCoordinate(CSVRecord record, String column)
            throws IOException {
        String value = record.get(column);

        try {
            return parseCoordinate(value);
        } catch (NumberFormatException ex) {
            throw new IOException(
                    "Rekord " + record.getRecordNumber()
                            + ", kolumna " + column
                            + ": oczekiwano współrzędnej, odczytano '" + value + "'",
                    ex
            );
        }
    }

    private static Integer parseJamInd(CSVRecord record) throws IOException {
        String value = record.get(JAM_IND_COLUMN).strip();

        if (value.isEmpty()) {
            return null;
        }

        String number = value.endsWith("%")
                ? value.substring(0, value.length() - 1).strip()
                : value;

        double percent;
        try {
            percent = Double.parseDouble(number.replace(',', '.'));
        } catch (NumberFormatException ex) {
            throw new IOException(
                    "Rekord " + record.getRecordNumber()
                            + ": niepoprawny procent jamInd: '" + value + "'", ex
            );
        }

        if (!Double.isFinite(percent) || percent < 0 || percent > 100) {
            throw new IOException(
                    "Rekord " + record.getRecordNumber()
                            + ": jamInd poza zakresem 0–100%: '" + value + "'"
            );
        }

        return (int) Math.round(percent * 255.0 / 100.0);
    }
}
