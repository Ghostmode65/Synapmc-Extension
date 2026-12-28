interface SynapMcServerAddress {
    readonly address: string;
    readonly ip: string;
    readonly port: number;
    readonly string: string;
    toString(): string;
}

interface SynapMcPosition {
    x: number;
    y: number;
    z: number;
    getX(): number;
    getY(): number;
    getZ(): number;
    add(x: number, y: number, z: number): SynapMcPosition;
}

interface SynapMcBorderLine {
    x1: number;
    y1: number;
    x2: number;
    y2: number;
    setColor(color: number, alpha: number): SynapMcBorderLine;
    setWidth(width: number): SynapMcBorderLine;
    setPos(x1: number, y1: number, x2: number, y2: number): SynapMcBorderLine;
}

interface SynapMcBoxBorder {
    getLines(): {
        readonly top: SynapMcBorderLine;
        readonly bottom: SynapMcBorderLine;
        readonly left: SynapMcBorderLine;
        readonly right: SynapMcBorderLine;
    };
    reAlign(): SynapMcBoxBorder;
}

interface SynapMcBox {
    x1: number;
    y1: number;
    x2: number;
    y2: number;
    setPos(x1: number, y1: number, x2: number, y2: number): SynapMcBox;
    addBorder(color: number, alpha: number, thickness: number): SynapMcBoxBorder;
}

interface SynapMcContainerBounds {
    readonly x: number;
    readonly y: number;
    readonly width: number;
    readonly height: number;
    createBox(color: number, alpha: number, fillColor: number, fillAlpha: number, fill: boolean): SynapMcBox;
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.classes {
    interface Draw3D { mergeCuboids(): Draw3D; }
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.classes.render {
    interface Draw3D { mergeCuboids(): Draw3D; }
}

declare namespace Packages.com.jsmacrosce.jsmacros.client.api.classes.render {
    interface Draw3D { mergeCuboids(): Draw3D; }
}

declare namespace Chat {
    /** Community: copy text to Minecraft’s clipboard. */
    function copyToClipboard(text: string): void;
    function toText(text: string): { getString(): string; getWidth(): number };
    function getActionbar(): { getString(): string; getWidth(): number } | null;
}

declare namespace World {
    function getCurrentServerAddress(): SynapMcServerAddress | null;
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.classes {
    interface CommandManager { isValidCommand(command: string): boolean; }
    interface Inventory<T> {
        containerBoundingBox(): SynapMcContainerBounds;
        getSlotUnderMouse(): number;
        getContainerTitle(): Packages.xyz.wagyourtail.jsmacros.client.api.helpers.TextHelper | null;
    }
    interface VillagerInventory { findTrade(nameOrId: string, select: boolean): Packages.xyz.wagyourtail.jsmacros.client.api.helpers.TradeOfferHelper | null; }
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.helpers {
    interface BlockPosHelper { getCenter(): SynapMcPosition; getCenter(yOffset: number): SynapMcPosition; }
    interface ItemStackHelper { isDamaged(percentage: number): boolean; }
    interface EntityHelper<T> {
        isMob(): boolean;
        isPassive(): boolean;
        /** Requires a namespaced entity ID, such as minecraft:cow. */
        closestEntity(entityType: string, distance: number): EntityHelper<unknown> | null;
        findGroundBlock(maxDistance?: number | null): Packages.xyz.wagyourtail.jsmacros.client.api.helpers.BlockDataHelper | null;
    }
    interface TradeOfferHelper { canTrade(): boolean; }
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.helpers.world {
    interface BlockPosHelper { getCenter(): SynapMcPosition; getCenter(yOffset: number): SynapMcPosition; }
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.classes.inventory {
    interface CommandManager { isValidCommand(command: string): boolean; }
    interface Inventory<T> {
        containerBoundingBox(): SynapMcContainerBounds;
        getSlotUnderMouse(): number;
        getContainerTitle(): Packages.xyz.wagyourtail.jsmacros.client.api.helper.TextHelper | null;
    }
    interface VillagerInventory {
        findTrade(nameOrId: string, select: boolean): Packages.xyz.wagyourtail.jsmacros.client.api.helpers.world.entity.TradeOfferHelper | Packages.xyz.wagyourtail.jsmacros.client.api.helper.world.entity.TradeOfferHelper | null;
    }
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.helpers.screen {
    interface CyclingButtonWidgetHelper<T> { getLargestTextWidth(): Packages.xyz.wagyourtail.jsmacros.client.api.helpers.TextHelper; }
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.library.impl {
    interface FChat {
        getActionbar(): Packages.xyz.wagyourtail.jsmacros.client.api.helper.TextHelper | Packages.xyz.wagyourtail.jsmacros.client.api.helpers.TextHelper | null;
        toText(text: string): Packages.xyz.wagyourtail.jsmacros.client.api.helper.TextHelper | Packages.xyz.wagyourtail.jsmacros.client.api.helpers.TextHelper;
    }
    interface FWorld { getCurrentServerAddress(): SynapMcServerAddress | null; }
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.helper.world {
    interface BlockPosHelper { getCenter(): SynapMcPosition; getCenter(yOffset: number): SynapMcPosition; }
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.helper.screen {
    interface CyclingButtonWidgetHelper<T> { getLargestTextWidth(): Packages.xyz.wagyourtail.jsmacros.client.api.helper.TextHelper; }
}

declare namespace Packages.com.jsmacrosce.jsmacros.client.api.library.impl {
    interface FChat {
        copyToClipboard(text: string): void;
        getActionbar(): Packages.com.jsmacrosce.jsmacros.client.api.helper.TextHelper | null;
        toText(text: string): Packages.com.jsmacrosce.jsmacros.client.api.helper.TextHelper;
    }
    interface FWorld { getCurrentServerAddress(): SynapMcServerAddress | null; }
}

declare namespace Packages.com.jsmacrosce.jsmacros.client.api.classes.inventory {
    interface CommandManager { isValidCommand(command: string): boolean; }
    interface Inventory<T> {
        containerBoundingBox(): SynapMcContainerBounds;
        getSlotUnderMouse(): number;
        getContainerTitle(): Packages.com.jsmacrosce.jsmacros.client.api.helper.TextHelper | null;
    }
    interface VillagerInventory { findTrade(nameOrId: string, select: boolean): Packages.com.jsmacrosce.jsmacros.client.api.helper.world.entity.TradeOfferHelper | null; }
}

declare namespace Packages.com.jsmacrosce.jsmacros.client.api.helper.world {
    interface BlockPosHelper { getCenter(): SynapMcPosition; getCenter(yOffset: number): SynapMcPosition; }
}

declare namespace Packages.com.jsmacrosce.jsmacros.client.api.helper.screen {
    interface CyclingButtonWidgetHelper<T> { getLargestTextWidth(): Packages.com.jsmacrosce.jsmacros.client.api.helper.TextHelper; }
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.classes.render.components {
    interface Rect { addBorder(color: number, alpha: number, thickness: number): SynapMcBoxBorder; }
}

declare namespace Packages.com.jsmacrosce.jsmacros.client.api.classes.render.components {
    interface Rect { addBorder(color: number, alpha: number, thickness: number): SynapMcBoxBorder; }
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.helpers.inventory {
    interface ItemStackHelper { isDamaged(percentage: number): boolean; }
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.helpers.world.entity {
    interface EntityHelper<T> {
        isMob(): boolean;
        isPassive(): boolean;
        /** Requires a namespaced entity ID, such as minecraft:cow. */
        closestEntity(entityType: string, distance: number): EntityHelper<unknown> | null;
        findGroundBlock(maxDistance?: number | null): Packages.xyz.wagyourtail.jsmacros.client.api.helpers.world.BlockDataHelper | null;
    }
    interface TradeOfferHelper { canTrade(): boolean; }
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.helper.inventory {
    interface ItemStackHelper { isDamaged(percentage: number): boolean; }
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.helper.world.entity {
    interface EntityHelper<T> {
        isMob(): boolean;
        isPassive(): boolean;
        /** Requires a namespaced entity ID, such as minecraft:cow. */
        closestEntity(entityType: string, distance: number): EntityHelper<unknown> | null;
        findGroundBlock(maxDistance?: number | null): Packages.xyz.wagyourtail.jsmacros.client.api.helper.world.BlockDataHelper | null;
    }
    interface TradeOfferHelper { canTrade(): boolean; }
}

declare namespace Packages.com.jsmacrosce.jsmacros.client.api.helper.inventory {
    interface ItemStackHelper { isDamaged(percentage: number): boolean; }
}

declare namespace Packages.com.jsmacrosce.jsmacros.client.api.helper.world.entity {
    interface EntityHelper<T> {
        isMob(): boolean;
        isPassive(): boolean;
        /** Requires a namespaced entity ID, such as minecraft:cow. */
        closestEntity(entityType: string, distance: number): EntityHelper<unknown> | null;
        findGroundBlock(maxDistance?: number | null): Packages.com.jsmacrosce.jsmacros.client.api.helper.world.BlockDataHelper | null;
    }
    interface TradeOfferHelper { canTrade(): boolean; }
}

/** Read-only recipe information loaded from Minecraft's built-in data pack. */
interface SynapMcVanillaRecipeInfo {
    getId(): string;
    getGroup(): string;
    getType(): string;
    /** Server unlocks are unchanged; these inspection helpers cannot craft. */
    canCraft(): boolean;
    getCraftableAmount(): number;
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.classes {
    interface Inventory<T> {
        getVanillaRecipes(): Packages.xyz.wagyourtail.jsmacros.client.api.helpers.RecipeHelper[];
        getVanillaRecipe(id: string): Packages.xyz.wagyourtail.jsmacros.client.api.helpers.RecipeHelper | null;
    }
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.helpers {
    interface RecipeHelper extends SynapMcVanillaRecipeInfo {
        getIngredients(): ItemStackHelper[][];
        getOutput(): ItemStackHelper;
    }
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.classes.inventory {
    interface RecipeInventory<T> {
        getVanillaRecipes(): (Packages.xyz.wagyourtail.jsmacros.client.api.helpers.inventory.RecipeHelper | Packages.xyz.wagyourtail.jsmacros.client.api.helper.inventory.RecipeHelper)[];
        getVanillaRecipe(id: string): Packages.xyz.wagyourtail.jsmacros.client.api.helpers.inventory.RecipeHelper | Packages.xyz.wagyourtail.jsmacros.client.api.helper.inventory.RecipeHelper | null;
    }
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.helpers.inventory {
    interface RecipeHelper extends SynapMcVanillaRecipeInfo { getIngredients(): ItemStackHelper[][]; getOutput(): ItemStackHelper; }
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.helper.inventory {
    interface RecipeHelper extends SynapMcVanillaRecipeInfo { getIngredients(): ItemStackHelper[][]; getOutput(): ItemStackHelper; }
}

declare namespace Packages.com.jsmacrosce.jsmacros.client.api.classes.inventory {
    interface RecipeInventory<T> {
        getVanillaRecipes(): Packages.com.jsmacrosce.jsmacros.client.api.helper.inventory.RecipeHelper[];
        getVanillaRecipe(id: string): Packages.com.jsmacrosce.jsmacros.client.api.helper.inventory.RecipeHelper | null;
    }
}

declare namespace Packages.com.jsmacrosce.jsmacros.client.api.helper.inventory {
    interface RecipeHelper extends SynapMcVanillaRecipeInfo { getIngredients(): ItemStackHelper[][]; getOutput(): ItemStackHelper; }
}

declare namespace JavaUtils {
    function generateUUID(): string;
}

declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.library.impl {
    interface FJavaUtils { generateUUID(): string; }
}

declare namespace Packages.xyz.wagyourtail.jsmacros.api.library {
    interface FJavaUtils { generateUUID(): string; }
}

declare namespace Packages.com.jsmacrosce.jsmacros.api.library {
    interface FJavaUtils { generateUUID(): string; }
}




interface SynapMcTextQueries {
    contains(value: string | string[]): boolean;
    indexOf(value: string, fromIndex?: number): number;
    startsWith(value: string | string[]): boolean;
    endsWith(value: string | string[]): boolean;
    matches(value: string | string[]): boolean;
    copyToClipboard(): void;
}
interface SynapMcInventoryFilters { name?: string | string[]; ID?: string | string[]; id?: string | string[]; lore?: string | string[]; }
interface SynapMcInventorySearch { lore(text: string | string[], line?: number): number[]; }
declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.helpers { interface TextHelper extends SynapMcTextQueries {} }
declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.helper { interface TextHelper extends SynapMcTextQueries {} }
declare namespace Packages.com.jsmacrosce.jsmacros.client.api.helper { interface TextHelper extends SynapMcTextQueries {} }
declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.classes { interface Inventory<T> { find(filters: SynapMcInventoryFilters): number[]; find(): SynapMcInventorySearch; } }
declare namespace Packages.xyz.wagyourtail.jsmacros.client.api.classes.inventory { interface Inventory<T> { find(filters: SynapMcInventoryFilters): number[]; find(): SynapMcInventorySearch; } }
declare namespace Packages.com.jsmacrosce.jsmacros.client.api.classes.inventory { interface Inventory<T> { find(filters: SynapMcInventoryFilters): number[]; find(): SynapMcInventorySearch; } }
declare namespace KeyBind {
    function isKeyPressed(key: string | string[]): boolean;
    function isBindPressed(bind: string | string[]): boolean;
}
