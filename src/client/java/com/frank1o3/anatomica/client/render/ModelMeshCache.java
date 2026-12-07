package com.frank1o3.anatomica.client.render;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.frank1o3.anatomica.model.IDeformableModel;
import com.frank1o3.anatomica.model.ModelVertex;
import com.frank1o3.anatomica.uv.UVDirection;
import com.frank1o3.anatomica.uv.UVLayout;
import com.frank1o3.anatomica.uv.UVQuad;
import com.frank1o3.franklylib.Mesh;
import com.frank1o3.franklylib.MeshVertex;

public final class ModelMeshCache {

    private static final float TEXTURE_WIDTH = 64.0f;
    private static final float SKIN_TEXTURE_HEIGHT = 64.0f;
    private static final float ARMOR_TEXTURE_HEIGHT = 32.0f;

    private static final UVLayout ARMOR_LEFT = new UVLayout(
            new UVQuad(24, 21, 28, 26), // EAST
            new UVQuad(16, 21, 20, 26), // WEST
            new UVQuad(20, 17, 24, 21), // DOWN
            new UVQuad(20, 25, 24, 27), // UP
            new UVQuad(20, 21, 24, 26)  // NORTH / front
    );
    private static final UVLayout ARMOR_RIGHT = new UVLayout(
            new UVQuad(28, 21, 32, 26), // EAST
            new UVQuad(20, 21, 24, 26), // WEST
            new UVQuad(24, 17, 28, 21), // DOWN
            new UVQuad(24, 25, 28, 27), // UP
            new UVQuad(24, 21, 28, 26)  // NORTH / front
    );

    private record Key(IDeformableModel model, UVLayout layout, float textureHeight) {
    }

    private static final Map<Key, Mesh> CACHE = new ConcurrentHashMap<>();

    private ModelMeshCache() {
    }

    public static Mesh get(IDeformableModel model, UVLayout layout) {
        return get(model, layout, 0);
    }

    /** Builds a mesh using the selected side's UV layout and cuboid face orientation. */
    public static Mesh get(IDeformableModel model, UVLayout layout, int breastSide) {
        return CACHE.computeIfAbsent(new Key(model, layout, SKIN_TEXTURE_HEIGHT),
                key -> build(key.model(), key.layout(), key.textureHeight()));
    }

    /** Builds a breast UV mesh for its half of the standard 64x32 armor chest atlas. */
    public static Mesh getArmor(IDeformableModel model, int breastSide) {
        // side < 0 is Anatomica's physical left, whose skin mesh uses the
        // right half of the front atlas because model +X faces that side.
        UVLayout armorLayout = breastSide < 0 ? ARMOR_RIGHT : ARMOR_LEFT;
        return CACHE.computeIfAbsent(new Key(model, armorLayout, ARMOR_TEXTURE_HEIGHT),
                key -> build(key.model(), key.layout(), key.textureHeight()));
    }

    /** Invalidates meshes after client resources have reloaded. */
    public static void clear() {
        CACHE.clear();
    }

    private static Mesh build(IDeformableModel model, UVLayout layout, float textureHeight) {
        ModelVertex[] source = model.baseVertices();
        MeshVertex[] meshVertices = new MeshVertex[source.length];
        for (int i = 0; i < source.length; i++) {
            ModelVertex v = source[i];
            UVDirection dir = v.direction();
            UVQuad quad = (dir != null && layout != null) ? layout.get(dir) : null;
            float u, vv;
            if (quad != null) {
                float qw = quad.x2() - quad.x1();
                float qh = quad.y2() - quad.y1();
                u = (quad.x1() + v.u() * qw) / TEXTURE_WIDTH;
                vv = (quad.y2() - v.v() * qh) / textureHeight;
            } else {
                u = v.u();
                vv = v.v();
            }
            meshVertices[i] = new MeshVertex(v.restPosition(), u, vv);
        }
        // Smooth base-pose normals reduce the faceted look on curved meshes.
        return Mesh.of(meshVertices, model.indices()).withComputedNormals();
    }
}
