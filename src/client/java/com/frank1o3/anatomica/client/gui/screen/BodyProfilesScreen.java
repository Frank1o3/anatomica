package com.frank1o3.anatomica.client.gui.screen;

import java.util.List;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import com.frank1o3.anatomica.client.config.BodyConfig;
import com.frank1o3.anatomica.client.config.BodyProfileStorage;
import com.frank1o3.franklylib.client.gui.BaseFranklyScreen;
import com.frank1o3.franklylib.client.gui.FranklyButton;
import com.frank1o3.franklylib.client.gui.FranklyDropdown;
import com.frank1o3.franklylib.client.gui.FranklyInputBox;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Save, load, and share named local body customization profiles. */
public final class BodyProfilesScreen extends BaseFranklyScreen {
    private static final int PANEL_WIDTH = 420;
    private static final int PANEL_HEIGHT = 300;
    private static final Identifier PANEL_STYLE = Identifier.fromNamespaceAndPath("anatomica", "body_studio");
    private static final Identifier CONTROL_STYLE = Identifier.fromNamespaceAndPath("anatomica", "control");
    private static final Identifier HOVER_ANIMATION = Identifier.fromNamespaceAndPath("anatomica", "soft_lift");

    private final BodyConfig currentConfig;
    private final Consumer<BodyConfig> applyProfile;
    private List<String> profiles;
    private String profileName = "";
    private String selectedProfile;
    private Component status = Component.empty();

    public BodyProfilesScreen(@Nullable Screen parent, BodyConfig currentConfig, Consumer<BodyConfig> applyProfile) {
        super(Component.translatable("screen.anatomica.body_profiles"), parent, PANEL_WIDTH, PANEL_HEIGHT);
        this.currentConfig = currentConfig.copy();
        this.applyProfile = applyProfile;
        this.profiles = BodyProfileStorage.list();
        this.selectedProfile = profiles.isEmpty() ? null : profiles.getFirst();
        setUiStyle(PANEL_STYLE, "panel");
    }

    @Override
    protected void init() {
        super.init();
        int x = panelX() + 22;
        int width = panelWidth - 44;
        int saveWidth = 84;
        FranklyInputBox nameInput = FranklyInputBox.builder()
                .bounds(x, panelY() + 67, width - saveWidth - 6, 22)
                .initialValue(profileName)
                .maxLength(32)
                .filter(value -> value.isEmpty() || value.matches("[A-Za-z0-9_-]*"))
                .onChanged(value -> profileName = value)
                .style(CONTROL_STYLE)
                .build();
        addRenderableWidget(nameInput);
        addRenderableWidget(FranklyButton.builder()
                .bounds(x + width - saveWidth, panelY() + 67, saveWidth, 22)
                .message(Component.translatable("button.anatomica.profile_save"))
                .onPress(button -> saveProfile())
                .style(CONTROL_STYLE)
                .variant("primary")
                .animation(HOVER_ANIMATION)
                .build());

        if (!profiles.isEmpty()) {
            if (selectedProfile == null || !profiles.contains(selectedProfile)) selectedProfile = profiles.getFirst();
            int loadWidth = 84;
            addRenderableWidget(FranklyDropdown.<String>builder()
                    .bounds(x, panelY() + 119, width - loadWidth - 6, 22)
                    .options(profiles)
                    .current(selectedProfile)
                    .labelMapper(Component::literal)
                    .onSelect(value -> selectedProfile = value)
                    .style(CONTROL_STYLE)
                    .animation(HOVER_ANIMATION)
                    .build());
            addRenderableWidget(FranklyButton.builder()
                    .bounds(x + width - loadWidth, panelY() + 119, loadWidth, 22)
                    .message(Component.translatable("button.anatomica.profile_load"))
                    .onPress(button -> loadProfile())
                    .style(CONTROL_STYLE)
                    .variant("primary")
                    .animation(HOVER_ANIMATION)
                    .build());
        }

        addRenderableWidget(FranklyButton.builder()
                .bounds(x, panelY() + panelHeight - 28, width, 20)
                .message(Component.translatable("gui.done"))
                .onPress(button -> onClose())
                .style(CONTROL_STYLE)
                .animation(HOVER_ANIMATION)
                .build());
    }

    private void saveProfile() {
        String name = profileName.trim();
        if (!BodyProfileStorage.isValidName(name)) {
            status = Component.translatable("message.anatomica.profile_invalid_name");
            return;
        }
        if (BodyProfileStorage.save(name, currentConfig)) {
            profiles = BodyProfileStorage.list();
            selectedProfile = name;
            status = Component.translatable("message.anatomica.profile_saved", name);
            rebuildWidgets();
        } else {
            status = Component.translatable("message.anatomica.profile_save_failed");
        }
    }

    private void loadProfile() {
        if (selectedProfile == null) return;
        BodyProfileStorage.load(selectedProfile).ifPresentOrElse(config -> {
            applyProfile.accept(config);
            onClose();
        }, () -> {
            status = Component.translatable("message.anatomica.profile_load_failed");
            profiles = BodyProfileStorage.list();
            selectedProfile = profiles.isEmpty() ? null : profiles.getFirst();
            rebuildWidgets();
        });
    }

    @Override
    protected void renderPanelContent(GuiGraphicsExtractor graphics, int panelX, int panelY,
            int mouseX, int mouseY, float delta) {
        int x = panelX + 22;
        graphics.text(font, Component.translatable("message.anatomica.profile_share_help"),
                x, panelY + 39, 0xFFB9C7F5, false);
        graphics.text(font, Component.translatable("option.anatomica.profile_name"),
                x, panelY + 54, 0xFFE4E8F5, false);
        graphics.text(font, Component.translatable("option.anatomica.saved_profiles"),
                x, panelY + 103, 0xFFE4E8F5, false);
        if (profiles.isEmpty()) {
            graphics.text(font, Component.translatable("message.anatomica.no_profiles"),
                    x, panelY + 125, 0xFF9EABD0, false);
        }
        graphics.text(font, status, x, panelY + 157, 0xFF92D7A4, false);
    }
}
