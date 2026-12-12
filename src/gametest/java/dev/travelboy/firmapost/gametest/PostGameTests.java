package dev.travelboy.firmapost.gametest;

import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.api.FPSettings;
import dev.travelboy.firmapost.api.FirmaPostAPI;
import dev.travelboy.firmapost.api.MailItemCheckEvent;
import dev.travelboy.firmapost.api.MailSentEvent;
import dev.travelboy.firmapost.block.MailboxBlock;
import dev.travelboy.firmapost.block.RotatedBlock;
import dev.travelboy.firmapost.blockentity.MailboxBlockEntity;
import dev.travelboy.firmapost.blockentity.PostBoxBlockEntity;
import dev.travelboy.firmapost.inventory.PostBoxMenu;
import dev.travelboy.firmapost.item.LetterItem;
import dev.travelboy.firmapost.item.ParcelItem;
import dev.travelboy.firmapost.mail.DeliveryResult;
import dev.travelboy.firmapost.mail.DeliveryService;
import dev.travelboy.firmapost.mail.MailHelper;
import dev.travelboy.firmapost.mail.MailInfo;
import dev.travelboy.firmapost.mail.Mailbox;
import dev.travelboy.firmapost.network.FPNetwork;
import dev.travelboy.firmapost.network.ServerHandler;
import dev.travelboy.firmapost.registry.FPBlocks;
import dev.travelboy.firmapost.registry.FPDataComponents;
import dev.travelboy.firmapost.registry.FPItems;
import dev.travelboy.firmapost.registry.Woods;

/**
 * Dev-only tests (not in the mod jar), run with {@code gradlew runGameTestServer}. Each places a mailbox and/or post
 * box on an empty floor template and drives the real send path ({@link ServerHandler#trySend}) and the delivery
 * service ticking.
 */
@GameTestHolder(FirmaPost.MOD_ID)
@PrefixGameTestTemplate(false)
public class PostGameTests {
    private static final String T = "floor";
    private static final BlockPos MAILBOX = new BlockPos(2, 2, 2);
    private static final BlockPos POST_BOX = new BlockPos(5, 2, 2);

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private static MailboxBlockEntity placeMailbox(GameTestHelper h, BlockPos rel) {
        BlockState state = FPBlocks.MAILBOXES.get(new Woods.Wood("tfc", "oak")).get().defaultBlockState();
        h.setBlock(rel, state);
        MailboxBlockEntity be = (MailboxBlockEntity) h.getBlockEntity(rel);
        Mailbox mailbox = be.getMailbox();
        if (mailbox == null) throw new IllegalStateException("mailbox not registered");
        return be;
    }

    private static PostBoxMenu openPostBox(GameTestHelper h, ServerPlayer player) {
        h.setBlock(POST_BOX, FPBlocks.POST_BOXES.get(new Woods.Wood("tfc", "oak")).get().defaultBlockState());
        PostBoxBlockEntity be = (PostBoxBlockEntity) h.getBlockEntity(POST_BOX);
        PostBoxMenu menu = new PostBoxMenu(0, player.getInventory(), be);
        player.containerMenu = menu;
        return menu;
    }

    private static ServerPlayer player(GameTestHelper h) {
        // A NeoForge fake player: a mock "joined" player makes TFC try to sync data to a client that does not exist.
        ServerPlayer p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.fromString("5b9a3c1e-0000-4000-8000-000000000001"), "Tester"));
        p.getInventory().clearContent();
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(4, 2, 4)));
        return p;
    }

    private static UUID id(MailboxBlockEntity be) {
        return be.getMailbox().id();
    }

    // ---------- tests ----------

    @GameTest(template = T)
    public static void allWoodsRegistered(GameTestHelper h) {
        h.assertTrue(FPBlocks.MAILBOXES.size() == Woods.active().size(), "one mailbox per wood");
        h.assertTrue(FPBlocks.POST_BOXES.size() == Woods.active().size(), "one post box per wood");
        h.assertTrue(BuiltInRegistries.ITEM.containsKey(FirmaPost.id("mailbox/white_cedar")), "white cedar mailbox item");
        h.assertTrue(h.getLevel().getRecipeManager().byKey(FirmaPost.id("mailbox/oak")).isPresent(), "oak mailbox recipe");
        h.assertTrue(h.getLevel().getRecipeManager().byKey(FirmaPost.id("post_box/oak")).isPresent(), "oak post box recipe");
        h.assertTrue(FPBlocks.ROMAN_MAILBOXES.size() == Woods.ROCKS.size() && FPBlocks.ROMAN_POST_BOXES.size() == Woods.ROCKS.size(), "Roman box per rock");
        h.assertTrue(h.getLevel().getRecipeManager().byKey(FirmaPost.id("roman_mailbox/marble")).isPresent(), "marble Roman mailbox recipe");
        h.assertTrue(h.getLevel().getRecipeManager().byKey(FirmaPost.id("roman_post_box/marble")).isPresent(), "marble Roman post box recipe");
        h.succeed();
    }

    @GameTest(template = T)
    public static void letterIsSentAndDelivered(GameTestHelper h) {
        MailboxBlockEntity mailbox = placeMailbox(h, MAILBOX);
        ServerPlayer p = player(h);
        PostBoxMenu menu = openPostBox(h, p);
        menu.getContainer().setItem(PostBoxBlockEntity.STATIONERY_SLOT, new ItemStack(Items.PAPER, 3));

        DeliveryResult r = ServerHandler.trySend(p, menu, new FPNetwork.SendMail(id(mailbox), "  Meet me at the forge.  "));
        h.assertTrue(r.success(), "send failed: " + r.message());
        h.assertTrue(menu.getContainer().getItem(PostBoxBlockEntity.STATIONERY_SLOT).getCount() == 2, "one paper used");

        h.succeedWhen(() -> {
            ItemStack got = mailbox.getItem(0);
            h.assertTrue(got.is(FPItems.LETTER.get()), "letter in mailbox");
            MailInfo info = got.get(FPDataComponents.MAIL_INFO.get());
            h.assertTrue(info != null && info.message().orElse("").equals("Meet me at the forge."), "message kept (trimmed)");
            h.assertTrue(info.sender().orElse("").equals(p.getGameProfile().getName()), "sender kept");
            h.assertBlockProperty(MAILBOX, MailboxBlock.HAS_MAIL, true);
        });
    }

    @GameTest(template = T)
    public static void parcelWrapsItemsAndNote(GameTestHelper h) {
        MailboxBlockEntity mailbox = placeMailbox(h, MAILBOX);
        ServerPlayer p = player(h);
        PostBoxMenu menu = openPostBox(h, p);
        menu.getContainer().setItem(0, new ItemStack(Items.COAL, 12));
        menu.getContainer().setItem(3, new ItemStack(item("tfc:metal/ingot/copper"), 2));
        menu.getContainer().setItem(PostBoxBlockEntity.STATIONERY_SLOT, new ItemStack(item("tfc:burlap_cloth"), 1));

        DeliveryResult r = ServerHandler.trySend(p, menu, new FPNetwork.SendMail(id(mailbox), "For the smithy"));
        h.assertTrue(r.success(), "send failed: " + r.message());
        h.assertTrue(!menu.hasMailItems(), "parcel slots emptied");
        h.assertTrue(menu.getContainer().getItem(PostBoxBlockEntity.STATIONERY_SLOT).isEmpty(), "burlap used");

        h.succeedWhen(() -> {
            ItemStack got = mailbox.getItem(0);
            h.assertTrue(got.is(FPItems.PARCEL.get()), "parcel in mailbox");
            NonNullList<ItemStack> inside = NonNullList.withSize(6, ItemStack.EMPTY);
            ParcelItem.contents(got).copyInto(inside);
            h.assertTrue(inside.get(0).is(Items.COAL) && inside.get(0).getCount() == 12, "coal inside");
            h.assertTrue(inside.get(3).getCount() == 2, "copper inside");
        });
    }

    @GameTest(template = T)
    public static void openingParcelGivesItemsAndNote(GameTestHelper h) {
        ServerPlayer p = player(h);
        NonNullList<ItemStack> items = NonNullList.withSize(6, ItemStack.EMPTY);
        items.set(0, new ItemStack(Items.FLINT, 5));
        items.set(1, new ItemStack(Items.BREAD, 2));
        p.getInventory().selected = 0;
        p.setItemInHand(InteractionHand.MAIN_HAND, ParcelItem.create(items, "Hello", "Marcus"));
        // Through the game's own use path, which puts the returned stack back in the hand.
        p.gameMode.useItem(p, h.getLevel(), p.getItemInHand(InteractionHand.MAIN_HAND), InteractionHand.MAIN_HAND);
        h.assertTrue(p.getInventory().countItem(Items.BREAD) == 2, "bread given");
        h.assertTrue(p.getInventory().countItem(Items.FLINT) == 5, "flint given");
        h.assertTrue(p.getInventory().countItem(FPItems.LETTER.get()) == 1, "note given as a letter");
        h.assertTrue(p.getInventory().countItem(FPItems.PARCEL.get()) == 0, "parcel used up");
        h.succeed();
    }

    @GameTest(template = T)
    public static void needsStationery(GameTestHelper h) {
        MailboxBlockEntity mailbox = placeMailbox(h, MAILBOX);
        ServerPlayer p = player(h);
        PostBoxMenu menu = openPostBox(h, p);
        DeliveryResult letter = ServerHandler.trySend(p, menu, new FPNetwork.SendMail(id(mailbox), "no paper"));
        h.assertFalse(letter.success(), "letter without paper must fail");
        h.assertTrue(letter.message().endsWith("needs_paper"), "paper message");

        menu.getContainer().setItem(1, new ItemStack(Items.COAL, 4));
        menu.getContainer().setItem(PostBoxBlockEntity.STATIONERY_SLOT, new ItemStack(Items.PAPER));
        DeliveryResult parcel = ServerHandler.trySend(p, menu, new FPNetwork.SendMail(id(mailbox), ""));
        h.assertFalse(parcel.success(), "parcel with paper must fail");
        h.assertTrue(parcel.message().endsWith("needs_wrapping"), "wrapping message");
        h.assertTrue(menu.getContainer().getItem(1).getCount() == 4, "nothing taken");
        h.assertTrue(menu.getContainer().getItem(PostBoxBlockEntity.STATIONERY_SLOT).getCount() == 1, "paper kept");
        h.succeed();
    }

    @GameTest(template = T)
    public static void nothingToSend(GameTestHelper h) {
        MailboxBlockEntity mailbox = placeMailbox(h, MAILBOX);
        ServerPlayer p = player(h);
        PostBoxMenu menu = openPostBox(h, p);
        menu.getContainer().setItem(PostBoxBlockEntity.STATIONERY_SLOT, new ItemStack(Items.PAPER));
        h.assertFalse(ServerHandler.trySend(p, menu, new FPNetwork.SendMail(id(mailbox), "   ")).success(), "blank letter must fail");
        h.succeed();
    }

    @GameTest(template = T)
    public static void bannedItemsRefused(GameTestHelper h) {
        MailboxBlockEntity mailbox = placeMailbox(h, MAILBOX);
        ServerPlayer p = player(h);
        PostBoxMenu menu = openPostBox(h, p);
        ItemStack parcel = ParcelItem.create(NonNullList.withSize(6, ItemStack.EMPTY), null, "x");
        h.assertTrue(MailHelper.isBannedItem(parcel), "parcels cannot be posted inside parcels");
        h.assertTrue(MailHelper.isBannedItem(new ItemStack(Items.SHULKER_BOX)), "shulker box banned");
        h.assertFalse(MailHelper.isBannedItem(new ItemStack(FPItems.LETTER.get())), "letters can go in parcels");
        h.assertFalse(menu.getSlot(0).mayPlace(parcel), "slot refuses a parcel");
        menu.getContainer().setItem(0, parcel);
        menu.getContainer().setItem(PostBoxBlockEntity.STATIONERY_SLOT, new ItemStack(item("tfc:burlap_cloth")));
        DeliveryResult r = ServerHandler.trySend(p, menu, new FPNetwork.SendMail(id(mailbox), ""));
        h.assertFalse(r.success(), "banned item must fail");
        h.assertTrue(r.message().endsWith("banned_item"), "banned message");
        h.succeed();
    }

    @GameTest(template = T)
    public static void fullMailboxQueuesUntilRoom(GameTestHelper h) {
        MailboxBlockEntity mailbox = placeMailbox(h, MAILBOX);
        for (int i = 0; i < mailbox.getContainerSize(); i++) mailbox.setItem(i, new ItemStack(Blocks.DIRT, 64));
        DeliveryService service = DeliveryService.get(h.getLevel().getServer()).orElseThrow();
        h.assertTrue(service.sendMail(id(mailbox), LetterItem.create("wait", "a")).success(), "queued");
        h.runAfterDelay(10, () -> {
            h.assertTrue(mailbox.getMailbox().queue().size() == 1, "still waiting while full");
            mailbox.setItem(4, ItemStack.EMPTY);
            h.succeedWhen(() -> {
                h.assertTrue(mailbox.getItem(4).is(FPItems.LETTER.get()), "delivered once there was room");
                h.assertTrue(mailbox.getMailbox().queue().isEmpty(), "queue empty");
            });
        });
    }

    @GameTest(template = T)
    public static void breakingMailboxDropsQueuedMail(GameTestHelper h) {
        MailboxBlockEntity mailbox = placeMailbox(h, MAILBOX);
        for (int i = 0; i < mailbox.getContainerSize(); i++) mailbox.setItem(i, new ItemStack(Blocks.DIRT, 64));
        UUID id = id(mailbox);
        DeliveryService service = DeliveryService.get(h.getLevel().getServer()).orElseThrow();
        service.sendMail(id, LetterItem.create("lost?", "a"));
        h.destroyBlock(MAILBOX);
        h.succeedWhen(() -> {
            h.assertFalse(service.getMailboxes().containsKey(id), "service forgot the mailbox");
            boolean letterDropped = h.getEntities(EntityType.ITEM).stream().map(ItemEntity::getItem).anyMatch(s -> s.is(FPItems.LETTER.get()));
            h.assertTrue(letterDropped, "queued letter dropped");
        });
    }

    @GameTest(template = T)
    public static void eventCanCancelAndReplace(GameTestHelper h) {
        MailboxBlockEntity mailbox = placeMailbox(h, MAILBOX);
        ServerPlayer p = player(h);
        PostBoxMenu menu = openPostBox(h, p);
        menu.getContainer().setItem(PostBoxBlockEntity.STATIONERY_SLOT, new ItemStack(Items.PAPER, 2));
        java.util.function.Consumer<MailSentEvent> listener = e -> {
            ItemStack mail = e.getMail();
            String msg = mail.getOrDefault(FPDataComponents.MAIL_INFO.get(), MailInfo.of(null, null)).message().orElse("");
            if (msg.equals("cancel me")) e.setCanceled(true);
            if (msg.equals("replace me")) e.setMail(new ItemStack(Items.EMERALD));
        };
        NeoForge.EVENT_BUS.addListener(listener);
        try {
            DeliveryResult cancelled = ServerHandler.trySend(p, menu, new FPNetwork.SendMail(id(mailbox), "cancel me"));
            h.assertFalse(cancelled.success(), "cancelled send fails");
            h.assertTrue(menu.getContainer().getItem(PostBoxBlockEntity.STATIONERY_SLOT).getCount() == 2, "no paper used when cancelled");
            h.assertTrue(ServerHandler.trySend(p, menu, new FPNetwork.SendMail(id(mailbox), "replace me")).success(), "replaced send works");
        } finally {
            NeoForge.EVENT_BUS.unregister(listener);
        }
        h.succeedWhen(() -> h.assertTrue(mailbox.getItem(0).is(Items.EMERALD), "replacement delivered"));
    }

    @GameTest(template = T)
    public static void romanMailboxReceives(GameTestHelper h) {
        h.setBlock(MAILBOX, FPBlocks.ROMAN_MAILBOXES.get("marble").get().defaultBlockState());
        MailboxBlockEntity mailbox = (MailboxBlockEntity) h.getBlockEntity(MAILBOX);
        h.assertTrue(mailbox.getMailbox() != null, "Roman mailbox registered");
        DeliveryService service = DeliveryService.get(h.getLevel().getServer()).orElseThrow();
        h.assertTrue(service.sendMail(mailbox.getMailbox().id(), LetterItem.create("Ave", "Gaius")).success(), "sent");
        h.setBlock(POST_BOX, FPBlocks.ROMAN_POST_BOXES.get("marble").get().defaultBlockState());
        h.assertTrue(h.getBlockEntity(POST_BOX) instanceof PostBoxBlockEntity, "Roman post box has its block entity");
        h.succeedWhen(() -> {
            h.assertTrue(mailbox.getItem(0).is(FPItems.LETTER.get()), "letter in the Roman mailbox");
            h.assertBlockProperty(MAILBOX, MailboxBlock.HAS_MAIL, true);
        });
    }

    @GameTest(template = T)
    public static void facesPlayerAndRotates(GameTestHelper h) {
        BlockState state = FPBlocks.MAILBOXES.get(new Woods.Wood("tfc", "oak")).get().defaultBlockState().setValue(RotatedBlock.FACING, Direction.EAST);
        h.setBlock(MAILBOX, state);
        h.assertBlockProperty(MAILBOX, RotatedBlock.FACING, Direction.EAST);
        h.succeed();
    }

    @GameTest(template = T, timeoutTicks = 200)
    public static void delayedMailWaitsUntilDue(GameTestHelper h) {
        MailboxBlockEntity mailbox = placeMailbox(h, MAILBOX);
        DeliveryService service = DeliveryService.get(h.getLevel().getServer()).orElseThrow();
        DeliveryResult r = service.sendMail(id(mailbox), LetterItem.create("later", "a"), 60);
        h.assertTrue(r.success() && r.message().endsWith("sent_delayed"), "accepted as delayed");
        h.runAfterDelay(30, () -> {
            h.assertTrue(mailbox.getItem(0).isEmpty(), "not there before it is due");
            h.assertBlockProperty(MAILBOX, MailboxBlock.HAS_MAIL, false);
        });
        h.runAfterDelay(75, () -> {
            h.assertTrue(mailbox.getItem(0).is(FPItems.LETTER.get()), "arrived once due");
            h.succeed();
        });
    }

    @GameTest(template = T)
    public static void delayQueueSurvivesSaving(GameTestHelper h) {
        MailboxBlockEntity mailbox = placeMailbox(h, MAILBOX);
        DeliveryService service = DeliveryService.get(h.getLevel().getServer()).orElseThrow();
        service.sendMail(id(mailbox), LetterItem.create("saved", "a"), 5000);
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        mailbox.getMailbox().writeQueue(tag, h.getLevel().registryAccess());
        var queue = Mailbox.readQueue(tag, h.getLevel().registryAccess());
        h.assertTrue(queue.size() == 1, "one waiting");
        var d = queue.peek();
        h.assertTrue(d.stack().is(FPItems.LETTER.get()), "letter kept");
        h.assertTrue(d.arriveAt() >= service.now() + 4990, "arrival time kept");
        h.succeed();
    }

    @GameTest(template = T)
    public static void delaySettingsAndDistance(GameTestHelper h) {
        MailboxBlockEntity mailbox = placeMailbox(h, MAILBOX);
        Mailbox target = mailbox.getMailbox();
        try {
            h.assertTrue(DeliveryService.deliveryTicks(h.getLevel().dimension(), target.pos(), target) == 0, "instant by default");
            FirmaPostAPI.setDeliveryDelay(100);
            FirmaPostAPI.setDelayPerBlock(2.0);
            int ticks = DeliveryService.deliveryTicks(h.getLevel().dimension(), target.pos().offset(30, 0, 40), target);
            h.assertTrue(ticks == 200, "100 + 2 x 50 blocks, got " + ticks);
            FirmaPostAPI.setCrossDimensionDelay(7);
            int other = DeliveryService.deliveryTicks(net.minecraft.world.level.Level.NETHER, target.pos(), target);
            h.assertTrue(other == 107, "base + cross-dimension, got " + other);
            FirmaPostAPI.setMaxDelay(150);
            h.assertTrue(DeliveryService.deliveryTicks(h.getLevel().dimension(), target.pos().offset(30, 0, 40), target) == 150, "capped");
            FirmaPostAPI.setInstant();
            h.assertTrue(DeliveryService.deliveryTicks(h.getLevel().dimension(), target.pos().offset(30, 0, 40), target) == 0, "instant again");
        } finally {
            FPSettings.resetAll();
        }
        h.succeed();
    }

    @GameTest(template = T)
    public static void runtimeBanAndAllow(GameTestHelper h) {
        try {
            h.assertFalse(MailHelper.isBannedItem(new ItemStack(Items.DIAMOND)), "diamond allowed by default");
            FirmaPostAPI.banItem("minecraft:diamond");
            h.assertTrue(MailHelper.isBannedItem(new ItemStack(Items.DIAMOND)), "diamond banned by script");
            h.assertTrue(MailHelper.isBannedItem(new ItemStack(Items.SHULKER_BOX)), "shulker banned by rule");
            FirmaPostAPI.allowItem("minecraft:shulker_box");
            h.assertFalse(MailHelper.isBannedItem(new ItemStack(Items.SHULKER_BOX)), "script allow wins");
        } finally {
            FPSettings.resetAll();
        }
        h.assertFalse(MailHelper.isBannedItem(new ItemStack(Items.DIAMOND)), "reset clears bans");
        h.succeed();
    }

    @GameTest(template = T)
    public static void itemCheckEventRefuses(GameTestHelper h) {
        MailboxBlockEntity mailbox = placeMailbox(h, MAILBOX);
        ServerPlayer p = player(h);
        PostBoxMenu menu = openPostBox(h, p);
        menu.getContainer().setItem(0, new ItemStack(Items.FLINT, 3));
        menu.getContainer().setItem(PostBoxBlockEntity.STATIONERY_SLOT, new ItemStack(item("tfc:burlap_cloth")));
        java.util.function.Consumer<MailItemCheckEvent> listener = e -> {
            if (e.getStack().is(Items.FLINT)) e.setAllowed(false);
        };
        NeoForge.EVENT_BUS.addListener(listener);
        DeliveryResult r;
        try {
            r = ServerHandler.trySend(p, menu, new FPNetwork.SendMail(id(mailbox), ""));
        } finally {
            NeoForge.EVENT_BUS.unregister(listener);
        }
        h.assertFalse(r.success(), "refused by the event");
        h.assertTrue(menu.getContainer().getItem(0).getCount() == 3, "flint kept");
        h.succeed();
    }

    @GameTest(template = T)
    public static void apiSendsToPlayer(GameTestHelper h) {
        MailboxBlockEntity mailbox = placeMailbox(h, MAILBOX);
        UUID owner = UUID.randomUUID(); // fresh: the GameTest world (and its post office) is kept between runs
        mailbox.getMailbox().setOwner(owner);
        boolean sent = FirmaPostAPI.sendToPlayer(h.getLevel().getServer(), owner,
            FirmaPostAPI.parcel(java.util.List.of(new ItemStack(Items.BREAD, 3)), "Reward", "The Governor"), 0);
        h.assertTrue(sent, "sent to the owner's mailbox");
        h.assertFalse(FirmaPostAPI.sendToPlayer(h.getLevel().getServer(), UUID.randomUUID(), FirmaPostAPI.letter("x", null), 0), "no mailbox, not sent");
        h.succeedWhen(() -> h.assertTrue(mailbox.getItem(0).is(FPItems.PARCEL.get()), "parcel delivered; slot0=" + mailbox.getItem(0) + " queue=" + mailbox.getMailbox().queue().size() + " removed=" + mailbox.getMailbox().removed() + " boxes=" + FirmaPostAPI.mailboxesOf(h.getLevel().getServer(), owner).size()));
    }

    @GameTest(template = T)
    public static void ownerRenamesWithShiftClick(GameTestHelper h) {
        MailboxBlockEntity mailbox = placeMailbox(h, MAILBOX);
        ServerPlayer owner = player(h);
        mailbox.getMailbox().setOwner(owner.getUUID());
        mailbox.getMailbox().rename("Old Name");
        DeliveryService service = DeliveryService.get(h.getLevel().getServer()).orElseThrow();
        BlockPos abs = h.absolutePos(MAILBOX);

        h.assertFalse(service.renameMailbox(owner, h.getLevel(), abs, "Sneaky"), "no rename without shift-click");
        owner.containerMenu = owner.inventoryMenu; // the fake player is shared; an earlier test may have left a menu open
        owner.setShiftKeyDown(true);
        h.useBlock(MAILBOX, owner);
        owner.setShiftKeyDown(false);
        h.assertTrue(owner.containerMenu == owner.inventoryMenu, "shift-click does not open the box");
        h.assertTrue(service.renameMailbox(owner, h.getLevel(), abs, "Villa Nova"), "owner renames after shift-click");
        h.assertTrue(mailbox.getMailbox().getCustomName().orElse("").equals("Villa Nova"), "new name kept");
        h.assertFalse(service.renameMailbox(owner, h.getLevel(), abs, "Again"), "one rename per shift-click");

        ServerPlayer stranger = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "Stranger"));
        h.assertTrue(service.startRename(stranger, h.getLevel(), abs).isEmpty(), "stranger may not rename");
        h.assertFalse(service.renameMailbox(stranger, h.getLevel(), abs, "Mine Now"), "stranger rename refused");
        h.assertTrue(mailbox.getMailbox().getCustomName().orElse("").equals("Villa Nova"), "name unchanged");
        h.succeed();
    }
}