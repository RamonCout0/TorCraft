package dev.torcraft.registry;

import dev.torcraft.TorCraft;
import net.minecraft.world.item.BlockItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TCItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TorCraft.MOD_ID);

    public static final DeferredItem<BlockItem> ADVENTURE_TABLE = ITEMS.registerSimpleBlockItem(TCBlocks.ADVENTURE_TABLE);

    private TCItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
