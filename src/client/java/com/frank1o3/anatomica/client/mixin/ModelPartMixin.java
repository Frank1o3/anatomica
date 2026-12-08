package com.frank1o3.anatomica.client.mixin;

import com.frank1o3.anatomica.client.render.BodyShapeAttachment;
import com.frank1o3.anatomica.client.render.IAnatomicaModelPart;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ModelPart.class)
abstract class ModelPartMixin implements IAnatomicaModelPart {
    @Unique private @Nullable BodyShapeAttachment anatomica$owner;
    @Unique private byte anatomica$role;

    @Override public @Nullable BodyShapeAttachment anatomica$owner() { return anatomica$owner; }
    @Override public byte anatomica$role() { return anatomica$role; }
    @Override public void anatomica$attach(BodyShapeAttachment owner, byte role) {
        anatomica$owner = owner;
        anatomica$role = role;
    }

    @WrapOperation(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/geom/ModelPart;compile(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private void anatomica$renderShapedBody(ModelPart part, PoseStack.Pose pose, VertexConsumer consumer,
            int light, int overlay, int color, Operation<Void> original) {
        BodyShapeAttachment owner = anatomica$owner;
        if (owner != null) {
            owner.captureTorsoPose(anatomica$role, part.xRot, part.yRot, part.zRot, part.x, part.y, part.z);
            owner.captureArmPose(anatomica$role, part.xRot, part.yRot, part.zRot, part.x, part.y, part.z);
            owner.captureMovementPart(anatomica$role, part, pose);
        }
        if (owner == null || !owner.render(anatomica$role, pose, consumer, light, overlay, color,
                () -> original.call(part, pose, consumer, light, overlay, color))) {
            original.call(part, pose, consumer, light, overlay, color);
        }
    }
}
