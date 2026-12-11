package dev.travelboy.firmapost.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import dev.travelboy.firmapost.FPConfig;
import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.mail.DeliveryService;

/** Mailbox block item: enforces the per-player mailbox limit and the allowed dimensions. From Mighty Mail (MIT). */
public class MailboxItem extends BlockItem {
    public MailboxItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    protected boolean canPlace(BlockPlaceContext context, BlockState state) {
        if (context.getPlayer() instanceof ServerPlayer player) {
            DeliveryService service = DeliveryService.get(player.server).orElse(null);
            if (service == null) return false;
            if (!service.canCreateMailbox(player)) {
                player.sendSystemMessage(Component.translatable(FirmaPost.key("gui", "mailbox_limit"), FPConfig.MAX_MAILBOXES_PER_PLAYER.get()), true);
                return false;
            }
        }
        return super.canPlace(context, state);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        if (!DeliveryService.isDeliverableDimension(context.getLevel())) {
            if (context.getPlayer() instanceof ServerPlayer player) {
                player.sendSystemMessage(Component.translatable(FirmaPost.key("gui", "invalid_dimension")), true);
            }
            return InteractionResult.FAIL;
        }
        return super.place(context);
    }
}
