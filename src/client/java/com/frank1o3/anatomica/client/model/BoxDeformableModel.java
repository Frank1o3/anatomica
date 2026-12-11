package com.frank1o3.anatomica.client.model;

import com.frank1o3.anatomica.Anatomica;
import com.frank1o3.anatomica.client.physics.SoftbodyGridLayout;
import com.frank1o3.anatomica.model.IDeformableModel;
import com.frank1o3.anatomica.model.ModelVertex;
import com.frank1o3.anatomica.model.NodeSkinning;
import com.frank1o3.anatomica.physics.IPhysicsEngine;
import com.frank1o3.anatomica.uv.UVDirection;
import com.frank1o3.franklylib.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * The classic five-face deformable cuboid with 20 vertices, each face tagged with
 * its {@link UVDirection} for per-face UV remapping.
 *
 * Each face uses the matching part of the vanilla torso skin UV layout, with
 * direction-specific UV corners matching the reference cuboid renderers. Its
 * 4×5×3-pixel proportions match Female Gender Mod's breast cuboid. The
 * attached geometry samples the player's own skin instead of a separate tint
 * texture.
 */
public final class BoxDeformableModel implements IDeformableModel {

    private static final int INFLUENCES_PER_VERTEX = 3;
    // TexturedQuad's vertex order: (u2,v1), (u1,v1), (u1,v2), (u2,v2).
    private static final float[][] CUBOID_FACE_UVS = {
            { 1f, 1f }, { 0f, 1f }, { 0f, 0f }, { 1f, 0f }
    };

    private final ModelVertex[] vertices;
    private final int[] indices;
    private final Identifier id;
    private final String nameKey;
    private final float depth;

    public BoxDeformableModel() {
        this("box", "model.anatomica.box", SoftbodyGridLayout.DEPTH);
    }

    /**
     * Builds a cuboid using the same proportions and five-face UV convention as
     * the built-in player breast model. The depth is in model-local blocks.
     */
    public BoxDeformableModel(String path, String nameKey, float depth) {
        this.id = Anatomica.id(path);
        this.nameKey = nameKey;
        this.depth = depth;
        SoftbodyGridLayout.Layout layout = SoftbodyGridLayout.build();
        Vec3[] nodeRest = layout.restPositions();

        float hx = SoftbodyGridLayout.HALF_WIDTH;
        float hy = SoftbodyGridLayout.HALF_HEIGHT;
        float minZ = 0.0f;
        float maxZ = -depth;

        List<ModelVertex> vertexList = new ArrayList<>();
        List<Integer> indexList = new ArrayList<>();

        // The ordered positions mirror the five visible faces emitted by the
        // reference ModelBox constructors. The back (SOUTH) face stays open.
        addFace(vertexList, indexList, nodeRest, new Vec3(hx, -hy, maxZ), new Vec3(-hx, -hy, maxZ),
                new Vec3(-hx, hy, maxZ), new Vec3(hx, hy, maxZ), UVDirection.NORTH, CUBOID_FACE_UVS);
        addFace(vertexList, indexList, nodeRest, new Vec3(-hx, -hy, maxZ), new Vec3(-hx, -hy, minZ),
                new Vec3(-hx, hy, minZ), new Vec3(-hx, hy, maxZ), UVDirection.WEST, CUBOID_FACE_UVS);
        addFace(vertexList, indexList, nodeRest, new Vec3(hx, -hy, minZ), new Vec3(hx, -hy, maxZ),
                new Vec3(hx, hy, maxZ), new Vec3(hx, hy, minZ), UVDirection.EAST, CUBOID_FACE_UVS);
        addFace(vertexList, indexList, nodeRest, new Vec3(hx, -hy, minZ), new Vec3(-hx, -hy, minZ),
                new Vec3(-hx, -hy, maxZ), new Vec3(hx, -hy, maxZ), UVDirection.DOWN, CUBOID_FACE_UVS);
        addFace(vertexList, indexList, nodeRest, new Vec3(hx, hy, maxZ), new Vec3(-hx, hy, maxZ),
                new Vec3(-hx, hy, minZ), new Vec3(hx, hy, minZ), UVDirection.UP, CUBOID_FACE_UVS);

        vertices = vertexList.toArray(new ModelVertex[0]);
        indices = indexList.stream().mapToInt(Integer::intValue).toArray();
    }

    private static void addFace(List<ModelVertex> vertexList, List<Integer> indexList, Vec3[] nodeRest,
            Vec3 v0, Vec3 v1, Vec3 v2, Vec3 v3, UVDirection dir, float[][] uvs) {
        int base = vertexList.size();
        Vec3[] positions = { v0, v1, v2, v3 };

        for (int i = 0; i < 4; i++) {
            NodeWeighting.Result w = NodeWeighting.nearest(positions[i], nodeRest, INFLUENCES_PER_VERTEX);
            vertexList.add(new ModelVertex(positions[i], uvs[i][0], uvs[i][1], dir, w.influences(), w.weights()));
        }

        // These vertex orders wind outward, matching the source cuboid faces.
        indexList.add(base);
        indexList.add(base + 1);
        indexList.add(base + 2);
        indexList.add(base);
        indexList.add(base + 2);
        indexList.add(base + 3);
    }

    @Override
    public ModelVertex[] baseVertices() {
        return vertices;
    }

    @Override
    public int[] indices() {
        return indices;
    }

    @Override
    public Identifier id() {
        return id;
    }

    @Override
    public Component displayName() {
        return Component.translatable(nameKey);
    }

    @Override
    public float renderScale() {
        return 1.0f;
    }

    @Override
    public float collisionDepthScale() {
        return depth / SoftbodyGridLayout.DEPTH;
    }

    @Override
    public Vec3 sizePivot() {
        return new Vec3(0.0f, SoftbodyGridLayout.HALF_HEIGHT, 0.0f);
    }

    @Override
    public Vec3[] deform(IPhysicsEngine engine, float targetScale, float depth) {
        return NodeSkinning.skinAll(vertices, engine, targetScale, sizePivot());
    }
}
