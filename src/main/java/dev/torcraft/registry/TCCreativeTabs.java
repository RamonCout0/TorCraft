package dev.torcraft.registry;

import dev.torcraft.TorCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class TCCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TorCraft.MOD_ID);

    public static final Supplier<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.torcraft.main"))
            .icon(() -> new ItemStack(TCItems.ADVENTURE_TABLE.get()))
            .displayItems((parameters, output) -> {
                output.accept(TCItems.ADVENTURE_TABLE.get());
                output.accept(TCItems.TERRAIN_WAND.get());
                output.accept(TCItems.DIE_D4.get());
                output.accept(TCItems.DIE_D6.get());
                output.accept(TCItems.DIE_D8.get());
                output.accept(TCItems.DIE_D10.get());
                output.accept(TCItems.DIE_D12.get());
                output.accept(TCItems.DIE_D20.get());
            })
            .build());

    private TCCreativeTabs() {
    }

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }
}
