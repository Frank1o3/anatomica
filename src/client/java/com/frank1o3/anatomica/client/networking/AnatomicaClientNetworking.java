package com.frank1o3.anatomica.client.networking;

import com.frank1o3.anatomica.client.config.BodyConfig;
import com.frank1o3.anatomica.client.config.ClientBodyConfigStorage;
import com.frank1o3.anatomica.client.data.EntityBodyData;
import com.frank1o3.anatomica.client.integration.FlexiCollisionBridge;
import com.frank1o3.anatomica.client.physics.SoftbodySolverTuning;
import com.frank1o3.anatomica.config.IBodyConfig;
import com.frank1o3.anatomica.networking.BodySyncPacket;
import com.frank1o3.anatomica.networking.BodySyncData;
import com.frank1o3.anatomica.networking.BodySyncUploadPacket;
import com.frank1o3.anatomica.networking.FlexiCollisionIntegrationPacket;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

import java.util.UUID;

/**
 * Client-side half of {@link BodySyncPacket}: receives the server's relayed
 * configs
 * for tracked players into {@link EntityBodyData}, and sends the local player's
 * own
 * config up to the server whenever the GUI commits a change.
 */
public final class AnatomicaClientNetworking {
    private static BodySyncData lastSentConfig;
    private static Boolean lastSentFlexiIntegration;

    private AnatomicaClientNetworking() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(BodySyncPacket.TYPE, (payload, context) -> {
            EntityBodyData.INSTANCE.put(payload.uuid(), BodyConfig.fromSyncData(payload.data()));
        });
    }

    /** Synchronizes the local integration preference and immediately clears supplied boxes when disabled. */
    public static void sendFlexiCollisionIntegrationState() {
        boolean enabled = SoftbodySolverTuning.flexiCollisionIntegration();
        if (!enabled) FlexiCollisionBridge.clearSupplementalBoxes();
        if (lastSentFlexiIntegration != null && lastSentFlexiIntegration == enabled) {
            return;
        }
        if (ClientPlayNetworking.canSend(FlexiCollisionIntegrationPacket.TYPE)) {
            ClientPlayNetworking.send(new FlexiCollisionIntegrationPacket(enabled));
            lastSentFlexiIntegration = enabled;
        }
    }

    /**
     * Sends the local player's current config to the server. Call this from the
     * customization screen on slider release / screen close — not on every single
     * per-frame value change, to avoid flooding the connection while a slider is
     * being dragged.
     */
    public static void sendLocalConfig(IBodyConfig config) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return;
        }
        UUID uuid = client.player.getUUID();
        BodyConfig bodyConfig = requireClientConfig(config);
        EntityBodyData.INSTANCE.put(uuid, bodyConfig); // update locally immediately, don't wait for the round trip
        ClientBodyConfigStorage.save(uuid, bodyConfig);
        BodySyncData syncData = bodyConfig.toSyncData();
        if (lastSentConfig != null && lastSentConfig.equals(syncData)) {
            return;
        }
        if (ClientPlayNetworking.canSend(BodySyncUploadPacket.TYPE)) {
            ClientPlayNetworking.send(new BodySyncUploadPacket(syncData));
            lastSentConfig = syncData;
        }
    }

    /** Loads this Minecraft profile's local config and shares it with the joined world. */
    public static void loadAndSyncLocalConfig() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return;
        }
        loadAndSyncLocalConfig(client.player.getUUID());
    }

    public static void loadAndSyncLocalConfig(UUID uuid) {
        BodyConfig config = ClientBodyConfigStorage.load(uuid).orElseGet(() -> EntityBodyData.INSTANCE.get(uuid));
        EntityBodyData.INSTANCE.put(uuid, config);
        BodySyncData syncData = config.toSyncData();
        if (lastSentConfig != null && lastSentConfig.equals(syncData)) {
            return;
        }
        if (ClientPlayNetworking.canSend(BodySyncUploadPacket.TYPE)) {
            ClientPlayNetworking.send(new BodySyncUploadPacket(syncData));
            lastSentConfig = syncData;
        }
    }

    public static void clearSendState() {
        lastSentConfig = null;
        lastSentFlexiIntegration = null;
    }

    private static BodyConfig requireClientConfig(IBodyConfig config) {
        if (config instanceof BodyConfig bodyConfig) {
            return bodyConfig;
        }
        throw new IllegalArgumentException("Expected a client BodyConfig");
    }
}
