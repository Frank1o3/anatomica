package com.frank1o3.anatomica.client.render;

import com.frank1o3.anatomica.Anatomica;
import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Generates softly feathered tint masks so a circular source image does not
 * clip the mesh.
 */
public final class BreastMaskTextures {

    public static final Identifier SURFACE = Anatomica.id("dynamic/breast_surface");
    public static final Identifier DETAIL = Anatomica.id("dynamic/breast_detail");

    private static final int SIZE = 64;
    private static final float EDGE_FADE = 0.18f;
    private static final float DETAIL_RADIUS_X = 0.11f;
    private static final float DETAIL_RADIUS_Y = 0.09f;
    private static boolean registered;

    private BreastMaskTextures() {
    }

    /**
     * Registers/replaces both generated masks; call again after a resource reload.
     */
    public static void register() {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.getTextureManager().register(SURFACE,
                new DynamicTexture(() -> "Anatomica breast surface mask", createSurfaceMask()));
        minecraft.getTextureManager().register(DETAIL,
                new DynamicTexture(() -> "Anatomica breast detail mask", createDetailMask()));
        registered = true;
    }

    /**
     * Lazily creates GPU-backed textures only after the client renderer is ready.
     */
    public static void ensureRegistered() {
        if (!registered) {
            register();
        }
    }

    /** Defers recreation until rendering resumes after a resource reload. */
    public static void invalidate() {
        registered = false;
    }

    private static NativeImage createSurfaceMask() {
        NativeImage image = new NativeImage(SIZE, SIZE, false);
        for (int y = 0; y < SIZE; y++) {
            float ny = (y + 0.5f) * 2f / SIZE - 1f;
            for (int x = 0; x < SIZE; x++) {
                float nx = (x + 0.5f) * 2f / SIZE - 1f;
                float edgeDistance = Math.min(1f - Math.abs(nx), 1f - Math.abs(ny));
                float alpha = smoothstep(clamp(edgeDistance / EDGE_FADE));
                image.setPixelABGR(x, y, whiteWithAlpha(alpha));
            }
        }
        return image;
    }

    private static NativeImage createDetailMask() {
        NativeImage image = new NativeImage(SIZE, SIZE, false);
        for (int y = 0; y < SIZE; y++) {
            float ny = (y + 0.5f) * 2f / SIZE - 1f;
            for (int x = 0; x < SIZE; x++) {
                float nx = (x + 0.5f) * 2f / SIZE - 1f;
                float radius = (float) Math.sqrt(
                        nx * nx / (DETAIL_RADIUS_X * DETAIL_RADIUS_X)
                                + ny * ny / (DETAIL_RADIUS_Y * DETAIL_RADIUS_Y));
                float alpha = smoothstep(clamp((1f - radius) / 0.2f));
                image.setPixelABGR(x, y, whiteWithAlpha(alpha));
            }
        }
        return image;
    }

    private static float smoothstep(float value) {
        return value * value * (3f - 2f * value);
    }

    private static float clamp(float value) {
        return Math.clamp(value, 0f, 1f);
    }

    private static int whiteWithAlpha(float alpha) {
        return (Math.round(alpha * 255f) << 24) | 0x00FFFFFF;
    }
}
