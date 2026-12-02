package io.github.sharadnar.trackmanager.store;

import io.github.sharadnar.trackmanager.model.Position;
import io.github.sharadnar.trackmanager.model.Track;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrackStoreTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    private static Track track(String id, Instant when) {
        return new Track(id, new Position(34.7, -86.6, 1000), 90, 100, when);
    }

    @Test
    void newerReportReplacesOlder() {
        TrackStore store = new TrackStore();
        store.update(track("T-1", T0));

        assertTrue(store.update(track("T-1", T0.plusSeconds(1))));
        assertEquals(T0.plusSeconds(1), store.get("T-1").orElseThrow().updated());
    }

    @Test
    void olderReportIsIgnored() {
        TrackStore store = new TrackStore();
        store.update(track("T-1", T0.plusSeconds(5)));

        assertFalse(store.update(track("T-1", T0)));
        assertEquals(T0.plusSeconds(5), store.get("T-1").orElseThrow().updated());
    }

    @Test
    void unknownIdIsEmpty() {
        assertTrue(new TrackStore().get("nope").isEmpty());
    }

    @Test
    void dropStaleRemovesOnlyOldTracks() {
        TrackStore store = new TrackStore();
        store.update(track("old", T0));
        store.update(track("fresh", T0.plusSeconds(9)));

        int dropped = store.dropStale(T0.plusSeconds(10), Duration.ofSeconds(5));

        assertEquals(1, dropped);
        assertEquals(List.of("fresh"), store.snapshot().stream().map(Track::id).toList());
    }

    @Test
    void concurrentWritersKeepTheNewestReport() throws InterruptedException {
        TrackStore store = new TrackStore();
        int threads = 8;
        int reportsPerThread = 1_000;
        CountDownLatch start = new CountDownLatch(1);
        List<Thread> workers = new ArrayList<>();

        for (int w = 0; w < threads; w++) {
            int offset = w;
            Thread t = new Thread(() -> {
                try {
                    start.await(); // release every thread at once to maximize contention
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                for (int i = 0; i < reportsPerThread; i++) {
                    store.update(track("T-1", T0.plusMillis((long) i * threads + offset)));
                }
            });
            workers.add(t);
            t.start();
        }
        start.countDown();
        for (Thread t : workers) {
            t.join();
        }

        long newest = (long) threads * reportsPerThread - 1;
        assertEquals(T0.plusMillis(newest), store.get("T-1").orElseThrow().updated());
    }
}
