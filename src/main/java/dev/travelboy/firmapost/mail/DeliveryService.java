package dev.travelboy.firmapost.mail;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.apache.commons.lang3.mutable.MutableObject;
import org.apache.commons.lang3.tuple.Pair;

import dev.travelboy.firmapost.FPConfig;
import dev.travelboy.firmapost.api.FPSettings;
import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.blockentity.MailboxBlockEntity;

/**
 * The world's post office: every registered mailbox with its delivery queue, saved in the overworld's data folder
 * as {@code firmapost_delivery_service.dat}. Delivery is instant: {@link #sendMail} queues the mail and the next
 * server tick moves it into the mailbox if that chunk is loaded (otherwise it waits in the queue).
 * From Mighty Mail by MrCrayfish (MIT).
 */
public class DeliveryService extends SavedData {
    private static final String STORAGE_ID = "firmapost_delivery_service";

    public static Optional<DeliveryService> get(MinecraftServer server) {
        ServerLevel level = server.getLevel(Level.OVERWORLD);
        if (level == null) return Optional.empty();
        return Optional.of(level.getDataStorage().computeIfAbsent(new Factory<>(
            () -> new DeliveryService(server),
            (tag, provider) -> new DeliveryService(server, tag, provider), null), STORAGE_ID));
    }

    private final MinecraftServer server;
    private final Map<Pair<ResourceLocation, BlockPos>, Mailbox> locator = new HashMap<>();
    private final Map<UUID, Mailbox> mailboxes = new ConcurrentHashMap<>();
    private final Queue<Mailbox> removal = new ArrayDeque<>();
    /** Player to the mailbox they just placed: only that player, only once, may name it. */
    private final Map<UUID, Pair<ResourceLocation, BlockPos>> pendingNames = new HashMap<>();

    public DeliveryService(MinecraftServer server) {
        this.server = server;
    }

    public DeliveryService(MinecraftServer server, CompoundTag tag, HolderLookup.Provider provider) {
        this.server = server;
        this.load(tag, provider);
    }

    public MinecraftServer getServer() {
        return this.server;
    }

    public Map<UUID, Mailbox> getMailboxes() {
        return Collections.unmodifiableMap(this.mailboxes);
    }

    /** Called at the end of every server tick: forget removed mailboxes, then try to deliver one item to each mailbox. */
    public void serverTick() {
        while (!this.removal.isEmpty()) {
            Mailbox mailbox = this.removal.poll();
            mailbox.spawnQueueIntoLevel();
            this.mailboxes.remove(mailbox.id());
            this.locator.remove(Pair.of(mailbox.levelKey().location(), mailbox.pos()));
            this.setDirty();
        }
        this.mailboxes.forEach((uuid, mailbox) -> mailbox.tick());
    }

    /** Overworld game time, the clock delivery times are measured on. */
    public long now() {
        ServerLevel overworld = this.server.overworld();
        return overworld.getGameTime();
    }

    /** Queues a letter or parcel for the mailbox with this id, due now. */
    public DeliveryResult sendMail(UUID id, ItemStack stack) {
        return this.sendMail(id, stack, 0);
    }

    /** Queues a letter or parcel for the mailbox with this id, due after delayTicks (capped at the max delay). */
    public DeliveryResult sendMail(UUID id, ItemStack stack, int delayTicks) {
        Mailbox mailbox = this.mailboxes.get(id);
        if (mailbox == null) return DeliveryResult.fail("delivery.unknown_mailbox");
        if (mailbox.queue().size() >= FPSettings.mailQueueSize()) return DeliveryResult.fail("delivery.queue_full");
        if (!isDeliverableDimension(mailbox.levelKey())) return DeliveryResult.fail("delivery.undeliverable_dimension");
        int delay = Math.max(0, Math.min(delayTicks, FPSettings.maxDelayTicks()));
        mailbox.queue().offer(new Mailbox.Delivery(stack, this.now() + delay));
        this.setDirty();
        return DeliveryResult.success(delay > 0 ? "delivery.sent_delayed" : "delivery.sent");
    }

    /**
     * Delivery time for mail from {@code fromLevel}/{@code from} to this mailbox under the current settings:
     * the base delay plus either the per-block distance part or, across dimensions, the cross-dimension delay.
     */
    public static int deliveryTicks(ResourceKey<Level> fromLevel, BlockPos from, Mailbox to) {
        double ticks = FPSettings.deliveryDelayTicks();
        if (fromLevel.equals(to.levelKey())) {
            ticks += FPSettings.delayTicksPerBlock() * Math.sqrt(from.distSqr(to.pos()));
        } else {
            ticks += FPSettings.crossDimensionDelayTicks();
        }
        return (int) Math.min(Math.round(ticks), FPSettings.maxDelayTicks());
    }

    void removeMailbox(Mailbox mailbox) {
        this.removal.offer(mailbox);
    }

    /** The record for this mailbox block, made and registered the first time it is asked for (when the block is placed). */
    public Mailbox getOrCreateMailbox(MailboxBlockEntity be) {
        return this.mailboxes.computeIfAbsent(be.getId(), uuid -> {
            ResourceKey<Level> levelKey = Objects.requireNonNull(be.getLevel()).dimension();
            BlockPos pos = be.getBlockPos();
            Mailbox mailbox = new Mailbox(uuid, levelKey, pos, new MutableObject<>(), new MutableObject<>(""), new ArrayDeque<>(), new MutableBoolean(), this);
            this.locator.put(Pair.of(levelKey.location(), pos), mailbox);
            this.setDirty();
            return mailbox;
        });
    }

    public Optional<Mailbox> getMailboxAt(Level level, BlockPos pos) {
        return Optional.ofNullable(this.locator.get(Pair.of(level.dimension().location(), pos)));
    }

    public void markPendingName(Player player, Level level, BlockPos pos) {
        this.pendingNames.put(player.getUUID(), Pair.of(level.dimension().location(), pos));
    }

    /**
     * Lets the owner rename the mailbox at {@code pos}: the next name they send for it is accepted. Returns the box's
     * current name, or empty if there is no mailbox there or the player does not own it. An unowned box is claimed.
     */
    public Optional<String> startRename(Player player, Level level, BlockPos pos) {
        return this.getMailboxAt(level, pos).flatMap(mailbox -> {
            if (!mailbox.hasOwner()) mailbox.setOwner(player.getUUID());
            if (!Objects.equals(mailbox.owner().getValue(), player.getUUID())) return Optional.empty();
            this.markPendingName(player, level, pos);
            return Optional.of(mailbox.getCustomName().orElse(""));
        });
    }

    /** Names a mailbox. Only its owner, only right after placing it or shift-clicking it, and at most {@link Mailbox#MAX_NAME_LENGTH} characters. */
    public boolean renameMailbox(Player player, Level level, BlockPos pos, String name) {
        Pair<ResourceLocation, BlockPos> pending = this.pendingNames.remove(player.getUUID());
        return this.getMailboxAt(level, pos).map(mailbox -> {
            if (!Objects.equals(mailbox.owner().getValue(), player.getUUID())) return false;
            return Objects.equals(Pair.of(level.dimension().location(), pos), pending) && mailbox.rename(name);
        }).orElse(false);
    }

    public List<IMailbox> snapshot() {
        return List.copyOf(this.mailboxes.values());
    }

    public boolean canCreateMailbox(Player player) {
        long count = this.mailboxes.values().stream().filter(box -> player.getUUID().equals(box.owner().getValue())).count();
        return FPSettings.maxMailboxesPerPlayer() > count;
    }

    public static boolean isDeliverableDimension(Level level) {
        return isDeliverableDimension(level.dimension());
    }

    public static boolean isDeliverableDimension(ResourceKey<Level> key) {
        List<? extends String> allowed = FPConfig.ALLOWED_DIMENSIONS.get();
        return allowed.isEmpty() || allowed.contains(key.location().toString());
    }

    private void load(CompoundTag tag, HolderLookup.Provider provider) {
        if (!tag.contains("Mailboxes", Tag.TAG_LIST)) return;
        tag.getList("Mailboxes", Tag.TAG_COMPOUND).forEach(t -> {
            try {
                CompoundTag m = (CompoundTag) t;
                ResourceLocation dim = ResourceLocation.tryParse(m.getString("Level"));
                if (dim == null) {
                    FirmaPost.LOGGER.error("Skipped a mailbox with an invalid dimension");
                    return;
                }
                ResourceKey<Level> levelKey = ResourceKey.create(Registries.DIMENSION, dim);
                UUID id = m.getUUID("UUID");
                BlockPos pos = BlockPos.of(m.getLong("BlockPosition"));
                MutableObject<UUID> owner = new MutableObject<>();
                if (m.contains("Owner", Tag.TAG_INT_ARRAY)) owner.setValue(m.getUUID("Owner"));
                String name = m.getString("CustomName");
                name = name.substring(0, Math.min(name.length(), Mailbox.MAX_NAME_LENGTH));
                Mailbox mailbox = new Mailbox(id, levelKey, pos, owner, new MutableObject<>(name), Mailbox.readQueue(m, provider), new MutableBoolean(), this);
                this.mailboxes.putIfAbsent(id, mailbox);
                this.locator.put(Pair.of(levelKey.location(), pos), mailbox);
            } catch (Exception e) {
                FirmaPost.LOGGER.error("Skipped a mailbox with invalid data", e);
            }
        });
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        this.mailboxes.forEach((uuid, mailbox) -> {
            if (mailbox.removed().booleanValue()) return;
            CompoundTag m = new CompoundTag();
            m.putUUID("UUID", uuid);
            m.putString("Level", mailbox.levelKey().location().toString());
            m.putLong("BlockPosition", mailbox.pos().asLong());
            Optional.ofNullable(mailbox.owner().getValue()).ifPresent(id -> m.putUUID("Owner", id));
            Optional.ofNullable(mailbox.customName().getValue()).ifPresent(n -> m.putString("CustomName", n));
            mailbox.writeQueue(m, provider);
            list.add(m);
        });
        tag.put("Mailboxes", list);
        return tag;
    }
}
