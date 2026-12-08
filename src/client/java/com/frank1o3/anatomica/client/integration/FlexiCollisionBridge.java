package com.frank1o3.anatomica.client.integration;

import com.frank1o3.flexicollision.api.FlexiCollisionApi;
import net.fabricmc.loader.api.FabricLoader;

import java.util.UUID;

/** Optional client-side handoff of Anatomica's animated breast bounds to FlexiCollision. */
public final class FlexiCollisionBridge {
    private FlexiCollisionBridge() { }

    public static boolean isAvailable() { return FabricLoader.getInstance().isModLoaded("flexicollision"); }

    public static void updateSupplementalBoxes(UUID playerId, float[] boxes) {
        if (!isAvailable() || playerId == null || boxes == null) return;
        FlexiCollisionApi.updateSupplementalBoxes(playerId, boxes);
    }
}
