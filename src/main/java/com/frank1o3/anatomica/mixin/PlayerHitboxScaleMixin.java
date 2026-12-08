package com.frank1o3.anatomica.mixin;

import com.frank1o3.anatomica.physics.PlayerHitboxScaleAccess;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class PlayerHitboxScaleMixin implements PlayerHitboxScaleAccess {
    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void anatomica$defineHitboxScale(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(PlayerHitboxScaleAccess.ANATOMICA_HITBOX_WIDTH, 1.0f);
        builder.define(PlayerHitboxScaleAccess.ANATOMICA_HITBOX_HEIGHT, 1.0f);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void anatomica$saveHitboxScale(ValueOutput output, CallbackInfo ci) {
        output.putFloat("anatomicaHitboxWidthScale", anatomica$getHitboxWidthScale());
        output.putFloat("anatomicaHitboxHeightScale", anatomica$getHitboxHeightScale());
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void anatomica$loadHitboxScale(ValueInput input, CallbackInfo ci) {
        anatomica$setHitboxScale(
                input.getFloatOr("anatomicaHitboxWidthScale", 1.0f),
                input.getFloatOr("anatomicaHitboxHeightScale", 1.0f));
    }

    @Override
    public float anatomica$getHitboxWidthScale() {
        return ((Player) (Object) this).getEntityData().get(PlayerHitboxScaleAccess.ANATOMICA_HITBOX_WIDTH);
    }

    @Override
    public float anatomica$getHitboxHeightScale() {
        return ((Player) (Object) this).getEntityData().get(PlayerHitboxScaleAccess.ANATOMICA_HITBOX_HEIGHT);
    }

    @Override
    public void anatomica$setHitboxScale(float width, float height) {
        Player player = (Player) (Object) this;
        player.getEntityData().set(PlayerHitboxScaleAccess.ANATOMICA_HITBOX_WIDTH, clamp(width));
        player.getEntityData().set(PlayerHitboxScaleAccess.ANATOMICA_HITBOX_HEIGHT, clamp(height));
    }

    @Unique
    private static float clamp(float value) {
        return Float.isFinite(value) ? Math.clamp(value, 0.25f, 4.0f) : 1.0f;
    }
}
