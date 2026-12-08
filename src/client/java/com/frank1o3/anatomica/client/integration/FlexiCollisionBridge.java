package com.frank1o3.anatomica.client.integration;

import com.frank1o3.anatomica.Anatomica;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Method;
import java.util.UUID;

/** Optional client-side handoff of Anatomica's animated breast bounds to FlexiCollision. */
public final class FlexiCollisionBridge {
    private static final Method UPDATE_BOXES = findUpdateMethod();
    private static boolean warned;

    private FlexiCollisionBridge() { }

    public static boolean isAvailable() { return UPDATE_BOXES != null; }

    public static void updateSupplementalBoxes(UUID playerId, float[] boxes) {
        if (UPDATE_BOXES == null || playerId == null || boxes == null) return;
        try {
            UPDATE_BOXES.invoke(null, playerId, boxes);
        } catch (ReflectiveOperationException exception) {
            if (!warned) {
                warned = true;
                Anatomica.LOGGER.warn("FlexiCollision integration could not update animated player colliders", exception);
            }
        }
    }

    private static Method findUpdateMethod() {
        if (!FabricLoader.getInstance().isModLoaded("flexicollision")) return null;
        try {
            Class<?> api = Class.forName("com.frank1o3.flexicollision.api.FlexiCollisionApi");
            return api.getMethod("updateSupplementalBoxes", UUID.class, float[].class);
        } catch (ReflectiveOperationException exception) {
            Anatomica.LOGGER.warn("FlexiCollision is installed but its integration API could not be found", exception);
            return null;
        }
    }
}
