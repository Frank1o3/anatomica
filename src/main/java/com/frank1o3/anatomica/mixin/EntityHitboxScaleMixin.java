package com.frank1o3.anatomica.mixin;

import com.frank1o3.anatomica.physics.PlayerHitboxScaleAccess;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.syncher.EntityDataAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class EntityHitboxScaleMixin {
    @Inject(method = "onSyncedDataUpdated(Lnet/minecraft/network/syncher/EntityDataAccessor;)V", at = @At("TAIL"))
    private void anatomica$refreshSyncedHitboxScale(EntityDataAccessor<?> accessor,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if ((Object) this instanceof Player player
                && (accessor.equals(PlayerHitboxScaleAccess.ANATOMICA_HITBOX_WIDTH)
                        || accessor.equals(PlayerHitboxScaleAccess.ANATOMICA_HITBOX_HEIGHT))) {
            player.refreshDimensions();
        }
    }

    @Redirect(method = "refreshDimensions",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getDimensions(Lnet/minecraft/world/entity/Pose;)Lnet/minecraft/world/entity/EntityDimensions;"))
    private EntityDimensions anatomica$scaleDimensionsBeforeRefresh(Entity entity, Pose pose) {
        EntityDimensions dimensions = entity.getDimensions(pose);
        if (entity instanceof Player player) {
            PlayerHitboxScaleAccess scale = (PlayerHitboxScaleAccess) player;
            // Resize collision dimensions while retaining the dimensions' current
            // eye height. This keeps the camera fixed and composes with another
            // mod's baseline dimensions instead of treating camera height as a
            // side effect of hitbox scaling.
            return dimensions.scale(scale.anatomica$getHitboxWidthScale(),
                    scale.anatomica$getHitboxHeightScale())
                    .withEyeHeight(dimensions.eyeHeight());
        }
        return dimensions;
    }
}
