package dev.travelboy.firmapost.mail;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import dev.travelboy.firmapost.FPConfig;
import dev.travelboy.firmapost.FPTags;

/** Rules for what may go in the post. Based on Mighty Mail's MailHelper (MIT). */
public final class MailHelper {
    /**
     * True if the stack may not be posted: it holds other items (when that ban is on; this also catches parcels),
     * it is in {@code #firmapost:unmailable}, or its id is in the config's bannedItems list. Works on both sides,
     * since the server config is synced.
     */
    public static boolean isBannedItem(ItemStack stack) {
        if (FPConfig.BAN_ITEMS_WITH_INVENTORIES.get() && !stack.getItem().canFitInsideContainerItems()) return true;
        if (stack.is(FPTags.UNMAILABLE)) return true;
        return FPConfig.BANNED_ITEMS.get().contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    /** True if the stack can go in the post box's stationery slot. */
    public static boolean isStationery(ItemStack stack) {
        return stack.is(FPTags.LETTER_PAPER) || stack.is(FPTags.PARCEL_WRAPPING);
    }

    private MailHelper() {}
}
