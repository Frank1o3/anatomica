package com.frank1o3.franklylib.client.gui.style;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;
import org.junit.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public final class AnatomicaUiStylesTest {

    @Test
    public void resolvesAllBundledThemesAndComponentOverrides() throws IOException {
        Map<Identifier, JsonObject> definitions = new HashMap<>();
        addResource(definitions, "franklylib", "default");
        addResource(definitions, "anatomica", "body_studio");
        addResource(definitions, "anatomica", "control");
        addResource(definitions, "anatomica", "accent");
        addResource(definitions, "anatomica", "preview");

        Map<Identifier, FranklyUiStyles.ResolvedTheme> themes =
                FranklyUiStyles.resolveDefinitions(definitions);
        assertTrue(themes.containsKey(id("anatomica", "body_studio")));
        assertTrue(themes.containsKey(id("anatomica", "control")));
        assertTrue(themes.containsKey(id("anatomica", "accent")));
        assertTrue(themes.containsKey(id("anatomica", "preview")));
        assertEquals(9, themes.get(id("anatomica", "body_studio")).style().borderRadius());
        assertEquals(4, themes.get(id("anatomica", "control")).style().borderRadius());
        assertEquals(5, themes.get(id("anatomica", "accent")).style().borderRadius());
        assertEquals(7, themes.get(id("anatomica", "preview")).style().borderRadius());

        FranklyUiStyles.ResolvedTheme control = themes.get(id("anatomica", "control"));
        assertEquals(0xFFFFD7BD, component(control, "button", null,
                FranklyUiStyles.ComponentState.FOCUSED).borderColor());
        assertEquals(0xFFFFD7BD, component(control, "button", "primary",
                FranklyUiStyles.ComponentState.FOCUSED).borderColor());
        assertEquals(0xFFFFD7BD, component(control, "checkbox", null,
                FranklyUiStyles.ComponentState.FOCUSED).borderColor());
        assertEquals(0xFFFFD7BD, component(control, "dropdown", null,
                FranklyUiStyles.ComponentState.EXPANDED).borderColor());
        assertEquals(0xFFFFD7BD, component(control, "input", null,
                FranklyUiStyles.ComponentState.FOCUSED).borderColor());
        assertEquals(0xFFFFD7BD, component(control, "number_input", null,
                FranklyUiStyles.ComponentState.FOCUSED).borderColor());
        assertEquals(0xFFFFB99F, component(control, "slider", null,
                FranklyUiStyles.ComponentState.FOCUSED).accentColor());
        assertEquals(0xE42A3555, component(control, "tab_bar", null,
                FranklyUiStyles.ComponentState.HOVER).hoverBackground());
        assertEquals(0xFFA98AFF, component(control, "tab_bar", null,
                FranklyUiStyles.ComponentState.SELECTED).selectedBackground());
        assertEquals(10, component(themes.get(id("anatomica", "body_studio")),
                "screen", "panel", FranklyUiStyles.ComponentState.IDLE).padding());
        assertEquals(0xFF8269B8, component(themes.get(id("anatomica", "preview")),
                "entity_preview", "panel", FranklyUiStyles.ComponentState.IDLE).borderColor());
    }

    private static FranklyUiStyle component(FranklyUiStyles.ResolvedTheme theme, String component,
            String variant, FranklyUiStyles.ComponentState state) {
        return FranklyUiStyles.resolveComponent(theme, component, variant, state);
    }

    private static void addResource(Map<Identifier, JsonObject> definitions, String namespace, String name)
            throws IOException {
        String path = "/assets/" + namespace + "/ui_styles/" + name + ".json";
        try (InputStream stream = AnatomicaUiStylesTest.class.getResourceAsStream(path)) {
            assertNotNull("Missing bundled UI style resource " + path, stream);
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                definitions.put(id(namespace, name), JsonParser.parseReader(reader).getAsJsonObject());
            }
        }
    }

    private static Identifier id(String namespace, String path) {
        return Identifier.fromNamespaceAndPath(namespace, path);
    }
}
