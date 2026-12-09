package com.frank1o3.anatomica.client.integration;

import com.frank1o3.flexicollision.api.FlexiCollisionApi;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/** Optional client-side handoff of Anatomica's animated breast bounds to FlexiCollision. */
public final class FlexiCollisionBridge {
    private FlexiCollisionBridge() { }

    public static void updateSupplementalBoxes(UUID playerId, float[] boxes) {
        if (!FabricLoader.getInstance().isModLoaded("flexicollision") || playerId == null || boxes == null) return;
        FlexiCollisionApi.updateSupplementalBoxes(playerId, boxes);
    }

    /** Clears Anatomica's locally supplied boxes so FlexiCollision falls back to its own model data. */
    public static void clearSupplementalBoxes() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return;
        for (Player player : client.level.players()) {
            updateSupplementalBoxes(player.getUUID(), new float[0]);
        }
    }
}
