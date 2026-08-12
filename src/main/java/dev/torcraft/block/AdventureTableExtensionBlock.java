package dev.torcraft.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Uma das 8 celulas em volta do ancora da mesa 3x3.
 *
 * <p>Sem logica propria: clique vira pedido para o {@link AdventureTableBlockEntity} do
 * ancora, e quebrar qualquer uma delas desmonta a estrutura inteira. Ver
 * {@link AdventureTableStructure}.
 */
public class AdventureTableExtensionBlock extends Block implements EntityBlock {

    public static final MapCodec<AdventureTableExtensionBlock> CODEC = simpleCodec(AdventureTableExtensionBlock::new);

    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 13.0, 16.0);

    public AdventureTableExtensionBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AdventureTableExtensionBlockEntity(pos, state);
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (hit.getDirection() != Direction.UP) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof AdventureTableExtensionBlockEntity extension)) {
            return InteractionResult.PASS;
        }
        var core = extension.core();
        if (core.isEmpty() || !(level.getBlockEntity(core.get()) instanceof AdventureTableBlockEntity table)) {
            return InteractionResult.PASS;
        }

        AdventureTableBlock.interact(table, player, hit.getLocation());
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide() && !state.is(newState.getBlock())
                && level.getBlockEntity(pos) instanceof AdventureTableExtensionBlockEntity extension) {
            extension.core().ifPresent(core -> AdventureTableStructure.dismantle(level, core, pos));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
