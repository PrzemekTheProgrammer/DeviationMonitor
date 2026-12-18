package pszerszenowicz.calibration;

import pszerszenowicz.position.GeoPosition;

import java.util.Arrays;
import java.util.List;

public class PositionCalibrator {

    private static final int MAX_INDICATOR = 255;

    public CalibrationResult calibrate(List<ReferenceSample> samples) {
        if (samples.isEmpty()) {
            throw new IllegalArgumentException("Brak próbek referencyjnych.");
        }

        GeoPosition referencePoint = calculateReferencePoint(samples);
        double thresholdMeters = calculateThreshold(samples, referencePoint);

        return new CalibrationResult(referencePoint, thresholdMeters);
    }

    private GeoPosition calculateReferencePoint(List<ReferenceSample> samples) {
        double latitudeSum = 0.0;
        double longitudeSum = 0.0;

        for (ReferenceSample sample : samples) {
            latitudeSum += sample.position().latitude();
            longitudeSum += sample.position().longitude();
        }

        return new GeoPosition(
                latitudeSum / samples.size(),
                longitudeSum / samples.size()
        );
    }

    private double calculateThreshold(List<ReferenceSample> samples,
                                      GeoPosition referencePoint) {
        double[] distances = new double[samples.size()];
        int pairedCount = 0;
        long targetSum = 0;

        for (ReferenceSample sample : samples) {
            if (sample.jamInd() != null) {
                distances[pairedCount++] =
                        sample.position().distanceMetersTo(referencePoint);
                targetSum += sample.jamInd();
            }
        }

        if (pairedCount == 0) {
            throw new IllegalArgumentException(
                    "Brak próbek zawierających jednocześnie pozycję i jamInd."
            );
        }

        return thresholdForDistances(Arrays.copyOf(distances, pairedCount), targetSum);
    }

    // Widoczność pakietowa pozwala przetestować algorytm na odległościach w metrach.
    static double thresholdForDistances(double[] distances, long targetSum) {
        long maximumSum = 0;
        double maximumDistance = 0.0;

        for (double distance : distances) {
            maximumSum += pointsAtZeroThreshold(distance);
            maximumDistance = Math.max(maximumDistance, distance);
        }

        if (targetSum == 0) {
            return maximumDistance;
        }

        if (targetSum >= maximumSum) {
            return 0.0;
        }

        double[] boundaries = new double[Math.toIntExact(maximumSum)];
        int index = 0;

        for (double distance : distances) {
            int points = pointsAtZeroThreshold(distance);

            for (int k = 1; k <= points; k++) {
                boundaries[index++] = distance - k;
            }
        }

        Arrays.sort(boundaries);

        int split = boundaries.length - Math.toIntExact(targetSum);
        double lower = boundaries[split - 1];
        double upper = boundaries[split];

        if (lower < upper) {
            return midpoint(lower, upper);
        }

        // Jednakowe wartości po obu stronach podziału:
        // wszystkie punkty z tej grupy włączają się jednocześnie.
        double tiedValue = upper;
        int first = split - 1;
        int last = split;

        while (first > 0 && boundaries[first - 1] == tiedValue) {
            first--;
        }
        while (last + 1 < boundaries.length && boundaries[last + 1] == tiedValue) {
            last++;
        }

        long sumWithGroup = boundaries.length - first;
        long sumWithoutGroup = boundaries.length - last - 1L;

        if (sumWithGroup - targetSum < targetSum - sumWithoutGroup) {
            return first == 0 ? 0.0 : midpoint(boundaries[first - 1], tiedValue);
        }

        // Przy takim samym błędzie wybieramy wyższy próg, czyli niższą sumę PDI.
        return last == boundaries.length - 1
                ? maximumDistance
                : midpoint(tiedValue, boundaries[last + 1]);
    }

    private static int pointsAtZeroThreshold(double distance) {
        return (int) Math.min(distance, MAX_INDICATOR);
    }

    private static double midpoint(double lower, double upper) {
        return lower + (upper - lower) / 2.0;
    }
}