package com.nstut.openui.debug;

import com.nstut.openui.theme.ButtonAppearance;
import com.nstut.openui.theme.ColorScheme;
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
        if(enabled && hasText && ButtonAppearance.textContrast(paint.text(),fill)<4.5)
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
    /** Check the semantic palette as well as basic visibility. A neutral-looking
     * confirm with a custom fill must not pass merely because it is readable. */
    public static List<String> inspect(Role expected, ButtonAppearance.Paint paint,
                                      int background, boolean enabled, boolean hasText, ColorScheme colors) {
        List<String> issues=inspect(expected,paint,background,enabled,hasText);
        if(!enabled || expected==Role.CUSTOM)return issues;
        int normal, hover;
        switch(expected) {
            case CONFIRM:
                normal=ButtonAppearance.accentFill(colors,colors.primaryDim());
                hover=ButtonAppearance.accentFill(colors,colors.primary());
                break;
            case DESTRUCTIVE:
                normal=colors.dangerDeep();
                hover=ButtonAppearance.accentFill(colors,colors.danger());
                break;
            default:
                normal=colors.surfaceRaised();
                hover=colors.surfaceVariant();
        }
        if(!withinPalette(paint.fill(),normal,hover))
            issues.add("action fill is outside the "+expected+" theme palette");
        return issues;
    }
    private static boolean withinPalette(int actual,int start,int end) {
        if((actual>>>24)!=255)return false;
        // Interpolated RGB segment, allowing only rounding error.
        double dot=0,length=0;
        for(int shift:new int[]{16,8,0}) {
            int a=(start>>>shift)&255, delta=((end>>>shift)&255)-a;
            dot+=(((actual>>>shift)&255)-a)*delta;
            length+=delta*delta;
        }
        double t=length==0?0:Math.max(0,Math.min(1,dot/length));
        for(int shift:new int[]{16,8,0}) {
            int a=(start>>>shift)&255, b=(end>>>shift)&255;
            if(Math.abs(((actual>>>shift)&255)-(a+t*(b-a)))>2)return false;
        }
        return true;
    }

}
