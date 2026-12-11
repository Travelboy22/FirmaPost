package dev.travelboy.firmapost.compat.kubejs;

import dev.latvian.mods.kubejs.event.EventGroupRegistry;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.registry.BuilderTypeRegistry;
import dev.latvian.mods.kubejs.script.BindingRegistry;
import dev.latvian.mods.kubejs.script.ScriptManager;
import dev.latvian.mods.kubejs.script.ScriptType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.common.NeoForge;

import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.api.FPSettings;
import dev.travelboy.firmapost.api.FirmaPostAPI;
import dev.travelboy.firmapost.api.MailDeliveredEvent;
import dev.travelboy.firmapost.api.MailItemCheckEvent;
import dev.travelboy.firmapost.api.MailSentEvent;

/**
 * KubeJS integration, loaded by KubeJS through {@code kubejs.plugins.txt} only when KubeJS is installed.
 * <ul>
 *   <li>Binding {@code FirmaPost}: delivery time, rules, item bans and sending mail from scripts
 *       ({@link FirmaPostAPI}). Overrides are cleared each time server scripts reload.</li>
 *   <li>Server events {@code FirmaPostEvents.mailSent}, {@code itemCheck} and {@code mailDelivered}, bridged from
 *       the mod's NeoForge events.</li>
 *   <li>Block types {@code firmapost:mailbox} and {@code firmapost:post_box} for startup scripts: new boxes with
 *       their own textures ({@link MailboxBlockBuilder}, {@link PostBoxBlockBuilder}).</li>
 * </ul>
 */
public class FirmaPostKubeJSPlugin implements KubeJSPlugin {
    private static boolean bridged;

    @Override
    public void init() {
        if (bridged) return;
        bridged = true;
        NeoForge.EVENT_BUS.addListener((MailSentEvent e) -> {
            if (FirmaPostJSEvents.MAIL_SENT.hasListeners()
                && FirmaPostJSEvents.MAIL_SENT.post(ScriptType.SERVER, new MailSentKubeEvent(e)).interruptFalse()) {
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((MailItemCheckEvent e) -> {
            if (FirmaPostJSEvents.ITEM_CHECK.hasListeners()) {
                FirmaPostJSEvents.ITEM_CHECK.post(ScriptType.SERVER, new MailItemCheckKubeEvent(e));
            }
        });
        NeoForge.EVENT_BUS.addListener((MailDeliveredEvent e) -> {
            if (FirmaPostJSEvents.MAIL_DELIVERED.hasListeners()) {
                FirmaPostJSEvents.MAIL_DELIVERED.post(ScriptType.SERVER, new MailDeliveredKubeEvent(e));
            }
        });
    }

    @Override
    public void registerBuilderTypes(BuilderTypeRegistry registry) {
        registry.of(Registries.BLOCK, reg -> {
            reg.add(FirmaPost.id("mailbox"), MailboxBlockBuilder.class, MailboxBlockBuilder::new);
            reg.add(FirmaPost.id("post_box"), PostBoxBlockBuilder.class, PostBoxBlockBuilder::new);
        });
    }

    @Override
    public void registerEvents(EventGroupRegistry registry) {
        registry.register(FirmaPostJSEvents.GROUP);
    }

    @Override
    public void registerBindings(BindingRegistry bindings) {
        bindings.add("FirmaPost", FirmaPostAPI.class);
    }

    @Override
    public void beforeScriptsLoaded(ScriptManager manager) {
        if (manager.scriptType == ScriptType.SERVER) FPSettings.resetAll();
    }
}
