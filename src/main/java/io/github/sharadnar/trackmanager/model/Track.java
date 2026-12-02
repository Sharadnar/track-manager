package io.github.sharadnar.trackmanager.model;

import java.time.Instant;
import java.util.Objects;

/**
 * One report about a tracked object: where it is, which way it is heading,
 * how fast, and when the report was made.
 *
 * @param id         unique track id, for example "T-001"
 * @param position   current position
 * @param headingDeg direction of travel, degrees clockwise from true north
 * @param speedMps   ground speed in meters per second
 * @param updated    time of this report
 */
public record Track(String id, Position position, double headingDeg, double speedMps, Instant updated) {

    public Track {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(updated, "updated");
        if (id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
        if (speedMps < 0) {
            throw new IllegalArgumentException("speed must not be negative: " + speedMps);
        }
        // Normalize heading into [0, 360).
        headingDeg = ((headingDeg % 360) + 360) % 360;
    }

    /** Returns a copy with a new position and timestamp. Records are immutable, so we copy. */
    public Track movedTo(Position newPosition, Instant when) {
        return new Track(id, newPosition, headingDeg, speedMps, when);
    }
}
