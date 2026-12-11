package dev.travelboy.firmapost.mail;

import java.util.ArrayDeque;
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
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.apache.commons.lang3.mutable.MutableObject;

import dev.travelboy.firmapost.blockentity.MailboxBlockEntity;

/**
 * The delivery service's record of one placed mailbox: where it is, who owns it, its name and the mail waiting
 * to go into it. Mail is queued here first and moved into the block's inventory by {@link #tick()} once the chunk
 * is loaded and there is room, so mail sent to a far-away or full mailbox is not lost.
 * From Mighty Mail by MrCrayfish (MIT).
 */
public record Mailbox(UUID id, ResourceKey<Level> levelKey, BlockPos pos, MutableObject<UUID> owner,
                      MutableObject<String> customName, Queue<ItemStack> queue, MutableBoolean removed,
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
            if (be.deliverItem(this.queue.peek())) {
                this.queue.remove();
                this.service.setDirty();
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
        this.queue.forEach(stack -> list.add(stack.save(provider)));
        tag.put("Queue", list);
    }

    public static Queue<ItemStack> readQueue(CompoundTag tag, HolderLookup.Provider provider) {
        Queue<ItemStack> queue = new ArrayDeque<>();
        if (tag.contains("Queue", Tag.TAG_LIST)) {
            tag.getList("Queue", Tag.TAG_COMPOUND).forEach(t -> {
                ItemStack stack = ItemStack.parseOptional(provider, (CompoundTag) t);
                if (!stack.isEmpty()) queue.offer(stack);
            });
        }
        return queue;
    }

    /** Drops all queued mail where the mailbox stood, so nothing is lost when it is broken. */
    void spawnQueueIntoLevel() {
        ServerLevel level = this.service.getServer().getLevel(this.levelKey);
        if (level != null) {
            while (!this.queue.isEmpty()) {
                Containers.dropItemStack(level, this.pos.getX(), this.pos.getY(), this.pos.getZ(), this.queue.poll());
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
