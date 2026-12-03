package com.frank1o3.anatomica.client.model;

import com.frank1o3.anatomica.client.physics.SoftbodyGridLayout;
import com.frank1o3.anatomica.model.IDeformableModel;
import com.frank1o3.anatomica.model.ModelVertex;
import com.frank1o3.franklylib.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Creates lightweight silhouette variants while retaining the same UV faces and physics rig. */
public final class VariantDeformableModel implements IDeformableModel {
    private final Identifier id;
    private final Component name;
    private final ModelVertex[] vertices;
    private final int[] indices;

    public VariantDeformableModel(Identifier id, Component name, float topTaper, float depthScale,
            float bottomShorten) {
        this.id = id;
        this.name = name;
        BoxDeformableModel base = new BoxDeformableModel();
        Vec3[] nodeRest = SoftbodyGridLayout.build().restPositions();
        ModelVertex[] baseVertices = base.baseVertices();
        vertices = new ModelVertex[baseVertices.length];
        for (int i = 0; i < baseVertices.length; i++) {
            ModelVertex source = baseVertices[i];
            Vec3 p = source.restPosition();
            float height = Math.clamp((p.y() + SoftbodyGridLayout.HALF_HEIGHT)
                    / (2.0f * SoftbodyGridLayout.HALF_HEIGHT), 0.0f, 1.0f);
            float shapedHeight = height - bottomShorten * height * height * (3.0f - 2.0f * height);
            float shapedY = -SoftbodyGridLayout.HALF_HEIGHT + shapedHeight * 2.0f * SoftbodyGridLayout.HALF_HEIGHT;
            float xScale = 1.0f - topTaper * (1.0f - shapedHeight);
            float z = p.z() < 0.0f ? p.z() * depthScale : p.z();
            Vec3 shaped = new Vec3(p.x() * xScale, shapedY, z);
            NodeWeighting.Result weights = NodeWeighting.nearest(shaped, nodeRest, 3);
            vertices[i] = new ModelVertex(shaped, source.u(), source.v(), source.direction(),
                    weights.influences(), weights.weights());
        }
        indices = base.indices().clone();
    }

    @Override public ModelVertex[] baseVertices() { return vertices; }
    @Override public int[] indices() { return indices; }
    @Override public Identifier id() { return id; }
    @Override public Component displayName() { return name; }
    @Override public float renderScale() { return 0.9f; }
}
