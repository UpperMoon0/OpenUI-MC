package com.nstut.openui.api;

import com.nstut.openui.theme.ButtonAppearance;
import com.nstut.openui.theme.ColorScheme;

/** Shared edge resolution for the native and generated button renderers. */
final class ButtonOutline {
    private ButtonOutline() {}

    static int resolve(ColorScheme colors, int idle, boolean ghost, boolean enabled,
                       boolean active, boolean focused, float eased) {
        if (!ghost) idle = ButtonAppearance.visibleBoundary(colors, idle);
        if (!enabled) return idle;
        if (active) {
            int focus = ButtonAppearance.focusBoundary(colors, idle, colors.primary(), colors.onSurface());
            if (focused) return focus;
            // Selection already has the hover fill. Reserve the focus edge for navigation.
            int selected = ButtonAppearance.visibleBoundary(colors, colors.primaryDim());
            return ButtonAppearance.over(selected, colors.surface()) == ButtonAppearance.over(focus, colors.surface())
                    ? idle : selected;
        }

        int edge = idle;
        if (eased > 0) {
            int hover = ghost ? colors.borderStrong() : UiRender.mix(idle, colors.onSurface(), 0.42F);
            edge = UiRender.mix(idle, hover, eased);
            if (!ghost) edge = ButtonAppearance.visibleBoundary(colors, edge);
        }
        if (!focused) return edge;
        // Compare against the current hover frame in case it matches the focus color.
        int focus = ButtonAppearance.focusBoundary(colors, idle, colors.primary(), colors.onSurface());
        return edge == idle ? focus : ButtonAppearance.focusBoundary(colors, edge, focus, colors.onSurface());
    }
}
