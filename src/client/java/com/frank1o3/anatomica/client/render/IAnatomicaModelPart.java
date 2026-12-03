package com.frank1o3.anatomica.client.render;

import org.jetbrains.annotations.Nullable;

public interface IAnatomicaModelPart {
    @Nullable BodyShapeAttachment anatomica$owner();
    byte anatomica$role();
    void anatomica$attach(BodyShapeAttachment owner, byte role);
}
