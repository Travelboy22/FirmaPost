package dev.travelboy.firmapost.block;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.api.FPSettings;
import dev.travelboy.firmapost.blockentity.MailboxBlockEntity;
import dev.travelboy.firmapost.client.ClientHooks;
import dev.travelboy.firmapost.mail.DeliveryService;
import dev.travelboy.firmapost.mail.Mailbox;
import dev.travelboy.firmapost.network.FPNetwork;

/**
 * A mailbox on a log post: receives letters and parcels. {@code has_mail} raises the copper flag on its side when
 * mail arrives and drops it when the owner opens the box. Placing one registers it with the {@link DeliveryService}
 * and opens the naming screen for the placer; the owner can shift-click it with an empty hand to rename it. From Mighty Mail by MrCrayfish (MIT), new model and shape.
 */
public class MailboxBlock extends RotatedBlock {
    private static final MapCodec<MailboxBlock> CODEC = simpleCodec(MailboxBlock::new);
    public static final BooleanProperty HAS_MAIL = BooleanProperty.create("has_mail");

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            SHAPES.put(d, Shapes.or(
                Block.box(6, 0, 6, 10, 10, 10),
                rotated(d, 2.5, 10, 1.5, 13.5, 18.5, 14.5)));
        }
    }

    /** A box given for a north-facing block, turned to face {@code d}. */
    public static VoxelShape rotated(Direction d, double x1, double y1, double z1, double x2, double y2, double z2) {
        return switch (d) {
            case SOUTH -> Block.box(16 - x2, y1, 16 - z2, 16 - x1, y2, 16 - z1);
            case EAST -> Block.box(16 - z2, y1, x1, 16 - z1, y2, x2);
            case WEST -> Block.box(z1, y1, 16 - x2, z2, y2, 16 - x1);
            default -> Block.box(x1, y1, z1, x2, y2, z2);
        };
    }

    public MailboxBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HAS_MAIL, false));
    }

    @Override
    protected MapCodec<MailboxBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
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

    /**
     * Refuses placement past the owner's mailbox limit or in a dimension without post. Checked here rather than in
     * an item so mailbox blocks added by KubeJS (plain block items) follow the same rules.
     */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        if (context.getPlayer() instanceof ServerPlayer player) {
            if (!DeliveryService.isDeliverableDimension(context.getLevel())) {
                player.sendSystemMessage(Component.translatable(FirmaPost.key("gui", "invalid_dimension")), true);
                return null;
            }
            DeliveryService service = DeliveryService.get(player.server).orElse(null);
            if (service == null) return null;
            if (!service.canCreateMailbox(player)) {
                player.sendSystemMessage(Component.translatable(FirmaPost.key("gui", "mailbox_limit"), FPSettings.maxMailboxesPerPlayer()), true);
                return null;
            }
        }
        return super.getStateForPlacement(context);
    }

    /** The placer owns the mailbox and gets one chance to name it. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity entity, ItemStack stack) {
        if (!(entity instanceof Player player)) return;
        if (!level.isClientSide()) {
            if (level.getBlockEntity(pos) instanceof MailboxBlockEntity be) {
                Mailbox mailbox = be.getMailbox();
                if (mailbox != null) mailbox.setOwner(player.getUUID());
                DeliveryService.get(((ServerLevel) level).getServer()).ifPresent(s -> s.markPendingName(player, level, pos));
            }
        } else {
            ClientHooks.openMailboxNameScreen(pos);
        }
    }

    /** Breaking the box drops its contents; its queued mail is dropped by the service on the next tick. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!level.isClientSide() && !state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof MailboxBlockEntity be) {
            Optional.ofNullable(be.getMailbox()).ifPresent(Mailbox::remove);
            Containers.dropContents(level, pos, be);
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MailboxBlockEntity be) {
            if (!DeliveryService.isDeliverableDimension(level)) {
                ((ServerPlayer) player).sendSystemMessage(Component.translatable(FirmaPost.key("gui", "invalid_mailbox")), true);
                return InteractionResult.SUCCESS;
            }
            if (player.isShiftKeyDown()) {
                // Shift-click with an empty hand: the owner renames the box.
                DeliveryService.get(((ServerLevel) level).getServer()).ifPresent(service -> {
                    Optional<String> current = service.startRename(player, level, pos);
                    if (current.isPresent()) {
                        PacketDistributor.sendToPlayer((ServerPlayer) player, new FPNetwork.OpenRename(pos, current.get()));
                    } else {
                        ((ServerPlayer) player).sendSystemMessage(Component.translatable(FirmaPost.key("gui", "not_your_mailbox")), true);
                    }
                });
                return InteractionResult.SUCCESS;
            }
            if (state.getValue(HAS_MAIL)) level.setBlock(pos, state.setValue(HAS_MAIL, false), Block.UPDATE_ALL);
            Mailbox mailbox = be.getMailbox();
            if (mailbox != null && !mailbox.hasOwner()) mailbox.setOwner(player.getUUID());
            player.openMenu(be);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(HAS_MAIL);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MailboxBlockEntity(pos, state);
    }
}
