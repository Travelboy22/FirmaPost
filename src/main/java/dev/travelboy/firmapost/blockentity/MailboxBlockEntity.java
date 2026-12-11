package dev.travelboy.firmapost.blockentity;

import java.lang.ref.WeakReference;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import dev.travelboy.firmapost.FPConfig;
import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.block.MailboxBlock;
import dev.travelboy.firmapost.mail.DeliveryService;
import dev.travelboy.firmapost.mail.Mailbox;
import dev.travelboy.firmapost.registry.FPBlockEntities;

/**
 * A mailbox's inventory (rows of 9, from config) and its id in the {@link DeliveryService}. The id is saved with
 * the block, so the service can find its record again after a reload. From Mighty Mail by MrCrayfish (MIT).
 */
public class MailboxBlockEntity extends BasicContainerBlockEntity {
    protected UUID uuid = UUID.randomUUID();
    protected WeakReference<Mailbox> mailboxRef;
    /** Name given in block data ({@code PresetName}, for structures and /setblock); applied once if the box has none. */
    protected String presetName;

    public MailboxBlockEntity(BlockPos pos, BlockState state) {
        super(FPBlockEntities.MAILBOX.get(), pos, state, FPConfig.mailboxRows() * 9);
    }

    public UUID getId() {
        return this.uuid;
    }

    /** Puts one letter or parcel into the first free slot (or a matching stack) and raises the flag. False if full. */
    public boolean deliverItem(ItemStack mail) {
        for (int i = 0; i < this.getContainerSize(); i++) {
            ItemStack stack = this.getItem(i);
            if (stack.isEmpty()) {
                this.setItem(i, mail);
                this.raiseFlag();
                return true;
            }
            if (stack.getCount() < stack.getMaxStackSize() && ItemStack.isSameItemSameComponents(stack, mail)
                && stack.getCount() + mail.getCount() <= stack.getMaxStackSize()) {
                stack.grow(mail.getCount());
                this.setChanged();
                this.raiseFlag();
                return true;
            }
        }
        return false;
    }

    private void raiseFlag() {
        if (this.level != null) {
            this.level.setBlock(this.worldPosition, this.getBlockState().setValue(MailboxBlock.HAS_MAIL, true), Block.UPDATE_ALL);
        }
    }

    /** This box's record in the delivery service, registering it on first use. Null on the client. */
    public Mailbox getMailbox() {
        if (this.mailboxRef != null) {
            Mailbox mailbox = this.mailboxRef.get();
            if (mailbox != null && !mailbox.removed().booleanValue()) return mailbox;
            this.mailboxRef = null;
        }
        if (this.level instanceof ServerLevel serverLevel) {
            return DeliveryService.get(serverLevel.getServer()).map(service -> {
                Mailbox mailbox = service.getOrCreateMailbox(this);
                this.mailboxRef = new WeakReference<>(mailbox);
                return mailbox;
            }).orElse(null);
        }
        return null;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable(FirmaPost.key("container", "mailbox"));
    }

    /** Shows the mailbox's own name (set when placed) as the screen title. */
    @Override
    public Component getDisplayName() {
        Mailbox mailbox = this.getMailbox();
        if (mailbox != null) {
            String name = mailbox.customName().getValue();
            if (name != null && !name.isBlank()) return Component.literal(name);
        }
        return super.getDisplayName();
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        int rows = this.getContainerSize() / 9;
        return new ChestMenu(menuFor(rows), id, inventory, this, rows);
    }

    private static MenuType<ChestMenu> menuFor(int rows) {
        return switch (rows) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            default -> MenuType.GENERIC_9x6;
        };
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        if (tag.contains("UUID", Tag.TAG_INT_ARRAY)) this.uuid = tag.getUUID("UUID");
        if (tag.contains("PresetName", Tag.TAG_STRING)) this.presetName = tag.getString("PresetName");
    }

    /**
     * Registers the mailbox with the delivery service as soon as it loads, so boxes placed by /setblock, structures
     * or world edits show up in post boxes without being opened first.
     */
    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level instanceof ServerLevel) {
            Mailbox mailbox = this.getMailbox();
            if (mailbox != null && this.presetName != null && mailbox.getCustomName().orElse("").isBlank()) {
                mailbox.rename(this.presetName);
            }
            this.presetName = null;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putUUID("UUID", this.uuid);
    }
}
