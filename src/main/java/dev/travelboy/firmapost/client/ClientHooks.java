package dev.travelboy.firmapost.client;

import net.minecraft.core.BlockPos;

import dev.travelboy.firmapost.mail.DeliveryResult;
import dev.travelboy.firmapost.mail.MailInfo;

/**
 * Calls from common code into the client. Only ever reached on the client; the signatures use no client classes
 * so a dedicated server can load the callers safely. The work happens in {@link ClientImpl}.
 */
public final class ClientHooks {
    public static void openMailboxNameScreen(BlockPos pos) {
        ClientImpl.openMailboxNameScreen(pos);
    }

    public static void openMailboxRenameScreen(BlockPos pos, String current) {
        ClientImpl.openMailboxRenameScreen(pos, current);
    }

    public static void openLetterScreen(MailInfo info) {
        ClientImpl.openLetterScreen(info);
    }

    public static void showSendResult(DeliveryResult result, boolean sent) {
        ClientImpl.showSendResult(result, sent);
    }

    private ClientHooks() {}
}
