package com.nstut.openui.api;

import net.minecraft.client.gui.Font;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EditBoxPlaceholderTest {
    private static Font font() { return new Font(null, false) {
        @Override public String plainSubstrByWidth(String value, int width) { return value.substring(0,Math.min(value.length(),Math.max(0,width/6))); }
        @Override public int width(String value) { return value.length()*6; }
    }; }

    @Test void placeholderReturnsOnBlurOnlyWhenEmpty() {
        EditBoxWrapper field = new EditBoxWrapper(32, 0, 0, font());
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
