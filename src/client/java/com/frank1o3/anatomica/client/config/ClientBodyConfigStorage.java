package com.frank1o3.anatomica.client.config;

import com.frank1o3.anatomica.Anatomica;
import com.frank1o3.franklylib.config.FranklyConfigHolder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

/** Persists the local body's complete customization profile through FranklyLib. */
public final class ClientBodyConfigStorage {

    static {
        UVLayoutConfigValueHandler.register();
    }

    private static final Path CONFIG_DIRECTORY = FabricLoader.getInstance().getConfigDir().resolve(Anatomica.MOD_ID);
    private static final Path PROFILE_FILE = CONFIG_DIRECTORY.resolve("body.json");
    private static final Path LEGACY_DIRECTORY = CONFIG_DIRECTORY.resolve("players");
    private static FranklyConfigHolder<BodyConfig> profileHolder;

    private ClientBodyConfigStorage() {
    }

    /** True if a shared profile or a profile from the previous UUID-based format exists. */
    public static boolean hasConfig(UUID uuid) {
        return Files.exists(PROFILE_FILE) || Files.exists(legacyJsonFileFor(uuid)) || Files.exists(legacyNbtFileFor(uuid));
    }

    public static Optional<BodyConfig> load(UUID uuid) {
        if (Files.exists(PROFILE_FILE)) {
            return Optional.of(readProfile());
        }

        Optional<BodyConfig> legacy = loadLegacyJson(legacyJsonFileFor(uuid));
        if (legacy.isEmpty()) {
            legacy = loadLegacyNbt(legacyNbtFileFor(uuid));
        }
        if (legacy.isEmpty()) {
            return Optional.empty();
        }

        BodyConfig config = legacy.get();
        normalize(config);
        writeProfile(config);
        return Optional.of(config);
    }

    /** UUID is retained for call-site compatibility; local settings use one shared profile. */
    public static void save(UUID uuid, BodyConfig config) {
        normalize(config);
        writeProfile(config);
    }

    /** Flushes the shared profile and releases FranklyLib's I/O worker. */
    public static void closeAll() {
        if (profileHolder != null) {
            profileHolder.flushAndClose();
            profileHolder = null;
        }
    }

    private static BodyConfig readProfile() {
        BodyConfig config = profileHolder().get();
        if (normalize(config)) {
            profileHolder().update(ignored -> config);
            profileHolder().save();
        }
        return config;
    }

    private static boolean normalize(BodyConfig config) {
        boolean changed = config.migrateLegacyDefaultUvLayouts();
        changed |= config.migrateLegacyDefaultPhysicsFeel();
        changed |= config.migrateLegacyBreastPlacement();
        changed |= config.normalizeBodyShapePreset();
        return changed;
    }

    private static void writeProfile(BodyConfig config) {
        FranklyConfigHolder<BodyConfig> holder = profileHolder();
        holder.update(ignored -> config);
        holder.save();
    }

    private static FranklyConfigHolder<BodyConfig> profileHolder() {
        if (profileHolder == null) {
            ensureConfigDirectory();
            UVLayoutConfigValueHandler.register();
            profileHolder = FranklyConfigHolder.builder(BodyConfig.class, BodyConfig::new)
                    .path(PROFILE_FILE)
                    .autosaveTicks(0)
                    .staleCheckTicks(0)
                    .build();
        }
        return profileHolder;
    }

    private static Optional<BodyConfig> loadLegacyJson(Path file) {
        if (Files.notExists(file)) {
            return Optional.empty();
        }
        UVLayoutConfigValueHandler.register();
        FranklyConfigHolder<BodyConfig> legacyHolder = FranklyConfigHolder.builder(BodyConfig.class, BodyConfig::new)
                .path(file)
                .autosaveTicks(0)
                .staleCheckTicks(0)
                .build();
        try {
            return Optional.of(new BodyConfig(legacyHolder.get()));
        } catch (RuntimeException exception) {
            Anatomica.LOGGER.error("Failed to migrate legacy body configuration from {}", file, exception);
            return Optional.empty();
        } finally {
            legacyHolder.flushAndClose();
        }
    }

    private static Optional<BodyConfig> loadLegacyNbt(Path file) {
        if (Files.notExists(file)) {
            return Optional.empty();
        }
        try {
            CompoundTag data = NbtIo.readCompressed(file, NbtAccounter.defaultQuota());
            return Optional.of(BodyConfig.fromNbt(data));
        } catch (IOException | RuntimeException exception) {
            Anatomica.LOGGER.error("Failed to migrate legacy body configuration from {}", file, exception);
            return Optional.empty();
        }
    }

    private static void ensureConfigDirectory() {
        try {
            Files.createDirectories(CONFIG_DIRECTORY);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not create Anatomica config directory", exception);
        }
    }

    private static Path legacyJsonFileFor(UUID uuid) {
        return LEGACY_DIRECTORY.resolve(uuid + ".json");
    }

    private static Path legacyNbtFileFor(UUID uuid) {
        return LEGACY_DIRECTORY.resolve(uuid + ".nbt");
    }
}
