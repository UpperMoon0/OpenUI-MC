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
