package dev.torcraft.entity;

import dev.torcraft.item.DieItem;
import dev.torcraft.registry.TCEntities;
import dev.torcraft.util.Broadcast;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Um dado fisico, literalmente jogado em vez de digitado.
 *
 * <p>Nao existe leitura de face: ler qual vertice de um icosaedro ficou virado
 * para cima exigiria um modelo 3D proprio por dado e uma conta de orientacao para
 * cada um. Em vez disso o resultado e sorteado no servidor assim que o dado para
 * de se mexer (a mesma fonte de aleatoriedade do {@code /torcraft rolar}) e
 * aparece como uma etiqueta flutuando sobre ele — a fisica de voar e quicar e
 * real, a leitura da face e simbolica.
 */
public class ThrownDieEntity extends Entity implements ItemSupplier {

    private static final EntityDataAccessor<Integer> DATA_SIDES =
            SynchedEntityData.defineId(ThrownDieEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_RESULT =
            SynchedEntityData.defineId(ThrownDieEntity.class, EntityDataSerializers.INT);

    private static final String KEY_SIDES = "Sides";
    private static final String KEY_RESULT = "Result";

    /** Quantos ticks parado antes de considerar o dado assentado. */
    private static final int SETTLE_TICKS = 10;

    /** Ninguem fica olhando pra sempre: some um tempo depois de mostrar o resultado. */
    private static final int LIFETIME_AFTER_RESULT = 100;

    /** Um dado que nunca encontra chao (caiu num buraco) nao pode rolar para sempre. */
    private static final int MAX_FLIGHT_TICKS = 20 * 15;

    /** Ninguem fica esperando um dado perdido no vazio para sempre. */
    private static final double BROADCAST_RADIUS = 16.0;

    private int stillTicks;
    private int resultTicks;

    public ThrownDieEntity(EntityType<? extends ThrownDieEntity> type, Level level) {
        super(type, level);
    }

    public ThrownDieEntity(Level level, LivingEntity thrower, int sides) {
        this(TCEntities.THROWN_DIE.get(), level);
        entityData.set(DATA_SIDES, sides);
        setPos(thrower.getX(), thrower.getEyeY() - 0.1, thrower.getZ());

        Vec3 look = thrower.getLookAngle();
        double speed = 0.5;
        setDeltaMovement(look.x * speed, look.y * speed + 0.1, look.z * speed);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_SIDES, 6);
        builder.define(DATA_RESULT, 0);
    }

    public int getSides() {
        return entityData.get(DATA_SIDES);
    }

    public int getResult() {
        return entityData.get(DATA_RESULT);
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(DieItem.forSides(getSides()));
    }

    @Override
    public void tick() {
        super.tick();

        Vec3 motion = getDeltaMovement();
        if (!onGround()) {
            motion = motion.add(0.0, -0.05, 0.0);
        }
        move(MoverType.SELF, motion);
        motion = getDeltaMovement();

        double friction = onGround() ? 0.6 : 0.99;
        double vertical = onGround() ? 0.0 : motion.y * 0.99;
        setDeltaMovement(motion.x * friction, vertical, motion.z * friction);

        if (level().isClientSide()) {
            return;
        }

        if (getResult() > 0) {
            resultTicks++;
            if (resultTicks > LIFETIME_AFTER_RESULT) {
                discard();
            }
            return;
        }

        Vec3 flat = getDeltaMovement();
        boolean atRest = onGround() && flat.x * flat.x + flat.z * flat.z < 1.0E-4 && Math.abs(flat.y) < 1.0E-4;
        stillTicks = atRest ? stillTicks + 1 : 0;

        if (stillTicks >= SETTLE_TICKS || tickCount > MAX_FLIGHT_TICKS) {
            settle();
        }
    }

    private void settle() {
        int sides = getSides();
        int rolled = random.nextInt(sides) + 1;
        entityData.set(DATA_RESULT, rolled);

        ChatFormatting color = rolled == sides ? ChatFormatting.GREEN
                : rolled == 1 ? ChatFormatting.RED : ChatFormatting.GOLD;
        Component text = Component.literal("d" + sides + ": ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(String.valueOf(rolled)).withStyle(color, ChatFormatting.BOLD));
        setCustomName(text);
        setCustomNameVisible(true);

        if (level() instanceof ServerLevel serverLevel) {
            Broadcast.nearby(serverLevel, position(), BROADCAST_RADIUS, text);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(DATA_SIDES, Math.max(1, tag.getInt(KEY_SIDES)));
        entityData.set(DATA_RESULT, tag.getInt(KEY_RESULT));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt(KEY_SIDES, getSides());
        tag.putInt(KEY_RESULT, getResult());
    }
}
