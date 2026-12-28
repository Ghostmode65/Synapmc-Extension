/** Fluent layout methods mixed into native Alignable objects and button helpers. */
interface SynapMcLayoutMethods {
    align(frame: SynapMcScrollFrame, horizontal: string, vertical: string): this;
    align(frame: SynapMcScrollFrame, horizontal: string, xOffset: number, vertical: string, yOffset: number): this;
    alignX(other: unknown, alignment: string, offset?: number): this;
    alignX(alignment: string, offset?: number): this;
    alignY(other: unknown, alignment: string, offset?: number): this;
    alignY(alignment: string, offset?: number): this;
    jointAlign(parentX: unknown, xAlignment: string, xOffset: number, parentY: unknown, yAlignment: string, yOffset: number): this;
    jointAlign(parentX: unknown, xAlignment: string, parentY: unknown, yAlignment: string): this;
    /** Elements follow the receiver; alignment controls their horizontal anchors. */
    stackVertical(elements: unknown[], alignment: string, padding: number): this;
    /** Elements follow the receiver; alignment controls their vertical anchors. */
    stackHorizontal(elements: unknown[], alignment: string, padding: number): this;
    /** Alias for stackVertical. */
    stackY(elements: unknown[], alignment: string, padding: number): this;
    /** Alias for stackHorizontal. */
    stackX(elements: unknown[], alignment: string, padding: number): this;
}

interface SynapMcWidgetLayout extends SynapMcLayoutMethods {
    /** Padding on each side; defaults to 4. Cycling buttons measure all labels. */
    scaleToText(padding?: number): this;
    /** Selected native key ID, or null before selection/on an ordinary widget. */
    getKey(): string | null;
    setKey(key: string): this;
    isWaitingForKey(): boolean;
}

type SynapMcKeybindCallback =
    Packages.xyz.wagyourtail.jsmacros.core.MethodWrapper<string, SynapMcWidgetLayout, any, any> |
    Packages.com.jsmacrosce.jsmacros.core.MethodWrapper<string, SynapMcWidgetLayout, any, any>;

declare namespace Hud {
    function getScaledWidth(): number;
    function getScaledHeight(): number;
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.classes.render.components {
    interface Alignable<B> extends SynapMcLayoutMethods {}
}
declare namespace Packages.com.jsmacrosce.jsmacros.client.api.classes.render.components {
    interface Alignable<B> extends SynapMcLayoutMethods {}
}
declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.helpers {
    interface ButtonWidgetHelper<T> extends SynapMcWidgetLayout {}
}
declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.helpers.screen {
    interface ClickableWidgetHelper<B, T> extends SynapMcWidgetLayout {}
}
declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.helper.screen {
    interface ClickableWidgetHelper<B, T> extends SynapMcWidgetLayout {}
}
declare namespace Packages.com.jsmacrosce.jsmacros.client.api.helper.screen {
    interface ClickableWidgetHelper<B, T> extends SynapMcWidgetLayout {}
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.sharedinterfaces {
    interface IScreen {
        addKeybindButton(callback?: SynapMcKeybindCallback | null): Packages.xyz.wagyourtail.jsmacros.client.api.helpers.ButtonWidgetHelper<any>;
        addKeybindButton(x: number, y: number, width: number, height: number, callback?: SynapMcKeybindCallback | null): Packages.xyz.wagyourtail.jsmacros.client.api.helpers.ButtonWidgetHelper<any>;
    }
}
declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.classes.render {
    interface IScreen {
        addKeybindButton(callback?: SynapMcKeybindCallback | null): Packages.xyz.wagyourtail.jsmacros.client.api.helper.screen.ClickableWidgetHelper<any, any> | Packages.xyz.wagyourtail.jsmacros.client.api.helpers.screen.ClickableWidgetHelper<any, any>;
        addKeybindButton(x: number, y: number, width: number, height: number, callback?: SynapMcKeybindCallback | null): Packages.xyz.wagyourtail.jsmacros.client.api.helper.screen.ClickableWidgetHelper<any, any> | Packages.xyz.wagyourtail.jsmacros.client.api.helpers.screen.ClickableWidgetHelper<any, any>;
    }
}
declare namespace Packages.com.jsmacrosce.jsmacros.client.api.classes.render {
    interface IScreen {
        addKeybindButton(callback?: SynapMcKeybindCallback | null): Packages.com.jsmacrosce.jsmacros.client.api.helper.screen.ClickableWidgetHelper<any, any>;
        addKeybindButton(x: number, y: number, width: number, height: number, callback?: SynapMcKeybindCallback | null): Packages.com.jsmacrosce.jsmacros.client.api.helper.screen.ClickableWidgetHelper<any, any>;
    }
}
declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.library.impl {
    interface FHud { getScaledWidth(): number; getScaledHeight(): number; }
}
declare namespace Packages.com.jsmacrosce.jsmacros.client.api.library.impl {
    interface FHud { getScaledWidth(): number; getScaledHeight(): number; }
}
