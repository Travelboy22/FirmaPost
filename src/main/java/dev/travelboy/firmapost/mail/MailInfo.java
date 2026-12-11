package dev.travelboy.firmapost.mail;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Nullable;

/**
 * Who sent a letter or parcel and what they wrote. Stored on the item as {@code firmapost:mail_info}.
 * Based on Mighty Mail's PackageInfo (MrCrayfish, MIT).
 */
public record MailInfo(Optional<String> sender, Optional<String> message) {
    public static final int MAX_SENDER = 128;
    public static final int MAX_MESSAGE = 1024;

    public static final Codec<MailInfo> CODEC = RecordCodecBuilder.create(b -> b.group(
        Codec.STRING.optionalFieldOf("sender").forGetter(MailInfo::sender),
        Codec.STRING.optionalFieldOf("message").forGetter(MailInfo::message)
    ).apply(b, MailInfo::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MailInfo> STREAM_CODEC = StreamCodec.of((buf, info) -> {
        buf.writeOptional(info.sender, (o, s) -> o.writeUtf(s, MAX_SENDER));
        buf.writeOptional(info.message, (o, s) -> o.writeUtf(s, MAX_MESSAGE));
    }, buf -> new MailInfo(buf.readOptional(o -> o.readUtf(MAX_SENDER)), buf.readOptional(o -> o.readUtf(MAX_MESSAGE))));

    public static MailInfo of(@Nullable String message, @Nullable String sender) {
        return new MailInfo(Optional.ofNullable(sender), Optional.ofNullable(message).filter(s -> !s.isBlank()));
    }
}
