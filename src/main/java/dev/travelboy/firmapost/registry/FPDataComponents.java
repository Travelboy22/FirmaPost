package dev.travelboy.firmapost.registry;

import java.util.function.Supplier;

import net.minecraft.core.component.DataComponentType;
import net.neoforged.neoforge.registries.DeferredRegister;

import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.mail.MailInfo;

/** {@code firmapost:mail_info}: sender and message on a letter or parcel. Parcel contents use vanilla's container component. */
public final class FPDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(net.minecraft.core.registries.Registries.DATA_COMPONENT_TYPE, FirmaPost.MOD_ID);

    public static final Supplier<DataComponentType<MailInfo>> MAIL_INFO = COMPONENTS.registerComponentType("mail_info",
        b -> b.persistent(MailInfo.CODEC).networkSynchronized(MailInfo.STREAM_CODEC));

    private FPDataComponents() {}
}
