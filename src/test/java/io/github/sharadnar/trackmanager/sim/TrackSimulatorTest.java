package io.github.sharadnar.trackmanager.sim;

import io.github.sharadnar.trackmanager.model.Position;
import io.github.sharadnar.trackmanager.model.Track;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TrackSimulatorTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void northboundTrackMovesNorthOnly() {
        Track t = new Track("N", new Position(0, 0, 0), 0, TrackSimulator.METERS_PER_DEG_LAT, T0);

        Track moved = TrackSimulator.advance(t, 1.0, T0.plusSeconds(1));

        assertEquals(1.0, moved.position().latDeg(), 1e-9);
        assertEquals(0.0, moved.position().lonDeg(), 1e-9);
        assertEquals(T0.plusSeconds(1), moved.updated());
    }

    @Test
    void eastboundTrackAtEquatorMovesEastOnly() {
        Track t = new Track("E", new Position(0, 0, 0), 90, TrackSimulator.METERS_PER_DEG_LAT, T0);

        Track moved = TrackSimulator.advance(t, 0.5, T0);

        assertEquals(0.0, moved.position().latDeg(), 1e-9);
        assertEquals(0.5, moved.position().lonDeg(), 1e-9);
    }

    @Test
    void stoppedTrackStaysPut() {
        Track t = new Track("S", new Position(34.7, -86.6, 500), 123, 0, T0);

        Track moved = TrackSimulator.advance(t, 10, T0);

        assertEquals(t.position(), moved.position());
    }
}
