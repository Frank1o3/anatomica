package com.frank1o3.anatomica.client.gui.screen;

import java.util.Arrays;

import org.jetbrains.annotations.Nullable;

import com.frank1o3.anatomica.client.config.BodyConfig;
import com.frank1o3.anatomica.client.config.ClientBodyConfigStorage;
import com.frank1o3.anatomica.client.gui.screen.BodyProfilesScreen;
import com.frank1o3.anatomica.client.data.EntityBodyData;
import com.frank1o3.anatomica.client.networking.AnatomicaClientNetworking;
import com.frank1o3.anatomica.config.FemaleHurtSound;
import com.frank1o3.anatomica.config.Gender;
import com.frank1o3.franklylib.client.gui.BaseFranklyScreen;
import com.frank1o3.franklylib.client.gui.FranklyButton;
import com.frank1o3.franklylib.client.gui.FranklyCheckbox;
import com.frank1o3.franklylib.client.gui.FranklyDropdown;
import com.frank1o3.franklylib.client.gui.FranklySlider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Main gender selector and female-only settings entry point. */
public final class CharacterSettingsScreen extends BaseFranklyScreen {
    private static final int PANEL_WIDTH = 420;
    private static final int PANEL_HEIGHT = 330;
    private static final Identifier PANEL_STYLE = Identifier.fromNamespaceAndPath("anatomica", "body_studio");
    private static final Identifier CONTROL_STYLE = Identifier.fromNamespaceAndPath("anatomica", "control");
    private static final Identifier ACCENT_STYLE = Identifier.fromNamespaceAndPath("anatomica", "accent");
    private static final Identifier HOVER_ANIMATION = Identifier.fromNamespaceAndPath("anatomica", "soft_lift");

    private BodyConfig working;
    private boolean reloadAfterBodyScreen;

    public CharacterSettingsScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.anatomica.character_settings"), parent, PANEL_WIDTH, PANEL_HEIGHT);
        setUiStyle(PANEL_STYLE);
    }

    @Override
    protected void init() {
        super.init();
        if (working == null || reloadAfterBodyScreen) {
            working = loadLocalConfig();
            reloadAfterBodyScreen = false;
        }

        int x = panelX() + 28;
        int width = panelWidth - 56;
        int y = panelY() + 50;

        addRenderableWidget(FranklyDropdown.<Gender>builder()
                .bounds(x, y, width, 22)
                .options(Arrays.asList(Gender.values()))
                .current(working.gender())
                .labelMapper(value -> Component.translatable("gender.anatomica." + value.id()))
                .onSelect(value -> {
                    working.setGender(value);
                    saveAndSync();
                    rebuildWidgets();
                })
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build());
        y += 34;

        if (working.gender() == Gender.FEMALE) {
            addRenderableWidget(FranklyButton.builder()
                    .bounds(x, y, width, 22)
                    .message(Component.translatable("button.anatomica.customize_body"))
                    .onPress(button -> {
                        saveAndSync();
                        reloadAfterBodyScreen = true;
                        Minecraft.getInstance().gui.setScreen(new BodyCustomizationScreen(this));
                    })
                    .style(ACCENT_STYLE)
                    .animation(HOVER_ANIMATION)
                    .build());
            y += 30;

            addRenderableWidget(FranklyButton.builder()
                    .bounds(x, y, width, 22)
                    .message(Component.translatable("button.anatomica.body_profiles"))
                    .onPress(button -> {
                        saveAndSync();
                        reloadAfterBodyScreen = true;
                        Minecraft.getInstance().gui.setScreen(new BodyProfilesScreen(this, working, profile -> {
                            working = profile;
                            saveAndSync();
                        }));
                    })
                    .style(CONTROL_STYLE)
                    .animation(HOVER_ANIMATION)
                    .build());
            y += 30;

            addRenderableWidget(FranklyCheckbox.builder()
                    .bounds(x, y, 14, 14)
                    .label(Component.translatable("option.anatomica.female_hurt_sounds"))
                    .checked(working.femaleHurtSoundsEnabled())
                    .onToggle(value -> {
                        working.setFemaleHurtSoundsEnabled(value);
                        saveAndSync();
                        rebuildWidgets();
                    })
                    .style(CONTROL_STYLE)
                    .build());
            y += 22;

            if (working.femaleHurtSoundsEnabled()) {
                addRenderableWidget(soundSlider("female_hurt_sound_volume", x, y, width,
                        working.femaleHurtSoundVolume(), 0f, 1f, working::setFemaleHurtSoundVolume));
                y += 24;
                addRenderableWidget(soundSlider("female_hurt_sound_pitch", x, y, width,
                        working.femaleHurtSoundPitch(), 0.5f, 1.5f, working::setFemaleHurtSoundPitch));
                y += 24;
                addRenderableWidget(FranklyDropdown.<FemaleHurtSound>builder()
                        .bounds(x, y, width, 22)
                        .options(Arrays.asList(FemaleHurtSound.values()))
                        .current(working.femaleHurtSound())
                        .labelMapper(value -> Component.translatable("hurt_sound.anatomica." + value.name().toLowerCase()))
                        .onSelect(value -> {
                            working.setFemaleHurtSound(value);
                            saveAndSync();
                        })
                        .style(CONTROL_STYLE)
                        .animation(HOVER_ANIMATION)
                        .build());
                y += 26;
                addRenderableWidget(FranklyCheckbox.builder()
                        .bounds(x, y, 14, 14)
                        .label(Component.translatable("option.anatomica.overlay_female_hurt_sound"))
                        .checked(working.overlayFemaleHurtSound())
                        .onToggle(value -> {
                            working.setOverlayFemaleHurtSound(value);
                            saveAndSync();
                        })
                        .style(CONTROL_STYLE)
                        .build());
            }
        }

        addRenderableWidget(FranklyButton.builder()
                .bounds(panelX() + panelWidth - 112, panelY() + panelHeight - 32, 88, 20)
                .message(Component.translatable("gui.done"))
                .onPress(button -> onClose())
                .style(CONTROL_STYLE)
                .build());
    }

    private FranklySlider soundSlider(String key, int x, int y, int width, float initial,
            float min, float max, java.util.function.Consumer<Float> setter) {
        return FranklySlider.builder()
                .bounds(x, y, width, 20)
                .range(min, max)
                .step(0.01)
                .initialValue(initial)
                .label(Component.translatable("option.anatomica." + key))
                .tooltip(Component.translatable("tooltip.anatomica." + key))
                .formatterString(value -> String.format("%.2f", value))
                .onValueChanged(value -> {
                    setter.accept(value.floatValue());
                    if (Minecraft.getInstance().player != null) {
                        EntityBodyData.INSTANCE.put(Minecraft.getInstance().player.getUUID(), working);
                    }
                })
                .onValueCommitted(value -> saveAndSync())
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build();
    }

    private BodyConfig loadLocalConfig() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return new BodyConfig();
        }
        return ClientBodyConfigStorage.load(client.player.getUUID())
                .map(BodyConfig::copy)
                .orElseGet(() -> EntityBodyData.INSTANCE.get(client.player.getUUID()).copy());
    }

    private void saveAndSync() {
        AnatomicaClientNetworking.sendLocalConfig(working);
    }

    @Override
    public void onClose() {
        if (reloadAfterBodyScreen) {
            working = loadLocalConfig();
            reloadAfterBodyScreen = false;
        }
        if (working != null) {
            saveAndSync();
        }
        super.onClose();
    }

    @Override
    protected void renderPanelContent(GuiGraphicsExtractor graphics, int panelX, int panelY,
            int mouseX, int mouseY, float delta) {
        graphics.text(font, Component.translatable("option.anatomica.gender"),
                panelX + 28, panelY + 40, 0xFFB9C7F5, false);
    }
}
