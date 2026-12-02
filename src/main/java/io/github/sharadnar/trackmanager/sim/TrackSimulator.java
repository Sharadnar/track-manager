package io.github.sharadnar.trackmanager.sim;

import io.github.sharadnar.trackmanager.bus.MessageBus;
import io.github.sharadnar.trackmanager.model.Position;
import io.github.sharadnar.trackmanager.model.Track;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Stands in for a sensor. Each {@link #step} moves every track along its
 * heading at its speed (dead reckoning) and publishes the new reports.
 *
 * <p>Only one thread should call {@code step}; the scheduler in {@code App} guarantees that.
 */
public final class TrackSimulator {

    /** Meters per degree of latitude. Close enough for a simulator. */
    static final double METERS_PER_DEG_LAT = 111_320.0;

    private final MessageBus<Track> bus;
    private final List<Track> tracks;

    public TrackSimulator(List<Track> seeds, MessageBus<Track> bus) {
        this.tracks = new ArrayList<>(seeds);
        this.bus = bus;
    }

    /** Publishes the starting reports. */
    public void start() {
        tracks.forEach(bus::publish); // method reference, like passing a method group in C#
    }

    /** Advances every track by {@code dt} and publishes the results stamped with {@code now}. */
    public void step(Duration dt, Instant now) {
        double seconds = dt.toMillis() / 1000.0;
        for (int i = 0; i < tracks.size(); i++) {
            Track moved = advance(tracks.get(i), seconds, now);
            tracks.set(i, moved);
            bus.publish(moved);
        }
    }

    static Track advance(Track t, double seconds, Instant now) {
        double distance = t.speedMps() * seconds;
        double heading = Math.toRadians(t.headingDeg());
        Position p = t.position();

        double dLat = distance * Math.cos(heading) / METERS_PER_DEG_LAT;
        double dLon = distance * Math.sin(heading)
                / (METERS_PER_DEG_LAT * Math.cos(Math.toRadians(p.latDeg())));

        // TODO(exercise): this breaks near the poles and at the date line. See README, milestone 5.
        return t.movedTo(new Position(p.latDeg() + dLat, p.lonDeg() + dLon, p.altM()), now);
    }
}
