package pszerszenowicz.position;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GeoPositionTest {

    @Test
    void shouldReturnZeroForTheSameCoordinates() {
        GeoPosition first = new GeoPosition(52.0, 19.0);
        GeoPosition second = new GeoPosition(52.0, 19.0);

        assertEquals(0.0, first.distanceMetersTo(second), 0.000001);
    }

    @Test
    void shouldCalculateNorthwardDistanceInMeters() {
        GeoPosition first = new GeoPosition(52.0, 19.0);
        GeoPosition second = new GeoPosition(52.0001, 19.0);

        assertEquals(11.1195, first.distanceMetersTo(second), 0.001);
    }

    @Test
    void shouldAccountForLatitudeWhenCalculatingEastwardDistance() {
        GeoPosition first = new GeoPosition(60.0, 19.0);
        GeoPosition second = new GeoPosition(60.0, 19.0001);

        assertEquals(5.5597, first.distanceMetersTo(second), 0.001);
    }
}