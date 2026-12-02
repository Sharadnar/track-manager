package io.github.sharadnar.trackmanager.model;

/**
 * A point in space: latitude and longitude in degrees, altitude in meters.
 *
 * <p>A {@code record} is an immutable data class. Java writes the constructor,
 * the accessors ({@code latDeg()}, not {@code getLatDeg()}), equals, hashCode
 * and toString for you. It is close to a C# {@code record}.
 */
public record Position(double latDeg, double lonDeg, double altM) {

    /** Compact constructor: runs validation before the fields are assigned. */
    public Position {
        if (latDeg < -90 || latDeg > 90) {
            throw new IllegalArgumentException("latitude out of range: " + latDeg);
        }
        if (lonDeg < -180 || lonDeg > 180) {
            throw new IllegalArgumentException("longitude out of range: " + lonDeg);
        }
    }
}
