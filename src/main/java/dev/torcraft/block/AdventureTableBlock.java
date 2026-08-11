package dev.torcraft.block;

import com.mojang.serialization.MapCodec;
import dev.torcraft.core.grid.GridCoord;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A mesa de aventuras.
 *
 * <p>A mesa e um bloco comum de 13/16 de altura. O tabuleiro fica projetado acima
 * dela, mas a <b>interacao acontece na face de cima do bloco</b>: o ponto exato do
 * clique vira a celula.
 *
 * <p>Fazer assim custou uma decisao de design e evitou uma classe inteira de
 * problemas — sem mixin, sem hook de input, sem raycast proprio e sem o cliente
 * discordando do servidor sobre onde o jogador clicou. O holograma acima e
 * apenas a mesma grade, ampliada para dar para enxergar.
 */
public class AdventureTableBlock extends Block implements EntityBlock {

    public static final MapCodec<AdventureTableBlock> CODEC = simpleCodec(AdventureTableBlock::new);

    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 13.0, 16.0);

    public AdventureTableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AdventureTableBlockEntity(pos, state);
    }

    /** Quem colocou a mesa vira o Mestre dela. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide()
                && placer instanceof Player player
                && level.getBlockEntity(pos) instanceof AdventureTableBlockEntity table) {
            table.setMaster(player.getUUID());
        }
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        // As laterais ficam livres para a ficha e o log de rolagens mais adiante.
        if (hit.getDirection() != Direction.UP) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            // O braco balanca no cliente, mas quem decide o movimento e o servidor.
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof AdventureTableBlockEntity table)) {
            return InteractionResult.PASS;
        }

        GridCoord cell = table.cellAt(hit.getLocation());
        if (player.isShiftKeyDown()) {
            table.toggleToken(player, cell);
        } else {
            table.grabOrDrop(player, cell);
        }
        return InteractionResult.CONSUME;
    }
}
