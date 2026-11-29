package com.nstut.openui.debug;

import com.nstut.openui.theme.ButtonAppearance;
import java.util.ArrayList;
import java.util.List;

/** Framework-independent paint assertions, also usable by downstream mod tests.
 * The caller supplies the expected semantic role, not a role inferred from translated text.
 */
public final class ButtonVisualAudit {
    private ButtonVisualAudit() {}
    public enum Role { CONFIRM, CANCEL, CLOSE, DESTRUCTIVE, SECONDARY, CUSTOM }
    public static List<String> inspect(Role expected, ButtonAppearance.Paint paint,
                                      int background, boolean enabled, boolean hasText) {
        List<String> issues=new ArrayList<>();
        int fill=ButtonAppearance.over(paint.fill(),background);
        int border=ButtonAppearance.over(paint.border(),background);
        double boundary=Math.max(ButtonAppearance.contrast(fill,background),ButtonAppearance.contrast(border,background));
        if(boundary<3) issues.add("button boundary contrast "+boundary+" < 3");
        if(enabled && hasText && ButtonAppearance.contrast(paint.text(),fill)<4.5)
            issues.add("button label contrast < 4.5");
        if(enabled && expected!=Role.CUSTOM) {
            if((paint.fill()>>>24)!=255) issues.add("semantic action has no opaque surface");
            if(expected==Role.DESTRUCTIVE && !ButtonAppearance.isRed(fill)) issues.add("destructive action is not red");
            if(expected!=Role.DESTRUCTIVE && ButtonAppearance.isRed(fill)) issues.add("non-destructive action is red");
            if(expected==Role.CANCEL || expected==Role.CLOSE || expected==Role.SECONDARY) {
                int r=(fill>>>16)&255,g=(fill>>>8)&255,b=fill&255;
                if(Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b))>24)
                    issues.add("neutral action has chromatic fill");
            }
        }
        return issues;
    }
}
