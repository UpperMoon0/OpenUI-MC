# OpenUI MC API reference

This is a practical catalog of the public framework surface. The canonical signatures remain the Java sources for the selected version module.

## Entry points

- `Ui`: factories for layout and controls.
- `UIComponent`: base class for custom components.
- `UiScreen`: base for ordinary screens.
- `UiContainerScreen<M>`: base for menu-backed screens.
- `UiRuntime`: lifecycle, layout, painting, input, focus, overlays, animation, and native widget ownership.
- `UiTheme` and `Theme`: component sizing constants and runtime semantic styling.

## Layout factories

- `Ui.row(...)` / `HStack`: horizontal layout with gap, alignment, and justification.
- `Ui.column(...)` / `VStack`: vertical layout.
- `Ui.stack(...)` / `Stack`: layered children.
- `Ui.padding(...)`: uniform, axis-based, or `Insets` padding.
- `Ui.positioned(...)`: explicit positioning within a stack.
- `Ui.clip(...)`: nested scissor clipping.
- `Ui.responsive(builder)`: selects content using viewport context.
- `Ui.spacer()`, `Ui.divider()`, and sized/flex constraints.
- `Ui.grid(items, renderer)` / `DynamicGrid`: responsive repeated cards.
- `Ui.list(items, renderer)` / `VirtualList`: virtualized, keyed list rows.
- `Ui.virtualGrid(items, renderer)` / `VirtualGrid`: scrollable, row-virtualized responsive cells. Configure with `.key(...)`, `.minCellWidth(...)`, `.cellHeight(...)`, `.gap(...)`, `.overscanRows(...)`, and inspect/reset with `.columns()`, `.activeCellCount()`, `.scrollOffset()`, and `.resetScroll()`.
- `Ui.card(a, b, c)`: decorates one logical content component; multiple arguments are automatically stacked vertically. Cards, panels, and styled surface boxes use a protected content rectangle for child layout, paint clipping, and descendant hit-testing. Radius-safe geometry uses the same dimension-clamped radius as rendering; Card also reserves its one-pixel focus/selection outline gutter independent of transient state so focus cannot reflow content. These surfaces never become implicit scroll views.
- `Ui.scroll(content)` / `ScrollView`: explicit clipped scrolling for content that must remain reachable inside a bounded height. Pair with `.flex()` inside a column when it should consume the remaining height. Focusable descendants clipped only vertically remain in keyboard traversal/programmatic focus order; moving focus to one schedules a vertical reveal that is applied after fresh child layout. Horizontal intersection with the viewport is still required because ScrollView does not scroll horizontally. This covers pre-layout initial focus and nested ScrollViews without stale-coordinate overshoot, while manual scrolling does not discard or automatically re-reveal an existing valid focus.
- `ScrollList` and `ScrollGrid`: lower-level scrollable collections.

## Content and input controls

- Text: `text`, `heading`, `title`, and signal-bound `SignalText`.
- Actions: `button`, `confirmButton`, `cancelButton`, `closeButton`, `destructiveButton`, `secondaryButton`, and icons from items, textures, glyphs, or custom renderers.
- Fields: `textField`, `checkbox`, `toggle`, `slider`, `select`, and `radio`.
- Navigation/content: `tabs`, `switcher`, `card`, `badge`, and `chip`.
- Data: `table`, `lineChart`, `areaChart`, `barChart`, and `sparkline`.
- State feedback: `progress`, `spinner`, `skeleton`, `loadingOverlay`, `emptyState`, `async`, and `errorBoundary`.
- Floating UI: `tooltip`, `popover`, `contextMenu`, `Dialog`, `Toast`, and `CommandPalette`.
- Drag and drop: `draggable(data, child)` and `dragTarget(type, child)` with acceptance and drop callbacks.

Stable keys are important for retained tables, grids, and lists. When a table signal emits a new item instance for the same logical key, OpenUI recreates that retained cell so updated display data is not stale.

For virtual collections, the same key with an equal item reuses its cell; a changed item recreates it; duplicate keys are safely disambiguated by visible index.

### Semantic actions and paint audits

Use `Ui.confirmButton(label, callback)` for affirmative actions, `cancelButton`/`closeButton` for neutral dismissals, `destructiveButton` for destructive actions, and `secondaryButton` for neutral alternatives. `ButtonWidget.action(Action)` selects the matching visual variant; do not override it with a conflicting variant.

`ActionAudit.inspect(button, ButtonVisualAudit.Role.CONFIRM)` returns a list of issues (empty on success) across enabled/disabled, idle/hover/focus and shell/surface/raised backgrounds. It validates semantic paint and the composited contrast of the actual nonempty primary and secondary label lines. Semantic action labels resolve localized text and siblings to plain text, discarding Component styles and inline section-sign formatting so native glyph colors cannot override the resolved foreground. Ordinary non-semantic buttons retain Component styles; CUSTOM paint audits do not qualify arbitrary styled glyphs. Custom composite content must be audited separately. `ButtonRenderProbe` collects software fills and text colors for lower-level renderer tests; pass its legacy-font flag when probing an older Font path that normalizes alpha 0–3 to opaque. Modern extracted GUI paths preserve explicit alpha. The generic `ButtonVisualAudit.inspect` expects already renderer-resolved paint.

For ordinary and semantic buttons, `ButtonAppearance.visibleBoundary` keeps a compliant theme color or picks the quietest neutral with at least 3:1 contrast across shell, surface and raised surface. If none qualifies, it picks the neutral with the best minimum contrast. Audit custom themes on all three backgrounds.

`ButtonWidget.appearance(eased, enabled, focused)` includes keyboard focus in the perimeter color. Custom renderers should draw the returned border even when the fill is transparent. `ButtonAppearance.focusBoundary(colors, idle, preferred, alternate)` checks the preferred and alternate roles against the unfocused edge on shell, surface and raised surface. It looks for a difference of at least 40 in one composited RGB channel on each background, then tries neutral fallbacks if needed. This is a visual heuristic. A mixed palette can limit the available contrast, so inspect your theme at rest and during hover. Checkboxes use the perimeter for focus and the tick for selection.

`Ui.textField(value).placeholder("Display name")` and `EditBoxWrapper.setPlaceholder` show a muted hint only while the native field is empty and unfocused. The hint never changes the bound value.

`UiRender.roundedRect` paints each covered pixel once, including translucent fills. Badge labels and checkbox ticks resolve text contrast assuming the theme surface beneath the fill. For translucent custom colors on other backgrounds, check the result on the actual panel.

## Reactive state

- `Signal<T>` is readable and writable.
- `ReadableSignal<T>` exposes reads/subscriptions without mutation.
- `Computed<T>` tracks signals read during evaluation.
- `Effect` reruns side effects and must be closed by its owner.
- `Signals.batch` groups writes.
- `SelectionModel<T>` manages single/multiple selection.
- `StateStore.remember` retains keyed state for the lifetime of that `StateStore`. To retain values across component rebuilding, the owner must keep and reuse the same store instance.
- `AsyncValue<T>` models loading, success, and failure.
- `Subscription` is closeable; use `Subscription.EMPTY` for a safe placeholder.

## Forms and formatting

`Form` groups `Field<T>` instances and validators. A field owns its value, validation state, and error result. `Validator` supplies reusable checks, while `ValueFormatter` converts values for display. Keep server validation authoritative even when client forms validate eagerly.

## Events

Events traverse ancestors in capture order, execute target listeners, then bubble upward. Register with `component.onCapture(type, listener)` or `component.on(type, listener)`.

- `PointerEvent`: mouse coordinates, button, drag delta, scroll delta, and pointer capture.
- `KeyboardEvent`: key, scan code, modifiers, and typed character.
- `UiEvent.preventDefault()`: suppresses the compatibility/default handler.
- `UiEvent.stopPropagation()`: stops traversal and, by OpenUI contract, suppresses the compatibility/default handler.
- `UiEvent.capturePointer()`: routes later drag/release to the requesting target; controls should request it only for interactions they actually begin.

## Focus and native widgets

`FocusManager` tracks the focused component, traverses focusable components, and traps focus for modal overlays. After layout, focus eligibility is clip-aware for bounded-surface safety clips: components fully removed by those clips are skipped by traversal, reject direct focus requests, and are cleared before keyboard routing. `ScrollView` is a vertical focus-navigation viewport rather than an invalid-overflow boundary, so descendants above/below the viewport remain eligible and are revealed when newly focused; descendants fully clipped on the horizontal axis remain ineligible. Components laid out to zero width or zero height are likewise ineligible; only components with no established layout bounds yet retain pre-layout focus eligibility. Hover propagation is clip-aware too, so descendants outside ancestor child clips cannot enter or retain hover state. `NativeWidgetManager` mounts, removes, and synchronizes `NativeWidgetOwner` controls through the active `NativeWidgetHost`. A click focuses the nearest focusable ancestor, which allows non-focusable labels/icons inside a button or card. `UiScreen`/`UiContainerScreen` give the runtime first chance to route mouse-down; if vanilla fallback is still needed, registered OpenUI native widgets are temporarily inactive during that fallback so the vanilla child list cannot bypass OpenUI clipping.

`NativeWidgetHost` is implemented by the screen adapter. Consumer screens should not separately add OpenUI-owned widgets to Minecraft.

## Overlays

`OverlayManager.show` mounts a component into an `OverlayLayer` and returns an `OverlayHandle`. The handle closes and unmounts it. Layers include base UI, dropdown/popover, modal, toast, tooltip, and debug content. Blocking overlays participate in input targeting and may trap focus. Overlay roots are rendered independently of the application component ancestry, so dropdowns/popovers/tooltips are not clipped by the bounded surface containing their anchor.

Overlay geometry has its own dirty path. Overlay implementations that change only overlay bounds should call `UiRuntime.requestOverlayLayout()`; `requestLayout()` also invalidates the application root and should be reserved for root-tree or viewport geometry changes.

## Animation and navigation

`AnimationManager` advances time-based `Animation` objects with an `Easing` curve. `SlideTransition` and `ScaleTransition` are cross-version. `FadeTransition` is supported on 1.20.1 and 1.21.1 but explicitly throws on 26.1.2.

`Navigator` manages typed `Route<T>` values with push, replace, and pop operations. Route builders return component trees; application state stays outside the navigator.

## Development diagnostics

`LayoutDiagnostics` is public development API since 0.0.12. Inspector/debug tooling can use `openDebugSession()`, `closeDebugSession()`, and `enabled()` to control/query bounded-overflow diagnostics programmatically. Calls to `openDebugSession()` and `closeDebugSession()` are reference-counted and should be balanced by the owning tool/session; the JVM property `-Dopenui.debug.layout=true` remains enabled independently.

Custom bounded framework surfaces may call `checkBoundedOverflow(parent, child, availableWidth, availableHeight, font)` during layout. It performs the extra natural-height measurement only while diagnostics are enabled, suppresses known scroll/flex constraint-managed subtrees, and emits at most one warning per parent/child identity pair. `warnBoundedOverflow(parent, child, desiredHeight, availableHeight)` is the lower-level form for callers that already measured the child; it applies the same enabled/suppression/dedup rules. Normal application screens do not need either helper—the inspector or JVM property covers the common case.

## Custom component checklist

1. Extend `UIComponent` and implement `render` with the version's GUI rendering type.
2. Override preferred size or layout only when composition cannot express the geometry.
3. Render visible children with `renderChildren` when the component owns a subtree.
4. For a custom bounded visual surface, override `clipsChildrenToBounds()` and the `childClipX/Y/Width/Height()` hooks so the child clip describes the drawable content interior, not the outer shadow/border box. OpenUI also restricts descendant hit-testing to that same rectangle. If the surface is rounded, choose a rectangle fully contained by the rounded inner fill rather than merely the rectangular border inset. Do not use clipping as a substitute for `Ui.scroll(...)` when overflowing content must remain reachable.
5. If overriding `preRender(int mouseX, int mouseY)`, **call `super.preRender(mouseX, mouseY)`** to retain default hover state transitions and child dispatch. An ancestor-clipped child still receives the callback, but pointer eligibility stays clipped. Never rely on invocation alone as proof of visible hover.
6. Use semantic colors from `theme()`.
7. Acquire subscriptions/resources in `onMount()` and release them in `onUnmount()`.
8. Call `invalidatePaint`, `invalidateLayout`, or structural invalidation at the narrowest correct level.
9. Return `true` from a legacy handler only when it actually handled the input.
10. Avoid mutating the tree during rendering.

## Compatibility warning

Do not compile a jar against one OpenUI Minecraft module and run it with another. Minecraft GUI types and method signatures differ between generations even where OpenUI's composition API looks the same.
