package dev.torcraft.block;

import dev.torcraft.registry.TCBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A mesa fisica e uma pegada 3x3 no chao: um bloco ancora ({@link AdventureTableBlock}) no
 * centro e 8 blocos de extensao em volta, todos apontando de volta pro ancora.
 *
 * <p>Fica aqui, e nao em cada bloco, para as duas classes nao duplicarem a mesma
 * matematica de vizinhanca e para a remocao em cascata ter um unico lugar para
 * a guarda contra recursao morar.
 */
public final class AdventureTableStructure {

    /** Metade da pegada, sem contar o centro: 3x3 = raio 1 em cada direcao. */
    public static final int RADIUS = 1;
    public static final int SIZE = RADIUS * 2 + 1;

    /** Mesas cujo ancora esta em processo de ser desmontada, para a cascata nao se repetir. */
    private static final Set<BlockPos> DISMANTLING = new HashSet<>();

    private AdventureTableStructure() {
    }

    /** Todos os deslocamentos da pegada 3x3, exceto o centro (0,0). */
    public static List<BlockPos> extensionOffsets() {
        List<BlockPos> offsets = new ArrayList<>(SIZE * SIZE - 1);
        for (int dz = -RADIUS; dz <= RADIUS; dz++) {
            for (int dx = -RADIUS; dx <= RADIUS; dx++) {
                if (dx != 0 || dz != 0) {
                    offsets.add(new BlockPos(dx, 0, dz));
                }
            }
        }
        return offsets;
    }

    /**
     * Tenta preencher os 8 blocos de extensao em volta do ancora ja colocado.
     *
     * <p>So mexe no mundo se todas as 8 celulas estiverem livres; senao devolve
     * false sem alterar nada, para quem chamou poder desfazer o ancora tambem.
     */
    public static boolean tryPlace(Level level, BlockPos core) {
        List<BlockPos> offsets = extensionOffsets();
        for (BlockPos offset : offsets) {
            BlockPos pos = core.offset(offset);
            if (!level.getBlockState(pos).canBeReplaced()) {
                return false;
            }
        }

        BlockState extensionState = TCBlocks.ADVENTURE_TABLE_EXTENSION.get().defaultBlockState();
        for (BlockPos offset : offsets) {
            BlockPos pos = core.offset(offset);
            level.setBlock(pos, extensionState, Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof AdventureTableExtensionBlockEntity extension) {
                extension.setCore(core);
            }
        }
        return true;
    }

    /**
     * Remove o resto da estrutura quando uma parte dela e quebrada.
     *
     * <p>{@code brokenPos} ja esta saindo do mundo pelo caminho normal do jogo (drop
     * incluido, se for o caso); aqui so cuidamos do resto. Se quem quebrou nao foi o
     * ancora, o item da mesa e devolvido manualmente, ja que o ancora nao passou
     * pelo fluxo de colheita.
     */
    public static void dismantle(Level level, BlockPos core, BlockPos brokenPos) {
        if (!DISMANTLING.add(core)) {
            return;
        }
        try {
            if (!brokenPos.equals(core) && isOurs(level, core)) {
                level.removeBlock(core, false);
            }
            for (BlockPos offset : extensionOffsets()) {
                BlockPos pos = core.offset(offset);
                if (!pos.equals(brokenPos) && isOurs(level, pos)) {
                    level.removeBlock(pos, false);
                }
            }
            if (!brokenPos.equals(core)) {
                Block.popResource(level, core, new ItemStack(TCBlocks.ADVENTURE_TABLE.get()));
            }
        } finally {
            DISMANTLING.remove(core);
        }
    }

    private static boolean isOurs(Level level, BlockPos pos) {
        Block block = level.getBlockState(pos).getBlock();
        return block == TCBlocks.ADVENTURE_TABLE.get() || block == TCBlocks.ADVENTURE_TABLE_EXTENSION.get();
    }
}
