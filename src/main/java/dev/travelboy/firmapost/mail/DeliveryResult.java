package dev.travelboy.firmapost.mail;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import dev.travelboy.firmapost.FirmaPost;

/** Outcome of a send, shown as a toast above the post box screen. {@code message} is a translation key. From Mighty Mail (MIT). */
public record DeliveryResult(boolean success, String message) {
    public static final StreamCodec<FriendlyByteBuf, DeliveryResult> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, DeliveryResult::success,
        ByteBufCodecs.STRING_UTF8, DeliveryResult::message,
        DeliveryResult::new);

    public static DeliveryResult success(String path) {
        return new DeliveryResult(true, FirmaPost.key("gui", path));
    }

    public static DeliveryResult fail(String path) {
        return new DeliveryResult(false, FirmaPost.key("gui", path));
    }
}
