package dev.travelboy.firmapost.network;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.client.ClientHooks;
import dev.travelboy.firmapost.mail.DeliveryResult;

/**
 * Packets. Client to server: {@link SendMail} (the post box's send button) and {@link NameMailbox} (the naming
 * screen after placing a mailbox, or after the owner shift-clicks it). Server to client: {@link SendResult} (the toast over the\n * post box screen) and {@link OpenRename} (opens the naming screen when the owner shift-clicks their mailbox).
 * Handlers run on the main thread.
 */
public final class FPNetwork {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar("1");
        r.playToServer(SendMail.TYPE, SendMail.CODEC, (p, ctx) -> ServerHandler.sendMail(p, ctx.player()));
        r.playToServer(NameMailbox.TYPE, NameMailbox.CODEC, (p, ctx) -> ServerHandler.nameMailbox(p, ctx.player()));
        r.playToClient(SendResult.TYPE, SendResult.CODEC, (p, ctx) -> ClientHooks.showSendResult(p.result(), p.sent()));
        r.playToClient(OpenRename.TYPE, OpenRename.CODEC, (p, ctx) -> ClientHooks.openMailboxRenameScreen(p.pos(), p.name()));
    }

    public record SendMail(UUID mailboxId, String message) implements CustomPacketPayload {
        public static final Type<SendMail> TYPE = new Type<>(FirmaPost.id("send_mail"));
        public static final StreamCodec<FriendlyByteBuf, SendMail> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, SendMail::mailboxId,
            ByteBufCodecs.stringUtf8(1024), SendMail::message,
            SendMail::new);

        @Override
        public Type<SendMail> type() { return TYPE; }
    }

    public record NameMailbox(BlockPos pos, String name) implements CustomPacketPayload {
        public static final Type<NameMailbox> TYPE = new Type<>(FirmaPost.id("name_mailbox"));
        public static final StreamCodec<FriendlyByteBuf, NameMailbox> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, NameMailbox::pos,
            ByteBufCodecs.stringUtf8(64), NameMailbox::name,
            NameMailbox::new);

        @Override
        public Type<NameMailbox> type() { return TYPE; }
    }

    /** {@code sent} tells the screen to clear the message box. */
    public record SendResult(DeliveryResult result, boolean sent) implements CustomPacketPayload {
        public static final Type<SendResult> TYPE = new Type<>(FirmaPost.id("send_result"));
        public static final StreamCodec<FriendlyByteBuf, SendResult> CODEC = StreamCodec.composite(
            DeliveryResult.STREAM_CODEC, SendResult::result,
            ByteBufCodecs.BOOL, SendResult::sent,
            SendResult::new);

        @Override
        public Type<SendResult> type() { return TYPE; }
    }

    /** Opens the naming screen for the mailbox at {@code pos}, filled in with its current {@code name}. */
    public record OpenRename(BlockPos pos, String name) implements CustomPacketPayload {
        public static final Type<OpenRename> TYPE = new Type<>(FirmaPost.id("open_rename"));
        public static final StreamCodec<FriendlyByteBuf, OpenRename> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, OpenRename::pos,
            ByteBufCodecs.stringUtf8(64), OpenRename::name,
            OpenRename::new);

        @Override
        public Type<OpenRename> type() { return TYPE; }
    }

    private FPNetwork() {}
}
