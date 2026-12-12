package dev.travelboy.firmapost.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.client.screen.LetterScreen;
import dev.travelboy.firmapost.client.screen.PostBoxScreen;
import dev.travelboy.firmapost.client.screen.TextInputScreen;
import dev.travelboy.firmapost.mail.DeliveryResult;
import dev.travelboy.firmapost.mail.Mailbox;
import dev.travelboy.firmapost.mail.MailInfo;
import dev.travelboy.firmapost.network.FPNetwork;
import dev.travelboy.firmapost.registry.FPMenus;

/** Client-only work: screen registration and the screens opened by {@link ClientHooks}. */
@EventBusSubscriber(modid = FirmaPost.MOD_ID, value = Dist.CLIENT)
public final class ClientImpl {
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(FPMenus.POST_BOX.get(), PostBoxScreen::new);
    }

    static void openMailboxNameScreen(BlockPos pos) {
        Minecraft.getInstance().setScreen(new TextInputScreen(Component.translatable(FirmaPost.key("gui", "name_mailbox")),
            Component.translatable(FirmaPost.key("gui", "name_mailbox_hint")), Mailbox.MAX_NAME_LENGTH,
            name -> PacketDistributor.sendToServer(new FPNetwork.NameMailbox(pos, name))));
    }

    static void openMailboxRenameScreen(BlockPos pos, String current) {
        TextInputScreen screen = new TextInputScreen(Component.translatable(FirmaPost.key("gui", "rename_mailbox")),
            Component.translatable(FirmaPost.key("gui", "name_mailbox_hint")), Mailbox.MAX_NAME_LENGTH,
            name -> PacketDistributor.sendToServer(new FPNetwork.NameMailbox(pos, name)));
        screen.setInitialValue(current);
        Minecraft.getInstance().setScreen(screen);
    }

    static void openLetterScreen(MailInfo info) {
        Minecraft.getInstance().setScreen(new LetterScreen(info));
    }

    static void showSendResult(DeliveryResult result, boolean sent) {
        if (Minecraft.getInstance().screen instanceof PostBoxScreen screen) {
            screen.showResponse(result);
            if (sent) screen.clearMessage();
        }
    }

    private ClientImpl() {}
}
