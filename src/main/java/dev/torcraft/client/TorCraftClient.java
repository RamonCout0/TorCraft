package dev.torcraft.client;

import dev.torcraft.TorCraft;
import dev.torcraft.registry.TCBlockEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Registros que so existem no cliente. */
@EventBusSubscriber(modid = TorCraft.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TorCraftClient {

    private TorCraftClient() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(TCBlockEntities.ADVENTURE_TABLE.get(), AdventureTableRenderer::new);
    }
}
