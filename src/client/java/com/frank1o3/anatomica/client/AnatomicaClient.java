package com.frank1o3.anatomica.client;

import com.frank1o3.anatomica.Anatomica;
import com.frank1o3.anatomica.client.config.ClientBodyConfigStorage;
import com.frank1o3.anatomica.client.config.UVLayoutConfigValueHandler;
import com.frank1o3.anatomica.client.data.EntityBodyData;
import com.frank1o3.anatomica.client.gui.screen.CharacterSettingsScreen;
import com.frank1o3.anatomica.client.networking.AnatomicaClientNetworking;
import com.frank1o3.anatomica.client.registry.AnatomicaRegistries;
import com.frank1o3.anatomica.client.render.BodyPhysicsTicker;
import com.frank1o3.anatomica.client.render.ClientBodyPhysics;
import com.frank1o3.anatomica.client.render.ModelMeshCache;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

public class AnatomicaClient implements ClientModInitializer {

    private static KeyMapping openCustomizationScreenKey;
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category
            .register(Anatomica.id("main"));
    private static final String BINDING_KEY = Anatomica.id("open_customization_screen").toLanguageKey("key");

    @Override
    public void onInitializeClient() {
        Anatomica.LOGGER.info("Anatomica initializing (client)");

        UVLayoutConfigValueHandler.register();
        AnatomicaRegistries.registerClient();
        AnatomicaClientNetworking.register();
        registerConnectionEvents();
        registerResourceReloadListener();
        BodyPhysicsTicker.register();
        registerKeybind();
        registerSkinLayersIntegration();
    }

    private void registerSkinLayersIntegration() {
        if (!FabricLoader.getInstance().isModLoaded("skinlayers3d")) return;
        try {
            Class.forName("com.frank1o3.anatomica.client.integration.SkinLayers3DIntegration")
                    .getMethod("install").invoke(null);
        } catch (ReflectiveOperationException | LinkageError exception) {
            Anatomica.LOGGER.warn("Could not initialize 3D Skin Layers compatibility", exception);
        }
    }

    private void registerResourceReloadListener() {
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(
                Anatomica.id("clear_model_caches"),
                (ResourceManagerReloadListener) manager -> {
                    ModelMeshCache.clear();
                });
    }

    private void registerConnectionEvents() {
        ClientPlayConnectionEvents.JOIN
                .register((listener, sender, client) -> {
                    if (listener.getLocalGameProfile() != null) {
                        AnatomicaClientNetworking.loadAndSyncLocalConfig(listener.getLocalGameProfile().id());
                    }
                    AnatomicaClientNetworking.sendFlexiCollisionIntegrationState();
                });
        ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity == Minecraft.getInstance().player) {
                AnatomicaClientNetworking.loadAndSyncLocalConfig();
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> {
            AnatomicaClientNetworking.clearSendState();
            ClientBodyConfigStorage.closeAll();
            EntityBodyData.INSTANCE.clear();
            ClientBodyPhysics.clearAll();
        });
    }

    private void registerKeybind() {
        openCustomizationScreenKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                BINDING_KEY,
                InputConstants.KEY_B,
                CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openCustomizationScreenKey.consumeClick()) {
                if (client.gui.screen() == null && client.player != null) {
                    client.gui.setScreen(new CharacterSettingsScreen(null));
                }
            }
        });
    }
}
