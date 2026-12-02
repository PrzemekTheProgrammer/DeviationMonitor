package pszerszenowicz.position;

public record GeoPosition(double latitude, double longitude) {

    private static final double EARTH_RADIUS_METERS = 6_371_000.0;

    public double distanceMetersTo(GeoPosition other) {
        double latitudeRad = Math.toRadians(latitude);
        double otherLatitudeRad = Math.toRadians(other.latitude());

        double deltaLatitudeRad = Math.toRadians(other.latitude() - latitude);
        double deltaLongitudeRad = Math.toRadians(other.longitude() - longitude);

        double sinHalfLatitude = Math.sin(deltaLatitudeRad / 2.0);
        double sinHalfLongitude = Math.sin(deltaLongitudeRad / 2.0);

        double a = sinHalfLatitude * sinHalfLatitude
                + Math.cos(latitudeRad) * Math.cos(otherLatitudeRad)
                * sinHalfLongitude * sinHalfLongitude;

        double centralAngle = 2.0 * Math.asin(Math.min(1.0, Math.sqrt(a)));
        return EARTH_RADIUS_METERS * centralAngle;
    }
}