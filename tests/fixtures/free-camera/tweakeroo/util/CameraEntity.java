package tweakeroo.util;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;

/** Stands in for Tweakeroo's camera, which cannot be created without a running game. */
public class CameraEntity extends Entity {
    public CameraEntity() {
        super(null);
    }

    @Override
    protected void registerSyncedData() { }

    @Override
    protected void readCustomNbt(NbtCompound compound) { }

    @Override
    protected void writeCustomNbt(NbtCompound compound) { }
}
