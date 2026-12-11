package dev.travelboy.firmapost;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

import dev.travelboy.firmapost.mail.DeliveryService;
import dev.travelboy.firmapost.network.FPNetwork;
import dev.travelboy.firmapost.registry.FPBlockEntities;
import dev.travelboy.firmapost.registry.FPBlocks;
import dev.travelboy.firmapost.registry.FPCreativeTab;
import dev.travelboy.firmapost.registry.FPDataComponents;
import dev.travelboy.firmapost.registry.FPItems;
import dev.travelboy.firmapost.registry.FPMenus;

/**
 * Firma Post: mail for TerraFirmaCraft. A fork of Mighty Mail by MrCrayfish (MIT License), rebuilt for NeoForge
 * only (no Framework library) with TFC woods, wrought iron, paper letters and burlap parcels.
 *
 * <p>How it fits together:
 * <ul>
 *   <li>A {@link dev.travelboy.firmapost.block.MailboxBlock} (one per wood) receives mail. Each placed mailbox is
 *       registered with the world-wide {@link DeliveryService} (saved data), which holds a delivery queue per
 *       mailbox and moves queued mail into the mailbox's inventory every server tick while its chunk is loaded.</li>
 *   <li>A {@link dev.travelboy.firmapost.block.PostBoxBlock} (one per wood) sends mail. Its screen lists every
 *       registered mailbox; the player picks one, writes a message and puts items in. Sending wraps the items in a
 *       {@link dev.travelboy.firmapost.item.ParcelItem} (uses one burlap cloth) or, with no items, writes a
 *       {@link dev.travelboy.firmapost.item.LetterItem} (uses one paper), and queues it at the chosen mailbox.</li>
 *   <li>Client and server talk through the payloads in {@link FPNetwork}.</li>
 * </ul>
 */
@Mod(FirmaPost.MOD_ID)
public class FirmaPost {
    public static final String MOD_ID = "firmapost";
    public static final Logger LOGGER = LogUtils.getLogger();

    public FirmaPost(IEventBus modBus, ModContainer container) {
        FPBlocks.BLOCKS.register(modBus);
        FPItems.ITEMS.register(modBus);
        FPBlockEntities.TYPES.register(modBus);
        FPMenus.MENUS.register(modBus);
        FPDataComponents.COMPONENTS.register(modBus);
        FPCreativeTab.TABS.register(modBus);

        container.registerConfig(ModConfig.Type.SERVER, FPConfig.SERVER_SPEC);
        modBus.addListener(FPNetwork::register);

        NeoForge.EVENT_BUS.addListener(FirmaPost::onServerTick);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    /** Translation key in the form {@code category.firmapost.path}. */
    public static String key(String category, String path) {
        return category + "." + MOD_ID + "." + path;
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        DeliveryService.get(event.getServer()).ifPresent(DeliveryService::serverTick);
    }
}
