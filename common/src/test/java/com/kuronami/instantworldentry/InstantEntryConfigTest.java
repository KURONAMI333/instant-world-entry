package com.kuronami.instantworldentry;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InstantEntryConfigTest {
    @TempDir
    Path dir;

    private static void assertDefaults(InstantEntryConfig config) {
        assertTrue(config.isEnabled());
        assertFalse(config.isSkipInitialWorldJoin());
        assertTrue(config.isFastDimensionTransition());
        assertEquals(0, config.getMinSafeWaitMs());
        assertEquals(1500, config.getMaxWaitTimeoutMs());
        assertTrue(config.isSuppressCloseDelayMs());
        assertTrue(config.isSuppressLoadingBackground());
    }

    @Test
    void defaultsMatchSpec() {
        assertDefaults(InstantEntryConfig.defaults());
    }

    @Test
    void missingFileWritesDefaults() throws Exception {
        Path file = dir.resolve("instantworldentry.json");
        InstantEntryConfig config = InstantEntryConfig.load(file);
        assertDefaults(config);
        assertTrue(Files.exists(file));
        assertDefaults(InstantEntryConfig.parse(Files.readString(file)));
    }

    @Test
    void validValuesAreParsed() throws Exception {
        Path file = dir.resolve("instantworldentry.json");
        Files.writeString(file, "{\"enabled\": false, \"skipInitialWorldJoin\": true,"
                + " \"fastDimensionTransition\": false, \"minSafeWaitMs\": 250,"
                + " \"maxWaitTimeoutMs\": 3000, \"suppressCloseDelayMs\": false,"
                + " \"suppressLoadingBackground\": false}");
        InstantEntryConfig config = InstantEntryConfig.load(file);
        assertFalse(config.isEnabled());
        assertTrue(config.isSkipInitialWorldJoin());
        assertFalse(config.isFastDimensionTransition());
        assertEquals(250, config.getMinSafeWaitMs());
        assertEquals(3000, config.getMaxWaitTimeoutMs());
        assertFalse(config.isSuppressCloseDelayMs());
        assertFalse(config.isSuppressLoadingBackground());
        assertFalse(Files.exists(dir.resolve("instantworldentry.json.bak")));
    }

    @Test
    void missingKeysKeepDefaults() throws Exception {
        Path file = dir.resolve("instantworldentry.json");
        Files.writeString(file, "{\"enabled\": false, \"maxWaitTimeoutMs\": 4000}");
        InstantEntryConfig config = InstantEntryConfig.load(file);
        assertFalse(config.isEnabled());
        assertEquals(4000, config.getMaxWaitTimeoutMs());
        assertTrue(config.isFastDimensionTransition());
        assertTrue(config.isSuppressCloseDelayMs());
    }

    @Test
    void outOfRangeValuesAreClamped() {
        InstantEntryConfig low = new InstantEntryConfig(true, false, true, -100, 10, true, true);
        assertEquals(0, low.getMinSafeWaitMs());
        assertEquals(250, low.getMaxWaitTimeoutMs());

        InstantEntryConfig high = new InstantEntryConfig(true, false, true, 99999, 999999, true, true);
        assertEquals(1500, high.getMinSafeWaitMs());
        assertEquals(10000, high.getMaxWaitTimeoutMs());

        InstantEntryConfig parsed = InstantEntryConfig.parse(
                "{\"minSafeWaitMs\": 99999, \"maxWaitTimeoutMs\": 1}");
        assertEquals(1500, parsed.getMinSafeWaitMs());
        assertEquals(250, parsed.getMaxWaitTimeoutMs());
    }

    @Test
    void brokenJsonIsBackedUpAndDefaultsRestored() throws Exception {
        Path file = dir.resolve("instantworldentry.json");
        String broken = "{ not json !!!";
        Files.writeString(file, broken);
        InstantEntryConfig config = InstantEntryConfig.load(file);
        assertDefaults(config);
        Path backup = dir.resolve("instantworldentry.json.bak");
        assertTrue(Files.exists(backup));
        assertEquals(broken, Files.readString(backup));
        assertDefaults(InstantEntryConfig.parse(Files.readString(file)));
    }

    @Test
    void malformedBooleanIsBackedUpAndDefaultsRestored() throws Exception {
        Path file = dir.resolve("instantworldentry.json");
        Files.writeString(file, "{\"enabled\": yes}");
        InstantEntryConfig config = InstantEntryConfig.load(file);
        assertDefaults(config);
        assertTrue(Files.exists(dir.resolve("instantworldentry.json.bak")));
    }

    @Test
    void malformedNumberIsBackedUpAndDefaultsRestored() throws Exception {
        Path file = dir.resolve("instantworldentry.json");
        Files.writeString(file, "{\"maxWaitTimeoutMs\": soon}");
        InstantEntryConfig config = InstantEntryConfig.load(file);
        assertDefaults(config);
        assertTrue(Files.exists(dir.resolve("instantworldentry.json.bak")));
    }

    @Test
    void nonObjectRootIsBackedUp() throws Exception {
        Path file = dir.resolve("instantworldentry.json");
        Files.writeString(file, "[]\n");
        InstantEntryConfig config = InstantEntryConfig.load(file);
        assertDefaults(config);
        assertEquals("[]\n", Files.readString(dir.resolve("instantworldentry.json.bak")));
    }
}
