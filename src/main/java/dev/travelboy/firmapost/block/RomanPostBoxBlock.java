package dev.travelboy.firmapost.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Roman post box shaped like a small altar (ara): a moulded stone base, a block body, a cornice and two scroll
 * cushions (pulvini) on top, with a bronze tabula ansata on the front holding the letter slot. Works exactly like
 * {@link PostBoxBlock}; only the model and shape differ.
 */
public class RomanPostBoxBlock extends PostBoxBlock {
    private static final MapCodec<RomanPostBoxBlock> CODEC = simpleCodec(RomanPostBoxBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(
        Block.box(1, 0, 1, 15, 3, 15),
        Block.box(1, 3, 1, 15, 23, 15));

    public RomanPostBoxBlock(Properties properties) {
        super(properties);
    }

    @Override
    @SuppressWarnings("unchecked")
    protected MapCodec<PostBoxBlock> codec() {
        return (MapCodec<PostBoxBlock>) (MapCodec<?>) CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
