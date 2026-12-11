package dev.travelboy.firmapost.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import dev.travelboy.firmapost.blockentity.PostBoxBlockEntity;
import dev.travelboy.firmapost.inventory.PostBoxMenu;
import dev.travelboy.firmapost.mail.DeliveryService;

/**
 * A post box on a log pedestal, bound in wrought iron: where mail is sent from. Using it opens the
 * {@link PostBoxMenu}, whose opening packet carries the list of every registered mailbox.
 * From Mighty Mail by MrCrayfish (MIT), new model and shape.
 */
public class PostBoxBlock extends RotatedBlock {
    private static final MapCodec<PostBoxBlock> CODEC = simpleCodec(PostBoxBlock::new);

    private static final VoxelShape SHAPE = Shapes.or(
        Block.box(2, 0, 2, 14, 2, 14),
        Block.box(4, 2, 4, 12, 8, 12),
        Block.box(1, 8, 1, 15, 23, 15));

    public PostBoxBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<PostBoxBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof Container container) {
            Containers.dropContents(level, pos, container);
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof PostBoxBlockEntity be) {
            DeliveryService.get(((ServerLevel) level).getServer()).ifPresent(service -> {
                PostBoxMenu.MailboxList list = new PostBoxMenu.MailboxList(service.snapshot());
                ((ServerPlayer) player).openMenu(be, buf -> PostBoxMenu.MailboxList.STREAM_CODEC.encode(buf, list));
            });
            return InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PostBoxBlockEntity(pos, state);
    }
}
