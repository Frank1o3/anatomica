package com.frank1o3.anatomica.client.model;

import com.frank1o3.anatomica.client.registry.AnatomicaRegistries;
import com.frank1o3.anatomica.config.IBodyConfig;
import com.frank1o3.anatomica.model.IDeformableModel;
import com.frank1o3.anatomica.model.ModelFactory;
import com.frank1o3.franklylib.Vec3;
import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Shared whole-model size transform for rendering and collision proxies. */
public final class BreastModelSizing {

    private static final Map<Identifier, ModelShape> SHAPES = new ConcurrentHashMap<>();

    private BreastModelSizing() { }

    public static Transform forConfig(IBodyConfig config) {
        ModelShape shape = SHAPES.computeIfAbsent(config.modelId(), BreastModelSizing::loadShape);
        return new Transform((0.5f + config.size()) * shape.renderScale(), shape.pivot());
    }

    private static ModelShape loadShape(Identifier id) {
        ModelFactory factory = AnatomicaRegistries.INNER_MODELS.get(id).get().value();
        IDeformableModel model = factory.create();
        return model == null ? new ModelShape(1.0f, Vec3.ZERO)
                : new ModelShape(model.renderScale(), model.sizePivot());
    }

    private record ModelShape(float renderScale, Vec3 pivot) { }

    public record Transform(float scale, Vec3 pivot) {
        public Vec3 apply(float x, float y, float z) {
            return new Vec3(
                    pivot.x() + (x - pivot.x()) * scale,
                    pivot.y() + (y - pivot.y()) * scale,
                    pivot.z() + (z - pivot.z()) * scale);
        }
    }
}
