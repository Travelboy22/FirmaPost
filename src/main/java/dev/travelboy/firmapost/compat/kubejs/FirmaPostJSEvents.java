package dev.travelboy.firmapost.compat.kubejs;

import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventHandler;

/** The {@code FirmaPostEvents} group for KubeJS server scripts. */
public interface FirmaPostJSEvents {
    EventGroup GROUP = EventGroup.of("FirmaPostEvents");

    /**
     * A player is sending a letter or parcel. {@code event.cancel()} refuses it (nothing is used up);
     * {@code event.setDelayTicks(n)} sets the delivery time; {@code event.setMail(stack)} changes what arrives.
     */
    EventHandler MAIL_SENT = GROUP.server("mailSent", () -> MailSentKubeEvent.class).hasResult();
    /** One stack a player wants to post; {@code event.setAllowed(false)} refuses the send. */
    EventHandler ITEM_CHECK = GROUP.server("itemCheck", () -> MailItemCheckKubeEvent.class);
    /** Mail went into a mailbox. */
    EventHandler MAIL_DELIVERED = GROUP.server("mailDelivered", () -> MailDeliveredKubeEvent.class);
}
