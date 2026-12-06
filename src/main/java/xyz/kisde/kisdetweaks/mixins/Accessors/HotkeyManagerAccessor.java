package xyz.kisde.kisdetweaks.mixins.Accessors;

import java.util.ArrayList;
import fi.dy.masa.malilib.input.HotkeyManagerImpl;
import fi.dy.masa.malilib.input.KeyBind;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = HotkeyManagerImpl.class, remap = false)
public interface HotkeyManagerAccessor {
    @Invoker("checkKeyBindsForChanges")
    boolean kisdetweaks$checkKeyBindsForChanges(int key);

    @Accessor("hotkeyMap")
    Int2ObjectOpenHashMap<ArrayList<KeyBind>> kisdetweaks$getHotkeyMap();
}
