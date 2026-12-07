package com.frank1o3.anatomica.client.render;

import com.frank1o3.anatomica.client.data.EntityBodyData;
import com.frank1o3.anatomica.client.registry.AnatomicaRegistries;
import com.frank1o3.anatomica.config.IBodyConfig;
import com.frank1o3.anatomica.config.Gender;
import com.frank1o3.anatomica.model.IDeformableModel;
import com.frank1o3.anatomica.model.ModelFactory;
import com.frank1o3.anatomica.physics.BodyAttachmentMath;
import com.frank1o3.anatomica.physics.IPhysicsEngine;
import com.frank1o3.franklylib.Mesh;
import com.frank1o3.franklylib.Vec3;
import com.frank1o3.franklylib.client.render.AttachmentPoint;
import com.frank1o3.franklylib.client.render.CustomGeometryRenderCommand;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.EquipmentSlot;
import java.util.UUID;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Replaces the vanilla torso cubes in-place, preserving the model pose and active skin pass. */
public final class BodyShapeAttachment {
    public static final byte NONE = 0, BODY = 1, JACKET = 2,
            RIGHT_LEG = 3, LEFT_LEG = 4, RIGHT_PANTS = 5, LEFT_PANTS = 6,
            RIGHT_ARM = 7, LEFT_ARM = 8;
    private static final float STEP = 0.125f;
    private static final Map<net.minecraft.resources.Identifier, IDeformableModel> MODELS = new ConcurrentHashMap<>();
    private final boolean armorModel;
    private final boolean armorLeggings;
    private IBodyConfig config;
    private UUID uuid;

    private BodyShapeAttachment(boolean armorModel) { this(armorModel, false); }

    private BodyShapeAttachment(boolean armorModel, boolean armorLeggings) {
        this.armorModel = armorModel;
        this.armorLeggings = armorLeggings;
    }

    public static BodyShapeAttachment attach(PlayerModel model) {
        BodyShapeAttachment attachment = new BodyShapeAttachment(false);
        ((IAnatomicaModelPart) (Object) model.body).anatomica$attach(attachment, BODY);
        ((IAnatomicaModelPart) (Object) model.jacket).anatomica$attach(attachment, JACKET);
        ((IAnatomicaModelPart) (Object) model.rightLeg).anatomica$attach(attachment, RIGHT_LEG);
        ((IAnatomicaModelPart) (Object) model.leftLeg).anatomica$attach(attachment, LEFT_LEG);
        ((IAnatomicaModelPart) (Object) model.rightPants).anatomica$attach(attachment, RIGHT_PANTS);
        ((IAnatomicaModelPart) (Object) model.leftPants).anatomica$attach(attachment, LEFT_PANTS);
        ((IAnatomicaModelPart) (Object) model.rightArm).anatomica$attach(attachment, RIGHT_ARM);
        ((IAnatomicaModelPart) (Object) model.leftArm).anatomica$attach(attachment, LEFT_ARM);
        return attachment;
    }

    public static void attachArmor(HumanoidModel<?> model, AvatarRenderState state, EquipmentSlot slot) {
        detach(model.body);
        detach(model.rightLeg);
        detach(model.leftLeg);
        if (model instanceof PlayerModel playerModel) {
            detach(playerModel.jacket);
            detach(playerModel.rightPants);
            detach(playerModel.leftPants);
        }

        if (slot != EquipmentSlot.CHEST && slot != EquipmentSlot.LEGS) return;
        boolean leggings = slot == EquipmentSlot.LEGS;
        BodyShapeAttachment attachment = new BodyShapeAttachment(true, leggings);
        ((IAnatomicaModelPart) (Object) model.body).anatomica$attach(attachment, BODY);
        if (leggings) {
            ((IAnatomicaModelPart) (Object) model.rightLeg).anatomica$attach(attachment, RIGHT_LEG);
            ((IAnatomicaModelPart) (Object) model.leftLeg).anatomica$attach(attachment, LEFT_LEG);
        }
        attachment.update(state);
    }

    private static void detach(net.minecraft.client.model.geom.ModelPart part) {
        ((IAnatomicaModelPart) (Object) part).anatomica$attach(null, NONE);
    }

    public void update(AvatarRenderState state) {
        BodyRenderState bodyState = BodyRenderState.get(state);
        if (bodyState == null || !bodyState.hasConfig) {
            config = null; uuid = null; currentState = null;
            return;
        }
        uuid = bodyState.uuid;
        config = EntityBodyData.INSTANCE.get(uuid);
        currentState = state;
    }

    /** Records the final local torso pose so physics can react on its next fixed tick. */
    public void captureTorsoPose(byte role, float xRot, float yRot, float zRot, float x, float y, float z) {
        if (armorModel || role != BODY || uuid == null || config == null) return;
        ClientBodyPhysics.get(uuid).captureTorsoPose(xRot, yRot, zRot, x, y, z);
    }

    /** Records the final rendered arm transform after animation posing. */
    public void captureArmPose(byte role, float xRot, float yRot, float zRot, float x, float y, float z) {
        if (armorModel || (role != LEFT_ARM && role != RIGHT_ARM) || uuid == null || config == null) return;
        ClientBodyPhysics.get(uuid).captureArmPose(role == LEFT_ARM, xRot, yRot, zRot, x, y, z);
    }

    public boolean render(byte role, PoseStack.Pose pose, VertexConsumer consumer,
            int light, int overlay, int color, Runnable vanilla) {
        IBodyConfig shape = config;
        if (shape == null) return false;
        boolean torso = role == BODY || role == JACKET;
        boolean leg = role == RIGHT_LEG || role == LEFT_LEG || role == RIGHT_PANTS || role == LEFT_PANTS;
        if (!torso && !leg) return false;
        boolean female = shape.gender() == Gender.FEMALE;
        boolean enabled = female && shape.bodyShapeEnabled();
        boolean deformTorso = enabled && (shape.waist() > 0 || shape.hips() > 0 || shape.seatDepth() > 0);
        boolean deformLegs = enabled && (shape.hips() > 0 || shape.thighShape() > 0);
        if (armorModel && role == BODY) {
            if (deformTorso) {
                float padding = armorLeggings ? 0.25f : 0.5f;
                new MeshEmitter(pose, consumer, light, overlay, color, 16, padding, shape, 32).emitTorso();
            } else {
                vanilla.run();
            }
            if (!armorLeggings && female && shape.breastsEnabled() && shape.showInArmor() && currentState != null
                    && !currentState.chestEquipment.isEmpty()) {
                renderBreasts(pose, consumer, light, overlay, color, shape);
            }
            return true;
        }
        if (role == BODY && deformTorso) {
            MeshEmitter emitter = new MeshEmitter(pose, consumer, light, overlay, color, 16, 0, shape, armorModel ? 32 : 64);
            emitter.emitTorso();
        } else if (role == BODY) {
            vanilla.run();
        } else if (role == JACKET && deformTorso && !armorModel) {
            new MeshEmitter(pose, consumer, light, overlay, color, 32, 0.25f, shape, 64).emitTorso();
        } else if (leg && deformLegs) {
            int uv = armorModel ? 16 : switch (role) { case RIGHT_LEG -> 16; case LEFT_LEG -> 48; case RIGHT_PANTS -> 32; default -> 48; };
            float dilation = armorModel ? 0.25f
                    : (role == RIGHT_PANTS || role == LEFT_PANTS) ? 0.25f : 0;
            new MeshEmitter(pose, consumer, light, overlay, color, uv, dilation, shape, armorModel ? 32 : 64).emitLeg(role == LEFT_LEG);
        } else if (role == JACKET && armorModel) {
            return false;
        } else {
            return false;
        }
        if (!armorModel && role == BODY && female && shape.breastsEnabled() && currentState != null
                && (currentState.chestEquipment.isEmpty() || shape.showInArmor())) {
            renderBreasts(pose, consumer, light, overlay, color, shape);
        }
        return true;
    }

    private AvatarRenderState currentState;

    private void renderBreasts(PoseStack.Pose pose, VertexConsumer consumer,
            int light, int overlay, int color, IBodyConfig shape) {
        if (uuid == null || currentState == null) return;
        // The player model draws the skin layer; a chest armor model may draw
        // a second, armor-textured layer above it. Do not suppress the skin
        // layer just because the chest slot is occupied (elytra use their own
        // render layer and never reach HumanoidArmorLayer).
        IDeformableModel model = MODELS.computeIfAbsent(shape.modelId(), id -> {
            ModelFactory factory = AnatomicaRegistries.INNER_MODELS.get(id).get().value();
            return factory.create();
        });
        if (model == null) return;
        ClientBodyPhysics physics = ClientBodyPhysics.get(uuid);
        physics.ensureEngines(shape);
        float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
        renderBreast(model, pose, consumer, light, overlay, color, shape, physics.leftEngine(), -1, partialTick);
        renderBreast(model, pose, consumer, light, overlay, color, shape, physics.rightEngine(), 1, partialTick);
    }

    private void renderBreast(IDeformableModel model, PoseStack.Pose pose, VertexConsumer consumer,
            int light, int overlay, int color, IBodyConfig shape, IPhysicsEngine engine, int side, float partialTick) {
        // Reference cuboid LEFT is on negative X; Anatomica's physical LEFT is positive X.
        Mesh mesh = armorModel
                ? ModelMeshCache.getArmor(model, side)
                : ModelMeshCache.get(model, side < 0 ? shape.rightUvLayout() : shape.leftUvLayout(), side);
        boolean wearingChestArmor = usesInArmorPhysicsPath();
        IPhysicsEngine renderEngine = wearingChestArmor && !shape.armorPhysicsEnabled() ? null : engine;
        Vec3[] positions = new BoundMeshDeformer(model, renderEngine, shape.size()).deform(mesh, partialTick);
        AttachmentPoint point = BodyAttachmentMath.forBreastSide(shape, side);
        float armorSurfaceOffset = armorModel ? 0.015f : 0.0f;
        float sideSign = -Math.signum((float) side);
        float radians = point.localRotationEuler().y();
        float sin = (float) Math.sin(radians), cos = (float) Math.cos(radians);
        for (int i = 0; i < positions.length; i++) {
            Vec3 p = positions[i];
            float yPixels = (BodyAttachmentMath.BASE_Y_OFFSET + shape.offsetY() + p.y()) * 16.0f;
            float widthRatio = torsoWidthRatio(yPixels, shape);
            float centerX = shape.offsetX() + sideSign * (BodyAttachmentMath.SIDE_X_OFFSET + shape.spread()) * widthRatio;
            positions[i] = new Vec3(centerX + (p.x()*cos + p.z()*sin) * widthRatio,
                    point.localOffset().y() + p.y(),
                    point.localOffset().z() - p.x()*sin + p.z()*cos - armorSurfaceOffset);
        }
        new CustomGeometryRenderCommand(mesh, positions, light, overlay, color).render(pose, consumer);
    }

    private boolean usesInArmorPhysicsPath() {
        return currentState != null
                && !currentState.chestEquipment.isEmpty()
                && !currentState.chestEquipment.is(Items.ELYTRA);
    }

    private static float smooth(float x) { float t=Math.max(0,Math.min(1,x)); return t*t*(3-2*t); }

    /** Matches every point on the breast root to the torso's waist/hip profile. */
    private static float torsoWidthRatio(float yPixels, IBodyConfig shape) {
        float waist = MeshEmitter.curve(yPixels, 7.5f, 4.0f) * shape.waist() * 1.35f;
        float hipStart = 6.0f + shape.hipCurveStart() * 4.0f;
        float hips = smooth((yPixels - hipStart) / (12.0f - hipStart)) * shape.hips() * 0.7f;
        return Math.max(0.5f, (4.0f - waist + hips) / 4.0f);
    }

    private static final class MeshEmitter {
        private final PoseStack.Pose pose;
        private final VertexConsumer out;
        private final int light, overlay, color, vOrigin, textureHeight;
        private final float dilation;
        private final IBodyConfig shape;
        private final Matrix4f matrix;
        private final Matrix3f normals;

        MeshEmitter(PoseStack.Pose pose, VertexConsumer out, int light, int overlay, int color,
                int vOrigin, float dilation, IBodyConfig shape, int textureHeight) {
            this.pose = pose; this.out = out; this.light = light; this.overlay = overlay;
            this.color = color; this.vOrigin = vOrigin; this.dilation = dilation; this.shape = shape;
            this.textureHeight = textureHeight;
            matrix = pose.pose(); normals = pose.normal();
        }

        void emitTorso() {
            int rows = Math.round(12 / STEP);
            for (int i = 0; i < rows; i++) {
                float y0 = i * STEP, y1 = (i + 1) * STEP;
                float l0 = -halfWidth(y0), r0 = halfWidth(y0), l1 = -halfWidth(y1), r1 = halfWidth(y1);
                float b0 = backDepth(y0), b1 = backDepth(y1);
                // Front, back, and both sides for this profile strip.
                quad(l0, y0, -2-dilation, l0, y1, -2-dilation, r1, y1, -2-dilation, r0, y0, -2-dilation,
                        20, vOrigin + 4 + y0, 20, vOrigin + 4 + y1, 28, vOrigin + 4 + y1, 28, vOrigin + 4 + y0, 0,0,-1);
                Vector3f rearNormal = backNormal((y0 + y1) * 0.5f);
                quad(r0, y0, b0+dilation, r1, y1, b1+dilation, l1, y1, b1+dilation, l0, y0, b0+dilation,
                        40, vOrigin + 4 + y0, 40, vOrigin + 4 + y1, 32, vOrigin + 4 + y1, 32, vOrigin + 4 + y0,
                        rearNormal.x, rearNormal.y, rearNormal.z);
                Vector3f rightNormal = sideNormal((y0 + y1) * 0.5f, true);
                Vector3f leftNormal = sideNormal((y0 + y1) * 0.5f, false);
                quad(r0, y0, -2-dilation, r1, y1, -2-dilation, r1, y1, b1+dilation, r0, y0, b0+dilation,
                        28, vOrigin + 4 + y0, 28, vOrigin + 4 + y1, 32, vOrigin + 4 + y1, 32, vOrigin + 4 + y0,
                        rightNormal.x, rightNormal.y, rightNormal.z);
                quad(l0, y0, b0+dilation, l1, y1, b1+dilation, l1, y1, -2-dilation, l0, y0, -2-dilation,
                        20, vOrigin + 4 + y0, 20, vOrigin + 4 + y1, 16, vOrigin + 4 + y1, 16, vOrigin + 4 + y0,
                        leftNormal.x, leftNormal.y, leftNormal.z);
            }
            cap(0, true);
            cap(12, false);
        }

        private float halfWidth(float y) {
            float waist = curve(y, 7.5f, 4.0f) * shape.waist() * 1.35f;
            float hipStart = 6.0f + shape.hipCurveStart() * 4.0f;
            float t = clamp((y - hipStart) / (12.0f - hipStart));
            float hips = t*t*(3-2*t) * shape.hips() * 0.7f;
            return 4.0f - waist + hips + dilation;
        }

        private float backDepth(float y) {
            float t = clamp((y - 7.0f) / 5.0f);
            float pelvis = t*t*(3-2*t);
            return 2.0f + (shape.seatDepth() * 0.8f
                    + (shape.hips() + shape.thighShape()) * 0.25f) * pelvis;
        }

        private Vector3f backNormal(float y) {
            float e = 0.01f;
            float slope = (backDepth(y + e) - backDepth(y - e)) / (2 * e);
            return new Vector3f(0, -slope, 1).normalize();
        }

        private Vector3f sideNormal(float y, boolean right) {
            float e = 0.01f;
            float slope = (halfWidth(y + e) - halfWidth(y - e)) / (2 * e);
            return new Vector3f(right ? 1 : -1, -slope, 0).normalize();
        }

        void emitLeg(boolean leftSkin) {
            int rows = Math.round(12 / STEP);
            // HumanoidArmorModel mirrors the left leg within the same 0..16
            // armor UV island; player skins have a separate left-leg island.
            float uBase = leftSkin && textureHeight != 32.0f ? 16 : 0;
            for (int i = 0; i < rows; i++) {
                float y0 = i * STEP, y1 = (i + 1) * STEP;
                float extra0 = thighFlare(y0), extra1 = thighFlare(y1);
                float l0=-2-dilation-(leftSkin ? 0 : extra0), r0=2+dilation+(leftSkin ? extra0 : 0);
                float l1=-2-dilation-(leftSkin ? 0 : extra1), r1=2+dilation+(leftSkin ? extra1 : 0);
                float f=-2-dilation, b0=legBackDepth(y0)+dilation, b1=legBackDepth(y1)+dilation;
                float vv0=vOrigin+4+y0, vv1=vOrigin+4+y1;
                float middleY = (y0 + y1) * 0.5f;
                Vector3f rear = legBackNormal(middleY);
                Vector3f rightSide = legSideNormal(middleY, true, leftSkin);
                Vector3f leftSide = legSideNormal(middleY, false, leftSkin);
                quad(l0,y0,f, l0,y1,f, r1,y1,f, r0,y0,f,
                        uBase+4,vv0, uBase+4,vv1, uBase+8,vv1, uBase+8,vv0, 0,0,-1);
                quad(r0,y0,b0, r1,y1,b1, l1,y1,b1, l0,y0,b0,
                        uBase+16,vv0, uBase+16,vv1, uBase+12,vv1, uBase+12,vv0, rear.x,rear.y,rear.z);
                quad(r0,y0,f, r1,y1,f, r1,y1,b1, r0,y0,b0,
                        uBase+8,vv0, uBase+8,vv1, uBase+12,vv1, uBase+12,vv0, rightSide.x,rightSide.y,rightSide.z);
                quad(l0,y0,b0, l1,y1,b1, l1,y1,f, l0,y0,f,
                        uBase+4,vv0, uBase+4,vv1, uBase,vv1, uBase,vv0, leftSide.x,leftSide.y,leftSide.z);
            }
            float flare=thighFlare(0), left=-2-dilation-(leftSkin?0:flare), right=2+dilation+(leftSkin?flare:0);
            float back=legBackDepth(0)+dilation;
            quad(left,0,back, left,0,-2-dilation, right,0,-2-dilation, right,0,back,
                    uBase+4,vOrigin, uBase+4,vOrigin+4, uBase+8,vOrigin+4, uBase+8,vOrigin, 0,-1,0);
            flare=thighFlare(12); left=-2-dilation-(leftSkin?0:flare); right=2+dilation+(leftSkin?flare:0);
            back=legBackDepth(12)+dilation;
            quad(left,12,-2-dilation, left,12,back, right,12,back, right,12,-2-dilation,
                    uBase+8,vOrigin, uBase+8,vOrigin+4, uBase+12,vOrigin+4, uBase+12,vOrigin, 0,1,0);
        }

        private float thighFlare(float y) {
            float t=clamp(y/7.0f);
            return (shape.hips() + shape.thighShape()) * (1-t*t*(3-2*t))*0.8f;
        }

        private float legBackDepth(float y) {
            float t=clamp(y/7.0f);
            float upperLeg = 1-t*t*(3-2*t);
            // Carry the rear/seat contour through the back of the upper legs so
            // it meets the shaped torso instead of stopping at the waist seam.
            return 2.0f + upperLeg * (shape.seatDepth() * 0.8f
                    + (shape.hips() + shape.thighShape()) * 0.25f);
        }

        private float legEdge(float y, boolean right, boolean leftSkin) {
            float flare = thighFlare(y);
            return right ? 2+dilation+(leftSkin ? flare : 0) : -2-dilation-(leftSkin ? 0 : flare);
        }

        private Vector3f legSideNormal(float y, boolean right, boolean leftSkin) {
            float e = 0.01f;
            float slope = (legEdge(y+e,right,leftSkin)-legEdge(y-e,right,leftSkin))/(2*e);
            return new Vector3f(right ? 1 : -1, -slope, 0).normalize();
        }

        private Vector3f legBackNormal(float y) {
            float e = 0.01f;
            float slope = (legBackDepth(y+e)-legBackDepth(y-e))/(2*e);
            return new Vector3f(0,-slope,1).normalize();
        }

        private void cap(float y, boolean top) {
            float half = halfWidth(y), back = backDepth(y), zFront = -2-dilation, zBack = back+dilation;
            float sign = top ? -1 : 1;
            // The model-space top (minY / DOWN face) maps to the first cap
            // island; the bottom (maxY / UP face) maps to the adjacent island.
            float u = top ? 20 : 28;
            float v = vOrigin;
            quad(-half,y,zBack, -half,y,zFront, half,y,zFront, half,y,zBack,
                    u,v, u,v+4, u+8,v+4, u+8,v, 0,sign,0);
        }

        private void quad(float x0,float y0,float z0, float x1,float y1,float z1,
                float x2,float y2,float z2, float x3,float y3,float z3,
                float u0,float v0,float u1,float v1,float u2,float v2,float u3,float v3,
                float nx,float ny,float nz) {
            vertex(x0,y0,z0,u0,v0,nx,ny,nz); vertex(x1,y1,z1,u1,v1,nx,ny,nz);
            vertex(x2,y2,z2,u2,v2,nx,ny,nz); vertex(x3,y3,z3,u3,v3,nx,ny,nz);
        }

        private void vertex(float x,float y,float z,float u,float v,float nx,float ny,float nz) {
            Vector4f p = new Vector4f(x/16,y/16,z/16,1).mul(matrix);
            Vector3f n = normals.transform(new Vector3f(nx,ny,nz)).normalize();
            out.addVertex(p.x,p.y,p.z,color,u/64.0f,v/textureHeight,overlay,light,n.x,n.y,n.z);
        }

        private static float curve(float y,float center,float radius) {
            float t=(y-center)/radius;
            return Math.abs(t)>=1 ? 0 : (float)(0.5*(1+Math.cos(Math.PI*t)));
        }
        private static float clamp(float v) { return Math.max(0,Math.min(1,v)); }
    }
}
