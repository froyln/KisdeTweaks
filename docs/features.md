# Feature status

## Implemented in source

- **Inherited LiteTweaker feature set:** source retained from the pinned LiteTweaker snapshot. Full per-feature runtime audit remains outstanding.
- **Safe portal placement:** enabled by default; a MaLiLib option and hotkey toggle prevents `ItemBlock` placements in the portal plane beside Nether Portal blocks. Placements in front and behind are allowed. Non-`ItemBlock` placement paths remain unaudited.
- **Entity render disabler:** opt-in global toggle plus a registry-backed entity type list suppresses selected entities at `RenderManager.renderEntityStatic`. Entity simulation and interaction continue.
- **Local `/calc`:** evaluates bounded arithmetic expressions locally, so the command is never sent to a server. Supports decimals, parentheses, unary signs, `+`, `-`, `*`, `/`, right-associative `^`, CalcMod's listed stack/shulker/time and player variables, and the `rates`, `itemtosb`, `sbtoitem`, stack/item, portal-coordinate, and distance utilities. Results copy to the clipboard. Crafting, storage, custom functions, comparator, bartering, and hopper-timing commands remain unimplemented.
- **Copy Seed to Clipboard:** copies the numeric seed when the server replies to `/seed`; the normal seed message remains in chat. Disabled by default.
- **Per-sound volume:** a searchable menu lists registered sounds and lets you mute or reduce each sound individually. Saved `soundGains` rules preserve the volume settings. Boosts above 100%, preview playback, presets, and regions are unavailable.
- **Infinite Creative hotbars:** the Creative Hotbar tab appends expandable rows stored in `config/kisdetweaks-hotbars.dat`, preserving item NBT. Ctrl-left saves/overwrites, Shift-right loads, and Ctrl-right deletes. A damaged store is left untouched and disables writes.
- **Pistorder preview:** right-click a piston with an empty main hand to show movement order and destroyed blocks with labels in the world. Use the clear hotkey to remove displays. The preview never changes server world state.
- **OptiFine redstone colors:** the Fixes tab enables a resource pack's 16×1 redstone palette (`optifine/colormap/redstone.png` or legacy `mcpatcher/colormap/redstone.png`) for wire tint and particles. This includes XeKr Blue redstone; it does not implement other OptiFine texture features. Toggle changes rebuild rendered chunks, and resource reloads refresh the palette.
- **Hotbar hotkeys fix:** the Fixes tab lets a hotbar key or mouse button take priority over overlapping mod inventory hotkeys when hovering an inventory slot. Disable to restore other mods' input handling.
- **Litematica shulker pick:** if Litematica's ordinary requested-stack pick fails, KisdeTweaks searches carried shulker boxes and selects an existing hotbar box or swaps an inventory box into the selected hotbar slot using a normal server-validated inventory click. Litematica remains optional.

- **Better Books:** adds a visible caret, arrow navigation, Shift+Arrow selection, Ctrl+Left/Right word navigation, Home/End, Delete, and selection-aware copy/cut/paste. Click text to place the caret; Shift+Click extends selection. Editing keeps vanilla page limits and signing behavior.
- **Command completion:** command suggestions open automatically while typing a command. Tab and Shift+Tab cycle through all suggestions, scrolling the popup as needed. Up/Down select suggestions while typing; from empty chat, Up/Down start browsing sent-message history. Repeated arrows continue browsing history until you resume editing. Local `/calc` commands, including invalid calculations, are saved in chat history.
- **Fake Night Vision:** rendering-only brightness avoids advertising nonexistent potion effects to VoxelMap and other potion consumers.
- **Durability viewer:** opt-in HUD shows durability for the held items and armor, color-coded by remaining durability, and the number of empty main-inventory slots. Nearly new tools show damage taken instead of a large remaining-durability value.

Every standalone feature above has an enable toggle in the KisdeTweaks MaLiLib config menu. The inherited LiteTweaker features retain their existing individual toggles.

## Partial; remaining work

- Chat suggestion cursor alignment and advanced scrolling need further validation.
- CalcMod's remaining utilities
- Sound presets, preview playback, and regions

Source compilation does not prove runtime Mixin compatibility; features are not fully verified until checked in Minecraft 1.12.2.

### CompactScoreboard

Enable **CompactScoreboard** in Tweaks to shorten sidebar scores with K, M, and B. Values are truncated to at most two decimal places, with trailing zeros removed: `1,250 → 1.25K`, `1,500,050 → 1.5M`, and `1,555,555 → 1.55M`. Smaller values stay unchanged. Assign **Show Full Scoreboard Numbers** in Hotkeys and hold that key to temporarily show the original numbers. The key is unassigned by default.

### Fast Placement Orientation Fix

Enable **Fixes → Fast Placement Orientation Fix** on a Carpet server with `accurateBlockPlacement` enabled. Tweakeroo Fast Block Placement keeps the first successful placement’s orientation until you release right-click or change block types. This covers observers, pistons, sticky pistons, dispensers, droppers, glazed terracotta, repeaters, comparators, trapdoors, stairs, fence gates and pumpkins using Carpet’s supported placement protocol. Encoded properties such as stair/trapdoor half and repeater delay are retained. Doors, rails, logs, chests (which apply additional server rotation) and other blocks outside this fix keep their existing behavior. The setting retains the previous observer fix’s saved value and is off by default.

### Inventory Offhand Swap Fix

Enabled by default under **Fixes**. In the player inventory, hover over a slot and press your Minecraft **Swap Item In Hands** binding to move the item to the offhand. Keyboard and mouse bindings are supported. The cursor must be empty; containers and the creative inventory are excluded. With **Hotbar Hotkeys Fix** enabled, a conflicting hotbar binding takes priority.

### Item Scroller Mass Crafting Fix

Enabled by default under **Fixes**. When Item Scroller is installed, mass crafting and related recipe-crafting paths verify the crafting grid contents and resolved recipe result before every craft, use single-craft throws on crafting output slots to prevent Carpet Ctrl+Q fallback-recipe loops (such as crafting droppers instead of dispensers), avoid partial grid fills when ingredients are missing, fix Item Scroller's cursor clearing to inspect the carried stack instead of the selected hotbar slot, and pause after rejected server transactions until the server sends a window resync. Item Scroller remains optional.

### Tweakeroo Free Camera HUD Fix

Enabled by default under **Fixes**. While in Tweakeroo Free Camera (including when Free Camera player movement is off), the HUD keeps showing the real player's live hotbar, offhand, hearts, hunger, armor, absorption, status tints, underwater air check, and mount health instead of `CameraEntity`'s static defaults and empty inventory. The F3 crosshair stays aligned with the free camera, vanilla spectator mode is unchanged, and Tweakeroo remains optional.

### Inventory Tools

Inventory and chest/shulker screens have 10-pixel sorting icons **inside their inventory headers**: regular sort, group in columns, group in rows. Container screens also have directional transfer arrows: the upper arrow moves items to the player and the lower arrow moves them to the container. Enable **Sort Buttons on Both Sides** for a second set of sort controls on the player side. The upper-left settings button opens gear profiles and inventory tools; options are at **End → Generic**. Disable **Inventory Buttons** to hide the controls.

- **Sorting** merges compatible stacks and sorts only the 27 main player slots, preserving hotbar, armor, offhand and locked slots. The container sort acts independently. The default order follows the Minecraft 1.12.2 creative search tab; scroll over regular sort to select item name, identifier or numeric ID. Row/column grouping keeps item types together; regions with locked holes use regular compact sorting.
- **Transfer arrows** move matching items by default, filling existing stacks before empty slots. The configurable **Inventory Move All Modifier** (default Left Shift) switches to everything; **Inventory Include Hotbar Modifier** (default Left Alt) includes the hotbar. Both defaults can be inverted in Generic. Matching includes item, metadata and NBT. Neither action drops items.
- **Locks:** bind **Inventory Slot Selection Modifier** in **End → Hotkeys**, then hold it and click/drag across player slots to lock/unlock them. Selection is unbound by default, so Alt-click does not lock slots. Clear the binding to disable selection, or use the separate **Lock or Unlock Hovered Inventory Slot** shortcut. The first slot determines whether the drag locks or unlocks; revisiting a slot does not toggle it again. Gold borders mark locked slots. Locks exclude these slots from automatic operations and do not prevent normal manual movement.
- **Tool replacement:** enable **Replace Nearly Broken Tools** in Generic and set **Tool Replacement Durability** (remaining uses, default 10). The selected hotbar tool or offhand tool is replaced from unlocked main-inventory slots with a healthier matching item, including matching enchantments and other NBT. The old tool is retained. Disabled by default; avoid enabling overlapping replacement features in other mods.
- **Gear profiles:** enter a name and use **Save / overwrite profile** to record hotbar, armor and offhand. Previous/Next selects saved profiles. **Apply profile** equips matching items already in your inventory, preserving their durability and NBT. Empty template slots stay unchanged; quantities are not restocked. Locked, missing or incompatible items are skipped and reported. Up to 64 named profiles are stored. **Delete profile** removes the selected name.

Direct shortcuts for sorting (regular, rows or columns), depositing/taking all or matching items, next/previous sort order, cancelling, opening tools and locking a hovered slot can all be bound to keyboard or mouse inputs in **End → Hotkeys**. These direct shortcuts start unassigned; the transfer modifiers default to Left Shift and Left Alt. The menu shortcut works in-game and in inventories; sort, deposit and lock shortcuts are GUI-only. Use a free key to avoid conflicting with hotbar shortcuts.

Operations run immediately by default; **Inventory Click Delay** can slow them for restrictive servers. They stop when the screen/container or inventory contents change, and stop on rejected server clicks. Only the standard player inventory, chests and shulker boxes are supported; creative and special/modded containers are excluded. Close the chest before applying gear profiles. If an operation leaves an item on the cursor after interference, finish that move manually before starting another operation.

Locks and gear templates are instance-local in `minecraft/config/kisdetweaks-inventory.dat`, with a `.bak` previous version. Saves use a temporary file and replacement; unreadable files are preserved instead of overwritten. Existing saved hotbars are separate and unchanged.

### Command suggestion matching and NBT

**Command Completion Popup** includes matching and ranking inspired by [Suggestion Tweaker](https://modrinth.com/mod/suggestion-tweaker), plus tag/type hints inspired by [NBT Autocomplete](https://modrinth.com/mod/nbt-autocomplete). These features are implemented for Minecraft 1.12.2/LiteLoader; neither mod is required.

Under **Generic**, **Command Suggestion Matching** chooses Strict (prefix and word boundaries), Slightly Loose (substring), Loose (ordered words separated by underscores, the default), or Very Loose (ordered letters). Closer matches appear first, then alphabetical order. **Case Sensitive Command Suggestions** defaults off; **Hidden Suggestion Prefix** defaults empty and can hide names or path segments starting with a chosen prefix. Broader modes request candidates for the current argument and filter locally, then also query the typed prefix to include context-sensitive server results such as Carpet rules. Servers still control permissions and which candidates they return; custom server completers may return fewer candidates for an empty argument.

**NBT Command Suggestions** defaults on. After an opening `{` in a supported NBT argument, the popup shows vanilla tag names and types. It follows nested compounds and lists, skips keys already present in that compound, and preserves existing values and text after the cursor when completing a key. Tab after a colon offers an empty compound/list/string or a correctly typed numeric starting value. For example:

- `/give @p diamond_sword 1 0 {` suggests item tags; `{display:{` suggests `Name` and `Lore`.
- `/summon zombie ~ ~ ~ {` suggests entity tags; `{HandItems:[{` suggests item-stack fields.
- `/setblock ~ ~ ~ chest 0 replace {` suggests chest tags; `{Items:[{tag:{` suggests item tags.

The supported commands are `/give`, `/clear`, `/replaceitem`, `/summon`, `/entitydata`, `/testfor`, `/blockdata`, `/setblock`, `/fill`, and `/testforblock`, including their `minecraft:` forms and commands nested in `/execute`. Use the full 1.12.2 argument positions before the NBT (including count/damage or block state/mode where required). Hints use built-in vanilla schemas, not server introspection; unknown/custom tags can still be typed manually. Generic entity/block contexts offer a combined set of common tags. Item, block and entity identifiers narrow the hints where available. Suggestions only edit chat text; they never apply commands or alter saved NBT automatically.

### MaLiLib Menu Hotkey Fix

Enabled by default under **Fixes**. When a MaLiLib menu is open, global hotkeys cannot replace it with another MaLiLib menu. Open menus normally through their buttons, or close the current menu before using another menu hotkey.

### MaLiLib Hotkey Recovery

Enabled by default under **Fixes**. On Linux/X11 (including Minecraft running through XWayland), KisdeTweaks queries the X server's keyboard and XInput2 mouse-button state independently of LWJGL's cached input. It reconciles confirmed releases at the end of game ticks after queued input has been processed, preserving the order of fast key combinations. A key or mouse button whose release event was lost stops blocking strict MaLiLib hotkeys automatically, without F11 or a recovery shortcut.

Confirmed releases follow MaLiLib's normal release handling, including release-triggered hotkeys, so the next press works and delayed real release events do not fire the same action twice. Genuinely held keys never expire on a timer. Focus changes still clear cached input without firing actions; release and press held modifiers again after refocusing. Bindings, advanced settings, and toggled hotkey states are preserved.

Native polling requires Linux/X11, XInput2, and Minecraft's existing JNA library. Startup logs confirm when it is active. Unsupported platforms or native initialization failures retain event/focus recovery and log the limitation; they do not get independent native-state checks. This does not change vanilla or operating-system input. The previous F3+F8 recovery shortcut has been removed.

### Litematica Queued Nearby Rebuilds

Find this option in KisdeTweaks under **Optimizations**. It is on by default for new configurations. Litematica 0.31.4 for LiteLoader normally rebuilds nearby schematic chunks during terrain setup. This option routes ordinary nearby rebuilds through Litematica's existing queue when the dispatcher has background workers. When the rebuild backlog reaches its limit, deferred chunks stay dirty for retry on a later frame. Explicit immediate updates still run immediately.

This targets frame spikes during schematic rebuilds. Nearby chunks may take longer to refresh while background work is queued.

The **Optimizations** tab has a **Litematica Optimizations** master switch. It defaults on so your individual settings still apply. Turning it off preserves those settings and restores Litematica's normal behavior. If the worker settings change, the schematic renderer reloads once the old dispatcher finishes its queued work. Already compacted schematics keep their in-memory backing until reloaded, saved, or copied.

The tab also has these controls for Litematica 0.31.4. Guide options default on in new configurations. Existing saved values still apply.

- **Build Threads** limits Litematica's existing workers within its automatic CPU and memory cap. Use `0` for automatic, `-1` for render-thread processing, or a positive limit, including one. With nearby rebuilds or smooth movement enabled, automatic mode can use one background worker on systems where Litematica usually starts none. Worker changes take effect after queued builds and uploads finish, then the schematic renderer reloads automatically.
- **Placement Budget** caps queued schematic-column unload and rebuild work per tick. **Adaptive Placement Budget** adjusts that cap using the slowest of the last four frames and measures from the start of queue work. An individual column can still exceed the budget.
- **Reduce Distant Outlines** skips drawing far schematic overlay lines in both renderer modes. Filled overlays and schematic blocks remain visible. Under low Java heap headroom, outlines return to normal, and batch drawing and complete movement copies release their caches. These optimizations can resume as heap headroom recovers.
- **Batch Drawing** combines compatible opaque and cutout meshes in 4 × 4 × 4 section groups on the stock VBO renderer. It builds at most one 1 MiB group per frame and invalidates cached batches when a source buffer uploads new geometry. Translucent passes, movement previews, and unsupported renderer paths use their regular draws. Active OptiFine shader packs pause batch drawing and movement previews, and switching shaders off restores them when the stock vertex format is available.
- **Smooth Movement Preview** draws a translated copy of visible schematic block meshes during nudges on the stock VBO renderer. The preview uses at most 32 MiB of copied vertex data. **Movement Preview Delay** controls when mesh rebuilds start after the last nudge. The preview stays for the replacement uploads, with a two-second fallback if the renderer cannot confirm completion. Translations across a clipped axis, shared chunk columns, and unsupported renderers use normal rendering. Mesh rebuild requests for the moving placement wait during the preview delay, while Litematica continues updating schematic-world data. The preview translates compiled mismatch outlines and filled faces from the source position. Litematica recalculates mismatches at the destination when the new meshes take over. While destination columns load, the preview draws snapshots of up to 256 block entities from visible source sections. Live destination block entities take over as their columns become ready. Larger previews and low-memory conditions use live destination rendering.
- **Complete Moving Copy** incrementally prepares a model-only preview from the selected placement within the active layer range. It builds visible sections first, then nearby offscreen sections. For unloaded sections it stages placement blocks in a separate, bounded schematic world. It includes blocks that match the real world at the original position. Smooth Movement Preview is required. The cache uses up to 384 sections and 24 MiB of block vertex data. Moving overlays from visible sections can use another 8 MiB. Litematica uses the ordinary preview while the cache is incomplete, memory is tight, or overlays exceed that allowance.
- **Compact Storage** stores zero pages implicitly for newly loaded, very sparse packed arrays of at least 8 MiB. Native `.litematic` loads through Litematica's schematic loader stream large packed regions before allocating dense backing. Dense regions use the dense path when it fits the heap budget. Native saves stream sparse pages to the usual compressed file format and replace the destination only after a successful write. Native schematic copies keep independent sparse pages, and palette growth copies nonzero IDs from populated pages without scanning empty pages. Conversions can still materialize a dense array.
- **Load Memory Limit** rejects schematic loads through Litematica’s file reader that exceed the estimated NBT memory budget, including native files and supported import formats. It uses at most half of current heap headroom and reserves at least 64 MiB. Later rendering allocations have their own memory costs.
- **Skip Empty Sections** also skips empty schematic sections over real-world blocks when extra-block overlays are disabled. Litematica's built-in skip when both sections are empty remains active.
- **Render Stats** appends active worker count, pending builds, rebuild rate, average background rebuild time, render-thread rebuild time per second, and the empty-section skip rate to Litematica's F3 renderer line.
