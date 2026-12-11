package dev.travelboy.firmapost.compat.kubejs;

import dev.latvian.mods.kubejs.player.KubePlayerEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import dev.travelboy.firmapost.api.MailItemCheckEvent;

/**
 * {@code FirmaPostEvents.itemCheck(event => ...)}, once per stack in a parcel:
 * <pre>{@code
 * FirmaPostEvents.itemCheck(event => {
 *   if (event.item.id == 'tfc:powder/gunpowder') event.allowed = false                   // no gunpowder by post
 *   if (event.item.hasTag('c:ingots') && !event.player.stages.has('merchant')) event.allowed = false
 * })
 * }</pre>
 */
public class MailItemCheckKubeEvent implements KubePlayerEvent {
    private final MailItemCheckEvent event;

    public MailItemCheckKubeEvent(MailItemCheckEvent event) {
        this.event = event;
    }

    @Override
    public Player getEntity() { return event.getSender(); }
    public ItemStack getItem() { return event.getStack(); }
    public boolean isAllowed() { return event.isAllowed(); }
    public void setAllowed(boolean allowed) { event.setAllowed(allowed); }
}
