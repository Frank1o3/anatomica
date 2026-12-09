package com.frank1o3.anatomica.integration;

import com.frank1o3.flexicollision.api.FlexiCollisionApi;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.minecraft.server.MinecraftServer;

import java.util.UUID;

/** Optional server-side integration that requests deformable colliders for Anatomica players. */
public final class FlexiCollisionServerBridge {
    private FlexiCollisionServerBridge() { }

    public static void setIndependentSidesEnabled(MinecraftServer server, UUID playerId, boolean enabled) {
        if (!FabricLoader.getInstance().isModLoaded("flexicollision") || server == null || playerId == null) return;
        var container = FabricLoader.getInstance().getModContainer("flexicollision").orElse(null);
        if (container == null) return;
        try {
            if (container.getMetadata().getVersion().compareTo(Version.parse("0.1.6")) < 0) return;
        } catch (net.fabricmc.loader.api.VersionParsingException ignored) {
            return;
        }
        FlexiCollisionApi.setPlayerIntegrationEnabled(server, "anatomica", playerId, enabled);
    }
}
