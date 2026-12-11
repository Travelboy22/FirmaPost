package dev.travelboy.firmapost.block;

import java.util.EnumMap;
import java.util.Map;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Roman mailbox: a carved stone chest (arca) on a short Tuscan column, bound in bronze, with a bronze plaque and
 * letter slot on the front and a bronze-and-copper signal disc on the side that rises when mail arrives. Romans had
 * no mailboxes (letters went by messenger, the tabellarii, or by the state post, the cursus publicus), so this is
 * the mailbox as a Roman stonemason would have built one. Works exactly like {@link MailboxBlock}; only the model
 * and shape differ.
 */
public class RomanMailboxBlock extends MailboxBlock {
    private static final MapCodec<RomanMailboxBlock> CODEC = simpleCodec(RomanMailboxBlock::new);
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            SHAPES.put(d, Shapes.or(
                Block.box(3, 0, 3, 13, 12, 13),
                rotated(d, 1.5, 12, 1.5, 14.5, 23, 14.5)));
        }
    }

    public RomanMailboxBlock(Properties properties) {
        super(properties);
    }

    @Override
    @SuppressWarnings("unchecked")
    protected MapCodec<MailboxBlock> codec() {
        return (MapCodec<MailboxBlock>) (MapCodec<?>) CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }
}
