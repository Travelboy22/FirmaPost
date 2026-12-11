package dev.travelboy.firmapost.api;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;

/**
 * Posted on {@code NeoForge.EVENT_BUS} (server side) for every stack a player tries to send in a parcel, after the
 * built-in rules (tag, config, runtime bans). {@link #setAllowed} decides; a refused stack stops the whole send
 * with "Something here cannot be posted". Use it for rules a tag cannot express, such as item data or the
 * sender's progress. In KubeJS: {@code FirmaPostEvents.itemCheck(e => ...)}.
 */
public class MailItemCheckEvent extends Event {
    private final ServerPlayer sender;
    private final ItemStack stack;
    private boolean allowed;

    public MailItemCheckEvent(ServerPlayer sender, ItemStack stack, boolean allowed) {
        this.sender = sender;
        this.stack = stack;
        this.allowed = allowed;
    }

    public ServerPlayer getSender() { return sender; }
    /** The stack being checked; do not change it. */
    public ItemStack getStack() { return stack; }
    public boolean isAllowed() { return allowed; }
    public void setAllowed(boolean allowed) { this.allowed = allowed; }
}
