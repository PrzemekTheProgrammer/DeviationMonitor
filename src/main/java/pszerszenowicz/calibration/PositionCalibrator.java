package pszerszenowicz.calibration;

import pszerszenowicz.position.GeoPosition;

import java.util.Arrays;
import java.util.List;

public class PositionCalibrator {

    private static final double REFERENCE_PERCENTILE = 0.99;

    public CalibrationResult calibrate(List<GeoPosition> positions) {
        if (positions.isEmpty()) {
            throw new IllegalArgumentException(
                    "Do kalibracji potrzebna jest co najmniej jedna pozycja."
            );
        }

        GeoPosition referencePoint = calculateReferencePoint(positions);
        double thresholdMeters = calculateThreshold(positions, referencePoint);

        return new CalibrationResult(referencePoint, thresholdMeters);
    }

    private GeoPosition calculateReferencePoint(List<GeoPosition> positions) {
        double latitudeSum = 0.0;
        double longitudeSum = 0.0;

        for (GeoPosition position : positions) {
            latitudeSum += position.latitude();
            longitudeSum += position.longitude();
        }

        return new GeoPosition(
                latitudeSum / positions.size(),
                longitudeSum / positions.size()
        );
    }

    private double calculateThreshold(List<GeoPosition> positions,
                                      GeoPosition referencePoint) {
        double[] distances = new double[positions.size()];
        int index = 0;

        for (GeoPosition position : positions) {
            distances[index++] = position.distanceMetersTo(referencePoint);
        }

        Arrays.sort(distances);

        int rank = (int) Math.ceil(REFERENCE_PERCENTILE * distances.length);
        return distances[rank - 1];
    }
}