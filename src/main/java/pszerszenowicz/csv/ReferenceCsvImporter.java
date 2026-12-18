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
                    double latitude = parseCoordinate(record.get(LATITUDE_COLUMN));
                    double longitude = parseCoordinate(record.get(LONGITUDE_COLUMN));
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

    private static Integer parseJamInd(CSVRecord record) throws IOException {
        String value = record.get(JAM_IND_COLUMN);

        if (value.isBlank()) {
            return null;
        }

        try {
            int jamInd = Integer.parseInt(value);
            if (jamInd >= 0 && jamInd <= 255) {
                return jamInd;
            }
        } catch (NumberFormatException ignored) {
            // Poniższy komunikat zawiera wartość i numer rekordu.
        }

        throw new IOException(
                "Rekord " + record.getRecordNumber()
                        + ": oczekiwano jamInd od 0 do 255, odczytano: " + value
        );
    }
}
