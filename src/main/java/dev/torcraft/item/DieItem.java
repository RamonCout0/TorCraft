package dev.torcraft.item;

import dev.torcraft.entity.ThrownDieEntity;
import dev.torcraft.registry.TCItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Um dado que se joga, nao se digita. Ver {@link ThrownDieEntity}.
 *
 * <p>Nao e consumido ao jogar: e uma ferramenta reutilizavel, nao municao. O
 * jogador so ve uma copia dele voar e assentar em algum lugar por perto.
 */
public class DieItem extends Item {

    private final int sides;

    public DieItem(int sides, Properties properties) {
        super(properties);
        this.sides = sides;
    }

    public int sides() {
        return sides;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide()) {
            level.addFreshEntity(new ThrownDieEntity(level, player, sides));
        }
        player.getCooldowns().addCooldown(this, 10);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** Usado pela entidade para saber com qual item se desenhar, so a partir do numero de lados. */
    public static Item forSides(int sides) {
        return switch (sides) {
            case 4 -> TCItems.DIE_D4.get();
            case 8 -> TCItems.DIE_D8.get();
            case 10 -> TCItems.DIE_D10.get();
            case 12 -> TCItems.DIE_D12.get();
            case 20 -> TCItems.DIE_D20.get();
            default -> TCItems.DIE_D6.get();
        };
    }
}
