package dev.travelboy.firmapost.compat.kubejs;

import java.util.UUID;

import dev.latvian.mods.kubejs.level.KubeLevelEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import dev.travelboy.firmapost.api.MailDeliveredEvent;

/**
 * {@code FirmaPostEvents.mailDelivered(event => ...)}:
 * <pre>{@code
 * FirmaPostEvents.mailDelivered(event => {
 *   let owner = event.ownerPlayer
 *   if (owner) owner.tell('You have mail!')
 * })
 * }</pre>
 */
public class MailDeliveredKubeEvent implements KubeLevelEvent {
    private final MailDeliveredEvent event;

    public MailDeliveredKubeEvent(MailDeliveredEvent event) {
        this.event = event;
    }

    @Override
    public Level getLevel() { return event.getLevel(); }
    public BlockPos getPos() { return event.getPos(); }
    public UUID getMailboxId() { return event.getMailboxId(); }
    @Nullable public UUID getOwner() { return event.getOwner(); }
    /** The owner if they are online, else null. */
    @Nullable public ServerPlayer getOwnerPlayer() {
        return event.getOwner() == null ? null : event.getLevel().getServer().getPlayerList().getPlayer(event.getOwner());
    }
    public ItemStack getMail() { return event.getMail(); }
}
