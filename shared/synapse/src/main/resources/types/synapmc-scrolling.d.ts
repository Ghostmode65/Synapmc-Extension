/** A native Draw2D canvas for screens, HUD overlays, and buffered 3D surfaces.
 * World input uses the gameplay crosshair, mouse wheel, and right-button scrollbar dragging.
 */
type SynapMcScrollingCanvas =
    Packages.xyz.wagyourtail.jsmacros.client.api.classes.render.Draw2D |
    Packages.xyz.wagyourtail.jsmacros.client.api.classes.Draw2D |
    Packages.com.jsmacrosce.jsmacros.client.api.classes.render.Draw2D;

type SynapMcScrollButton =
    ReturnType<Packages.xyz.wagyourtail.jsmacros.client.api.sharedinterfaces.IScreen['addButton']> |
    ReturnType<Packages.xyz.wagyourtail.jsmacros.client.api.classes.render.IScreen['addButton']> |
    ReturnType<Packages.com.jsmacrosce.jsmacros.client.api.classes.render.IScreen['addButton']>;
type SynapMcScrollTextInput =
    ReturnType<Packages.xyz.wagyourtail.jsmacros.client.api.sharedinterfaces.IScreen['addTextInput']> |
    ReturnType<Packages.xyz.wagyourtail.jsmacros.client.api.classes.render.IScreen['addTextInput']> |
    ReturnType<Packages.com.jsmacrosce.jsmacros.client.api.classes.render.IScreen['addTextInput']>;
type SynapMcModernScrollWidget<K extends 'addCheckbox' | 'addSlider' | 'addLockButton' | 'addCyclingButton'> =
    ReturnType<Packages.xyz.wagyourtail.jsmacros.client.api.classes.render.IScreen[K]> |
    ReturnType<Packages.com.jsmacrosce.jsmacros.client.api.classes.render.IScreen[K]>;

interface SynapMcScrollingFactories {
    scrollFrameBuilder(): SynapMcScrollingFrameBuilder;
    addScrollingFrame(x: number, y: number, width: number, height: number, color: number, alpha?: number): SynapMcScrollingCanvas;
}
interface SynapMcScrollingFrameBuilder {
    /** Configure the frame used by subsequent builds. */
    getFrame(): SynapMcScrollFrame;
    /** Configure the scrollbar used by subsequent builds. */
    getScrollBar(): SynapMcScrollBar;
    pos(x: number, y: number): this;
    size(width: number, height: number): this;
    color(color: number, alpha: number): this;
    canvasSize(height: number): this;
    scrollColor(color: number, alpha: number): this;
    scrollThickness(width: number): this;
    zIndex(value: number): this;
    setBorder(enabled: boolean, color: number, thickness: number): this;
    roundCorners(amount: number, corners?: number[]): this;
    /** Creates a detached canvas; call canvas.add() to attach it later. */
    build(): SynapMcScrollingCanvas;
    buildAndAdd(): SynapMcScrollingCanvas;
}
interface SynapMcScrollFrame {
    setPos(x: number, y: number): this;
    setSize(width: number, height: number): this;
    setColor(color: number, alpha: number): this;
    setBorder(enabled: boolean, color: number, thickness: number): this;
    roundCorners(amount: number, corners?: number[]): this;
    setVisible(enabled: boolean): this;
    getX(): number;
    getY(): number;
    getWidth(): number;
    getHeight(): number;
}
interface SynapMcScrollBar {
    setColor(color: number, alpha: number): this;
    setWidth(width: number): this;
    /** Horizontal and vertical pixel offsets from the scrollbar's normal position. */
    offset(x: number, y: number): this;
    /** Background track behind the moving thumb. */
    setFillColor(color: number, alpha: number): this;
    addSeparator(color: number, alpha: number, thickness: number): this;
    /** Omitting the radius gives the thumb pill-shaped ends. */
    roundCorners(amount?: number): this;
    /** Todo spelling, equivalent to roundCorners. */
    roundConcer(amount?: number): this;
    flipPosition(): this;
    getPosition(): 'left' | 'right';
    getWidth(): number;
}
interface SynapMcScrollingMethods {
    setZIndex(value: number): void;
    getFrame(): SynapMcScrollFrame;
    getScrollBar(): SynapMcScrollBar;
    /** Native screen widgets in local canvas coordinates. Requires a screen parent. */
    addButton(x: number, y: number, width: number, height: number, text: string, callback: unknown): SynapMcScrollButton;
    addButton(x: number, y: number, width: number, height: number, zIndex: number, text: string, callback: unknown): SynapMcScrollButton;
    addTextInput(x: number, y: number, width: number, height: number, text: string, callback: unknown): SynapMcScrollTextInput;
    addTextInput(x: number, y: number, width: number, height: number, zIndex: number, text: string, callback: unknown): SynapMcScrollTextInput;
    addCheckbox(x: number, y: number, width: number, height: number, text: string, checked: boolean, callback: unknown): SynapMcModernScrollWidget<'addCheckbox'>;
    addCheckbox(x: number, y: number, width: number, height: number, text: string, checked: boolean, showText: boolean, callback: unknown): SynapMcModernScrollWidget<'addCheckbox'>;
    addCheckbox(x: number, y: number, width: number, height: number, zIndex: number, text: string, checked: boolean, callback: unknown): SynapMcModernScrollWidget<'addCheckbox'>;
    addCheckbox(x: number, y: number, width: number, height: number, zIndex: number, text: string, checked: boolean, showText: boolean, callback: unknown): SynapMcModernScrollWidget<'addCheckbox'>;
    addSlider(x: number, y: number, width: number, height: number, text: string, value: number, callback: unknown): SynapMcModernScrollWidget<'addSlider'>;
    addSlider(x: number, y: number, width: number, height: number, text: string, value: number, steps: number, callback: unknown): SynapMcModernScrollWidget<'addSlider'>;
    addSlider(x: number, y: number, width: number, height: number, zIndex: number, text: string, value: number, callback: unknown): SynapMcModernScrollWidget<'addSlider'>;
    addSlider(x: number, y: number, width: number, height: number, zIndex: number, text: string, value: number, steps: number, callback: unknown): SynapMcModernScrollWidget<'addSlider'>;
    addLockButton(x: number, y: number, callback: unknown): SynapMcModernScrollWidget<'addLockButton'>;
    addLockButton(x: number, y: number, zIndex: number, callback: unknown): SynapMcModernScrollWidget<'addLockButton'>;
    addCyclingButton(x: number, y: number, width: number, height: number, values: string[], text: string, callback: unknown): SynapMcModernScrollWidget<'addCyclingButton'>;
    addCyclingButton(x: number, y: number, width: number, height: number, zIndex: number, values: string[], text: string, callback: unknown): SynapMcModernScrollWidget<'addCyclingButton'>;
    addCyclingButton(x: number, y: number, width: number, height: number, zIndex: number, values: string[], alternateValues: string[], text: string, alternateText: string, callback: unknown): SynapMcModernScrollWidget<'addCyclingButton'>;
    addCyclingButton(x: number, y: number, width: number, height: number, zIndex: number, values: string[], alternateValues: string[], text: string, alternateText: string, alternateToggle: unknown, callback: unknown): SynapMcModernScrollWidget<'addCyclingButton'>;
    getButtonWidgets(): SynapMcScrollButton[];
    getTextFields(): SynapMcScrollTextInput[];
    removeButton(widget: unknown): this;
    removeTextInput(widget: unknown): this;
    clearWidgets(): this;
    /** Positions the visible viewport. Omitting the target aligns within its parent canvas/screen. */
    align(horizontal: string, vertical: string): this;
    align(horizontal: string, xOffset: number, vertical: string, yOffset: number): this;
    align(other: unknown, horizontal: string, vertical: string): this;
    align(other: unknown, horizontal: string, xOffset: number, vertical: string, yOffset: number): this;
    setCanvasSize(height: number): this;
    getCanvasSize(): number;
    setScroll(offset: number): this;
    getScroll(): number;
    add(): this;
    remove(): this;
}
interface SynapMcRoundedRect {
    /** Nonnegative pixel radius, clamped to half the smaller rectangle dimension. */
    roundCorners(amount: number, corners?: number[]): this;
}
declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.classes.render {
    interface IDraw2D<T> extends SynapMcScrollingFactories {}
    interface Draw2D extends SynapMcScrollingMethods {}
}
declare namespace Packages.com.jsmacrosce.jsmacros.client.api.classes.render {
    interface IDraw2D<T> extends SynapMcScrollingFactories {}
    interface Draw2D extends SynapMcScrollingMethods {}
}
declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.sharedinterfaces {
    interface IDraw2D<T> extends SynapMcScrollingFactories {}
}
declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.classes {
    interface Draw2D extends SynapMcScrollingMethods {}
}
declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.classes.render.components {
    interface Rect extends SynapMcRoundedRect {}
}
declare namespace Packages.com.jsmacrosce.jsmacros.client.api.classes.render.components {
    interface Rect extends SynapMcRoundedRect {}
}
declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.sharedclasses.RenderCommon {
    interface Rect extends SynapMcRoundedRect {}
}
