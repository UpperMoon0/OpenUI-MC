package com.nstut.openui.debug;

import com.nstut.openui.theme.ButtonAppearance;
import com.nstut.openui.theme.ColorScheme;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Small software paint collector for native renderer adapters in headless tests.
 * Coordinates are local to the independently rendered button. No game classes
 * or mocking library dependencies are imposed on consumers.
 */
public final class ButtonRenderProbe {
    private final int width,height,background;
    private final int[] pixels;
    private final List<Integer> textColors=new ArrayList<>();
    private int fills;
    private final boolean legacyFontAlpha;
    public ButtonRenderProbe(int width,int height,int background) {
        this(width,height,background,false);
    }
    /** Use legacyFontAlpha for native Font implementations that normalize alpha 0..3. */
    public ButtonRenderProbe(int width,int height,int background,boolean legacyFontAlpha) {
        this.legacyFontAlpha=legacyFontAlpha;
        if(width<=0 || height<=0)throw new IllegalArgumentException("Empty paint region");
        this.width=width;this.height=height;this.background=background;
        pixels=new int[Math.multiplyExact(width,height)];
        Arrays.fill(pixels,background);
    }
    public void fill(int x0,int y0,int x1,int y1,int color) {
        fills++;
        for(int y=Math.max(0,y0);y<Math.min(height,y1);y++)
            for(int x=Math.max(0,x0);x<Math.min(width,x1);x++) {
                int index=y*width+x;
                pixels[index]=ButtonAppearance.over(color,pixels[index]);
            }
    }
    public void text(int color) { textColors.add(legacyFontAlpha?ButtonAppearance.legacyGlyphColor(color):color); }
    public List<String> inspect(ButtonVisualAudit.Role expected,boolean enabled,boolean hasText,ColorScheme colors) {
        List<String> issues=new ArrayList<>();
        if(fills==0)issues.add("renderer emitted no button surface");
        if(hasText && textColors.isEmpty())issues.add("renderer emitted no label");
        int fill=pixels[(height/2)*width+width/2], border=pixels[width/2];
        int text=textColors.isEmpty()?fill:textColors.get(0);
        issues.addAll(ButtonVisualAudit.inspect(expected,new ButtonAppearance.Paint(fill,border,text,text),
                background,enabled,hasText,colors));
        if(enabled)
            for(int color:textColors)
                if(ButtonAppearance.textContrast(color,fill)<4.5)
                    issues.add("rendered label contrast < 4.5");
        return issues;
    }
}
