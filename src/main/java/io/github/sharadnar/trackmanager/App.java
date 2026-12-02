package io.github.sharadnar.trackmanager;

import io.github.sharadnar.trackmanager.bus.InMemoryMessageBus;
import io.github.sharadnar.trackmanager.bus.MessageBus;
import io.github.sharadnar.trackmanager.config.AppConfig;
import io.github.sharadnar.trackmanager.config.ConfigException;
import io.github.sharadnar.trackmanager.config.ConfigLoader;
import io.github.sharadnar.trackmanager.model.Track;
import io.github.sharadnar.trackmanager.sim.TrackSimulator;
import io.github.sharadnar.trackmanager.store.TrackStore;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Wires the pieces together and runs for a fixed time.
 *
 * <pre>
 * Usage: track-manager [--config path/to/config.xml] [--seconds N]
 * </pre>
 *
 * Without {@code --config} it uses the {@code config.xml} bundled in the jar.
 */
public final class App {

    private App() {
    }

    public static void main(String[] args) throws Exception {
        Path configPath = null;
        long runSeconds = 10;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) { // switch on strings works, as in C#
                case "--config" -> configPath = Path.of(args[++i]);
                case "--seconds" -> runSeconds = Long.parseLong(args[++i]);
                default -> {
                    System.err.println("unknown argument: " + args[i]);
                    System.exit(2);
                }
            }
        }

        Clock clock = Clock.systemUTC();
        AppConfig config;
        try (InputStream in = openConfig(configPath)) {
            config = ConfigLoader.load(in, clock.instant());
        } catch (ConfigException | IOException e) {
            System.err.println("config error: " + e.getMessage());
            System.exit(1);
            return;
        }

        run(config, clock, Duration.ofSeconds(runSeconds));
    }

    static void run(AppConfig config, Clock clock, Duration runFor) throws InterruptedException {
        TrackStore store = new TrackStore();
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

        // try-with-resources closes the bus at the end, like C#'s using.
        try (MessageBus<Track> bus = new InMemoryMessageBus<>("tracks")) {
            bus.subscribe(store::update);

            TrackSimulator sim = new TrackSimulator(config.seedTracks(), bus);
            sim.start();

            long intervalMs = config.updateInterval().toMillis();
            scheduler.scheduleAtFixedRate(
                    () -> sim.step(config.updateInterval(), clock.instant()),
                    intervalMs, intervalMs, TimeUnit.MILLISECONDS);
            scheduler.scheduleAtFixedRate(
                    () -> printPicture(store, clock.instant(), config.staleAfter()),
                    1, 2, TimeUnit.SECONDS);

            Thread.sleep(runFor.toMillis());
        } finally {
            scheduler.shutdown();
            scheduler.awaitTermination(2, TimeUnit.SECONDS);
        }
        System.out.println("done: " + store.size() + " tracks in the picture");
    }

    private static void printPicture(TrackStore store, Instant now, Duration staleAfter) {
        int dropped = store.dropStale(now, staleAfter);
        StringBuilder out = new StringBuilder();
        out.append(String.format(Locale.ROOT, "%n--- %s  (%d tracks, %d dropped) ---%n", now, store.size(), dropped));
        out.append(String.format(Locale.ROOT, "%-8s %10s %11s %7s %6s %6s%n", "ID", "LAT", "LON", "ALT m", "HDG", "m/s"));
        for (Track t : store.snapshot()) {
            out.append(String.format(Locale.ROOT, "%-8s %10.5f %11.5f %7.0f %6.1f %6.1f%n",
                    t.id(), t.position().latDeg(), t.position().lonDeg(), t.position().altM(),
                    t.headingDeg(), t.speedMps()));
        }
        System.out.print(out);
    }

    private static InputStream openConfig(Path path) throws IOException {
        if (path != null) {
            return Files.newInputStream(path);
        }
        InputStream bundled = App.class.getResourceAsStream("/config.xml");
        if (bundled == null) {
            throw new IOException("bundled config.xml not found on the classpath");
        }
        return bundled;
    }
}
