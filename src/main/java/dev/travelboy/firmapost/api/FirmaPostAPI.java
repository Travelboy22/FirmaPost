package dev.travelboy.firmapost.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.NonNullList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import dev.travelboy.firmapost.item.LetterItem;
import dev.travelboy.firmapost.item.ParcelItem;
import dev.travelboy.firmapost.mail.DeliveryResult;
import dev.travelboy.firmapost.mail.DeliveryService;
import dev.travelboy.firmapost.mail.MailHelper;
import dev.travelboy.firmapost.mail.Mailbox;

/**
 * Static helpers for other mods and for KubeJS, where this class is bound as {@code FirmaPost}. Settings changed
 * here override the config until server scripts reload (see {@link FPSettings}).
 *
 * <pre>{@code
 * // server_scripts/post.js
 * FirmaPost.setDeliveryDelay(1200)          // every letter takes a minute
 * FirmaPost.setDelayPerBlock(0.1)           // plus 1 tick per 10 blocks
 * FirmaPost.banItem('minecraft:diamond')    // diamonds cannot be posted
 *
 * // send a quest reward to a player's mailbox
 * FirmaPost.sendToPlayer(server, player.uuid, FirmaPost.letter('Welcome to the province!', 'The Governor'), 0)
 * }</pre>
 */
public final class FirmaPostAPI {
    // ---------------------------------------------------------------- delivery time

    /** Ticks every delivery takes (20 per second). 0 with no distance delay means instant. */
    public static void setDeliveryDelay(int ticks) { FPSettings.deliveryDelayTicks = Math.max(0, ticks); }
    /** Extra ticks per block of distance between post box and mailbox. */
    public static void setDelayPerBlock(double ticks) { FPSettings.delayTicksPerBlock = Math.max(0, ticks); }
    /** Extra ticks when the mailbox is in another dimension. */
    public static void setCrossDimensionDelay(int ticks) { FPSettings.crossDimensionDelayTicks = Math.max(0, ticks); }
    /** Cap on any delivery time. */
    public static void setMaxDelay(int ticks) { FPSettings.maxDelayTicks = Math.max(0, ticks); }
    /** Shortcut: all delays to zero, so mail arrives at once. */
    public static void setInstant() {
        setDeliveryDelay(0);
        setDelayPerBlock(0);
        setCrossDimensionDelay(0);
    }

    // ---------------------------------------------------------------- rules

    public static void setRequireStationery(boolean value) { FPSettings.requireStationery = value; }
    public static void setMaxMailboxesPerPlayer(int value) { FPSettings.maxMailboxesPerPlayer = Math.max(1, value); }
    public static void setMailQueueSize(int value) { FPSettings.mailQueueSize = Math.max(0, value); }
    public static void setMaxMessageLength(int value) { FPSettings.maxMessageLength = Math.max(0, value); }

    /** Bans an item id from the post (on top of the config and the #firmapost:unmailable tag). */
    public static void banItem(String itemId) {
        FPSettings.bannedItems.add(itemId);
        FPSettings.allowedItems.remove(itemId);
    }

    /** Lets an item id be posted even if the tag, config or "holds items" rule bans it. */
    public static void allowItem(String itemId) {
        FPSettings.allowedItems.add(itemId);
        FPSettings.bannedItems.remove(itemId);
    }

    /** True if this stack may not be posted under the current rules (not counting FirmaPostEvents.itemCheck). */
    public static boolean isBanned(ItemStack stack) { return MailHelper.isBannedItem(stack); }

    // ---------------------------------------------------------------- making mail

    public static ItemStack letter(String message, @Nullable String sender) {
        return LetterItem.create(message, sender);
    }

    /** A parcel holding up to six stacks (extra stacks are ignored). */
    public static ItemStack parcel(List<ItemStack> items, @Nullable String message, @Nullable String sender) {
        NonNullList<ItemStack> list = NonNullList.withSize(6, ItemStack.EMPTY);
        for (int i = 0; i < Math.min(6, items.size()); i++) list.set(i, items.get(i).copy());
        return ParcelItem.create(list, message, sender);
    }

    // ---------------------------------------------------------------- finding and sending

    /** Every mailbox the player owns. */
    public static List<Mailbox> mailboxesOf(MinecraftServer server, UUID owner) {
        List<Mailbox> out = new ArrayList<>();
        DeliveryService.get(server).ifPresent(s -> s.getMailboxes().values().stream()
            .filter(m -> owner.equals(m.owner().getValue())).forEach(out::add));
        return out;
    }

    /** The first mailbox with this name (ignoring case), if any. */
    public static Optional<Mailbox> findMailbox(MinecraftServer server, String name) {
        return DeliveryService.get(server).flatMap(s -> s.getMailboxes().values().stream()
            .filter(m -> m.getCustomName().map(n -> n.equalsIgnoreCase(name)).orElse(false)).findFirst());
    }

    /** Sends to a mailbox by id, arriving after delayTicks. Returns true if it was accepted. */
    public static boolean send(MinecraftServer server, UUID mailboxId, ItemStack mail, int delayTicks) {
        return DeliveryService.get(server).map(s -> s.sendMail(mailboxId, mail.copy(), delayTicks)).map(DeliveryResult::success).orElse(false);
    }

    /** Sends to the named mailbox. Returns false if there is none or it is full. */
    public static boolean sendToMailbox(MinecraftServer server, String mailboxName, ItemStack mail, int delayTicks) {
        return findMailbox(server, mailboxName).map(m -> send(server, m.id(), mail, delayTicks)).orElse(false);
    }

    /** Sends to the first of the player's mailboxes that has room. Returns false if they have none. */
    public static boolean sendToPlayer(MinecraftServer server, UUID player, ItemStack mail, int delayTicks) {
        for (Mailbox m : mailboxesOf(server, player)) {
            if (send(server, m.id(), mail, delayTicks)) return true;
        }
        return false;
    }

    public static boolean sendToPlayer(Player player, ItemStack mail, int delayTicks) {
        return player.getServer() != null && sendToPlayer(player.getServer(), player.getUUID(), mail, delayTicks);
    }

    private FirmaPostAPI() {}
}
