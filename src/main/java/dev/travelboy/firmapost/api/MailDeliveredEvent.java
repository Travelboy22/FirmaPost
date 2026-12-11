package dev.travelboy.firmapost.api;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import org.jetbrains.annotations.Nullable;

/**
 * Posted on {@code NeoForge.EVENT_BUS} (server side) right after a letter or parcel goes into a mailbox and its flag
 * goes up. For notifications, quests and logs; it cannot be cancelled. In KubeJS:
 * {@code FirmaPostEvents.mailDelivered(e => ...)}.
 */
public class MailDeliveredEvent extends Event {
    private final ServerLevel level;
    private final BlockPos pos;
    private final UUID mailboxId;
    @Nullable private final UUID owner;
    private final ItemStack mail;

    public MailDeliveredEvent(ServerLevel level, BlockPos pos, UUID mailboxId, @Nullable UUID owner, ItemStack mail) {
        this.level = level;
        this.pos = pos;
        this.mailboxId = mailboxId;
        this.owner = owner;
        this.mail = mail;
    }

    public ServerLevel getLevel() { return level; }
    public BlockPos getPos() { return pos; }
    public UUID getMailboxId() { return mailboxId; }
    /** The mailbox owner, or null. Look the player up with {@code level.getServer().getPlayerList().getPlayer(owner)}. */
    @Nullable public UUID getOwner() { return owner; }
    /** A copy of what was delivered. */
    public ItemStack getMail() { return mail; }
}
