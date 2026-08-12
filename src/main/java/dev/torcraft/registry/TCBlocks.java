package dev.torcraft.registry;

import dev.torcraft.TorCraft;
import dev.torcraft.block.AdventureTableBlock;
import dev.torcraft.block.AdventureTableExtensionBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TCBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TorCraft.MOD_ID);

    public static final DeferredBlock<AdventureTableBlock> ADVENTURE_TABLE = BLOCKS.registerBlock(
            "adventure_table",
            AdventureTableBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F)
                    .sound(SoundType.WOOD)
                    // O holograma flutua acima do bloco, entao o topo nao pode ocluir.
                    .noOcclusion());

    /** As 8 celulas em volta do ancora. Sem item proprio: quebrar uma delas devolve a mesa inteira. */
    public static final DeferredBlock<AdventureTableExtensionBlock> ADVENTURE_TABLE_EXTENSION = BLOCKS.registerBlock(
            "adventure_table_extension",
            AdventureTableExtensionBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .noLootTable());

    private TCBlocks() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
