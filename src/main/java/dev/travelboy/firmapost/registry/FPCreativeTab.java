package dev.travelboy.firmapost.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import dev.travelboy.firmapost.FirmaPost;

public final class FPCreativeTab {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, FirmaPost.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("post", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.firmapost"))
        .icon(() -> FPItems.BOX_ITEMS.getFirst().get().getDefaultInstance())
        .displayItems((params, out) -> {
            out.accept(FPItems.LETTER.get());
            out.accept(FPItems.PARCEL.get());
            FPItems.BOX_ITEMS.forEach(item -> out.accept(item.get()));
        })
        .build());

    private FPCreativeTab() {}
}
