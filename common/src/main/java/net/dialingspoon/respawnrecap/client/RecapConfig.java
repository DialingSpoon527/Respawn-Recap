package net.dialingspoon.respawnrecap.client;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

final class RecapConfig {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String AUDIO_KEY = "minecrafty_audio";
    private static final String SCREENSHOT_COUNT_KEY = "max_screenshot_count";
    private static final int DEFAULT_SCREENSHOT_COUNT = 300;

    private RecapConfig() {
    }

    static int maxScreenshotCount(Minecraft minecraft) {
        String value = read(configPath(minecraft)).getProperty(SCREENSHOT_COUNT_KEY);
        if (value == null) {
            return DEFAULT_SCREENSHOT_COUNT;
        }
        try {
            int count = Integer.parseInt(value.trim());
            if (count > 0) {
                return count;
            }
        } catch (NumberFormatException ignored) {
        }
        LOGGER.warn("Invalid {} value '{}'; expected a positive integer. Using {}.",
                SCREENSHOT_COUNT_KEY, value, DEFAULT_SCREENSHOT_COUNT);
        return DEFAULT_SCREENSHOT_COUNT;
    }

    static boolean isMinecraftyAudioEnabled(Minecraft minecraft) {
        return Boolean.parseBoolean(read(configPath(minecraft)).getProperty(AUDIO_KEY, "false"));
    }

    static boolean setMinecraftyAudio(Minecraft minecraft, boolean enabled) {
        Path path = configPath(minecraft);
        try {
            Properties properties = load(path);
            addDefaults(properties);
            properties.setProperty(AUDIO_KEY, Boolean.toString(enabled));
            write(path, properties);
            return true;
        } catch (IOException | IllegalArgumentException exception) {
            LOGGER.warn("Failed to save Respawn Recap config {}", path, exception);
            return false;
        }
    }

    private static Path configPath(Minecraft minecraft) {
        return minecraft.gameDirectory.toPath().resolve("config").resolve("respawnrecap.properties");
    }

    private static Properties read(Path path) {
        Properties properties;
        try {
            properties = load(path);
        } catch (IOException | IllegalArgumentException exception) {
            LOGGER.warn("Failed to read Respawn Recap config {}", path, exception);
            return new Properties();
        }

        if (addDefaults(properties)) {
            try {
                write(path, properties);
            } catch (IOException exception) {
                LOGGER.warn("Failed to save defaults to Respawn Recap config {}", path, exception);
            }
        }
        return properties;
    }

    private static Properties load(Path path) throws IOException {
        Properties properties = new Properties();
        try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (NoSuchFileException ignored) {
        }
        return properties;
    }

    private static boolean addDefaults(Properties properties) {
        boolean missingAudio = properties.putIfAbsent(AUDIO_KEY, "false") == null;
        boolean missingCount = properties.putIfAbsent(SCREENSHOT_COUNT_KEY, Integer.toString(DEFAULT_SCREENSHOT_COUNT)) == null;
        return missingAudio || missingCount;
    }

    private static void write(Path path, Properties properties) throws IOException {
        Files.createDirectories(path.getParent());
        Path temporary = Files.createTempFile(path.getParent(), "respawnrecap-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                properties.store(writer, null);
            }
            try {
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
