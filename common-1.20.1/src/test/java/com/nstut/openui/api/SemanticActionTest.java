package com.nstut.openui.api;

import com.nstut.openui.controls.Dialog;
import com.nstut.openui.debug.ActionAudit;
import com.nstut.openui.debug.ButtonVisualAudit.Role;
import com.nstut.openui.runtime.UiRuntime;
import com.nstut.openui.runtime.NativeWidgetHost;
import com.nstut.openui.theme.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SemanticActionTest {
    @Test void focusSeparatesCompositedColorsOnEveryBackground() {
        int black = 0xFF000000, white = 0xFFFFFFFF;
        var base = Theme.dark();
        var button = Ui.button("Loop", () -> {}).secondary();
        for (int primary : new int[]{0x80FFFFFF, 0xFFFEFEFE}) {
            int border = primary == 0x80FFFFFF ? 0xFF808080 : white;
            var colors = new com.nstut.openui.theme.ColorScheme(black, black, 0xFF202020, 0xFF111111,
                    black, border, border, primary, primary, white, white, white, black, white, white);
            button.theme(new Theme(colors, base.spacing(), base.radii(), base.durations(), true));
            for (boolean selected : new boolean[]{false, true}) {
                button.setActive(selected);
                for (float hover : new float[]{0, 0.99f, 1}) {
                    int idle = button.appearance(hover, true, false).border();
                    int focus = button.appearance(hover, true, true).border();
                    for (int bg : new int[]{colors.shell(), colors.surface(), colors.surfaceRaised()}) {
                        int before = com.nstut.openui.theme.ButtonAppearance.over(idle, bg);
                        int after = com.nstut.openui.theme.ButtonAppearance.over(focus, bg);
                        assertTrue(Math.abs((before & 255) - (after & 255)) >= 40);
                    }
                }
            }
        }
    }


    @Test void focusSurvivesHoverCollisionAndMixedBackgrounds() {
        int black = 0xFF000000, white = 0xFFFFFFFF;
        var base = Theme.dark();
        var button = Ui.button("Loop", () -> {}).secondary();
        for (var colors : new com.nstut.openui.theme.ColorScheme[]{
                new com.nstut.openui.theme.ColorScheme(black, black, white, white, white,
                        black, black, black, black, black, black, black, white, black, black),
                new com.nstut.openui.theme.ColorScheme(black, black, black, black, black,
                        0xFF666666, white, 0xFFA6A6A6, white, white, white, white, black, white, white)}) {
            button.theme(new Theme(colors, base.spacing(), base.radii(), base.durations(), true));
            for (int frame = 0; frame <= 10; frame++) {
                float hover = frame / 10f;
                int focus = button.appearance(hover, true, true).border();
                assertNotEquals(button.appearance(hover, true, false).border(), focus);
                for (int bg : new int[]{colors.shell(), colors.surface(), colors.surfaceRaised()})
                    assertTrue(com.nstut.openui.theme.ButtonAppearance.contrast(focus, bg) >= 3);
            }
        }
    }


    @Test void monochromeFocusSurvivesIdenticalThemeRoles() {
        int black = 0xFF000000, white = 0xFFFFFFFF;
        var colors = new com.nstut.openui.theme.ColorScheme(black, black, black, black, black,
                white, white, white, white, white, white, white, black, white, white);
        var base = Theme.dark();
        var button = Ui.button("Loop", () -> {}).secondary();
        button.theme(new Theme(colors, base.spacing(), base.radii(), base.durations(), true));
        for (boolean active : new boolean[]{false, true}) {
            button.setActive(active);
            for (int hover = 0; hover <= 1; hover++) {
                int focus = button.appearance(hover, true, true).border();
                assertNotEquals(button.appearance(hover, true, false).border(), focus);
                assertTrue(com.nstut.openui.theme.ButtonAppearance.contrast(focus, black) >= 3);
            }
        }
    }

    @Test void focusRemainsVisibleOnSelectedButtons() {
        for (Theme theme : new Theme[]{Theme.dark(), Theme.light(), Theme.highContrast()}) {
            var button = Ui.button("Loop", () -> {}).secondary().small();
            button.theme(theme);
            button.setActive(true);
            assertNotEquals(button.appearance(1, true, false).border(), button.appearance(1, true, true).border());
            assertEquals(button.appearance(0, false, false), button.appearance(0, false, true));
        }
    }

    @Test void compactButtonUsesQuietIdleEdgeAndSeparateHoverAndFocus() {
        for (Theme theme : new Theme[]{Theme.dark(), Theme.light()}) {
            for (ButtonWidget.Action action : ButtonWidget.Action.values()) {
                var button = Ui.button("2.0x", () -> {}).action(action).small();
                button.theme(theme);
                var idle = button.appearance(0, true, false);
                var hover = button.appearance(1, true, false);
                var focus = button.appearance(0, true, true);
                assertNotEquals(0xFFFFFFFF, idle.border());
                assertNotEquals(0xFF000000, idle.border());
                assertNotEquals(idle.border(), hover.border());
                assertNotEquals(hover.border(), focus.border());
                assertNotEquals(idle.border(), focus.border());
                assertEquals(focus.border(), button.appearance(1, true, true).border());
                assertEquals(idle.border(), button.appearance(1, false, false).border());
                for (int surface : new int[]{theme.colors().shell(), theme.colors().surface(), theme.colors().surfaceRaised()})
                    assertTrue(com.nstut.openui.theme.ButtonAppearance.contrast(idle.border(), surface) >= 3);
            }
        }
        var accessible = Ui.button("Apply", () -> {}).secondary();
        accessible.theme(Theme.highContrast());
        assertEquals(0xFFFFFFFF, accessible.appearance(0, true, false).border());
    }

    @Test void stockActionsAndRealDialogsHaveVisibleSemanticPaint() {
        for (Theme theme : new Theme[]{Theme.dark(), Theme.light(), Theme.highContrast()}) {
            for (var role : new Role[]{Role.CONFIRM,Role.CANCEL,Role.CLOSE,Role.DESTRUCTIVE,Role.SECONDARY}) {
                var button=Ui.button("Action",()->{}).action(ButtonWidget.Action.valueOf(role.name()));
                button.theme(theme);
                assertEquals(java.util.Collections.emptyList(),ActionAudit.inspect(button,role),role.toString());
            }
            try (var runtime=new UiRuntime(new Font(null,false),new NativeWidgetHost(){
                public void add(AbstractWidget widget){}
                public void remove(AbstractWidget widget){}
            })) {
                runtime.theme(theme);
                runtime.setViewport(0,0,320,240);
                Dialog.confirm(runtime.overlays(),"Confirm","Proceed?",()->{},()->{});
                var buttons=ActionAudit.buttons(runtime.overlays().components().get(0));
                assertEquals(2,buttons.size());
                assertEquals(java.util.Collections.emptyList(),ActionAudit.inspect(buttons.get(0),Role.CANCEL));
                assertEquals(java.util.Collections.emptyList(),ActionAudit.inspect(buttons.get(1),Role.CONFIRM));
            }
        }
    }
    @Test void semanticLabelsCannotOverrideResolvedForeground() {
        var source=net.minecraft.network.chat.Component.literal("Confirm")
                .withStyle(net.minecraft.ChatFormatting.BLACK)
                .append(net.minecraft.network.chat.Component.literal(" nested")
                        .withStyle(net.minecraft.ChatFormatting.RED))
                .append(net.minecraft.network.chat.Component.literal(" §0inline§r"));
        var button=Ui.confirmButton(()->source,()->{});
        button.theme(Theme.dark());
        assertEquals(net.minecraft.network.chat.Component.literal("Confirm nested inline"),button.renderedLabel());
        assertSame(source,button.getLabel());
        assertEquals(net.minecraft.ChatFormatting.BLACK.getColor().intValue(),source.getStyle().getColor().getValue());
        assertTrue(ActionAudit.inspect(button,Role.CONFIRM).isEmpty());
        button.setLabel(net.minecraft.network.chat.Component.literal("§0\n§0"));
        assertFalse(button.drawsPrimaryLabel());
        assertFalse(button.drawsSecondaryLabel());
        button.setLabel(source);
        button.textColor(0x40FFFFFF);
        assertTrue(ActionAudit.inspect(button,Role.CONFIRM).stream().anyMatch(s->s.contains("label contrast")));
        var ordinary=Ui.button(source,()->{});
        assertSame(source,ordinary.renderedLabel());
    }
    @Test void rejectsTranslucentGlyphsAndChecksCustomBoundaries() {
        var paint=new com.nstut.openui.theme.ButtonAppearance.Paint(0xFF000000,0xFFFFFFFF,0x40FFFFFF,0x40FFFFFF);
        assertTrue(com.nstut.openui.debug.ButtonVisualAudit.inspect(Role.CUSTOM,paint,0xFF000000,true,true)
                .stream().anyMatch(s->s.contains("label contrast")));
        var probe=new com.nstut.openui.debug.ButtonRenderProbe(20,10,0xFF000000);
        probe.fill(0,0,20,10,0xFF000000);
        probe.text(0xFFFFFFFF); probe.text(0x40FFFFFF);
        assertTrue(probe.inspect(Role.CUSTOM,true,true,Theme.dark().colors()).stream().anyMatch(s->s.contains("rendered label contrast")));
        var colors=new com.nstut.openui.theme.ColorScheme(0,0xFF858690,0xFF858690,0xFF858690,0,
                0xFF858690,0xFF858690,0xFF858690,0xFF858690,0,0,0,0xFFFFFFFF,0xFFFFFFFF,0xFFFFFFFF);
        int border=com.nstut.openui.theme.ButtonAppearance.visibleBoundary(colors,0xFF858690);
        assertTrue(com.nstut.openui.theme.ButtonAppearance.contrast(border,colors.surface())>=3);
        assertEquals(1.0,com.nstut.openui.theme.ButtonAppearance.textContrast(0x00FFFFFF,0xFF000000),0.001);
        assertEquals(21.0,com.nstut.openui.theme.ButtonAppearance.textContrast(
                com.nstut.openui.theme.ButtonAppearance.legacyGlyphColor(0x00FFFFFF),0xFF000000),0.001);
        var transparent=Ui.button("Label",()->{}).textColor(0x00FFFFFF);
        assertEquals(0xFFFFFFFF,transparent.appearance(0,true,false).text());
    }
    @Test void rejectsVisibleRedCancelAndInvisibleNeutralAction() {
        var cancel=Ui.cancelButton("Cancel",()->{});
        cancel.theme(Theme.dark());
        cancel.danger();
        assertTrue(ActionAudit.inspect(cancel,Role.CANCEL).stream().anyMatch(s->s.contains("non-destructive action is red")));
        cancel.secondary();cancel.setColors(0,0);
        assertTrue(ActionAudit.inspect(cancel,Role.CANCEL).stream().anyMatch(s->s.contains("no opaque surface")));
        var confirm=Ui.confirmButton("Save",()->{});
        confirm.theme(Theme.light());
        var colors=confirm.theme().colors();
        confirm.setColors(colors.surfaceRaised(),colors.surfaceVariant());
        assertTrue(ActionAudit.inspect(confirm,Role.CONFIRM).stream().anyMatch(s->s.contains("outside the CONFIRM theme palette")));
        var remove=Ui.destructiveButton("Remove",()->{}).secondary();
        assertTrue(ActionAudit.inspect(remove,Role.DESTRUCTIVE).stream().anyMatch(s->s.contains("not red")));
    }
}
