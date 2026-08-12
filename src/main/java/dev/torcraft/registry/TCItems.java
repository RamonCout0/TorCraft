package dev.torcraft.registry;

import dev.torcraft.TorCraft;
import dev.torcraft.item.DieItem;
import dev.torcraft.item.TerrainWandItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TCItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TorCraft.MOD_ID);

    public static final DeferredItem<BlockItem> ADVENTURE_TABLE = ITEMS.registerSimpleBlockItem(TCBlocks.ADVENTURE_TABLE);

    public static final DeferredItem<TerrainWandItem> TERRAIN_WAND = ITEMS.registerItem(
            "terrain_wand", TerrainWandItem::new, new Item.Properties().stacksTo(1));

    public static final DeferredItem<DieItem> DIE_D4 = registerDie("die_d4", 4);
    public static final DeferredItem<DieItem> DIE_D6 = registerDie("die_d6", 6);
    public static final DeferredItem<DieItem> DIE_D8 = registerDie("die_d8", 8);
    public static final DeferredItem<DieItem> DIE_D10 = registerDie("die_d10", 10);
    public static final DeferredItem<DieItem> DIE_D12 = registerDie("die_d12", 12);
    public static final DeferredItem<DieItem> DIE_D20 = registerDie("die_d20", 20);

    private static DeferredItem<DieItem> registerDie(String name, int sides) {
        return ITEMS.registerItem(name, properties -> new DieItem(sides, properties), new Item.Properties().stacksTo(16));
    }

    private TCItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
