package com.frank1o3.anatomica.client.gui.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import com.frank1o3.anatomica.client.config.AnatomicaConfig;
import com.frank1o3.anatomica.client.config.BodyConfig;
import com.frank1o3.anatomica.client.config.ClientBodyConfigStorage;
import com.frank1o3.anatomica.client.data.EntityBodyData;
import com.frank1o3.anatomica.client.gui.FaceUVPicker;
import com.frank1o3.anatomica.client.model.BreastVolumeScale;
import com.frank1o3.anatomica.client.networking.AnatomicaClientNetworking;
import com.frank1o3.anatomica.client.physics.SoftbodySolverTuning;
import com.frank1o3.anatomica.client.physics.AdvancedSoftbodySolverConfig;
import com.frank1o3.anatomica.client.registry.AnatomicaRegistries;
import com.frank1o3.anatomica.config.IBodyConfig;
import com.frank1o3.anatomica.config.BodyShapePreset;
import com.frank1o3.anatomica.model.ModelFactory;
import com.frank1o3.anatomica.uv.UVDirection;
import com.frank1o3.anatomica.uv.UVLayout;
import com.frank1o3.anatomica.uv.UVQuad;
import com.frank1o3.franklylib.client.gui.BaseFranklyScreen;
import com.frank1o3.franklylib.client.gui.FranklyButton;
import com.frank1o3.franklylib.client.gui.FranklyCheckbox;
import com.frank1o3.franklylib.client.gui.FranklyDropdown;
import com.frank1o3.franklylib.client.gui.FranklyEntityPreviewWidget;
import com.frank1o3.franklylib.client.gui.FranklySlider;
import com.frank1o3.franklylib.client.gui.FranklyTabBar;
import com.frank1o3.franklylib.client.gui.style.FranklyUiStyle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class BodyCustomizationScreen extends BaseFranklyScreen {

    private static final int PANEL_WIDTH = 500;
    private static final int PANEL_HEIGHT = 300;
    private static final int PADDING = 12;
    private static final int NAV_WIDTH = 104;
    private static final int ROW_HEIGHT = 22;
    private static final int SOLVER_ROW_SPACING = 22;
    private static final int PREVIEW_GAP = 12;
    private static final int MAX_PREVIEW_WIDTH = 220;
    private static final Identifier PANEL_STYLE = Identifier.fromNamespaceAndPath("anatomica", "body_studio");
    private static final Identifier CONTROL_STYLE = Identifier.fromNamespaceAndPath("anatomica", "control");
    private static final Identifier ACCENT_STYLE = Identifier.fromNamespaceAndPath("anatomica", "accent");
    private static final Identifier PREVIEW_STYLE = Identifier.fromNamespaceAndPath("anatomica", "preview");
    private static final Identifier HOVER_ANIMATION = Identifier.fromNamespaceAndPath("anatomica", "soft_lift");

    private enum Tab {
        BUST, BODY, HIPS, BUTTOCKS, THIGHS, PHYSICS, SOLVER, MODEL, UV
    }

    private enum Side {
        LEFT(-1, "option.anatomica.side.left"),
        RIGHT(1, "option.anatomica.side.right");

        final int id;
        final String translationKey;

        Side(int id, String translationKey) {
            this.id = id;
            this.translationKey = translationKey;
        }
    }

    private Tab currentTab = Tab.BUST;
    private Side currentUvSide = Side.LEFT;
    private UVDirection currentUvFace = UVDirection.NORTH;
    private IBodyConfig working;
    private FaceUVPicker faceUvPicker;
    public BodyCustomizationScreen(@Nullable Screen parent) {
        super(Component.empty(), parent, preferredPanelWidth(), PANEL_HEIGHT);
        setUiStyle(PANEL_STYLE, "panel");
    }

    private static int preferredPanelWidth() {
        int screenWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        return Math.min(PANEL_WIDTH, Math.max(320, screenWidth - 256));
    }

    @Override
    protected int panelX() {
        return Math.max(8, Math.min(24, (width - panelWidth) / 2));
    }

    private int contentWidth() {
        return panelWidth - PADDING * 2 - NAV_WIDTH - 8;
    }

    @Override
    protected void init() {
        super.init();
        if (working == null) {
            Minecraft client = Minecraft.getInstance();
            working = client.player != null
                    ? ClientBodyConfigStorage.load(client.player.getUUID())
                            .<IBodyConfig>map(BodyConfig::copy)
                            .orElseGet(() -> EntityBodyData.INSTANCE.get(client.player.getUUID()).copy())
                    : new BodyConfig();
        }

        int navX = panelX() + PADDING;
        int navY = panelY() + 42;
        addSectionNavigation(navX, navY);
        int x = navX + NAV_WIDTH + 8;
        int tabY = panelY() + 42;

        addPreviewWidget();

        int y = tabY + 22;
        switch (currentTab) {
            case BUST -> initBustTab(x, y);
            case BODY -> initBodyTab(x, y);
            case HIPS -> initHipsTab(x, y);
            case BUTTOCKS -> initButtocksTab(x, y);
            case THIGHS -> initThighsTab(x, y);
            case PHYSICS -> initPhysicsTab(x, y);
            case SOLVER -> initSolverTab(x, y);
            case MODEL -> initModelTab(x, y);
            case UV -> initUvTab(x, y);
        }
    }

    private void addPreviewWidget() {
        int leftSpace = panelX() - PREVIEW_GAP;
        int rightSpace = width - panelX() - panelWidth - PREVIEW_GAP;
        boolean onLeft = leftSpace > rightSpace;
        int available = Math.max(40, onLeft ? leftSpace : rightSpace);
        int previewWidth = Math.min(MAX_PREVIEW_WIDTH, available);
        int previewHeight = Math.min(360, Math.max(120, height - 32));
        int previewX = onLeft ? panelX() - PREVIEW_GAP - previewWidth : panelX() + panelWidth + PREVIEW_GAP;
        int previewY = (height - previewHeight) / 2;
        addRenderableWidget(FranklyEntityPreviewWidget.builder()
                .bounds(previewX, previewY, previewWidth, previewHeight)
                .previewSize(Math.min(112, previewHeight / 3))
                .entity(() -> Minecraft.getInstance().player)
                .lockedScale(1.0f)
                .style(PREVIEW_STYLE)
                .variant("panel")
                .build());
    }

    private void switchTab(Tab tab) {
        currentTab = tab;
        rebuildWidgets();
    }

    private void addSectionNavigation(int x, int y) {
        for (Tab tab : Tab.values()) {
            addRenderableWidget(FranklyButton.builder()
                    .bounds(x, y, NAV_WIDTH, 20)
                    .message(Component.translatable("tab.anatomica." + tab.name().toLowerCase()))
                    .onPress(button -> switchTab(tab))
                    .style(CONTROL_STYLE)
                    .variant(tab == currentTab ? "selected" : "default")
                    .build());
            y += 22;
        }
    }

    private void initBustTab(int x, int y) {
        int sliderWidth = contentWidth();

        addRenderableWidget(FranklyCheckbox.builder()
                .bounds(x, y, 14, 14)
                .label(Component.translatable("option.anatomica.enable_breasts"))
                .checked(working.breastsEnabled())
                .onToggle(value -> {
                    working.setBreastsEnabled(value);
                    pushToServer();
                })
                .style(CONTROL_STYLE)
                .build());
        y += ROW_HEIGHT;

        addRenderableWidget(sizeSlider(x, y, sliderWidth));
        y += ROW_HEIGHT;
        addRenderableWidget(volumeSlider(x, y, sliderWidth));
        y += ROW_HEIGHT;
        addRenderableWidget(offsetSlider("offset_x", x, y, sliderWidth, working.offsetX(), working::setOffsetX));
        y += ROW_HEIGHT;
        addRenderableWidget(offsetSlider("offset_y", x, y, sliderWidth, working.offsetY(), working::setOffsetY));
        y += ROW_HEIGHT;
        addRenderableWidget(offsetSlider("offset_z", x, y, sliderWidth, working.offsetZ(), working::setOffsetZ));
        y += ROW_HEIGHT;
        addRenderableWidget(spreadSlider(x, y, sliderWidth));
        y += ROW_HEIGHT + 4;
        addRenderableWidget(cleavageSlider(x, y, sliderWidth));
        y += ROW_HEIGHT + 4;

        addRenderableWidget(FranklyCheckbox.builder()
                .bounds(x, y, 14, 14)
                .label(Component.translatable("option.anatomica.show_in_armor"))
                .checked(working.showInArmor())
                .onToggle(value -> {
                    working.setShowInArmor(value);
                    pushToServer();
                })
                .style(CONTROL_STYLE)
                .build());

        addDoneButton();
    }

    private void initPhysicsTab(int x, int y) {
        addRenderableWidget(FranklyCheckbox.builder()
                .bounds(x, y, 14, 14)
                .label(Component.translatable("option.anatomica.physics_enabled"))
                .checked(working.physicsEnabled())
                .onToggle(value -> {
                    working.setPhysicsEnabled(value);
                    pushToServer();
                })
                .style(CONTROL_STYLE)
                .build());
        y += 20;

        addRenderableWidget(FranklyCheckbox.builder()
                .bounds(x, y, 14, 14)
                .label(Component.translatable("option.anatomica.independent_sides"))
                .checked(working.independentSides())
                .onToggle(value -> {
                    working.setIndependentSides(value);
                    pushToServer();
                    rebuildWidgets();
                })
                .style(CONTROL_STYLE)
                .build());
        y += 20;

        addRenderableWidget(FranklyCheckbox.builder()
                .bounds(x, y, 14, 14)
                .label(Component.translatable("option.anatomica.armor_physics_enabled"))
                .checked(working.armorPhysicsEnabled())
                .onToggle(value -> { working.setArmorPhysicsEnabled(value); pushToServer(); })
                .style(CONTROL_STYLE)
                .build());
        y += 24;

        addRenderableWidget(bounceSlider(x, y));
        y += ROW_HEIGHT;
        addRenderableWidget(softnessSlider(x, y));
        y += ROW_HEIGHT;
        addRenderableWidget(tuningSlider("motion_response", x, y, 0.0, 2.0,
                working.motionResponse(), working::setMotionResponse));
        y += ROW_HEIGHT;
        addRenderableWidget(tuningSlider("physics_damping", x, y, 0.0, 1.0,
                working.physicsDamping(), working::setPhysicsDamping));
        y += ROW_HEIGHT;
        addRenderableWidget(tuningSlider("sag_strength", x, y, 0.0, 1.0,
                working.sagStrength(), working::setSagStrength));

        addDoneButton();
    }

    private void initSolverTab(int x, int y) {
        addRenderableWidget(FranklyCheckbox.builder()
                .bounds(x, y, 14, 14)
                .label(Component.translatable("option.anatomica.solver_flexicollision_integration"))
                .checked(SoftbodySolverTuning.flexiCollisionIntegration())
                .onToggle(value -> {
                    SoftbodySolverTuning.setFlexiCollisionIntegration(value);
                    SoftbodySolverTuning.save();
                    AnatomicaClientNetworking.sendFlexiCollisionIntegrationState();
                })
                .style(CONTROL_STYLE)
                .build());
        y += SOLVER_ROW_SPACING;
        addRenderableWidget(FranklyCheckbox.builder()
                .bounds(x, y, 14, 14)
                .label(Component.translatable("option.anatomica.solver_world_block_contacts"))
                .checked(SoftbodySolverTuning.worldBlockContacts())
                .onToggle(value -> {
                    SoftbodySolverTuning.setWorldBlockContacts(value);
                    SoftbodySolverTuning.save();
                })
                .style(CONTROL_STYLE)
                .build());
        y += SOLVER_ROW_SPACING;
        addRenderableWidget(FranklyCheckbox.builder()
                .bounds(x, y, 14, 14)
                .label(Component.translatable("option.anatomica.solver_movement_colliders"))
                .checked(SoftbodySolverTuning.breastMeshCollisions())
                .onToggle(value -> {
                    SoftbodySolverTuning.setBreastMeshCollisions(value);
                    SoftbodySolverTuning.save();
                })
                .style(CONTROL_STYLE)
                .build());
        y += SOLVER_ROW_SPACING;
        addRenderableWidget(solverSlider("solver_standard_substeps", x, y,
                SoftbodySolverTuning.standardSubsteps(), SoftbodySolverTuning.MIN_SUBSTEPS,
                SoftbodySolverTuning.MAX_SUBSTEPS, AdvancedSoftbodySolverConfig.PHYSICS_ITERATIONS,
                SoftbodySolverTuning::setStandardSubsteps));
        y += SOLVER_ROW_SPACING;
        addRenderableWidget(solverSlider("solver_optimized_substeps", x, y,
                SoftbodySolverTuning.optimizedSubsteps(), SoftbodySolverTuning.MIN_SUBSTEPS,
                SoftbodySolverTuning.MAX_SUBSTEPS, AdvancedSoftbodySolverConfig.OPTIMIZED_PHYSICS_ITERATIONS,
                SoftbodySolverTuning::setOptimizedSubsteps));
        y += SOLVER_ROW_SPACING;
        addRenderableWidget(solverSlider("solver_constraint_passes", x, y,
                SoftbodySolverTuning.constraintPasses(), SoftbodySolverTuning.MIN_CONSTRAINT_PASSES,
                SoftbodySolverTuning.MAX_CONSTRAINT_PASSES, 1, SoftbodySolverTuning::setConstraintPasses));
        y += SOLVER_ROW_SPACING;
        addRenderableWidget(solverFloatSlider("solver_reactivity_scale", x, y,
                SoftbodySolverTuning.reactivityScale(), SoftbodySolverTuning.MIN_REACTIVITY_SCALE,
                SoftbodySolverTuning.MAX_REACTIVITY_SCALE, AdvancedSoftbodySolverConfig.REACTIVITY_SCALE,
                SoftbodySolverTuning::setReactivityScale));
        y += SOLVER_ROW_SPACING;
        addRenderableWidget(solverFloatSlider("solver_adaptation_rate", x, y,
                SoftbodySolverTuning.adaptationRate(), SoftbodySolverTuning.MIN_ADAPTATION_RATE,
                SoftbodySolverTuning.MAX_ADAPTATION_RATE, AdvancedSoftbodySolverConfig.ADAPTATION_RATE,
                SoftbodySolverTuning::setAdaptationRate));
        addRenderableWidget(FranklyButton.builder()
                .bounds(x, panelY() + PANEL_HEIGHT - 52, contentWidth(), 20)
                .message(Component.translatable("button.anatomica.solver_diagnostics"))
                .onPress(button -> Minecraft.getInstance().gui.setScreen(
                        new SolverDiagnosticsScreen(this, working.physicsEngineId(), working.modelId())))
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build());
        addDoneButton();
    }

    private FranklySlider solverSlider(String key, int x, int y, int initial, int min, int max, int resetValue,
            java.util.function.IntConsumer setter) {
        return FranklySlider.builder()
                .bounds(x, y, contentWidth(), 20)
                .range(min, max)
                .step(1)
                .initialValue(initial)
                .resetValue(resetValue)
                .label(Component.translatable("option.anatomica." + key))
                .tooltip(Component.translatable("tooltip.anatomica." + key))
                .formatterString(value -> Integer.toString(value.intValue()))
                .onValueChanged(value -> setter.accept(value.intValue()))
                .onValueCommitted(value -> {
                    setter.accept(value.intValue());
                    SoftbodySolverTuning.save();
                })
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build();
    }

    private FranklySlider solverFloatSlider(String key, int x, int y, float initial, float min, float max,
            float resetValue,
            Consumer<Float> setter) {
        return FranklySlider.builder()
                .bounds(x, y, contentWidth(), 20)
                .range(min, max)
                .step(0.01)
                .initialValue(initial)
                .resetValue(resetValue)
                .label(Component.translatable("option.anatomica." + key))
                .tooltip(Component.translatable("tooltip.anatomica." + key))
                .formatterString(value -> String.format(java.util.Locale.ROOT, "%.2f", value))
                .onValueChanged(value -> setter.accept(value.floatValue()))
                .onValueCommitted(value -> {
                    setter.accept(value.floatValue());
                    SoftbodySolverTuning.save();
                })
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build();
    }

    private void initBodyTab(int x, int y) {
        addRenderableWidget(FranklyCheckbox.builder()
                .bounds(x, y, 14, 14)
                .label(Component.translatable("option.anatomica.body_shape_enabled"))
                .checked(working.bodyShapeEnabled())
                .onToggle(value -> { working.setBodyShapeEnabled(value); pushToServer(); rebuildWidgets(); })
                .style(CONTROL_STYLE)
                .build());
        y += 24;
        addRenderableWidget(shapeSlider("waist", x, y, working.waist(), 1.0f, working::setWaist));
        addDoneButton();
    }

    private void initHipsTab(int x, int y) {
        addRenderableWidget(FranklyDropdown.<BodyShapePreset>builder()
                .bounds(x, y, contentWidth(), 20)
                .options(List.of(BodyShapePreset.values()))
                .current(working.bodyShapePreset())
                .labelMapper(preset -> Component.translatable(preset.translationKey()))
                .onSelect(preset -> {
                    previewChange(() -> working.setBodyShapePreset(preset));
                    pushToServer();
                    rebuildWidgets();
                })
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build());
        y += 26;
        addRenderableWidget(shapeSlider("hips", x, y, working.hips(), working.bodyShapePreset().maxHips(), working::setHips)); y += ROW_HEIGHT;
        addRenderableWidget(hipCurveSlider(x, y)); y += ROW_HEIGHT;
        addDoneButton();
    }

    private void initButtocksTab(int x, int y) {
        addRenderableWidget(shapeSlider("seat_depth", x, y, working.seatDepth(), working.bodyShapePreset().maxSeatDepth(), working::setSeatDepth));
        addDoneButton();
    }

    private void initThighsTab(int x, int y) {
        addRenderableWidget(shapeSlider("thigh_shape", x, y, working.thighShape(), 2.2f, working::setThighShape));
        addDoneButton();
    }

    private void initModelTab(int x, int y) {
        List<Identifier> engineIds = new ArrayList<>();
        AnatomicaRegistries.PHYSICS_ENGINES.keySet().forEach(engineIds::add);

        addRenderableWidget(FranklyDropdown.<Identifier>builder()
                .bounds(x, y, contentWidth(), 20)
                .options(engineIds)
                .current(working.physicsEngineId())
                .labelMapper(id -> Component.literal(id.getPath()))
                .onSelect(id -> {
                    working.setPhysicsEngineId(id);
                    pushToServer();
                })
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build());
        y += 26;

        List<Identifier> modelIds = new ArrayList<>();
        AnatomicaRegistries.INNER_MODELS.keySet().forEach(modelIds::add);

        addRenderableWidget(FranklyDropdown.<Identifier>builder()
                .bounds(x, y, contentWidth(), 20)
                .options(modelIds)
                .current(working.modelId())
                .labelMapper(this::modelDisplayName)
                .onSelect(id -> {
                    working.setModelId(id);
                    pushToServer();
                })
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build());
        y += 26;

        addDoneButton();
    }

    private FranklySlider shapeSlider(String key, int x, int y, float initial, float max,
            java.util.function.Consumer<Float> setter) {
        return FranklySlider.builder()
                .bounds(x, y, contentWidth(), 20)
                .range(0.0, max)
                .step(0.01)
                .initialValue(initial)
                .label(Component.translatable("option.anatomica." + key))
                .tooltip(Component.translatable("tooltip.anatomica." + key))
                .formatterString(v -> String.format("%.0f%%", v * 100.0))
                .onValueChanged(v -> previewChange(() -> setter.accept((float) (double) v)))
                .onValueCommitted(v -> pushToServer())
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build();
    }

    private FranklySlider hipCurveSlider(int x, int y) {
        return FranklySlider.builder()
                .bounds(x, y, contentWidth(), 20)
                .range(0.0, 1.0)
                .step(0.01)
                .initialValue(working.hipCurveStart())
                .label(Component.translatable("option.anatomica.hip_curve_start"))
                .tooltip(Component.translatable("tooltip.anatomica.hip_curve_start"))
                .formatterString(v -> String.format("%.1f px", 6.0 + v * 4.0))
                .onValueChanged(v -> previewChange(() -> working.setHipCurveStart((float) (double) v)))
                .onValueCommitted(v -> pushToServer())
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build();
    }

    private FranklySlider tuningSlider(String key, int x, int y, double min, double max,
            float initial, Consumer<Float> setter) {
        return FranklySlider.builder()
                .bounds(x, y, contentWidth(), 20)
                .range(min, max)
                .step(0.01)
                .initialValue(initial)
                .label(Component.translatable("option.anatomica." + key))
                .tooltip(Component.translatable("tooltip.anatomica." + key))
                .formatterString(v -> String.format("%.0f%%", v * 100.0))
                .onValueChanged(v -> previewChange(() -> setter.accept((float) (double) v)))
                .onValueCommitted(v -> pushToServer())
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build();
    }

    private Component modelDisplayName(Identifier id) {
        ModelFactory factory = AnatomicaRegistries.INNER_MODELS.get(id).get().value();
        return factory != null ? factory.create().displayName() : Component.literal(id.getPath());
    }

    private void initUvTab(int x, int y) {
        int pickerSize = Math.min(140, contentWidth() / 2 - 8);
        int rightX = x + pickerSize + 12;
        int rightWidth = contentWidth() - pickerSize - 12;

        if (working.independentSides()) {
            addRenderableWidget(FranklyTabBar.<Side>builder()
                    .bounds(x, y, pickerSize, 16)
                    .tabs(List.of(Side.LEFT, Side.RIGHT))
                    .labelMapper(side -> Component.translatable(side.translationKey))
                    .current(currentUvSide)
                    .onSelect(side -> {
                        currentUvSide = side;
                        rebuildWidgets();
                    })
                    .style(CONTROL_STYLE)
                    .build());
            y += 18;
        }

        UVLayout currentLayout = currentUvSide == Side.LEFT ? working.leftUvLayout() : working.rightUvLayout();

        Consumer<UVLayout> commitUv = layout -> {
            if (currentUvSide == Side.LEFT) {
                working.setLeftUvLayout(layout);
                if (!working.independentSides()) {
                    working.setRightUvLayout(layout.copy());
                }
            } else {
                working.setRightUvLayout(layout);
            }
            pushToServer();
            if (faceUvPicker != null) {
                faceUvPicker.updateLayout(layout);
            }
        };

        Consumer<UVDirection> onSelectFace = face -> {
            currentUvFace = face;
            rebuildWidgets();
        };

        faceUvPicker = new FaceUVPicker(x, y, pickerSize, currentUvSide.id, currentLayout, commitUv, onSelectFace)
                .style(PREVIEW_STYLE);
        faceUvPicker.setSelectedDirectionSilently(currentUvFace);
        addRenderableWidget(faceUvPicker);

        // Right column: Face selection & Quad sliders
        int ry = panelY() + 42;

        addRenderableWidget(FranklyTabBar.<UVDirection>builder()
                .bounds(rightX, ry, rightWidth, 16)
                .tabs(List.of(UVDirection.NORTH, UVDirection.WEST, UVDirection.EAST, UVDirection.DOWN, UVDirection.UP))
                .labelMapper(dir -> Component.literal(dir.getShortName()))
                .current(currentUvFace)
                .onSelect(dir -> {
                    currentUvFace = dir;
                    if (faceUvPicker != null) {
                        faceUvPicker.setSelectedDirection(dir);
                    }
                    rebuildWidgets();
                })
                .style(CONTROL_STYLE)
                .build());
        ry += 20;

        UVQuad selectedQuad = currentLayout.get(currentUvFace);
        if (selectedQuad == null) {
            selectedQuad = new UVQuad(0, 0, 16, 16);
        }

        UVQuad finalQuad = selectedQuad;
        addRenderableWidget(uvCoordSlider("X1", rightX, ry, rightWidth, finalQuad.x1(), v -> {
            UVLayout updated = currentLayout.copy();
            updated.put(currentUvFace, finalQuad.withX1(v));
            commitUv.accept(updated);
        }));
        ry += 18;

        addRenderableWidget(uvCoordSlider("Y1", rightX, ry, rightWidth, finalQuad.y1(), v -> {
            UVLayout updated = currentLayout.copy();
            updated.put(currentUvFace, finalQuad.withY1(v));
            commitUv.accept(updated);
        }));
        ry += 18;

        addRenderableWidget(uvCoordSlider("X2", rightX, ry, rightWidth, finalQuad.x2(), v -> {
            UVLayout updated = currentLayout.copy();
            updated.put(currentUvFace, finalQuad.withX2(v));
            commitUv.accept(updated);
        }));
        ry += 18;

        addRenderableWidget(uvCoordSlider("Y2", rightX, ry, rightWidth, finalQuad.y2(), v -> {
            UVLayout updated = currentLayout.copy();
            updated.put(currentUvFace, finalQuad.withY2(v));
            commitUv.accept(updated);
        }));
        ry += 22;

        addRenderableWidget(FranklyButton.builder()
                .bounds(rightX, ry, rightWidth, 18)
                .message(Component.translatable("option.anatomica.reset_uv"))
                .onPress(btn -> {
                    UVLayout defaultLayout = currentUvSide == Side.LEFT ? UVLayout.DEFAULT_LEFT
                            : UVLayout.DEFAULT_RIGHT;
                    commitUv.accept(defaultLayout.copy());
                    rebuildWidgets();
                })
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build());

        addDoneButton();
    }

    private void addDoneButton() {
        int x = panelX() + PADDING + NAV_WIDTH + 8;
        int y = panelY() + PANEL_HEIGHT - 24;
        int width = contentWidth();
        int resetWidth = Math.min(92, Math.max(72, width / 3));
        addRenderableWidget(FranklyButton.builder()
                .bounds(x, y, resetWidth, 20)
                .message(Component.translatable("button.anatomica.reset_section"))
                .onPress(btn -> resetCurrentSection())
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build());
        addRenderableWidget(FranklyButton.builder()
                .bounds(x + resetWidth + 6, y, width - resetWidth - 6, 20)
                .message(Component.translatable("gui.done"))
                .onPress(btn -> onClose())
                .style(ACCENT_STYLE)
                .animation(HOVER_ANIMATION)
                .build());
    }

    private void resetCurrentSection() {
        BodyConfig defaults = new BodyConfig();
        switch (currentTab) {
            case BUST -> {
                working.setBreastsEnabled(working.gender() == com.frank1o3.anatomica.config.Gender.FEMALE
                        || defaults.breastsEnabled());
                working.setSize(defaults.size());
                working.setPetite(defaults.petite());
                working.setOffsetX(defaults.offsetX());
                working.setOffsetY(defaults.offsetY());
                working.setOffsetZ(defaults.offsetZ());
                working.setSpread(defaults.spread());
                working.setCleavage(defaults.cleavage());
                working.setShowInArmor(defaults.showInArmor());
            }
            case BODY -> {
                working.setBodyShapeEnabled(defaults.bodyShapeEnabled());
                working.setWaist(defaults.waist());
            }
            case HIPS -> {
                working.setBodyShapePreset(defaults.bodyShapePreset());
                working.setHips(defaults.hips());
                working.setHipCurveStart(defaults.hipCurveStart());
            }
            case BUTTOCKS -> working.setSeatDepth(defaults.seatDepth());
            case THIGHS -> working.setThighShape(defaults.thighShape());
            case PHYSICS -> {
                working.setPhysicsEnabled(defaults.physicsEnabled());
                working.setIndependentSides(defaults.independentSides());
                working.setArmorPhysicsEnabled(defaults.armorPhysicsEnabled());
                working.setBounceStrength(defaults.bounceStrength());
                working.setSoftness(defaults.softness());
                working.setMotionResponse(defaults.motionResponse());
                working.setPhysicsDamping(defaults.physicsDamping());
                working.setSagStrength(defaults.sagStrength());
            }
            case SOLVER -> {
                SoftbodySolverTuning.resetToDefaults();
                AnatomicaClientNetworking.sendFlexiCollisionIntegrationState();
            }
            case MODEL -> {
                working.setPhysicsEngineId(AnatomicaConfig.PHYSICS_ENGINE_ID.defaultValue());
                working.setModelId(AnatomicaConfig.MODEL_ID.defaultValue());
            }
            case UV -> {
                working.setLeftUvLayout(defaults.leftUvLayout());
                working.setRightUvLayout(defaults.rightUvLayout());
            }
        }
        if (currentTab != Tab.SOLVER) pushToServer();
        rebuildWidgets();
    }

    private FranklySlider sizeSlider(int x, int y, int width) {
        return FranklySlider.builder()
                .bounds(x, y, width, 20)
                .range(AnatomicaConfig.SIZE.min(), AnatomicaConfig.SIZE.max())
                .step(0.01)
                .initialValue(working.size())
                .label(Component.translatable("option.anatomica.size"))
                .tooltip(Component.translatable("tooltip.anatomica.size"))
                .formatterString(v -> String.format("%.0f%%", v * 100.0))
                .onValueChanged(v -> previewChange(() -> working.setSize((float) (double) v)))
                .onValueCommitted(v -> pushToServer())
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build();
    }

    private FranklySlider volumeSlider(int x, int y, int width) {
        return FranklySlider.builder()
                .bounds(x, y, width, 20)
                .range(AnatomicaConfig.PETITE.min(), AnatomicaConfig.PETITE.max())
                .step(0.01)
                .initialValue(working.petite())
                .label(Component.translatable("option.anatomica.volume"))
                .tooltip(Component.translatable("tooltip.anatomica.volume"))
                .formatterString(
                        v -> String.format("%.0f%%", BreastVolumeScale.depthScale((float) (double) v) * 100.0))
                .onValueChanged(v -> previewChange(() -> working.setPetite((float) (double) v)))
                .onValueCommitted(v -> pushToServer())
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build();
    }

    private FranklySlider offsetSlider(String key, int x, int y, int width, float initial,
            java.util.function.Consumer<Float> setter) {
        return FranklySlider.builder()
                .bounds(x, y, width, 20)
                .range(-0.5, 0.5)
                .step(0.01)
                .initialValue(initial)
                .label(Component.translatable("option.anatomica." + key))
                .tooltip(Component.translatable("tooltip.anatomica." + key))
                .formatterString(v -> String.format("%.2f", v))
                .onValueChanged(v -> previewChange(() -> setter.accept((float) (double) v)))
                .onValueCommitted(v -> pushToServer())
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build();
    }

    private FranklySlider spreadSlider(int x, int y, int width) {
        return FranklySlider.builder()
                .bounds(x, y, width, 20)
                .range(AnatomicaConfig.SPREAD.min(), AnatomicaConfig.SPREAD.max())
                .step(0.001)
                .initialValue(working.spread())
                .label(Component.translatable("option.anatomica.spread"))
                .tooltip(Component.translatable("tooltip.anatomica.spread"))
                .formatterString(v -> String.format("%+.3f", v))
                .onValueChanged(v -> previewChange(() -> working.setSpread((float) (double) v)))
                .onValueCommitted(v -> pushToServer())
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build();
    }

    private FranklySlider cleavageSlider(int x, int y, int width) {
        return FranklySlider.builder()
                .bounds(x, y, width, 20)
                .range(AnatomicaConfig.CLEAVAGE.min(), AnatomicaConfig.CLEAVAGE.max())
                .step(0.001)
                .initialValue(working.cleavage())
                .label(Component.translatable("option.anatomica.cleavage"))
                .tooltip(Component.translatable("tooltip.anatomica.cleavage"))
                .formatterString(v -> String.format("%.3f", v))
                .onValueChanged(v -> previewChange(() -> working.setCleavage((float) (double) v)))
                .onValueCommitted(v -> pushToServer())
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build();
    }

    private FranklySlider bounceSlider(int x, int y) {
        return FranklySlider.builder()
                .bounds(x, y, contentWidth(), 20)
                .range(0.0, 1.0)
                .step(0.01)
                .initialValue(working.bounceStrength())
                .label(Component.translatable("option.anatomica.bounce_strength"))
                .tooltip(Component.translatable("tooltip.anatomica.bounce_strength"))
                .formatterString(v -> String.format("%.0f%%", v * 100.0))
                .onValueChanged(v -> previewChange(() -> working.setBounceStrength((float) (double) v)))
                .onValueCommitted(v -> pushToServer())
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build();
    }

    private FranklySlider softnessSlider(int x, int y) {
        return FranklySlider.builder()
                .bounds(x, y, contentWidth(), 20)
                .range(0.0, 1.0)
                .step(0.01)
                .initialValue(working.softness())
                .label(Component.translatable("option.anatomica.softness"))
                .tooltip(Component.translatable("tooltip.anatomica.softness"))
                .formatterString(v -> String.format("%.0f%%", v * 100.0))
                .onValueChanged(v -> previewChange(() -> working.setSoftness((float) (double) v)))
                .onValueCommitted(v -> pushToServer())
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build();
    }

    private FranklySlider uvCoordSlider(String label, int x, int y, int width, int initial, Consumer<Integer> setter) {
        return FranklySlider.builder()
                .bounds(x, y, width, 16)
                .range(0, 64)
                .step(1)
                .initialValue(initial)
                .label(Component.literal(label))
                .tooltip(Component.translatable("tooltip.anatomica.uv_coordinate"))
                .formatterString(v -> String.format("%d px", (int) Math.round(v)))
                .onValueChanged(v -> previewChange(() -> setter.accept((int) Math.round(v))))
                .onValueCommitted(v -> pushToServer())
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build();
    }

    private void pushToServer() {
        AnatomicaClientNetworking.sendLocalConfig(working);
    }

    private void previewChange(Runnable change) {
        change.run();
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && working instanceof BodyConfig bodyConfig) {
            EntityBodyData.INSTANCE.put(client.player.getUUID(), bodyConfig);
        }
    }

    @Override
    public void onClose() {
        pushToServer();
        super.onClose();
    }

    @Override
    protected void renderPanelContent(GuiGraphicsExtractor graphics, int panelX, int panelY,
            int mouseX, int mouseY, float delta) {
        // A quiet header band gives the screen a clear visual hierarchy without
        // competing with the player preview or the UV editor.
        FranklyUiStyle.drawRoundedRect(graphics, panelX + 8, panelY + 7, panelWidth - 16, 29,
                0x99131A31, 6);
        graphics.fill(panelX + 18, panelY + 15, panelX + 52, panelY + 17, 0xFFB98AFF);
        graphics.fill(panelX + 56, panelY + 15, panelX + 72, panelY + 17, 0xFF688EDC);
        graphics.text(font, Component.literal("Anatomica"), panelX + 84, panelY + 11, 0xFFFFFFFF, false);
        Component tab = Component.translatable("tab.anatomica." + currentTab.name().toLowerCase());
        graphics.text(font, tab, panelX + panelWidth - 18 - font.width(tab), panelY + 11, 0xFF8EA7FF, false);
    }
}
