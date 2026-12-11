package dev.travelboy.firmapost;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Item and block tags a pack can change. Defaults are in {@code data/firmapost/tags}. */
public final class FPTags {
    /** Used up to write a letter (default: paper). */
    public static final TagKey<Item> LETTER_PAPER = item("letter_paper");
    /** Used up to wrap a parcel (default: TFC burlap cloth). */
    public static final TagKey<Item> PARCEL_WRAPPING = item("parcel_wrapping");
    /** Items that can never be posted (default: empty). */
    public static final TagKey<Item> UNMAILABLE = item("unmailable");
    /** Every mailbox item; handy for recipes and quests. */
    public static final TagKey<Item> MAILBOX_ITEMS = item("mailboxes");
    /** Every post box item. */
    public static final TagKey<Item> POST_BOX_ITEMS = item("post_boxes");

    public static final TagKey<Block> MAILBOXES = TagKey.create(Registries.BLOCK, FirmaPost.id("mailboxes"));
    public static final TagKey<Block> POST_BOXES = TagKey.create(Registries.BLOCK, FirmaPost.id("post_boxes"));

    private static TagKey<Item> item(String name) {
        return TagKey.create(Registries.ITEM, FirmaPost.id(name));
    }

    private FPTags() {}
}
