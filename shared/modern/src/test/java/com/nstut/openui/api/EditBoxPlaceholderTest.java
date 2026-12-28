package com.nstut.openui.api;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EditBoxPlaceholderTest {
    private static Font font() { return new Font(null) {
        @Override public String plainSubstrByWidth(String value, int width) { return value.substring(0,Math.min(value.length(),Math.max(0,width/6))); }
        @Override public int width(String value) { return value.length()*6; }
    }; }

    @Test void placeholderReturnsOnBlurOnlyWhenEmpty() {
        EditBoxWrapper field = new EditBoxWrapper(new EditBox(font(), 0, 0, 100, 16, Component.empty()) {
            // Native 26.x focus changes access Minecraft, which is absent in headless tests.
            private boolean focused;
            @Override public void setFocused(boolean value) { focused = value; }
            @Override public boolean isFocused() { return focused; }
        });
        assertFalse(field.shouldShowPlaceholder());
        field.setPlaceholder("Auto");
        assertTrue(field.shouldShowPlaceholder());
        field.onFocusGained();
        assertFalse(field.shouldShowPlaceholder());
        field.setValue("42");
        field.onFocusLost();
        assertFalse(field.shouldShowPlaceholder());
        field.onFocusGained();
        field.setValue("");
        assertFalse(field.shouldShowPlaceholder());
        field.onFocusLost();
        assertTrue(field.shouldShowPlaceholder());
        assertEquals("", field.getValue());
    }
}
