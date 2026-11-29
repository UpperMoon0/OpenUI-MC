package com.nstut.openui.theme;

/** Shared, renderer-independent button color contract for every native generation. */
public final class ButtonAppearance {
    private ButtonAppearance() {}
    public record Paint(int fill, int border, int text, int secondaryText) {}
    public static double contrast(int a, int b) {
        double x=luminance(a), y=luminance(b);
        return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);
    }
    public static int over(int color,int background) {
        int alpha=color>>>24, result=0xFF000000;
        for(int shift:new int[]{0,8,16})
            result|=((((color>>>shift)&255)*alpha+((background>>>shift)&255)*(255-alpha)+127)/255)<<shift;
        return result;
    }
    private static double luminance(int color) {
        return .2126*linear((color>>>16)&255)+.7152*linear((color>>>8)&255)+.0722*linear(color&255);
    }
    private static double linear(int channel) {
        double c=channel/255.0;
        return c<=.04045?c/12.92:Math.pow((c+.055)/1.055,2.4);
    }
    public static int readableText(int background,int preferred) {
        if(contrast(background,preferred)>=4.5)return preferred;
        return contrast(background,0xFFFFFFFF)>contrast(background,0xFF000000)?0xFFFFFFFF:0xFF000000;
    }
    public static int visibleBoundary(ColorScheme c,int preferred) {
        if(contrast(over(preferred,c.shell()),c.shell())>=3 &&
           contrast(over(preferred,c.surface()),c.surface())>=3 &&
           contrast(over(preferred,c.surfaceRaised()),c.surfaceRaised())>=3)return preferred;
        return luminance(c.surface()) < .18 ? 0xFF858690 : 0xFF656671;
    }
    public static int accentFill(ColorScheme c,int color) {
        // Retain semantic hue and a readable foreground on bright accent themes.
        if (contrast(color,c.onPrimary())>=4.5)return color;
        int candidate=color;
        for(int i=0;i<16;i++){
            candidate=0xFF000000 | (((candidate>>>16)&255)*9/10<<16)
                      | (((candidate>>>8)&255)*9/10<<8) | ((candidate&255)*9/10);
            if(contrast(candidate,c.onPrimary())>=4.5)return candidate;
        }
        return color;
    }
    /** Semantic surface family; excludes focus/outline colors. */
    public static boolean isRed(int color) {
        int r=(color>>>16)&255,g=(color>>>8)&255,b=color&255;
        return r>=g+20 && r>=b+12;
    }
}
