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
    /** Older vanilla fonts treat alpha values 0..3 as unspecified/opaque. */
    public static int legacyGlyphColor(int color) {
        return (color>>>24)<=3 ? color|0xFF000000 : color;
    }
    /** Contrast of the resolved (renderer-normalized, if necessary) glyph. */
    public static double textContrast(int color,int background) {
        return contrast(over(color,background),background);
    }
    public static int readableText(int background,int preferred) {
        if(textContrast(preferred,background)>=4.5)return preferred;
        return contrast(background,0xFFFFFFFF)>contrast(background,0xFF000000)?0xFFFFFFFF:0xFF000000;
    }
    public static int visibleBoundary(ColorScheme c,int preferred) {
        if(boundaryContrast(c,preferred)>=3)return preferred;
        // Select a neutral fallback against all three actual backgrounds.
        // Some mixed-lightness palettes cannot satisfy every background with one color.
        return FALLBACKS.computeIfAbsent(c,ButtonAppearance::findBoundary);
    }
    /** Resolve the focus perimeter against the actual idle edge, including theme fallbacks. */
    public static int focusBoundary(ColorScheme c, int idle, int preferred, int alternate) {
        int edge = visibleBoundary(c, preferred);
        if (distinct(c, idle, edge)) return edge;
        edge = visibleBoundary(c, alternate);
        if (distinct(c, idle, edge)) return edge;
        // Monochrome themes may use the same color for every role.
        int neutral = FALLBACKS.computeIfAbsent(c, ButtonAppearance::findBoundary);
        if (distinct(c, idle, neutral)) return neutral;
        int[] options = FOCUS_FALLBACKS.computeIfAbsent(c, ButtonAppearance::focusOptions);
        int best = options[0];
        int separation = -1;
        for (int candidate : options) {
            int distance = separation(c, idle, candidate);
            if (distance > separation) {
                separation = distance;
                best = candidate;
            }
        }
        return best;
    }

    // A one-channel rounding difference is invisible. Allow hue changes such as
    // yellow against white, even when luminance alone barely changes.
    private static boolean distinct(ColorScheme c, int a, int b) {
        return separation(c, a, b) >= 40;
    }
    private static int separation(ColorScheme c, int a, int b) {
        if ((a >>> 24) == 255 && (b >>> 24) == 255) return distance(a, b);
        return Math.min(distance(over(a, c.shell()), over(b, c.shell())),
                Math.min(distance(over(a, c.surface()), over(b, c.surface())),
                        distance(over(a, c.surfaceRaised()), over(b, c.surfaceRaised()))));
    }
    private static int distance(int a, int b) {
        return Math.max(Math.abs((a & 255) - (b & 255)),
                Math.max(Math.abs((a >> 8 & 255) - (b >> 8 & 255)),
                        Math.abs((a >> 16 & 255) - (b >> 16 & 255))));
    }

    private static final java.util.Map<ColorScheme,Integer> FALLBACKS =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final java.util.Map<ColorScheme,int[]> FOCUS_FALLBACKS =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    // Cache eligible grays once per palette. With incompatible backgrounds,
    // retain the best boundary and the best visibly different alternative.
    private static int[] focusOptions(ColorScheme c) {
        int idle = FALLBACKS.computeIfAbsent(c, ButtonAppearance::findBoundary);
        int[] options = new int[256];
        int count = 0, alternate = idle;
        double best = -1;
        for (int i = 0; i <= 255; i++) {
            int candidate = 0xFF000000 | i * 0x010101;
            double minimum = boundaryContrast(c, candidate);
            if (minimum >= 3) options[count++] = candidate;
            if (minimum > best && distinct(c, idle, candidate)) {
                best = minimum;
                alternate = candidate;
            }
        }
        return count < 2 ? new int[]{idle, alternate} : java.util.Arrays.copyOf(options, count);
    }

    private static int findBoundary(ColorScheme c) {
        // Use the quietest compliant neutral, not maximum contrast (white or black).
        // If a mixed palette cannot reach 3:1, retain the best achievable contrast.
        int best=0xFF000000;
        double score=boundaryContrast(c,best);
        for(int i=1;i<=255;i++){
            int candidate=0xFF000000 | i<<16 | i<<8 | i;
            double next=boundaryContrast(c,candidate);
            if (score < 3 ? next > score : next >= 3 && next < score) {
                best=candidate;
                score=next;
            }
        }
        return best;
    }
    private static double boundaryContrast(ColorScheme c,int color) {
        return Math.min(contrast(over(color,c.shell()),c.shell()),
                Math.min(contrast(over(color,c.surface()),c.surface()),
                         contrast(over(color,c.surfaceRaised()),c.surfaceRaised())));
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
