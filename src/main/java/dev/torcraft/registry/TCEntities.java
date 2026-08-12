package dev.torcraft.registry;

import dev.torcraft.TorCraft;
import dev.torcraft.entity.ThrownDieEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class TCEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, TorCraft.MOD_ID);

    public static final Supplier<EntityType<ThrownDieEntity>> THROWN_DIE = ENTITY_TYPES.register("thrown_die",
            () -> EntityType.Builder.<ThrownDieEntity>of(ThrownDieEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(64)
                    .updateInterval(10)
                    .build(TorCraft.id("thrown_die").toString()));

    private TCEntities() {
    }

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
    }
}
