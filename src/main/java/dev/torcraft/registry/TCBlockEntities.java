package dev.torcraft.registry;

import dev.torcraft.TorCraft;
import dev.torcraft.block.AdventureTableBlockEntity;
import dev.torcraft.block.AdventureTableExtensionBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class TCBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TorCraft.MOD_ID);

    public static final Supplier<BlockEntityType<AdventureTableBlockEntity>> ADVENTURE_TABLE =
            BLOCK_ENTITIES.register("adventure_table",
                    () -> BlockEntityType.Builder
                            .of(AdventureTableBlockEntity::new, TCBlocks.ADVENTURE_TABLE.get())
                            .build(null));

    public static final Supplier<BlockEntityType<AdventureTableExtensionBlockEntity>> ADVENTURE_TABLE_EXTENSION =
            BLOCK_ENTITIES.register("adventure_table_extension",
                    () -> BlockEntityType.Builder
                            .of(AdventureTableExtensionBlockEntity::new, TCBlocks.ADVENTURE_TABLE_EXTENSION.get())
                            .build(null));

    private TCBlockEntities() {
    }

    public static void register(IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
    }
}
