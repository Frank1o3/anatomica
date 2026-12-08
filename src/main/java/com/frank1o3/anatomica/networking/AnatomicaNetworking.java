package com.frank1o3.anatomica.networking;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.frank1o3.anatomica.Anatomica;
import com.frank1o3.anatomica.data.ServerEntityBodyData;
import com.frank1o3.anatomica.physics.AnatomicaMovementColliders;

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
    private static final Map<UUID, Long> LAST_COLLIDER_SYNC_TIME = new ConcurrentHashMap<>();

    private AnatomicaNetworking() {
    }

    public static void registerCommon() {
        PayloadTypeRegistry.serverboundPlay().register(BodySyncUploadPacket.TYPE, BodySyncUploadPacket.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(BodySyncPacket.TYPE, BodySyncPacket.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(PlayerColliderSyncPacket.TYPE, PlayerColliderSyncPacket.CODEC);

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID uuid = handler.player.getUUID();
            removePlayerState(uuid);
            AnatomicaMovementColliders.unregister(handler.player, uuid);
            LAST_COLLIDER_SYNC_TIME.remove(uuid);
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.player;
            AnatomicaMovementColliders.unregister(player, player.getUUID());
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

            ServerEntityBodyData.get(sender.level().getServer()).put(uuid, payload.data());
            if (!hasBreasts(payload.data())) AnatomicaMovementColliders.unregister(sender, uuid);
            broadcastToTrackingPlayers(sender, new BodySyncPacket(uuid, payload.data()));
        });

        ServerPlayNetworking.registerGlobalReceiver(PlayerColliderSyncPacket.TYPE, (payload, context) -> {
            ServerPlayer sender = context.player();
            UUID uuid = sender.getUUID();
            if (isColliderSyncRateLimited(uuid)) return;
            if (!payload.enabled()) {
                AnatomicaMovementColliders.unregister(sender, uuid);
                return;
            }
            float[] boxes = payload.boxes();
            if (!AnatomicaMovementColliders.validMovementBoxes(boxes)) return;
            ServerEntityBodyData data = ServerEntityBodyData.get(sender.level().getServer());
            if (!data.has(uuid) || !hasBreasts(data.get(uuid))) return;
            AnatomicaMovementColliders.updateMovementBoxes(uuid, boxes);
            AnatomicaMovementColliders.register(sender, uuid);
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

    /**
     * Removes rate-limit state for a disconnected player. Call from your DISCONNECT
     * hook.
     */
    public static void removePlayerState(UUID uuid) {
        LAST_UPLOAD_TIME.remove(uuid);
    }

    private static boolean hasBreasts(BodySyncData data) {
        return "female".equals(data.genderId()) && data.breastsEnabled();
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

    private static boolean isColliderSyncRateLimited(UUID uuid) {
        long now = System.nanoTime();
        Long last = LAST_COLLIDER_SYNC_TIME.put(uuid, now);
        return last != null && now - last < 15_000_000L;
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
