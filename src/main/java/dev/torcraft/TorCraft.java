package dev.torcraft;

import dev.torcraft.registry.TCBlockEntities;
import dev.torcraft.registry.TCBlocks;
import dev.torcraft.registry.TCCreativeTabs;
import dev.torcraft.registry.TCEntities;
import dev.torcraft.registry.TCItems;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/**
 * Ponto de entrada do TorCraft.
 *
 * <p>O mod e um motor de RPG de mesa: mesa, tabuleiro, pecas, dados e areas de
 * magia. As regras de qualquer sistema especifico entram por datapack — nada de
 * sistema fica embutido aqui.
 *
 * <p>Convivencia com modpack e requisito, nao detalhe. Por isso o mod nao usa
 * mixin, nao mexe em geracao de mundo, nao sobrescreve registro de vanilla e nao
 * depende de nenhum outro mod.
 */
@Mod(TorCraft.MOD_ID)
public class TorCraft {

    public static final String MOD_ID = "torcraft";

    public TorCraft(IEventBus modBus, ModContainer container) {
        TCBlocks.register(modBus);
        TCItems.register(modBus);
        TCBlockEntities.register(modBus);
        TCEntities.register(modBus);
        TCCreativeTabs.register(modBus);
    }

    /** Atalho para montar um {@link ResourceLocation} no namespace do mod. */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
