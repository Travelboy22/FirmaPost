package dev.travelboy.firmapost.registry;

import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.inventory.PostBoxMenu;

/** The post box menu. Its opening packet carries the mailbox list (see {@link PostBoxMenu.MailboxList}). */
public final class FPMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, FirmaPost.MOD_ID);

    public static final Supplier<MenuType<PostBoxMenu>> POST_BOX = MENUS.register("post_box",
        () -> IMenuTypeExtension.create((id, inv, buf) -> new PostBoxMenu(id, inv, PostBoxMenu.MailboxList.STREAM_CODEC.decode(buf))));

    private FPMenus() {}
}
