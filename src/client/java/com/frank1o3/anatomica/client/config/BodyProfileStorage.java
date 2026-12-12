package com.frank1o3.anatomica.client.config;

import com.frank1o3.anatomica.Anatomica;
import com.frank1o3.franklylib.config.FranklyConfigHolder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Named local body profiles; the JSON files can also be copied to share them. */
public final class BodyProfileStorage {
    private static final Path DIRECTORY = FabricLoader.getInstance().getConfigDir()
            .resolve(Anatomica.MOD_ID).resolve("profiles");
    private static final Pattern SAFE_NAME = Pattern.compile("[A-Za-z0-9_-]{1,32}");

    private BodyProfileStorage() { }

    public static List<String> list() {
        if (Files.notExists(DIRECTORY)) return List.of();
        try (Stream<Path> files = Files.list(DIRECTORY)) {
            return files.filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".json"))
                    .map(name -> name.substring(0, name.length() - 5))
                    .filter(BodyProfileStorage::isValidName)
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList();
        } catch (IOException exception) {
            Anatomica.LOGGER.error("Could not list Anatomica body profiles", exception);
            return List.of();
        }
    }

    public static boolean save(String name, BodyConfig config) {
        if (!isValidName(name)) return false;
        ClientBodyConfigStorage.normalize(config);
        FranklyConfigHolder<BodyConfig> holder = null;
        try {
            holder = open(name);
            holder.update(ignored -> new BodyConfig(config));
            holder.save();
            return true;
        } catch (RuntimeException exception) {
            Anatomica.LOGGER.error("Could not save Anatomica body profile '{}'", name, exception);
            return false;
        } finally {
            if (holder != null) holder.flushAndClose();
        }
    }

    public static Optional<BodyConfig> load(String name) {
        if (!isValidName(name) || Files.notExists(file(name))) return Optional.empty();
        FranklyConfigHolder<BodyConfig> holder = null;
        try {
            holder = open(name);
            BodyConfig config = new BodyConfig(holder.get());
            ClientBodyConfigStorage.normalize(config);
            return Optional.of(config);
        } catch (RuntimeException exception) {
            Anatomica.LOGGER.error("Could not load Anatomica body profile '{}'", name, exception);
            return Optional.empty();
        } finally {
            if (holder != null) holder.flushAndClose();
        }
    }

    public static boolean isValidName(String name) {
        return name != null && SAFE_NAME.matcher(name).matches();
    }

    private static FranklyConfigHolder<BodyConfig> open(String name) {
        try {
            Files.createDirectories(DIRECTORY);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not create Anatomica profile directory", exception);
        }
        UVLayoutConfigValueHandler.register();
        return FranklyConfigHolder.builder(BodyConfig.class, BodyConfig::new)
                .path(file(name))
                .autosaveTicks(0)
                .staleCheckTicks(0)
                .build();
    }

    private static Path file(String name) {
        return DIRECTORY.resolve(name + ".json");
    }
}
