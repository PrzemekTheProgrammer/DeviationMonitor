package pszerszenowicz.calibration;

import org.junit.jupiter.api.Test;
import pszerszenowicz.position.GeoPosition;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PositionCalibratorTest {

    private final PositionCalibrator calibrator = new PositionCalibrator();

    @Test
    void shouldCalculateMeanLatitudeAndLongitude() {
        List<GeoPosition> positions = List.of(
                new GeoPosition(52.0000, 19.0000),
                new GeoPosition(52.0001, 19.0002),
                new GeoPosition(52.0005, 19.0010)
        );

        CalibrationResult result = calibrator.calibrate(positions);

        assertEquals(52.0002, result.referencePoint().latitude(), 1e-10);
        assertEquals(19.0004, result.referencePoint().longitude(), 1e-10);
    }

    @Test
    void shouldReturnZeroThresholdForOneSample() {
        GeoPosition position = new GeoPosition(52.0, 19.0);

        CalibrationResult result = calibrator.calibrate(List.of(position));

        assertEquals(position, result.referencePoint());
        assertEquals(0.0, result.thresholdMeters(), 0.000001);
    }

    @Test
    void shouldSelectThe99thSmallestDistanceOutOf100() {
        List<GeoPosition> positions = new ArrayList<>();
        positions.add(new GeoPosition(0.003, 19.0));
        positions.add(new GeoPosition(0.001, 19.0));

        for (int i = 0; i < 98; i++) {
            positions.add(new GeoPosition(0.0, 19.0));
        }

        CalibrationResult result = calibrator.calibrate(positions);

        assertEquals(0.00004, result.referencePoint().latitude(), 1e-10);
        assertEquals(106.7471, result.thresholdMeters(), 0.001);
    }

    @Test
    void shouldRejectCalibrationWithoutSamples() {
        assertThrows(
                IllegalArgumentException.class,
                () -> calibrator.calibrate(List.of())
        );
    }
}