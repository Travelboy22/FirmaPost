package dev.travelboy.firmapost.api;

import java.util.HashSet;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import dev.travelboy.firmapost.FPConfig;

/**
 * Runtime overrides of the server config, set from code or KubeJS server scripts (through the {@code FirmaPost}
 * binding). A null override means "use the config". Everything here is cleared when server scripts reload, so a
 * script sets its values again each time. Read the effective values through the getters, never the config
 * directly.
 */
public final class FPSettings {
    @Nullable static Integer deliveryDelayTicks;
    @Nullable static Double delayTicksPerBlock;
    @Nullable static Integer crossDimensionDelayTicks;
    @Nullable static Integer maxDelayTicks;
    @Nullable static Boolean requireStationery;
    @Nullable static Integer maxMailboxesPerPlayer;
    @Nullable static Integer mailQueueSize;
    @Nullable static Integer maxMessageLength;
    /** Item ids banned at runtime, on top of the config list and the #firmapost:unmailable tag. */
    static final Set<String> bannedItems = new HashSet<>();
    /** Item ids allowed at runtime even if the tag, config or inventory rule would ban them. */
    static final Set<String> allowedItems = new HashSet<>();

    public static int deliveryDelayTicks() { return deliveryDelayTicks != null ? deliveryDelayTicks : FPConfig.DELIVERY_DELAY_TICKS.get(); }
    public static double delayTicksPerBlock() { return delayTicksPerBlock != null ? delayTicksPerBlock : FPConfig.DELAY_TICKS_PER_BLOCK.get(); }
    public static int crossDimensionDelayTicks() { return crossDimensionDelayTicks != null ? crossDimensionDelayTicks : FPConfig.CROSS_DIMENSION_DELAY_TICKS.get(); }
    public static int maxDelayTicks() { return maxDelayTicks != null ? maxDelayTicks : FPConfig.MAX_DELAY_TICKS.get(); }
    public static boolean requireStationery() { return requireStationery != null ? requireStationery : FPConfig.REQUIRE_STATIONERY.get(); }
    public static int maxMailboxesPerPlayer() { return maxMailboxesPerPlayer != null ? maxMailboxesPerPlayer : FPConfig.MAX_MAILBOXES_PER_PLAYER.get(); }
    public static int mailQueueSize() { return mailQueueSize != null ? mailQueueSize : FPConfig.MAIL_QUEUE_SIZE.get(); }
    public static int maxMessageLength() { return maxMessageLength != null ? maxMessageLength : FPConfig.MAX_MESSAGE_LENGTH.get(); }
    public static boolean isBannedAtRuntime(String itemId) { return bannedItems.contains(itemId); }
    public static boolean isAllowedAtRuntime(String itemId) { return allowedItems.contains(itemId); }

    /** Clears every override (called before KubeJS server scripts load). */
    public static void resetAll() {
        deliveryDelayTicks = null;
        delayTicksPerBlock = null;
        crossDimensionDelayTicks = null;
        maxDelayTicks = null;
        requireStationery = null;
        maxMailboxesPerPlayer = null;
        mailQueueSize = null;
        maxMessageLength = null;
        bannedItems.clear();
        allowedItems.clear();
    }

    private FPSettings() {}
}
