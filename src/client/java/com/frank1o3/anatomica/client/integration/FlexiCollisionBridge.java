package com.frank1o3.anatomica.client.integration;

import com.frank1o3.anatomica.Anatomica;
import com.frank1o3.flexicollision.api.FlexiCollisionApi;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/** Optional client-side handoff of Anatomica's animated breast bounds to FlexiCollision. */
public final class FlexiCollisionBridge {
    private static boolean warnedIncompatibleVersion;

    private FlexiCollisionBridge() { }

    public static void updateSupplementalBoxes(UUID playerId, float[] boxes) {
        if (playerId == null || boxes == null || !isCompatible()) return;
        FlexiCollisionApi.updateSupplementalBoxes(playerId, boxes);
    }

    public static void updateDeformableColliders(UUID playerId, float[] leftVertices, float[] rightVertices) {
        if (playerId == null || leftVertices == null || rightVertices == null || !isCompatible()) return;
        FlexiCollisionApi.updateDeformableColliders(playerId, leftVertices, rightVertices);
    }

    /** Clears this client's Anatomica snapshot so FlexiCollision falls back to captured model data. */
    public static void clearSupplementalBoxes() {
        if (!isCompatible()) return;
        Minecraft client = Minecraft.getInstance();
        Player player = client.player;
        if (player == null) return;
        updateSupplementalBoxes(player.getUUID(), new float[0]);
        updateDeformableColliders(player.getUUID(), new float[0], new float[0]);
    }

    private static boolean isCompatible() {
        var loader = FabricLoader.getInstance();
        var container = loader.getModContainer("flexicollision").orElse(null);
        if (container == null) return false;
        try {
            if (container.getMetadata().getVersion().compareTo(Version.parse("0.1.7")) >= 0) return true;
        } catch (net.fabricmc.loader.api.VersionParsingException ignored) {
            // Treat an unparseable version as incompatible with the optional API.
        }
        if (!warnedIncompatibleVersion) {
            warnedIncompatibleVersion = true;
            Anatomica.LOGGER.warn("FlexiCollision {} is too old for Anatomica's collider API; update to 0.1.7 or newer.",
                    container.getMetadata().getVersion());
        }
        return false;
    }
}
