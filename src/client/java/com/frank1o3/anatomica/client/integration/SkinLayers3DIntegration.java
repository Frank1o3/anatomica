package com.frank1o3.anatomica.client.integration;

import com.frank1o3.anatomica.client.render.BodyShapeAttachment;
import com.frank1o3.anatomica.client.render.IAnatomicaModelPart;
import dev.tr7zw.skinlayers.api.MeshTransformer;
import dev.tr7zw.skinlayers.api.MeshTransformerProvider;
import dev.tr7zw.skinlayers.api.SkinLayersAPI;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Optional bridge for 3D Skin Layers' injected player jacket mesh. */
public final class SkinLayers3DIntegration {
    private SkinLayers3DIntegration() { }

    public static void install() {
        MeshTransformerProvider current = SkinLayersAPI.getMeshTransformerProvider();
        if (current instanceof AnatomicaProvider) return;
        SkinLayersAPI.setupMeshTransformerProvider(new AnatomicaProvider(current));
    }

    private static final class AnatomicaProvider implements MeshTransformerProvider {
        private final MeshTransformerProvider delegate;

        private AnatomicaProvider(MeshTransformerProvider delegate) {
            this.delegate = delegate;
        }

        @Override
        public MeshTransformer prepareTransformer(ModelPart vanillaModel) {
            MeshTransformer original = delegate.prepareTransformer(vanillaModel);
            IAnatomicaModelPart part = (IAnatomicaModelPart) (Object) vanillaModel;
            if (part.anatomica$role() != BodyShapeAttachment.JACKET || part.anatomica$owner() == null) {
                return original;
            }

            BodyShapeAttachment attachment = part.anatomica$owner();
            BodyShapeAttachment.SkinLayerTorsoDeformer deformer = attachment.skinLayerTorsoDeformer();
            if (deformer == null) return original;
            return new MeshTransformer() {
                @Override
                public void transform(Vector3f normal, Vector4f[] vertices) {
                    original.transform(normal, vertices);
                    deformer.transform(normal, vertices);
                }

                @Override
                public void transform(ModelPart.Cube cube) {
                    deformer.reset(cube);
                    original.transform(cube);
                    deformer.transform(cube);
                }
            };
        }
    }
}
