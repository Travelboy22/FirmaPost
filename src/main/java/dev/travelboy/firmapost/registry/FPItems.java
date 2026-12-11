package dev.travelboy.firmapost.registry;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import dev.travelboy.firmapost.FirmaPost;
import dev.travelboy.firmapost.item.LetterItem;
import dev.travelboy.firmapost.item.ParcelItem;

/** Block items for every box, plus the two pieces of mail. */
public final class FPItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FirmaPost.MOD_ID);

    public static final List<DeferredItem<? extends Item>> BOX_ITEMS = new ArrayList<>();

    public static final DeferredItem<LetterItem> LETTER = ITEMS.register("letter", () -> new LetterItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<ParcelItem> PARCEL = ITEMS.register("parcel", () -> new ParcelItem(new Item.Properties().stacksTo(1)));

    static {
        FPBlocks.MAILBOXES.forEach((wood, block) ->
            BOX_ITEMS.add(ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()))));
        FPBlocks.POST_BOXES.forEach((wood, block) ->
            BOX_ITEMS.add(ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()))));
        FPBlocks.ROMAN_MAILBOXES.forEach((rock, block) ->
            BOX_ITEMS.add(ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()))));
        FPBlocks.ROMAN_POST_BOXES.forEach((rock, block) ->
            BOX_ITEMS.add(ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()))));
    }

    private FPItems() {}
}
