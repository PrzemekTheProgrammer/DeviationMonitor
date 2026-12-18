package pszerszenowicz.calibration;

import org.junit.jupiter.api.Test;
import pszerszenowicz.position.GeoPosition;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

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

        CalibrationResult result = calibrator.calibrate(positions.stream().map((gp) ->{
            return new ReferenceSample(gp,0);
        }).toList());

        assertEquals(52.0002, result.referencePoint().latitude(), 1e-10);
        assertEquals(19.0004, result.referencePoint().longitude(), 1e-10);
    }

    @Test
    void shouldReturnZeroThresholdForOneSample() {
        GeoPosition position = new GeoPosition(52.0, 19.0);

        CalibrationResult result = calibrator.calibrate(Stream.of(position).map((gp) ->{
            return new ReferenceSample(gp,0);
        }).toList());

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

        CalibrationResult result = calibrator.calibrate(positions.stream().map((gp) ->{
            return new ReferenceSample(gp,0);
        }).toList());

        assertEquals(0.00004, result.referencePoint().latitude(), 1e-10);
        assertEquals(329.1369, result.thresholdMeters(), 0.001);
    }

    @Test
    void shouldRejectCalibrationWithoutSamples() {
        assertThrows(
                IllegalArgumentException.class,
                () -> calibrator.calibrate(List.of())
        );
    }

    @Test
    void shouldMatchSumOfJamIndForThreeSamples() {
        double[] distances = {2.4, 4.8, 3.1};
        long targetSum = 1 + 2 + 1;

        double threshold = PositionCalibrator.thresholdForDistances(distances, targetSum);

        assertEquals(1.6, threshold, 1e-10);
    }

    @Test
    void shouldUseZeroThresholdWhenTargetIsTooHigh() {
        double[] distances = {1.2, 2.2, 3.2};

        double threshold = PositionCalibrator.thresholdForDistances(distances, 24);

        assertEquals(0.0, threshold);
    }

    @Test
    void shouldChooseClosestAchievableSumWhenBoundariesAreEqual() {
        // Trzy identyczne odległości dają łączną sumę 0, 3, 6 itd.
        // Dla celu 2 najbliższa osiągalna suma wynosi 3.
        double[] distances = {2.5, 2.5, 2.5};

        double threshold = PositionCalibrator.thresholdForDistances(distances, 2);

        assertEquals(1.0, threshold, 1e-10);
    }

    @Test
    void shouldProduceZeroIndicatorsWhenAllJamIndValuesAreZero() {
        double[] distances = {2.4, 4.8, 3.1};

        double threshold = PositionCalibrator.thresholdForDistances(distances, 0);

        assertEquals(4.8, threshold, 1e-10);
    }
}