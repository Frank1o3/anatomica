package com.frank1o3.anatomica.client.model;

import com.frank1o3.anatomica.client.physics.SoftbodyGridLayout;
import com.frank1o3.anatomica.model.IDeformableModel;
import com.frank1o3.anatomica.model.ModelVertex;
import com.frank1o3.anatomica.uv.UVDirection;
import com.frank1o3.anatomica.Anatomica;
import com.frank1o3.franklylib.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/** A rounded bust shell whose front profile is skinned to the standard physics grid. */
public final class CurvedDeformableModel implements IDeformableModel {
    private static final int GRID_X = 8;
    private static final int GRID_Y = 10;
    private static final int INFLUENCES_PER_VERTEX = 3;

    private final Identifier id;
    private final String nameKey;
    private final float centerDepth;
    private final ModelVertex[] vertices;
    private final int[] indices;

    public CurvedDeformableModel(String path, String nameKey, float centerDepth) {
        this.id = Anatomica.id(path);
        this.nameKey = nameKey;
        this.centerDepth = centerDepth;

        SoftbodyGridLayout.Layout layout = SoftbodyGridLayout.build();
        Vec3[] nodeRest = layout.restPositions();
        float hx = SoftbodyGridLayout.HALF_WIDTH;
        float hy = SoftbodyGridLayout.HALF_HEIGHT;
        float edgeDepth = 0.025f;
        List<ModelVertex> vertexList = new ArrayList<>((GRID_X + 1) * (GRID_Y + 1) + 16);
        List<Integer> indexList = new ArrayList<>(GRID_X * GRID_Y * 6 + 96);
        int[][] front = new int[GRID_Y + 1][GRID_X + 1];

        for (int row = 0; row <= GRID_Y; row++) {
            float v = row / (float) GRID_Y;
            float y = -hy + v * hy * 2.0f;
            float ny = y / hy;
            for (int col = 0; col <= GRID_X; col++) {
                float u = col / (float) GRID_X;
                float x = -hx + u * hx * 2.0f;
                float nx = x / hx;
                float roundedProfile = (1.0f - nx * nx) * (1.0f - ny * ny);
                float z = -edgeDepth - (centerDepth - edgeDepth) * roundedProfile;
                front[row][col] = addVertex(vertexList, nodeRest, new Vec3(x, y, z), u, v, UVDirection.NORTH);
            }
        }

        // Face triangles point outward, toward the front of the player model.
        for (int row = 0; row < GRID_Y; row++) {
            for (int col = 0; col < GRID_X; col++) {
                int bottomLeft = front[row][col];
                int bottomRight = front[row][col + 1];
                int topLeft = front[row + 1][col];
                int topRight = front[row + 1][col + 1];
                triangle(indexList, bottomRight, bottomLeft, topLeft);
                triangle(indexList, bottomRight, topLeft, topRight);
            }
        }

        // Close the shell along its sides while leaving the anchored back open.
        addQuad(vertexList, indexList, nodeRest,
                new Vec3(hx, -hy, -edgeDepth), new Vec3(hx, hy, -edgeDepth),
                new Vec3(hx, hy, 0), new Vec3(hx, -hy, 0), UVDirection.EAST);
        addQuad(vertexList, indexList, nodeRest,
                new Vec3(-hx, -hy, -edgeDepth), new Vec3(-hx, -hy, 0),
                new Vec3(-hx, hy, 0), new Vec3(-hx, hy, -edgeDepth), UVDirection.WEST);
        addQuad(vertexList, indexList, nodeRest,
                new Vec3(-hx, -hy, -edgeDepth), new Vec3(hx, -hy, -edgeDepth),
                new Vec3(hx, -hy, 0), new Vec3(-hx, -hy, 0), UVDirection.DOWN);
        addQuad(vertexList, indexList, nodeRest,
                new Vec3(-hx, hy, -edgeDepth), new Vec3(-hx, hy, 0),
                new Vec3(hx, hy, 0), new Vec3(hx, hy, -edgeDepth), UVDirection.UP);

        vertices = vertexList.toArray(ModelVertex[]::new);
        indices = indexList.stream().mapToInt(Integer::intValue).toArray();
    }

    private static void addQuad(List<ModelVertex> vertices, List<Integer> indices, Vec3[] nodeRest,
            Vec3 v0, Vec3 v1, Vec3 v2, Vec3 v3, UVDirection direction) {
        int base = addVertex(vertices, nodeRest, v0, 0, 0, direction);
        addVertex(vertices, nodeRest, v1, 1, 0, direction);
        addVertex(vertices, nodeRest, v2, 1, 1, direction);
        addVertex(vertices, nodeRest, v3, 0, 1, direction);
        triangle(indices, base, base + 1, base + 2);
        triangle(indices, base, base + 2, base + 3);
    }

    private static int addVertex(List<ModelVertex> vertices, Vec3[] nodeRest, Vec3 position,
            float u, float v, UVDirection direction) {
        NodeWeighting.Result weights = NodeWeighting.nearest(position, nodeRest, INFLUENCES_PER_VERTEX);
        int index = vertices.size();
        vertices.add(new ModelVertex(position, u, v, direction, weights.influences(), weights.weights()));
        return index;
    }

    private static void triangle(List<Integer> indices, int a, int b, int c) {
        indices.add(a);
        indices.add(b);
        indices.add(c);
    }

    @Override public ModelVertex[] baseVertices() { return vertices; }
    @Override public int[] indices() { return indices; }
    @Override public Identifier id() { return id; }
    @Override public Component displayName() { return Component.translatable(nameKey); }
}
