package dev.travelboy.firmapost;

import java.util.List;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server config ({@code <world>/serverconfig/firmapost-server.toml}), synced to clients so the post box screen
 * can grey out banned items. The first five options come from Mighty Mail; the stationery options are Firma
 * Post's.
 */
public final class FPConfig {
    public static final ModConfigSpec SERVER_SPEC;

    public static final ModConfigSpec.IntValue MAX_MAILBOXES_PER_PLAYER;
    public static final ModConfigSpec.IntValue MAILBOX_ROWS;
    public static final ModConfigSpec.IntValue MAIL_QUEUE_SIZE;
    public static final ModConfigSpec.BooleanValue BAN_ITEMS_WITH_INVENTORIES;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> BANNED_ITEMS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> ALLOWED_DIMENSIONS;
    public static final ModConfigSpec.BooleanValue REQUIRE_STATIONERY;
    public static final ModConfigSpec.IntValue MAX_MESSAGE_LENGTH;
    public static final ModConfigSpec.IntValue DELIVERY_DELAY_TICKS;
    public static final ModConfigSpec.DoubleValue DELAY_TICKS_PER_BLOCK;
    public static final ModConfigSpec.IntValue MAX_DELAY_TICKS;
    public static final ModConfigSpec.IntValue CROSS_DIMENSION_DELAY_TICKS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("Mailboxes").push("mailbox");
        MAX_MAILBOXES_PER_PLAYER = b.comment("Most mailboxes one player may own at once. Default 16. Range 1 to 10000.")
            .defineInRange("maxMailboxesPerPlayer", 16, 1, 10000);
        MAILBOX_ROWS = b.comment("Rows of 9 slots inside a mailbox. Only affects mailboxes placed after the change. Default 1. Range 1 to 6.")
            .defineInRange("mailboxInventoryRows", 1, 1, 6);
        MAIL_QUEUE_SIZE = b.comment("Letters and parcels that can wait for a full or unloaded mailbox. When the queue is full, sending to it fails. Default 18. Range 0 to 256.")
            .defineInRange("mailQueueSize", 18, 0, 256);
        ALLOWED_DIMENSIONS = b.comment("Dimensions where mailboxes can be placed and receive mail, like [\"minecraft:overworld\"]. Empty means every dimension. Default empty.")
            .defineListAllowEmpty("allowedDimensions", List.of(), () -> "minecraft:overworld", o -> o instanceof String s && ResourceLocation.tryParse(s) != null);
        b.pop();

        b.comment("Sending").push("sending");
        BAN_ITEMS_WITH_INVENTORIES = b.comment("Refuse items that hold other items (like shulker boxes, TFC vessels or other parcels), which keeps item data small. Default true.")
            .define("banSendingItemsWithInventories", true);
        BANNED_ITEMS = b.comment("Item ids that can never be posted, like [\"minecraft:diamond\"]. The item tag #firmapost:unmailable works the same way. Default empty.")
            .defineListAllowEmpty("bannedItems", List.of(), () -> "minecraft:diamond", o -> o instanceof String s && ResourceLocation.tryParse(s) != null);
        REQUIRE_STATIONERY = b.comment("Sending uses one item from the post box's stationery slot: paper (#firmapost:letter_paper) for a letter, burlap (#firmapost:parcel_wrapping) for a parcel. False sends without it. Default true.")
            .define("requireStationery", true);
        MAX_MESSAGE_LENGTH = b.comment("Most characters in a letter or parcel note. Default 300. Range 0 to 1000.")
            .defineInRange("maxMessageLength", 300, 0, 1000);
        b.pop();

        b.comment("Delivery time. All zero (the default) means mail arrives at once. KubeJS can change these at runtime",
            "(FirmaPost.setDeliveryDelay and friends) or per letter (FirmaPostEvents.mailSent, event.setDelayTicks).").push("delivery");
        DELIVERY_DELAY_TICKS = b.comment("Ticks every letter or parcel takes, however near. 20 ticks is one second, 24000 one Minecraft day. Default 0. Range 0 to 10000000.")
            .defineInRange("deliveryDelayTicks", 0, 0, 10_000_000);
        DELAY_TICKS_PER_BLOCK = b.comment("Extra ticks per block between the post box and the mailbox (straight line, same dimension). 0.5 means 1000 blocks take 25 seconds more. Default 0.0. Range 0.0 to 1000.0.")
            .defineInRange("delayTicksPerBlock", 0.0, 0.0, 1000.0);
        CROSS_DIMENSION_DELAY_TICKS = b.comment("Extra ticks when the mailbox is in another dimension (used instead of the distance part). Default 0. Range 0 to 10000000.")
            .defineInRange("crossDimensionDelayTicks", 0, 0, 10_000_000);
        MAX_DELAY_TICKS = b.comment("Longest any delivery can take, in ticks. Default 240000 (ten days). Range 0 to 10000000.")
            .defineInRange("maxDelayTicks", 240_000, 0, 10_000_000);
        b.pop();

        SERVER_SPEC = b.build();
    }

    /** Mailbox rows, or the default when the server config is not loaded yet (a block entity made very early). */
    public static int mailboxRows() {
        return SERVER_SPEC.isLoaded() ? MAILBOX_ROWS.get() : MAILBOX_ROWS.getDefault();
    }

    private FPConfig() {}
}
