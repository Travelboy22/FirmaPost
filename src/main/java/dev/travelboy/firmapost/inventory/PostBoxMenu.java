package dev.travelboy.firmapost.inventory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import dev.travelboy.firmapost.blockentity.PostBoxBlockEntity;
import dev.travelboy.firmapost.client.ClientMailbox;
import dev.travelboy.firmapost.mail.IMailbox;
import dev.travelboy.firmapost.mail.MailHelper;
import dev.travelboy.firmapost.registry.FPMenus;

/**
 * The post box menu: six mail slots, the stationery slot and the player inventory. On the client it also holds
 * the mailbox list sent when the menu opened. Slot positions match {@code textures/gui/container/post_box.png}.
 * From Mighty Mail by MrCrayfish (MIT), with the stationery slot added.
 */
public class PostBoxMenu extends AbstractContainerMenu {
    public static final int STATIONERY_X = 287;
    public static final int STATIONERY_Y = 50;

    protected final Container container;
    protected final List<IMailbox> mailboxes = new ArrayList<>();

    /** Client side: an empty stand-in container plus the mailbox list from the server. */
    public PostBoxMenu(int id, Inventory inventory, MailboxList list) {
        this(id, inventory, new SimpleContainer(PostBoxBlockEntity.CONTAINER_SIZE));
        this.mailboxes.addAll(list.mailboxes());
    }

    public PostBoxMenu(int id, Inventory inventory, Container container) {
        super(FPMenus.POST_BOX.get(), id);
        checkContainerSize(container, PostBoxBlockEntity.CONTAINER_SIZE);
        this.container = container;
        container.startOpen(inventory.player);

        for (int j = 0; j < 3; j++) {
            for (int i = 0; i < 2; i++) {
                this.addSlot(new Slot(container, j * 2 + i, 235 + i * 18, 14 + j * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return !MailHelper.isBannedItem(stack);
                    }
                });
            }
        }
        this.addSlot(new Slot(container, PostBoxBlockEntity.STATIONERY_SLOT, STATIONERY_X, STATIONERY_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return MailHelper.isStationery(stack);
            }
        });

        for (int j = 0; j < 3; j++) {
            for (int i = 0; i < 9; i++) {
                this.addSlot(new Slot(inventory, i + j * 9 + 9, 114 + i * 18, 90 + j * 18));
            }
        }
        for (int i = 0; i < 9; i++) {
            this.addSlot(new Slot(inventory, i, 114 + i * 18, 148));
        }
    }

    public Container getContainer() {
        return this.container;
    }

    /** True if any of the six mail slots holds something. */
    public boolean hasMailItems() {
        for (int i = 0; i < PostBoxBlockEntity.MAIL_SLOTS; i++) {
            if (!this.container.getItem(i).isEmpty()) return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.container.stopOpen(player);
    }

    /** Shift-click: stationery goes to its slot first, other items to the mail slots, and back out again. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            int boxSize = PostBoxBlockEntity.CONTAINER_SIZE;
            int end = this.slots.size();
            if (index < boxSize) {
                if (!this.moveItemStackTo(stack, boxSize, end, true)) return ItemStack.EMPTY;
            } else if (MailHelper.isStationery(stack) && this.moveItemStackTo(stack, PostBoxBlockEntity.STATIONERY_SLOT, boxSize, false)) {
                // moved into the stationery slot
            } else if (!MailHelper.isBannedItem(stack)) {
                if (!this.moveItemStackTo(stack, 0, PostBoxBlockEntity.MAIL_SLOTS, false)) return ItemStack.EMPTY;
            } else if (index < end - 9) {
                if (!this.moveItemStackTo(stack, end - 9, end, false)) return ItemStack.EMPTY;
            } else if (!this.moveItemStackTo(stack, boxSize, end - 9, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
        }
        return result;
    }

    public List<IMailbox> getMailboxes() {
        return Collections.unmodifiableList(this.mailboxes);
    }

    /** The mailbox list sent with the opening packet: id, owner profile and name of each mailbox. */
    public record MailboxList(List<IMailbox> mailboxes) {
        public static final StreamCodec<RegistryFriendlyByteBuf, MailboxList> STREAM_CODEC = StreamCodec.of((buf, data) ->
            buf.writeCollection(data.mailboxes(), (b, mailbox) -> {
                b.writeUUID(mailbox.getId());
                b.writeOptional(mailbox.getOwner(), (b2, profile) -> {
                    b2.writeUUID(profile.getId());
                    b2.writeOptional(Optional.ofNullable(profile.getName()), FriendlyByteBuf::writeUtf);
                });
                b.writeOptional(mailbox.getCustomName(), FriendlyByteBuf::writeUtf);
            }), buf -> {
                List<IMailbox> list = buf.readList(b -> {
                    UUID id = b.readUUID();
                    Optional<GameProfile> profile = b.readOptional(b2 -> new GameProfile(b2.readUUID(), b2.readOptional(FriendlyByteBuf::readUtf).orElse("Unknown")));
                    Optional<String> name = b.readOptional(FriendlyByteBuf::readUtf);
                    return new ClientMailbox(id, profile, name);
                });
                return new MailboxList(list);
            });
    }
}
