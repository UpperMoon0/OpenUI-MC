package com.nstut.openui.runtime;

import com.nstut.openui.api.UIComponent;
import com.nstut.openui.controls.Tooltip;
import com.nstut.openui.input.EventPhase;
import com.nstut.openui.input.EventType;
import com.nstut.openui.input.KeyboardEvent;
import com.nstut.openui.input.PointerEvent;
import com.nstut.openui.input.UiEvent;
import com.nstut.openui.animation.AnimationManager;
import com.nstut.openui.overlay.OverlayHandle;
import com.nstut.openui.overlay.OverlayLayer;
import com.nstut.openui.theme.Theme;
import com.nstut.openui.overlay.OverlayManager;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Objects;
import java.util.ArrayList;
import java.util.List;

public final class UiRuntime implements AutoCloseable {
    private final Font font;
    private final FocusManager focus = new FocusManager();
    private final NativeWidgetManager nativeWidgets;
    private final AnimationManager animations = new AnimationManager();
    private final OverlayManager overlays = new OverlayManager(this);
    private final FrameScheduler frameScheduler = new FrameScheduler();
    private Theme theme;
    private UIComponent root;
    private boolean layoutDirty = true;
    private boolean overlayLayoutDirty = true;
    private boolean paintDirty = true;
    private int x;
    private int y;
    private int width;
    private int height;
    private UIComponent pointerCapture;
    private UIComponent pressedTarget;
    private int pressedButton = -1;
    private long pointerInteractionId;
    private UIComponent tooltipOwner;
    private Tooltip tooltipOverlay;
    private OverlayHandle tooltipHandle;
    private int tooltipMouseX = Integer.MIN_VALUE;
    private int tooltipMouseY = Integer.MIN_VALUE;
    private UIComponent hoverCandidate;
    private long hoverCandidateSinceNanos;
    /** Pointer must rest this long on one owner before its tooltip shows. */
    private static final long TOOLTIP_DWELL_NANOS = 300_000_000L;
    private boolean closed;

    public UiRuntime(Font font, NativeWidgetHost widgetHost) {
        this(font, widgetHost, Theme.dark());
    }

    public UiRuntime(Font font, NativeWidgetHost widgetHost, Theme theme) {
        this.font = Objects.requireNonNull(font);
        this.nativeWidgets = new NativeWidgetManager(Objects.requireNonNull(widgetHost));
        this.theme = Objects.requireNonNull(theme);
        this.focus.setOverlayRoots(this.overlays::components);
    }

    /** Recover from a lost release, Escape, or removal of a captured subtree. */
    public void cancelPointerInteraction() {
        pointerInteractionId++;
        UIComponent captured = pointerCapture, pressed = pressedTarget;
        pointerCapture = null; pressedTarget = null; pressedButton = -1;
        if (captured != null) captured.pointerCancelled();
        if (pressed != null && pressed != captured) pressed.pointerCancelled();
    }

    public void onSubtreeDetaching(UIComponent subtree) {
        if (inside(hoverCandidate, subtree) || inside(tooltipOwner, subtree)) {
            hoverCandidate = null;
            closeTooltip();
        }
        focus.onSubtreeDetaching(subtree);
        if (inside(pointerCapture, subtree) || inside(pressedTarget, subtree)) cancelPointerInteraction();
    }

    private static boolean inside(UIComponent node, UIComponent subtree) {
        for (UIComponent cursor = node; cursor != null; cursor = cursor.parent()) {
            if (cursor == subtree) return true;
        }
        return false;
    }

    public UIComponent root() { return root; }
    public FocusManager focus() { return focus; }
    public NativeWidgetManager nativeWidgets() { return nativeWidgets; }
    public AnimationManager animations() { return animations; }
    public OverlayManager overlays() { return overlays; }
    /** Queues keyed framework work for this runtime's next frame flush. */
    public void scheduleFrame(Object key, Runnable task) {
        if (!closed) frameScheduler.schedule(key, task);
    }
    /** Flushes framework work owned by this runtime. Closed runtimes never execute queued work. */
    public void flushFrameTasks() {
        if (!closed) frameScheduler.flush();
    }
    boolean hasPendingFrameTasks() { return frameScheduler.hasPendingWork(); }
    public boolean hasTextInputFocus() {
        UIComponent focused = focus.focused();
        return focused != null && focused.acceptsTextInput();
    }
    public Theme theme() { return theme; }
    public void theme(Theme theme) {
        Theme next = Objects.requireNonNull(theme);
        if (Objects.equals(this.theme, next)) return;
        this.theme = next;
        requestLayout();
    }

    public void setRoot(UIComponent root) {
        if (this.root == root) return;
        if (this.root != null) this.root.unmount();
        this.root = Objects.requireNonNull(root);
        this.root.mount(this);
        focus.setRoot(root);
        requestLayout();
        nativeWidgets.synchronize(root, overlays.components());
    }

    public void setViewport(int x, int y, int width, int height) {
        if (this.x == x && this.y == y && this.width == width && this.height == height) return;
        this.x = x;
        this.y = y;
        this.width = Math.max(0, width);
        this.height = Math.max(0, height);
        requestLayout();
    }

    public void requestLayout() { layoutDirty = true; overlayLayoutDirty = true; paintDirty = true; }
    /** Invalidates overlay geometry without re-laying out the application root. */
    public void requestOverlayLayout() { overlayLayoutDirty = true; paintDirty = true; }
    public void requestPaint() { paintDirty = true; }
    public boolean isLayoutDirty() { return layoutDirty; }
    public boolean isPaintDirty() { return paintDirty; }

    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (root == null) return;
        animations.tick(System.nanoTime());
        nativeWidgets.synchronize(root, overlays.components());
        if (layoutDirty) {
            root.layoutTree(font, x, y, width, height);
            layoutDirty = false;
        }
        root.preRender(mouseX, mouseY);
        if (overlayLayoutDirty) {
            overlays.layout(font, x, y, width, height);
            overlayLayoutDirty = false;
        }
        updateTooltipTracking(mouseX, mouseY, System.nanoTime());
        if (overlayLayoutDirty) {
            overlays.layout(font, x, y, width, height);
            overlayLayoutDirty = false;
        }
        root.render(graphics, font, mouseX, mouseY, partialTick);
        overlays.render(graphics, font, mouseX, mouseY, partialTick);
        root.markPainted();
        paintDirty = false;
    }

    public void preRender(int mouseX, int mouseY) {
        if (root != null) root.preRender(mouseX, mouseY);
    }

    /**
     * Frame-driven hover tooltip tracking: resolves the deepest component under
     * the pointer, walks up to the nearest owner with an attached tooltip, and
     * shows/moves/hides a single TOOLTIP-layer overlay accordingly. Suppressed
     * during pointer capture; blocking overlays suppress only underlying help.
     */
    // Explicit monotonic timestamp lets regression tests exercise dwell without sleeps.
    void updateTooltipTracking(int mouseX, int mouseY, long nowNanos) {
        UIComponent owner = null;
        if (pressedTarget == null && pointerCapture == null) {
            UIComponent hit = overlays.hitTest(mouseX, mouseY);
            // The topmost overlay owns the pointer even if it has no tooltip.
            // A blocking overlay also owns the area outside its card.
            // A modal's outside-click fallback is not a genuinely hovered component.
            if (hit != null) owner = findTooltipOwner(hit.hitTest(mouseX, mouseY));
            else if (root != null) owner = findTooltipOwner(root.hitTest(mouseX, mouseY));
        }
        if (tooltipHandle != null && !tooltipHandle.isOpen()) closeTooltip();
        if (owner != hoverCandidate) {
            hoverCandidate = owner;
            hoverCandidateSinceNanos = nowNanos;
            closeTooltip();
        }
        boolean dwellElapsed = owner == null
                || nowNanos - hoverCandidateSinceNanos >= TOOLTIP_DWELL_NANOS;
        if (dwellElapsed && owner != tooltipOwner) {
            if (owner != null) {
                tooltipOverlay = new Tooltip(owner.tooltip());
                tooltipHandle = overlays.show(OverlayLayer.TOOLTIP, tooltipOverlay);
                tooltipOwner = owner;
                tooltipMouseX = Integer.MIN_VALUE;
                tooltipMouseY = Integer.MIN_VALUE;
            }
        }
        if (tooltipOverlay != null && (mouseX != tooltipMouseX || mouseY != tooltipMouseY)) {
            // Tooltip.setPosition only records the anchor; overlay relayout is
            // requested here so the root layout stays untouched.
            tooltipOverlay.setPosition(mouseX, mouseY);
            requestOverlayLayout();
            tooltipMouseX = mouseX;
            tooltipMouseY = mouseY;
        }
    }

    /** Walks up from the hit component to the nearest tooltip owner. */
    private UIComponent findTooltipOwner(UIComponent target) {
        for (UIComponent cursor = target; cursor != null; cursor = cursor.parent()) {
            if (cursor.tooltip() != null) return cursor;
        }
        return null;
    }

    private void closeTooltip() {
        if (tooltipHandle != null) tooltipHandle.close();
        tooltipHandle = null;
        tooltipOverlay = null;
        tooltipOwner = null;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (root == null) return false;
        cancelPointerInteraction();
        boolean hasBlocking = overlays.hasBlockingOverlay();
        UIComponent target = inputTarget(mouseX, mouseY, true);
        UIComponent focusTarget = target;
        while (focusTarget != null && !focusTarget.isFocusable()) {
            focusTarget = focusTarget.parent();
        }
        if (focusTarget != null && focusTarget.isFocusable()) focus.requestFocus(focusTarget);
        else if (button == 0) focus.clearFocus();
        if (target == null) return hasBlocking;
        pressedTarget = target;
        pressedButton = button;
        long interaction = pointerInteractionId;
        PointerEvent event = new PointerEvent(EventType.MOUSE_DOWN, target, mouseX, mouseY, button, 0, 0);
        dispatch(event);
        // A listener may remove/rebuild the target or start another press.
        if (interaction != pointerInteractionId || pressedTarget != target) return true;
        if (event.isPointerCaptureRequested()) pointerCapture = event.pointerCaptureTarget();
        boolean handled = false;
        if (!event.isDefaultPrevented() && !event.isPropagationStopped()) {
            handled = bubbleMouseClicked(target, mouseX, mouseY, button);
        }
        if (hasBlocking) handled = true;
        return handled || event.isDefaultPrevented() || event.isPropagationStopped();
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        UIComponent target = inputTarget(mouseX, mouseY, false);
        if (target == null) return false;
        PointerEvent event = new PointerEvent(EventType.SCROLL, target, mouseX, mouseY, -1, 0, delta);
        dispatch(event);
        boolean handled = !event.isDefaultPrevented() && !event.isPropagationStopped() && bubbleMouseScrolled(target, mouseX, mouseY, delta);
        return handled || event.isDefaultPrevented() || event.isPropagationStopped();
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (pressedButton != -1 && button != pressedButton) return false;
        long interaction = pointerInteractionId;
        UIComponent target = pointerCapture != null ? pointerCapture : inputTarget(mouseX, mouseY, false);
        if (target == null) return false;
        PointerEvent event = new PointerEvent(EventType.MOUSE_DRAG, target, mouseX, mouseY, button, dragX, dragY);
        dispatch(event);
        if (interaction != pointerInteractionId) return true;
        if (event.isPointerCaptureRequested()) pointerCapture = event.pointerCaptureTarget();
        boolean handled = !event.isDefaultPrevented() && !event.isPropagationStopped() && target.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        return handled || event.isDefaultPrevented() || event.isPropagationStopped();
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (pressedButton != -1 && button != pressedButton) return false;
        long interaction = pointerInteractionId;
        UIComponent target = pointerCapture != null ? pointerCapture : inputTarget(mouseX, mouseY, false);
        try {
            if (target == null) return false;
            PointerEvent event = new PointerEvent(EventType.MOUSE_UP, target, mouseX, mouseY, button, 0, 0);
            dispatch(event);
            if (interaction != pointerInteractionId) return true;
            boolean handled = !event.isDefaultPrevented() && !event.isPropagationStopped() && target.mouseReleased(mouseX, mouseY, button);
            UIComponent hit = inputTarget(mouseX, mouseY, false);
            if (interaction == pointerInteractionId && pressedTarget != null && pressedTarget == hit) {
                PointerEvent click = new PointerEvent(EventType.CLICK, hit, mouseX, mouseY, button, 0, 0);
                dispatch(click);
                handled |= click.isDefaultPrevented() || click.isPropagationStopped();
            }
            return handled || event.isDefaultPrevented() || event.isPropagationStopped();
        } finally {
            // Listeners can suppress or interrupt the default release handler.
            // Clear the component's press state as well as runtime capture.
            if (interaction == pointerInteractionId) cancelPointerInteraction();
        }
    }

    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == 256 && (pointerCapture != null || pressedTarget != null)) {
            cancelPointerInteraction();
            return true;
        }
        if (key == 256 && overlays.closeTopDismissable()) return true;
        if (key == 258) return (modifiers & 1) != 0 ? focus.focusPrevious() : focus.focusNext();
        UIComponent target = keyTarget();
        if (target == null) return false;
        KeyboardEvent event = new KeyboardEvent(EventType.KEY_DOWN, target, key, scanCode, modifiers, '\0');
        dispatch(event);
        return !event.isDefaultPrevented() && target.keyPressed(key, scanCode, modifiers)
                || event.isDefaultPrevented() || event.isPropagationStopped();
    }

    public boolean keyReleased(int key, int scanCode, int modifiers) {
        UIComponent target = keyTarget();
        if (target == null) return false;
        KeyboardEvent event = new KeyboardEvent(EventType.KEY_UP, target, key, scanCode, modifiers, '\0');
        dispatch(event);
        return !event.isDefaultPrevented() && target.keyReleased(key, scanCode, modifiers)
                || event.isDefaultPrevented() || event.isPropagationStopped();
    }

    public boolean charTyped(char character, int modifiers) {
        return charTyped((int) character, modifiers);
    }

    public boolean charTyped(int codePoint, int modifiers) {
        if (!Character.isValidCodePoint(codePoint) || (codePoint >= 0xD800 && codePoint <= 0xDFFF)) return false;
        // Typed characters are text input: only a focused text-owning component
        // receives them. Screen-level shortcuts should use KEY_DOWN instead.
        UIComponent target = focus.focused();
        if (target == null) return false;
        KeyboardEvent event = new KeyboardEvent(EventType.CHAR_TYPED, target, 0, 0, modifiers, codePoint);
        dispatch(event);
        return !event.isDefaultPrevented() && target.charTyped(codePoint, modifiers)
                || event.isDefaultPrevented() || event.isPropagationStopped();
    }

    /**
     * Resolves the component that owns the keyboard. Unfocused keys fall back
     * to the root for screen-level shortcuts, but while a blocking overlay is
     * open the keyboard scope stays inside that overlay: an unfocused overlay
     * component is targeted instead of the underlying root, so hidden global
     * shortcuts cannot fire behind a dialog.
     */
    private UIComponent keyTarget() {
        UIComponent focused = focus.focused();
        UIComponent blocking = overlays.topBlockingComponent();
        if (blocking != null) {
            if (focused != null && isInside(focused, blocking)) return focused;
            return blocking;
        }
        return focused != null ? focused : root;
    }

    private static boolean isInside(UIComponent component, UIComponent ancestor) {
        for (UIComponent cursor = component; cursor != null; cursor = cursor.parent()) {
            if (cursor == ancestor) return true;
        }
        return false;
    }

    public void dispatch(UiEvent event) {
        List<UIComponent> path = new ArrayList<>();
        UIComponent cursor = event.target();
        while (cursor != null) { path.add(0, cursor); cursor = cursor.parent(); }
        for (int i = 0; i < path.size() - 1 && !event.isPropagationStopped(); i++) {
            UIComponent component = path.get(i);
            event.route(component, EventPhase.CAPTURE);
            component.dispatchEvent(event, EventPhase.CAPTURE);
        }
        if (!event.isPropagationStopped()) {
            event.route(event.target(), EventPhase.TARGET);
            event.target().dispatchEvent(event, EventPhase.TARGET);
        }
        for (int i = path.size() - 2; i >= 0 && !event.isPropagationStopped(); i--) {
            UIComponent component = path.get(i);
            event.route(component, EventPhase.BUBBLE);
            component.dispatchEvent(event, EventPhase.BUBBLE);
        }
    }

    private UIComponent inputTarget(double mouseX, double mouseY, boolean dismissOutsideOverlays) {
        if (root != null && (layoutDirty || overlayLayoutDirty)) {
            if (layoutDirty) {
                root.layoutTree(font, x, y, width, height);
                layoutDirty = false;
            }
            if (overlayLayoutDirty) {
                overlays.layout(font, x, y, width, height);
                overlayLayoutDirty = false;
            }
        }
        UIComponent overlayTarget = dismissOutsideOverlays
                ? overlays.hitTestForMouseDown((int) mouseX, (int) mouseY)
                : overlays.hitTest((int) mouseX, (int) mouseY);
        return overlayTarget != null ? overlayTarget : root == null ? null : root.hitTest((int) mouseX, (int) mouseY);
    }

    /**
     * Walk target → parent bubbling mouseClicked() until a component returns true.
     * This ensures composite controls (Card, VirtualList, Table rows, etc.) whose
     * behaviour lives in mouseClicked() are not silently bypassed when the hit-test
     * returns a leaf descendant.
     */
    private boolean bubbleMouseClicked(UIComponent from, double mx, double my, int button) {
        UIComponent cursor = from;
        while (cursor != null) {
            if (cursor.mouseClicked(mx, my, button)) return true;
            cursor = cursor.parent();
        }
        return false;
    }

    /**
     * Walk target → parent bubbling mouseScrolled() until a component returns true.
     * This ensures scroll containers (VirtualList, ScrollPane) receive scroll events
     * when the pointer is over one of their children.
     */
    private boolean bubbleMouseScrolled(UIComponent from, double mx, double my, double delta) {
        UIComponent cursor = from;
        while (cursor != null) {
            if (cursor.mouseScrolled(mx, my, delta)) return true;
            cursor = cursor.parent();
        }
        return false;
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        try {
            closeTooltip();
            nativeWidgets.close();
            animations.close();
            overlays.close();
            focus.clearFocus();
            cancelPointerInteraction();
            if (root != null) root.dispose();
            root = null;
        } finally {
            frameScheduler.clear();
        }
    }

}
