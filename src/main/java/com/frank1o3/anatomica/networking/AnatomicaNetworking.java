package com.frank1o3.anatomica.networking;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.frank1o3.anatomica.Anatomica;
import com.frank1o3.anatomica.data.ServerEntityBodyData;
import com.frank1o3.anatomica.integration.FlexiCollisionServerBridge;

import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class AnatomicaNetworking {

    /** Minimum time between accepted uploads from a single player. */
    private static final long MIN_UPLOAD_INTERVAL_NANOS = 250_000_000L;
    private static final Map<UUID, Long> LAST_UPLOAD_TIME = new ConcurrentHashMap<>();
    private static final Map<UUID, Boolean> FLEXI_INTEGRATION_ENABLED = new ConcurrentHashMap<>();
    private static final Map<UUID, BodySyncData> LAST_ACCEPTED_DATA = new ConcurrentHashMap<>();

    private AnatomicaNetworking() {
    }

    public static void registerCommon() {
        PayloadTypeRegistry.serverboundPlay().register(BodySyncUploadPacket.TYPE, BodySyncUploadPacket.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(BodySyncPacket.TYPE, BodySyncPacket.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(
                FlexiCollisionIntegrationPacket.TYPE, FlexiCollisionIntegrationPacket.CODEC);

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID uuid = handler.player.getUUID();
            removePlayerState(uuid);
            FLEXI_INTEGRATION_ENABLED.remove(uuid);
            LAST_ACCEPTED_DATA.remove(uuid);
            FlexiCollisionServerBridge.setIntegrationEnabled(server, uuid, false);
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            UUID uuid = handler.player.getUUID();
            // This is controlled by Anatomica's explicit integration preference.
            // Independent-side physics is a separate body setting and must not
            // silently disable the collision integration.
            FlexiCollisionServerBridge.setIntegrationEnabled(server, uuid, flexiIntegrationEnabled(uuid));
        });

        ServerPlayNetworking.registerGlobalReceiver(FlexiCollisionIntegrationPacket.TYPE, (payload, context) -> {
            ServerPlayer sender = context.player();
            UUID uuid = sender.getUUID();
            FLEXI_INTEGRATION_ENABLED.put(uuid, payload.enabled());
            FlexiCollisionServerBridge.setIntegrationEnabled(sender.level().getServer(), uuid, payload.enabled());
        });

        ServerPlayNetworking.registerGlobalReceiver(BodySyncUploadPacket.TYPE, (payload, context) -> {
            ServerPlayer sender = context.player();
            UUID uuid = sender.getUUID();

            if (!isValid(payload.data())) {
                Anatomica.LOGGER.warn(
                        "[Anatomica] Dropped body sync upload from {}: failed validation.",
                        sender.getName().getString());
                return;
            }

            if (isRateLimited(uuid)) {
                Anatomica.LOGGER.debug(
                        "[Anatomica] Dropped body sync upload from {}: rate limit ({}ms).",
                        sender.getName().getString(), MIN_UPLOAD_INTERVAL_NANOS / 1_000_000L);
                return;
            }

            ServerEntityBodyData serverData = ServerEntityBodyData.get(sender.level().getServer());
            BodySyncData previous = serverData.has(uuid) ? serverData.get(uuid) : LAST_ACCEPTED_DATA.get(uuid);
            if (payload.data().equals(previous)) {
                return;
            }
            serverData.put(uuid, payload.data());
            LAST_ACCEPTED_DATA.put(uuid, payload.data());
            FlexiCollisionServerBridge.setIntegrationEnabled(sender.level().getServer(), uuid,
                    flexiIntegrationEnabled(uuid));
            broadcastToTrackingPlayers(sender, new BodySyncPacket(uuid, payload.data()));
        });

        registerStartTrackingHook((trackedEntity, observer) -> {
            if (!(trackedEntity instanceof ServerPlayer trackedPlayer)) {
                return;
            }
            UUID uuid = trackedPlayer.getUUID();
            ServerEntityBodyData data = ServerEntityBodyData.get(trackedPlayer.level().getServer());
            if (data.has(uuid)) {
                ServerPlayNetworking.send(observer, new BodySyncPacket(uuid, data.get(uuid).forTracking()));
            }
        });
    }

    private static boolean flexiIntegrationEnabled(UUID uuid) {
        return FLEXI_INTEGRATION_ENABLED.getOrDefault(uuid, true);
    }

    /**
     * Removes rate-limit state for a disconnected player. Call from your DISCONNECT
     * hook.
     */
    public static void removePlayerState(UUID uuid) {
        LAST_UPLOAD_TIME.remove(uuid);
        LAST_ACCEPTED_DATA.remove(uuid);
    }

    private static boolean isRateLimited(UUID uuid) {
        long now = System.nanoTime();
        Long last = LAST_UPLOAD_TIME.get(uuid);
        if (last != null && (now - last) < MIN_UPLOAD_INTERVAL_NANOS) {
            return true;
        }
        LAST_UPLOAD_TIME.put(uuid, now);
        return false;
    }

    /**
     * Belt-and-suspenders structural check. The wire format's own bounds already
     * prevent out-of-range numerics (see BodySyncData's fixed-point encoding), so
     * this exists mainly to reject unresolvable identifiers explicitly and log
     * them, rather than silently falling back to a registry default.
     */
    private static boolean isValid(BodySyncData data) {
        if (data.physicsEngineId() == null || data.physicsEngineId().isBlank()
                || data.modelId() == null || data.modelId().isBlank()) {
            return false;
        }
        return Identifier.tryParse(data.physicsEngineId()) != null
                && Identifier.tryParse(data.modelId()) != null;
    }

    private static void broadcastToTrackingPlayers(ServerPlayer sender, BodySyncPacket payload) {
        BodySyncPacket trackingPayload = new BodySyncPacket(payload.uuid(), payload.data().forTracking());
        for (ServerPlayer tracking : PlayerLookup.tracking(sender)) {
            ServerPlayNetworking.send(tracking, trackingPayload);
        }
        // Keep the owner's local copy of breastsEnabled unchanged; it is a saved
        // preference.
        ServerPlayNetworking.send(sender, payload);
    }

    private interface StartTrackingHandler {
        void onStartTracking(Entity trackedEntity, ServerPlayer observer);
    }

    private static void registerStartTrackingHook(StartTrackingHandler handler) {
        EntityTrackingEvents.START_TRACKING.register(
                (trackedEntity, observer) -> handler.onStartTracking(trackedEntity, observer));
    }
}
