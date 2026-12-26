package com.nstut.openui.api;

import com.nstut.openui.animation.Easing;
import com.nstut.openui.input.EventType;
import com.nstut.openui.theme.ColorScheme;
import com.nstut.openui.theme.ButtonAppearance;
import com.nstut.openui.theme.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.Objects;
import java.util.function.Supplier;

public class ButtonWidget extends UIComponent {

    public enum Variant { PRIMARY, SECONDARY, GHOST, DANGER, SUCCESS, OUTLINE }
    public enum Action { CONFIRM, CANCEL, CLOSE, DESTRUCTIVE, SECONDARY }
    private Action action;
    public Action action() { return action; }
    public Variant getVariant() { return variant; }
    public ButtonWidget action(Action action) {
        this.action = Objects.requireNonNull(action);
        return variant(switch(action) {
            case CONFIRM -> Variant.PRIMARY;
            case DESTRUCTIVE -> Variant.DANGER;
            default -> Variant.SECONDARY;
        });
    }
    public enum Size { SMALL, MEDIUM, LARGE }

    private Supplier<Component> labelSupplier;
    private Variant variant = Variant.SECONDARY;
    private Size size = Size.MEDIUM;
    private boolean active;
    private boolean enabled = true;
    private boolean alignLeft;
    private boolean activeIndicator;
    private int customRadius = -1;
    private int customHeight = -1;
    private Integer customNormalColor;
    private Integer customHoverColor;
    private Integer customTextColor;
    private Runnable onClick;
    private UIComponent content;

    // Time-based animation state
    private float currentHoverProgress;

    public ButtonWidget(String label, int normalColor, int hoverColor, int textColor) {
        this(Component.literal(label != null ? label : ""));
        this.customNormalColor = normalColor;
        this.customHoverColor = hoverColor;
        this.customTextColor = textColor;
    }

    public ButtonWidget(String label) {
        this(Component.literal(label != null ? label : ""));
    }

    public ButtonWidget(Component label) {
        this(() -> label);
    }

    public ButtonWidget(Supplier<Component> labelSupplier) {
        this.labelSupplier = Objects.requireNonNull(labelSupplier);
        focusable(true);
    }

    /** Optional icon/composite content, retaining this button's input and accessibility semantics. */
    public ButtonWidget content(UIComponent child) {
        Objects.requireNonNull(child);
        if(content!=null) removeChild(content);
        addChild(child); content=child; invalidateLayout(); return this;
    }
    @Override public boolean removeChild(UIComponent child) {
        if (!children().contains(child)) return false;
        if (content == child) content = null;
        return super.removeChild(child);
    }
    @Override public void replaceChild(int index, UIComponent replacement) {
        Objects.requireNonNull(replacement);
        if (child(index) == content) content = replacement;
        super.replaceChild(index, replacement);
    }
    @Override public void layout(int x,int y,int width,int height) {
        super.layout(x,y,width,height);
        if(content!=null) content.layout(x+4,y+4,Math.max(0,width-8),Math.max(0,height-8));
    }
    public ButtonWidget onPress(Runnable r) { this.onClick = r; return this; }
    public void setActive(boolean a) { this.active = a; invalidatePaint(); }
    public void setLabel(String label) { setLabel(Component.literal(label != null ? label : "")); }
    public void setLabel(Component label) { this.labelSupplier = () -> label; invalidateLayout(); }
    public void setLabel(Supplier<Component> supplier) { this.labelSupplier = Objects.requireNonNull(supplier); invalidateLayout(); }
    public ButtonWidget alignLeft() { this.alignLeft = true; return this; }
    public ButtonWidget activeIndicator() { this.activeIndicator = true; return this; }
    public float getHoverProgress() { return currentHoverProgress; }
    public ButtonWidget radius(int radius) { this.customRadius = Math.max(0, radius); return this; }
    public ButtonWidget height(int height) { this.customHeight = Math.max(0, height); return this; }
    public ButtonWidget textColor(int color) { this.customTextColor = color; return this; }
    public ButtonWidget enabled(boolean enabled) {
        if (this.enabled == enabled) return this;
        this.enabled = enabled;
        if (!enabled && runtime() != null) runtime().focus().onFocusEligibilityChanged(this);
        invalidatePaint();
        return this;
    }
    public boolean isEnabled() { return enabled; }

    @Override
    public boolean isFocusable() { return enabled && super.isFocusable(); }

    public ButtonWidget size(Size size) { this.size = Objects.requireNonNull(size); invalidateLayout(); return this; }
    public ButtonWidget small() { return size(Size.SMALL); }
    public ButtonWidget medium() { return size(Size.MEDIUM); }
    public ButtonWidget large() { return size(Size.LARGE); }

    public ButtonWidget primary() { return variant(Variant.PRIMARY); }
    public ButtonWidget secondary() { return variant(Variant.SECONDARY); }
    public ButtonWidget ghost() { return variant(Variant.GHOST); }
    public ButtonWidget danger() { return variant(Variant.DANGER); }
    public ButtonWidget success() { return variant(Variant.SUCCESS); }
    public ButtonWidget outline() { return variant(Variant.OUTLINE); }

    public ButtonWidget variant(Variant variant) {
        this.variant = Objects.requireNonNull(variant);
        invalidatePaint();
        return this;
    }

    public void setColors(int normalColor, int hoverColor) {
        this.customNormalColor = normalColor;
        this.customHoverColor = hoverColor;
        invalidatePaint();
    }

    public Component getLabel() {
        return labelSupplier != null ? labelSupplier.get() : Component.empty();
    }

    /**
     * Semantic actions own their label foreground. Resolve translations and
     * siblings to plain text, stripping inline Minecraft formatting codes too.
     * Ordinary buttons retain their caller-provided Component styles.
     */
    public Component renderedLabel() {
        Component label = getLabel();
        return action == null ? label : Component.literal(label.getString()
                .replaceAll("\\u00a7[^\\r\\n]|\\u00a7", ""));
    }

    @Override
    public int preferredWidth(Font font) {
        if(content!=null) return content.preferredWidth(font)+8;
        if (font == null) return 60;
        int basePadding = switch (size) {
            case SMALL -> 8;
            case MEDIUM -> 16;
            case LARGE -> 24;
        };
        int textWidth = 40;
        try {
            textWidth = font.width(renderedLabel());
        } catch (Throwable ignored) {
            textWidth = renderedLabel().getString().length() * 6;
        }
        return Math.max(40, textWidth + basePadding);
    }

    @Override
    public int preferredHeight(Font font) {
        if (customHeight > 0) return customHeight;
        Theme t = theme();
        int baseHeight = switch (size) {
            case SMALL -> t.buttonTheme().heightSm();
            case LARGE -> t.buttonTheme().heightLg();
            case MEDIUM -> t.buttonTheme().heightMd();
        };
        if (renderedLabel().getString().contains("\n")) {
            return 22;
        }
        return baseHeight;
    }

    @Override
    protected void onHoverEnter() {
        super.onHoverEnter();
        if (runtime() != null && enabled && !theme().reducedMotion()) {
            runtime().animations().animateFloat(currentHoverProgress, 1.0F, theme().durations().hoverMs(), Easing.EASE_OUT, v -> {
                currentHoverProgress = v;
                invalidatePaint();
            });
        } else {
            currentHoverProgress = enabled ? 1.0F : 0.0F;
            invalidatePaint();
        }
    }

    @Override
    protected void onHoverLeave() {
        super.onHoverLeave();
        if (runtime() != null && !theme().reducedMotion()) {
            runtime().animations().animateFloat(currentHoverProgress, 0.0F, theme().durations().hoverMs(), Easing.EASE_OUT, v -> {
                currentHoverProgress = v;
                invalidatePaint();
            });
        } else {
            currentHoverProgress = 0.0F;
            invalidatePaint();
        }
    }

    @Override
    public void render(GuiGraphics g, Font font, int mx, int my, float pt) {
        if (!visible) return;
        Theme t = theme();
        ColorScheme colors = t.colors();

        if (t.reducedMotion()) {
            currentHoverProgress = (enabled && isHovered()) ? 1.0F : 0.0F;
        }

        float eased = Easing.EASE_OUT.apply(currentHoverProgress);

        ButtonAppearance.Paint paint = appearance(eased, enabled, isFocused());
        int fillColor = paint.fill(), outline = paint.border();

        int btnRadius = customRadius >= 0 ? customRadius : t.buttonTheme().radius();
        UiRender.roundedOutline(g, x, y, width, height, btnRadius, fillColor, outline);

        // The perimeter carries focus. Compact and multiline labels can occupy y + 2.
        if (active && activeIndicator) {
            UiRender.roundedRect(g, x + 2, y + 3, 2, Math.max(2, height - 6), 1, colors.primary());
        }

        if(content!=null) { content.render(g,font,mx,my,pt); return; }
        Component comp = renderedLabel();
        String str = comp.getString();
        String[] lines = str.split("\n", -1);
        int finalTextColor = paint.text();
        int secondaryTextColor = paint.secondaryText();

        if (lines.length >= 2) {
            int totalTextHeight = font.lineHeight * 2;
            int firstY = y + (height - totalTextHeight) / 2;
            int firstWidth = font.width(lines[0]);
            int secondWidth = font.width(lines[1]);
            int firstX = alignLeft ? x + 8 : x + (width - firstWidth) / 2;
            int secondX = alignLeft ? x + 8 : x + (width - secondWidth) / 2;
            g.drawString(font, lines[0], firstX, firstY, secondaryTextColor, false);
            g.drawString(font, lines[1], secondX, firstY + font.lineHeight, finalTextColor, false);
        } else {
            int tw = font.width(comp);
            // Put the odd spare pixel above the glyphs so compact labels clear the top border.
            int ty = y + (height - font.lineHeight + 1) / 2;
            int tx = alignLeft ? x + (activeIndicator ? 9 : 7) : x + (width - tw) / 2;
            g.drawString(font, comp, tx, ty, finalTextColor, false);
        }
    }

    /** Actual paint resolver used by rendering and reusable UI audits. Hover is 0..1 (eased). */
    public boolean drawsPrimaryLabel() {
        if(content!=null)return false;
        String[] lines=renderedLabel().getString().split("\\n",-1);
        return !(lines.length>=2?lines[1]:lines[0]).isEmpty();
    }
    public boolean drawsSecondaryLabel() {
        if(content!=null)return false;
        String[] lines=renderedLabel().getString().split("\\n",-1);
        return lines.length>=2 && !lines[0].isEmpty();
    }

    public ButtonAppearance.Paint appearance(float eased, boolean enabled, boolean focused) {
        ColorScheme colors = theme().colors();
        int normalCol = customNormalColor != null ? customNormalColor : switch (variant) {
            case PRIMARY -> ButtonAppearance.accentFill(colors, colors.primaryDim());
            case SECONDARY -> colors.surfaceRaised();
            case GHOST -> 0x00000000;
            case DANGER -> colors.dangerDeep();
            case SUCCESS -> colors.successDeep();
            case OUTLINE -> 0x00000000;
        };

        int hoverCol = customHoverColor != null ? customHoverColor : switch (variant) {
            case PRIMARY -> ButtonAppearance.accentFill(colors, colors.primary());
            case SECONDARY -> colors.surfaceVariant();
            case GHOST -> colors.surfaceVariant();
            case DANGER -> ButtonAppearance.accentFill(colors, colors.danger());
            case SUCCESS -> ButtonAppearance.accentFill(colors, colors.success());
            case OUTLINE -> colors.surfaceRaised();
        };

        int textCol = customTextColor != null ? customTextColor : switch (variant) {
            case PRIMARY -> colors.onPrimary();
            case SECONDARY -> colors.onSurface();
            case GHOST -> colors.onSurface();
            case DANGER -> colors.onPrimary();
            case SUCCESS -> colors.onPrimary();
            case OUTLINE -> colors.onSurface();
        };

        int fillColor = active ? hoverCol : UiRender.mix(normalCol, hoverCol, eased);
        if (!enabled) fillColor = UiRender.mix(fillColor, colors.shell(), 0.58F);

        int idle = variant == Variant.OUTLINE ? colors.border() : colors.borderSubtle();
        boolean ghost = variant == Variant.GHOST && action == null && customNormalColor == null;
        if (!ghost) idle = ButtonAppearance.visibleBoundary(colors, idle);
        int outline = idle;
        if (enabled && (focused || active)) {
            // Selection already uses the hover fill. Reserve the focus edge for navigation.
            int focusEdge = ButtonAppearance.visibleBoundary(colors, colors.primary());
            if (focusEdge == idle) focusEdge = ButtonAppearance.visibleBoundary(colors, colors.onSurface());
            int selectedEdge = ButtonAppearance.visibleBoundary(colors, colors.primaryDim());
            outline = focused ? focusEdge : (selectedEdge == focusEdge ? idle : selectedEdge);
        } else if (enabled && eased > 0) {
            int hover = ghost ? colors.borderStrong() : UiRender.mix(idle, colors.onSurface(), 0.42F);
            outline = UiRender.mix(idle, hover, eased);
            if (!ghost) outline = ButtonAppearance.visibleBoundary(colors, outline);
        }

        int finalTextColor = enabled ? textCol : colors.onSurfaceDisabled();
        int secondaryTextColor = enabled ? colors.onSurfaceMuted() : colors.onSurfaceDisabled();
        if (enabled && customTextColor == null) {
            int background = ButtonAppearance.over(fillColor, colors.surface());
            finalTextColor = ButtonAppearance.readableText(background, textCol);
            secondaryTextColor = ButtonAppearance.readableText(background, colors.onSurfaceMuted());
        }
        return new ButtonAppearance.Paint(fillColor, outline, ButtonAppearance.legacyGlyphColor(finalTextColor),
                ButtonAppearance.legacyGlyphColor(secondaryTextColor));
    }

    static int contrastTextColor(int background, int preferred, int alternate) {
        if (((background >>> 24) & 0xFF) < 128) return preferred;
        return contrastRatio(background, alternate) > contrastRatio(background, preferred)
                ? alternate : preferred;
    }

    private static double contrastRatio(int first, int second) {
        double a = relativeLuminance(first);
        double b = relativeLuminance(second);
        return (Math.max(a, b) + 0.05D) / (Math.min(a, b) + 0.05D);
    }

    private static double relativeLuminance(int color) {
        double red = linearChannel((color >>> 16) & 0xFF);
        double green = linearChannel((color >>> 8) & 0xFF);
        double blue = linearChannel(color & 0xFF);
        return 0.2126D * red + 0.7152D * green + 0.0722D * blue;
    }

    private static double linearChannel(int channel) {
        double value = channel / 255.0D;
        return value <= 0.04045D ? value / 12.92D : Math.pow((value + 0.055D) / 1.055D, 2.4D);
    }

    private boolean isEffectivelyVisibleForInput() {
        for (UIComponent cursor = this; cursor != null; cursor = cursor.parent()) {
            if (!cursor.isVisible()) return false;
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        boolean inBounds = isEffectivelyVisibleForInput() && mx >= x && mx < x + width && my >= y && my < y + height;
        if (enabled && btn == 0 && inBounds && onClick != null) {
            onClick.run();
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (enabled && isEffectivelyVisibleForInput() && (key == 257 || key == 32) && onClick != null) {
            onClick.run();
            return true;
        }
        return false;
    }
}
