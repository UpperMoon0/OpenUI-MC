# OpenUI MC

OpenUI MC is a client-side, declarative, and reactive UI framework for Minecraft mods. It replaces repeated screen plumbing with composable components, signals, managed focus and input, overlays, animation, themes, and lifecycle-aware native widgets.

It is a developer library: players install it when another mod declares OpenUI MC as a dependency.

## Supported targets

| Minecraft | Loader | Java | Gradle module |
|---|---|---:|---|
| 1.12.2 | Forge | 8 | `forge-1.12.2` (standalone) |
| 1.16.5 | Fabric | 8 | `fabric-1.16.5` (standalone) |
| 1.16.5 | Forge | 8 | `forge-1.16.5` (standalone) |
| 1.20.1 | Fabric | 17 | `fabric-1.20.1` |
| 1.20.1 | Forge | 17 | `forge-1.20.1` |
| 1.21.1 | Fabric | 21 | `fabric-1.21.1` |
| 1.21.1 | NeoForge | 21 | `neoforge-1.21.1` |
| 26.1.2 | NeoForge | 25 | `neoforge-26.1.2` |
| 26.2 | Fabric | 25 | `fabric-26.2` (standalone) |
| 26.2 | NeoForge | 25 | `neoforge-26.2` (standalone) |

The new 1.12.2, 1.16.5 and 26.2 targets use separate native builds. See [toolchains, unreleased dependency pins and acceptance status](docs/REQUESTED_GENERATIONS.md). Existing targets remain unchanged.

## What it provides

- Declarative rows, columns, stacks, padding, clipping, responsive DynamicGrid layouts, VirtualList, and VirtualGrid
- Reactive `Signal`, `Computed`, `Effect`, batching, remembered state, and async state
- Buttons, text fields, checkboxes, switches, sliders, selects, tabs, tables, charts, loading and empty states
- Capture/target/bubble events, focus traversal, pointer capture, drag and drop, and native widget ownership
- Dialogs, popovers, context menus, tooltips, toasts, command palettes, and layered overlays
- Runtime themes, navigation, forms and validation, animation, error boundaries, and a UI inspector
- `UiScreen` and `UiContainerScreen` adapters that own Minecraft lifecycle and input forwarding
- Semantic, no-shadow text and badge rendering with contrast-aware light and dark themes

Semantic action factories include confirm, cancel, close, destructive and secondary buttons. For custom themes and ARGB label overrides, use the button visual audits to check composited glyph contrast (including both rendered lines and native font alpha rules (legacy normalization vs. explicit 26.x alpha)), idle boundaries and semantic palettes. The idle outline fallback chooses the quietest neutral that reaches 3:1 across shell, surface and raised surface. If none qualifies, it maximizes the lowest contrast across those backgrounds. Keyboard focus changes the perimeter so compact labels stay clear. Composite button children require their own content audits.

## Quick start

Released OpenUI artifacts (0.0.17 and later) are available from the public NsTut Maven repository without credentials. Select the exact loader and Minecraft version:

```groovy
repositories {
    maven {
        url = uri("https://nstut.cloud/maven")
        content { includeGroup("com.nstut") }
    }
}
```

Then depend on the artifact matching the exact loader and Minecraft version. For example:

```groovy
dependencies {
    modImplementation "com.nstut:openui-mc-neoforge-1.21.1:${openui_version}"
}
```

Every target in the table is available as `com.nstut:openui-mc-<module>:<version>`. For example, Forge 1.12.2 uses `openui-mc-forge-1.12.2`, and Fabric 26.2 uses `openui-mc-fabric-26.2`. Set `openui_version` to the release you use. For Forge 1.20.1, wrap the coordinate with `fg.deobf(...)`; for Fabric, use `modImplementation`.

For local OpenUI development only, a composite build can substitute the generic `com.nstut:openui-mc` coordinate with the matching local loader module:

```groovy
// settings.gradle
includeBuild('../OpenUI-MC') {
    dependencySubstitution {
        substitute module('com.nstut:openui-mc') using project(':neoforge-1.21.1')
    }
}
```

Ship the matching OpenUI MC jar with the consuming mod or declare it as a required runtime dependency. See [Getting Started](docs/GETTING_STARTED.md) for the full dependency matrix and integration details.

High-level components own their layout, clipping, and semantic contrast. Custom `UiRender` code remains available when a screen needs exact Minecraft-native rendering; consumers using that escape hatch are responsible for bounds, clipping, contrast, and native slot collision avoidance.

Normal `Ui.text(...)` body text wraps when width-constrained and measures its multi-line height automatically. Use `.nowrap().ellipsis()` for compact one-line labels, or `.nowrap().marquee()` when the full label should remain readable via ping-pong scrolling.

Create a screen by returning one component tree:

```java
public final class SettingsScreen extends UiScreen {
    private final Signal<Boolean> enabled = Signals.of(true);

    public SettingsScreen() {
        super(Component.literal("Settings"));
    }

    @Override
    protected UIComponent buildUI() {
        return Ui.padding(12,
            Ui.column(
                Ui.heading("Settings"),
                Ui.checkbox("Enabled", enabled),
                Ui.button("Done", this::onClose).primary()
            ).gap(8)
        );
    }
}
```

See [Getting Started](docs/GETTING_STARTED.md) for dependency and screen integration, [Framework Guide](docs/FRAMEWORK.md) for architecture and behavior, and [API Reference](docs/API_REFERENCE.md) for the component catalog.

## Version notes

- Minecraft 1.20.1 and 1.21.1 custom rendering receives `GuiGraphics`.
- Minecraft 26.1.2 custom rendering receives `GuiGraphicsExtractor`, uses `Identifier` instead of `ResourceLocation`, and follows Minecraft's extracted render-state model.
- `FadeTransition` is unavailable on 26.1.2 because that renderer has no scoped opacity operation for an arbitrary component subtree. Use `SlideTransition` or `ScaleTransition` there.
- `stopPropagation()` intentionally also suppresses OpenUI's legacy/default-handler bridge. `preventDefault()` suppresses default handling without stopping listeners.

## Building and testing

The Gradle 9.1.0 wrapper supports the Java 25 toolchain required by Minecraft 26.1.2.

```shell
./gradlew clean testAllVersions buildAll
```

Build one target with, for example:

```shell
./gradlew :neoforge-26.1.2:build
```

Output jars are written to each loader module's `build/libs/` directory. Jenkins runs native PR and main acceptance. A signed version-changing main push triggers the protected publisher after all required suites pass: immutable Maven artifacts are verified at the public NsTut repository, followed by CurseForge and GitHub Release assets. Older versions are not automatically mirrored; source-pinned local builds remain supported.

For an unchanged owner PR, the protected Jenkins operator can resume selected native suites from the same signed campaign and deployed control revision. A `consumer-binary-smoke` retry can reuse its verified Maven producers; invalidating a producer also reruns dependent consumers. Selective resume does not publish a release.

## Links

- [CurseForge description](CURSEFORGE.md)
- [Issue tracker](https://github.com/UpperMoon0/OpenUI-MC/issues)
- [Source](https://github.com/UpperMoon0/OpenUI-MC)
- License: MIT

### Forge 1.16.5 (Java 8)

The native Forge 36.2.42 port is an independent build: `cd forge-1.16.5 && ./gradlew build`.
Gradle runs on Java 17 or newer; compilation uses JDK 17 plus Jabel and emits Java 8 bytecode.
Its tests run on Java 8. `tools/legacy_sources.py` derives the core and controls from the modern
source of truth; only Minecraft drawing, screen and widget adapters are handwritten.
Modern consumers retain the existing record-based API and binary compatibility.
Install the matching `openui-mc-forge-1.16.5` jar on the client. Servers do not require OpenUI.

### Consumer profile controls

`TextField.onCommit` submits edited text on blur and allows explicit Enter retries. Validation
remains consumer policy, so incomplete numeric drafts can survive resize. A value normalized
by the commit callback is already submitted and does not commit again on unchanged blur. `ButtonWidget.content`
adds icons or composite content while preserving normal button input/focus. `IconWidget.texture`
accepts source dimensions independent of display size. `Radial` arranges ordinary controls in a
wheel. `ScrollView.scrollOffset/scrollTo` preserve the viewport across screen rebuilds.
