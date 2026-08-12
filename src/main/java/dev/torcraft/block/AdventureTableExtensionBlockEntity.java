package dev.torcraft.block;

import dev.torcraft.registry.TCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/**
 * So guarda a posicao do ancora. Toda a logica da mesa mora no {@link AdventureTableBlockEntity}
 * do ancora; este BE existe apenas para os outros 8 blocos da pegada saberem para onde apontar.
 */
public class AdventureTableExtensionBlockEntity extends BlockEntity {

    private static final String KEY_CORE = "Core";

    private BlockPos core;

    public AdventureTableExtensionBlockEntity(BlockPos pos, BlockState state) {
        super(TCBlockEntities.ADVENTURE_TABLE_EXTENSION.get(), pos, state);
    }

    public void setCore(BlockPos core) {
        this.core = core;
        setChanged();
    }

    public Optional<BlockPos> core() {
        return Optional.ofNullable(core);
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (core != null) {
            tag.putLong(KEY_CORE, core.asLong());
        }
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        core = tag.contains(KEY_CORE) ? BlockPos.of(tag.getLong(KEY_CORE)) : null;
    }
}
