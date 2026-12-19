package com.frank1o3.anatomica.client.gui.screen;

import org.jetbrains.annotations.Nullable;

import com.frank1o3.anatomica.client.SimdSupport;
import com.frank1o3.anatomica.client.integration.FlexiCollisionBridge;
import com.frank1o3.anatomica.client.physics.SoftbodySolverTuning;
import com.frank1o3.anatomica.client.registry.AnatomicaRegistries;
import com.frank1o3.franklylib.client.gui.BaseFranklyScreen;
import com.frank1o3.franklylib.client.gui.FranklyButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Read-only view of the local solver configuration and optional integrations. */
public final class SolverDiagnosticsScreen extends BaseFranklyScreen {
    private static final int PANEL_WIDTH = 440;
    private static final int PANEL_HEIGHT = 286;
    private static final Identifier PANEL_STYLE = Identifier.fromNamespaceAndPath("anatomica", "body_studio");
    private static final Identifier CONTROL_STYLE = Identifier.fromNamespaceAndPath("anatomica", "control");

    private final Identifier physicsEngineId;
    private final Identifier modelId;
    private final boolean simdAvailable;
    private final boolean flexiCollisionAvailable;

    public SolverDiagnosticsScreen(@Nullable Screen parent, Identifier physicsEngineId, Identifier modelId) {
        super(Component.translatable("screen.anatomica.solver_diagnostics"), parent, PANEL_WIDTH, PANEL_HEIGHT);
        this.physicsEngineId = physicsEngineId;
        this.modelId = modelId;
        this.simdAvailable = SimdSupport.isAvailable() && AnatomicaRegistries.PHYSICS_ENGINES.containsKey(
                Identifier.fromNamespaceAndPath("anatomica", "softbody_simd"));
        this.flexiCollisionAvailable = FlexiCollisionBridge.isCompatible();
        setUiStyle(PANEL_STYLE, "panel");
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(FranklyButton.builder()
                .bounds(panelX() + 24, panelY() + panelHeight - 28, panelWidth - 48, 20)
                .message(Component.translatable("gui.done"))
                .onPress(button -> onClose())
                .style(CONTROL_STYLE)
                .build());
    }

    @Override
    protected void renderPanelContent(GuiGraphicsExtractor graphics, int panelX, int panelY,
            int mouseX, int mouseY, float delta) {
        int x = panelX + 24;
        int y = panelY + 43;
        draw(graphics, x, y, "diagnostic.anatomica.engine", Component.translatable("physics.anatomica." + physicsEngineId.getPath()), 0xFFE4E8F5);
        y += 19;
        draw(graphics, x, y, "diagnostic.anatomica.model", Component.translatable("model.anatomica." + modelId.getPath()), 0xFFE4E8F5);
        y += 19;
        draw(graphics, x, y, "diagnostic.anatomica.simd",
                state(simdAvailable), color(simdAvailable));
        y += 19;
        draw(graphics, x, y, "diagnostic.anatomica.flexicollision",
                state(flexiCollisionAvailable), color(flexiCollisionAvailable));
        y += 19;
        draw(graphics, x, y, "diagnostic.anatomica.integration",
                enabledState(SoftbodySolverTuning.flexiCollisionIntegration()), enabledColor(SoftbodySolverTuning.flexiCollisionIntegration()));
        y += 19;
        draw(graphics, x, y, "diagnostic.anatomica.block_contacts",
                enabledState(SoftbodySolverTuning.worldBlockContacts()), enabledColor(SoftbodySolverTuning.worldBlockContacts()));
        y += 19;
        draw(graphics, x, y, "diagnostic.anatomica.mesh_collisions",
                enabledState(SoftbodySolverTuning.breastMeshCollisions()), enabledColor(SoftbodySolverTuning.breastMeshCollisions()));
        y += 19;
        draw(graphics, x, y, "diagnostic.anatomica.substeps",
                Component.literal(SoftbodySolverTuning.standardSubsteps() + " / " + SoftbodySolverTuning.optimizedSubsteps()), 0xFFE4E8F5);
        y += 19;
        draw(graphics, x, y, "diagnostic.anatomica.constraint_passes",
                Component.literal(Integer.toString(SoftbodySolverTuning.constraintPasses())), 0xFFE4E8F5);
        y += 19;
        draw(graphics, x, y, "diagnostic.anatomica.advanced_tuning",
                Component.literal(String.format(java.util.Locale.ROOT, "%.2f / %.2f",
                        SoftbodySolverTuning.reactivityScale(), SoftbodySolverTuning.adaptationRate())), 0xFFE4E8F5);
        y += 21;
        graphics.text(font, Component.translatable("diagnostic.anatomica.local_only"), x, y, 0xFF9EABD0, false);
    }

    private void draw(GuiGraphicsExtractor graphics, int x, int y, String key, Component value, int color) {
        Component line = Component.translatable(key).append(": ").append(value);
        graphics.text(font, line, x, y, color, false);
    }

    private Component state(boolean enabled) {
        return Component.translatable(enabled ? "diagnostic.anatomica.available" : "diagnostic.anatomica.unavailable");
    }

    private Component enabledState(boolean enabled) {
        return Component.translatable(enabled ? "diagnostic.anatomica.enabled" : "diagnostic.anatomica.disabled");
    }

    private int color(boolean enabled) {
        return enabled ? 0xFF92D7A4 : 0xFFE2A0A0;
    }

    private int enabledColor(boolean enabled) {
        return enabled ? 0xFF92D7A4 : 0xFFB7BBD0;
    }
}
