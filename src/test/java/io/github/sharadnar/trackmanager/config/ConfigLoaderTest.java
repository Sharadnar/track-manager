package io.github.sharadnar.trackmanager.config;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigLoaderTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    private static InputStream xml(String s) {
        return new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void loadsSettingsAndTracks() throws ConfigException {
        AppConfig config = ConfigLoader.load(xml("""
                <trackManager updateIntervalMs="250" staleAfterSeconds="7">
                  <track id="A" lat="34.5" lon="-86.5" alt="100" heading="370" speed="50"/>
                </trackManager>
                """), T0);

        assertEquals(Duration.ofMillis(250), config.updateInterval());
        assertEquals(Duration.ofSeconds(7), config.staleAfter());
        assertEquals(1, config.seedTracks().size());
        assertEquals(10.0, config.seedTracks().get(0).headingDeg(), 1e-9, "heading is normalized");
    }

    @Test
    void bundledConfigLoads() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/config.xml")) {
            assertNotNull(in);
            assertEquals(3, ConfigLoader.load(in, T0).seedTracks().size());
        }
    }

    @Test
    void missingAttributeIsReported() {
        ConfigException e = assertThrows(ConfigException.class, () -> ConfigLoader.load(xml("""
                <trackManager updateIntervalMs="250"/>
                """), T0));
        assertTrue(e.getMessage().contains("staleAfterSeconds"), e.getMessage());
    }

    @Test
    void invalidTrackNamesTheTrack() {
        ConfigException e = assertThrows(ConfigException.class, () -> ConfigLoader.load(xml("""
                <trackManager updateIntervalMs="250" staleAfterSeconds="7">
                  <track id="A" lat="95" lon="0" alt="0" heading="0" speed="1"/>
                </trackManager>
                """), T0));
        assertTrue(e.getMessage().contains("#1"), e.getMessage());
    }

    @Test
    void doctypeIsRejected() {
        // An XXE attempt: an external entity that would read a local file.
        assertThrows(ConfigException.class, () -> ConfigLoader.load(xml("""
                <?xml version="1.0"?>
                <!DOCTYPE trackManager [ <!ENTITY x SYSTEM "file:///etc/passwd"> ]>
                <trackManager updateIntervalMs="250" staleAfterSeconds="7">&x;</trackManager>
                """), T0));
    }
}
