package dev.travelboy.firmapost.compat.kubejs;

import java.util.UUID;

import dev.latvian.mods.kubejs.player.KubePlayerEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import dev.travelboy.firmapost.api.MailSentEvent;

/**
 * {@code FirmaPostEvents.mailSent(event => ...)}:
 * <pre>{@code
 * FirmaPostEvents.mailSent(event => {
 *   if (event.parcel && event.player.y < 0) event.cancel()          // nothing posted from underground
 *   if (event.parcel) event.delayTicks = event.delayTicks + 1200    // parcels take a minute longer
 *   console.info(`${event.player.username} wrote to ${event.recipientName}: ${event.message}`)
 * })
 * }</pre>
 */
public class MailSentKubeEvent implements KubePlayerEvent {
    private final MailSentEvent event;

    public MailSentKubeEvent(MailSentEvent event) {
        this.event = event;
    }

    @Override
    public Player getEntity() { return event.getSender(); }
    public UUID getMailboxId() { return event.getMailboxId(); }
    @Nullable public UUID getRecipient() { return event.getRecipient(); }
    public String getRecipientName() { return event.getRecipientName(); }
    public ItemStack getMail() { return event.getMail(); }
    public void setMail(ItemStack mail) { event.setMail(mail); }
    public boolean isParcel() { return event.isParcel(); }
    /** The note or letter text ("" if none). */
    public String getMessage() {
        var info = event.getMail().get(dev.travelboy.firmapost.registry.FPDataComponents.MAIL_INFO.get());
        return info == null ? "" : info.message().orElse("");
    }
    public int getDelayTicks() { return event.getDelayTicks(); }
    public void setDelayTicks(int ticks) { event.setDelayTicks(ticks); }
}
