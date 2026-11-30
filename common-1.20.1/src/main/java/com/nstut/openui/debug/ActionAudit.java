package com.nstut.openui.debug;

import com.nstut.openui.api.ButtonWidget;
import com.nstut.openui.api.UIComponent;
import com.nstut.openui.theme.ButtonAppearance;
import java.util.ArrayList;
import java.util.List;

/** Traverse mounted application or overlay trees and check real button paint resolution. */
public final class ActionAudit {
    private ActionAudit() {}
    public static List<ButtonWidget> buttons(UIComponent root) {
        List<ButtonWidget> result = new ArrayList<>();
        collect(root,result);
        return result;
    }
    private static void collect(UIComponent node,List<ButtonWidget> result) {
        if(!node.isVisible())return;
        if(node instanceof ButtonWidget button)result.add(button);
        for(UIComponent child:node.children())collect(child,result);
    }
    public static List<String> inspect(ButtonWidget button, ButtonVisualAudit.Role expected) {
        List<String> issues=new ArrayList<>();
        var c=button.theme().colors();
        if(expected!=ButtonVisualAudit.Role.CUSTOM) {
            ButtonWidget.Action action=ButtonWidget.Action.valueOf(expected.name());
            ButtonWidget.Variant variant=switch(action) {
                case CONFIRM -> ButtonWidget.Variant.PRIMARY;
                case DESTRUCTIVE -> ButtonWidget.Variant.DANGER;
                default -> ButtonWidget.Variant.SECONDARY;
            };
            if(button.action()!=action || button.getVariant()!=variant)
                issues.add("semantic role/variant mismatch: expected "+action+"/"+variant+
                        ", got "+button.action()+"/"+button.getVariant());
        }
        for(boolean enabled:new boolean[]{true,false})
        for(boolean focused:new boolean[]{false,true})
        for(float hover:new float[]{0,.5f,1})
        for(int background:new int[]{c.shell(),c.surface(),c.surfaceRaised()}) {
            ButtonAppearance.Paint paint=button.appearance(hover,enabled,focused);
            for(String issue:ButtonVisualAudit.inspect(expected,paint,background,enabled,button.drawsPrimaryLabel(),c))
                issues.add("enabled="+enabled+" focus="+focused+" hover="+hover+" "+issue);
            if(enabled && button.drawsSecondaryLabel() && ButtonAppearance.textContrast(paint.secondaryText(),ButtonAppearance.over(paint.fill(),background))<4.5)
                issues.add("secondary label contrast < 4.5");
        }
        return issues;
    }
}
