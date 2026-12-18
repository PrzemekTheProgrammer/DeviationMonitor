package pszerszenowicz.csv;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pszerszenowicz.calibration.ReferenceSample;
import pszerszenowicz.position.GeoPosition;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReferenceCsvImporterTest {

    @TempDir
    Path tempDirectory;

    private final ReferenceCsvImporter importer = new ReferenceCsvImporter();

    @Test
    void shouldReadCoordinatesByColumnNameAndPreserveSampleOrder()
            throws IOException {
        Path csv = tempDirectory.resolve("reference.csv");

        Files.writeString(csv, """
                Time;Longitude;Latitude;jamInd
                12:00:00;19.5000;52.1000;5
                12:00:01;19.5002;52.1001;6
                """, StandardCharsets.UTF_8);

        List<GeoPosition> positions = importer.read(csv).stream()
                .map(ReferenceSample::position).toList();

        assertEquals(List.of(
                new GeoPosition(52.1000, 19.5000),
                new GeoPosition(52.1001, 19.5002)
        ), positions);
    }

    @Test
    void shouldReadUtf8FileWithBomAndDecimalCommas() throws IOException {
        Path csv = tempDirectory.resolve("reference-windows.csv");

        Files.writeString(csv,
                "\uFEFFLatitude;Longitude;jamInd\r\n52,1000;19,5000;0\r\n",
                StandardCharsets.UTF_8);

        List<GeoPosition> positions = importer.read(csv).stream()
                .map(ReferenceSample::position).toList();

        assertEquals(List.of(new GeoPosition(52.1, 19.5)), positions);
    }
}