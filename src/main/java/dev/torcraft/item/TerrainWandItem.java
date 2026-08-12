package dev.torcraft.item;

import dev.torcraft.block.AdventureTableBlockEntity;
import dev.torcraft.block.AdventureTableExtensionBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * A vara de terreno prepara o "mini mundinho" acima da mesa: um pedaco de mundo de
 * verdade, em ar, onde o Mestre constroi cenario com blocos comuns de Minecraft.
 *
 * <p>Nao existe sistema de voxel proprio aqui — a mesa so reserva a area e o resto
 * e a engine de blocos do jogo, que ja faz tudo isso melhor do que qualquer coisa
 * que este mod poderia inventar.
 */
public class TerrainWandItem extends Item {

    /** Metade da largura do terreno, alem da pegada 3x3 da mesa: 9x9 blocos no chao. */
    public static final int RADIUS = 4;

    /** Quantos blocos de altura ficam livres para construir, a partir do piso. */
    public static final int HEIGHT = 6;

    public TerrainWandItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }

        BlockPos core = resolveCore(level, context.getClickedPos());
        if (core == null) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (!(level.getBlockEntity(core) instanceof AdventureTableBlockEntity table) || !table.isMaster(player)) {
            player.displayClientMessage(Component.translatable("message.torcraft.terrain.not_master"), true);
            return InteractionResult.FAIL;
        }

        resetTerrain(level, core);
        player.displayClientMessage(Component.translatable("message.torcraft.terrain.reset"), true);
        return InteractionResult.CONSUME;
    }

    /** Aceita clique tanto no ancora quanto em qualquer uma das 8 extensoes. */
    private static BlockPos resolveCore(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof AdventureTableBlockEntity) {
            return pos;
        }
        if (level.getBlockEntity(pos) instanceof AdventureTableExtensionBlockEntity extension) {
            return extension.core().orElse(null);
        }
        return null;
    }

    /** Um piso de grama e o volume acima limpo, prontos para o Mestre esculpir o cenario. */
    public static void resetTerrain(Level level, BlockPos core) {
        int floorY = core.getY() + 1;
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                BlockPos floor = new BlockPos(core.getX() + dx, floorY, core.getZ() + dz);
                level.setBlock(floor, Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
                for (int dy = 1; dy < HEIGHT; dy++) {
                    BlockPos p = floor.above(dy);
                    if (!level.isEmptyBlock(p)) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }
}
