package io.github.sharadnar.trackmanager.config;

import io.github.sharadnar.trackmanager.model.Track;

import java.time.Duration;
import java.util.List;

/**
 * Settings loaded from the XML config file.
 *
 * @param updateInterval how often the simulator moves the tracks
 * @param staleAfter     how long a track may go without a report before it is dropped
 * @param seedTracks     the tracks the simulator starts with
 */
public record AppConfig(Duration updateInterval, Duration staleAfter, List<Track> seedTracks) {

    public AppConfig {
        if (updateInterval.isNegative() || updateInterval.isZero()) {
            throw new IllegalArgumentException("updateInterval must be positive");
        }
        seedTracks = List.copyOf(seedTracks); // defensive, immutable copy
    }
}
