package dev.travelboy.firmapost.mail;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Optional;
import java.util.Queue;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.players.GameProfileCache;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.apache.commons.lang3.mutable.MutableObject;

import dev.travelboy.firmapost.api.MailDeliveredEvent;
import dev.travelboy.firmapost.blockentity.MailboxBlockEntity;

/**
 * The delivery service's record of one placed mailbox: where it is, who owns it, its name and the mail on its way
 * to it. Mail is queued here with an arrival time (overworld game time) and moved into the block's inventory by
 * {@link #tick()} once it is due, the chunk is loaded and there is room, so mail sent to a far-away or full mailbox
 * is not lost. Instant mail simply has an arrival time of "now".
 * From Mighty Mail by MrCrayfish (MIT).
 */
public record Mailbox(UUID id, ResourceKey<Level> levelKey, BlockPos pos, MutableObject<UUID> owner,
                      MutableObject<String> customName, Queue<Delivery> queue, MutableBoolean removed,
                      DeliveryService service) implements IMailbox {
    public static final int MAX_NAME_LENGTH = 32;

    /** Renames the mailbox. Refused if the name is blank or longer than {@link #MAX_NAME_LENGTH}. */
    public boolean rename(String name) {
        if (!name.isBlank() && name.length() <= MAX_NAME_LENGTH) {
            this.customName.setValue(name);
            this.service.setDirty();
            return true;
        }
        return false;
    }

    public boolean hasOwner() {
        return this.owner.getValue() != null;
    }

    public void setOwner(UUID uuid) {
        this.owner.setValue(uuid);
        this.service.setDirty();
    }

    /** Moves the oldest queued item into the mailbox block if it is loaded and has room; drops this record if the block is gone. */
    void tick() {
        if (this.removed.booleanValue()) return;
        ServerLevel level = this.service.getServer().getLevel(this.levelKey);
        if (level == null || !level.isLoaded(this.pos)) return;

        if (level.getBlockEntity(this.pos) instanceof MailboxBlockEntity be) {
            if (be.getMailbox() != this) {
                this.remove();
                return;
            }
            if (this.queue.isEmpty()) return;
            long now = this.service.now();
            for (Iterator<Delivery> it = this.queue.iterator(); it.hasNext(); ) {
                Delivery d = it.next();
                if (d.arriveAt() > now) continue;
                if (be.deliverItem(d.stack().copy())) {
                    it.remove();
                    this.service.setDirty();
                    NeoForge.EVENT_BUS.post(new MailDeliveredEvent(level, this.pos, this.id, this.owner.getValue(), d.stack().copy()));
                }
                return; // at most one item per mailbox per tick
            }
        } else {
            this.remove();
        }
    }

    /** Marks this mailbox for removal; the next service tick drops any queued mail at its position and forgets it. */
    public void remove() {
        this.service.removeMailbox(this);
        this.removed.setValue(true);
        this.service.setDirty();
    }

    public void writeQueue(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        this.queue.forEach(d -> {
            CompoundTag t = new CompoundTag();
            t.put("Item", d.stack().save(provider));
            t.putLong("ArriveAt", d.arriveAt());
            list.add(t);
        });
        tag.put("Queue", list);
    }

    public static Queue<Delivery> readQueue(CompoundTag tag, HolderLookup.Provider provider) {
        Queue<Delivery> queue = new ArrayDeque<>();
        if (tag.contains("Queue", Tag.TAG_LIST)) {
            tag.getList("Queue", Tag.TAG_COMPOUND).forEach(t -> {
                CompoundTag c = (CompoundTag) t;
                ItemStack stack = ItemStack.parseOptional(provider, c.getCompound("Item"));
                if (!stack.isEmpty()) queue.offer(new Delivery(stack, c.getLong("ArriveAt")));
            });
        }
        return queue;
    }

    /** One letter or parcel on its way, due at {@code arriveAt} (overworld game time). */
    public record Delivery(ItemStack stack, long arriveAt) {}

    /** Drops all queued mail where the mailbox stood, so nothing is lost when it is broken. */
    void spawnQueueIntoLevel() {
        ServerLevel level = this.service.getServer().getLevel(this.levelKey);
        if (level != null) {
            while (!this.queue.isEmpty()) {
                Containers.dropItemStack(level, this.pos.getX(), this.pos.getY(), this.pos.getZ(), this.queue.poll().stack());
            }
            this.service.setDirty();
        }
    }

    @Override
    public int hashCode() {
        return this.id.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        return this == obj || (obj instanceof Mailbox other && this.id.equals(other.id));
    }

    @Override
    public UUID getId() {
        return this.id;
    }

    @Override
    public Optional<GameProfile> getOwner() {
        UUID ownerId = this.owner.getValue();
        if (ownerId != null) {
            GameProfileCache cache = this.service.getServer().getProfileCache();
            if (cache != null) return cache.get(ownerId);
        }
        return Optional.empty();
    }

    @Override
    public Optional<String> getCustomName() {
        return Optional.ofNullable(this.customName.getValue());
    }
}
