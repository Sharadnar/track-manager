package io.github.sharadnar.trackmanager.store;

import io.github.sharadnar.trackmanager.model.Track;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Thread-safe picture of all current tracks, keyed by track id.
 *
 * <p>{@link ConcurrentHashMap} plays the role of C#'s {@code ConcurrentDictionary}.
 * Every write goes through an atomic map operation, so no explicit locks are needed.
 */
public final class TrackStore {

    private final ConcurrentMap<String, Track> tracks = new ConcurrentHashMap<>();

    /**
     * Applies a report. Reports can arrive out of order, so an older report
     * never overwrites a newer one.
     *
     * @return true if the store changed
     */
    public boolean update(Track report) {
        Track result = tracks.merge(report.id(), report,
                (current, incoming) -> incoming.updated().isAfter(current.updated()) ? incoming : current);
        return result == report;
    }

    /** Optional is Java's way to say "may be missing" instead of returning null. */
    public Optional<Track> get(String id) {
        return Optional.ofNullable(tracks.get(id));
    }

    /** A snapshot of all tracks, sorted by id. Streams are Java's LINQ. */
    public List<Track> snapshot() {
        return tracks.values().stream()
                .sorted(Comparator.comparing(Track::id))
                .toList();
    }

    public int size() {
        return tracks.size();
    }

    /**
     * Removes tracks with no report newer than {@code maxAge}.
     * Taking {@code now} as a parameter, instead of reading the clock, keeps this easy to test.
     *
     * @return the number of tracks removed
     */
    public int dropStale(Instant now, Duration maxAge) {
        Instant cutoff = now.minus(maxAge);
        int before = tracks.size();
        tracks.values().removeIf(track -> track.updated().isBefore(cutoff));
        return before - tracks.size();
    }
}
