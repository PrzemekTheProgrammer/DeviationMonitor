package pszerszenowicz.calibration;


import pszerszenowicz.position.GeoPosition;

public record ReferenceSample(GeoPosition position, Integer jamInd) {
}