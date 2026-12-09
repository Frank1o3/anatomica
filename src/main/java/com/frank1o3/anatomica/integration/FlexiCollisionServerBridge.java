package com.frank1o3.anatomica.integration;

import com.frank1o3.anatomica.Anatomica;
import com.frank1o3.flexicollision.api.FlexiCollisionApi;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.minecraft.server.MinecraftServer;

import java.util.UUID;

/** Optional integration that enables FlexiCollision for players with Anatomica-supplied colliders. */
public final class FlexiCollisionServerBridge {
    private static boolean warnedIncompatibleVersion;

    private FlexiCollisionServerBridge() { }

    public static void setIntegrationEnabled(MinecraftServer server, UUID playerId, boolean enabled) {
        if (!FabricLoader.getInstance().isModLoaded("flexicollision") || server == null || playerId == null) return;
        var container = FabricLoader.getInstance().getModContainer("flexicollision").orElse(null);
        if (container == null) return;
        try {
            if (container.getMetadata().getVersion().compareTo(Version.parse("0.1.7")) >= 0) {
                FlexiCollisionApi.setPlayerIntegrationEnabled(server, "anatomica", playerId, enabled);
                return;
            }
        } catch (net.fabricmc.loader.api.VersionParsingException ignored) {
            // Treat an unparseable version as incompatible with the optional API.
        }
        if (!warnedIncompatibleVersion) {
            warnedIncompatibleVersion = true;
            Anatomica.LOGGER.warn("FlexiCollision {} is too old for Anatomica's collider API; update to 0.1.7 or newer.",
                    container.getMetadata().getVersion());
        }
    }
}
