package dev.travelboy.firmapost.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.inventory.PostBoxMenu;
import dev.travelboy.firmapost.mail.MailHelper;
import dev.travelboy.firmapost.registry.FPBlockEntities;

/**
 * A post box's inventory: six slots for the items to send ({@link #MAIL_SLOTS}) and one stationery slot
 * ({@link #STATIONERY_SLOT}) for paper or burlap. Items stay in the box between visits. From Mighty Mail (MIT).
 */
public class PostBoxBlockEntity extends BasicContainerBlockEntity {
    public static final int MAIL_SLOTS = 6;
    public static final int STATIONERY_SLOT = 6;
    public static final int CONTAINER_SIZE = 7;

    public PostBoxBlockEntity(BlockPos pos, BlockState state) {
        super(FPBlockEntities.POST_BOX.get(), pos, state, CONTAINER_SIZE);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable(FirmaPost.key("container", "post_box"));
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new PostBoxMenu(id, inventory, this);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == STATIONERY_SLOT ? MailHelper.isStationery(stack) : !MailHelper.isBannedItem(stack);
    }
}
