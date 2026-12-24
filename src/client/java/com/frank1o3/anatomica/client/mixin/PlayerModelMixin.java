package com.frank1o3.anatomica.client.mixin;

import com.frank1o3.anatomica.client.render.BodyShapeAttachment;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerCapeModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
    @Unique private BodyShapeAttachment anatomica$bodyShape;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void anatomica$attachBody(ModelPart root, boolean slim, CallbackInfo ci) {
        if ((Object) this instanceof PlayerCapeModel) return;
        anatomica$bodyShape = BodyShapeAttachment.attach((PlayerModel) (Object) this);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void anatomica$updateBodyShape(AvatarRenderState state, CallbackInfo ci) {
        if (anatomica$bodyShape != null) anatomica$bodyShape.update(state);
    }
}
