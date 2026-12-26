package com.nstut.openui.controls;

import com.nstut.openui.theme.ButtonAppearance;
import com.nstut.openui.theme.Theme;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BadgeContrastTest {
    @Test void everyStatusHasReadableText() {
        for (Theme theme : new Theme[]{Theme.dark(), Theme.light(), Theme.highContrast()}) {
            var colors = theme.colors();
            for (var variant : Badge.Variant.values()) {
                int bg = Badge.background(colors, variant);
                int text = Badge.foreground(colors, variant, bg);
                assertTrue(ButtonAppearance.textContrast(text, ButtonAppearance.over(bg, colors.surface())) >= 4.5);
            }
        }
    }
}
