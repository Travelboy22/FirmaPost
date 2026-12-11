package dev.travelboy.firmapost.api;

import java.util.UUID;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Posted on {@code NeoForge.EVENT_BUS} (server side) when a player sends a letter or parcel from a post box, after
 * the checks pass and before anything is used up. Cancel it to stop the send (nothing is taken; the player sees
 * "The post refused this"). {@link #setMail} replaces what is delivered and {@link #setDelayTicks} sets how long
 * it takes. In KubeJS: {@code FirmaPostEvents.mailSent(e => ...)}, or NativeEvents as below.
 *
 * <p>KubeJS (server script):
 * <pre>{@code
 * NativeEvents.onEvent('dev.travelboy.firmapost.api.MailSentEvent', e => {
 *   if (e.isParcel() && e.getSender().getY() < 0) e.setCanceled(true)
 *   console.info(`${e.getSender().getName().getString()} posted to ${e.getRecipientName()}`)
 * })
 * }</pre>
 */
public class MailSentEvent extends Event implements ICancellableEvent {
    private final ServerPlayer sender;
    private final UUID mailboxId;
    @Nullable private final UUID recipient;
    private final String recipientName;
    private ItemStack mail;
    private int delayTicks;

    public MailSentEvent(ServerPlayer sender, UUID mailboxId, @Nullable UUID recipient, String recipientName, ItemStack mail, int delayTicks) {
        this.delayTicks = delayTicks;
        this.sender = sender;
        this.mailboxId = mailboxId;
        this.recipient = recipient;
        this.recipientName = recipientName;
        this.mail = mail;
    }

    public ServerPlayer getSender() { return sender; }
    /** The target mailbox's id in the delivery service. */
    public UUID getMailboxId() { return mailboxId; }
    /** The target mailbox's owner, or null if it has none. */
    @Nullable public UUID getRecipient() { return recipient; }
    /** The target mailbox's name (may be empty). */
    public String getRecipientName() { return recipientName; }
    /** The letter or parcel about to be delivered. */
    public ItemStack getMail() { return mail; }
    public void setMail(ItemStack mail) { this.mail = mail; }
    /** Ticks until it arrives, worked out from the delivery settings and distance. 0 is instant. */
    public int getDelayTicks() { return delayTicks; }
    public void setDelayTicks(int ticks) { this.delayTicks = Math.max(0, ticks); }
    public boolean isParcel() { return !mail.isEmpty() && mail.getItem() instanceof dev.travelboy.firmapost.item.ParcelItem; }
}
