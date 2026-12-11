package dev.travelboy.firmapost.network;

import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

import dev.travelboy.firmapost.FPTags;
import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.api.FPSettings;
import dev.travelboy.firmapost.api.MailItemCheckEvent;
import dev.travelboy.firmapost.api.MailSentEvent;
import dev.travelboy.firmapost.blockentity.PostBoxBlockEntity;
import dev.travelboy.firmapost.inventory.PostBoxMenu;
import dev.travelboy.firmapost.item.LetterItem;
import dev.travelboy.firmapost.item.ParcelItem;
import dev.travelboy.firmapost.mail.DeliveryResult;
import dev.travelboy.firmapost.mail.DeliveryService;
import dev.travelboy.firmapost.mail.MailHelper;
import dev.travelboy.firmapost.mail.Mailbox;

/** Server side of the packets. Based on Mighty Mail's ServerPlayHandler (MrCrayfish, MIT). */
public final class ServerHandler {
    /**
     * Sends what is in the player's open post box. With items it makes a parcel (uses one parcel wrapping); with only
     * a message it makes a letter (uses one letter paper). Everything is checked before anything is used up.
     */
    public static void sendMail(FPNetwork.SendMail packet, Player player) {
        if (!(player instanceof ServerPlayer sp) || !(player.containerMenu instanceof PostBoxMenu menu)) return;
        DeliveryResult result = trySend(sp, menu, packet);
        PacketDistributor.sendToPlayer(sp, new FPNetwork.SendResult(result, result.success()));
    }

    /** The send itself, also called directly by the GameTests. */
    public static DeliveryResult trySend(ServerPlayer player, PostBoxMenu menu, FPNetwork.SendMail packet) {
        Container box = menu.getContainer();
        String message = packet.message().strip();
        int maxLength = FPSettings.maxMessageLength();
        if (message.length() > maxLength) message = message.substring(0, maxLength);
        boolean parcel = menu.hasMailItems();
        if (!parcel && message.isEmpty()) return DeliveryResult.fail("delivery.nothing_to_send");

        for (int i = 0; i < PostBoxBlockEntity.MAIL_SLOTS; i++) {
            ItemStack stack = box.getItem(i);
            if (stack.isEmpty()) continue;
            boolean allowed = !MailHelper.isBannedItem(stack);
            allowed = NeoForge.EVENT_BUS.post(new MailItemCheckEvent(player, stack, allowed)).isAllowed();
            if (!allowed) return DeliveryResult.fail("delivery.banned_item");
        }

        ItemStack stationery = box.getItem(PostBoxBlockEntity.STATIONERY_SLOT);
        boolean needStationery = FPSettings.requireStationery();
        if (needStationery && !stationery.is(parcel ? FPTags.PARCEL_WRAPPING : FPTags.LETTER_PAPER)) {
            return DeliveryResult.fail(parcel ? "delivery.needs_wrapping" : "delivery.needs_paper");
        }

        DeliveryService service = DeliveryService.get(player.server).orElse(null);
        if (service == null) return DeliveryResult.fail("delivery.unknown_mailbox");
        Mailbox target = service.getMailboxes().get(packet.mailboxId());
        if (target == null) return DeliveryResult.fail("delivery.unknown_mailbox");

        String sender = player.getGameProfile().getName();
        String note = message.isEmpty() ? null : message;
        ItemStack mail;
        if (parcel) {
            NonNullList<ItemStack> items = NonNullList.withSize(PostBoxBlockEntity.MAIL_SLOTS, ItemStack.EMPTY);
            for (int i = 0; i < PostBoxBlockEntity.MAIL_SLOTS; i++) items.set(i, box.getItem(i).copy());
            mail = ParcelItem.create(items, note, sender);
        } else {
            mail = LetterItem.create(note, sender);
        }

        int delay = DeliveryService.deliveryTicks(player.level().dimension(), player.blockPosition(), target);
        MailSentEvent event = NeoForge.EVENT_BUS.post(new MailSentEvent(player, target.id(), target.owner().getValue(),
            target.getCustomName().orElse(""), mail, delay));
        if (event.isCanceled() || event.getMail().isEmpty()) return DeliveryResult.fail("delivery.refused");

        DeliveryResult result = service.sendMail(target.id(), event.getMail(), event.getDelayTicks());
        if (result.success()) {
            if (parcel) for (int i = 0; i < PostBoxBlockEntity.MAIL_SLOTS; i++) box.setItem(i, ItemStack.EMPTY);
            if (needStationery) box.removeItem(PostBoxBlockEntity.STATIONERY_SLOT, 1);
            box.setChanged();
        }
        return result;
    }

    /** Names a just-placed mailbox (see {@link DeliveryService#renameMailbox}). */
    public static void nameMailbox(FPNetwork.NameMailbox packet, Player player) {
        if (!(player instanceof ServerPlayer sp)) return;
        if (sp.blockPosition().distSqr(packet.pos()) > 64 * 64) return;
        DeliveryService.get(sp.server).ifPresent(service -> {
            if (!service.renameMailbox(sp, sp.level(), packet.pos(), packet.name().strip())) {
                sp.sendSystemMessage(Component.translatable(FirmaPost.key("gui", "rename_failed")));
            }
        });
    }

    private ServerHandler() {}
}
