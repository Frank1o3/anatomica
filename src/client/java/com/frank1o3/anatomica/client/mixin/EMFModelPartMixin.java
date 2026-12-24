package com.frank1o3.anatomica.client.mixin;

import com.frank1o3.anatomica.client.render.BodyShapeAttachment;
import com.frank1o3.anatomica.client.render.IAnatomicaModelPart;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Hooks EMF's ModelPart subclass, whose custom render path bypasses vanilla ModelPart.render. */
@Pseudo
@Mixin(targets = "traben.entity_model_features.models.parts.EMFModelPart", remap = false)
abstract class EMFModelPartMixin {

    @WrapOperation(
            method = "renderLikeVanilla",
            at = @At(value = "INVOKE", target = "Ltraben/entity_model_features/models/parts/EMFModelPart;compile(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private void anatomica$renderShapedEmfPart(@Coerce Object instance, PoseStack.Pose pose, VertexConsumer consumer,
            int light, int overlay, int color, Operation<Void> original) {
        ModelPart part = (ModelPart) instance;
        IAnatomicaModelPart anatomicaPart = (IAnatomicaModelPart) (Object) part;
        BodyShapeAttachment owner = anatomicaPart.anatomica$owner();
        byte role = anatomicaPart.anatomica$role();
        if (owner != null) {
            owner.captureTorsoPose(role, part.xRot, part.yRot, part.zRot, part.x, part.y, part.z);
            owner.captureArmPose(role, part.xRot, part.yRot, part.zRot, part.x, part.y, part.z);
        }
        if (owner == null || !owner.render(role, pose, consumer, light, overlay, color,
                () -> original.call(instance, pose, consumer, light, overlay, color))) {
            original.call(instance, pose, consumer, light, overlay, color);
        }
    }
}
