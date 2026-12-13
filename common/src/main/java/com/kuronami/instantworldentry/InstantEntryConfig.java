package com.kuronami.instantworldentry;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * JSON config stored as {@code config/instantworldentry.json}. A broken file is moved
 * aside to a {@code .bak} sibling and replaced with defaults instead of failing.
 * Numeric values are clamped to their safe ranges in the constructor, so the
 * state machine can rely on {@code 0 <= minSafeWaitMs <= 1500} and
 * {@code 250 <= maxWaitTimeoutMs <= 10000} holding for every instance.
 */
public final class InstantEntryConfig {
    public static final int MIN_SAFE_WAIT_MIN_MS = 0;
    public static final int MIN_SAFE_WAIT_MAX_MS = 1500;
    public static final int MAX_WAIT_TIMEOUT_MIN_MS = 250;
    public static final int MAX_WAIT_TIMEOUT_MAX_MS = 10000;

    private static volatile InstantEntryConfig current = defaults();

    private final boolean enabled;
    private final boolean skipInitialWorldJoin;
    private final boolean fastDimensionTransition;
    private final int minSafeWaitMs;
    private final int maxWaitTimeoutMs;
    private final boolean suppressCloseDelayMs;
    private final boolean suppressLoadingBackground;

    public InstantEntryConfig(boolean enabled, boolean skipInitialWorldJoin, boolean fastDimensionTransition,
                              int minSafeWaitMs, int maxWaitTimeoutMs,
                              boolean suppressCloseDelayMs, boolean suppressLoadingBackground) {
        this.enabled = enabled;
        this.skipInitialWorldJoin = skipInitialWorldJoin;
        this.fastDimensionTransition = fastDimensionTransition;
        this.minSafeWaitMs = clamp(minSafeWaitMs, MIN_SAFE_WAIT_MIN_MS, MIN_SAFE_WAIT_MAX_MS);
        this.maxWaitTimeoutMs = clamp(maxWaitTimeoutMs, MAX_WAIT_TIMEOUT_MIN_MS, MAX_WAIT_TIMEOUT_MAX_MS);
        this.suppressCloseDelayMs = suppressCloseDelayMs;
        this.suppressLoadingBackground = suppressLoadingBackground;
    }

    public static InstantEntryConfig defaults() {
        return new InstantEntryConfig(true, false, true, 0, 1500, true, true);
    }

    public static InstantEntryConfig current() {
        return current;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isSkipInitialWorldJoin() {
        return skipInitialWorldJoin;
    }

    public boolean isFastDimensionTransition() {
        return fastDimensionTransition;
    }

    public int getMinSafeWaitMs() {
        return minSafeWaitMs;
    }

    public int getMaxWaitTimeoutMs() {
        return maxWaitTimeoutMs;
    }

    public boolean isSuppressCloseDelayMs() {
        return suppressCloseDelayMs;
    }

    public boolean isSuppressLoadingBackground() {
        return suppressLoadingBackground;
    }

    public static synchronized InstantEntryConfig load(Path file) {
        InstantEntryConfig config;
        if (!Files.exists(file)) {
            config = defaults();
            writeQuietly(file, config);
        } else {
            try {
                config = parse(Files.readString(file));
                if (config == null) {
                    backup(file);
                    config = defaults();
                    writeQuietly(file, config);
                }
            } catch (IOException e) {
                backupQuietly(file);
                config = defaults();
            }
        }
        current = config;
        return config;
    }

    /** Returns null when the text is not a readable config object. Missing keys keep defaults. */
    static InstantEntryConfig parse(String text) {
        String trimmed = text.trim();
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) {
            return null;
        }
        Boolean enabled = parseBoolean(text, "enabled");
        Boolean skipInitial = parseBoolean(text, "skipInitialWorldJoin");
        Boolean fastDimension = parseBoolean(text, "fastDimensionTransition");
        Boolean suppressDelay = parseBoolean(text, "suppressCloseDelayMs");
        Boolean suppressBackground = parseBoolean(text, "suppressLoadingBackground");
        Integer minWait = parseInt(text, "minSafeWaitMs");
        Integer maxWait = parseInt(text, "maxWaitTimeoutMs");
        if (enabled == null || skipInitial == null || fastDimension == null
                || suppressDelay == null || suppressBackground == null
                || minWait == null || maxWait == null) {
            // parse helpers return null both for a missing key and for a present
            // but malformed value; a present malformed value is handled below by
            // re-checking key presence. Missing keys fall back to defaults.
            if (isMalformed(text, "enabled", "true|false") || isMalformed(text, "skipInitialWorldJoin", "true|false")
                    || isMalformed(text, "fastDimensionTransition", "true|false")
                    || isMalformed(text, "suppressCloseDelayMs", "true|false")
                    || isMalformed(text, "suppressLoadingBackground", "true|false")
                    || isMalformed(text, "minSafeWaitMs", "-?\\d+")
                    || isMalformed(text, "maxWaitTimeoutMs", "-?\\d+")) {
                return null;
            }
        }
        InstantEntryConfig d = defaults();
        return new InstantEntryConfig(
                enabled != null ? enabled : d.enabled,
                skipInitial != null ? skipInitial : d.skipInitialWorldJoin,
                fastDimension != null ? fastDimension : d.fastDimensionTransition,
                minWait != null ? minWait : d.minSafeWaitMs,
                maxWait != null ? maxWait : d.maxWaitTimeoutMs,
                suppressDelay != null ? suppressDelay : d.suppressCloseDelayMs,
                suppressBackground != null ? suppressBackground : d.suppressLoadingBackground);
    }

    private static Boolean parseBoolean(String text, String key) {
        Matcher matcher = Pattern.compile(
                "\"" + Pattern.quote(key) + "\"\\s*:\\s*(true|false)").matcher(text);
        return matcher.find() ? Boolean.parseBoolean(matcher.group(1)) : null;
    }

    private static Integer parseInt(String text, String key) {
        Matcher matcher = Pattern.compile(
                "\"" + Pattern.quote(key) + "\"\\s*:\\s*(-?\\d+)").matcher(text);
        if (!matcher.find()) {
            return null;
        }
        try {
            return Integer.parseInt(matcher.group(1));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean isMalformed(String text, String key, String valuePattern) {
        if (!text.contains("\"" + key + "\"")) {
            return false;
        }
        return !Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(" + valuePattern + ")")
                .matcher(text).find();
    }

    static String toJson(InstantEntryConfig config) {
        return "{\n"
                + "  \"enabled\": " + config.enabled + ",\n"
                + "  \"skipInitialWorldJoin\": " + config.skipInitialWorldJoin + ",\n"
                + "  \"fastDimensionTransition\": " + config.fastDimensionTransition + ",\n"
                + "  \"minSafeWaitMs\": " + config.minSafeWaitMs + ",\n"
                + "  \"maxWaitTimeoutMs\": " + config.maxWaitTimeoutMs + ",\n"
                + "  \"suppressCloseDelayMs\": " + config.suppressCloseDelayMs + ",\n"
                + "  \"suppressLoadingBackground\": " + config.suppressLoadingBackground + "\n"
                + "}\n";
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static void backup(Path file) throws IOException {
        Path backup = file.resolveSibling(file.getFileName() + ".bak");
        Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
    }

    private static void backupQuietly(Path file) {
        try {
            if (Files.exists(file)) {
                backup(file);
            }
        } catch (IOException ignored) {
            // Keeping defaults in memory is the safe fallback.
        }
    }

    private static void writeQuietly(Path file, InstantEntryConfig config) {
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(file, toJson(config));
        } catch (IOException ignored) {
            // Keeping defaults in memory is the safe fallback.
        }
    }
}
