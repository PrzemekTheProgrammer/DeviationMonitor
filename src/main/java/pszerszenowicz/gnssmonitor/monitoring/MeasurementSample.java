package pszerszenowicz.gnssmonitor.monitoring;

import pszerszenowicz.position.GeoPosition;

public record MeasurementSample(
        long sampleNumber,
        long gpsTimeOfWeekMillis,
        GeoPosition position,
        Double distanceMeters,
        Integer positionDeviationIndicator,
        Integer jamInd
) {
    public boolean hasPosition() {
        return position != null;
    }
}