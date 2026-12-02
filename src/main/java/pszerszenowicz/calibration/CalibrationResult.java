package pszerszenowicz.calibration;

import pszerszenowicz.position.GeoPosition;

public record CalibrationResult(
        GeoPosition referencePoint,
        double thresholdMeters
) {
}